#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
JH=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home
export JAVA_HOME="$JH"; export PATH="$JH/bin:$PATH"
SDK="$HOME/geely-ex2-app/toolchain/sdk"; BT="$SDK/build-tools/34.0.0"; AJ="$SDK/platforms/android-28/android.jar"
KEY="$HOME/geely-ex2-app/tempprobe/platkey"
rm -rf obj classes.dex *.apk compiled_res.zip; mkdir -p obj
"$BT/aapt2" compile --dir res -o compiled_res.zip
"$BT/aapt2" link -o base.apk -I "$AJ" --manifest AndroidManifest.xml \
  -R compiled_res.zip --min-sdk-version 28 --target-sdk-version 28 --auto-add-overlay -A assets
"$JH/bin/javac" --release 17 -classpath "$AJ" -d obj $(find src -name '*.java')
"$BT/d8" --min-api 28 --lib "$AJ" --output . $(find obj -name '*.class')
cp base.apk unsigned.apk && zip -qj unsigned.apk classes.dex
"$BT/zipalign" -f 4 unsigned.apk aligned.apk
"$BT/apksigner" sign --key "$KEY/platform.pk8" --cert "$KEY/platform.x509.pem" --out customhorn.apk aligned.apk 2>/dev/null
rm -f base.apk unsigned.apk aligned.apk classes.dex compiled_res.zip
echo "OK -> customhorn.apk ($(ls -la customhorn.apk|awk '{print $5}') bytes)"
