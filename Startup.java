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
    private static final String CHECK="com.jdebardi.wankit.CHECK";
    static boolean root(Context c){return prefs(c).getBoolean("rootRecovery",false);}
    static final String WAKE="com.jdebardi.wankit.WAKE",READY="com.jdebardi.wankit.READY";
    static void listener(Context c){
        Intent intent=new Intent(c,WakeListener.class);
        if(!wanted(c)||!root(c)){c.stopService(intent);return;}
        try{c.startService(intent);}
        catch(IllegalStateException|SecurityException e){record(c,"Wake listener blocked");}
    }
    static void root(Context c,boolean enabled){
        prefs(c).edit().putBoolean("rootRecovery",enabled).apply();
        listener(c);
    }
    private static PendingIntent check(Context c){
        return PendingIntent.getBroadcast(c,26,new Intent(c,Startup.class).setAction(CHECK),PendingIntent.FLAG_IMMUTABLE);
    }
    static boolean precise(Context c){return c.getSystemService(AlarmManager.class).canScheduleExactAlarms();}
    // Replace the same pending intent on each heartbeat. No wakeup alarm or wake lock.
    static void arm(Context c){
        if(!wanted(c))return;
        AlarmManager a=c.getSystemService(AlarmManager.class);
        long at=SystemClock.elapsedRealtime()+30000;
        PendingIntent pi=check(c);
        try{
            if(precise(c)){a.setExact(AlarmManager.ELAPSED_REALTIME,at,pi);return;}
        }catch(SecurityException revoked){}
        a.set(AlarmManager.ELAPSED_REALTIME,at,pi);
    }
    private void recover(Context c,boolean fromListener){
        if(!wanted(c))return;
        boolean awake=c.getSystemService(PowerManager.class).isInteractive();
        boolean unlocked=c.getSystemService(UserManager.class).isUserUnlocked();
        boolean permission=Build.VERSION.SDK_INT<33||c.checkSelfPermission("android.permission.POST_NOTIFICATIONS")==0;
        if(!permission){record(c,"Allow notifications to resume");return;}
        boolean running=Monitor.get(c).background;
        if(!ResumePolicy.recover(wanted(c),unlocked,permission,awake,running)){arm(c);return;}
        if(launch(c,fromListener?"Listener recovery":"Wake recovery")||!root(c))return;
        PendingResult result=goAsync();
        int method=c.getSharedPreferences("placement",0).getInt("workingSu",1);
        int user=android.os.Process.myUid()/100000;
        new Thread(()->{
            java.lang.Process child=null;
            try{
                if(!wanted(c)||!root(c))return;
                String command="/system/bin/am start-foreground-service --user "+user+
                    " -n com.jdebardi.wankit/.Watch --es reason Root-recovery";
                child=(method==0?new ProcessBuilder("su","-c",command):
                    new ProcessBuilder("su","0","/system/bin/sh","-c",command)).start();
                if(!child.waitFor(6,java.util.concurrent.TimeUnit.SECONDS)||child.exitValue()!=0)
                    record(c,"Root recovery failed");
            }catch(Exception e){record(c,"Root recovery unavailable");}
            finally{if(child!=null&&child.isAlive())child.destroyForcibly();result.finish();}
        },"WANkit recovery").start();
    }
    static void stop(Context c){
        prefs(c).edit().putBoolean("monitor",false).apply();
        c.getSystemService(AlarmManager.class).cancel(check(c));
        listener(c);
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
            {if(!launch(c,reason))arm(c);}
        else if(wanted(c)&&!permitted)record(c,"Allow notifications to resume");
    }
    private static boolean launch(Context c,String reason){
        try{c.startForegroundService(new Intent(c,Watch.class).putExtra("reason",reason));return true;}
        catch(IllegalStateException|SecurityException e){
            record(c,"Android blocked start • "+reason);
            if(c instanceof android.app.Activity)Toast.makeText(c,"Android blocked monitoring. Check battery restrictions.",Toast.LENGTH_LONG).show();
            return false;
        }
    }
    @Override public void onReceive(Context context,Intent intent){
        String action=intent.getAction();
        if(READY.equals(action)||WAKE.equals(action)){
            if(!wanted(context)||!root(context)){listener(context);return;}
            if(READY.equals(action)){record(context,"Wake listener ready");return;}
            record(context,"Wake listener triggered");
            recover(context,true);return;
        }
        if(CHECK.equals(action)){recover(context,false);return;}
        if(Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction()))restore(context,"Boot");
        else if(Intent.ACTION_MY_PACKAGE_REPLACED.equals(intent.getAction()))restore(context,"App update");
    }
}
