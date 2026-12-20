package in.sora.voicecall;
import android.content.*;
import android.database.Cursor;
import android.provider.ContactsContract.CommonDataKinds.Phone;
import java.util.*;
import org.json.JSONArray;
import android.icu.text.Transliterator;

final class Book {
 static final String[] fields={Phone._ID,Phone.DISPLAY_NAME,Phone.NUMBER};
 static class Person {
  String name,num;
  Person(String n,String p){name=n;num=p;}
 }
 final Map<String,Map<String,Person>> names=new LinkedHashMap<>();
 void add(String alias,Person p){
  if(alias.isEmpty()||alias.length()>70)return;
  names.computeIfAbsent(alias,k->new HashMap<>()).put(p.num,p);
 }
 Book(){}
 Book(Context c,boolean hi){
  Transliterator tr=null; try{tr=Transliterator.getInstance(hi?"Latin-Devanagari":"Devanagari-Latin");}catch(Exception ignored){}
  SharedPreferences prefs=c.getSharedPreferences("aliases",0);
  try(Cursor cur=c.getContentResolver().query(Phone.CONTENT_URI,fields,null,null,null)){
   if(cur==null)throw new IllegalStateException();
   while(cur.moveToNext()){
    String name=cur.getString(1),raw=cur.getString(2);
    if(name==null||raw==null)continue;
    String number=raw.replaceAll("[ ().-]","");
    if(!number.matches("[+]?\\d{7,15}"))continue;
    Person p=new Person(name,number);
    String key=Command.clean(name); if(tr!=null)key=Command.clean(tr.transliterate(key)); if(!hi)key=java.text.Normalizer.normalize(key,java.text.Normalizer.Form.NFD).replaceAll("\\p{M}","");
    add(key,p);
    if(key.contains(" "))add(key.split(" ")[0],p);
    String alias=prefs.getString((hi?"hi":"en")+cur.getString(0)+"_"+number,"");
    add(alias,p);
   }
  }
 }
 Person get(String key){
  Map<String,Person> m=names.get(key);
  return m!=null&&m.size()==1?m.values().iterator().next():null;
 }
 Set<String> valid=Collections.emptySet();
 String grammar(boolean hi,org.vosk.Model model){
  com.sun.jna.Function find=com.sun.jna.NativeLibrary.getInstance("vosk").getFunction("vosk_model_find_word");
  Set<String> supported=new LinkedHashSet<>();
  for(String key:names.keySet()){
   boolean known=true;
   for(String word:key.split(" "))if(find.invokeInt(new Object[]{model.getPointer(),word})<0){known=false;break;}
   if(known)supported.add(key);
  }
  this.valid=supported;
  if(supported.isEmpty())throw new IllegalArgumentException("nickname");

  JSONArray g=new JSONArray();
  g.put("[unk]");
  if(hi){
   g.put("हेलो सोरा").put("हैलो सो रा").put("हेलो सारा").put("हां पक्का").put("नहीं").put("रद्द");
   for(String n:supported)g.put(n).put(n+" को सिम एक से कॉल करो").put(n+" को सिम दो से कॉल करो");
  }else{
   g.put("hello so ra call").put("hello sara call").put("yes confirm").put("no").put("cancel").put("from sim one").put("on sim two").put("on sim one").put("from sim two").put("using sim one").put("using sim two").put("with sim one").put("with sim two");
   for(String n:supported)g.put(n).put("call "+n+" using sim one").put("call "+n+" on sim two");
  }
  return g.toString();
 }
}
