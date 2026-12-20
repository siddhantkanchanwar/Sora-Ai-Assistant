set -eu
export PATH=$PWD/bt/android-15:$PATH
jar=android-35/android.jar
java -jar ecj.jar -proc:none -1.8 -bootclasspath "$jar:bt/android-15/core-lambda-stubs.jar" -cp out:v/classes.jar:new/classes.jar:voice/classes.jar:kotlin.jar -d probe/out probe/Probe.java
d8 --min-api 31 --lib "$jar" --classpath out --output probe/dex $(find probe/out -name '*.class')
aapt2 link -I "$jar" --manifest probe/AndroidManifest.xml -o probe/unsigned.apk
(cd probe/dex && zip -q ../unsigned.apk classes.dex)
zipalign -f 4 probe/unsigned.apk probe/aligned.apk
apksigner sign --ks test.jks --ks-pass pass:changeit --out probe/test.apk probe/aligned.apk
