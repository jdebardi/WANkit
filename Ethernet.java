package com.jdebardi.wankit;

import java.util.*;
import java.io.*;
import java.util.concurrent.TimeUnit;

final class Ethernet {
    // No input from the network or the UI enters this command.
    static final String SCRIPT=
        "PATH=/system/bin:/system/xbin; export PATH; [ \"$(id -u)\" = 0 ] || exit 1; echo ROOT\n"+
        "for n in /sys/class/net/*; do\n"+
        " [ \"$(cat \"$n/type\")\" = 1 ] || continue\n"+
        " [ -e \"$n/device\" ] || continue\n"+
        " [ ! -d \"$n/wireless\" ] && [ ! -d \"$n/phy80211\" ] || continue\n"+
        " dev=$(readlink -f \"$n/device\"); drv=$(readlink \"$n/device/driver\"); bus=$(readlink \"$n/device/subsystem\")\n"+
        " usb=-; while [ -n \"$dev\" ] && [ \"$dev\" != / ]; do\n"+
        " if [ -r \"$dev/idVendor\" ] && [ -r \"$dev/idProduct\" ]; then usb=$(cat \"$dev/idVendor\"):$(cat \"$dev/idProduct\"); break; fi\n"+
        " dev=$(dirname \"$dev\") || break; done\n"+
        " echo NET ${n##*/} ${bus##*/}:${drv##*/} \"$usb\" \"$(cat \"$n/carrier\")\"\n"+
        "done\n"+
        "for f in 4 6; do echo FAMILY $f; ip -$f route show table all | grep '^default '; done\n";

    static String token(String[] a,String key,String fallback){
        for(int i=0;i+1<a.length;i++)if(key.equals(a[i])&&a[i+1].matches("[a-zA-Z0-9_.:-]{1,40}"))return a[i+1];
        return fallback;
    }
    static String parse(String raw){
        if(!raw.startsWith("ROOT\n"))return "Root unavailable. Android network details shown above.";
        StringBuilder out=new StringBuilder();
        Map<String,StringBuilder> map=new LinkedHashMap<>();
        String family="";
        for(String line:raw.split("\n")){
            String[] a=line.trim().split("\\s+");
            if(line.matches("FAMILY [46]"))family="IPv"+a[1];
            if(line.startsWith("NET ")&&a.length>=4&&a[1].matches("[a-zA-Z0-9_.-]{1,16}")&&a[2].matches("[a-zA-Z0-9_.:-]{1,64}")){
                String usb=a[3].matches("(?i)[a-f0-9]{4}:[a-f0-9]{4}")?a[3]:"";
                String label=usb.equalsIgnoreCase("2c7c:0125")?"Quectel USB modem":
                    !usb.isEmpty()?"USB network device":a[2].matches("(platform|pci|mdio_bus):.*")?"Possible onboard Ethernet":"Hardware unconfirmed";
                String carrier=a.length<5?"":a[4].equals("1")?" • link up":a[4].equals("0")?" • link down":"";
                map.put(a[1],new StringBuilder(label+carrier+"\n"+a[2]+(usb.isEmpty()?"":" • "+usb)));
            }
            if(!family.isEmpty()&&line.startsWith("default ")){
                String dev=token(a,"dev","");
                if(dev.isEmpty())continue;
                StringBuilder info=map.computeIfAbsent(dev,k->new StringBuilder());
                if(info.length()>0)info.append("\n");
                info.append(family).append(" • table ").append(token(a,"table","main"))
                    .append(" • metric ").append(token(a,"metric","implicit"));
            }
        }
        for(String key:map.keySet())out.append("\n\n").append(key).append("   ").append(map.get(key));
        if(!raw.contains("\ndefault "))out.append("\nNo default routes returned by ip.");
        return out.toString().trim();
    }
    static String read(int method){
        Process p=null;
        try{
            p=(method==0?new ProcessBuilder("su","-c",SCRIPT):
                new ProcessBuilder("su","0","/system/bin/sh","-c",SCRIPT)).start();
            if(!p.waitFor(15,TimeUnit.SECONDS))return "Root inspection timed out.";
            BufferedReader in=new BufferedReader(new InputStreamReader(p.getInputStream()));
            StringBuilder raw=new StringBuilder();
            for(String line;(line=in.readLine())!=null&&raw.length()<32768;)raw.append(line).append('\n');
            return parse(raw.toString());
        }catch(Exception e){return "Root inspection unavailable.";}
        finally{if(p!=null&&p.isAlive())p.destroyForcibly();}
    }
}
