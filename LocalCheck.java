package com.jdebardi.wankit;
import android.app.*;
import android.net.*;
import android.widget.*;
import java.util.Objects;

final class LocalCheck {
    @SuppressWarnings("deprecation")
    static String androidInfo(ConnectivityManager cm,Network active){
        LinkProperties current=active==null?null:cm.getLinkProperties(active);
        StringBuilder text=new StringBuilder("WANkit default • "+(active==null?"None":current==null?"Unknown":current.getInterfaceName()));
        for(Network net:cm.getAllNetworks()){
            NetworkCapabilities c=cm.getNetworkCapabilities(net);
            LinkProperties p=cm.getLinkProperties(net);
            if(p==null||c==null)continue;
            boolean primary=net.equals(active);
            boolean eth=c.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET);
            boolean usb=c.hasTransport(NetworkCapabilities.TRANSPORT_USB);
            if(!primary&&!eth&&!usb)continue;
            String type=c.hasTransport(NetworkCapabilities.TRANSPORT_VPN)?"VPN":eth?"Ethernet":usb?"USB":
                c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)?"Wi-Fi":"Other";
            text.append("\n").append(p.getInterfaceName()).append(" • ").append(type)
                .append(primary?" • default":" • non-default")
                .append(c.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)?" • validated":" • unvalidated");
        }
        return text.toString();
    }
    static void add(Activity a,LinearLayout box){
        Button button=new Button(a);button.setAllCaps(false);button.setText("Inspect local Ethernet");
        box.addView(button);
        TextView report=new TextView(a);report.setTextSize(16);report.setTextIsSelectable(true);box.addView(report);
        ConnectivityManager cm=a.getSystemService(ConnectivityManager.class);
        button.setOnClickListener(v->{
            Network active=cm.getActiveNetwork();
            String snapshot=androidInfo(cm,active);
            report.setText(snapshot);
            new AlertDialog.Builder(a).setTitle("Read Ethernet hardware and metrics?")
                .setMessage("Native su reads driver names, USB IDs and default routes. No network changes or modem commands. Only compare metrics within the same routing table and IP family.")
                .setNegativeButton("Android only",null).setPositiveButton("Inspect with root",(d,i)->{
                    button.setEnabled(false);
                    report.setText(snapshot+"\nReading hardware…");
                    int method=a.getSharedPreferences("placement",0).getInt("workingSu",1);
                    new Thread(()->{
                        String details=Ethernet.read(method);
                        a.runOnUiThread(()->{
                            if(a.isDestroyed())return;
                            boolean changed=!Objects.equals(active,cm.getActiveNetwork());
                            report.setText((changed?"Network changed. Repeat this check.\n":"")+snapshot+"\n\n"+details);
                            button.setEnabled(true);
                        });
                    }).start();
                }).show();
        });
    }
}
