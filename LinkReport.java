package com.jdebardi.wankit;
import java.util.Iterator;
import org.json.*;

// Allowlist individual radio fields. Never print the original response.
final class LinkReport {
    private final StringBuilder text=new StringBuilder();
    private int remaining=100;
    static String read(String service,JSONObject data){
        LinkReport r=new LinkReport();
        if(service.equals("kmwan"))r.links(data,"",0);
        if(service.equals("repeater")){
            r.fields(data,"status state connected signal rssi channel");
            r.fields(data.optJSONObject("sta"),"status state connected signal rssi channel");
        }
        if(service.equals("modem")){
            JSONArray modems=data.optJSONArray("modems");
            if(modems!=null)for(int i=0;i<Math.min(2,modems.length());i++){
                JSONObject m=modems.optJSONObject(i);
                if(m==null)continue;
                r.fields(m,"current_sim sim_slot slot network_type");
                JSONObject s=m.optJSONObject("simcard");
                if(s!=null){
                    r.fields(s,"slot sim_slot network_type mode band roaming");
                    r.fields(s.optJSONObject("signal"),"type network_type strength rsrp rsrq sinr rssi");
                }
            }
        }
        return r.text.toString();
    }
    private void fields(JSONObject obj,String keys){
        if(obj==null)return;
        for(String k:keys.split(" ")){
            if(obj.isNull(k))continue;
            String v=obj.optString(k,"").trim();
            if(v.matches("[a-zA-Z0-9 +./_-]{1,24}")&&!v.matches(".*[0-9]{7,}.*"))
                text.append("  ").append(k).append("=").append(v);
        }
    }
    private static String state(JSONObject o,String k){
        int v=o.optInt(k,-1);
        return v==0?"up":v==1?"down":"?";
    }
    private void links(Object raw,String key,int depth){
        if(depth>5||--remaining<0)return;
        if(raw instanceof JSONArray){
            JSONArray list=(JSONArray)raw;
            for(int i=0;i<list.length()&&remaining>0;i++)links(list.opt(i),key,depth+1);
        }else if(raw instanceof JSONObject){
            JSONObject o=(JSONObject)raw;
            fields(o,"mode active_interface active_wan active_v4");
            if(o.has("metric")||o.has("priority"))fields(o,"interface name ifname metric priority");
            if(o.has("status_v4")||o.has("status_v6")){
                String id=o.optString("interface",o.optString("ifname",o.optString("name",key)));
                if(!id.matches("(wan|wwan|modem|eth|tethering|repeater|usb|secondwan)[a-zA-Z0-9_.-]{0,16}"))id="link";
                text.append("\n").append(id).append(" • IPv4 ").append(state(o,"status_v4"))
                    .append(" / IPv6 ").append(state(o,"status_v6"));
                fields(o,"active");
                return;
            }
            Iterator<String> it=o.keys();
            while(it.hasNext()&&remaining>0){
                String k=it.next();
                links(o.opt(k),k,depth+1);
            }
        }
    }
}
