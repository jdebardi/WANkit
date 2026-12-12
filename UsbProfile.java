package com.oceanlink.wanprobe;

final class UsbProfile {
    static boolean family(int vendor,int product){
        return vendor==0x2c7c && product==0x0125;
    }
    static boolean candidate(int vendor,int product,int id,int type,boolean in,boolean out){
        return family(vendor,product) && id==2 && type==255 && in && out;
    }
}
