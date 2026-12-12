package com.jdebardi.wankit;

import java.io.IOException;
import org.json.*;

final class Rpc {
    static final String ANON="00000000000000000000000000000000";
    static class Rejected extends IOException {
        Rejected(JSONObject error){
            super(error!=null&&error.opt("code") instanceof Number?
                "JSON-RPC error "+error.optInt("code"):"RPC rejected (no numeric code)");
        }
        Rejected(){super("unavailable or denied");}
        Rejected(int code){super(code==6?"permission denied":code==4?"object missing":code==3?"method missing":"ubus code "+code);}
    }
    static class Protocol extends IOException {}
    interface Wire {JSONObject post(String method,Object params) throws Exception;}
    private final Wire wire;
    private final boolean ubus, paired;
    Rpc(boolean ubus,boolean paired,Wire wire){
        this.ubus=ubus;this.paired=paired;this.wire=wire;
    }
    private static JSONArray args(String sid,String service,String action,JSONObject body){
        return new JSONArray().put(sid).put(service).put(action).put(body);
    }
    private JSONObject challenge() throws Exception {
        JSONObject reply=wire.post("challenge",new JSONObject().put("username","root"));
        JSONObject data=reply.getJSONObject("result");
        if(data.getString("nonce").isEmpty() || data.getString("salt").isEmpty()
                || data.getInt("alg")<1) throw new Protocol();
        return data;
    }
    void probe() throws Exception {
        if(!ubus){challenge();return;}
        JSONObject reply=wire.post("list",new JSONArray().put(ANON));
        if(!"2.0".equals(reply.optString("jsonrpc")) || reply.optInt("id",-1)!=1)
            throw new Protocol();
        Object result=reply.opt("result");
        if(result instanceof JSONObject || result instanceof JSONArray) return;
        // Some rpcd configurations reject anonymous lists. Check for ubus status framing.
        JSONObject check=wire.post("call",args(ANON,"session","access",new JSONObject()
                .put("scope","ubus").put("object","network.interface").put("function","dump")));
        JSONArray status=check.optJSONArray("result");
        if(status==null || !(status.opt(0) instanceof Number)) throw new Protocol();
    }
    private JSONObject call(String sid,String service,String method,JSONObject body) throws Exception {
        if(!paired) throw new SecurityException();
        JSONObject reply=wire.post("call",args(sid,service,method,body));
        if(!reply.isNull("error")) throw ubus?new Rejected(reply.optJSONObject("error")):new Rejected();
        if(!ubus) return reply.getJSONObject("result");
        JSONArray result=reply.getJSONArray("result");
        if(result.getInt(0)!=0) throw new Rejected(result.getInt(0));
        return result.getJSONObject(1);
    }
    static boolean signalDenied(String details){
        for(String line:details.split("\n"))
            if(line.startsWith("modem.signal.get_signals • ")&&line.endsWith("• permission denied"))return true;
        return false;
    }
    private String signalAccess(String sid){
        try{
            JSONObject response=call(sid,"session","access",new JSONObject()
                .put("scope","ubus").put("object","modem.signal").put("function","get_signals"));
            Object allowed=response.opt("access");
            if(Boolean.TRUE.equals(allowed))return "permission allowed";
            if(Boolean.FALSE.equals(allowed))return "permission denied";
        }catch(Rejected e){return "permission unknown ("+e.getMessage()+")";}
        catch(Exception ignored){}
        return "permission unknown";
    }
    String login(String user,String password) throws Exception {
        if(!paired) throw new SecurityException();
        if(ubus){
            String sid=call(ANON,"session","login",new JSONObject().put("username",user)
                    .put("password",password)).getString("ubus_rpc_session");
            if(!sid.matches("[0-9a-fA-F]{32}") || ANON.equals(sid)) throw new Rejected();
            return sid;
        }
        JSONObject data=challenge();
        String hash=Auth.response(password,data.getInt("alg"),data.getString("salt"),
                data.getString("nonce"),data.optString("hash-method","md5"));
        JSONObject reply=wire.post("login",new JSONObject().put("username","root").put("hash",hash));
        if(!reply.isNull("error")) throw new Rejected();
        String sid=reply.getJSONObject("result").getString("sid");
        if(sid.isEmpty()) throw new Rejected();
        return sid;
    }
    Radio radio;
    Wan wan;
    String verify(String sid,boolean details) throws Exception {
        radio=null;wan=new Wan();
        String message="Connected";
        if(ubus){
            try {
                JSONObject dump=call(sid,"network.interface","dump",new JSONObject());
                JSONArray interfaces=dump.getJSONArray("interface");
                wan.routes=new OpenRoutes(interfaces);
                int up=0;
                for(int i=0;i<interfaces.length();i++)
                    if(interfaces.getJSONObject(i).optBoolean("up")) up++;
                message+=" • "+up+"/"+interfaces.length()+" interfaces up";
            } catch(Rejected denied){
                // Distinguish an expired session from limited read permissions.
                call(sid,"session","access",new JSONObject().put("scope","ubus")
                        .put("object","network.interface").put("function","dump"));
                message+=" • interface dump unavailable";
            }
        } else {
            call(sid,"system","get_info",new JSONObject());
            message+=" • system info OK";
        }
        if(details){
            String[][] methods=ubus?new String[][]{{"modem","get_status"}}:
                    new String[][]{{"modem","get_status"},{"repeater","get_status"},{"kmwan","get_status"},{"kmwan","get_config"}};
            for(String[] action:methods){
                message+="\n"+action[0]+"."+action[1]+" • ";
                try{
                    JSONObject data=call(sid,action[0],action[1],new JSONObject());
                    JSONArray items=action[0].equals("modem")?data.optJSONArray("modems"):action[0].equals("iwinfo")?data.optJSONArray("devices"):null;
                    message+=items==null?"responded":items.length()+" reported";
                    if(action[0].equals("modem"))radio=Radio.parse(data);
                    if(!ubus&&action[0].equals("kmwan")&&action[1].equals("get_config"))wan.glConfig(data);
                    else wan.read(action[0],action[1],data);
                    message+=LinkReport.read(action[0],data);
                } catch(Rejected unavailable){message+=unavailable.getMessage();}
                catch(JSONException malformed){message+="unexpected response";}
                catch(IOException unavailable){message+="request failed";}
            }
            if(wan.needConfig()){
                message+="\nuci.get kmwan • ";
                try{
                    JSONObject cfg=call(sid,"uci","get",new JSONObject().put("config","kmwan"));
                    wan.read("kmwan","get_config",cfg);
                    message+="responded";
                }catch(Rejected e){message+=e.getMessage();}
                catch(IOException|JSONException e){message+="unavailable";}
            }
            wan.prepareRoutes();
            if(ubus&&wan.routes!=null){
                OpenRoutes routes=wan.routes;
                message+=routes.report();
                int frame=wan.select(radio,0).frame;
                if(frame>=9&&frame<534){
                    if(radio==null){
                        radio=routes.interfaceRadio();
                        message+="\nInterface radio • "+(radio==null?"No recognised fields":radio.label());
                    }
                }else if(!routes.device().isEmpty()){
                    try{
                        routes.wireless(call(sid,"network.wireless","status",new JSONObject()));
                        message+="\nnetwork.wireless.status • OK";
                    }catch(Rejected e){message+="\nnetwork.wireless.status • "+e.getMessage();}
                    catch(IOException|JSONException e){message+="\nWireless status unavailable";}
                    try{
                        routes.info(call(sid,"iwinfo","info",new JSONObject().put("device",routes.device())));
                        message+="\niwinfo.info • OK";
                    }catch(Rejected e){message+="\niwinfo.info • "+e.getMessage();}
                    catch(IOException|JSONException e){message+="\niwinfo.info unavailable";}
                }
            }
            if(ubus&&(radio==null||radio.bars==6)){
                message+="\nmodem.signal.get_signals • ";
                try{
                    Radio sample=Radio.sample(call(sid,"modem.signal","get_signals",new JSONObject().put("time",1)));
                    if(sample==null)message+="No unique sample";
                    else if(sample.bars==6)message+="No recognised strength";
                    else{
                        radio=sample;
                        message+=radio.label();
                    }
                }catch(Rejected e){
                    message+=e.getMessage();
                    if(e.getMessage().contains("RPC"))message+=" • "+signalAccess(sid);
                }
                catch(IOException|JSONException e){message+="request failed or unexpected response";}
            }
            message+="\nMulti-WAN • "+wan.config();
        }
        return message;
    }
}
