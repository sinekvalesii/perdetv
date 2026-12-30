# "TV listesinde goster" kisayolu. Ana uygulamayla ayni anahtarla imzala; sonra tools/build.sh calistir.
set -e; unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS; cd "$(dirname "$0")"; T="$(cd .. && pwd)"; : "${PERDE_KS_PASS:?PERDE_KS_PASS ortam degiskenini ayarla}"; AJ=/usr/lib/android-sdk/platforms/android-23/android.jar; rm -rf b; mkdir -p b/c
javac -encoding UTF-8 -nowarn -source 8 -target 8 -bootclasspath $AJ -d b/c $(find src -name '*.java') 2>/dev/null
java -cp $T/tools/r8.jar com.android.tools.r8.D8 --release --min-api 21 --lib $AJ --output b $(find b/c -name '*.class')
aapt package -f -M AndroidManifest.xml -S res -I $AJ -F b/u.apk; (cd b; zip -q u.apk classes.dex; zipalign -f 4 u.apk a.apk)
apksigner sign --ks "${PERDE_KS:-$T/data/key.jks}" --ks-pass env:PERDE_KS_PASS --min-sdk-version 21 --out kisayol.apk b/a.apk; apksigner verify --min-sdk-version 21 kisayol.apk; cp kisayol.apk $T/app/assets/kisayol.apk
