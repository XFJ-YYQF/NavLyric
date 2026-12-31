#!/usr/bin/env bash
# 依赖（Ubuntu 24.04）：openjdk aapt aidl apksigner zipalign dalvik-exchange android-sdk-platform-23
# 签名：KEYSTORE / KEYSTORE_PASS / KEY_ALIAS；未设置时生成仅供调试的临时密钥
set -euo pipefail
cd "$(dirname "$0")"
SDK=/usr/lib/android-sdk/platforms/android-23
AJ=$SDK/android.jar
API=third_party/superlyricapi
B=build
VERSION=$(sed -n 's/.*android:versionName="\([^"]*\)".*/\1/p' AndroidManifest.xml)
rm -rf $B dist; mkdir -p $B/{gen,obj,stubs} dist

for f in $(find $API/aidl -name 'ISuper*.aidl'); do
  aidl -I$API/aidl -p$SDK/framework.aidl -o$B/gen "$f"
done
JAVAC="javac -nowarn -encoding utf8 -source 8 -target 8"
$JAVAC -cp $AJ -d $B/stubs $(find stubs -name '*.java')
$JAVAC -cp $AJ:$B/stubs -d $B/obj $(find src $API/java $B/gen -name '*.java')
dalvik-exchange --dex --min-sdk-version=26 --output=$B/classes.dex $B/obj
aapt package -f -M AndroidManifest.xml -S res -A assets -I $AJ -0 arsc -F $B/unsigned.apk
zip -qj $B/unsigned.apk $B/classes.dex
zipalign -f -p 4 $B/unsigned.apk $B/aligned.apk

if [ -z "${KEYSTORE:-}" ]; then
  echo "未提供签名密钥，使用临时密钥"
  KEYSTORE=$B/debug.jks KEYSTORE_PASS=android KEY_ALIAS=debug
  keytool -genkeypair -keystore $KEYSTORE -storepass android -keypass android -alias debug \
    -keyalg RSA -validity 10000 -dname CN=Debug
fi
export KEYSTORE_PASS
apksigner sign --ks "$KEYSTORE" --ks-key-alias "$KEY_ALIAS" --ks-pass env:KEYSTORE_PASS \
  --v4-signing-enabled false --out "dist/NavLyric-$VERSION.apk" $B/aligned.apk
apksigner verify "dist/NavLyric-$VERSION.apk"
echo "dist/NavLyric-$VERSION.apk"
