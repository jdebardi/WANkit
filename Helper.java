package com.jdebardi.wankit;

import android.net.LocalServerSocket;
import android.net.LocalSocket;
import android.os.IBinder;
import java.io.*;
import java.lang.reflect.Method;

/** Fixed display protocol. No shell text, file paths or resource IDs from clients. */
public final class Helper {
    private final Object bar;
    private final Method set,remove;
    private static final String SIGNAL="wankit", SPN="wankit_spn";
    private Helper() throws Exception {
        IBinder binder=(IBinder)Class.forName("android.os.ServiceManager")
            .getMethod("getService",String.class).invoke(null,"statusbar");
        String api="com.android.internal.statusbar.IStatusBarService";
        bar=Class.forName(api+"$Stub").getMethod("asInterface",IBinder.class).invoke(null,binder);
        Class<?> type=Class.forName(api);
        set=type.getMethod("setIcon",String.class,String.class,int.class,int.class,String.class);
        remove=type.getMethod("removeIcon",String.class);
    }
    private void icon(String slot,int resource,String label)throws Exception{
        if(resource==0)remove.invoke(bar,slot);
        else set.invoke(bar,slot,"com.jdebardi.wankit",resource,0,label);
    }
    private volatile long last;
    private int previous;
    private synchronized void apply(int i)throws Exception{
        if(i==0||previous==0||Frames.family(previous)!=Frames.family(i)){
            remove.invoke(bar,SPN);
            remove.invoke(bar,SIGNAL);
        }
        previous=i;
        last=android.os.SystemClock.elapsedRealtime();
        if(i!=0){
            icon(SIGNAL,Frames.signal[i],Frames.titles[i]);
            icon(SPN,Frames.spn[i],Frames.titles[i]);
        }
    }
    private synchronized void expire(){
        if(previous!=0&&android.os.SystemClock.elapsedRealtime()-last>55000)clear();
    }
    private synchronized void clear(){
        if(previous==0)return;
        previous=0;
        for(String slot:new String[]{SPN,SIGNAL})try{remove.invoke(bar,slot);}catch(Exception ignored){}
    }
    private void serve(InputStream in,OutputStream out)throws Exception{
        try{
            for(int hi;(hi=in.read())!=-1;){
                int lo=in.read();
                if(hi<65||hi>91||lo<65||lo>90)break;
                int i=(hi-65)*26+lo-65;
                if(!Frames.valid(i))break;
                apply(i);
                out.write(hi);out.write(lo);out.flush();
            }
        }finally{clear();}
    }
    public static void main(String[] args)throws Exception{
        if(android.os.Process.myUid()!=0)throw new SecurityException("Root unavailable");
        Helper h=new Helper();
        Thread expiry=new Thread(()->{
            while(true){
                try{Thread.sleep(5000);}catch(InterruptedException e){return;}
                h.expire();
            }
        });
        expiry.setDaemon(true);expiry.start();
        Runtime.getRuntime().addShutdownHook(new Thread(h::clear));
        if(args.length==0){h.serve(System.in,System.out);return;}
        int uid=Integer.parseInt(args[0]);
        if(uid<10000)throw new SecurityException("Invalid app UID");
        try(LocalServerSocket server=new LocalServerSocket(Frames.SOCKET)){
            System.out.println("Ready. Select ADB helper on the head unit. Keep this terminal open.");
            while(true){
                try(LocalSocket peer=server.accept()){
                    if(peer.getPeerCredentials().getUid()!=uid)continue;
                    peer.setSoTimeout(45000);
                    h.serve(peer.getInputStream(),peer.getOutputStream());
                }catch(Exception e){System.err.println(e);}
            }
        }
    }
}
