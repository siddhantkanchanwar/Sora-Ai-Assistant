package in.sora.voicecall;
public class Test {
 static int count;
 static void check(boolean value){count++;if(!value)throw new AssertionError("check "+count);}
 static class Sim implements Route.Phone<String>{
  int hit;String account,number;boolean busy;
  public String current(int n){return n==2?"lineB":"lineA";}
  public boolean busy(){return busy;}
  public void dial(String number,String account){hit++;this.account=account;this.number=number;}
 }
 public static void main(String[] args){
  Book b=new Book();
  Book.Person mom=new Book.Person("Mom","2025550100"),dad=new Book.Person("Dad","2025550101");
  b.add("mom",mom);b.add("mom",mom);b.add("dad",dad);b.add("मम्मी",mom);
  b.add("sam",mom);b.add("sam",dad);
  check(b.get("mom")==mom&&b.get("sam")==null&&b.get("unknown")==null);
  Dialog d=new Dialog(b,false),h=new Dialog(b,true);
  check(Command.display("hello sara call sara",false).equals("Hello Sora call sara"));
  check(d.turn("on sim two",true).equals("ignore"));
  check(d.turn("hello sara",true).equals("who"));
  check(d.turn("on sim two",true).equals("who2"));
  check(d.person==null&&d.slot==2);
  check(d.turn("mom",true).equals("review")&&d.person==mom&&d.slot==2);
  Sim sim=new Sim();
  check(Route.dispatch(sim,"lineB",d.slot,d.person.num,Command.confirm("yes confirm",false),true)==Route.Outcome.SENT);
  check(sim.hit==1&&sim.account.equals("lineB")&&sim.number.equals(mom.num));
  d.reset();
  check(d.turn("hello so ra call dad",true).equals("which"));
  check(d.turn("on sim two",true).equals("review")&&d.person==dad&&d.slot==2);
  check(d.turn("hello sara call mom using sim one",true).equals("review")&&d.person==mom&&d.slot==1);
  check(d.turn("hello sara call sam on sim two",true).equals("ambiguous")&&d.person==null);
  check(d.turn("cancel",true).equals("cancel")&&!d.engaged);
  check(d.turn("hello sara call dad on sim two",false).equals("retry"));
  check(d.turn("hello sara call dad using sim one on sim two",true).equals("which")&&d.slot==0);
  check(d.turn("hello sara call mom sim two",true).equals("review")&&d.slot==2);
  check(h.turn("हेलो सोरा मम्मी को सिम दो से कॉल करो",true).equals("review")&&h.person==mom&&h.slot==2);
  check(h.turn("हेलो सोरा",true).equals("who"));
  check(h.turn("सिम दो से",true).equals("who2"));
  check(h.turn("मम्मी को कॉल करो",true).equals("review")&&h.slot==2&&h.person==mom);
  check(Command.confirm("हां पक्का",true)&&!Command.confirm("नहीं",true));
  check(!Command.confirm("no",false)&&!Command.confirm("yes",false)&&!Command.confirm("yes confirm cancel",false));
  check(Route.dispatch(sim,"lineA",2,mom.num,true,true)==Route.Outcome.CHANGED);
  check(Route.dispatch(sim,"lineB",2,mom.num,false,true)==Route.Outcome.CANCELLED);
  check(Route.dispatch(sim,"lineB",2,mom.num,true,false)==Route.Outcome.PRACTICE);
  check(Route.dispatch(sim,null,2,mom.num,true,true)==Route.Outcome.CHANGED);
  check(Route.dispatch(sim,"lineB",2,"*21#",true,true)==Route.Outcome.CANCELLED);
  sim.busy=true;
  check(Route.dispatch(sim,"lineB",2,mom.num,true,true)==Route.Outcome.BUSY);
  check(sim.hit==1);
  System.out.println(count+" checks passed. Mock dial requests: "+sim.hit+" to "+sim.number+" via "+sim.account+" (SIM 2)");
 }
}
