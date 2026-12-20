package in.sora.voicecall;
import android.app.*;
import android.content.*;
import android.os.*;
import android.widget.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.database.Cursor;
import android.provider.ContactsContract.CommonDataKinds.Phone;
import java.util.*;
import static android.Manifest.permission.*;

public class Home extends Activity {
 LinearLayout page;
 TextView state,detail,guide,lines;
 Button start,alias,test,manual,yes,no,check;
 SeekBar speed;
 TextView rate;
 Listener.Request visible;


 ProgressBar meter;
 Speaker preview;
 Thread previewThread;
 Switch hindi,live;
 SharedPreferences prefs;
 Handler handler=new Handler(Looper.getMainLooper());
 int ink=0xff12343a,teal=0xff006c60;
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 GradientDrawable shape(int color){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(20));return d;}
 <T extends View>T put(T v,int gap){
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(gap);page.addView(v,p);return v;
 }
 TextView label(String s,int size,int color,int gap){
  TextView t=put(new TextView(this),gap);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setLineSpacing(dp(3),1);return t;
 }
 Button button(String s,int bg,int fg){
  Button b=put(new Button(this),14);b.setBackground(shape(bg));b.setTextColor(fg);b.setText(s);b.setAllCaps(false);b.setTextSize(17);b.setMinHeight(dp(55));return b;
 }
 Switch toggle(String s,boolean value){
  Switch t=put(new Switch(this),10);t.setText(s);t.setTextSize(17);t.setTextColor(ink);t.setChecked(value);t.setMinHeight(dp(44));return t;
 }
 public void onCreate(Bundle b){
  super.onCreate(b);setVolumeControlStream(android.media.AudioManager.STREAM_MUSIC);
  prefs=getSharedPreferences("settings",0);
  ScrollView sc=new ScrollView(this);sc.setBackgroundColor(0xfff1f7f5);
  page=new LinearLayout(this);page.setOrientation(1);page.setPadding(dp(22),dp(28),dp(22),dp(28));sc.addView(page);setContentView(sc);
  sc.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets e=i.getInsets(WindowInsets.Type.systemBars());v.setPadding(e.left,e.top,e.right,e.bottom);return i;});
  label("OFFLINE   /   VOICE CALLS     0.3",12,teal,0).setLetterSpacing(.13f);
  label("Sora",42,ink,2).setTypeface(Typeface.DEFAULT_BOLD);
  state=label("",17,0xff81efda,18);state.setBackground(shape(ink));state.setPadding(dp(20),dp(19),dp(20),dp(19));
  meter=put(new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal),8);
  meter.setProgressTintList(android.content.res.ColorStateList.valueOf(teal));
  meter.setContentDescription("Microphone level");
  detail=label("",15,ink,10);
  yes=button("Confirm",teal,Color.WHITE);
  no=button("Cancel",0xffd6ede7,ink);
  yes.setOnClickListener(v->answer(true));no.setOnClickListener(v->answer(false));
  lines=label("",15,teal,10);
  check=button("Check both SIMs",0xffd6ede7,ink);
  check.setOnClickListener(v->{
   if(checkSelfPermission(READ_PHONE_STATE)!=0)requestPermissions(new String[]{READ_PHONE_STATE},8);
   else refresh();
  });
  hindi=toggle("हिन्दी   /   Hindi mode",prefs.getBoolean("hi",false));
  live=toggle("Allow real calls",false);
  guide=label("",15,ink,8);
  hindi.setOnCheckedChangeListener((v,x)->{prefs.edit().putBoolean("hi",x).apply();example();});
  live.setOnCheckedChangeListener((v,x)->example());
  example();
  start=button("Start listening",teal,Color.WHITE);
  start.setOnClickListener(v->{if(Listener.active)stopService(new Intent(this,Listener.class));else begin();});
  manual=button("Choose a contact and SIM",0xffd6ede7,ink);
  manual.setOnClickListener(v->{
   if(Listener.active){toast("Stop listening before using the contact picker.");return;}
   if(checkSelfPermission(READ_CONTACTS)!=0||checkSelfPermission(READ_PHONE_STATE)!=0||checkSelfPermission(CALL_PHONE)!=0){
    requestPermissions(new String[]{READ_CONTACTS,READ_PHONE_STATE,CALL_PHONE},9);return;
   }
   pickNumber();
  });
  label("Voice and contacts",18,ink,24).setTypeface(Typeface.DEFAULT_BOLD);
  rate=label("",15,ink,8);
  speed=put(new SeekBar(this),4);speed.setMax(35);
  speed.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar b,int n,boolean user){
    rate.setText("Voice speed    "+(n+75)+"%");
    if(user)prefs.edit().putInt("pace",n+75).apply();
   }
   public void onStartTrackingTouch(SeekBar b){}
   public void onStopTrackingTouch(SeekBar b){}
  });
  speed.setProgress(prefs.getInt("pace",100)-75);
  rate.setText("Voice speed    "+(speed.getProgress()+75)+"%");
  test=button("Test voice",0xffd6ede7,ink);
  test.setOnClickListener(v->testVoice());
  alias=button("Set a spoken nickname",0xffd6ede7,ink);
  alias.setOnClickListener(v->{
   if(checkSelfPermission(READ_CONTACTS)!=0){requestPermissions(new String[]{READ_CONTACTS},2);return;}
   try{startActivityForResult(new Intent(Intent.ACTION_PICK,Phone.CONTENT_URI),7);}catch(Exception e){toast("No contact picker found");}
  });
  label("How it works",19,ink,24).setTypeface(Typeface.DEFAULT_BOLD);
  label("Say Hello Sora. You can give the name and SIM together or separately. For direct selection, stop listening and tap Choose a contact and SIM. Wait for the name, last four digits and SIM, then confirm. Any other reply cancels. Use a unique name or nickname. Stop listening before changing settings.",15,ink,6);
  label("Listening continues when locked. Anyone nearby or a recording can confirm a real call. Audio stays on this device. Continuous listening uses battery. Restart after reboot. Both voices are built in. Audio uses media volume.",14,ink,15);
  label("Microphone captures speech. Contacts resolve names. Phone access checks SIMs and places confirmed calls. Notifications show when listening is active.",14,ink,12);
 }
 void testVoice(){
  if(Listener.active||preview!=null)return;
  boolean hi=hindi.isChecked();
  start.setEnabled(false);test.setEnabled(false);hindi.setEnabled(false);
  Listener.status="Testing voice…";Listener.last="Listen for Sora on your media output.";
  Speaker voice=new Speaker(this,hi);preview=voice;
  previewThread=new Thread(()->{
   boolean ok=false;
   try{
    ok=voice.prepare()&&voice.speak("test","demo");
   }catch(InterruptedException e){return;}catch(RuntimeException e){voice.error="Could not play the bundled voice. Check media output.";}
   final boolean success=ok;
   runOnUiThread(()->{
    if(preview!=voice)return;
    voice.close();preview=null;previewThread=null;
    Listener.status=success?"Voice test finished":"Voice test failed";
    Listener.last=success?"No sound? Check media volume and Bluetooth output.":voice.error;
    start.setEnabled(true);test.setEnabled(true);hindi.setEnabled(true);
   });
  });
  previewThread.start();
 }
 protected void onDestroy(){
  if(previewThread!=null)previewThread.interrupt();
  if(preview!=null){preview.close();preview=null;}
  super.onDestroy();
 }
 void example(){guide.setText((live.isChecked()?"Real calls after confirmation":"Practice only • No calls")+"\n\n"+(hindi.isChecked()?"“हेलो सोरा मम्मी को सिम दो से कॉल करो”\nफिर कहें “हाँ पक्का”":"“Hello Sora call Mom using SIM two”\nThen say “yes confirm”"));}
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 void begin(){
  List<String> p=new ArrayList<>(Arrays.asList(RECORD_AUDIO,READ_CONTACTS,READ_PHONE_STATE,CALL_PHONE));
  if(Build.VERSION.SDK_INT>=33)p.add(POST_NOTIFICATIONS);
  p.removeIf(x->checkSelfPermission(x)==0);
  if(!p.isEmpty()){requestPermissions(p.toArray(new String[0]),1);return;}
  refresh();
  if(!getSystemService(NotificationManager.class).areNotificationsEnabled()){toast("Enable notifications for Sora in Settings");return;}
  startForegroundService(new Intent(this,Listener.class).putExtra("hi",hindi.isChecked()).putExtra("live",live.isChecked()));
 }
 public void onRequestPermissionsResult(int id,String[] p,int[] g){
  super.onRequestPermissionsResult(id,p,g);
  if(g.length==0)return;
  for(int x:g)if(x!=0){toast("Allow the requested permissions in Settings to continue.");return;}
  refresh();if(id==1)begin();else if(id==2)alias.performClick();else if(id==9)pickNumber();
 }
 protected void onActivityResult(int req,int result,Intent data){
  super.onActivityResult(req,result,data);
  if((req!=7&&req!=9)||result!=RESULT_OK||data==null||data.getData()==null)return;
  try(Cursor c=getContentResolver().query(data.getData(),Book.fields,null,null,null)){
   if(c==null||!c.moveToFirst())return;
   if(req==9){
    String name=c.getString(1),num=c.getString(2).replaceAll("[ ().-]","");
    if(!num.matches("[+]?\\d{7,15}")){toast("Choose a regular phone number.");return;}
    Route a=Route.read(this,1),b=Route.read(this,2);
    new AlertDialog.Builder(this).setTitle(name+"  •  "+num).setItems(new String[]{"SIM 1   "+a.label,"SIM 2   "+b.label},(d,i)->manualConfirm(name,num,i==0?a:b)).setNegativeButton("Cancel",null).show();
    return;
   }
   String key=(hindi.isChecked()?"hi":"en")+c.getString(0)+"_"+c.getString(2).replaceAll("[ ().-]","");
   SharedPreferences a=getSharedPreferences("aliases",0);
   EditText e=new EditText(this);e.setHint(hindi.isChecked()?"मम्मी":"Mom");e.setText(a.getString(key,""));
   new AlertDialog.Builder(this).setTitle(c.getString(1)).setMessage("Use a common word in the selected language. Leave blank to clear.").setView(e).setPositiveButton("Save",(d,i)->{a.edit().putString(key,Command.clean(e.getText().toString())).apply();toast("Nickname updated");}).setNegativeButton("Cancel",null).show();
  }catch(Exception e){toast("Choose a contact with a phone number.");}
 }
 Runnable tick=new Runnable(){public void run(){
  boolean on=Listener.active;
  Listener.Request r=Listener.offer;
  if(visible!=r){visible=r;if(r!=null)yes.setText((Listener.live?"Call ":"Practice • ")+r.name+" • SIM "+r.route.slot);}
  yes.setVisibility(r==null?View.GONE:View.VISIBLE);
  no.setVisibility(r==null?View.GONE:View.VISIBLE);
  manual.setEnabled(!on&&preview==null);speed.setEnabled(!on&&preview==null);
  if(!state.getText().toString().equals(Listener.status))state.setText(Listener.status);
  if(!detail.getText().toString().equals(Listener.last))detail.setText(Listener.last);
  manual.setVisibility(on?View.GONE:View.VISIBLE);
  String action=on?"Stop listening":"Start listening";if(!start.getText().toString().equals(action))start.setText(action);
  meter.setVisibility(on?View.VISIBLE:View.GONE);meter.setProgress(Listener.level);
  test.setEnabled(!on&&preview==null);
  hindi.setEnabled(!on&&preview==null);live.setEnabled(!on);alias.setEnabled(!on);
  if(on){hindi.setChecked(Listener.hi);live.setChecked(Listener.live);}
  handler.postDelayed(this,160);
 }};
 void answer(boolean yesPressed){
  Listener.Request r=visible;
  if(r!=null&&Listener.offer==r&&SystemClock.elapsedRealtime()<r.expiration)r.answer.compareAndSet(null,yesPressed);
 }
 void pickNumber(){
  try{startActivityForResult(new Intent(Intent.ACTION_PICK,Phone.CONTENT_URI),9);}
  catch(Exception e){toast("No contact picker available.");}
 }
 void manualConfirm(String name,String num,Route r){
  if(!r.ready()){Listener.last="SIM "+r.slot+" • "+r.label;toast(Listener.last);return;}
  boolean real=live.isChecked();
  new AlertDialog.Builder(this).setTitle(real?"Confirm call":"Practice only").setMessage(name+"\n"+num+"\nSIM "+r.slot+" • "+r.label)
   .setPositiveButton(real?"Call now":"Test without calling",(d,i)->{
    if(Listener.active)return;
    Route.Outcome out=r.place(this,num,true,real);
    Listener.status=out==Route.Outcome.SENT?"Call requested on SIM "+r.slot:out==Route.Outcome.PRACTICE?"Practice passed":"No call • "+out;
    Listener.last=out==Route.Outcome.SENT?"Check Android’s call screen.":out==Route.Outcome.PRACTICE?"Practice mode • No call sent":"Check Phone permission and SIM status.";
    if(out==Route.Outcome.SENT)handler.postDelayed(()->{
     try{if(!Listener.active&&!getSystemService(android.telecom.TelecomManager.class).isInCall())Listener.last="No active call detected. Check your call history before retrying.";}catch(Exception ignored){}
    },8000);
   }).setNegativeButton("Cancel",null).show();
 }
 void refresh(){
  lines.setText("SIM 1    "+Route.read(this,1).label+"\nSIM 2    "+Route.read(this,2).label);
 }
 protected void onResume(){super.onResume();tick.run();refresh();}
 protected void onPause(){handler.removeCallbacks(tick);super.onPause();}
}
