package com.jdebardi.wankit;
import java.util.*;

final class Links {
    static final String[] types={"Automatic","Wi-Fi","Cellular","Ethernet 1","Ethernet 2","USB tethering","Satellite","VPN","Other","Ignore"};
    final Map<String,Integer> state=new LinkedHashMap<>(),rank=new HashMap<>();
    String selected="",mode="IPv4";
    void add(String id,int health){
        if(id.matches("[a-zA-Z0-9_.-]{1,32}")&&!id.matches("loopback|lan|guest|lo|.*_6|wan6|wwan6"))state.put(id,health);
    }
    List<String> order(){
        List<String> ids=new ArrayList<>(state.keySet());
        Collections.sort(ids,Comparator.comparingInt(k->rank.getOrDefault(k,Integer.MAX_VALUE)));
        return ids;
    }
    String type(String id,int frame){
        if(id.equals(selected)){
            if(frame>=534&&frame<=538)return types[1];
            if(frame>=9&&frame<534)return types[2];
            if(frame==539||frame==541)return types[frame==539?3:4];
        }
        if(id.matches("wwan|repeater"))return types[1];
        if(id.matches("modem(_[0-9]+)*|lte|cellular|5g"))return types[2];
        if(id.matches("wan|wan1"))return types[3];
        if(id.matches("secondwan|wan2"))return types[4];
        if(id.equals("tethering"))return types[5];
        return types[8];
    }
    static Wan.View map(Wan.View original,String type,String name,Radio radio){
        if(original==null||type.equals("Automatic")&&name.isEmpty())return original;
        int f=original.frame;
        if(type.equals("Ignore"))return new Wan.View(6,"Selected interface hidden");
        if(type.equals("Wi-Fi")&&(f<534||f>538))f=534;
        if(type.equals("Cellular")&&(f<9||f>=534))f=radio==null?new Radio().frame():radio.frame();
        if(type.equals("Ethernet 1"))f=539;
        if(type.equals("Ethernet 2"))f=541;
        if(type.matches("Other|VPN|Satellite|USB tethering"))f=6;
        int split=original.label.indexOf(" • ");
        return new Wan.View(f,(name.isEmpty()?type:name)+(split<0?"":original.label.substring(split)));
    }
}
