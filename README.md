# Pulse WAN

A lightweight Android app for Oceanlink Pulse. The goal is to show the active WAN, cellular signal and network technology, Ethernet port or Wi-Fi strength from a GL.iNet router in the Android status bar.

## v0.3 • Router connection test

Targets Android 12–14 and the Spitz AX GL-X3000 with GL.iNet 4.8.5. The app checks the local connection and tests authenticated access. The WAN icons are still simulations. Router compatibility and system icon placement need hardware testing.

### Set up while parked

1. Connect Pulse directly to the router via Ethernet or Wi-Fi. Check local HTTPS access on port 443 under Security → Admin Access. Force HTTPS is optional. Leave WAN remote access disabled.
2. Leave **Use default gateway** enabled for automatic updates. To use a fixed IPv4 address, turn it off. The first switch copies the gateway if available. Edit the address or tap **Use current gateway**, then **Save fixed IP**. Switching back to automatic retains the last saved IP.
3. Tap **Test connection**. The first request asks for a GL.iNet login challenge at HTTPS /rpc. It sends the username root without a password or session token.
4. Tap **Review router and sign in**. Compare the SHA-256 fingerprint with the certificate shown by the router admin page on a separately trusted connection. If it matches, enter the router admin password and confirm. Successful pairing replaces the one saved router.
5. Optionally start background checks and allow notifications. Checks run every 30 seconds while connected. Tap a notification to review a changed router. Stop checks in the app. Settings survive restarts. After reboot reopen the app to resume monitoring.

### Trust and limitations

- Uses the active physical Ethernet or Wi-Fi network, preferring Ethernet when neither is Android's default. Ignores cellular and VPN interfaces. The local network type does not identify the WAN.
- Trust is based on the exact HTTPS leaf certificate, including self-signed certificates. This substitutes manual verification for public CA, hostname and expiry checks. Use a router with a unique certificate and private key. A shared factory certificate cannot distinguish individual routers.
- Unknown certificates never receive a login response or saved session. A compatible router with a changed certificate requires fresh confirmation and password entry. HTTP fallback and redirects are disabled. An incompatible device may just show a connection error.
- The password is stored using AES-GCM with an Android Keystore key bound to the fingerprint through authenticated data. Session tokens stay in memory. Rooted devices can expose secrets to other privileged software.
- The GL.iNet challenge supports crypt algorithms 1, 5 and 6 with default rounds and MD5 or SHA-256 outer hashes. Sign-in checks system.get_info. There are no router configuration writes. A rejected login stops scheduled retries until a manual test or pairing.
- Network checks do not require root. The connected-device foreground service uses the CHANGE_NETWORK_STATE prerequisite and does not change routes.

### Icon tests

While parked, test notifications first, granting permission on Android 13+. Then test native su. The optional root helper uses app_process and Android's private status bar service to request a temporary pulse_wan_probe slot for 15 seconds. No firmware edits. Record OS version, visible position, legibility, log and whether the icon disappeared. Reboot if the slot persists. A successful call does not guarantee a visible icon.

### Build and test

Run `bash build.sh` with JDK 22, Python 3, zip, Android SDK platform 36 and Build Tools 36.0.0. Set ANDROID_HOME if needed. The script runs JVM checks for address selection, trust matching and challenge calculations, generates a local test key, and writes a signed APK and source archive to ../outputs. Keep the key private and reuse it for updates.

On hardware, verify network handover, fixed IP retention after relaunch, recovery after a router restart, a changed certificate with no credential submission, and forgetting a saved router.

## Licence

Released under the [Apache License 2.0](LICENSE).
