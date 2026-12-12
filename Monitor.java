package com.jdebardi.wankit;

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
    int mode;
    Api api,custom;
    Radio radio;
    private final SharedPreferences placementPrefs;
    private int revision=-1;
    String hardware="",usbReading="";
    boolean direct,identifying;
    boolean enabled(){return prefs.getBoolean("usbLive",false);}
    void enableUsb(boolean on){prefs.edit().putBoolean("usbLive",on).apply();restart();}
    private int method(){return placementPrefs.getInt("workingSu",1);}
    private volatile int usbEpoch;
    private final Runnable poll=this::pollUsb;
    private void pollUsb(){
        if(!direct||listeners.isEmpty())return;
        int epoch=usbEpoch;
        String id=watcher.primary;
        worker.execute(()->{
            if(epoch!=usbEpoch)return;
            String sample=watcher.stillDefault(id)?Port.run(method()):"";
            ui.post(()->{
                if(epoch!=usbEpoch||!direct)return;
                if(!watcher.stillDefault(id)){direct=false;usbReading="";publish();return;}
                usbReading=sample;
                publish();
                if(epoch==usbEpoch&&!listeners.isEmpty())ui.postDelayed(poll,background?10000:30000);
            });
        });
    }
    Wan wan;
    int preference(){return prefs.getInt("order."+trusted,0);}
    String mapping(String id){return "map."+trusted+"."+id+".";}
    Wan.View selection(){
        Wan.View router=routerSelection();
        return direct?new Wan.View(Direct.frame(usbReading),"USB modem • "+usbReading):router;
    }
    Wan.View routerSelection(){
        if(wan==null)return null;
        Wan.View raw=wan.select(radio,preference());
        String id=wan.links.selected;
        if(id.isEmpty()||trusted.isEmpty())return raw;
        String key=mapping(id);
        return Links.map(raw,prefs.getString(key+"type","Automatic"),prefs.getString(key+"name",""),radio);
    }
    String results="",details="";
    private final Runnable retry=()->run(null,null,false);
    String user(){return prefs.getString(api.key()+"user","root");}
    private String saved(Api a){return prefs.getString(a.key()+"pin","");}
    private void select(Api a){api=a;trusted=saved(a);}
    void change(int index,Api endpoint){
        mode=index;
        if(index==4) custom=endpoint;
        select(endpoint);
        prefs.edit().putInt("mode",mode).putBoolean("customUbus",custom.ubus)
            .putInt("port",custom.port).putString("path",custom.path).apply();
        paused=false;
        restart();
    }

    private Monitor(Context context) {
        placementPrefs=context.getSharedPreferences("placement",0);
        prefs=context.getSharedPreferences("router",0);
        mode=prefs.getInt("mode",0);
        custom=new Api(prefs.getBoolean("customUbus",true),prefs.getInt("port",8443),prefs.getString("path","/ubus/"));
        select(mode==4?custom:mode==0?Api.GL:Api.defaults[mode-1]);
        if(mode==0) for(Api a:Api.defaults) if(!saved(a).isEmpty()){select(a);break;}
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
        generation++;usbEpoch++;
        direct=identifying=false;hardware=usbReading="";
        ui.removeCallbacks(poll);
        radio=null;wan=null;results=details="";
        ui.removeCallbacks(retry);
        busy=false;
        candidate="";
        session=null;
    }
    String preferred(){return prefs.getString("routerAdapter","");}
    void prefer(String id){
        prefs.edit().putString("routerAdapter",id).apply();
        restart();
    }
    public void route(){
        if(revision==watcher.revision)return;
        revision=watcher.revision;
        restart();
    }
    void wake(){
        if(!background)return;
        int old=revision;
        watcher.refresh();
        // A change already triggered route(). Preserve any in-progress pairing.
        if(old==revision&&!identifying&&candidate.isEmpty()&&!busy&&!paused)restart();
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
        network=null;gateway=transport=watcher.chosen="";
        ip=Address.target(auto,fixed,"");
        if(enabled()&&watcher.local.containsValue("Ethernet")&&!listeners.isEmpty()){
            int token=generation;
            identifying=true;status="Identifying Ethernet interfaces…";publish();
            worker.execute(()->{
                String info=Ethernet.read(method());
                ui.post(()->{
                    if(token!=generation)return;
                    identifying=false;hardware=info;
                    String id=watcher.primary;
                    if(Direct.modem(info,id)&&watcher.stillDefault(id)){
                        direct=true;usbReading="Reading signal…";pollUsb();
                    }
                    startRouter();
                });
            });
            return;
        }
        startRouter();
    }
    private void startRouter(){
        String id=RouterPath.choose(watcher.paths.values(),auto?"":fixed,preferred(),watcher.primary,hardware);
        watcher.chosen=id;
        network=watcher.networks.get(id);
        gateway=id.isEmpty()?"":watcher.paths.get(id).gateway;
        ip=Address.target(auto,fixed,gateway);
        transport=id.isEmpty()?"":watcher.local.get(id)+" • "+id;
        if(network==null)status=!preferred().isEmpty()?"Router interface "+preferred()+" is unavailable or belongs to the modem.":
            "No clear router path. Select a local interface in Router setup.";
        else if(ip.isEmpty())status="No gateway on "+id+". Enter a fixed router address.";
        else if(trusted.isEmpty() || paused) status="Tap Test connection to check HTTPS and the router API.";
        else {status="Checking router…";ui.postDelayed(retry,500);}
        publish();
    }
    void forget(){
        reset();
        String prefix="map."+trusted+".";
        SharedPreferences.Editor cleanup=prefs.edit();
        for(String k:prefs.getAll().keySet())if(k.startsWith(prefix))cleanup.remove(k);
        cleanup.apply();
        trusted="";
        paused=false;
        String key=api.key();
        prefs.edit().remove(key+"pin").remove(key+"secret").remove(key+"user").apply();
        worker.execute(()->{try{Vault.clear(key);}catch(Exception ignored){}});
        restart();
    }
    void test(){paused=false;run(null,null,true);}
    void approve(String expected,String user,String password) {
        if(expected.isEmpty() || !expected.equals(candidate) || busy) return;
        paused=false;
        run(user,password,true);
    }
    private static String failure(Exception e){
        if(e instanceof Router.HttpStatus)return "HTTP "+((Router.HttpStatus)e).code+" over HTTPS";
        if(e instanceof SSLException) return "TLS failed";
        if(e instanceof Rpc.Protocol || e instanceof JSONException) return "no compatible RPC reply";
        return "HTTPS unavailable";
    }
    private void run(String account,String password,boolean manual) {
        if(identifying||Direct.modem(hardware,watcher.chosen)||network==null || ip.isEmpty() || busy || listeners.isEmpty()) return;
        ui.removeCallbacks(retry);
        busy=true;
        int token=++generation;
        String host=ip, previous=session, approval=candidate;
        Api current=api;
        boolean scan=mode==0 && password==null && (manual || previous==null);
        Network lan=network;
        candidate="";
        if(manual){radio=null;wan=null;details="";if(password==null)results="";}
        status="Checking "+host+"…";
        publish();
        worker.execute(()->{
            try {
                if(!manual && previous!=null && !saved(current).isEmpty()){
                    try {
                        Rpc rpc=new Router(lan,host,saved(current),current).rpc;
                        String summary=rpc.verify(previous,true);
                        ui.post(()->{
                            if(token!=generation)return;
                            radio=rpc.radio;wan=rpc.wan;
                            int i=summary.indexOf('\n');
                            details=i<0?"":summary.substring(i+1);
                            finish(i<0?summary:summary.substring(0,i),30000);
                        });
                        return;
                    } catch(SSLException | Rpc.Rejected reconnect) {
                        // Check identity before trying to log in again.
                    }
                }
                Api[] endpoints=scan?Api.defaults:new Api[]{current};
                Api[] found=new Api[endpoints.length];
                boolean[] matches=new boolean[endpoints.length];
                Map<String,String> certs=new HashMap<>();
                StringBuilder report=new StringBuilder();
                for(int i=0;i<endpoints.length;i++){
                    if(token!=generation)return;
                    Api a=endpoints[i];
                    report.append(a.label()).append(" • ");
                    try{
                        Router probe=new Router(lan,host,null,a);
                        probe.rpc.probe();
                        found[i]=a;
                        certs.put(a.key(),probe.seen);
                        matches[i]=Address.matches(saved(a),probe.seen);
                        report.append(matches[i]?"trusted API":saved(a).isEmpty()?"API found":"certificate changed");
                    }catch(Exception e){report.append(failure(e));}
                    report.append('\n');
                }
                if(token!=generation)return;
                Api chosen=Api.choose(found,matches);
                ui.post(()->{
                    if(token!=generation)return;
                    if(password==null)results=report.toString().trim();
                    if(chosen==null){
                        session=null;
                        finish("No compatible HTTPS endpoint. HTTP sign-in blocked.",30000);
                    } else {select(chosen);publish();}
                });
                if(chosen==null)return;
                String pin=password==null?saved(chosen):approval;
                String seen=certs.get(chosen.key());
                if(!Address.matches(pin,seen)){
                    ui.post(()->{
                        if(token!=generation)return;
                        session=null;
                        candidate=seen;
                        finish(pin.isEmpty()?"Review the certificate to sign in.":"Unfamiliar certificate. Sign-in blocked.",0);
                    });
                    return;
                }
                if(token!=generation)return;
                String key=chosen.key();
                String username=password==null?prefs.getString(key+"user","root"):account;
                Router client=new Router(lan,host,pin,chosen);
                String secret=prefs.getString(key+"secret","");
                String pass=password==null?Vault.read(key,chosen.binding(pin,username),secret):password;
                if(token!=generation)return;
                String valid=client.rpc.login(username,pass);
                if(token!=generation)return;
                String summary;
                try{summary=client.rpc.verify(valid,true);}
                catch(Rpc.Rejected limited){
                    ui.post(()->{if(token==generation){
                        session=null;paused=true;
                        finish("Login succeeded. Status access denied or unavailable.",0);
                    }});
                    return;
                }
                final String result=summary;
                ui.post(()->{
                    if(token!=generation)return;
                    if(password!=null){
                        try{
                            String encrypted=Vault.save(key,chosen.binding(pin,username),password);
                            prefs.edit().putString(key+"pin",pin).putString(key+"user",username)
                                .putString(key+"secret",encrypted).apply();
                            trusted=pin;
                        }catch(Exception e){finish("Could not save sign-in in Android Keystore.",0);return;}
                    }
                    radio=client.rpc.radio;wan=client.rpc.wan;
                    session=valid;
                    int split=result.indexOf('\n');
                    details=split<0?"":result.substring(split+1);
                    finish(split<0?result:result.substring(0,split),30000);
                });
            } catch(Exception e){
                ui.post(()->{
                    if(token!=generation)return;
                    session=null;details="";
                    if(e instanceof Rpc.Rejected){
                        paused=true;
                        candidate=password==null?trusted:approval;
                        finish("Login rejected. Check credentials or RPC permissions.",0);
                    } else if(e instanceof GeneralSecurityException)
                        finish("Unsupported challenge or unavailable Keystore. Check firmware or pair again.",0);
                    else finish(failure(e)+". No HTTP fallback.",30000);
                });
            }
        });
    }
    private void finish(String text,int delay){
        if(!text.startsWith("Connected")){radio=null;wan=null;}
        busy=false;
        status=text;
        publish();
        if(delay>0 && !trusted.isEmpty() && !paused && !listeners.isEmpty()) ui.postDelayed(retry,background && text.startsWith("Connected")?10000:delay);
    }
}
