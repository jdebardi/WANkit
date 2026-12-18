# WANkit

WANkit is a lightweight WAN monitor for Android head units. It’s designed to show which connection is providing internet access, even when Android sees a USB cellular modem as Ethernet. The status bar indicators show cellular technology and signal strength, the active Ethernet port or Wi-Fi signal strength.

[Download the signed APK](https://github.com/jdebardi/WANkit/releases/latest) · Android 12–14 · Apache 2.0

## Dashboard and setup

Install v1.0 over the existing signed WANkit app. Paired routers reconnect automatically. On a new install, choose **Set up a router** or **Explore a Spitz AX demo**. The demo cycles through four sample links without publishing sample readings to Android. Real monitoring can continue while the demo is open.

1. Choose the default gateway or save a fixed IP. Check the API, confirm the router fingerprint and sign in.
2. Review detected interfaces. Tap a row to name it, override the type, hide it or reset the mapping. Mappings are local to the trusted certificate. Priorities remain router-controlled. A hidden preferred link keeps a generic indicator rather than promoting a backup.
3. Choose icon placement, operator visibility, SIM number and an A–Z Wi-Fi marker. The preview uses examples. These settings apply across routers, including when edited from demo mode.
4. **Foreground only** means checks run while WANkit is open. Start background checks to switch to **Background active** and keep the indicators updated after leaving the app. Use **Settings → Diagnostics** to reach the original test screen, including USB diagnostics, router pairing and the fixed 24-second icon test. That test uses its original sample icons.

Wi-Fi, cellular and Ethernet 1/2 have dedicated symbols. USB tethering, satellite, VPN and other types use a generic symbol. A type override cannot supply missing signal data. Generic OpenWrt discovery uses available default routes and recognised failover members. Interfaces absent from both sources may be missing from the inventory.

**Version 1.0** tests connections to GL.iNet and OpenWrt routers and scans USB interfaces for Quectel modems such as the EG25-G. The status bar tests use simulated data. Background checks track IPv4 link health. WANkit uses the sole healthy link, an explicit active interface or an inferred failover winner from distinct lowest metrics. Multiple links without a clear winner display paired arrows. For Wi-Fi plus modem only, set Failover fallback to match your router if automatic selection is inconclusive. This local preference never changes router settings. Leave Automatic selected for load balancing. At the first launch with a detected Quectel 2c7c:0125 and no prior USB choice, WANkit offers root monitoring. Choose Not now to dismiss it and enable later in Settings. Detection itself is passive.

### Live modem indicator

Select GL.iNet 443 /rpc, sign in and start background checks. Use Automatic placement for native su. The app refreshes the authenticated modem reading every 10 seconds during background checks. SIM number and technology require recognisable fields. The five-bar estimate uses RSRP thresholds of −85, −95, −105 and −115 dBm. A tower means both signal and technology are unavailable. A question mark below a known technology means no recognised signal reading. C means unknown cellular technology. Known EE, Vodafone, Three and O2 names can use separate operator icons. Unrecognised operators have no second icon. Missing or multiple modem entries fall back to API status. The 24-second test overrides the live indicator temporarily.

## Network tree and direct modem

The dashboard uses Android's local network list and highlights the default for WANkit. Remaining connections are unranked. A connected router's reported interfaces appear below it in ascending priority order. Equal or missing priorities do not establish an order. Only demo mode supplies sample links. Router children are cleared when no current router inventory is available.

Enable **Settings → USB modem** on a trusted rooted device to inspect Ethernet adapters and monitor a direct Quectel 2c7c:0125 modem. When Android's default interface maps to that USB device, the indicator uses M in place of the router SIM number. The reading comes from the serial query and is separate from the router. Bars are an estimate from CSQ in five bands. A dash indicates unavailable signal. USB operator identification is not included. A VPN may hide the default. WANkit does not set local priorities.

## Startup and wake

Start background checks once after upgrading from v0.21. WANkit remembers that choice for normal boot after user unlock and future app updates. Stop background checks or turn off Resume after boot to disable automatic starts. Settings → Startup & wake shows the five latest monitoring events and Android’s last available process exit reason. The service listens for screen wake and checks elapsed time against uptime to detect suspension without a screen event. It refreshes network discovery and icons without a wake lock.

From v1.1, screen-off clears live WANkit icons. On wake the monitor refreshes its network readings. A single Android elapsed-time alarm is rescheduled every 10 seconds while monitoring. If the process dies, the check becomes due within 30 seconds and waits for Android to be awake, interactive and unlocked. Android can delay delivery. The alarm cannot wake the vehicle. Stopping background checks cancels it.

In Settings under Startup & wake, tap **Wake recovery timing** and allow Alarms & reminders for more precise delivery. **Root wake recovery** is optional and off by default. From v1.2 this also runs a separate Android service in the same APK (process `:wake`). It listens for screen wake and compares elapsed time with uptime every ten seconds while the CPU runs. It sends a private wake event to WANkit, which checks monitoring preferences, unlock state and notification permission before requesting a restart. Only a blocked restart can trigger native su for recovery. There is no second install or privileged daemon. Android can reclaim the listener when the foreground monitor dies. Force stop stops both processes and cancels the alarm. To test, look for “Wake listener ready” under Startup & wake, then check for “Wake listener triggered” or “Listener recovery” after sleep. If Android delivers the check but blocks the normal service start, this option uses native su to request a start of WANkit’s own background service. It does not open the dashboard. Check the event log for Wake recovery, Root-recovery or Service restored. Test on the target firmware before relying on this feature. A force-stop or firmware that clears alarms can prevent recovery. If both processes disappear before screen-off, icons can remain until the next successful helper connection.

Allow notifications and permit auto-start where the head unit offers that setting. Android battery restrictions, force-stop and vendor task killers can prevent automatic recovery. Open WANkit after a blocked start. A device that kills the process on suspend without restoring it or broadcasting boot may need a vendor auto-start option. Test both a cold boot and a normal vehicle sleep cycle.

## Refreshing icons

In Diagnostics the 24-second placement test starts with a synthetic 2G M and two bars. The expected live icon is shown separately. Start background checks to publish live readings. Clear and refresh WANkit icons removes both WANkit slots via the helper and reapplies the current reading if monitoring is running. The helper also expires stale icons after about one minute without a heartbeat.

## Router interface

In Settings → Router setup → Router interface, Automatic prefers an exact gateway match for a fixed IPv4 target, then the most specific matching network prefix. In gateway mode it uses an eligible local gateway. Detected Quectel adapters are excluded when USB monitoring identifies them. You can select a specific Android interface to keep router API requests on that network. An unavailable selection waits and never falls back to another adapter. Review the selection if Android renames adapters. Router access uses Android network-bound HTTPS and is independent of USB default monitoring. No system routes are modified.

## Local Ethernet

Under Settings → Diagnostics, tap **Inspect local Ethernet**. Android reports the current default network for WANkit. Optional native root inspection matches the network device to its USB ancestor and lists default route metrics per table and IP family. A Quectel match identifies the USB modem family. An onboard adapter can only be inferred, and a physical RJ45 socket can itself use a USB controller. An implicit metric means the route output omitted it. A VPN or app-specific policy can change which network carries traffic. This snapshot does not alter routing or bind WANkit to an adapter.

## USB modem diagnostics

While parked, tap **Scan USB modem** with the enclosure connected. The inventory refreshes every three seconds while visible. Copy the result or take a screenshot. It lists USB vendor/product IDs, interface numbers, class/subclass/protocol and bulk endpoint directions. No serial numbers, SIM identifiers or credentials are collected by this scan.

The Ethernet arrows describe the local link. They do not identify the upstream technology. Quectel 2c7c:0125 is shared across models. Interface 2 with a vendor-specific class and both bulk directions is a candidate only. The scan never opens a device, claims an interface, detaches a driver or sends AT commands. It does not read live signal strength or alter Android's Ethernet icon.

For a separate one-time check, tap **Test Quectel signal once** and grant USB access when prompted. WANkit tries only interface 2 (ff/00/00) on 2c7c:0125 without forcing driver detachment. It sends AT, AT+CSQ and AT+QNWINFO, displays network technology and raw CSQ if available and releases the port. Live USB monitoring is separately enabled in Settings.

If interface 2 cannot be claimed, the optional **Test Quectel serial port via root** checks for a kernel serial device mapped to that interface. It uses native su, checks visible port users and skips the query if a user is detected. The check cannot exclude races or processes hidden by Android. Only run it while parked. It temporarily sets raw serial mode and attempts to restore the original settings on exit. It never forcibly detaches a driver. This one-time test is separate from the router and does not feed the status bar.

## OpenWrt cellular signal

On a GL.iNet Spitz AX (GL-X3000), the OpenWrt API returned permission denied for `modem.signal.get_signals` even though the router could read the signal locally. The following fix worked with an rpcd login that already had wildcard read access. No package install is required. Skip this if the native GL.iNet API already works for you.

On your own router, connect via SSH and check for the method and a current reading.

```sh
ubus -v list modem.signal
ubus call modem.signal get_signals '{"time":1}'
uci show rpcd | grep -E '\.(username|read)='
```

Continue only if the local call returns signal data and WANkit reports permission denied. The rule below adds read access to that one method for all accounts matching the new group, including wildcard readers. It does not restrict existing root permissions. For a restricted account, grant only the new read group in addition to its existing permissions. Do not add a wildcard.

```sh
( set -C
cat > /usr/share/rpcd/acl.d/wankit.json <<'EOF'
{
  "wankit": {
    "description": "WANkit cellular signal monitoring",
    "read": { "ubus": { "modem.signal": ["get_signals"] } }
  }
}
EOF
)
```

If the file exists, review it before proceeding. In Settings open Diagnostics, select OpenWrt and tap Test connection for a fresh login. Look for SIM, network type and RSRP. WANkit calculates bars from RSRP, so the router may show a different count. This method may omit the operator name.

To undo, remove only the file you created with `rm /usr/share/rpcd/acl.d/wankit.json`. Existing sessions can retain access until they expire. Check the rule again after firmware upgrades.

## GL.iNet and OpenWrt connection tests

Targets Android 12–14 and the Spitz AX GL-X3000 with GL.iNet 4.8.5. The app checks the local connection and tests authenticated access. The 24-second icon test uses simulations. Router compatibility and system icon placement need hardware testing.

### Set up while parked

1. Connect the head unit directly to the router via Ethernet or Wi-Fi. Check local HTTPS access on port 443 under Security → Admin Access. Force HTTPS is optional. Leave WAN remote access disabled.
2. Leave **Use default gateway** enabled for automatic updates. To use a fixed IPv4 address, turn it off. The first switch copies the gateway if available. Edit the address or tap **Use current gateway**, then **Save fixed IP**. Switching back to automatic retains the last saved IP.
3. With **API provider → Automatic**, tap **Test both APIs**. This probes the three HTTPS endpoints below without passwords or tokens. A responding endpoint is only a candidate. Automatic mode prefers a matching saved certificate, then uses the order below. It signs in to the selected endpoint only.
4. To compare authenticated access, select each responding provider in turn and tap **Test connection**. The GL.iNet probe requests a root challenge. OpenWrt probes request an anonymous method list or session access check.
5. Tap **Review router and sign in**. Compare the SHA-256 fingerprint with the certificate of that port on a separately trusted connection. Only proceed if it matches. GL.iNet uses root challenge-response. OpenWrt sends the entered username and password inside the verified TLS connection using session.login. Use a restricted account if available.
6. Check system information access on GL.iNet or the count of up interfaces on OpenWrt. Both try modem.get_status when available. If that fails for a cellular OpenWrt route, WANkit also checks the selected interface and its IPv4 parent for optional modem fields in network.interface.dump. If strength remains unknown, OpenWrt also tries modem.signal.get_signals with time=1 and reports the outcome in Diagnostics. On rejection, Diagnostics reports the numeric JSON-RPC error when available and checks session.access for that exact method. An allowed permission does not establish that the object exists. This optional method was verified on the Spitz AX after [granting signal access](#openwrt-cellular-signal). Firmware support varies. This does not run shell commands on the router. GL.iNet uses repeater.get_status and kmwan status/config. WANkit recognises GL.iNet kmwan.get_config mode 0 as Failover, verified against the Spitz AX admin panel. The selected link is inferred from health and priority. OpenWrt reads network.interface.dump and infers the preferred main IPv4 default by metric, excluding down interfaces. Policy defaults are candidates only for matched kmwan failover members. The IPv4 child modem_0001_4 maps to modem_0001. It tries network.wireless.status and iwinfo.info for the selected device. When needed, WANkit requests only the kmwan configuration via uci.get and lists IPv4 metrics in ascending order. Failover priority can override main route metrics when all candidates are covered. Without live health data this remains an estimate. Equal metrics remain ambiguous. Interface names and protocols are hints. A tower indicates a cellular route with no signal or technology reading. Policy routing can override the main route. Status fields refresh every 30 seconds in the foreground or 10 seconds with background checks enabled. Interface availability alone does not establish the selected WAN. The last working native su syntax is remembered, with su 0 sh -c tried first on a fresh install. Missing or denied optional methods do not imply a bad login. Record the results before switching providers. Share only status text, never passwords or session IDs.
7. Optionally start background checks and allow notifications. Checks run every 30 seconds while connected. Tap a notification to review a changed router. Stop checks in the app. Settings survive restarts. Start once on v0.22 or later to remember your choice across reboots.

| Provider | Local HTTPS path | Test |
| --- | --- | --- |
| GL.iNet | 443 /rpc | system.get_info |
| OpenWrt on LuCI port | 8443 /ubus/ | network.interface dump |
| Standard OpenWrt | 443 /ubus/ | network.interface dump |

**Custom HTTPS endpoint** allows a different port or path, such as /ubus without the trailing slash. Choose the matching protocol. LuCI availability alone does not guarantee a working ubus bridge. No browser session or cookie login is implemented.

### Trust and limitations

- Uses the active physical Ethernet or Wi-Fi network, preferring Ethernet when neither is Android's default. Ignores cellular and VPN interfaces. The local network type does not identify the WAN.
- Trust is based on the exact HTTPS leaf certificate, including self-signed certificates. This substitutes manual verification for public CA, hostname and expiry checks. Use a router with a unique certificate and private key. A shared factory certificate cannot distinguish individual routers.
- Unknown certificates never receive a login response or saved session. A compatible router with a changed certificate requires fresh confirmation and password entry. HTTP fallback and redirects are disabled. An incompatible device may just show a connection error.
- Pins and credentials are separate per protocol, port and path. Changing the router IP does not change the pin. Forget removes only the selected endpoint. The password is stored using AES-GCM with an Android Keystore key bound to the fingerprint through authenticated data. Session tokens stay in memory. Rooted devices can expose secrets to other privileged software.
- The GL.iNet challenge supports crypt algorithms 1, 5 and 6 with default rounds and MD5 or SHA-256 outer hashes. GL.iNet sign-in checks system.get_info. There are no router configuration writes. A rejected login stops scheduled retries until a manual test or pairing.
- Network checks do not require root. The connected-device foreground service uses the CHANGE_NETWORK_STATE prerequisite and does not change routes.

### Root diagnostics and icon placement

Park before testing. No router login is required. Select **Placement → Automatic** and start the 24-second icon test. Notifications are the initial default so opening the APK never silently requests root. The selection persists. Automatic tries native su, an existing ADB helper, then notifications. Native su and ADB modes only try the chosen privileged method before falling back to notifications.

- The five samples are EE only, EE with SIM 1 and 5G, VF with SIM 2 and 4G, Ethernet 2 and Wi-Fi R. Each lasts four seconds after setup. Confirm visibility yourself. A successful call only proves SystemUI accepted it.
- The selectable log reports the visible su binary path when available, attempted syntax, errors and active method. A denied root request is not a reason to disable Android security. Use notification mode if necessary.
- The helper only sets or clears two app-specific slots. It neither replaces Android's Ethernet icon nor changes the system partition. Stop the test to clear the samples. Reboot if an abrupt interruption leaves an icon behind.
- During background checks the live symbol follows the IPv4 selection. Inferences cannot establish the path taken by individual connections. Android still requires a foreground-service notification. After SystemUI acknowledges right-side placement, the service switches to a separate channel with a small dot. To hide it, open Right-side background notification settings and disable only Right-side background monitor. Leave Router connection and WANkit indicators enabled for fallback.

### Optional ADB helper

On a trusted Mac, connect only the intended authorised device. Run the generated WANkit-ADB-v1.0.sh with bash only if the device supports adb root. This restarts ADB with elevated privileges if required and checks the installed APK hash before launching. Keep Terminal open and select ADB helper in the app. Stop the test and background checks before pressing Ctrl+C. The script attempts to restore ADB privileges on exit. If interrupted, check with adb shell id and use adb unroot as needed. Do not leave elevated ADB unattended.

The ADB helper runs for the terminal session only. Both ends check peer UIDs. Device SELinux policy may block local sockets. The native helper instead uses a pipe. Neither accepts arbitrary commands. The app transmits only predefined icon indices.

### Build and test

Run `bash build.sh` with JDK 22, Python 3, zip, Android SDK platform 36 and Build Tools 36.0.0. Set ANDROID_HOME if needed. The script runs JVM checks for address selection, trust matching and challenge calculations, generates a local debug key by default, and writes a signed APK and source archive to ../outputs. Keep the key private and reuse it for updates.

Set JSON_JAR to an org.json JAR (tested with 20231013) to include the simulated RPC tests. This dependency is for desktop tests only.

On hardware, verify network handover, fixed IP retention after relaunch, recovery after a router restart, a changed certificate with no credential submission, and forgetting a saved router.

## Licence

Released under the [Apache License 2.0](LICENSE).

## Signing

For release builds set `WANKIT_KEYSTORE` and `WANKIT_PASSWORD_FILE` to private paths outside the checkout. The signing alias is `wankit`. The debug key cannot update a release installation.

Release certificate SHA-256: `7262b598c7f5b610907bac950fa53fc4f37263fd78efc7b83556e926358af632`.

## Automated builds and releases

[Android workflow](https://github.com/jdebardi/WANkit/actions/workflows/android.yml) · [Releases](https://github.com/jdebardi/WANkit/releases)

Pushes, pull requests and manual runs test the app and build a debug APK. Debug builds use disposable keys. They cannot update the official app. Use an emulator for testing.

Release signing requires the repository administrator to configure a protected release environment with a required reviewer and a tag-only deployment policy. The environment holds ANDROID_KEYSTORE_BASE64, ANDROID_KEYSTORE_PASSWORD and ANDROID_KEY_ALIAS. Restrict creation, updates and deletion of v* tags to admins. Never place signing credentials in the repository or in repository-wide secrets.

1. Increment versionCode and versionName in AndroidManifest.xml. Merge into main and check the build results.
2. Create a protected tag at the current main commit. For example, versionName 1.2.3 needs the tag v1.2.3.
3. Review the tag, source, workflow and build results before approving the release job in Actions. Reject unexpected requests.
4. Signing runs separately without a source checkout. A separate publishing job creates the release with the signed APK and SHA256SUMS. Download both and run `shasum -a 256 -c SHA256SUMS` in their directory.

Manual workflow runs never publish a release. Verify the APK signing certificate independently against the SHA-256 fingerprint above.
