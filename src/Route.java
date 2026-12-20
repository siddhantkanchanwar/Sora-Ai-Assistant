package in.sora.voicecall;

import android.content.Context;
import static android.Manifest.permission.READ_PHONE_STATE;
import android.content.pm.PackageManager;
import android.telecom.*;
import android.telephony.*;
import android.net.Uri;
import android.os.Bundle;

final class Route {
 final int slot,subId;
 final PhoneAccountHandle handle;
 final String label;
 Route(int n,int id,PhoneAccountHandle account,String info){slot=n;subId=id;handle=account;label=info;}
 boolean ready(){return handle!=null;}
 boolean same(Route other){return ready()&&other!=null&&slot==other.slot&&subId==other.subId&&handle.equals(other.handle);}
 static Route fail(int n,String why){return new Route(n,-1,null,why);}
 static Route read(Context c,int n){
  if(n<1||n>2)return fail(n,"invalid slot");
  if(c.checkSelfPermission(READ_PHONE_STATE)!=PackageManager.PERMISSION_GRANTED)return fail(n,"allow Phone access");
  try{
   SubscriptionInfo info=c.getSystemService(SubscriptionManager.class).getActiveSubscriptionInfoForSimSlotIndex(n-1);
   if(info==null||info.getSimSlotIndex()!=n-1||!SubscriptionManager.isValidSubscriptionId(info.getSubscriptionId()))return fail(n,"inactive");
   TelecomManager telecom=c.getSystemService(TelecomManager.class);
   TelephonyManager tel=c.getSystemService(TelephonyManager.class);
   PhoneAccountHandle match=null;
   int id=info.getSubscriptionId();
   // Do not call getPhoneAccount(), which would require READ_PHONE_NUMBERS.
   for(PhoneAccountHandle h:telecom.getCallCapablePhoneAccounts()){
    int mapped;
    try{mapped=tel.getSubscriptionId(h);}catch(IllegalArgumentException e){continue;}
    if(mapped!=id)continue;
    if(match!=null&&!match.equals(h))return fail(n,"multiple accounts");
    match=h;
   }
   if(match==null)return fail(n,"no matching call account");
   String name=String.valueOf(info.getCarrierName());
   return new Route(n,id,match,name.isEmpty()||name.equals("null")?"ready":name+" • ready");
  }catch(SecurityException e){return fail(n,"Android denied SIM lookup");}
  catch(RuntimeException e){return fail(n,"lookup failed • "+e.getClass().getSimpleName());}
 }
 interface Phone<H> {
  H current(int slot);
  boolean busy();
  void dial(String number,H handle);
 }
 enum Outcome {SENT,PRACTICE,CHANGED,BUSY,BLOCKED,CANCELLED}
 static <H> Outcome dispatch(Phone<H> phone,H selected,int slot,String number,boolean confirmed,boolean live){
  if(!confirmed||slot<1||slot>2||number==null||!number.matches("[+]?\\d{7,15}"))return Outcome.CANCELLED;
  try{
   if(selected==null||!selected.equals(phone.current(slot)))return Outcome.CHANGED;
   if(phone.busy())return Outcome.BUSY;
   if(!live)return Outcome.PRACTICE;
   phone.dial(number,selected);return Outcome.SENT;
  }catch(RuntimeException e){return Outcome.BLOCKED;}
 }
 Outcome place(Context c,String number,boolean confirmed,boolean live){
  TelecomManager tel=c.getSystemService(TelecomManager.class);
  return dispatch(new Phone<PhoneAccountHandle>(){
   public PhoneAccountHandle current(int s){Route now=read(c,s);return same(now)?now.handle:null;}
   public boolean busy(){return tel.isInCall();}
   public void dial(String num,PhoneAccountHandle h){
    Bundle b=new Bundle();b.putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE,h);
    tel.placeCall(Uri.fromParts("tel",num,null),b);
   }
  },handle,slot,number,confirmed,live);
 }
}
