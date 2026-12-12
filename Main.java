package com.oceanlink.wanprobe;
import android.app.*;
import android.widget.*;
import java.io.*;
public class Main extends Activity {
 TextView log;
 Gateway gateway;
 protected void onStart(){super.onStart();gateway.start();}
 protected void onStop(){gateway.stop();super.onStop();}
 void report(String s){runOnUiThread(()->log.append(s+"\n"));}
 public void onCreate(android.os.Bundle state){
  super.onCreate(state);
  ScrollView scroll=new ScrollView(this);
  LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(48,32,48,32);
  scroll.addView(box);setContentView(scroll);
  TextView title=new TextView(this);title.setTextSize(26);title.setText("Pulse WAN   /   Icon test");box.addView(title);
  TextView address=new TextView(this);address.setTextSize(20);address.setPadding(0,16,0,16);box.addView(address);gateway=new Gateway(address);
  TextView info=new TextView(this);info.setTextSize(17);info.setText("Park before testing. Watch the status bar for 5G, Ethernet 2 and Wi-Fi R, five seconds each. Simulated data only. Root mode requests su and removes its test slot at the end. If an icon sticks, reboot Pulse.");box.addView(info);
  Button normal=new Button(this),root=new Button(this);
  normal.setText("Test notification");root.setText("Test system icon with su");
  box.addView(normal);box.addView(root);log=new TextView(this);log.setTextIsSelectable(true);box.addView(log);
  NotificationManager n=getSystemService(NotificationManager.class);
  NotificationChannel ch=new NotificationChannel("test","WAN test",3);ch.setSound(null,null);ch.enableVibration(false);n.createNotificationChannel(ch);
  for(Button b:new Button[]{normal,root}) b.setOnClickListener(v->{
   if(v==normal && android.os.Build.VERSION.SDK_INT>=33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0){log.setText("Allow notifications, then tap Test notification again.");requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);return;}
   normal.setEnabled(false);root.setEnabled(false);log.setText("");
   new Thread(()->{
    try{
     if(v==root){
      report("Requesting root…");
      String path=getPackageCodePath();
      if(!path.matches("[a-zA-Z0-9_./=+~-]+"))throw new IOException("Unexpected APK path");
      Process p=new ProcessBuilder("su","-c","CLASSPATH="+path+" /system/bin/app_process /system com.oceanlink.wanprobe.Helper").redirectErrorStream(true).start();
      BufferedReader r=new BufferedReader(new InputStreamReader(p.getInputStream()));
      String line;while((line=r.readLine())!=null)report(line);
      report("Exit code "+p.waitFor()+" • Check visibility visually.");
     }else{
      int i=0;for(int id:new int[]{R.drawable.cell,R.drawable.eth,R.drawable.wifi}){
       String label=new String[]{"5G • 4/5","Ethernet 2","Wi-Fi R"}[i++];report(label);
       n.notify(7,new Notification.Builder(this,"test").setSmallIcon(id).setContentTitle("Pulse WAN test").setContentText(label).setTimeoutAfter(5100).setOnlyAlertOnce(true).build());
       Thread.sleep(5000);
      }
     }
    }catch(Exception e){report(e.toString());}
    finally{n.cancel(7);runOnUiThread(()->{normal.setEnabled(true);root.setEnabled(true);});}
   }).start();
  });
 }
}
