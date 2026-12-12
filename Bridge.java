package com.oceanlink.wanprobe;

import android.net.LocalSocket;
import android.net.LocalSocketAddress;
import java.io.*;
import java.util.concurrent.*;

final class Bridge implements Closeable {
    private Process process;
    private LocalSocket socket;
    private InputStream in;
    private OutputStream out;
    private final StringBuilder errors=new StringBuilder();
    private static final ScheduledExecutorService timer=Executors.newSingleThreadScheduledExecutor();
    String name;
    static final String[] methods={"su -c","su 0 sh -c","ADB helper","Notifications"};

    static String implementation(){
        String path=System.getenv("PATH");
        if(path!=null) for(String folder:path.split(":")){
            File binary=new File(folder,"su");
            if(binary.canExecute()){
                String label=binary.getAbsolutePath();
                try{label=binary.getCanonicalPath();}catch(IOException ignored){}
                return "su executable • "+label;
            }
        }
        return "su not visible on the app PATH. Testing execution.";
    }
    void open(int method,String path)throws Exception{
        name=methods[method];
        if(method==2){
            socket=new LocalSocket();
            socket.connect(new LocalSocketAddress(Frames.SOCKET));
            if(socket.getPeerCredentials().getUid()!=0)throw new SecurityException("Unexpected helper UID");
            socket.setSoTimeout(4000);
            in=socket.getInputStream();out=socket.getOutputStream();
        }else{
            if(!path.matches("/[a-zA-Z0-9_./=+~-]+"))throw new IOException("Invalid APK path");
            String cmd="CLASSPATH="+path+" /system/bin/app_process /system com.oceanlink.wanprobe.Helper";
            process=(method==0?new ProcessBuilder("su","-c",cmd):
                new ProcessBuilder("su","0","/system/bin/sh","-c",cmd)).start();
            in=process.getInputStream();out=process.getOutputStream();
            new Thread(()->{
                try(BufferedReader r=new BufferedReader(new InputStreamReader(process.getErrorStream()))){
                    for(String s;(s=r.readLine())!=null;)synchronized(errors){
                        if(errors.length()<400)errors.append(s).append(' ');
                    }
                }catch(IOException ignored){}
            }).start();
        }
    }
    void display(int frame,boolean first)throws Exception{
        if(!Frames.valid(frame))throw new IOException("Invalid frame");
        ScheduledFuture<?> deadline=timer.schedule(()->{
            if(process!=null)process.destroyForcibly();
            else close();
        },first?18:5,TimeUnit.SECONDS);
        try{
            out.write(65+frame/26);out.write(65+frame%26);out.flush();
            if(in.read()!=65+frame/26 || in.read()!=65+frame%26)throw new IOException("No SystemUI acknowledgement");
        }finally{deadline.cancel(false);}
    }
    String error(Exception e){
        synchronized(errors){return name+" • "+e.toString()+" "+errors.toString().trim();}
    }
    public void close(){
        if(out!=null)try{out.close();}catch(IOException ignored){}
        if(socket!=null)try{socket.close();}catch(IOException ignored){}
        if(process!=null)timer.schedule(()->{if(process.isAlive())process.destroyForcibly();},2,TimeUnit.SECONDS);
    }
}
