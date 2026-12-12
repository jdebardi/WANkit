package com.jdebardi.wankit;

import android.app.*;
import android.widget.*;
import android.os.*;

public class Diagnostics extends Activity {
    Settings settings;
    Placement placement;
    TextView status,log;
    Button mode;
    private void refresh(){
        mode.setText("Placement • "+Placement.choices[placement.mode]);
        status.setText(placement.status);
        log.setText(placement.diagnostics);
    }
    protected void onDestroy(){if(settings!=null)settings.destroy();super.onDestroy();}
    protected void onStart(){
        super.onStart();settings.start();placement.observer=this::refresh;refresh();
    }
    protected void onStop(){
        placement.observer=null;placement.leaveScreen();settings.stop();super.onStop();
    }
    private void runTest(){
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},9);
        else placement.test();
    }
    public void onRequestPermissionsResult(int code,String[] permissions,int[] results){
        super.onRequestPermissionsResult(code,permissions,results);
        if(code==9)placement.test();
    }
    public void onCreate(Bundle state){
        super.onCreate(state);
        placement=Placement.get(this);
        int unit=Math.round(16*getResources().getDisplayMetrics().density);
        LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        LinearLayout header=new LinearLayout(this);
        header.setBackgroundColor(Main.BG);
        header.setGravity(android.view.Gravity.CENTER_VERTICAL);
        header.setPadding(unit,unit/2,unit,unit/2);
        Button back=new Button(this);
        back.setText("‹  Back");
        back.setAllCaps(false);
        back.setTextSize(16);
        back.setTextColor(Main.INK);
        back.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Main.LINE));
        back.setMinHeight(3*unit);
        back.setMinWidth(6*unit);
        back.setOnClickListener(v->finish());
        header.addView(back,new LinearLayout.LayoutParams(-2,-2));
        TextView title=new TextView(this);
        title.setTextSize(23);
        title.setTextColor(Main.INK);
        title.setText("Diagnostics");
        title.setPadding(unit,0,0,0);
        header.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        root.addView(header,new LinearLayout.LayoutParams(-1,-2));
        ScrollView scroll=new ScrollView(this);
        LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(44,28,44,44);
        scroll.addView(box);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(root);
        TextView info=new TextView(this);info.setTextSize(16);
        info.setText("Park before testing. Automatic tries native su, then an already running ADB helper, then notifications. Only grant root on a trusted device. No router login needed for the test.");
        box.addView(info);
        mode=new Button(this);mode.setAllCaps(false);box.addView(mode);
        mode.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("Icon placement")
            .setSingleChoiceItems(Placement.choices,placement.mode,(d,i)->{d.dismiss();placement.select(i);refresh();}).show());
        Button test=new Button(this);test.setText("Start 20-second icon test");box.addView(test);
        test.setOnClickListener(v->runTest());
        Button stop=new Button(this);stop.setText("Stop test");box.addView(stop);
        stop.setOnClickListener(v->placement.stopTest());
        status=new TextView(this);status.setTextSize(19);status.setTextColor(0xff74dfc6);box.addView(status);
        log=new TextView(this);log.setTextIsSelectable(true);log.setTextSize(14);box.addView(log);
        TextView note=new TextView(this);
        note.setText("Samples change every 4 seconds. Confirm visibility yourself. Background checks track IPv4 WANs. Use the fallback only to match router failover priority. If an icon sticks, reboot the device.");
        box.addView(note);
        LocalCheck.add(this,box);
        settings=new Settings(this,box);
    }
}
