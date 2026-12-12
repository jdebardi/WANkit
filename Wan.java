package com.jdebardi.wankit;
import org.json.*;
import java.util.*;

final class Wan {
    static final String[] choices={"Automatic","Wi-Fi first","Modem first"};
    static final class View {
        final int frame;
        final String label;
        View(int frame,String label){this.frame=frame;this.label=label;}
    }
    private final Set<String> up=new HashSet<>(),active=new HashSet<>();
    private final Map<String,Integer> metrics=new HashMap<>();
    private boolean seen,unknown,balanced,failover;
    private int remaining=300,signal;
    // GL-X3000 returns numeric mode in the native RPC, distinct from UCI.
    void glConfig(JSONObject data){
        JSONObject nested=data.optJSONObject("config");
        String mode=data.optString("mode",nested==null?"":nested.optString("mode",""));
        if("0".equals(mode))failover=true;
        read("kmwan","get_config",data);
    }
    void read(String service,String method,JSONObject data){
        if(service.equals("repeater")){
            JSONObject sta=data.optJSONObject("sta");
            signal=data.optInt("signal",data.optInt("rssi",sta==null?0:sta.optInt("signal",sta.optInt("rssi",0))));
        }
        if(service.equals("kmwan"))walk(data,"",0,method.equals("get_status"));
    }
    private void walk(Object value,String key,int depth,boolean status){
        if(--remaining<0||depth>6){unknown=true;return;}
        if(value instanceof JSONArray){
            JSONArray list=(JSONArray)value;
            for(int i=0;i<list.length()&&remaining>=0;i++)walk(list.opt(i),key,depth+1,status);
        }else if(value instanceof JSONObject){
            JSONObject o=(JSONObject)value;
            String mode=o.optString("mode","").toLowerCase(Locale.ROOT).replaceAll("[ _-]","");
            if(key.equals("global")||"global".equals(o.optString(".type")))
                disabled|=o.optInt("enable",1)==0||!o.optBoolean("enable",true);
            balanced|=mode.contains("balance")||mode.equals("balancing");
            failover|=mode.equals("failover");
            String id=o.optString("interface",o.optString("ifname",o.optString("name",key)));
            int metric=o.optInt("metric",-1);
            if(metric>=0&&metrics.containsKey(id)&&metrics.get(id)!=metric)unknown=true;
            if(metric>=0)metrics.put(id,metric);
            if(status){
                for(String k:new String[]{"active_interface","active_wan","active_v4"}){
                    if(o.opt(k) instanceof String)active.add(o.optString(k));
                }
                if(o.has("status_v4")||o.has("status_v6")){
                    seen=true;
                    int state=o.optInt("status_v4",-1);
                    if(state==0)up.add(id);
                    else if(state!=1)unknown=true;
                    if(o.optBoolean("active",false)||o.optInt("active",0)==1)active.add(id);
                    links.add(id,state==0?1:state==1?0:-1);
                    if(!links.state.containsKey(id))unknown=true;
                }
            }
            Iterator<String> it=o.keys();
            while(it.hasNext()&&remaining>=0){
                String k=it.next(); Object v=o.opt(k);
                if(v instanceof JSONObject||v instanceof JSONArray)walk(v,k,depth+1,status);
            }
        }
    }
    final Links links=new Links();
    OpenRoutes routes;
    boolean disabled;
    void prepareRoutes(){
        if(routes!=null&&!disabled)routes.prepare(failover,balanced,metrics);
    }
    boolean needConfig(){return !balanced&&(!failover||metrics.isEmpty()||!metrics.keySet().containsAll(up));}
    String config(){
        List<String> ids=new ArrayList<>();
        for(String id:metrics.keySet())if(id.matches("wan|wwan|secondwan|tethering|modem(_[0-9]+)?"))ids.add(id);
        Collections.sort(ids,(a,b)->Integer.compare(metrics.get(a),metrics.get(b)));
        StringBuilder line=new StringBuilder(disabled?"Disabled":balanced?"Load balance":failover?"Failover":"Mode unknown");
        for(String id:ids)line.append(" • ").append(id).append("=").append(metrics.get(id));
        return line.toString();
    }
    View select(Radio radio,int choice){
        links.selected="";
        links.mode=disabled?"Disabled":balanced?"Load balance":failover?"Failover":"IPv4";
        links.rank.putAll(metrics);
        for(String key:metrics.keySet())if(!links.state.containsKey(key)&&key.matches("wan|wwan|tethering|secondwan|modem_[0-9]+"))links.add(key,-1);
        View result=resolve(radio,choice);
        if(!seen&&routes!=null)routes.inventory(links,result.frame);
        return result;
    }
    private View resolve(Radio radio,int choice){
        if(disabled)return routes==null?new View(6,"Multi-WAN disabled"):routes.select(radio);
        if(!seen&&routes!=null)return routes.select(radio,failover,balanced,metrics);
        if(!seen||unknown||remaining<0)return new View(6,"IPv4 WAN status incomplete");
        if(up.isEmpty())return new View(7,"No IPv4 WAN up");
        String id=null,reason="only IPv4 link up";
        if(up.size()==1)id=up.iterator().next();
        else if(balanced||active.size()>1)return new View(540,"Multiple IPv4 WANs • no single route");
        else if(!active.isEmpty()){
            id=active.iterator().next();
            if(!up.contains(id))return new View(540,"Conflicting WAN status");
            reason="router reports active";
        }else if(failover&&metrics.keySet().containsAll(up)){
            int best=Integer.MAX_VALUE;
            for(String link:up){
                int m=metrics.get(link);
                if(m<best){best=m;id=link;}
                else if(m==best)id=null;
            }
            reason="inferred from failover metric";
        }else if(choice!=0&&up.size()==2&&up.contains("wwan")){
            for(String link:up)if(link.startsWith("modem"))id=choice==1?"wwan":link;
            reason="inferred from your priority";
        }
        if(id==null)return new View(540,"Multiple IPv4 links up • priority unknown");
        links.selected=id;
        String suffix=" • "+reason;
        if(id.equals("wwan")){
            return wifi(signal,suffix);
        }
        if(id.equals("wan")||id.equals("secondwan"))
            return new View(id.equals("wan")?539:541,"Ethernet "+(id.equals("wan")?"1":"2")+suffix);
        if(id.startsWith("modem"))return new View(radio==null?new Radio().frame():radio.frame(),"Cellular"+suffix);
        return new View(6,(id.equals("tethering")?"Tethering":"Unknown uplink type")+suffix);
    }
    static View wifi(int signal,String suffix){
            boolean known=signal<0&&signal>=-127;
            int level=!known?0:signal>=-55?4:signal>=-67?3:signal>=-75?2:1;
            return new View(534+level,"Wi-Fi repeater"+(known?" "+signal+" dBm":"")+suffix);
    }
}
