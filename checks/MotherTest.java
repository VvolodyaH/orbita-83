package it.orbita.terminal;
import java.util.*;
class MotherTest {
 public static void main(String[] args){
  Calendar c=Calendar.getInstance(TimeZone.getTimeZone("Europe/Rome"));
  c.clear();c.set(2027,0,2,4,59,59);
  assert Mother.delay(c,-1)==1000;
  c.add(Calendar.SECOND,1);
  assert Mother.window(c,-1);
  assert Mother.delay(c,Mother.day(c))==86400000L;
  c.add(Calendar.MINUTE,59);
  assert Mother.delay(c,-1)==0;
  c.add(Calendar.MINUTE,1);
  assert !Mother.window(c,-1);
  assert Mother.delay(c,-1)==23*3600000L;
  c.set(2027,2,27,6,0,0);
  assert Mother.delay(c,-1)==22*3600000L;
  assert Mother.clean("Benvenuto su ORBITA.").length()>0;
  assert Mother.clean("Batteria 45%.").isEmpty();
  assert Mother.clean("Incomplete").isEmpty();
  System.out.println("MotherTest OK");
 }
}
