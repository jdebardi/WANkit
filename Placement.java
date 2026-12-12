package com.jdebardi.wankit;

import android.app.*;
import android.content.*;
import android.os.*;
import java.util.concurrent.*;

final class Placement {
    static final String[] choices={"Automatic • try root first","Native su","ADB helper","Notifications"};
    private static Placement instance;
    static Placement get(Context c){
        if(instance==null)instance=new Placement(c.getApplicationContext());
        return instance;
    }
    final Context app;
    final NotificationManager n;
    final Handler ui=new Handler(Looper.getMainLooper());
    final ExecutorService worker=Executors.newSingleThreadExecutor();
    final SharedPreferences prefs;
    int mode;
    String status="Ready to test",diagnostics="";
    Runnable observer,placementChanged;
    boolean right;
    private void rightSide(boolean value){
        if(right==value)return;
        right=value;
        if(placementChanged!=null)placementChanged.run();
    }
    private Bridge bridge;
    private boolean fallback,testing;
    private int live,stage;
    private volatile int version;
    private final Runnable heartbeat=()->show(false);
    private final Runnable advance=this::advance;
    private Placement(Context c){
        app=c;prefs=c.getSharedPreferences("placement",0);
        mode=prefs.getInt("mode",3);
        n=c.getSystemService(NotificationManager.class);
        NotificationChannel ch=new NotificationChannel("placement","WANkit indicators",3);
        ch.setSound(null,null);ch.enableVibration(false);n.createNotificationChannel(ch);
    }
    void update(){if(observer!=null)observer.run();}
    void select(int index){
        mode=index;prefs.edit().putInt("mode",index).apply();
        testing=false;ui.removeCallbacks(advance);show(true);
    }
    void test(){
        ui.removeCallbacks(advance);testing=true;stage=1;diagnostics="";
        show(true);
    }
    private void advance(){
        if(++stage>5){stopTest();return;}
        show(false);
    }
    void stopTest(){
        if(!testing && live==0)return;
        ui.removeCallbacks(advance);testing=false;show(true);
    }
    void leaveScreen(){if(testing)stopTest();}
    void live(int frame){
        if(live==frame)return;
        live=frame;
        if(!testing)show(false);
    }
    void log(int token,String text){
        ui.post(()->{
            if(token!=version)return;
            diagnostics=(diagnostics+text+"\n");
            if(diagnostics.length()>1600)diagnostics=diagnostics.substring(diagnostics.length()-1600);
            update();
        });
    }
    private void cancel(){n.cancel(71);n.cancel(72);}
    private void notification(int id,int icon,String title){
        if(icon==0){n.cancel(id);return;}
        n.notify(id,new Notification.Builder(app,"placement").setSmallIcon(icon)
            .setContentTitle(title).setContentText("WANkit").setOnlyAlertOnce(true)
            .setOngoing(true).setTimeoutAfter(40000).setContentIntent(Watch.open(app)).build());
    }
    private void disconnect(){
        if(bridge!=null)bridge.close();
        bridge=null;fallback=false;
    }
    private void show(boolean reset){
        ui.removeCallbacks(heartbeat);
        final int token=++version, frame=testing?stage:live, wanted=mode;
        if(frame==0 || reset)cancel();
        if(frame!=0){status="Checking placement…";update();}
        worker.execute(()->{
            if(reset||frame==0)disconnect();
            if(token!=version)return;
            if(frame==0){
                ui.post(()->{if(token==version){rightSide(false);status="Idle • last result in log";update();}});
                return;
            }
            if(bridge!=null){
                try{bridge.display(frame,false);}
                catch(Exception e){log(token,bridge.error(e));disconnect();fallback=true;}
            }
            if(bridge==null&&!fallback&&wanted!=3){
                if(wanted<2)log(token,Bridge.implementation());
                int preferred=prefs.getInt("workingSu",1);
                boolean denied=false;
                for(int i:new int[]{preferred,1-preferred,2}){
                    if(denied&&i<2)continue;
                    if((wanted==1&&i==2)||(wanted==2&&i!=2))continue;
                    if(token!=version)return;
                    Bridge attempt=new Bridge();
                    try{
                        attempt.open(i,app.getPackageCodePath());
                        attempt.display(frame,true);
                        bridge=attempt;
                        if(i<2)prefs.edit().putInt("workingSu",i).apply();
                        log(token,attempt.name+" • UID 0 confirmed. SystemUI accepted the icon request.");
                        break;
                    }catch(Exception e){
                        attempt.close();
                        String reason=attempt.error(e);
                        log(token,reason);
                        if(i<2 && (reason.contains("denied")||reason.contains("not allowed")||reason.contains("error=2")||reason.contains("error=13")))denied=true;
                    }
                }
                fallback=bridge==null;
            }
            String method=bridge==null?"Notifications":bridge.name;
            ui.post(()->{
                if(token!=version)return;
                if(method.equals("Notifications")){
                    if(n.areNotificationsEnabled() && n.getNotificationChannel("placement").getImportance()!=0){
                        if(frame>=6)n.cancel(71);else notification(71,Frames.signal[frame],Frames.titles[frame]);
                        notification(72,Frames.spn[frame],frame>=9?"Modem operator":"Test operator");
                    }else log(token,"Notifications blocked. Enable notification permission.");
                }else cancel();
                rightSide(!method.equals("Notifications"));
                status=method+" • "+Frames.titles[frame];
                if(testing){
                    diagnostics+=status+"\n";
                    ui.postDelayed(advance,4000);
                }else ui.postDelayed(heartbeat,20000);
                update();
            });
        });
    }
}
