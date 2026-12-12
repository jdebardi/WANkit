package com.oceanlink.wanprobe;

final class Address {
    static boolean valid(String ip) {
        String[] fields=ip.split("[.]",-1);
        if(fields.length!=4) return false;
        for(String f:fields)
            if(!f.matches("0|[1-9][0-9]{0,2}") || Integer.parseInt(f)>255) return false;
        int first=Integer.parseInt(fields[0]);
        return first>0 && first!=127 && first<224 && !ip.equals("169.254.169.254");
    }
    static String target(boolean auto,String fixed,String gateway) {
        String ip=auto?gateway:fixed;
        return valid(ip)?ip:"";
    }
    static boolean matches(String trusted,String seen) {
        return trusted!=null && !trusted.isEmpty() && trusted.equals(seen);
    }
}
