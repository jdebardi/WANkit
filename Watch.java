package com.jdebardi.wankit;

import android.app.*;
import android.content.*;
import android.os.*;

public class Watch extends Service {
    static final String BACKGROUND="right_monitor";
    static void createChannel(Context context){
        NotificationChannel channel=new NotificationChannel(BACKGROUND,"Right-side background monitor",NotificationManager.IMPORTANCE_LOW);
        channel.setShowBadge(false);
        channel.setDescription("Background service while WAN icons are on the right. Independent of notification fallback.");
        context.getSystemService(NotificationManager.class).createNotificationChannel(channel);
    }
    private Monitor monitor;
    private final Runnable update=this::show;
    private NotificationManager notifications;

    private final Handler handler=new Handler(Looper.getMainLooper());
    private boolean dark;
    private long elapsed,uptime,lastWake=-10000;
    private final BroadcastReceiver screen=new BroadcastReceiver(){
        public void onReceive(Context c,Intent i){
            if(Intent.ACTION_SCREEN_OFF.equals(i.getAction())){
                dark=true;
                Placement.get(c).live(0);
                Startup.arm(c);
            }else if(Intent.ACTION_SCREEN_ON.equals(i.getAction()))resumeChecks("Screen wake");
        }
    };
    private void resumeChecks(String why){
        long now=SystemClock.elapsedRealtime();
        if((!dark&&now-lastWake<3000)||!Startup.wanted(this))return;
        dark=false;
        Placement.get(this).live(0);
        lastWake=now;
        Startup.record(this,why);
        monitor.wake();
        Placement.get(this).redraw();
        monitor.publish();
    }
    private final Runnable clock=new Runnable(){
        public void run(){
            long now=SystemClock.elapsedRealtime(),up=SystemClock.uptimeMillis();
            boolean awake=getSystemService(PowerManager.class).isInteractive();
            if(awake&&(dark||ResumePolicy.slept(now-elapsed,up-uptime)))resumeChecks("Sleep recovery");
            if(!awake&&!dark){dark=true;Placement.get(Watch.this).live(0);}
            Startup.arm(Watch.this);
            elapsed=now;uptime=up;
            handler.postDelayed(this,10000);
        }
    };
    public void onCreate(){
        super.onCreate();
        notifications=getSystemService(NotificationManager.class);
        notifications.createNotificationChannel(new NotificationChannel("watch","Router connection",2));
        notifications.createNotificationChannel(new NotificationChannel("review","Review unfamiliar router",3));
        createChannel(this);
        Placement.get(this).placementChanged=update;
        monitor=Monitor.get(this);
        monitor.background=true;
        dark=!getSystemService(PowerManager.class).isInteractive();
        Startup.arm(this);
        show();
        IntentFilter filter=new IntentFilter(Intent.ACTION_SCREEN_ON);
        filter.addAction(Intent.ACTION_SCREEN_OFF);
        if(Build.VERSION.SDK_INT>=33)registerReceiver(screen,filter,Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(screen,filter);
        elapsed=SystemClock.elapsedRealtime();uptime=SystemClock.uptimeMillis();
        handler.postDelayed(clock,10000);
        monitor.attach(update);
        monitor.publish();
    }
    static PendingIntent open(Context context){
        return PendingIntent.getActivity(context,0,new Intent(context,Main.class)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE);
    }
    static void review(Context context,Monitor monitor){
        NotificationManager n=context.getSystemService(NotificationManager.class);
        if(monitor.candidate.isEmpty()){n.cancel(12);return;}
        if(!n.areNotificationsEnabled()) return;
        n.notify(12,new Notification.Builder(context,"review").setSmallIcon(R.drawable.eth)
                .setContentTitle("Review router at "+monitor.ip)
                .setContentText("Sign-in withheld. Tap to check the certificate.")
                .setOnlyAlertOnce(true).setAutoCancel(true).setContentIntent(open(context)).build());
    }
    private void show(){
        int frame=monitor.status.startsWith("Connected")?6:monitor.busy?8:7;
        Radio radio=monitor.radio;
        Wan.View selected=monitor.selection();
        if(selected!=null)frame=selected.frame;
        int raw=frame;
        frame=Frames.style(frame,monitor.prefs.getBoolean("spn",true),monitor.prefs.getBoolean("sim",true),monitor.prefs.getString("marker","R"));
        Placement placement=Placement.get(this);
        boolean right=placement.right;
        startForeground(right?13:11,new Notification.Builder(this,right?BACKGROUND:"watch")
            .setSmallIcon(right?R.drawable.monitor_dot:Frames.signal[frame])
            .setContentTitle(monitor.direct?"USB modem • Android default":selected==null?"WANkit • Router check":"IPv4 • "+selected.label).setContentText(monitor.direct?monitor.usbReading:radio!=null&&raw==radio.frame()?radio.label():monitor.status)
            .setOngoing(true).setOnlyAlertOnce(true).setContentIntent(open(this)).build());
        Placement.get(this).live(dark?0:frame);
        review(this,monitor);
    }
    public int onStartCommand(Intent i,int flags,int id){
        if(!Startup.wanted(this)){stopSelf(id);return START_NOT_STICKY;}
        Startup.listener(this);
        Startup.record(this,i==null?"Service restored":i.getStringExtra("reason"));
        monitor.publish();
        return START_STICKY;
    }
    public IBinder onBind(Intent intent){return null;}
    public void onDestroy(){
        handler.removeCallbacks(clock);
        unregisterReceiver(screen);
        Placement.get(this).placementChanged=null;
        Placement.get(this).live(0);
        monitor.detach(update);
        monitor.background=false;
        notifications.cancel(12);
        monitor.publish();
        super.onDestroy();
    }
}
