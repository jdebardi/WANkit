package com.jdebardi.wankit;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.Arrays;

public class Main extends Activity {
    static final int BG=0xff09121c,PANEL=0xff131f2d,LINE=0xff263746,INK=0xfff2f7fa,
        MUTED=0xffa3b6c8,MINT=0xff6af3cf,BLUE=0xff8fc5ff,GOLD=0xffffca80;
    static final int DASH=0,SETTINGS=1,CONNECT=2,MAP=3,DISPLAY=4;
    Monitor m;
    Placement placement;
    Settings dialogs;
    LinearLayout root,body;
    ScrollView scroll;
    String exitInfo;
    int page,scenario,previous;
    boolean demo,wide;
    Links links;
    Wan.View selected;
    Radio radio;
    String pin;
    final Runnable update=()->render(false);
    int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
    GradientDrawable shape(int color,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;
    }
    LinearLayout panel(LinearLayout parent,boolean horizontal){
        LinearLayout v=new LinearLayout(this);
        v.setOrientation(horizontal?0:1);v.setGravity(horizontal?Gravity.CENTER_VERTICAL:Gravity.START);
        if(parent!=null)parent.addView(v,new LinearLayout.LayoutParams(-1,-2));
        return v;
    }
    void flex(View v){v.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));}
    void space(LinearLayout p,int size){
        View v=new View(this);p.addView(v,dp(size),dp(size));
    }
    TextView text(LinearLayout p,String s,int size,int color){
        TextView t=new TextView(this);t.setText(s);t.setTextColor(color);t.setTextSize(size);
        t.setTypeface(Typeface.create(size>=17?"sans-serif-medium":"sans-serif",0));
        t.setIncludeFontPadding(false);p.addView(t,new LinearLayout.LayoutParams(-2,-2));return t;
    }
    void eyebrow(LinearLayout p,String title){
        TextView t=text(p,title,12,MUTED);t.setLetterSpacing(.13f);t.setTypeface(Typeface.DEFAULT_BOLD);
    }
    void tap(View v,Runnable action){
        Drawable d=v.getBackground();
        v.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x356af3cf),d,shape(Color.WHITE,15)));
        v.setOnClickListener(x->action.run());v.setFocusable(true);
    }
    TextView action(LinearLayout p,String s,boolean primary,Runnable click){
        TextView t=text(p,s,16,primary?BG:INK);t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(dp(16),dp(12),dp(16),dp(12));t.setMinHeight(dp(50));t.setGravity(Gravity.CENTER);
        t.setBackground(shape(primary?MINT:LINE,15));if(p.getOrientation()==1)t.setLayoutParams(new LinearLayout.LayoutParams(-1,-2));
        tap(t,click);return t;
    }
    LinearLayout card(LinearLayout p){
        LinearLayout box=panel(p,false);box.setBackground(shape(PANEL,22));
        box.setPadding(dp(20),dp(20),dp(20),dp(20));return box;
    }
    void row(LinearLayout box,String title,String note,String badge,int color,Runnable click){
        LinearLayout item=panel(box,true);item.setMinimumHeight(dp(68));
        item.setPadding(dp(3),dp(10),dp(3),dp(10));
        LinearLayout col=panel(item,false);flex(col);text(col,title,18,INK);
        if(!note.isEmpty()){space(col,4);text(col,note,14,MUTED);}
        if(!badge.isEmpty()){space(item,6);text(item,badge,14,color);}
        if(click!=null){space(item,10);text(item,"›",25,MUTED);tap(item,click);}
        box.addView(new View(this),-1,1);box.getChildAt(box.getChildCount()-1).setBackgroundColor(LINE);
    }
    void go(int next){page=next;render(true);}
    public void onBackPressed(){
        if(page==DASH){if(demo){demo=false;go(DASH);}else super.onBackPressed();}
        else if(page==DISPLAY)go(previous==SETTINGS?SETTINGS:MAP);
        else if(page==MAP)go(demo?DASH:CONNECT);
        else go(DASH);
    }
    protected void onCreate(Bundle state){
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
        m=Monitor.get(this);placement=Placement.get(this);
        wide=getResources().getConfiguration().screenWidthDp>=760;
        if(state!=null){previous=state.getInt("previous");page=state.getInt("page");demo=state.getBoolean("demo");scenario=state.getInt("scenario");}
        root=panel(null,false);root.setBackgroundColor(BG);
        setContentView(root);
        scroll=new ScrollView(this);scroll.setClipToPadding(false);scroll.setVerticalScrollBarEnabled(false);
        body=panel(null,false);scroll.addView(body);
        int side=dp(Math.max(wide?30:18,(getResources().getConfiguration().screenWidthDp-1080)/2));
        root.setPadding(side,0,side,0);body.setPadding(0,dp(10),0,dp(36));
        if(!demo&&!m.prefs.contains("usbLive")&&!m.prefs.getBoolean("usbOffered",false)&&UsbScan.detected(this))
            promptUsb();
    }
    private void promptUsb(){
            new AlertDialog.Builder(this).setTitle("Enable USB modem monitoring with root?")
                .setMessage("Use native root to identify local adapters and query Quectel interface 2 when it is Android’s default. Serial access can briefly affect other readers. Checks repeat while monitoring. Use only on a trusted device.")
                .setPositiveButton("Enable with root",(d,i)->m.enableUsb(true)).setNegativeButton("Not now",null)
                .setOnDismissListener(d->m.prefs.edit().putBoolean("usbOffered",true).apply()).show();
    }
    protected void onSaveInstanceState(Bundle b){
        b.putInt("previous",previous);b.putInt("page",page);b.putBoolean("demo",demo);b.putInt("scenario",scenario);super.onSaveInstanceState(b);
    }
    protected void onStart(){
        super.onStart();m.attach(update);
        if(!m.background&&Startup.wanted(this))Startup.restore(this,"App reopened");
    }
    protected void onResume(){
        super.onResume();
        if(page==SETTINGS&&!demo)render(false);
    }
    protected void onStop(){
        if(dialogs!=null)dialogs.dismissPairing();
        m.detach(update);super.onStop();
    }
    protected void onDestroy(){if(dialogs!=null)dialogs.destroy();super.onDestroy();}
    Settings dialogs(){
        if(dialogs==null)dialogs=new Settings(this,new LinearLayout(this));
        return dialogs;
    }
    void snapshot(){
        if(!demo){
            pin=m.trusted;selected=m.selection();radio=m.radio;links=m.wan==null?new Links():m.wan.links;return;
        }
        pin="example";links=new Links();links.mode="Failover";
        radio=new Radio();radio.sim=1;radio.tech=2;radio.name="Vodafone UK";radio.provider=2;radio.bars=3;radio.metric="−103 dBm RSRP";
        String[] ids={"wwan","modem_0001","wan","secondwan","tethering"};
        for(int i=0;i<ids.length;i++){
            links.rank.put(ids[i],i+1);
            links.add(ids[i],i==scenario||i==1&&scenario==0?1:0);
        }
        links.selected=ids[scenario];
        Wan.View raw=scenario==0?Wan.wifi(-69,""):new Wan.View(scenario==1?radio.frame():scenario==2?539:541,links.type(links.selected,0));
        selected=Links.map(raw,setting(links.selected,"type","Automatic"),setting(links.selected,"name",""),radio);
    }
    String key(String id){return demo?"example."+id+".":m.mapping(id);}
    String setting(String id,String prop,String fallback){return m.prefs.getString(key(id)+prop,fallback);}
    String kind(String id){
        String type=setting(id,"type","Automatic");
        Wan.View router=demo?selected:m.routerSelection();
        return type.equals("Automatic")?links.type(id,router==null?0:router.frame):type;
    }
    String title(String id){
        String name=setting(id,"name","");
        return !name.isEmpty()?name:kind(id).equals("Wi-Fi")?"Wi-Fi repeater":kind(id);
    }
    void render(boolean top){
        if(dialogs!=null)dialogs.checkPairing();
        snapshot();
        int y=top?0:scroll.getScrollY();
        root.removeAllViews();body.removeAllViews();
        LinearLayout bar=panel(root,true);bar.setPadding(0,dp(16),0,dp(12));
        if(page!=DASH){action(bar,"‹  Back",false,this::onBackPressed);space(bar,14);}
        else{
            ImageView logo=new ImageView(this);logo.setImageResource(R.drawable.brand);
            bar.addView(logo,dp(44),dp(44));space(bar,9);
        }
        TextView title=text(bar,page==DASH?"WANkit":page==SETTINGS?"Settings":"Setup",24,INK);flex(title);
        if(demo){action(bar,"Exit demo",false,()->{demo=false;go(DASH);});space(bar,8);}
        if(page==DASH)action(bar,"Settings",false,()->go(SETTINGS));
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        if(page==DASH)dashboard();
        else if(page==SETTINGS)settings();
        else wizard();
        scroll.post(()->scroll.scrollTo(0,y));
    }
    void dashboard(){
        if(!demo&&!m.enabled()&&m.trusted.isEmpty()&&m.wan==null&&m.watcher.local.isEmpty()){
            LinearLayout box=hero(body);eyebrow(box,"WELCOME");
            box.addView(new Signal(this,0,0),-1,dp(140));
            text(box,"See what’s online",30,INK);space(box,10);
            text(box,"Follow your router’s internet connection, even when your local link stays the same.",17,MUTED);
            space(box,22);action(box,"Set up a router   →",true,()->go(CONNECT));space(box,10);
            action(box,"Explore a Spitz AX demo",false,()->{demo=true;scenario=0;go(DASH);});
            space(body,14);row(body,"USB modem","Quectel scan and signal test","Diagnostics",MINT,this::diagnostics);
            return;
        }
        LinearLayout grid=panel(body,wide);
        LinearLayout left=panel(grid,false);if(wide)flex(left);
        LinearLayout h=hero(left);
        String id=links.selected;
        int frame=selected==null?6:selected.frame;
        boolean usb=!demo&&m.direct;
        eyebrow(h,demo?"SIMULATED WAN":usb?"ANDROID DEFAULT":id.isEmpty()?"ROUTER STATUS":"PREFERRED WAN");
        h.addView(new Signal(this,frame,radio==null?6:radio.bars),-1,dp(wide?148:120));
        String heading=usb?"USB modem":!id.isEmpty()?title(id):selected==null?"Router connection":selected.label.split(" • ")[0];
        text(h,heading,30,INK);space(h,8);
        String detail=selected==null?m.status:selected.label;
        if(frame>=9&&frame<534&&radio==null)detail="Cellular route • Signal and network type unavailable";
        if(frame>=9&&frame<534&&radio!=null){
            int why=detail.indexOf(" • ");
            detail=radio.label()+(why<0?"":"\n"+detail.substring(why+3));
        }
        if(frame>=534&&frame<=538&&detail.startsWith("Wi-Fi repeater "))detail=detail.substring(15);
        text(h,detail,16,MUTED);space(h,19);
        if(demo)action(h,"Switch simulated WAN   →",true,()->{scenario=(scenario+1)%4;render(false);});
        else if(!m.enabled()&&m.trusted.isEmpty()&&!m.background){
            action(h,"Set up a router   →",true,()->go(CONNECT));
            space(h,8);action(h,"Explore a Spitz AX demo",false,()->{demo=true;scenario=0;go(DASH);});
        }
        else if(!m.candidate.isEmpty())action(h,"Review router",true,()->go(CONNECT));
        else action(h,m.background?"Stop background checks":"Start background checks",!m.background,this::toggle);
        space(left,14);
        if(usb)row(left,"Quectel   ·   "+m.watcher.primary,"Root serial",m.background?"Background active":"Foreground only",MINT,()->go(SETTINGS));
        else row(left,demo?"Spitz AX  ·  Demo":m.ip.isEmpty()?"Waiting for network":m.ip,
            demo?"Sample readings":m.api.label()+"   ·   "+m.transport,demo?"Demo":m.background?"Background active":"Foreground only",MINT,()->go(demo?MAP:CONNECT));
        space(grid,18);LinearLayout right=card(grid);if(wide)flex(right);
        eyebrow(right,demo?"EXAMPLE NETWORK":"NETWORK TREE");
        space(right,14);tree(right);space(right,12);
        if(usb&&links.state.isEmpty()){action(right,"Set up router",false,()->go(CONNECT));return;}
        if(links.state.isEmpty()){action(right,"Set up router",false,()->go(CONNECT));return;}
        boolean review=false;
        for(String key:links.order())if(kind(key).equals("Other")&&setting(key,"type","Automatic").equals("Automatic"))review=true;
        if(review){text(right,"Check the type of any unrecognised links.",15,GOLD);space(right,12);}
        action(right,review?"Review interfaces":"Edit interfaces",review,()->go(MAP));
    }
    static class Branch extends View{
        final boolean last,highlight;
        Branch(android.content.Context c,boolean end,boolean hot){super(c);last=end;highlight=hot;}
        protected void onDraw(Canvas c){
            Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setColor(highlight?MINT:0xff456074);p.setStrokeWidth(getWidth()*.065f);
            float x=getWidth()*.3f,y=getHeight()/2f;
            c.drawLine(x,0,x,last?y:getHeight(),p);c.drawLine(x,y,getWidth()*.77f,y,p);
            c.drawCircle(x,y,getWidth()*.105f,p);
        }
    }
    void node(LinearLayout parent,String title,String note,String badge,boolean last,boolean active,Runnable click){
        LinearLayout line=panel(parent,true);
        line.addView(new Branch(this,last,active),new LinearLayout.LayoutParams(dp(26),-1));
        LinearLayout col=panel(line,false);flex(col);col.setPadding(0,dp(10),0,dp(10));col.setMinimumHeight(dp(54));
        text(col,title,17,active?MINT:INK);
        if(!note.isEmpty()){space(col,3);text(col,note,13,MUTED);}
        if(!badge.isEmpty()){space(line,6);text(line,badge,13,active?MINT:MUTED);}
        if(click!=null)tap(line,click);
    }
    void tree(LinearLayout box){
        text(box,"This device",19,INK);
        java.util.List<String> ports=new java.util.ArrayList<>(m.watcher.local.keySet());
        String primary=m.watcher.primary;
        if(demo){ports.clear();ports.add("eth0");ports.add("eth1");primary="eth0";}
        if(ports.remove(primary))ports.add(0,primary);
        if(ports.isEmpty()){space(box,10);text(box,"No local interfaces detected.",15,MUTED);return;}
        for(int i=0;i<ports.size();i++){
            String port=ports.get(i);
            boolean active=port.equals(primary);
            boolean modem=demo?port.equals("eth1"):Direct.modem(m.hardware,port);
            boolean router=demo?active:port.equals(m.watcher.chosen)&&m.wan!=null;
            String type=demo?"Ethernet":m.watcher.local.get(port);
            String label=modem?"Quectel USB modem":router?(demo?"Spitz AX":"Router"):type;
            String note=port+"  ·  "+(router?links.mode:modem?"USB Ethernet":type.equals("Wi-Fi")?"Wireless":"Wired");
            node(box,label,note,active?"Default":"Unranked",i==ports.size()-1,active,null);
            if(modem&&active&&!demo&&m.direct){
                LinearLayout child=panel(box,false);child.setPadding(dp(26),0,0,0);
                node(child,"M   USB cellular",m.usbReading,"",true,true,null);
            }
            if(!router)continue;
            LinearLayout subtree=panel(box,true);
            if(i<ports.size()-1){
                View stem=new View(this){
                    protected void onDraw(Canvas c){
                        Paint p=new Paint();p.setColor(0xff456074);p.setStrokeWidth(dp(2));
                        c.drawLine(dp(8),0,dp(8),getHeight(),p);
                    }
                };
                subtree.addView(stem,new LinearLayout.LayoutParams(dp(26),-1));
            }else subtree.setPadding(dp(26),0,0,0);
            LinearLayout children=panel(subtree,false);flex(children);
            java.util.List<String> keys=links.order();
            keys.removeIf(k->kind(k).equals("Ignore"));
            for(int j=0;j<keys.size();j++){
                String id=keys.get(j);
                boolean preferred=id.equals(links.selected);
                int state=links.state.get(id);
                String badge=preferred?"Preferred":state==1?"Up":state==0?"Down":"Unknown";
                String rank=links.rank.containsKey(id)?"Priority "+links.rank.get(id):"Unranked";
                node(children,title(id),rank+"  ·  "+id,badge,j==keys.size()-1,preferred&&active,()->edit(id));
            }
        }
        if(!demo&&m.enabled()&&m.hardware.startsWith("Root ")){space(box,8);text(box,m.hardware,14,GOLD);}
        if(!demo&&primary.isEmpty()){space(box,8);text(box,"Android default is outside these links or unavailable.",14,GOLD);}
    }
    LinearLayout hero(LinearLayout p){
        LinearLayout box=card(p);
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff16413f,0xff10282f,0xff122131});
        g.setCornerRadius(dp(24));g.setStroke(dp(1),0xff28504f);box.setBackground(g);return box;
    }
    void inventory(LinearLayout p,boolean edit){
        int count=0;
        for(String id:links.order()){
            String type=kind(id);if(!edit&&type.equals("Ignore"))continue;
            int state=links.state.get(id);
            boolean chosen=id.equals(links.selected);
            String badge=type.equals("Ignore")?"Hidden":chosen?"Selected":state==1?"Up":state==0?"Down":"Unknown";
            String note=edit?id+"   ·   "+type:type;
            if(!edit&&type.equals("Cellular")&&radio!=null)note=radio.name+"   "+Radio.TECH[radio.tech];
            if(!edit&&note.equals(title(id)))note=id;
            String rank=links.rank.containsKey(id)?links.rank.get(id)+"    ":"";
            row(p,rank+title(id),note,badge,chosen?MINT:state==1?BLUE:MUTED,()->edit(id));
            count++;
        }
        if(count==0)text(p,links.state.isEmpty()?"Waiting for the router to report its interfaces.":"All interfaces are hidden.",16,MUTED);
    }
    void settings(){
        eyebrow(body,"NETWORK");space(body,10);
        LinearLayout net=card(body);
        row(net,"Router setup",demo?"Simulated data":m.ip.isEmpty()?"Find and pair a router":m.ip,"",MINT,()->go(demo?MAP:CONNECT));
        row(net,"Interface mapping","Names, types and hidden links","",MINT,()->go(MAP));
        if(!demo)row(net,"USB modem","Native root • M when default",m.enabled()?"On":"Off",MINT,()->{
            if(m.enabled()){m.enableUsb(false);return;}
            promptUsb();
        });
        row(net,"Status bar","Placement, operator, SIM and Wi-Fi letter","",MINT,()->{previous=SETTINGS;go(DISPLAY);});
        if(!demo){
            space(body,22);eyebrow(body,"STARTUP & WAKE");space(body,10);
            LinearLayout startup=card(body);
            boolean wanted=Startup.wanted(this);
            row(startup,"Resume after boot","Start background checks to enable. Stop to disable.",wanted?"On":"Off",wanted?MINT:MUTED,()->{
                if(wanted){Startup.stop(this);render(false);}
                else if(m.enabled()||!m.trusted.isEmpty())toggle();
                else go(CONNECT);
            });
            row(startup,"Wake recovery timing","Allow Alarms & reminders for faster recovery after a process kill.",
                Startup.precise(this)?"Precise":"May be delayed",MINT,()->{
                    try{startActivity(new Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                        android.net.Uri.parse("package:"+getPackageName())));}
                    catch(ActivityNotFoundException|SecurityException e){Toast.makeText(this,"Alarm settings unavailable",Toast.LENGTH_LONG).show();}
                });
            row(startup,"Root wake recovery","Separate wake listener with native su fallback.",Startup.root(this)?"On":"Off",MINT,()->{
                if(Startup.root(this)){Startup.root(this,false);render(false);return;}
                new AlertDialog.Builder(this).setTitle("Allow root wake recovery?")
                    .setMessage("WANkit listens for wake in a separate process while monitoring. If Android blocks a normal restart it can use root to start its own monitor. Force stop ends both processes.")
                    .setPositiveButton("Enable",(d,i)->{Startup.root(this,true);render(false);})
                    .setNegativeButton("Cancel",null).show();
            });
            if(exitInfo==null)exitInfo=Startup.previousExit(this);
            text(startup,Startup.last(this),14,MUTED);
            space(startup,10);text(startup,exitInfo,14,MUTED);
            row(startup,"Android app settings","Check battery and startup permissions","",MINT,()->{
                try{startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        android.net.Uri.parse("package:"+getPackageName())));}
                catch(ActivityNotFoundException e){Toast.makeText(this,"Open WANkit in Android Settings.",Toast.LENGTH_SHORT).show();}
            });
        }
        space(body,22);eyebrow(body,"TOOLS");space(body,10);
        LinearLayout tools=card(body);
        row(tools,"Diagnostics","Root tests, USB modem and router API details","",MINT,this::diagnostics);
        row(tools,demo?"Exit demo":"Explore demo","Simulate Wi-Fi, cellular and Ethernet","",BLUE,()->{demo=!demo;scenario=0;go(DASH);});
        space(body,20);text(body,"WANkit   /   v1.2",14,MUTED);
    }
    void diagnostics(){startActivity(new Intent(this,Diagnostics.class));}
    void wizard(){
        boolean standalone=page==DISPLAY&&previous==SETTINGS;
        if(demo){
            text(body,page==DISPLAY?"Icon settings also apply to live monitoring.":"Demo • Interface edits stay in this example.",15,GOLD);
            space(body,12);
        }
        if(!standalone){
            LinearLayout steps=panel(body,true);
            for(int i=0;i<3;i++){
                LinearLayout step=panel(steps,false);flex(step);
                View line=new View(this);line.setBackground(shape(page>=i+CONNECT?MINT:LINE,3));
                step.addView(line,-1,dp(4));space(step,8);
                text(step,new String[]{"1  Router","2  Interfaces","3  Icons"}[i],14,page==CONNECT+i?MINT:MUTED);
                if(i!=2)space(steps,8);
            }
            space(body,24);
        }
        text(body,page==CONNECT?"Connect your router":page==MAP?"Review interfaces":"Status bar",28,INK);
        space(body,12);
        if(page==CONNECT){
            text(body,"Use a trusted network while parked. WANkit only reads your router’s settings.",16,MUTED);
            space(body,16);LinearLayout box=card(body);
            String path=m.watcher.chosen;
            String via=m.preferred().isEmpty()?"Automatic":m.preferred();
            String internet=m.watcher.primary.isEmpty()?"Unavailable":m.watcher.primary;
            row(box,"Router interface","Internet default • "+internet,
                path.isEmpty()?via:via.equals(path)?path:via+" · "+path,MINT,this::chooseAdapter);
            row(box,"Router address",m.auto?"Default gateway":"Fixed IPv4",m.ip.isEmpty()?"Waiting":m.ip,MINT,this::address);
            row(box,"API provider",Api.labels()[m.mode],"",MINT,()->dialogs().providers());
            space(box,16);text(box,m.status+(m.direct?"\nInternet via USB modem • "+m.watcher.primary:""),16,MUTED);space(box,14);
            if(!demo&&Rpc.signalDenied(m.details)){
                text(box,"OpenWrt denied access to cellular signal readings. Your router can still report the WAN route.",16,MUTED);
                action(box,"How to enable signal readings",false,()->{
                    try{startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,
                        android.net.Uri.parse("https://github.com/jdebardi/WANkit#openwrt-cellular-signal")));}
                    catch(android.content.ActivityNotFoundException e){
                        new AlertDialog.Builder(this).setTitle("OpenWrt cellular signal")
                            .setMessage("On another device, open github.com/jdebardi/WANkit and see OpenWrt cellular signal.")
                            .setPositiveButton("OK",null).show();
                    }
                });
                space(box,14);
            }
            if(m.direct){
                int usbFrame=Direct.frame(m.usbReading);
                LinearLayout live=panel(box,true);icon(live,Frames.signal[usbFrame]);
                TextView label=text(live,Frames.titles[usbFrame]+"\n"+(m.background?"Background active":"Foreground only"),15,MINT);flex(label);
                if(!m.background){space(box,10);action(box,"Start background checks",true,this::toggle);}
                space(box,16);
            }
            if(!m.candidate.isEmpty())action(box,"Verify router and sign in",true,()->dialogs().pair());
            else{
                TextView test=action(box,m.busy?"Checking…":m.wan==null?"Test connection":"Check again",m.wan==null,m::test);
                test.setEnabled(!m.identifying&&!m.busy&&!m.ip.isEmpty()&&!m.transport.isEmpty());
                if(!test.isEnabled())test.setAlpha(.5f);
            }
            if(m.wan!=null){space(body,14);action(body,"Review interfaces   →",true,()->go(MAP));}
            return;
        }
        if(page==MAP){
            previous=MAP;
            text(body,"Tap a link to correct its type or give it a name. Priority comes from the router. Changes are saved only in WANkit.",16,MUTED);
            space(body,16);LinearLayout box=card(body);inventory(box,true);
            space(body,16);
            if(links.state.isEmpty())action(body,"Connect router",true,()->go(CONNECT));
            else action(body,"Choose icons   →",true,()->go(DISPLAY));
            return;
        }
        LinearLayout sample=hero(body);eyebrow(sample,"STATUS BAR PREVIEW   /   EXAMPLES");
        space(sample,18);
        LinearLayout strip=panel(sample,true);
        boolean spn=m.prefs.getBoolean("spn",true),sim=m.prefs.getBoolean("sim",true);
        String marker=m.prefs.getString("marker","R");
        Radio r=new Radio();r.tech=4;r.sim=1;r.bars=4;r.provider=2;
        int cell=Frames.style(r.frame(),spn,sim,marker);
        if(spn)icon(strip,Frames.spn[cell]);
        icon(strip,Frames.signal[cell]);space(strip,10);icon(strip,Frames.signal[Frames.style(537,true,true,marker)]);
        space(strip,16);icon(strip,R.drawable.eth);
        space(strip,12);icon(strip,Frames.signal[Direct.BASE+24]);
        space(body,14);LinearLayout box=card(body);
        row(box,"Icon placement",Placement.choices[placement.mode],"",MINT,()->new AlertDialog.Builder(this).setTitle("Icon placement")
            .setSingleChoiceItems(Placement.choices,placement.mode,(d,i)->{d.dismiss();placement.select(i);render(false);}).show());
        option(box,"Show operator (SPN)","Separate icon for supported networks","spn");
        option(box,"Show SIM number","Router SIM only • M identifies USB Modem","sim");
        row(box,"Wi-Fi WAN letter","Distinguish the router from local Wi-Fi",marker,MINT,()->{
            String[] letters=new String[26];for(int j=0;j<26;j++)letters[j]=String.valueOf((char)(65+j));
            new AlertDialog.Builder(this).setTitle("Wi-Fi WAN letter").setSingleChoiceItems(letters,Arrays.asList(letters).indexOf(marker),
                (d,i)->{d.dismiss();m.prefs.edit().putString("marker",letters[i]).apply();m.publish();}).show();
        });
        space(body,16);
        action(body,"Done",true,()->go(standalone?SETTINGS:DASH));
        if(!demo&&!m.trusted.isEmpty()&&!m.background&&!standalone){
            space(body,10);action(body,"Finish and start monitoring",false,()->{go(DASH);toggle();});
        }
        space(body,12);text(body,"These display settings apply to all routers. Automatic placement tries root first. Grant root only on a trusted device.",14,MUTED);
    }
    void icon(LinearLayout p,int id){
        ImageView v=new ImageView(this);v.setImageResource(id);p.addView(v,dp(wide?42:30),dp(wide?42:30));space(p,6);
    }
    void option(LinearLayout p,String title,String note,String key){
        LinearLayout row=panel(p,true);row.setMinimumHeight(dp(76));
        LinearLayout col=panel(row,false);flex(col);text(col,title,17,INK);space(col,4);text(col,note,14,MUTED);
        Switch toggle=new Switch(this);toggle.setContentDescription(title);toggle.setChecked(m.prefs.getBoolean(key,true));
        toggle.setThumbTintList(android.content.res.ColorStateList.valueOf(toggle.isChecked()?MINT:MUTED));
        row.addView(toggle);tap(row,toggle::toggle);
        toggle.setOnCheckedChangeListener((v,on)->{m.prefs.edit().putBoolean(key,on).apply();m.publish();});
    }
    void chooseAdapter(){
        java.util.List<String> ids=new java.util.ArrayList<>(),labels=new java.util.ArrayList<>();
        ids.add("");labels.add("Automatic • match router address");
        for(String id:m.watcher.local.keySet()){
            if(Direct.modem(m.hardware,id))continue;
            String gw=m.watcher.paths.get(id).gateway;
            ids.add(id);
            labels.add(id+" • "+m.watcher.local.get(id)+(gw.isEmpty()?" • no gateway":" • "+gw));
        }
        new AlertDialog.Builder(this).setTitle("Local interface for router API")
            .setSingleChoiceItems(labels.toArray(new String[0]),ids.indexOf(m.preferred()),(dialog,i)->{
                dialog.dismiss();m.prefer(ids.get(i));
            }).setNegativeButton("Cancel",null).show();
    }
    void address(){
        EditText input=new EditText(this);input.setSingleLine();input.setHint("IPv4 address");
        input.setText(m.auto||m.fixed.isEmpty()?m.gateway:m.fixed);
        AlertDialog d=new AlertDialog.Builder(this).setTitle("Router address").setView(input)
            .setNeutralButton("Use gateway",(x,i)->m.configure(true,m.fixed))
            .setNegativeButton("Cancel",null).setPositiveButton("Use fixed IP",null).show();
        d.getButton(-1).setOnClickListener(v->{String ip=input.getText().toString().trim();
            if(!Address.valid(ip)){input.setError("Enter a valid IPv4 address");return;}
            d.dismiss();m.configure(false,ip);});
    }
    void edit(String id){
        String prefix=key(id);
        LinearLayout box=panel(null,false);box.setPadding(dp(22),dp(12),dp(22),dp(10));
        text(box,"Detected as "+links.type(id,selected==null?0:selected.frame),15,MUTED);
        EditText name=new EditText(this);name.setHint("Friendly name");name.setSingleLine();
        name.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(32)});
        name.setText(setting(id,"name",""));box.addView(name,new LinearLayout.LayoutParams(-1,-2));
        Spinner types=new Spinner(this);
        ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,Links.types);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        types.setAdapter(adapter);types.setSelection(Math.max(0,Arrays.asList(Links.types).indexOf(setting(id,"type","Automatic"))));
        box.addView(types,-1,dp(58));
        text(box,"Ignore hides this link. It does not change routing. USB, satellite, VPN and other links use a generic status icon.",14,MUTED);
        new AlertDialog.Builder(this).setTitle(id).setView(box).setNegativeButton("Cancel",null)
            .setNeutralButton("Reset",(d,i)->{m.prefs.edit().remove(prefix+"name").remove(prefix+"type").apply();m.publish();})
            .setPositiveButton("Save",(d,i)->{m.prefs.edit().putString(prefix+"name",name.getText().toString().trim())
                .putString(prefix+"type",Links.types[types.getSelectedItemPosition()]).apply();m.publish();}).show();
    }
    void toggle(){
        if(m.background){Startup.stop(this);return;}
        if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0){
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},7);return;
        }
        if(m.enabled()||!m.trusted.isEmpty())Startup.start(this);
    }
    public void onRequestPermissionsResult(int n,String[] p,int[] results){
        super.onRequestPermissionsResult(n,p,results);
        if(n==7&&results.length>0&&results[0]==0&&!m.background)toggle();
        else if(n==7)Toast.makeText(this,"Allow notifications to start monitoring.",Toast.LENGTH_LONG).show();
    }

    static final class Signal extends View{
        final int frame,bars;
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        Signal(Context c,int f,int b){super(c);frame=f;bars=b;}
        protected void onDraw(Canvas c){
            float x=getWidth()/2f,y=getHeight()/2f,u=Math.min(getHeight()/124f,getWidth()/235f);
            c.translate(x,y);c.scale(u,u);
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeWidth(1);paint.setColor(0x284ae7ca);
            for(int i=0;i<6;i++)c.drawCircle(0,0,54+i*20,paint);
            paint.setStrokeWidth(3);paint.setColor(0x665df0ce);
            for(int i=-12;i<=12;i++)if(Math.abs(i)>6)c.drawLine(i*10,-2,i*10,2,paint);
            paint.setColor(MINT);paint.setStrokeWidth(7);
            if(frame>=Direct.BASE){
                int level=(frame-Direct.BASE)%7;
                for(int i=0;i<5;i++){paint.setColor(i<level&&level<6?MINT:0xff39545c);c.drawLine(i*15-30,26,i*15-30,12-i*11,paint);}
            }else if(frame>=9&&frame<534&&bars==6){
                c.drawPoint(0,-9,paint);
                for(int side:new int[]{-1,1}){
                    c.drawLine(0,-4,side*12,31,paint);
                    for(int r:new int[]{16,30})c.drawArc(-r,-9-r,r,-9+r,side==1?-44:136,88,false,paint);
                }
            }else if(frame>=9&&frame<534){
                for(int i=0;i<5;i++){paint.setColor(i<bars&&bars<6?MINT:0xff39545c);c.drawLine(i*15-30,26,i*15-30,12-i*11,paint);}
            }else if(frame==539||frame==541){
                for(int s:new int[]{1,-1}){
                    c.drawLine(-32*s,-12*s,32*s,-12*s,paint);
                    c.drawLine(32*s,-12*s,20*s,-24*s,paint);c.drawLine(32*s,-12*s,20*s,0,paint);
                }
            }else if(frame>=534&&frame<=538||frame==0){
                int level=frame==0?4:frame-534;
                for(int i=1;i<=3;i++){
                    float r=16*i+7;paint.setColor(i<level?MINT:0xff39545c);
                    c.drawArc(-r,23-r,r,23+r,225,90,false,paint);
                }
                paint.setColor(level>0?MINT:MUTED);c.drawPoint(0,23,paint);
            }else{
                for(int i=-1;i<=1;i++)c.drawPoint(i*16,0,paint);
            }
        }
    }
}

