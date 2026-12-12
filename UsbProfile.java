package com.jdebardi.wankit;

final class UsbProfile {
    static String summary(String csq,String net){
        java.util.regex.Matcher m=java.util.regex.Pattern.compile("[+]CSQ: *([0-9]{1,2}),").matcher(csq==null?"":csq);
        int q=m.find()?Integer.parseInt(m.group(1)):99;
        String signal=q>31?"Signal unknown":"CSQ "+q+"/31";
        java.util.regex.Matcher tech=java.util.regex.Pattern.compile("[+]QNWINFO: *\"([^\"]+)\"").matcher(net==null?"":net);
        String mode=tech.find()?tech.group(1):"";
        return (mode.contains("LTE")?"4G":mode.matches("WCDMA|HSPA.*|UMTS")?"3G":
            mode.matches("GSM|EDGE|GPRS")?"2G":"Network unknown")+" • "+signal;
    }
    static boolean family(int vendor,int product){
        return vendor==0x2c7c && product==0x0125;
    }
    static boolean candidate(int vendor,int product,int id,int type,boolean in,boolean out){
        return family(vendor,product) && id==2 && type==255 && in && out;
    }
}
