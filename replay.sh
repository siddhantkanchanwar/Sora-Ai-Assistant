#!/bin/bash
set -eu
python replay.py
cp=out:checks:android-35/android.jar:v/classes.jar:new/classes.jar:voice/classes.jar:kotlin.jar
java -jar ecj.jar -proc:none -1.8 -cp "$cp" -d checks Replay.java
java -ea -cp "$cp" in.sora.voicecall.Replay
