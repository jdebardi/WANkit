package com.jdebardi.wankit;

import android.net.*;
import android.content.Context;
import java.net.Inet4Address;

final class Gateway extends ConnectivityManager.NetworkCallback {
    private final ConnectivityManager manager;
    interface Listener { void route(); }
    private final Listener listener;
    private final android.os.Handler handler=new android.os.Handler(android.os.Looper.getMainLooper());
    private boolean started;
    final java.util.Map<String,String> local=new java.util.LinkedHashMap<>();
    final java.util.Map<String,Network> networks=new java.util.LinkedHashMap<>();
    final java.util.Map<String,RouterPath.Link> paths=new java.util.LinkedHashMap<>();
    String primary="",chosen="";
    private String topology="";
    int revision;
    boolean stillDefault(String id){
        Network n=manager.getActiveNetwork();
        LinkProperties p=n==null?null:manager.getLinkProperties(n);
        return p!=null&&id.equals(p.getInterfaceName());
    }

    Gateway(Context context,Listener listener) {
        this.listener=listener;
        manager = context.getSystemService(ConnectivityManager.class);
    }

    void start() {
        manager.registerNetworkCallback(new NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_ETHERNET)
            .addTransportType(NetworkCapabilities.TRANSPORT_USB)
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN).build(), this);
        manager.registerDefaultNetworkCallback(defaultChanges);
        started = true;
        refresh();
    }

    void stop() {
        started = false;topology="";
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
        local.clear();networks.clear();paths.clear();primary="";
        StringBuilder identity=new StringBuilder();
        for (Network n : manager.getAllNetworks()) {
            NetworkCapabilities c = manager.getNetworkCapabilities(n);
            LinkProperties p = manager.getLinkProperties(n);
            if (c == null || p == null || !c.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)) continue;
            boolean wired = c.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)||c.hasTransport(NetworkCapabilities.TRANSPORT_USB);
            if (!wired && !c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) continue;
            String id=p.getInterfaceName();
            if(id==null||id.isEmpty())continue;
            if(n.equals(active))primary=id;
            local.put(id,wired?"Ethernet":"Wi-Fi");
            identity.append(id).append("/").append(n).append(";");
            String next="";
            for(RouteInfo r:p.getRoutes()) {
                if(r.isDefaultRoute() && r.hasGateway() && r.getGateway() instanceof Inet4Address){
                    next=r.getGateway().getHostAddress();
                    break;
                }
            }
            RouterPath.Link path=new RouterPath.Link(id,next,wired);
            for(LinkAddress addr:p.getLinkAddresses())if(addr.getAddress() instanceof Inet4Address)
                path.prefixes.add(addr.getAddress().getHostAddress()+"/"+addr.getPrefixLength());
            for(RouteInfo route:p.getRoutes())if(!route.isDefaultRoute()&&route.getDestination().getAddress() instanceof Inet4Address)
                path.prefixes.add(route.getDestination().getAddress().getHostAddress()+"/"+route.getDestination().getPrefixLength());
            paths.put(id,path);
            networks.put(id,n);
            identity.append(next).append(path.prefixes).append(wired);
        }
        String signature=identity.toString()+"|"+primary;
        if(!signature.equals(topology)){revision++;topology=signature;}
        listener.route();
    }
}
