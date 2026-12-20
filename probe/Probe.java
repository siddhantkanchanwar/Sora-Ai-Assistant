package in.sora.voicecall;
import android.app.*;
import android.content.Context;
import android.os.*;
import android.telecom.TelecomManager;
import android.util.Log;
public class Probe extends Instrumentation {
 void report(String s){
  Bundle b=new Bundle();b.putString("stream","\n"+s+"\n");sendStatus(1,b);Log.i("SoraCheck",s);
 }
 public void onCreate(Bundle b){super.onCreate(b);start();}
 public void onStart(){
  try{
   Context c=getTargetContext();
   report("API "+Build.VERSION.SDK_INT+" "+Build.HARDWARE+" "+Build.MODEL);
   if(!"ranchu".equals(Build.HARDWARE)||!"Android SDK built for x86_64".equals(Build.MODEL)||!"x86_64".equals(Build.SUPPORTED_ABIS[0]))throw new IllegalStateException("Only on software AVD");
   Route a=Route.read(c,1);Route b=Route.read(c,2);
   report("SIM 1 "+a.label+" SIM 2 "+b.label);
   Speaker v=new Speaker(c,false);
   long t=SystemClock.elapsedRealtime();
   boolean ok=v.speak("test","demo");
   report("Preview "+ok+" Android elapsed "+(SystemClock.elapsedRealtime()-t)+" ms"+(ok?"":" "+v.error));
   v.close();v.release();
   Book book=new Book();
   book.add("mom",new Book.Person("Mom","2025550147"));
   Dialog d=new Dialog(book,false);
   report(d.turn("hello sara",true));
   report(d.turn("on sim two",true));
   report(d.turn("mom",true)+" "+d.slot);
   if(a.ready()&&d.turn("hello so ra call mom using sim one",true).equals("review")&&d.slot==1){
    report("Emulator modem test "+a.place(c,d.person.num,Command.confirm("yes confirm",false),true));
    long until=SystemClock.elapsedRealtime()+45000;
    TelecomManager tel=c.getSystemService(TelecomManager.class);
    while(!tel.isInCall()&&SystemClock.elapsedRealtime()<until)SystemClock.sleep(500);
    report("isInCall="+tel.isInCall());
   }
   finish(0,new Bundle());
  }catch(Throwable e){report(Log.getStackTraceString(e));finish(1,new Bundle());}
 }
}
