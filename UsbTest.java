package com.jdebardi.wankit;

import android.app.*;
import android.content.*;
import android.hardware.usb.*;
import android.os.*;
import android.widget.*;
import java.nio.charset.StandardCharsets;

final class UsbTest {
    private final Activity activity;
    private final Button button;
    private final TextView result;
    private final UsbManager manager;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private UsbDevice target;
    private boolean waiting;
    private final Runnable timeout=()->finishPermission(false);
    private final BroadcastReceiver receiver=new BroadcastReceiver(){
        public void onReceive(Context c,Intent i){finishPermission(true);}
    };
    UsbTest(Activity a,Button b,TextView t){
        activity=a;button=b;result=t;manager=a.getSystemService(UsbManager.class);
        button.setOnClickListener(v->start());
    }
    private void show(String s){result.setText(s);button.setEnabled(true);}
    private void start(){
        button.setEnabled(false);
        target=null;
        try{
            for(UsbDevice d:manager.getDeviceList().values()){
                if(!UsbProfile.family(d.getVendorId(),d.getProductId()))continue;
                if(target!=null){show("Connect only one Quectel modem for this test.");return;}
                target=d;
            }
            if(target==null){show("No Quectel 2c7c:0125 found.");return;}
            if(manager.hasPermission(target)){runTest();return;}
            String action=activity.getPackageName()+".USB."+java.util.UUID.randomUUID();
            IntentFilter filter=new IntentFilter(action);
            if(Build.VERSION.SDK_INT>=33)activity.registerReceiver(receiver,filter,Context.RECEIVER_NOT_EXPORTED);
            else activity.registerReceiver(receiver,filter);
            waiting=true;
            result.setText("Waiting for Android USB permission…");
            handler.postDelayed(timeout,60000);
            manager.requestPermission(target,PendingIntent.getBroadcast(activity,0,
                new Intent(action).setPackage(activity.getPackageName()),
                PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_ONE_SHOT));
        }catch(RuntimeException e){cancel();show("USB permission request failed.");}
    }
    void cancel(){
        if(!waiting)return;
        waiting=false;
        handler.removeCallbacks(timeout);activity.unregisterReceiver(receiver);
        show("USB test cancelled.");
    }
    private void finishPermission(boolean answered){
        if(!waiting)return;
        cancel();
        if(!answered){show("USB permission timed out.");return;}
        if(!manager.hasPermission(target)){show("USB permission denied or modem disconnected.");return;}
        runTest();
    }
    private void runTest(){
        button.setEnabled(false);result.setText("Testing Quectel interface 2…");
        UsbDevice d=target;
        new Thread(()->{
            String msg;
            try{msg=probe(d);}catch(RuntimeException e){msg="USB access failed or modem disconnected.";}
            String output=msg;
            handler.post(()->show(output));
        }).start();
    }
    private String probe(UsbDevice d){
        for(int i=0;i<d.getInterfaceCount();i++){
            UsbInterface f=d.getInterface(i);
            if(f.getAlternateSetting()!=0||f.getInterfaceSubclass()!=0||f.getInterfaceProtocol()!=0)continue;
            UsbEndpoint in=null,out=null;
            for(int j=0;j<f.getEndpointCount();j++){
                UsbEndpoint e=f.getEndpoint(j);
                if(e.getType()!=UsbConstants.USB_ENDPOINT_XFER_BULK)continue;
                if(e.getDirection()==UsbConstants.USB_DIR_IN)in=e;else out=e;
            }
            if(!UsbProfile.candidate(d.getVendorId(),d.getProductId(),f.getId(),f.getInterfaceClass(),in!=null,out!=null))continue;
            UsbDeviceConnection c=manager.openDevice(d);
            if(c==null)return "USB open failed.";
            try{
                if(!c.claimInterface(f,false))return "Cannot claim interface 2. Try the separate root serial test.";
                try{
                    if(query(c,in,out,"AT")==null)return "Interface 2 opened • no AT acknowledgement";
                    String csq=query(c,in,out,"AT+CSQ");
                    String net=query(c,in,out,"AT+QNWINFO");
                    return "Interface 2 • AT OK • "+UsbProfile.summary(csq,net);
                }finally{c.releaseInterface(f);}
            }finally{c.close();}
        }
        return "No matching interface 2 with bulk IN and OUT.";
    }
    private static String query(UsbDeviceConnection c,UsbEndpoint in,UsbEndpoint out,String cmd){
        byte[] request=(cmd+"\r").getBytes(StandardCharsets.US_ASCII);
        if(c.bulkTransfer(out,request,request.length,600)!=request.length)return null;
        byte[] bytes=new byte[1024];
        StringBuilder reply=new StringBuilder();
        long end=SystemClock.elapsedRealtime()+1800;
        while(SystemClock.elapsedRealtime()<end&&reply.length()<4096){
            int n=c.bulkTransfer(in,bytes,bytes.length,300);
            if(n<=0)continue;
            reply.append(new String(bytes,0,n,StandardCharsets.US_ASCII));
            String s=reply.toString();
            if(s.matches("(?s).*?(?:^|[\\r\\n])OK[\\r\\n].*"))return s;
            if(s.contains("ERROR"))return null;
        }
        return null;
    }
}
