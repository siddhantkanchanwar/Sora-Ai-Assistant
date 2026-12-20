package in.sora.voicecall;
import static org.junit.Assert.*;
import static android.Manifest.permission.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import org.robolectric.shadow.api.Shadow;
import org.robolectric.shadows.*;
import android.app.Application;
import android.content.*;
import android.telecom.*;
import android.telephony.*;
import android.os.Build;
import java.util.Arrays;
import android.media.*;
import android.database.*;
import android.net.Uri;
import java.nio.*;
import java.nio.file.*;
import org.vosk.*;
import java.io.*;
import java.time.Duration;
@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,manifest=Config.NONE,shadows={PhoneTest.Out.class,PhoneTest.Calls.class})
public class PhoneTest {
 static Listener service;
 @Implements(AudioTrack.class)
 public static class Out extends ShadowAudioTrack {
  static ByteArrayOutputStream pcm=new ByteArrayOutputStream();
  int bytes;
  @Implementation public int write(byte[] b,int offset,int n,int mode){
   pcm.write(b,offset,n);bytes+=n;ShadowSystemClock.advanceBy(Duration.ofNanos((long)(n*1000000000.0/44100)));return n;
  }
  @Override @Implementation public int getPlaybackHeadPosition(){return bytes/2;}
 }
 @Implements(TelecomManager.class)
 public static class Calls extends ShadowTelecomManager {
  @Override @Implementation public void placeCall(Uri uri,android.os.Bundle extras){
   super.placeCall(uri,extras);
   if(service!=null){setIsInCall(true);service.running=false;}
  }
 }
 @Test public void testBothAccounts()throws Exception {runTest(false,false);}
 @Test public void audio()throws Exception{runTest(true,false);}
 @Test public void hindi()throws Exception{runTest(true,true);}
 public void runTest(boolean audio,boolean hi)throws Exception {
  Application c=RuntimeEnvironment.getApplication();
  ShadowApplication app=Shadow.extract(c);
  app.grantPermissions(READ_PHONE_STATE,CALL_PHONE);
  TelecomManager tc=c.getSystemService(TelecomManager.class);
  ShadowTelecomManager mock=Shadow.extract(tc);
  ShadowSubscriptionManager sm=Shadow.extract(c.getSystemService(SubscriptionManager.class));
  ShadowTelephonyManager tm=Shadow.extract(c.getSystemService(TelephonyManager.class));
  PhoneAccountHandle[] handles=new PhoneAccountHandle[2];
  SubscriptionInfo[] subs=new SubscriptionInfo[2];
  for(int i=1;i>=0;i--){
   PhoneAccountHandle h=new PhoneAccountHandle(new ComponentName("com.example.carrier","Example"),"non-numeric"+i);
   handles[i]=h;
   int id=i==0?817:21;
   subs[i]=ShadowSubscriptionManager.SubscriptionInfoBuilder.newBuilder().setId(id).setSimSlotIndex(i).setCarrierName("Carrier "+i).buildSubscriptionInfo();
   tc.registerPhoneAccount(PhoneAccount.builder(h,"Carrier").setCapabilities(PhoneAccount.CAPABILITY_SIM_SUBSCRIPTION).build());
   mock.enablePhoneAccount(h,true);
   tm.setPhoneAccountHandleSubscriptionId(h,id);
  }
  sm.setActiveSubscriptionInfoList(Arrays.asList(subs));
  Route a=Route.read(c,1),b=Route.read(c,2);
  System.out.println("Android API "+Build.VERSION.SDK_INT+" SIM1 "+a.label+" SIM2 "+b.label);
  assertEquals(handles[0],a.handle);assertEquals(handles[1],b.handle);
  assertEquals(Route.Outcome.PRACTICE,b.place(c,"2025550147",true,false));
  assertEquals(Route.Outcome.CANCELLED,b.place(c,"2025550147",false,true));
  assertEquals(0,mock.getAllOutgoingCalls().size());
  Book book=new Book();book.add(hi?"मम्मी":"mom",new Book.Person(hi?"मम्मी":"Mom","2025550147"));
  if(audio){
   Out.pcm.reset();
   service=Robolectric.buildService(Listener.class).create().get();
   Listener.hi=hi;Listener.live=true;service.running=true;
   ShadowContentResolver.registerProviderInternal("com.android.contacts",new ContentProvider(){
    public boolean onCreate(){return true;}
    public String getType(Uri u){return null;}
    public Uri insert(Uri u,ContentValues cv){return null;}
    public int delete(Uri u,String s,String[] a){return 0;}
    public int update(Uri u,ContentValues cv,String s,String[] a){return 0;}
    public Cursor query(Uri u,String[] p,String s,String[] a,String o){
     MatrixCursor mc=new MatrixCursor(p);mc.addRow(new Object[]{1,hi?"मम्मी":"Mom","2025550147"});return mc;
    }
   });
   java.lang.reflect.Method add=android.content.res.AssetManager.class.getMethod("addAssetPath",String.class);
   add.invoke(c.getAssets(),new File("../Sora-0.3.apk").getCanonicalPath());
   AudioManager audioSystem=c.getSystemService(AudioManager.class);audioSystem.setStreamVolume(AudioManager.STREAM_MUSIC,8,0);
   service.speech=new Speaker(c,hi);
   byte[] preview=service.speech.render("test","demo");System.out.println("Test voice bytes "+preview.length);
   assertEquals(hi?380000:317000,preview.length,2000);
   ByteArrayOutputStream buf=new ByteArrayOutputStream();
   for(String k:new String[]{"wake","sim","name","confirm"})buf.write(Files.readAllBytes(Paths.get("../inputs/"+(hi?"hi":"model")+k+".raw")));
   ShortBuffer pcm=ByteBuffer.wrap(buf.toByteArray()).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
   ShadowAudioRecord.setSource(new ShadowAudioRecord.AudioRecordSource(){
    public int readInShortArray(short[] values,int off,int n,boolean blocked){
     int count=Math.min(n,pcm.remaining());if(count==0)throw new AssertionError("Ran out "+Listener.status+" "+Listener.last);
     pcm.get(values,off,count);ShadowSystemClock.advanceBy(Duration.ofMillis(count/16));return count;
    }
   });
   AudioRecord mic=new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,16000,16,2,16000);
   try(Model model=new Model("../assets/"+(hi?"hi":"model"));Recognizer recognizer=new Recognizer(model,16000f,book.grammar(hi,model))){
    recognizer.setWords(true);service.listen(mic,recognizer,book);
   }
   System.out.println("Playback bytes "+Out.pcm.size()+" result "+Listener.last);
   Files.write(Paths.get(hi?"spokenhi.pcm":"spoken.pcm"),Out.pcm.toByteArray());
   assertEquals(1,mock.getAllOutgoingCalls().size());
   assertEquals(handles[1],mock.getOnlyOutgoingCall().phoneAccount);
   assertEquals("tel:2025550147",mock.getOnlyOutgoingCall().address.toString());
   service=null;return;
  }
  Dialog d=new Dialog(book,false);
  assertEquals("who",d.turn("hello so ra",true));
  assertEquals("who2",d.turn("on sim two",true));
  assertEquals("review",d.turn("mom",true));
  assertEquals(Route.Outcome.SENT,Route.read(c,d.slot).place(c,d.person.num,Command.confirm("yes confirm",false),true));
  assertEquals(handles[1],mock.getOnlyOutgoingCall().phoneAccount);
  assertEquals("tel:2025550147",mock.getOnlyOutgoingCall().address.toString());
  System.out.println("One simulated TelecomManager.placeCall invocation for "+mock.getOnlyOutgoingCall().address+" on SIM 2");
  sm.setActiveSubscriptionInfoList(Arrays.asList(subs[0]));
  assertEquals(Route.Outcome.CHANGED,b.place(c,"2025550147",true,true));
  assertEquals(1,mock.getAllOutgoingCalls().size());
 }
 @Test public void screen(){Home h=Robolectric.buildActivity(Home.class).setup().get();assertEquals("Start listening",h.start.getText().toString());assertFalse(h.live.isChecked());assertTrue(h.test.isEnabled());}
}
