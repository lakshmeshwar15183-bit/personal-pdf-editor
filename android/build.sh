#!/bin/bash
set -e
set -o pipefail
rm -rf $HOME/workspace/android/personal-pdf-editor-app/build/classes $HOME/workspace/android/personal-pdf-editor-app/build/dex
APP=$HOME/workspace/android/personal-pdf-editor-app
SDK=$HOME/workspace/android-sdk
BT=$SDK/build-tools/35.0.1
AJAR=$SDK/platforms/android-34/android.jar
OUT=$APP/build
mkdir -p $OUT/classes $OUT/dex $OUT/gen

# refresh bundled editor from the website repo copy
cp $HOME/workspace/github/personal-pdf-editor/index.html $APP/assets/index.html

echo "== aapt2 compile =="
$BT/aapt2 compile --dir $APP/res -o $OUT/res.zip

echo "== aapt2 link =="
$BT/aapt2 link -o $OUT/unsigned.apk \
  -I $AJAR \
  --manifest $APP/AndroidManifest.xml \
  -A $APP/assets \
  --java $OUT/gen \
  $OUT/res.zip

echo "== javac =="
find $APP/src $OUT/gen -name "*.java" > $OUT/sources.txt
javac --release 8 -cp $AJAR \
  -d $OUT/classes @$OUT/sources.txt
test -f $OUT/classes/com/luximolabs/pdfeditor/MainActivity.class

echo "== d8 =="
jar cf $OUT/classes.jar -C $OUT/classes .
$BT/d8 --lib $AJAR --min-api 24 --output $OUT/dex $OUT/classes.jar
test -f $OUT/dex/classes.dex

echo "== package dex =="
cd $OUT/dex && zip -q $OUT/unsigned.apk classes.dex && cd $APP

echo "== zipalign =="
$BT/zipalign -f 4 $OUT/unsigned.apk $OUT/aligned.apk

echo "== sign =="
if [ ! -f $APP/release.keystore ]; then
  PASS=$(head -c 18 /dev/urandom | base64 | tr -d '/+=' | head -c 24)
  keytool -genkeypair -keystore $APP/release.keystore -alias pdfeditor \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass "$PASS" -keypass "$PASS" \
    -dname "CN=Lakshmeshwar Pandey, O=Luximo Labs, C=IN" >/dev/null 2>&1
  printf 'keystore=release.keystore\nalias=pdfeditor\npassword=%s\n' "$PASS" > $APP/SIGNING.txt
  chmod 600 $APP/SIGNING.txt $APP/release.keystore
fi
PASS=$(grep '^password=' $APP/SIGNING.txt | cut -d= -f2)
mkdir -p $HOME/workspace/your_files
$BT/apksigner sign --ks $APP/release.keystore --ks-key-alias pdfeditor \
  --ks-pass "pass:$PASS" --key-pass "pass:$PASS" \
  --out $HOME/workspace/your_files/Personal-PDF-Editor.apk $OUT/aligned.apk

echo "== verify =="
unzip -l $HOME/workspace/your_files/Personal-PDF-Editor.apk | grep -E "classes.dex|assets/index.html"
$BT/apksigner verify --print-certs $HOME/workspace/your_files/Personal-PDF-Editor.apk | head -3 || true
$BT/aapt2 dump badging $HOME/workspace/your_files/Personal-PDF-Editor.apk | head -5 || true
ls -lh $HOME/workspace/your_files/Personal-PDF-Editor.apk
