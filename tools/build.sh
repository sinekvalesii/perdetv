set -e; unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS; cd "$(dirname "$0")/.."; rm -f Perde.apk; AJ=/usr/lib/android-sdk/platforms/android-23/android.jar
rm -rf build/apk; mkdir -p build/apk/cls build/apk/x
javac -encoding UTF-8 -nowarn -source 8 -target 8 -bootclasspath $AJ -cp "$(ls app/libs/*.jar | tr '\n' ':')" -d build/apk/cls $(find app/src -name '*.java') 2>build/javac.log || { cat build/javac.log; exit 1; }
test -f build/apk/cls/com/selcukyus/perde/MainActivity.class
[ -f tools/r8.jar ] || curl -sfL -o tools/r8.jar https://dl.google.com/dl/android/maven2/com/android/tools/r8/8.2.47/r8-8.2.47.jar
(cd build/apk/cls && jar cf ../app.jar .); java -cp tools/r8.jar com.android.tools.r8.D8 --release --min-api 21 --lib $AJ --output build/apk build/apk/app.jar app/libs/*.jar 2>&1 | grep -iE "^error" || true
test -f build/apk/classes.dex
aapt package -f -M app/AndroidManifest.xml -S app/res -A app/assets -I $AJ -0 bin -F build/apk/u.apk
cd build/apk; unzip -q -o u.apk AndroidManifest.xml -d x; python3 ../../tools/patch.py x/AndroidManifest.xml; (cd x && zip -q ../u.apk AndroidManifest.xml); cp ../../app/tables/* .; zip -q u.apk classes.dex table_s*
zipalign -f 4 u.apk a.apk; cd ../..
# Imza: kendi anahtarinla imzala. PERDE_KS (anahtar dosyasi) ve PERDE_KS_PASS (sifre) ortam degiskenlerini ver.
KS="${PERDE_KS:-data/key.jks}"; : "${PERDE_KS_PASS:?PERDE_KS_PASS ortam degiskenini ayarla}"
[ -f "$KS" ] || { mkdir -p "$(dirname "$KS")"; keytool -genkeypair -keystore "$KS" -storepass "$PERDE_KS_PASS" -alias perde -keyalg RSA -keysize 2048 -validity 12000 -dname "CN=Perde TV" 2>/dev/null; }
apksigner sign --ks "$KS" --ks-pass env:PERDE_KS_PASS --min-sdk-version 21 --out Perde.apk build/apk/a.apk
apksigner verify --min-sdk-version 21 -v Perde.apk | grep -E 'Verif'; ls -l Perde.apk
