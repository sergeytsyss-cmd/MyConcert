#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-../.android-sdk}}"
PLATFORM="$SDK/platforms/android-35/android.jar"
BT="$SDK/build-tools/35.0.0"
if [[ ! -x "$BT/aapt2" ]]; then BT="$SDK/build-tools/android-15"; fi
[[ -f "$PLATFORM" && -x "$BT/aapt2" ]] || { echo "Install Android SDK platform 35 and Build Tools 35.0.0"; exit 1; }
python3 fetch-dependencies.py
rm -rf build
mkdir -p build/{classes,dex,assets,jarres}
unzip -qo libs/pdfbox-android-2.0.27.0.aar 'assets/*' -d build
if [[ -d app/src/main/assets ]]; then cp -a app/src/main/assets/. build/assets/; fi
unzip -p libs/pdfbox-android-2.0.27.0.aar classes.jar > libs/pdfbox-android-2.0.27.0.jar
"$BT/aapt2" compile --dir app/src/main/res -o build/res.zip
"$BT/aapt2" link -I "$PLATFORM" --manifest app/src/main/AndroidManifest.xml --min-sdk-version 24 --target-sdk-version 34 -A build/assets -o build/base.apk build/res.zip
CP=$(printf ':%s' libs/*.jar)
if command -v javac >/dev/null; then
  javac -encoding UTF-8 -source 8 -target 8 -cp "$PLATFORM${CP}" -d build/classes $(find app/src/main/java compatibility/src -name '*.java')
else
  java -jar tools/ecj-3.38.0.jar -encoding UTF-8 -1.8 -proc:none -classpath "$PLATFORM${CP}" -d build/classes $(find app/src/main/java compatibility/src -name '*.java')
fi
(cd build/classes && zip -q -r ../ourclasses.jar .)
# Remove only the two substituted library components; retain original inputs for reproducibility.
mkdir -p build/compat-libs
python3 compatibility/prepare_libraries.py
# Tree-shake unreferenced spreadsheet/presentation code while preserving app and crypto names.
java -Xmx2g -cp "$BT/lib/d8.jar" com.android.tools.r8.R8 --classfile --release --no-data-resources --pg-conf compatibility/shrink.pro --lib "$PLATFORM" --output build/shrunk.jar build/ourclasses.jar build/compat-libs/*.jar
"$BT/d8" --min-api 24 --lib "$PLATFORM" --output build/dex build/shrunk.jar
# Include non-class Java resources needed by document readers, plus all third-party licenses.
python3 - <<'PY'
import zipfile,glob,os,shutil
shutil.copyfile('build/base.apk','build/unsigned.apk')
seen=set()
with zipfile.ZipFile('build/unsigned.apk','a',zipfile.ZIP_DEFLATED) as out:
    seen.update(out.namelist())
    for path in sorted(glob.glob('build/dex/*.dex')):
        out.write(path,os.path.basename(path),compress_type=zipfile.ZIP_DEFLATED)
    for jar in sorted(glob.glob('libs/*.jar')):
        with zipfile.ZipFile(jar) as j:
            for n in j.namelist():
                if n.endswith('/') or n.endswith('.class') or n.startswith('META-INF/versions/') or n in seen:continue
                if 'log4j-api' in jar and not n.startswith('META-INF/'):continue
                if n.startswith('META-INF/'):
                    if any(x in n.upper() for x in ('LICENSE','NOTICE','DEPENDENCIES')):
                        nn='assets/third_party/'+os.path.basename(jar)+'/'+n.split('/')[-1]
                        if nn not in seen:out.writestr(nn,j.read(n));seen.add(nn)
                    continue
                out.writestr(n,j.read(n));seen.add(n)
PY
python3 compatibility/repack.py
"$BT/zipalign" -f -p 4 build/unsigned.apk build/aligned.apk
if [[ -n "${MYCONCERT_KEYSTORE:-}" ]]; then
  : "${MYCONCERT_KEY_ALIAS:?Set your signing key alias}"
  : "${MYCONCERT_KS_PASS:?Set keystore password in environment}"
  : "${MYCONCERT_KEY_PASS:?Set key password in environment}"
  "$BT/apksigner" sign --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled false \
    --ks "$MYCONCERT_KEYSTORE" --ks-pass env:MYCONCERT_KS_PASS --key-pass env:MYCONCERT_KEY_PASS \
    --ks-key-alias "$MYCONCERT_KEY_ALIAS" --out build/MyConcert.apk build/aligned.apk
  "$BT/apksigner" verify --verbose --print-certs build/MyConcert.apk
  python3 compatibility/verify_apk.py build/MyConcert.apk
else
  cp build/aligned.apk build/MyConcert-unsigned.apk
  python3 compatibility/verify_apk.py build/MyConcert-unsigned.apk
  echo "Unsigned result: build/MyConcert-unsigned.apk"
fi

