#!/bin/bash
set -eu
sdk=${ANDROID_HOME:-$HOME/Library/Android/sdk}
export PATH="$sdk/build-tools/36.0.0:$PATH"
jar="$sdk/platforms/android-36/android.jar"
version=$(python3 -c 'import xml.etree.ElementTree as ET; print(ET.parse("AndroidManifest.xml").getroot().attrib["{http://schemas.android.com/apk/res/android}versionName"])')
[[ "$version" =~ ^[0-9]+[.][0-9]+([.][0-9]+)?$ ]] || exit 1
mkdir -p res/drawable out/classes out/check ../outputs
javac --release 8 -d out/check ResumePolicy.java UsbProfile.java Direct.java RouterPath.java Ethernet.java Port.java Api.java Address.java Auth.java tests/Checks.java
java -cp out/check com.jdebardi.wankit.Checks
if [ -n "${JSON_JAR:-}" ]; then
  javac --release 8 -cp "$JSON_JAR:out/check" -d out/check Radio.java Links.java Wan.java OpenRoutes.java LinkReport.java Rpc.java tests/RpcChecks.java
  java -cp "$JSON_JAR:out/check" com.jdebardi.wankit.RpcChecks
fi
python3 icons.py
aapt2 compile --dir res -o out/r.zip
aapt2 link -I "$jar" --manifest AndroidManifest.xml --java out -o out/base.apk out/r.zip
javac --release 8 -d out/check Direct.java Frames.java tests/FrameChecks.java out/generated/RadioIds.java out/com/jdebardi/wankit/R.java
java -cp out/check com.jdebardi.wankit.FrameChecks
javac --release 8 -cp "$jar" -d out/classes *.java out/generated/RadioIds.java out/com/jdebardi/wankit/R.java
d8 --min-api 31 --lib "$jar" --output out out/classes/com/jdebardi/wankit/*.class
mkdir -p out/META-INF; cp LICENSE out/META-INF/LICENSE
(cd out && zip -q base.apk classes.dex META-INF/LICENSE)
zipalign -f 4 out/base.apk out/aligned.apk
if [ -n "${WANKIT_KEYSTORE:-}" ]; then
  : "${WANKIT_PASSWORD_FILE:?Set the path to the keystore password file}"
  apk=../outputs/WANkit-v${version}.apk
  apksigner sign --ks "$WANKIT_KEYSTORE" --ks-key-alias wankit --ks-pass "file:$WANKIT_PASSWORD_FILE" --out "$apk" out/aligned.apk
  helper=../outputs/WANkit-ADB-v${version}.sh
else
  apk=../outputs/WANkit-debug.apk
  helper=../outputs/WANkit-ADB-debug.sh
  if [ ! -f out/debug.jks ]; then
    keytool -genkeypair -alias debug -keystore out/debug.jks -storepass android -keypass android -keyalg RSA -validity 365 -dname CN=WANkitDebug
  fi
  apksigner sign --ks out/debug.jks --ks-pass pass:android --out "$apk" out/aligned.apk
fi
apksigner verify --verbose "$apk"
aapt2 dump badging "$apk" | head -10
zip -q ../outputs/WANkit-Source.zip tests/*.java *.java AndroidManifest.xml build.sh icons.py README.md .gitignore LICENSE
hash=$(shasum -a 256 "$apk" | awk '{print $1}')
sed "s/BUILD_HASH/$hash/" adb-helper.sh > "$helper"
zip -q ../outputs/WANkit-Source.zip adb-helper.sh
