#!/bin/bash
set -eu
mkdir -p lib/arm64-v8a
repo=https://repo.maven.apache.org/maven2
fetch(){ if [ ! -s "$2" ]; then curl -fLsS "$1" -o "$2.tmp"; mv "$2.tmp" "$2"; fi; }
fetch https://dl.google.com/android/repository/build-tools_r35_linux.zip build-tools_r35_linux.zip
fetch https://dl.google.com/android/repository/platform-35_r02.zip platform-35_r02.zip
fetch "$repo/org/eclipse/jdt/ecj/3.38.0/ecj-3.38.0.jar" ecj.jar
fetch "$repo/com/alphacephei/vosk-android/0.3.75/vosk-android-0.3.75.aar" v.aar
fetch "$repo/net/java/dev/jna/jna/5.18.1/jna-5.18.1.aar" new.aar
fetch https://alphacephei.com/vosk/models/vosk-model-small-en-in-0.4.zip vosk-model-small-en-in-0.4.zip
fetch https://alphacephei.com/vosk/models/vosk-model-small-hi-0.22.zip hi.zip
fetch "$repo/org/jetbrains/kotlin/kotlin-stdlib/2.0.21/kotlin-stdlib-2.0.21.jar" kotlin.jar
fetch https://github.com/k2-fsa/sherpa-onnx/releases/download/v1.12.14/sherpa-onnx-1.12.14.aar voice.aar
for model in en_GB-cori-medium hi_IN-priyamvada-medium; do
 fetch "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-piper-$model.tar.bz2" "$model.tar.bz2"
done
sha256sum -c dependencies.sha256
unzip -oq build-tools_r35_linux.zip -d bt
unzip -oq platform-35_r02.zip '*/android.jar'
unzip -oq v.aar -d v
unzip -oq new.aar -d new
unzip -oq voice.aar -d voice
for abi in arm64-v8a x86_64; do
 mkdir -p lib/$abi
 cp {v,new}/jni/$abi/*.so lib/$abi
 cp voice/jni/$abi/{libsherpa-onnx-jni,libonnxruntime}.so lib/$abi
done
mkdir -p assets/voices
for model in en_GB-cori-medium hi_IN-priyamvada-medium; do
 tar -xjf "$model.tar.bz2"
 d=vits-piper-$model
 lang=${model:0:2}
 cp "$d"/*.onnx assets/voices/$lang.onnx
 cp "$d"/tokens.txt assets/voices/$lang.txt
 cp "$d"/MODEL_CARD assets/voices/$lang.card
done
cp -r vits-piper-en_GB-cori-medium/espeak-ng-data assets/voices/
if [ ! -d assets/model ]; then unzip -q vosk-model-small-en-in-0.4.zip -d assets; mv assets/vosk-model-small-en-in-0.4 assets/model; fi
if [ ! -d assets/hi ]; then unzip -q hi.zip -d assets; mv assets/vosk-model-small-hi-0.22 assets/hi; fi
if [ ! -f test.jks ]; then keytool -genkeypair -keystore test.jks -alias sora -keyalg RSA -keysize 2048 -validity 3650 -storepass changeit -dname CN=SoraTest; fi
