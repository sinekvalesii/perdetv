set -e; unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS; cd /home/claude/tv; AJ=/usr/lib/android-sdk/platforms/android-23/android.jar
rm -rf build/apk; mkdir -p build/apk/cls build/apk/x
javac -encoding UTF-8 -nowarn -source 8 -target 8 -bootclasspath $AJ -d build/apk/cls $(find app/src -name '*.java') 2>build/javac.log || { cat build/javac.log; exit 1; }
test -f build/apk/cls/com/selcukyus/perde/MainActivity.class
dalvik-exchange --dex --min-sdk-version=21 --output=build/apk/classes.dex build/apk/cls
aapt package -f -M app/AndroidManifest.xml -S app/res -A app/assets -I $AJ -0 bin -F build/apk/u.apk
cd build/apk; unzip -q -o u.apk AndroidManifest.xml -d x; python3 ../../tools/patch.py x/AndroidManifest.xml; (cd x && zip -q ../u.apk AndroidManifest.xml); zip -q u.apk classes.dex
zipalign -f 4 u.apk a.apk; cd ../..
# Imza: kendi anahtarinla imzala. PERDE_KS (anahtar dosyasi) ve PERDE_KS_PASS (sifre) ortam degiskenlerini ver.
KS="${PERDE_KS:-data/key.jks}"; : "${PERDE_KS_PASS:?PERDE_KS_PASS ortam degiskenini ayarla}"
[ -f "$KS" ] || { mkdir -p "$(dirname "$KS")"; keytool -genkeypair -keystore "$KS" -storepass "$PERDE_KS_PASS" -alias perde -keyalg RSA -keysize 2048 -validity 12000 -dname "CN=Perde TV" 2>/dev/null; }
apksigner sign --ks "$KS" --ks-pass env:PERDE_KS_PASS --min-sdk-version 21 --out Perde.apk build/apk/a.apk
apksigner verify --min-sdk-version 21 -v Perde.apk | grep -E 'Verif'; ls -l Perde.apk
