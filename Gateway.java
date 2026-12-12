package com.oceanlink.wanprobe;

import android.net.*;
import android.widget.TextView;
import java.net.Inet4Address;

final class Gateway extends ConnectivityManager.NetworkCallback {
    private final ConnectivityManager manager;
    private final TextView label;
    private boolean started;

    Gateway(TextView label) {
        this.label = label;
        manager = label.getContext().getSystemService(ConnectivityManager.class);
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
    private void changed() { label.post(this::refresh); }

    // Snapshot only on change. A VPN or mobile default may hide the physical LAN.
    @SuppressWarnings("deprecation")
    private void refresh() {
        if (!started) return;
        Network active = manager.getActiveNetwork();
        int best = -1;
        String result = "No IPv4 gateway on Ethernet or Wi-Fi";
        for (Network n : manager.getAllNetworks()) {
            NetworkCapabilities c = manager.getNetworkCapabilities(n);
            LinkProperties p = manager.getLinkProperties(n);
            if (c == null || p == null || !c.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)) continue;
            boolean wired = c.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET);
            if (!wired && !c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) continue;
            int rank = n.equals(active) ? 2 : wired ? 1 : 0;
            for (RouteInfo r : p.getRoutes()) {
                if (rank > best && r.isDefaultRoute() && r.hasGateway()
                        && r.getGateway() instanceof Inet4Address) {
                    best = rank;
                    result = "Assumed router   " + r.getGateway().getHostAddress()
                        + (wired ? "   •   Ethernet" : "   •   Wi-Fi");
                }
            }
        }
        label.setText(result);
    }
}
