#!/bin/bash
set -eu
cp=out:android-35/android.jar:v/classes.jar:new/classes.jar:voice/classes.jar:kotlin.jar
java -jar ecj.jar -proc:none -1.8 -cp "$cp" -d checks Test.java
java -ea -cp "checks:$cp" in.sora.voicecall.Test
