package in.sora.voicecall;

import java.util.regex.*;

// Holds only the name and SIM for the current, bounded conversation.
final class Dialog {
 final Book book;
 final boolean hi;
 int slot,tries;
 String key;
 Book.Person person;
 boolean engaged;
 Dialog(Book b,boolean hindi){book=b;hi=hindi;}
 void reset(){slot=tries=0;person=null;key=null;engaged=false;}
 String stop(String prompt){reset();return prompt;}
 String prompt(String code){
  if(++tries>4)return stop("cancel");
  return code;
 }
 String turn(String input,boolean clear){
  String text=input.trim();
  if(Command.wake(text,hi)){
   reset();engaged=true;
   text=text.replaceFirst("^"+(hi?Command.HI:Command.EN)+"( |$)","").trim();
  }
  if(!engaged)return "ignore";
  if(text.matches(hi?"नहीं|रद्द":"cancel|no"))return stop("cancel");
  if(!clear)return prompt("retry");
  Pattern sim=Pattern.compile(hi?"(?:^| )सिम (एक|दो)(?= |$)":"(?:^| )(?:(?:using|from|on|with) )?sim (one|two)(?= |$)");
  Matcher m=sim.matcher(text);
  if(m.find()){
   int value=number(m.group(1));
   if(m.find()){slot=0;return prompt("which");}
   slot=value;
   text=sim.matcher(text).replaceFirst(" ").trim().replaceAll(" +"," ");
  }else if(engaged&&person!=null&&text.matches(hi?"एक|दो":"one|two")){
   slot=number(text);text="";
  }
  if(hi)text=text.replaceFirst("^(?:से )?कॉल करो ?","").replaceFirst("(?:^| )(?:से )?कॉल करो$","").replaceFirst("(?:^| )से$","").replaceFirst("(?:^| )को$","").trim();
  else text=text.replaceFirst("^call(?: |$)","").trim();
  if(!text.isEmpty()){
   person=book.get(text);key=text;
   if(person==null)return prompt(book.names.containsKey(text)?"ambiguous":slot>0?"who"+slot:"unknown");
  }
  if(person==null)return prompt(slot==0?"who":"who"+slot);
  if(slot==0)return prompt("which");
  return "review";
 }
 static int number(String s){return s.equals("one")||s.equals("एक")?1:2;}
}
