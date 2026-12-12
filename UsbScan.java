package com.jdebardi.wankit;

import android.content.Context;
import android.hardware.usb.*;
import java.util.Locale;

final class UsbScan {
    static boolean detected(Context context){
        UsbManager manager=context.getSystemService(UsbManager.class);
        if(manager==null)return false;
        try{
            for(UsbDevice device:manager.getDeviceList().values())
                if(UsbProfile.family(device.getVendorId(),device.getProductId()))return true;
        }catch(SecurityException denied){return false;}
        return false;
    }
    static String read(Context context){
        UsbManager manager=context.getSystemService(UsbManager.class);
        if(manager==null)return "USB host service unavailable.";
        StringBuilder report=new StringBuilder();
        boolean found=false;
        try {
            for(UsbDevice device:manager.getDeviceList().values()){
                int vendor=device.getVendorId(),product=device.getProductId();
                report.append(String.format(Locale.ROOT,"%04x:%04x",vendor,product));
                if(UsbProfile.family(vendor,product)) report.append(" • Quectel EG25-G / EC25 family");
                else if(vendor==0x2c7c) report.append(" • Quectel");
                report.append("\n");
                for(int i=0;i<device.getInterfaceCount();i++){
                    UsbInterface face=device.getInterface(i);
                    boolean in=false,out=false;
                    for(int j=0;j<face.getEndpointCount();j++){
                        UsbEndpoint ep=face.getEndpoint(j);
                        if(ep.getType()!=UsbConstants.USB_ENDPOINT_XFER_BULK)continue;
                        if(ep.getDirection()==UsbConstants.USB_DIR_IN)in=true;
                        else out=true;
                    }
                    report.append(String.format(Locale.ROOT,"  #%d  %02x/%02x/%02x",face.getId(),
                        face.getInterfaceClass(),face.getInterfaceSubclass(),face.getInterfaceProtocol()));
                    if(in)report.append(" IN");
                    if(out)report.append(" OUT");
                    if(UsbProfile.candidate(vendor,product,face.getId(),face.getInterfaceClass(),in,out)){
                        report.append(" • possible AT port");
                        found=true;
                    }
                    report.append("\n");
                }
            }
        }catch(RuntimeException e){return "USB inventory unavailable. Try scanning again while parked.";}
        if(report.length()==0)return "No USB devices visible to Android apps.";
        return report.append(found?"Possible modem control interface. Use the one-time test to check access.":
            "No recognised AT port. Ethernet alone does not identify the modem.").toString();
    }
}
