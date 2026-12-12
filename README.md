# Pulse WAN

A lightweight Android app for Oceanlink Pulse. The goal is to show the active WAN, cellular signal and network technology, Ethernet port or Wi-Fi strength from a GL.iNet router in the Android status bar.

## Current status

Android 12–14 icon placement experiment. No router access yet. Target router is the Spitz AX GL-X3000 with GL.iNet 4.8.5, reached over Ethernet or Wi-Fi. The eventual WAN display must follow router failover independently of the local link.

Run bash build.sh with JDK 22, Python 3, zip, Android SDK platform 36 and Build Tools 36.0.0. Set ANDROID_HOME if needed. The script generates a local test key and writes the signed APK to ../outputs.

While parked, test notifications first, granting permission on Android 13+. Then test native su. The root helper uses app_process and Android's private status bar service to request a temporary pulse_wan_probe slot for 15 seconds. No firmware edits. Record OS version, visible position, legibility, log and whether the icon disappeared. Reboot if the slot persists. A successful call does not guarantee a visible icon.

## Licence

Released under the [Apache License 2.0](LICENSE).

## Gateway discovery in v0.2

The test app displays the IPv4 default gateway as the assumed router while open. It follows route changes and prefers Android's active Ethernet or Wi-Fi network. If neither is the default, it checks Ethernet before Wi-Fi. It skips VPN and cellular interfaces. No root or router login is needed.

Test by switching between Ethernet and Wi-Fi, then disconnecting both. The address should update or clear. The local connection type does not identify the router's upstream WAN. Gateway discovery alone does not authenticate a router.
