package it.orbita.terminal;
import java.util.*;

// A broadcast has a stable event key. The grammar constrains Qwen to the
// measured direction and subject. All numerical values live outside the model.
final class MotherBrief {
 static final Map<String,String> scripts=new LinkedHashMap<>();
 static void add(String key,String first,String last){
  scripts.put(key,first+";"+last);
 }
 static {
  add("reserve","Battery reserve/Remaining charge","is low/has fallen below the reserve threshold");
  add("critical","Battery charge/The remaining charge","is critical, connect power/is nearly exhausted, find a charger");
  add("drain","Battery drain/Power use","is above your usual rate/has exceeded your recent average");
  add("range","At this drain rate/At the current rate","the battery may last under two hours/less than two hours may remain");
  add("fast","The battery lost charge/Charge dropped","quickly in the last sample/sharply between checks");
  add("full","The battery/Your phone","is fully charged/has reached full charge");
  add("heat","Battery temperature/The battery temperature","is elevated/has reached the high range");
  add("space","Free storage/Available storage","is running low/is below the reserve threshold");
  add("loss","Free space/Available storage","has dropped since yesterday/is down from yesterday");
  add("gain","Free space/Available storage","has increased since yesterday/is up from yesterday");
  add("offline","The uplink/Network access","is still down/remains unavailable");
  add("back","The uplink/Network access","is back online/has returned after an outage");
  add("early","Your first visit to Orbita/Your first session here","is earlier than usual/came early today");
  add("late","Your first visit to Orbita/Your first session here","is later than usual/came late today");
  add("visits","Today's session count/Your Orbita session count","is above your daily average/has passed your usual daily total");
  add("steps","Your recorded steps/Your steps today","have passed your daily average/are above your usual daily total");
  add("record","Your recorded steps/Your steps today","have set a new seven-day high/exceed the previous seven daily totals");
  add("move","The latest position/Your latest fix","is far from the previous fix/shows a major change in location");
  add("travel","Today's tracked distance/Your recorded travel distance","exceeds your daily average/is above your recent daily average");
  add("zone","Local time/The local clock","has changed time zones/now follows a different time zone");
  add("storm","Local weather data/The weather feed","indicates thunderstorms/reports storm activity");
  add("wind","Local wind speed/The reported wind speed","is high/has reached the strong wind range");
  add("snow","The local forecast/The weather feed","indicates snowfall/shows snow in the area");
  add("fog","The weather feed/Local weather data","indicates fog/reports fog in the area");
  add("rain","The weather feed/Local weather data","indicates rain/reports rain in the area");
  add("cold","Local temperature/The reported temperature","is at or below freezing/is in the freezing range");
  add("hot","Local temperature/The reported temperature","is high/has reached the high range");
  add("cooler","The temperature/Local temperature","is down sharply from yesterday/is much lower than yesterday");
  add("warmer","The temperature/Local temperature","is up sharply from yesterday/is much higher than yesterday");
  add("quake","USGS/The seismic feed","reports a strong earthquake/recorded a strong earthquake");
  add("solar","The geomagnetic index/Geomagnetic activity","is at storm level/has reached storm levels");
  add("windspace","Solar wind speed/The measured solar wind speed","is elevated/is unusually high");
  add("conflict","News sources/News feeds","report a possible strike, check WAR ROOM/indicate a possible attack, check WAR ROOM");
  add("iss","An ISS pass/A space station pass","is due soon/is approaching");
  add("dawn","Sunrise/Daybreak","is approaching/is due soon");
  add("dusk","Sunset/Local sunset","is approaching/is due soon");
 }
 static String prompt(String key){
  String[] pair=scripts.get(key).split(";");
  String a=pair[0].replace("/","\" | \""),b=pair[1].replace("/","\" | \"");
  return pair[0].split("/")[0]+" "+pair[1].split("/")[0]+".|root ::= (\""+a+"\") \" \" (\""+b+"\") \".\"";
 }
 static boolean valid(String key,String s){
  String[] pair=scripts.get(key).split(";");
  for(String a:pair[0].split("/"))for(String b:pair[1].split("/"))if(s.equals(a+" "+b+"."))return true;
  return false;
 }
 static boolean useful(String key,boolean gps,boolean steps,boolean web,boolean feeds,boolean war){
  if(key.equals("move")||key.equals("travel"))return gps;
  if(key.equals("steps")||key.equals("record"))return steps;
  if(key.equals("conflict"))return war;
  if("quake solar windspace iss".contains(key))return feeds;
  if("storm wind snow fog rain cold hot cooler warmer".contains(key))return web;
  return true;
 }
 static long expires(long now,TimeZone zone){
  Calendar c=Calendar.getInstance(zone);c.setTimeInMillis(now);
  if(c.get(Calendar.HOUR_OF_DAY)>=5)c.add(Calendar.DAY_OF_MONTH,1);
  c.set(Calendar.HOUR_OF_DAY,5);c.set(Calendar.MINUTE,0);c.set(Calendar.SECOND,0);c.set(Calendar.MILLISECOND,0);
  return c.getTimeInMillis();
 }
 static boolean due(long now,long last,long seen,int priority){
  return (last<=0||now-last>=(priority>=3?90000L:24*60000L))&&
    (seen<=0||now-seen>=24*3600000L);
 }
}
