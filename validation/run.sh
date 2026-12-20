set -e
cp=.:../out:vosk.jar:../voice/classes.jar:../kotlin.jar:$(echo deps/*jar |tr ' ' ':')
java -jar ../ecj.jar -proc:none -1.8 -cp "$cp:../android-35/android.jar" -d . PhoneTest.java
libdir=$PWD/native
LD_PRELOAD=$libdir/libvosk.so OPENBLAS_NUM_THREADS=1 OPENBLAS_CORETYPE=Haswell OMP_NUM_THREADS=1 java -Djna.library.path=$libdir -Xss8m -Xmx1600m -Drobolectric.offline=true -Drobolectric.dependency.dir=$PWD -Drobolectric.graphicsMode=LEGACY -cp "$cp:$(echo android-all-instrumented-16*.jar)" org.junit.runner.JUnitCore in.sora.voicecall.PhoneTest
