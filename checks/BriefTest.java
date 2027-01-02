package it.orbita.terminal;
import java.util.*;
import java.time.*;
class BriefTest {
 public static void main(String[] args)throws Exception{
  long now=Instant.parse("2027-01-02T09:00:00Z").toEpochMilli();
  assert MotherBrief.expires(now,TimeZone.getTimeZone("Europe/Rome"))==Instant.parse("2027-01-03T04:00:00Z").toEpochMilli();
  assert MotherBrief.due(now,0,0,1);
  assert !MotherBrief.due(now,now-300000,0,2);
  assert MotherBrief.due(now,now-300000,0,3);
  assert !MotherBrief.due(now,0,now-600000,4);
  assert !MotherBrief.useful("move",false,true,true,true,true);
  assert !MotherBrief.useful("rain",true,true,false,true,true);
  assert MotherBrief.scripts.size()==36;
  for(String k:MotherBrief.scripts.keySet()){
   assert !MotherBrief.valid(k,"Test message.");
   String sample=MotherBrief.prompt(k).split("[|]")[0];
   assert MotherBrief.valid(k,sample):k;
  }
  System.out.println("BriefTest OK");
 }
}
