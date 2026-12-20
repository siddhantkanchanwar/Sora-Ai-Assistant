package in.sora.voicecall;
import java.io.*;
import java.util.*;
public class Replay {
 public static void main(String[] args)throws Exception{
  Map<String,String> input=new HashMap<>();
  try(BufferedReader reader=new BufferedReader(new FileReader("recognized.tsv"))){
   String line;
   while((line=reader.readLine())!=null){String[] pair=line.split("\t",2);input.put(pair[0],pair[1]);}
  }
  Book book=new Book();
  Book.Person mom=new Book.Person("Mom","2025550147");
  book.add("mom",mom);book.add("मम्मी",mom);book.add("dad",new Book.Person("Dad","2025550148"));
  for(String lang:new String[]{"model","hi"}){
   boolean hi=lang.equals("hi");
   Dialog d=new Dialog(book,hi);
   Test.check(d.turn(input.get(lang+"wake"),true).equals("who"));
   Test.check(d.turn(input.get(lang+"sim"),true).equals("who2"));
   Test.check(d.turn(input.get(lang+"name"),true).equals("review")&&d.person==mom);
   Test.Sim phone=new Test.Sim();
   Test.check(Route.dispatch(phone,"lineB",d.slot,d.person.num,Command.confirm(input.get(lang+"confirm"),hi),true)==Route.Outcome.SENT);
   Test.check(phone.hit==1&&phone.number.equals(mom.num)&&phone.account.equals("lineB"));
   d.reset();
   Test.check(d.turn(input.get(lang+"full"),true).equals("review")&&d.person==mom&&d.slot==2);
   Test.check(Route.dispatch(phone,"lineB",d.slot,d.person.num,Command.confirm(input.get(lang+"cancel"),hi),true)==Route.Outcome.CANCELLED);
   Test.check(phone.hit==1);
   if(!hi){
    Test.check(d.turn(input.get(lang+"partial"),true).equals("which"));
    Test.check(d.turn(input.get(lang+"sim"),true).equals("review")&&d.slot==2&&d.person==mom);
    d.reset();
    Test.check(d.turn(input.get(lang+"wake"),true).equals("who"));
    Test.check(d.turn(input.get(lang+"other"),true).equals("review")&&d.slot==1&&d.person.name.equals("Dad"));
   }
  }
  System.out.println(Test.count+" replay checks passed. Synthetic audio to Vosk to dialogue to mock phone.");
 }
}
