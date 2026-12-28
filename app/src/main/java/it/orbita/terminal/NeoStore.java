package it.orbita.terminal;

import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;
import java.util.function.BooleanSupplier;
import static it.orbita.terminal.Neo.*;
import static java.nio.charset.StandardCharsets.UTF_8;

/** Accessed by a single worker. File replacement only follows successful parsing. */
final class NeoStore {
 static final String JPL="https://ssd-api.jpl.nasa.gov/";
 static final String[] URLS={"cad.api?diameter=true&fullname=true&nea=true&date-min=-1&date-max=%2B7",
   "sentry.api","fireball.api?limit=30&sort=-date","scout.api"};
 static String vectors(Event e)throws Exception{
  return "https://ssd.jpl.nasa.gov/api/horizons.api?format=json&COMMAND="+
   URLEncoder.encode("'DES="+e.id+";'","UTF-8")+
   "&CENTER=%27500%40399%27&START_TIME=%27JD"+(e.jd-.5)+"%27&STOP_TIME=%27JD"+(e.jd+.5)+
   "%27&STEP_SIZE=%2710%20m%27&EPHEM_TYPE=VECTORS&VEC_TABLE=2&REF_PLANE=FRAME&REF_SYSTEM=ICRF"+
   "&OUT_UNITS=KM-S&CSV_FORMAT=YES&VEC_CORR=NONE&TIME_TYPE=TDB&VEC_LABELS=NO&OBJ_DATA=NO";
 }
 interface Reader<T>{T parse(String raw,long stamp)throws Exception;}
 interface Fetch{String get(String url)throws Exception;}
 static String get(String url,String version)throws Exception{
  HttpURLConnection h=(HttpURLConnection)new URL(url).openConnection();
  h.setRequestProperty("User-Agent","Orbita83/"+version+" (+https://github.com/VvolodyaH/orbita-83/issues)");
  h.setConnectTimeout(10000);h.setReadTimeout(18000);
  try{
   if(h.getResponseCode()!=200)throw new IOException("HTTP "+h.getResponseCode());
   try(InputStream in=h.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
    byte[] buf=new byte[8192];int n;
    while((n=in.read(buf))!=-1){if(out.size()+n>4000000)throw new IOException();out.write(buf,0,n);}
    return out.toString("UTF-8");
   }
  }finally{h.disconnect();}
 }
 final Path dir;
 final Fetch fetch;
 final BooleanSupplier enabled;
 long due;
 NeoStore(File dir,Fetch fetch,BooleanSupplier enabled){
  this.dir=dir.toPath();this.fetch=fetch;this.enabled=enabled;
 }
 void save(Path file,String text)throws IOException{
  Path tmp=dir.resolve("neo.tmp");
  Files.write(tmp,text.getBytes(UTF_8));
  Files.move(tmp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
 }
 <T> T load(int slot,String url,long now,Reader<T> reader){
  return load(slot,url,now,TTL[slot],reader);
 }
 <T> T load(int slot,String url,long now,long ttl,Reader<T> reader){
  Path file=dir.resolve("neo"+slot),retry=dir.resolve("neo"+slot+".retry");
  T old=null;int failures=0;
  try{
   String[] parts=new String(Files.readAllBytes(file),UTF_8).split("\n",3);
   long stamp=Long.parseLong(parts[1]);
   if(url.equals(parts[0])&&stamp<=now){
    old=reader.parse(parts[2],stamp);
    if(now-stamp<ttl){due=Math.min(due,stamp+ttl);return old;}
   }
  }catch(Exception ignored){}
  try{
   String[] parts=new String(Files.readAllBytes(retry),UTF_8).split("\n");
   if(url.equals(parts[0])){
    long next=Long.parseLong(parts[1]);failures=Integer.parseInt(parts[2]);
    if(next>now&&next-now<=H){due=Math.min(due,next);return old;}
   }
  }catch(Exception ignored){}
  if(!enabled.getAsBoolean()){due=Math.min(due,now+60000);return old;}
  try{
   String raw=fetch.get(url);
   T parsed=reader.parse(raw,now);
   save(file,url+"\n"+now+"\n"+raw);
   Files.deleteIfExists(retry);
   due=Math.min(due,now+ttl);
   return parsed;
  }catch(Exception bad){
   long next=now+Math.min(H,300000L<<Math.min(4,failures));
   due=Math.min(due,next);
   try{save(retry,url+"\n"+next+"\n"+(failures+1));}catch(IOException ignored){}
   return old;
  }
 }
 List<Event> feed(int type,long now){
  List<Event> items=load(type,JPL+URLS[type],now,(raw,t)->parse(type,raw,t));
  return items==null?Collections.emptyList():items;
 }
 static class Batch {
  List<Event> close=Collections.emptyList(),history=Collections.emptyList(),risk=Collections.emptyList(),hazard=Collections.emptyList();
  Event inbound;
  Batch copy(){
   Batch b=new Batch();b.close=close;b.history=history;b.risk=risk;b.hazard=hazard;b.inbound=inbound;return b;
  }
 }
 Batch refresh(long now,java.util.function.Consumer<Batch> publish){
  due=now+12*H;
  Batch b=new Batch();
  List<Event> scout=feed(SCOUT,now);
  for(Event s:scout)if(s.fresh(now)&&s.min>=0&&s.min<=.5&&s.total>=4&&now>=s.time&&now-s.time<H&&s.id.matches("[A-Za-z0-9]+")){
   b.inbound=load(6,JPL+"scout.api?tdes="+s.id+"&orbits=1",now,(raw,t)->candidate(s,raw,t));
   if(b.inbound!=null)due=Math.min(due,b.inbound.time);
   break;
  }
  List<Event> close=new ArrayList<>(feed(CAD,now));
  close.removeIf(e->e.time<now-24*H);
  close.sort(Comparator.comparingInt(e->e.time<now?2:e.time-now<24*H?0:1));
  b.close=close;
  publish.accept(b.copy());
  b.history=feed(HISTORY,now);
  b.risk=new ArrayList<>(feed(RISK,now));
  b.risk.sort((a,c)->Double.compare(c.ip,a.ip));
  b.hazard=new ArrayList<>(b.risk);
  b.hazard.sort((a,c)->Double.compare(c.palermo,a.palermo));
  publish.accept(b.copy());
  // Stable slots avoid re-fetching when ranking changes. Never query the Sentry list.
  if(!close.isEmpty()&&close.get(0).fresh(now)){
   List<Event> chosen=close.subList(0,Math.min(2,close.size()));
   List<Event> ordered=new ArrayList<>(chosen);
   ordered.sort(Comparator.comparing(e->e.id));
   for(Event e:chosen)try{
    e.track=load(4+ordered.indexOf(e),vectors(e),now,(raw,t)->{
     check(now-t<12*H);return new Track(raw,e);
    });
   }catch(Exception ignored){}
  }
  return b;
 }
}
