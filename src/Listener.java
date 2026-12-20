package in.sora.voicecall;
import android.app.*;
import android.content.*;
import android.os.*;
import android.media.*;
import java.util.concurrent.atomic.AtomicReference;
import android.telecom.*;




import org.json.*;
import org.vosk.*;

public class Listener extends Service {
 static volatile boolean active,hi,live;
 static volatile String status="Ready to set up",last="";
 static volatile int level;
 volatile boolean running;
 Speaker speech;
 Thread worker;
 static volatile Request offer;
 static final class Request {
  String name,number,key;Route route; long expiration;
  final AtomicReference<Boolean> answer=new AtomicReference<>();
 }
 String msg(String en,String hindi){return hi?hindi:en;}
 public IBinder onBind(Intent i){return null;}
 public int onStartCommand(Intent i,int flags,int id){
  if("stop".equals(i.getAction())){stopSelf();return START_NOT_STICKY;}
  if(running)return START_NOT_STICKY;
  hi=i.getBooleanExtra("hi",false);live=i.getBooleanExtra("live",false);
  NotificationManager n=getSystemService(NotificationManager.class);
  n.createNotificationChannel(new NotificationChannel("voice","Sora microphone",NotificationManager.IMPORTANCE_LOW));
  if(n.getNotificationChannel("voice").getImportance()==0){status="Enable microphone notifications";stopSelf();return START_NOT_STICKY;}
  Notification note=new Notification.Builder(this,"voice").setSmallIcon(R.drawable.mic)
   .setContentTitle(live?"Sora • Real calls enabled":"Sora • Practice mode")
   .setContentText("Listening on device for Hello Sora").setOngoing(true)
   .setContentIntent(PendingIntent.getActivity(this,0,new Intent(this,Home.class),PendingIntent.FLAG_IMMUTABLE))
   .addAction(new Notification.Action.Builder(null,"Stop",PendingIntent.getService(this,1,new Intent(this,Listener.class).setAction("stop"),PendingIntent.FLAG_IMMUTABLE)).build()).build();
  startForeground(11,note);
  active=running=true;status="Preparing offline speech…";last="";
  speech=new Speaker(this,hi);
  worker=new Thread(()->runAssistant());worker.start();
  return START_NOT_STICKY;
 }
 public void onDestroy(){
  running=active=false;offer=null;
  if(worker!=null)worker.interrupt();
  level=0;if(speech!=null)speech.close();
  status="Listening stopped";super.onDestroy();
 }
 void runAssistant(){
  PowerManager.WakeLock lock=getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"Sora:Voice");
  String stage="checking the microphone";
  try{
   lock.acquire();
   if(!speech.prepare()){last=speech.error;return;}
   stage="reading contacts";
   Book book=new Book(this,hi);
   if(book.names.isEmpty()){last="No contacts with regular phone numbers";say("nothing");return;}
   stage="preparing offline speech";
   last="Loading the "+(hi?"Hindi":"English")+" recognizer…";
   String path=Speaker.unpack(this,hi?"hi":"model").getPath();
   if(!running)return;
   LibVosk.setLogLevel(LogLevel.WARNINGS);
   try(Model model=new Model(path);Recognizer rec=new Recognizer(model,16000f,book.grammar(hi,model))){
    rec.setWords(true);
    stage="using the microphone";
    int size=Math.max(16000,AudioRecord.getMinBufferSize(16000,16,2)*2);
    AudioRecord mic=new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,16000,16,2,size);
    try{
     stage="processing speech";
     listen(mic,rec,book);
    }finally{mic.release();}
   }
  }catch(InterruptedException ignored){}
  catch(Exception|LinkageError e){
   if(running){
    if("nickname".equals(e.getMessage())){
     last="Set a short nickname, such as Mom or मम्मी.";
     try{say("nickname");}catch(InterruptedException ignored){}
    }else last="Error "+stage+" • "+e.getClass().getSimpleName()+". Check permissions and storage.";
   }
  }finally{speech.release();if(lock.isHeld())lock.release();if(running)stopSelf();}
 }
 boolean say(String key)throws InterruptedException{
  if(!running)return false;
  if(!speech.speak(key)){if(running)last=speech.error;return false;}
  return running;
 }
 static boolean clear(JSONObject obj,String text,boolean confirm,boolean hi)throws Exception{
  JSONArray words=obj.optJSONArray("result");
  if(words==null||words.length()==0)return false;
  int skip=!confirm&&Command.wake(text,hi)?(text.matches(hi?"^(हेलो|हैलो) सो रा( .*)?":"^hello so ra( .*)?")?3:2):0;
  for(int j=0;j<words.length();j++){
   JSONObject w=words.getJSONObject(j);
   if(j==0&&"[unk]".equals(w.getString("word"))&&!text.startsWith("[unk]"))continue;
   if(skip>0){skip--;continue;}
   if(w.optDouble("conf",0)<(confirm?.75:.42))return false;
  }
  return true;
 }
 void listen(AudioRecord mic,Recognizer rec,Book book)throws Exception{
  TelecomManager tel=getSystemService(TelecomManager.class);
  Dialog dialog=new Dialog(book,hi);
  Request pending=null;
  long next=0;
  short[] data=new short[1600];
  if(!tel.isInCall()&&!say("ready"))return;
  last=msg("Say Hello Sora. "+book.valid.size()+" name forms available.","हेलो सोरा बोलें।");
  while(running){
   if(tel.isInCall()){
    pending=null;offer=null;dialog.reset();status="Paused during call";
    while(running&&tel.isInCall())Thread.sleep(800);
    continue;
   }
   rec.reset();mic.startRecording();
   if(mic.getRecordingState()!=AudioRecord.RECORDSTATE_RECORDING){last="Microphone busy.";return;}
   long deadline=SystemClock.elapsedRealtime()+15000;
   status=dialog.engaged?(dialog.person==null?msg("Listening for a name…","नाम बोलें…"):msg("Which SIM?","कौन सी सिम?")):(live?"Listening • Real calls":"Listening • Practice");
   if(pending!=null){
    pending.expiration=deadline;
    status=msg("Say “yes confirm” or “cancel”","हाँ पक्का या नहीं बोलें");
    offer=pending;
   }
   JSONObject result=null;String text="";
   while(running){
    if((pending!=null||dialog.engaged)&&SystemClock.elapsedRealtime()>=deadline)break;
    if(pending!=null&&pending.answer.get()!=null)break;
    if(SystemClock.elapsedRealtime()>next){next=SystemClock.elapsedRealtime()+900;if(tel.isInCall())break;}
    int count=mic.read(data,0,data.length);
    if(count<=0){last="Microphone interrupted. Restart listening.";return;}
    int peak=0;
    for(int i=0;i<count;i++)peak=Math.max(peak,Math.abs((int)data[i]));
    level=Math.min(100,(int)(100*Math.sqrt(peak/16000.0)));
    if(!rec.acceptWaveForm(data,count))continue;
    JSONObject obj=new JSONObject(rec.getResult());
    String phrase=obj.optString("text").trim();
    JSONArray tokens=obj.optJSONArray("result");
    if(phrase.startsWith("[unk] ")&&tokens!=null&&tokens.length()>0){
     JSONObject noise=tokens.getJSONObject(0);
     if(noise.optDouble("end")-noise.optDouble("start")<.25)phrase=phrase.substring(6);
    }
    if(phrase.isEmpty())continue;
    if(pending==null&&!dialog.engaged&&!Command.wake(phrase,hi)){
     if(phrase.startsWith(hi?"हेलो":"hello"))last=msg("Say Hello Sora together.","हेलो सोरा एक साथ बोलें।");
     continue;
    }
    text=phrase;result=obj;break;
   }
   offer=null;mic.stop();level=0;
   if(!running)return;
   if(tel.isInCall()){pending=null;dialog.reset();continue;}
   boolean clear=result!=null&&clear(result,text,pending!=null,hi);
   status="Checking request…";
   if(pending!=null){
    Request r=pending;pending=null;
    Boolean pressed=r.answer.get();
    boolean yes=pressed!=null?pressed:clear&&Command.confirm(text,hi);
    if(!yes||SystemClock.elapsedRealtime()>=r.expiration){
     last="Cancelled • No call";if(!say("cancel"))return;continue;
    }
    Book.Person current=new Book(this,hi).get(r.key);
    if(current==null||!current.num.equals(r.number)||!current.name.equals(r.name)){
     last="Contact changed • No call";if(!say("changed"))return;continue;
    }
    if(!running)return;
    Route.Outcome outcome=r.route.place(this,current.num,SystemClock.elapsedRealtime()<r.expiration,live);
    if(outcome==Route.Outcome.SENT){
     status="Checking call on SIM "+r.route.slot;
     long until=SystemClock.elapsedRealtime()+8000;
     while(running&&!tel.isInCall()&&SystemClock.elapsedRealtime()<until)Thread.sleep(200);
     if(!running)return;
     if(tel.isInCall())last="Android reported a call • SIM "+r.route.slot+" requested";
     else{last="Call start not verified. Check the dialer before trying again.";if(!say("noanswer"))return;}
    }else if(outcome==Route.Outcome.PRACTICE){
     last="Practice confirmed • SIM "+r.route.slot+" • No call placed";if(!say("practice"))return;
    }else{
     last="No call • "+outcome;
     if(!say(outcome==Route.Outcome.CHANGED?"changed":outcome==Route.Outcome.CANCELLED?"cancel":"failed"))return;
    }
    continue;
   }
   if(dialog.engaged&&(result==null||SystemClock.elapsedRealtime()>=deadline)){
    dialog.reset();last="Timed out • No call";if(!say("timeout"))return;continue;
   }
   last="Heard “"+Command.display(text,hi)+"”";
   String step=dialog.turn(text,clear);
   if(step.equals("ignore"))continue;
   if(!step.equals("review")){
    if(dialog.slot>0)last+=" • SIM "+dialog.slot+" selected";
    if(dialog.person!=null)last+=" • "+dialog.person.name;
    if(step.equals("ambiguous"))last+=" • Multiple numbers";
    if(step.equals("unknown"))last+=" • Set a spoken nickname if needed";
    if(!say(step))return;
    continue;
   }
   Route route=Route.read(this,dialog.slot);
   if(!route.ready()){
    last="SIM "+dialog.slot+" • "+route.label;dialog.reset();if(!say("route"))return;continue;
   }
   Request r=new Request();
   r.key=dialog.key;r.name=dialog.person.name;r.number=dialog.person.num;r.route=route;
   dialog.reset();
   last=r.name+" • ending "+r.number.substring(r.number.length()-4)+" • SIM "+route.slot;
   status="Reading back your selection…";
   if(!running)return;
   if(!speech.readBack(r.key,r.number,route.slot)){last=speech.error;return;}
   pending=r;
  }
 }
}
