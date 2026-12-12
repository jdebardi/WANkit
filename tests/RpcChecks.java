package com.jdebardi.wankit;
import org.json.*;

public class RpcChecks {
    static int n;
    static void check(boolean ok){if(!ok)throw new AssertionError("RPC check "+(n+1));n++;}
    static JSONObject reply(Object result)throws Exception{
        return new JSONObject().put("jsonrpc","2.0").put("id",1).put("result",result);
    }
    static JSONObject success(JSONObject data)throws Exception{
        return reply(new JSONArray().put(0).put(data));
    }
    public static void main(String[] args)throws Exception{
        String sid="1234567890abcdef1234567890abcdef";
        Rpc.Wire bus=(method,params)->{
            JSONArray a=(JSONArray)params;
            if(method.equals("list")){
                check(a.length()==1 && Rpc.ANON.equals(a.getString(0)));
                return reply(new JSONObject());
            }
            check(method.equals("call"));
            String key=a.getString(1)+"/"+a.getString(2);
            if(key.equals("session/login")){
                check(a.getString(0).equals(Rpc.ANON));
                check(a.getJSONObject(3).getString("username").equals("reader"));
                check(a.getJSONObject(3).getString("password").equals("test"));
                return success(new JSONObject().put("ubus_rpc_session",sid));
            }
            if(!sid.equals(a.getString(0)))return reply(new JSONArray().put(6));
            check(!params.toString().contains("password"));
            if(key.equals("network.interface/dump"))
                return success(new JSONObject().put("interface",new JSONArray()
                    .put(new JSONObject().put("up",true)).put(new JSONObject().put("up",false))));
            if(key.equals("uci/get")){
                check(a.getJSONObject(3).getString("config").equals("kmwan"));
                return reply(new JSONArray().put(4));
            }
            if(key.equals("iwinfo/devices"))return success(new JSONObject().put("devices",new JSONArray().put("wlan0")));
            if(key.equals("kmwan/get_config")||key.equals("kmwan/get_status")||key.equals("repeater/get_status"))return reply(new JSONArray().put(4));
            if(key.equals("modem/get_status"))return reply(new JSONArray().put(6));
            if(key.equals("modem.signal/get_signals"))return reply(new JSONArray().put(4));
            throw new AssertionError(key);
        };
        Rpc open=new Rpc(true,false,bus);
        open.probe();
        try{open.login("reader","test");throw new AssertionError();}catch(SecurityException expected){n++;}
        Rpc paired=new Rpc(true,true,bus);
        check(paired.login("reader","test").equals(sid));
        String report=paired.verify(sid,true);
        check(report.contains("1/2") && report.contains("permission denied") && report.contains("No IPv4 default"));
        try{paired.verify("expired",false);throw new AssertionError();}catch(Rpc.Rejected expected){n++;}
        check(report.contains("modem.signal.get_signals • object missing"));
        for(boolean allowed:new boolean[]{true,false}){
            Rpc refused=new Rpc(true,true,(m,p)->{
                JSONArray a=(JSONArray)p;
                if(a.getString(1).equals("modem.signal"))
                    return new JSONObject("{error:{code:-32002,message:private}}");
                if(a.getString(1).equals("session")){
                    JSONObject body=a.getJSONObject(3);
                    check(a.getString(0).equals(sid)&&a.getString(2).equals("access")
                        &&body.getString("object").equals("modem.signal")&&body.getString("function").equals("get_signals"));
                    return success(new JSONObject().put("access",allowed));
                }
                return bus.post(m,p);
            });
            String info=refused.verify(sid,true);
            check(Rpc.signalDenied(info)==!allowed);
            check(info.contains("JSON-RPC error -32002 • permission "+(allowed?"allowed":"denied"))
                &&!info.contains("private")&&refused.radio==null);
        }
        check(!Rpc.signalDenied(report));
        check(Rpc.signalDenied("modem.signal.get_signals • permission denied"));
        check(Radio.sample(new JSONObject("{signals:[{rsrq:-10,strength:4,timestamp:1797089122,rsrp:-100,mode:4,rssi:-73,slot:1,network_type:LTE,sinr:16}]}")).label().equals("SIM 1 • 4G • -100 dBm RSRP • 3/5"));
        Rpc signal=new Rpc(true,true,(m,p)->{
            JSONArray a=(JSONArray)p;
            if(!a.getString(1).equals("modem.signal"))return bus.post(m,p);
            check(sid.equals(a.getString(0))&&a.getString(2).equals("get_signals")&&a.getJSONObject(3).getInt("time")==1);
            return success(new JSONObject("{slot:1,network_type:LTE,rsrp:-103}"));
        });
        check(signal.verify(sid,true).contains("SIM 1 • 4G • -103 dBm RSRP • 3/5"));
        check(Radio.sample(new JSONObject("{signals:[{rsrp:-93}]}")).bars==4);
        check(Radio.sample(new JSONObject("{signals:[{},{}]}"))==null);
        check(Radio.sample(new JSONObject("{rsrp:0}")).bars==6);
        Rpc.Wire gl=(method,params)->{
            check(!params.toString().contains("Hello world!"));
            if(method.equals("challenge"))return reply(new JSONObject().put("alg",1).put("salt","saltstri")
                    .put("nonce","123456789abcdef").put("hash-method","sha256"));
            if(method.equals("login")){
                check(((JSONObject)params).getString("hash").equals("50be48fb6c68bbfb63b94806c23dafba29e1ec15da99042a2f5c3d55429f8e22"));
                return reply(new JSONObject().put("sid","abc"));
            }
            check(((JSONArray)params).getString(0).equals("abc"));
            return reply(new JSONObject().put("modems",new JSONArray().put(new JSONObject())));
        };
        new Rpc(false,false,gl).probe();
        Rpc nativeApi=new Rpc(false,true,gl);
        check(nativeApi.login("root","Hello world!").equals("abc"));
        check(nativeApi.verify("abc",true).contains("1 reported"));
        Rpc broken=new Rpc(true,false,(m,p)->new JSONObject());
        try{broken.probe();throw new AssertionError();}catch(Rpc.Protocol expected){n++;}
        Rpc denied=new Rpc(true,true,(m,p)->reply(new JSONArray().put(6)));
        try{denied.login("reader","test");throw new AssertionError();}catch(Rpc.Rejected expected){n++;}
        String defaults="route:[{target:'0.0.0.0',mask:0}]";
        String wifiRoute="{interface:wwan,up:true,l3_device:wlan0,metric:10,"+defaults+"}";
        String modemRoute="{interface:modem_0001,up:true,metric:20,"+defaults+"}";
        JSONArray routes=new JSONArray("[{interface:lan,up:true},{interface:wan,up:false,"+defaults+"},"+wifiRoute+","+modemRoute+"]");
        Rpc generic=new Rpc(true,true,(m,p)->{
            JSONArray q=(JSONArray)p;
            if(q.getString(1).equals("network.interface"))return success(new JSONObject().put("interface",routes));
            if(q.getString(1).equals("iwinfo")){
                check(q.getJSONObject(3).getString("device").equals("wlan0"));
                return success(new JSONObject("{mode:Client,signal:-67,ssid:private}"));
            }
            return reply(new JSONArray().put(4));
        });
        String summary=generic.verify(sid,true);
        check(!summary.contains("private")&&summary.contains("object missing"));
        check(generic.wan.select(null,0).frame==537);
        routes.getJSONObject(2).put("up",false);
        generic.verify(sid,true);
        check(generic.wan.select(null,0).label.startsWith("Cellular"));
        check(generic.radio==null);
        routes.getJSONObject(3).put("data",new JSONObject("{radio:{rat:LTE,rsrp:-103,operator:Vodafone},password:private}"));
        String metadata=generic.verify(sid,true);
        check(!metadata.contains("private")&&metadata.contains("Interface radio"));
        check(generic.radio.tech==2&&generic.radio.bars==3&&generic.radio.provider==2);
        routes.getJSONObject(2).put("up",true);
        generic.verify(sid,true);
        check(generic.radio==null);
        check(new OpenRoutes(new JSONArray("["+wifiRoute+","+modemRoute.replace("20","10")+"]")).select(null).frame==540);
        check(new OpenRoutes(new JSONArray("["+wifiRoute.replace("mask:0","mask:0,table:100")+"]")).select(null).frame==6);
        check(new OpenRoutes(new JSONArray("["+wifiRoute.replace("mask:0","mask:24")+"]")).select(null).frame==6);
        Wan configured=new Wan();
        configured.routes=new OpenRoutes(new JSONArray("["+wifiRoute+","+modemRoute+"]"));
        configured.read("kmwan","get_config",new JSONObject("{values:{global:{mode:failover,enable:'1'},wwan:{metric:'2'},modem_0001:{metric:'1'},wan:{metric:'3'}}}"));
        check(configured.config().equals("Failover • modem_0001=1 • wwan=2 • wan=3"));
        check(configured.select(null,0).label.startsWith("Cellular"));
        String policyWifi="{interface:wwan,up:true,l3_device:apcli0,route:[{target:'0.0.0.0',mask:0,table:100,metric:1}]}";
        String policyCell="{interface:modem_0001_4,up:true,route:[{target:'0.0.0.0',mask:0,table:101,metric:2}]}";
        for(boolean online:new boolean[]{true,false,true}){
            Wan policy=new Wan();
            policy.routes=new OpenRoutes(new JSONArray("["+policyCell+(online?","+policyWifi:"")+"]"));
            check(policy.select(null,0).frame==6);
            policy.read("kmwan","get_config",new JSONObject("{values:{global:{mode:failover},wwan:{metric:1},modem_0001:{metric:2}}}"));
            policy.prepareRoutes();
            if(online){
                check(policy.routes.device().equals("apcli0"));
                policy.routes.info(new JSONObject("{mode:Client,signal:-69}"));
            }
            check(policy.select(null,0).frame==(online?536:new Radio().frame()));
        }
        JSONObject spitz=new JSONObject("{mode:0,members:[{interface:wan,metric:3},{interface:wwan,metric:1},{interface:tethering,metric:5},{interface:modem_0001,metric:2},{interface:secondwan,metric:4}]}");
        for(int state:new int[]{0,1,0}){
            Wan live=new Wan();
            live.read("repeater","get_status",new JSONObject("{signal:-69}"));
            live.read("kmwan","get_status",new JSONObject("{wan:{status_v4:1},wwan:{status_v4:"+state+"},tethering:{status_v4:1},modem_0001:{status_v4:0},secondwan:{status_v4:1}}"));
            live.glConfig(spitz);
            check(!live.needConfig());
            check(live.config().startsWith("Failover • wwan=1 • modem_0001=2"));
            check(live.select(null,0).frame==(state==0?536:new Radio().frame()));
            check(live.select(null,2).frame==live.select(null,0).frame);
        }
        Wan unknown=new Wan();
        unknown.read("kmwan","get_config",spitz);
        check(unknown.needConfig());
        Wan wan=new Wan();
        wan.read("repeater","get_status",new JSONObject("{signal:-67}"));
        wan.read("kmwan","get_status",new JSONObject("{wwan:{status_v4:0},modem_0001:{status_v4:0},wan:{status_v4:1}}"));
        check(wan.select(null,0).frame==540);
        check(wan.select(null,1).frame==537);
        check(wan.select(null,2).label.startsWith("Cellular"));
        wan.read("kmwan","get_config",new JSONObject("{mode:failover,wwan:{metric:1},modem_0001:{metric:2}}"));
        check(wan.select(null,0).frame==537);
        wan.read("kmwan","get_config",new JSONObject("{mode:balance}"));
        check(wan.select(null,1).frame==540);
        Wan wired=new Wan();
        wired.read("kmwan","get_status",new JSONObject("{secondwan:{status_v4:0}}"));
        check(wired.select(null,0).frame==541);
        Wan hierarchy=new Wan();
        hierarchy.read("kmwan","get_status",new JSONObject("{wan:{status_v4:1},modem_0001:{status_v4:0},wwan:{status_v4:0}}"));
        hierarchy.glConfig(new JSONObject("{mode:0,wan:{metric:3},wwan:{metric:1},modem_0001:{metric:2},secondwan:{metric:4}}"));
        hierarchy.select(null,0);
        check(hierarchy.links.order().equals(java.util.Arrays.asList("wwan","modem_0001","wan")));
        check(hierarchy.links.selected.equals("wwan")&&hierarchy.links.state.get("wan")==0);
        Wan custom=new Wan();
        custom.read("kmwan","get_status",new JSONObject("{foo:{status_v4:0},wan:{status_v4:1}}"));
        Wan.View guess=custom.select(null,0);
        check(custom.links.selected.equals("foo")&&custom.links.type("foo",guess.frame).equals("Other"));
        check(Links.map(guess,"Ethernet 2","Dock",null).frame==541);
        check(Links.map(guess,"Wi-Fi","",null).frame==534);
        check(Links.map(guess,"Ignore","",null).frame==6);
        check(Links.map(guess,"Automatic","",null)==guess);
        check(Links.map(guess,"Cellular","Mobile",null).label.startsWith("Mobile"));
        String links=LinkReport.read("kmwan",new JSONObject("{'interfaces':[{'interface':'modem_0001','status_v4':0,'status_v6':1},{'interface':'wwan','status_v4':1}]}"));
        check(links.contains("modem_0001 • IPv4 up / IPv6 down")&&links.contains("wwan • IPv4 down / IPv6 ?"));
        String sim=LinkReport.read("modem",new JSONObject("{'modems':[{'current_sim':1,'simcard':{'iccid':'secret','band':'LTE Band 4','signal':{'rsrp':-95}}}]}"));
        check(sim.contains("current_sim=1")&&sim.contains("rsrp=-95")&&!sim.contains("secret"));
        String wifi=LinkReport.read("repeater",new JSONObject("{'status':'connected','signal':-66,'ssid':'private','password':'secret'}"));
        check(wifi.contains("signal=-66")&&!wifi.contains("private")&&!wifi.contains("secret"));
        check(!nativeApi.verify("abc",true).contains("iwinfo"));
        Radio r=Radio.parse(new JSONObject("{'modems':[{'current_sim':2,'simcard':{'operator':'EE','band':'5G NR','signal':{'rsrp':-92}}}]}"));
        check(r.sim==2 && r.tech==4 && r.bars==4 && r.provider==1);
        check(r.frame()>=9 && r.frame()<534);
        r=Radio.parse(new JSONObject("{'modems':[{'simcard':{'band':'LTE Band 4','signal':{'rsrp':-102}}}]}"));
        check(r.tech==2 && r.bars==3 && r.provider==0 && r.sim==0);
        check(Radio.parse(new JSONObject("{'modems':[]}"))==null);
        check(Radio.parse(new JSONObject("{'modems':[{},{}]}"))==null);
        check(Radio.parse(new JSONObject("{'modems':[{}]}")).bars==6);
        for(int i=0;i<Radio.COUNT;i++){
            r.sim=i/175;r.tech=i/35%5;r.bars=i/5%7;r.provider=i%5;
            if(r.frame()!=i+9)throw new AssertionError();
        }
        System.out.println("525 live modem resource mappings passed");
        System.out.println(n+" RPC checks passed");
    }
}
