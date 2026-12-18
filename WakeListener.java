package com.jdebardi.wankit;

import android.app.Service;
import android.content.*;
import android.os.*;

/** Separate Android process. Only the main process reads preferences and requests su. */
public final class WakeListener extends Service {
    private final Handler handler=new Handler(Looper.getMainLooper());
    private long elapsed,uptime,last=-10000;
    private boolean pending;
    private void check(){
        if(!pending||!getSystemService(PowerManager.class).isInteractive()
                ||!getSystemService(UserManager.class).isUserUnlocked())return;
        pending=false;
        long now=SystemClock.elapsedRealtime();
        if(now-last<3000)return;
        last=now;
        sendBroadcast(new Intent(this,Startup.class).setAction(Startup.WAKE));
    }
    private final BroadcastReceiver events=new BroadcastReceiver(){
        public void onReceive(Context context,Intent intent){
            if(Intent.ACTION_SCREEN_OFF.equals(intent.getAction())){pending=true;return;}
            pending=true;
            check();
        }
    };
    private final Runnable tick=new Runnable(){
        public void run(){
            long now=SystemClock.elapsedRealtime(),up=SystemClock.uptimeMillis();
            if(ResumePolicy.slept(now-elapsed,up-uptime))pending=true;
            elapsed=now;uptime=up;
            check();
            handler.postDelayed(this,10000);
        }
    };
    public void onCreate(){
        super.onCreate();
        IntentFilter filter=new IntentFilter(Intent.ACTION_SCREEN_ON);
        filter.addAction(Intent.ACTION_SCREEN_OFF);
        if(Build.VERSION.SDK_INT>=33)registerReceiver(events,filter,Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(events,filter);
        elapsed=SystemClock.elapsedRealtime();uptime=SystemClock.uptimeMillis();
        handler.postDelayed(tick,10000);
    }
    public int onStartCommand(Intent intent,int flags,int id){
        sendBroadcast(new Intent(this,Startup.class).setAction(Startup.READY));
        return START_NOT_STICKY;
    }
    public IBinder onBind(Intent intent){return null;}
    public void onDestroy(){
        handler.removeCallbacks(tick);
        unregisterReceiver(events);
        super.onDestroy();
    }
}
