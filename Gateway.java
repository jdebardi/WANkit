package com.oceanlink.wanprobe;

import android.net.*;
import android.content.Context;
import java.net.Inet4Address;

final class Gateway extends ConnectivityManager.NetworkCallback {
    private final ConnectivityManager manager;
    interface Listener { void route(Network n,String gateway,String transport); }
    private final Listener listener;
    private final android.os.Handler handler=new android.os.Handler(android.os.Looper.getMainLooper());
    private boolean started;

    Gateway(Context context,Listener listener) {
        this.listener=listener;
        manager = context.getSystemService(ConnectivityManager.class);
    }

    void start() {
        manager.registerNetworkCallback(new NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_ETHERNET)
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN).build(), this);
        manager.registerDefaultNetworkCallback(defaultChanges);
        started = true;
        refresh();
    }

    void stop() {
        started = false;
        manager.unregisterNetworkCallback(this);
        manager.unregisterNetworkCallback(defaultChanges);
    }

    private final ConnectivityManager.NetworkCallback defaultChanges =
        new ConnectivityManager.NetworkCallback() {
            public void onAvailable(Network n) { changed(); }
            public void onLost(Network n) { changed(); }
        };

    public void onLost(Network n) { changed(); }
    public void onLinkPropertiesChanged(Network n, LinkProperties p) { changed(); }
    public void onCapabilitiesChanged(Network n, NetworkCapabilities c) { changed(); }
    private void changed() { handler.post(this::refresh); }

    // Snapshot only on change. A VPN or mobile default may hide the physical LAN.
    @SuppressWarnings("deprecation")
    private void refresh() {
        if (!started) return;
        Network active = manager.getActiveNetwork();
        int best = -1;
        String result = "", transport="";
        Network selected=null;
        for (Network n : manager.getAllNetworks()) {
            NetworkCapabilities c = manager.getNetworkCapabilities(n);
            LinkProperties p = manager.getLinkProperties(n);
            if (c == null || p == null || !c.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)) continue;
            boolean wired = c.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET);
            if (!wired && !c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) continue;
            int rank = n.equals(active) ? 2 : wired ? 1 : 0;
            if(rank<=best) continue;
            String next="";
            for(RouteInfo r:p.getRoutes()) {
                if(r.isDefaultRoute() && r.hasGateway() && r.getGateway() instanceof Inet4Address){
                    next=r.getGateway().getHostAddress();
                    break;
                }
            }
            if(!next.isEmpty() || selected==null) {
                selected=n;
                best=next.isEmpty()?-1:rank;
                result=next;
                transport=wired?"Ethernet":"Wi-Fi";
            }
        }
        listener.route(selected,result,transport);
    }
}
