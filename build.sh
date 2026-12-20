#!/bin/bash
set -eu
export PATH="$PWD/bt/android-15:$PATH"
jar=android-35/android.jar
mkdir -p out dex
rm -rf out/* dex/*
aapt2 compile --dir res -o res.zip
aapt2 link -I "$jar" --manifest AndroidManifest.xml -o base.apk --java out res.zip
java -jar ecj.jar -proc:none -1.8 -bootclasspath "$jar:bt/android-15/core-lambda-stubs.jar" -cp v/classes.jar:new/classes.jar:voice/classes.jar:kotlin.jar -d out src/*.java out/in/sora/voicecall/R.java
d8 --min-api 31 --lib "$jar" --output dex $(find out -name '*.class') v/classes.jar new/classes.jar voice/classes.jar kotlin.jar
(cd dex && zip -q ../base.apk classes.dex)
zip -q1r base.apk assets lib
zipalign -f -P 16 4 base.apk aligned.apk
apksigner sign --ks test.jks --ks-pass pass:changeit --out Sora-0.3.apk aligned.apk
apksigner verify --verbose Sora-0.3.apk
aapt dump badging Sora-0.3.apk|head -18
