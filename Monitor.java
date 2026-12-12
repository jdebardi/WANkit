package com.oceanlink.wanprobe;

import android.content.*;
import android.net.Network;
import android.os.*;
import java.util.*;
import java.util.concurrent.*;
import java.security.GeneralSecurityException;
import javax.net.ssl.SSLException;
import org.json.JSONException;

final class Monitor implements Gateway.Listener {
    private static Monitor instance;
    static Monitor get(Context context) {
        if(instance==null) instance=new Monitor(context.getApplicationContext());
        return instance;
    }
    final SharedPreferences prefs;
    final Gateway watcher;
    final Handler ui=new Handler(Looper.getMainLooper());
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Set<Runnable> listeners=new HashSet<>();
    private Network network;
    String gateway="",transport="",ip="",candidate="",status="Tap Test connection to discover the router.";
    String trusted, fixed;
    boolean auto,busy,background;
    private boolean paused;
    private volatile int generation;
    private String session;
    private final Runnable retry=()->run(null);

    private Monitor(Context context) {
        prefs=context.getSharedPreferences("router",0);
        trusted=prefs.getString("pin","");
        fixed=prefs.getString("fixed","");
        auto=prefs.getBoolean("auto",true);
        watcher=new Gateway(context,this);
    }
    void attach(Runnable listener) {
        listeners.add(listener);
        if(listeners.size()==1) watcher.start();
        listener.run();
    }
    void detach(Runnable listener) {
        listeners.remove(listener);
        if(listeners.isEmpty()){
            watcher.stop();
            reset();
            network=null;
            gateway=ip=transport="";
            status="Monitoring stopped.";
        }
    }
    void publish(){ for(Runnable r:new HashSet<>(listeners)) r.run(); }
    private void reset(){
        generation++;
        ui.removeCallbacks(retry);
        busy=false;
        candidate="";
        session=null;
    }
    public void route(Network n,String gw,String link) {
        String next=Address.target(auto,fixed,gw);
        if(Objects.equals(n,network) && gateway.equals(gw) && next.equals(ip) && link.equals(transport)) return;
        network=n; gateway=gw; transport=link; ip=next;
        restart();
    }
    void configure(boolean dynamic,String manual) {
        auto=dynamic;
        fixed=manual;
        prefs.edit().putBoolean("auto",auto).putString("fixed",fixed).apply();
        ip=Address.target(auto,fixed,gateway);
        restart();
    }
    private void restart() {
        reset();
        if(network==null || ip.isEmpty()) status="Waiting for a local network and router address.";
        else if(trusted.isEmpty() || paused) status="Tap Test connection to check HTTPS and the router API.";
        else {status="Checking router…";ui.postDelayed(retry,500);}
        publish();
    }
    void forget(){
        reset();
        trusted="";
        paused=false;
        prefs.edit().remove("pin").remove("secret").apply();
        worker.execute(()->{try{Vault.clear();}catch(Exception ignored){}});
        status="Router and saved sign-in removed.";
        publish();
    }
    void test(){paused=false;run(null);}
    void approve(String expected,String password) {
        if(expected.isEmpty() || !expected.equals(candidate) || busy) return;
        paused=false;
        run(password);
    }
    private void run(String password) {
        if(network==null || ip.isEmpty() || busy || listeners.isEmpty()) return;
        ui.removeCallbacks(retry);
        busy=true;
        int token=++generation;
        String host=ip, pin=password==null?trusted:candidate, previous=session;
        String secret=prefs.getString("secret","");
        Network lan=network;
        candidate="";
        status="Checking "+host+"…";
        publish();
        worker.execute(()->{
            try {
                // Reuse the session without requesting a fresh nonce each interval.
                if(password==null && previous!=null && !pin.isEmpty()){
                    try {
                        new Router(lan,host,pin).verify(previous);
                        ui.post(()->{
                            if(token==generation) finish("Connected • certificate and sign-in verified",30000);
                        });
                        return;
                    } catch(SSLException | Router.Rejected reconnect) {
                        // Recheck the identity before starting another login.
                    }
                }
                Router probe=new Router(lan,host,null);
                probe.challenge();
                if(token!=generation) return;
                String seen=probe.seen;
                if(!Address.matches(pin,seen)){
                    ui.post(()->{
                        if(token!=generation) return;
                        candidate=seen;
                        session=null;
                        finish(trusted.isEmpty()?"GL.iNet-compatible API found. Review the certificate.":
                                "Unfamiliar certificate. Sign-in blocked.",0);
                    });
                    return;
                }
                Router client=new Router(lan,host,pin);
                if(token!=generation) return;
                final String valid=client.login(password==null?Vault.read(pin,secret):password);
                if(token!=generation) return;
                client.verify(valid);
                ui.post(()->{
                    if(token!=generation) return;
                    if(password!=null){
                        try {
                            String encrypted=Vault.save(pin,password);
                            prefs.edit().putString("pin",pin).putString("secret",encrypted).apply();
                            trusted=pin;
                        } catch(Exception e){finish("Could not save sign-in in Android Keystore.",0);return;}
                    }
                    session=valid;
                    finish("Connected • certificate and sign-in verified",30000);
                });
            } catch(Exception e){
                ui.post(()->{
                    if(token!=generation) return;
                    session=null;
                    if(e instanceof Router.Rejected){
                        paused=true;
                        candidate=pin;
                        finish("Sign-in or status request rejected. Check the password or forget the router to pair again.",0);
                    } else if(e instanceof SSLException)
                        finish("HTTPS verification failed. No HTTP fallback. Check the router certificate and local HTTPS settings.",30000);
                    else if(e instanceof Router.Protocol || e instanceof JSONException)
                        finish("No compatible GL.iNet API response on HTTPS /rpc.",60000);
                    else if(e instanceof GeneralSecurityException)
                        finish("Unsupported login challenge or unavailable Keystore. Check firmware or pair again.",0);
                    else finish("Cannot reach HTTPS on port 443. Check the IP and local admin access. HTTP sign-in is blocked.",30000);
                });
            }
        });
    }
    private void finish(String text,int delay){
        busy=false;
        status=text;
        publish();
        if(delay>0 && !trusted.isEmpty() && !paused && !listeners.isEmpty()) ui.postDelayed(retry,delay);
    }
}
