package com.jdebardi.wankit;
import org.json.*;
import java.util.*;

final class OpenRoutes {
    private JSONObject best;
    private final Map<String,JSONObject> defaults=new HashMap<>();
    private long metric=Long.MAX_VALUE;
    private boolean tied;
    private int signal;
    private boolean station;
    private final StringBuilder report=new StringBuilder();

    OpenRoutes(JSONArray list){
        for(int i=0;i<list.length();i++){
            JSONObject o=list.optJSONObject(i);
            if(o==null||!o.optBoolean("up"))continue;
            JSONArray routes=o.optJSONArray("route");
            if(routes==null)continue;
            for(int j=0;j<routes.length();j++){
                JSONObject r=routes.optJSONObject(j);
                if(r==null||!"0.0.0.0".equals(r.optString("target"))||r.optInt("mask",-1)!=0)continue;
                long m=r.optLong("metric",o.optLong("metric",0));
                String table=r.optString("table","main");
                String source=r.optString("source","");
                boolean main=table.matches("main|254|0")&&source.matches("|0[.]0[.]0[.]0/0")
                        &&r.optString("type","unicast").matches("unicast|1")&&m>=0;
                String name=o.optString("interface","");
                report.append("\n").append(name.matches("[a-zA-Z0-9_.-]{1,24}")?name:"interface")
                    .append(" • IPv4 default • metric ").append(m).append(main?"":" • policy/other");
                if(!main)continue;
                defaults.put(name,o);
                if(m<metric){metric=m;best=o;tied=false;}
                else if(m==metric&&best!=o)tied=true;
            }
        }
    }
    String device(){
        if(best==null||tied)return "";
        String dev=best.optString("l3_device",best.optString("device",""));
        return dev.matches("[a-zA-Z0-9_.-]{1,15}")?dev:"";
    }
    void wireless(JSONObject radios){
        Iterator<String> keys=radios.keys();
        while(keys.hasNext()){
            JSONObject radio=radios.optJSONObject(keys.next());
            JSONArray list=radio==null?null:radio.optJSONArray("interfaces");
            if(list==null)continue;
            for(int i=0;i<list.length();i++){
                JSONObject iface=list.optJSONObject(i);
                if(iface==null||!device().equals(iface.optString("ifname")))continue;
                JSONObject cfg=iface.optJSONObject("config");
                if(cfg!=null&&"sta".equals(cfg.optString("mode")))station=true;
            }
        }
    }
    void info(JSONObject data){
        String mode=data.optString("mode","").toLowerCase(Locale.ROOT);
        if(mode.matches("client|sta|station"))station=true;
        if(station)signal=data.optInt("signal",0);
    }
    String report(){return report.length()==0?"\nNo IPv4 default routes reported":report.toString();}
    Wan.View select(Radio radio,boolean failover,boolean balance,Map<String,Integer> metrics){
        if(defaults.size()>1&&balance)return new Wan.View(540,"Load balance • multiple defaults");
        if(defaults.size()>1&&failover&&metrics.keySet().containsAll(defaults.keySet())){
            String winner=null;
            long lowest=Long.MAX_VALUE;
            for(String id:defaults.keySet()){
                int m=metrics.get(id);
                if(m<lowest){lowest=m;winner=id;}
                else if(m==lowest)winner=null;
            }
            if(winner==null)return new Wan.View(540,"Equal failover metrics");
            OpenRoutes chosen=new OpenRoutes(new JSONArray().put(defaults.get(winner)));
            if(best==chosen.best){chosen.signal=signal;chosen.station=station;}
            return chosen.describe(radio," • inferred from failover order and default routes");
        }
        return select(radio);
    }
    Wan.View select(Radio radio){
        if(best==null)return new Wan.View(6,"No main IPv4 default reported");
        if(tied)return new Wan.View(540,"Equal IPv4 default metrics");
        return describe(radio," • inferred from default route, metric "+metric);
    }
    private Wan.View describe(Radio radio,String why){
        String name=best.optString("interface",""),dev=device(),proto=best.optString("proto","");

        if(proto.matches("qmi|mbim|ncm|3g|modemmanager|quectel|gobinet")||
                name.matches("modem(_[0-9]+)?|cellular|lte|5g")||dev.matches("wwan[0-9]+|rmnet.*|qmimux.*"))
            return new Wan.View(radio==null?new Radio().frame():radio.frame(),"Cellular"+why);
        if(station||name.matches("wwan|repeater")||dev.matches("wlan.*|phy.*-sta.*|apcli.*"))
            return Wan.wifi(signal,why);
        if(name.matches("secondwan|wan2"))return new Wan.View(541,"Ethernet 2"+why);
        if(dev.matches("eth[0-9]+([.][0-9]+)?|wan[0-9]*([.][0-9]+)?")||name.matches("wan|wan1")&&proto.matches("dhcp|static|pppoe"))
            return new Wan.View(539,"Ethernet 1"+why);
        return new Wan.View(6,"Unknown uplink type"+why);
    }
}
