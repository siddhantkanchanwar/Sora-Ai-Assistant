#!/bin/bash
set -eu
mkdir -p deps native
python get.py
repo=https://repo.maven.apache.org/maven2
curl -fsSL "$repo/net/java/dev/jna/jna/5.18.1/jna-5.18.1.jar" -o deps/jna.jar
curl -fsSL "$repo/com/alphacephei/vosk/0.3.45/vosk-0.3.45.jar" -o vosk.jar
unzip -p vosk.jar linux-x86-64/libvosk.so >native/libvosk.so
for name in asm-tree asm-util asm-analysis;do
 curl -fsSL "$repo/org/ow2/asm/$name/9.8/$name-9.8.jar" -o "deps/$name.jar"
done
version=16-robolectric-13921718-i7
file=android-all-instrumented-$version.jar
curl -fsSL "$repo/org/robolectric/android-all-instrumented/$version/$file" -o "$file"
