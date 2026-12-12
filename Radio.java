package com.jdebardi.wankit;

import java.util.Locale;
import org.json.*;

final class Radio {
    int sim,tech,bars=6,provider;
    String name="",metric="Signal unknown";
    static final String[] TECH={"Cellular","3G","4G","4G+","5G"};
    static final int COUNT=3*5*7*5;
    int frame(){return 9+(((sim*5+tech)*7+bars)*5+provider);}
    String label(){
        return (sim==0?"":"SIM "+sim+" • ")+TECH[tech]+(name.isEmpty()?"":" • "+name)
                +" • "+metric+(bars==6?"":" • "+bars+"/5");
    }
    private static String value(JSONObject o,String... keys){
        if(o!=null)for(String k:keys){
            if(o.isNull(k))continue;
            String v=o.optString(k,"").trim();
            if(v.matches("[a-zA-Z0-9 +./_&-]{1,32}")&&!v.matches(".*[0-9]{7,}.*"))return v;
        }
        return "";
    }
    static Radio parse(JSONObject data){
        JSONArray list=data.optJSONArray("modems");
        if(list==null||list.length()!=1)return null;
        JSONObject m=list.optJSONObject(0);
        if(m==null)return null;
        return fields(m);
    }
    static Radio sample(JSONObject data){
        Object samples=data.opt("signals");
        if(samples==null)samples=data.opt("signal");
        if(samples instanceof JSONArray){
            JSONArray list=(JSONArray)samples;
            if(list.length()!=1||list.optJSONObject(0)==null)return null;
            return fields(list.optJSONObject(0));
        }
        return fields(data.optJSONObject("signals")==null?data:data.optJSONObject("signals"));
    }
    static Radio fields(JSONObject m){
        Radio r=new Radio();
        JSONObject s=m.optJSONObject("simcard");
        if(s==null)s=m;
        JSONObject signal=s.optJSONObject("signal");
        if(signal==null)signal=m.optJSONObject("signal");
        if(signal==null)signal=s;
        String id=value(m,"current_sim","sim_slot","slot");
        if(id.isEmpty())id=value(s,"slot","sim_slot","sim_id");
        if(id.matches("(?i)(sim *)?[12]"))r.sim=id.endsWith("1")?1:2;
        String band=(value(s,"band")+" "+value(s,"network_type","access_technology","rat","mode","network")
                +" "+value(signal,"network_type","type","mode")+" "+value(m,"network_type","mode")).toUpperCase(Locale.ROOT);
        if(band.contains("5G")||band.contains("NR5")||band.matches(".*\\bNR\\b.*"))r.tech=4;
        else if(band.contains("LTE-A")||band.contains("4G+"))r.tech=3;
        else if(band.contains("LTE")||band.contains("4G"))r.tech=2;
        else if(band.contains("3G")||band.contains("WCDMA")||band.contains("HSPA"))r.tech=1;
        r.name=value(s,"spn","operator","carrier","operator_name","isp");
        if(r.name.isEmpty())r.name=value(m,"spn","operator","carrier","operator_name");
        String carrier=r.name.toUpperCase(Locale.ROOT);
        if(carrier.equals("EE")||carrier.equals("EE UK"))r.provider=1;
        else if(carrier.startsWith("VODAFONE"))r.provider=2;
        else if(carrier.equals("O2")||carrier.equals("O2 UK")||carrier.equals("O2-UK"))r.provider=3;
        else if(carrier.equals("3")||carrier.equals("THREE")||carrier.equals("THREE UK"))r.provider=4;
        double db=signal.optDouble("rsrp",Double.NaN);
        if(db>=-156 && db<=-31){
            r.metric=Math.round(db)+" dBm RSRP";
            r.bars=db>=-85?5:db>=-95?4:db>=-105?3:db>=-115?2:1;
        }else{
            int n=signal.optInt("bars",-1);
            if(n>=0&&n<=5){r.bars=n;r.metric="Reported bars";}
        }
        return r;
    }
}
