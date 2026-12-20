package in.sora.voicecall;

import android.content.Context;
import android.media.*;
import android.os.SystemClock;
import java.io.*;
import com.k2fsa.sherpa.onnx.*;

// All prompts and both name models run at 22,050 Hz, mono. No system TTS settings.
final class Speaker implements AutoCloseable {
 static final int RATE=22050;
 final Context ctx;
 final boolean hi;
 final String lang;
 final float pace;
 volatile boolean closed;
 String error="Unable to play the voice. Check media output.";
 OfflineTts engine;
 Speaker(Context c,boolean hindi){
  ctx=c.getApplicationContext();hi=hindi;lang=hi?"hi":"en";
  pace=Math.max(75,Math.min(110,c.getSharedPreferences("settings",0).getInt("pace",100)))/100f;
 }
 boolean prepare(){
  AudioManager audio=ctx.getSystemService(AudioManager.class);
  if(audio.getStreamVolume(AudioManager.STREAM_MUSIC)==0||audio.isStreamMute(AudioManager.STREAM_MUSIC)){
   error="Media is muted. Turn it up, then tap Test voice.";return false;
  }
  return !closed;
 }
 static void extract(Context c,String path,File dest)throws IOException{
  if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
  String[] files=c.getAssets().list(path);
  if(files!=null&&files.length>0){
   dest.mkdirs();
   for(String f:files)extract(c,path+"/"+f,new File(dest,f));
  }else try(InputStream in=c.getAssets().open(path);OutputStream out=new FileOutputStream(dest)){
   byte[] b=new byte[65536];int n;while((n=in.read(b))>0)out.write(b,0,n);
  }
 }
 static synchronized File unpack(Context c,String folder)throws IOException{
  File dir=new File(c.getFilesDir(),folder),done=new File(dir,".ready1");
  if(!done.exists()){extract(c,folder,dir);done.createNewFile();}
  return dir;
 }
 void loadModel()throws IOException{
  if(engine!=null)return;
  String path=unpack(ctx,"voices").getAbsolutePath()+"/";
  OfflineTtsConfig cfg=new OfflineTtsConfig();
  OfflineTtsVitsModelConfig v=cfg.getModel().getVits();
  v.setModel(path+lang+".onnx");v.setTokens(path+lang+".txt");
  v.setDataDir(path+"espeak-ng-data");v.setNoiseScale(.48f);v.setNoiseScaleW(.45f);
  cfg.getModel().setNumThreads(3);cfg.setSilenceScale(.8f);
  engine=new OfflineTts(null,cfg);
  if(engine.sampleRate()!=RATE)throw new IOException("Voice sample rate");
 }
 void append(ByteArrayOutputStream out,String key)throws IOException{
  try(InputStream in=ctx.getAssets().open("prompts/"+lang+"/"+key+".pcm")){
   byte[] chunk=new byte[16384];int n;
   while((n=in.read(chunk))>0)out.write(chunk,0,n);
  }
 }
 void pause(ByteArrayOutputStream out,int ms){out.write(new byte[2*(RATE*ms/1000)],0,2*(RATE*ms/1000));}
 byte[] render(String... keys)throws IOException{
  ByteArrayOutputStream out=new ByteArrayOutputStream();
  pause(out,150);
  for(String k:keys){
   if(k.startsWith("@")){
    String name=Command.clean(k.substring(1));
    if(name.equals("mom")||name.equals("मम्मी"))append(out,"mom");
    else if(name.equals("dad")||name.equals("पापा"))append(out,"dad");
    else{
     if(name.isEmpty()||name.length()>70)throw new IOException("Invalid name");
     loadModel();
     GeneratedAudio a=engine.generate(name+(hi?"।":"."),0,hi?.79f:.74f);
     float[] x=a.getSamples();float peak=0;
     for(float f:x)peak=Math.max(peak,Math.abs(f));
     if(a.getSampleRate()!=RATE||x.length<RATE/10||x.length>RATE*18||!(peak>.001f))throw new IOException("Voice generation failed");
     for(float f:x){int z=Math.round(26000*f/peak);out.write(z&255);out.write((z>>8)&255);}
    }
   }else append(out,k);
   pause(out,k.length()==1?130:k.equals("ending")?170:350);
  }
  return out.toByteArray();
 }
 boolean speak(String... keys)throws InterruptedException{
  if(!prepare())return false;
  try{return play(render(keys));}
  catch(IOException|RuntimeException|LinkageError e){error="Voice failed • "+e.getClass().getSimpleName()+". No call sent.";return false;}
 }
 boolean readBack(String name,String num,int slot)throws InterruptedException{
  String d=num.substring(num.length()-4);
  return speak("@"+name,"ending",d.substring(0,1),d.substring(1,2),d.substring(2,3),d.substring(3),"sim"+slot,"confirm");
 }
 boolean play(byte[] data)throws InterruptedException{
  if(closed||Thread.currentThread().isInterrupted())return false;
  int ch=AudioFormat.CHANNEL_OUT_MONO,fmt=AudioFormat.ENCODING_PCM_16BIT;
  AudioTrack t=new AudioTrack.Builder().setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
    .setAudioFormat(new AudioFormat.Builder().setSampleRate(RATE).setChannelMask(ch).setEncoding(fmt).build())
    .setBufferSizeInBytes(Math.max(16384,AudioTrack.getMinBufferSize(RATE,ch,fmt)*3)).setTransferMode(AudioTrack.MODE_STREAM).build();
  try{
   if(pace!=1f)t.setPlaybackParams(new PlaybackParams().allowDefaults().setPitch(1f).setSpeed(pace));
   t.play();
   long start=SystemClock.elapsedRealtime();
   long duration=Math.round(500.0*data.length/(RATE*pace));
   for(int pos=0;pos<data.length;){
    if(closed||Thread.interrupted())return false;
    int n=t.write(data,pos,Math.min(data.length-pos,4096),AudioTrack.WRITE_BLOCKING);
    if(n<=0)return false;
    pos+=n;
   }
   while(t.getPlaybackHeadPosition()<data.length/2){
    if(closed||SystemClock.elapsedRealtime()-start>duration+4000)return false;
    Thread.sleep(20);
   }
   long elapsed=SystemClock.elapsedRealtime()-start;
   if(elapsed<duration*.7){error="Unexpected playback speed. Stopped before calling.";return false;}
   return !closed;
  }finally{t.release();}
 }
 public void close(){closed=true;}
 void release(){closed=true;if(engine!=null){engine.release();engine=null;}}
}
