#!/usr/bin/env bash
# Builds a signed APK of Myška Nelka using Ubuntu's Android tools:
#   apt-get install aapt zipalign apksigner dalvik-exchange android-sdk-platform-23
set -euo pipefail
cd "$(dirname "$0")"
JAR=/usr/lib/android-sdk/platforms/android-23/android.jar
# App content lives in ../docs/index.html (served by GitHub Pages); bundle a copy into the APK
mkdir -p app/assets && cp ../docs/index.html app/assets/index.html
KS=${KEYSTORE:-release.keystore}
[ -f "$KS" ] || { echo "Missing signing key: put release.keystore here (from the project backup) or set KEYSTORE=path"; exit 1; }
B=build; rm -rf $B; mkdir -p $B/classes $B/dex
aapt package -f -M app/AndroidManifest.xml -S app/res -A app/assets -I $JAR \
  --min-sdk-version 24 --target-sdk-version 34 -F $B/unsigned.apk
javac -source 8 -target 8 -Xlint:-options -encoding UTF-8 -bootclasspath $JAR -d $B/classes $(find app/src -name '*.java')
dalvik-exchange --dex --min-sdk-version=24 --output=$B/dex/classes.dex $B/classes
(cd $B/dex && aapt add ../unsigned.apk classes.dex >/dev/null)
zipalign -f -p 4 $B/unsigned.apk $B/aligned.apk
apksigner sign --ks "$KS" --ks-key-alias ff2 --ks-pass pass:firstfriends \
  --key-pass pass:firstfriends --out MyskaNelka.apk $B/aligned.apk
apksigner verify -v MyskaNelka.apk | head -4
echo "OK: $(pwd)/MyskaNelka.apk"
