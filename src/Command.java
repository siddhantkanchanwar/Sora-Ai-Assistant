package in.sora.voicecall;
import java.util.Locale;
final class Command {
 static final String EN="hello (?:so ra|sara|sora)";
 static final String HI="(?:हेलो|हैलो) (?:सोरा|सो रा|सारा)";
 static boolean wake(String s,boolean hi){return s.matches((hi?HI:EN)+"(?: .*)?");}
 static String display(String s,boolean hi){return s.replaceFirst("^"+(hi?HI:EN)+"(?= |$)",hi?"हेलो सोरा":"Hello Sora").replace("[unk]","…");}
 static String clean(String s){return s.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{M} ]"," ").trim().replaceAll(" +"," ");}
 static boolean confirm(String s,boolean hi){return hi?s.matches("(?:हाँ|हां) पक्का"):s.equals("yes confirm");}
}
