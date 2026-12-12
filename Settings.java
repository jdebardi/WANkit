package com.jdebardi.wankit;

import android.app.*;
import android.content.*;
import android.graphics.Typeface;
import android.text.InputType;
import android.view.*;
import android.widget.*;

final class Settings {
    private final Activity activity;
    private final Monitor monitor;
    private final LinearLayout box;
    private final TextView report,usb;
    private boolean scanning;
    private final UsbTest usbTest;
    private final Runnable rescan=new Runnable(){
        public void run(){
            if(!scanning)return;
            String data=UsbScan.read(activity);
            if(!data.contentEquals(usb.getText()))usb.setText(data);
            usb.postDelayed(this,3000);
        }
    };
    private final Button provider,order;
    private final TextView gateway, target, status, identity;
    private final Switch dynamic;
    private final EditText fixed;
    private final Button copy,save,test,review,forget,background;
    private final Runnable refresh=this::render;
    private AlertDialog dialog;
    private String reviewing="";
    private int dp(int units){return Math.round(units*activity.getResources().getDisplayMetrics().density);}
    private TextView text(String label,int size){
        TextView v=new TextView(activity);
        v.setText(label);v.setTextSize(size);v.setPadding(0,dp(5),0,dp(5));
        box.addView(v);
        return v;
    }
    private Button button(String label,View.OnClickListener click){
        Button b=new Button(activity);
        b.setText(label);b.setAllCaps(false);b.setOnClickListener(click);
        box.addView(b);
        return b;
    }
    Settings(Activity activity,LinearLayout box){
        this.activity=activity;
        this.box=box;
        monitor=Monitor.get(activity);
        usb=text("",15);
        usb.setTextIsSelectable(true);
        usb.setVisibility(View.GONE);
        Button probe=button("Test Quectel signal once",null);
        TextView reading=text("",16);
        Button serial=button("Test Quectel serial port via root",null);
        serial.setVisibility(View.GONE);
        serial.setOnClickListener(v->new AlertDialog.Builder(activity).setTitle("Test interface 2 via native su?")
            .setMessage("While parked, check the Quectel serial driver and query signal once if the port appears free. This can briefly affect serial communication. No driver is detached.")
            .setNegativeButton("Cancel",null).setPositiveButton("Test once",(d,i)->{
                if(!probe.isEnabled())return;
                serial.setEnabled(false);probe.setEnabled(false);reading.setText("Checking serial port…");
                int method=activity.getSharedPreferences("placement",0).getInt("workingSu",1);
                new Thread(()->{
                    String result=Port.run(method);
                    activity.runOnUiThread(()->{reading.setText(result);probe.setEnabled(true);serial.setEnabled(true);});
                }).start();
            }).show());
        probe.setVisibility(View.GONE);reading.setVisibility(View.GONE);
        usbTest=new UsbTest(activity,probe,reading);
        button("Scan USB modem",v->{
            scanning=!scanning;
            if(!scanning)usbTest.cancel();
            serial.setVisibility(scanning?View.VISIBLE:View.GONE);
            probe.setVisibility(scanning?View.VISIBLE:View.GONE);
            reading.setVisibility(scanning?View.VISIBLE:View.GONE);
            ((Button)v).setText(scanning?"Close USB scan":"Scan USB modem");
            usb.setVisibility(scanning?View.VISIBLE:View.GONE);
            usb.removeCallbacks(rescan);
            rescan.run();
        });
        text("External router",21);
        gateway=text("",16);
        dynamic=new Switch(activity);
        dynamic.setText("Use default gateway");dynamic.setChecked(monitor.auto);
        dynamic.setMinHeight(dp(48));dynamic.setTextSize(18);
        box.addView(dynamic);
        fixed=new EditText(activity);
        fixed.setHint("Fixed IPv4 address");
        fixed.setSingleLine(true);
        fixed.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
        fixed.setText(monitor.fixed);
        box.addView(fixed);
        copy=button("Use current gateway",v->fixed.setText(monitor.gateway));
        save=button("Save fixed IP",v->{
            String ip=fixed.getText().toString().trim();
            if(!Address.valid(ip)){fixed.setError("Enter a valid IPv4 address");return;}
            monitor.configure(false,ip);
        });
        dynamic.setOnCheckedChangeListener((v,checked)->{
            if(!checked && monitor.fixed.isEmpty()) fixed.setText(monitor.gateway);
            if(!checked && !monitor.fixed.isEmpty()) fixed.setText(monitor.fixed);
            String value=monitor.fixed;
            if(!checked && value.isEmpty() && Address.valid(monitor.gateway)) value=monitor.gateway;
            monitor.configure(checked,value);
        });
        target=text("",20);
        target.setTextColor(0xff74dfc6);
        provider=button("API provider",v->providers());
        order=button("Failover fallback",v->{
            String key="order."+monitor.trusted;
            new AlertDialog.Builder(activity).setTitle("Wi-Fi + modem only • match router failover")
                .setSingleChoiceItems(Wan.choices,monitor.preference(),(d,i)->{
                    monitor.prefs.edit().putInt(key,i).apply();
                    d.dismiss();monitor.publish();
                }).setNegativeButton("Cancel",null).show();
        });
        status=text("",16);
        report=text("",15);
        report.setTextIsSelectable(true);
        identity=text("",14);
        test=button("Test connection",v->monitor.test());
        review=button("Review router and sign in",v->pair());
        background=button("Start background checks",v->{
            Intent intent=new Intent(activity,Watch.class);
            if(monitor.background){activity.stopService(intent);return;}
            if(android.os.Build.VERSION.SDK_INT>=33 && activity.checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0){
                activity.requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},2);
                Toast.makeText(activity,"Allow notifications and tap Start again.",Toast.LENGTH_LONG).show();
                return;
            }
            activity.startForegroundService(intent);
        });
        button("Right-side background notification settings",v->{
            Watch.createChannel(activity);
            Intent settings=new Intent(android.provider.Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,activity.getPackageName())
                .putExtra(android.provider.Settings.EXTRA_CHANNEL_ID,Watch.BACKGROUND);
            try{activity.startActivity(settings);}
            catch(android.content.ActivityNotFoundException e){
                Toast.makeText(activity,"Open WANkit notification settings in Android Settings.",Toast.LENGTH_LONG).show();
            }
        });
        forget=button("Forget router",v->new AlertDialog.Builder(activity)
            .setMessage("Forget this endpoint only and stop background checks?")
            .setNegativeButton("Cancel",null).setPositiveButton("Forget",(d,w)->{
                activity.stopService(new Intent(activity,Watch.class));
                monitor.forget();
            }).show());
        text("Icon tests",21);
    }
    void providers(){
        new AlertDialog.Builder(activity).setTitle("API provider")
            .setSingleChoiceItems(Api.labels(),monitor.mode,(d,i)->{
                d.dismiss();
                if(i==4) custom();
                else monitor.change(i,i==0?Api.GL:Api.defaults[i-1]);
            }).setNegativeButton("Cancel",null).show();
    }
    private void custom(){
        LinearLayout panel=new LinearLayout(activity);
        panel.setOrientation(1);
        panel.setPadding(dp(20),0,dp(20),0);
        CheckBox ubus=new CheckBox(activity);
        ubus.setText("OpenWrt ubus (off for GL.iNet)");
        ubus.setChecked(monitor.custom.ubus);
        panel.addView(ubus);
        EditText port=new EditText(activity),path=new EditText(activity);
        port.setInputType(InputType.TYPE_CLASS_NUMBER);
        port.setHint("HTTPS port");
        port.setText(String.valueOf(monitor.custom.port));
        path.setHint("Path starting with /");
        path.setSingleLine();
        path.setText(monitor.custom.path);
        panel.addView(port);panel.addView(path);
        AlertDialog edit=new AlertDialog.Builder(activity).setTitle("Custom HTTPS endpoint")
            .setView(panel).setNegativeButton("Cancel",null).setPositiveButton("Save",null).show();
        edit.getButton(-1).setOnClickListener(v->{
            try{
                monitor.change(4,new Api(ubus.isChecked(),Integer.parseInt(port.getText().toString()),
                        path.getText().toString().trim()));
                edit.dismiss();
            }catch(IllegalArgumentException e){path.setError("Check port (1–65535) and path, e.g. /ubus/");}
        });
    }
    void dismissPairing(){if(dialog!=null)dialog.dismiss();}
    void checkPairing(){if(dialog!=null&&!reviewing.equals(monitor.candidate))dialog.dismiss();}
    void destroy(){usbTest.cancel();dismissPairing();}
    void start(){monitor.attach(refresh);if(scanning)rescan.run();}
    void stop(){
        usb.removeCallbacks(rescan);
        if(dialog!=null) dialog.dismiss();
        monitor.detach(refresh);
    }
    private void render(){
        if(!monitor.background){
            android.app.NotificationManager nm=activity.getSystemService(android.app.NotificationManager.class);
            nm.createNotificationChannel(new NotificationChannel("review","Review unfamiliar router",3));
            Watch.review(activity,monitor);
        }
        checkPairing();
        gateway.setText("Current gateway   "+(monitor.gateway.isEmpty()?"Unavailable":monitor.gateway+"   •   "+monitor.transport));
        for(View v:new View[]{fixed,copy,save}) v.setVisibility(monitor.auto?View.GONE:View.VISIBLE);
        copy.setEnabled(!monitor.gateway.isEmpty());
        target.setText("Router   "+(monitor.ip.isEmpty()?"No address":monitor.ip));
        order.setEnabled(!monitor.trusted.isEmpty());
        order.setText("Failover fallback • "+Wan.choices[monitor.preference()]);
        Wan.View selected=monitor.routerSelection();
        status.setText(monitor.status+(monitor.radio==null?"":"\nModem • "+monitor.radio.label())+(selected==null?"":"\nIPv4 • "+selected.label));
        provider.setText("API provider   •   "+Api.labels()[monitor.mode]);
        test.setText(monitor.mode==0?"Test both APIs":"Test connection");
        report.setText(((monitor.direct?"USB default • "+monitor.usbReading+"\n":"")+monitor.results+"\n"+monitor.details).trim());
        report.setVisibility(report.length()==0?View.GONE:View.VISIBLE);
        identity.setText(monitor.api.label()+"   •   ");
        identity.append(monitor.trusted.isEmpty()?"No saved router":"Saved SHA-256   "+monitor.trusted.substring(0,16)+"…");
        test.setEnabled(!monitor.identifying&&!monitor.busy && !monitor.ip.isEmpty() && !monitor.transport.isEmpty());
        review.setVisibility(monitor.candidate.isEmpty()?View.GONE:View.VISIBLE);
        forget.setEnabled(!monitor.busy);
        forget.setVisibility(monitor.trusted.isEmpty()?View.GONE:View.VISIBLE);
        background.setEnabled(monitor.enabled() || monitor.background || !monitor.trusted.isEmpty());
        background.setText(monitor.background?"Stop background checks":"Start background checks");
    }
    void pair(){
        final String pin=monitor.candidate;
        if(pin.isEmpty())return;
        reviewing=pin;
        LinearLayout panel=new LinearLayout(activity);
        panel.setOrientation(1);
        panel.setPadding(dp(24),dp(8),dp(24),dp(8));
        TextView explanation=new TextView(activity);
        explanation.setText("Compare this SHA-256 fingerprint with your router over a trusted connection. Only continue if it matches. A successful sign-in replaces the saved router and stores the password encrypted.");
        panel.addView(explanation);
        TextView fingerprint=new TextView(activity);
        fingerprint.setTypeface(Typeface.MONOSPACE);
        fingerprint.setTextIsSelectable(true);
        fingerprint.setTextSize(15);
        fingerprint.setPadding(0,dp(12),0,dp(12));
        fingerprint.setText(pin.replaceAll("(.{16})(?!$)","$1\n"));
        panel.addView(fingerprint);
        EditText username=new EditText(activity);
        username.setSingleLine(true);
        username.setHint("OpenWrt username");
        username.setText(monitor.api.ubus && pin.equals(monitor.trusted)?monitor.user():"root");
        if(monitor.api.ubus){
            explanation.append(" OpenWrt sends the password within the verified TLS connection. Use a read-only account where possible.");
            panel.addView(username);
        }
        EditText password=new EditText(activity);
        password.setHint(monitor.api.ubus?"OpenWrt password":"Router admin password (root)");
        password.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        password.setSaveEnabled(false);
        password.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        panel.addView(password);
        ScrollView scroll=new ScrollView(activity);scroll.addView(panel);
        dialog=new AlertDialog.Builder(activity).setTitle("Trust "+monitor.ip+" • "+monitor.api.label()+"?")
                .setView(scroll).setPositiveButton("Trust and sign in",null).setNegativeButton("Cancel",null).create();
        dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        dialog.setOnDismissListener(d->password.setText(""));
        dialog.show();
        dialog.getButton(-1).setOnClickListener(v->{
            String user=username.getText().toString().trim();
            if(user.isEmpty()){username.setError("Username required");return;}
            String value=password.getText().toString();
            if(value.isEmpty()){password.setError("Password required");return;}
            dialog.dismiss();
            monitor.approve(pin,user,value);
        });
    }
}
