package com.jdebardi.wankit;

import android.content.*;
import android.app.*;
import android.os.*;
import android.widget.Toast;
import java.text.DateFormat;
import java.util.Date;

public final class Startup extends BroadcastReceiver {
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences("startup",0);}
    static boolean wanted(Context c){return prefs(c).getBoolean("monitor",false);}
    private static String stamp(long time){
        return DateFormat.getDateTimeInstance(DateFormat.SHORT,DateFormat.MEDIUM).format(new Date(time));
    }
    static String last(Context c){return prefs(c).getString("last","No monitoring events yet");}
    static String previousExit(Context c){
        try{
            ActivityManager am=c.getSystemService(ActivityManager.class);
            for(ApplicationExitInfo exit:am.getHistoricalProcessExitReasons(c.getPackageName(),0,5)){
                if(!c.getPackageName().equals(exit.getProcessName()))continue;
                String why;
                switch(exit.getReason()){
                    case ApplicationExitInfo.REASON_LOW_MEMORY:why="Low memory";break;
                    case ApplicationExitInfo.REASON_USER_REQUESTED:why="Stop requested";break;
                    case ApplicationExitInfo.REASON_USER_STOPPED:why="User session stopped";break;
                    case ApplicationExitInfo.REASON_SIGNALED:why="Signal "+exit.getStatus();break;
                    case ApplicationExitInfo.REASON_CRASH:case ApplicationExitInfo.REASON_CRASH_NATIVE:why="Crash";break;
                    case ApplicationExitInfo.REASON_ANR:why="Unresponsive";break;
                    case ApplicationExitInfo.REASON_PACKAGE_UPDATED:why="App update";break;
                    default:why="Android reason "+exit.getReason();
                }
                return "Last process exit • "+why+" • "+stamp(exit.getTimestamp());
            }
        }catch(RuntimeException ignored){}
        return "No process exit details available";
    }
    static void record(Context c,String what){
        SharedPreferences p=prefs(c);
        StringBuilder lines=new StringBuilder(what+" • "+stamp(System.currentTimeMillis()));
        String[] old=p.getString("last","").split("\n");
        for(int i=0;i<Math.min(4,old.length);i++)if(!old[i].isEmpty())lines.append("\n").append(old[i]);
        p.edit().putString("last",lines.toString()).apply();
    }
    static void stop(Context c){
        prefs(c).edit().putBoolean("monitor",false).apply();
        record(c,"Monitoring stopped");
        c.stopService(new Intent(c,Watch.class));
    }
    static void start(Context c){
        prefs(c).edit().putBoolean("monitor",true).apply();
        launch(c,"Manual start");
    }
    static void restore(Context c,String reason){
        boolean permitted=Build.VERSION.SDK_INT<33||c.checkSelfPermission("android.permission.POST_NOTIFICATIONS")==0;
        if(ResumePolicy.restore(wanted(c),permitted,c.getSystemService(UserManager.class).isUserUnlocked()))
            launch(c,reason);
        else if(wanted(c)&&!permitted)record(c,"Allow notifications to resume");
    }
    private static void launch(Context c,String reason){
        try{c.startForegroundService(new Intent(c,Watch.class).putExtra("reason",reason));}
        catch(IllegalStateException|SecurityException e){
            record(c,"Android blocked start • "+reason);
            if(c instanceof android.app.Activity)Toast.makeText(c,"Android blocked monitoring. Check battery restrictions.",Toast.LENGTH_LONG).show();
        }
    }
    @Override public void onReceive(Context context,Intent intent){
        if(Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction()))restore(context,"Boot");
        else if(Intent.ACTION_MY_PACKAGE_REPLACED.equals(intent.getAction()))restore(context,"App update");
    }
}
