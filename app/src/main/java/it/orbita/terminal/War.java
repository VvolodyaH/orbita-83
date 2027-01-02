package it.orbita.terminal;
import android.content.*;
import android.os.*;

import java.io.*;
import java.util.*;
import java.security.*;
import java.net.*;
import java.text.*;
import java.util.regex.*;
import org.json.*;

import android.app.*;
import android.app.job.*;
import android.net.*;
import java.util.concurrent.*;
final class War {
 static final String[] names={"Qwen3 1.7B"};
 static final String[] files={"qwen17.gguf"};
 static final long[] sizes={1107409472};
 static final String[] paths={"unsloth/Qwen3-1.7B-GGUF/resolve/d7f544eead698dbd1f15126ef60b45a1e1933222/Qwen3-1.7B-Q4_K_M.gguf"};
 static final String[] hashes={"b139949c5bd74937ad8ed8c8cf3d9ffb1e99c866c823204dc42c0d91fa181897"};
 static final String[] sources={"BBC World","Al Jazeera","The Guardian","BBC Africa","BBC Asia","BBC Europe","BBC Latin America","BBC US & Canada"};
 static final String[] urls={"https://feeds.bbci.co.uk/news/world/rss.xml","https://www.aljazeera.com/xml/rss/all.xml","https://www.theguardian.com/world/rss","https://feeds.bbci.co.uk/news/world/africa/rss.xml","https://feeds.bbci.co.uk/news/world/asia/rss.xml","https://feeds.bbci.co.uk/news/world/europe/rss.xml","https://feeds.bbci.co.uk/news/world/latin_america/rss.xml","https://feeds.bbci.co.uk/news/world/us_and_canada/rss.xml"};
 static final Pattern war=Pattern.compile("(?i)\\b(air[ -]?strikes?|strikes?|struck|attacks?|attacked|attacking|military|missiles?|invasions?|invad\\w+|bomb\\w*|drones?|shelling|shells|explosi\\w+|blasts?|war|rockets?|raids?|air raids?|troops|gunfire|clashes|ceasefire|air defen[sc]es?|fighting|artillery|intercept\\w*|airstrikes?)\\b");

 static final long DAY=86400000L;
 static final int JOB=83619;
 static final ExecutorService worker=Executors.newSingleThreadExecutor();
 static volatile boolean busy,downloading,stop;
 static volatile String state="STANDBY",transfer="";
 static volatile long next;
 static volatile List<Event> reports=Collections.emptyList();
 static volatile boolean restored;
 static File file(Context c,int i){return new File(c.getFilesDir(),files[i]);}
 static boolean ready(Context c){return file(c,0).length()==sizes[0];}
 static boolean supported(){return Arrays.asList(Build.SUPPORTED_ABIS).contains("arm64-v8a")&&android.os.Process.is64Bit();}
 static void check()throws InterruptedException{if(stop)throw new InterruptedException();}
 final Context c;
 final SharedPreferences p,cache;
 War(Context context){c=context.getApplicationContext();p=Fix.prefs(c);cache=c.getSharedPreferences("war-cache",0);}
 static HttpURLConnection connect(String u,long offset)throws Exception{
 for(int i=0;i<8;i++){
 URL url=new URL(u);if(!"https".equals(url.getProtocol()))throw new IOException("HTTPS richiesto");
 HttpURLConnection h=(HttpURLConnection)url.openConnection();h.setInstanceFollowRedirects(false);h.setConnectTimeout(15000);h.setReadTimeout(30000);h.setRequestProperty("User-Agent","Orbita83/6.19 Android");if(offset!=0)h.setRequestProperty("Range","bytes="+offset+"-");
 int code=h.getResponseCode();if(code==200||code==206)return h;
 String next=h.getHeaderField("Location");h.disconnect();if(code<300||code>=400||next==null)throw new IOException("HTTP "+code);
 u=new URL(url,next).toString();
 }throw new IOException("Troppi reindirizzamenti");}
 void download(int i)throws Exception{
 File f=file(c,i),tmp=new File(f+".part");if(tmp.length()>=sizes[i])tmp.delete();
 long len=tmp.length();transfer=names[i]+" • Connessione…";
 HttpURLConnection h=connect("https://huggingface.co/"+paths[i],len);
 if(h.getResponseCode()==200)len=0;
 byte[] buf=new byte[65536];int n;
 try(InputStream in=h.getInputStream();FileOutputStream o=new FileOutputStream(tmp,len>0)){
 while((n=in.read(buf))!=-1){check();if(!wifiAllowed())throw new IOException("Wi-Fi");len+=n;if(len>sizes[i]){tmp.delete();throw new IOException("Dimensione inattesa");}o.write(buf,0,n);transfer=names[i]+"   "+len*100/sizes[i]+"%  ·  "+len/1000000+" / "+sizes[i]/1000000+" MB";}}
 finally{h.disconnect();}
 if(tmp.length()!=sizes[i])throw new IOException("Download incompleto, riprova");
 transfer="Verifica SHA-256 • "+names[i];MessageDigest md=MessageDigest.getInstance("SHA-256");try(InputStream in=new FileInputStream(tmp)){while((n=in.read(buf))!=-1)md.update(buf,0,n);}
 if(!String.format(Locale.US,"%064x",new java.math.BigInteger(1,md.digest())).equals(hashes[i])){tmp.delete();throw new IOException("Verifica fallita");}
 check();if(!tmp.renameTo(f))throw new IOException("Errore di salvataggio");
 }
 static String value(JSONObject j,String key){
 if(j.isNull(key))return "";
 Object raw=j.opt(key);
 if(raw instanceof JSONArray){JSONArray ar=(JSONArray)raw;ArrayList<String> parts=new ArrayList<>();for(int i=0;i<ar.length();i++)if(!ar.isNull(i))parts.add(ar.optString(i));return android.text.TextUtils.join(" and ",parts);}
 String t=j.optString(key).trim();
 if(t.matches("(?i)null|none|unknown|n/a|unspecified|not specified|unidentified|not mentioned|not provided|not stated|who attacked|who was attacked|target city|target nation"))return "";
 return t.isEmpty()?t:t.substring(0,1).toUpperCase(Locale.ROOT)+t.substring(1);
 }
 static String keyText(String x){return " "+x.toLowerCase(Locale.ROOT).replace(".","").replaceAll("[^a-z0-9]+"," ").trim()+" ";}
 static boolean supported(String headline,String party){
 if(party.isEmpty())return false;
 String h=keyText(headline).replace(" united states "," us ").replace(" usa "," us ").replace(" united kingdom "," uk ");
 for(String name:party.split("(?i) +and +|,|&|/")){
 String n=keyText(name).replace(" united states "," us ").replace(" usa "," us ").replace(" united kingdom "," uk ");
 if(n.trim().isEmpty()||!h.contains(n)||h.contains(" from"+n)||n.trim().matches("(?i)(the )?(missiles?|drones?|shelling|air ?strikes?|rockets?|attack|bombs?|aircraft|military|forces|unknown.*)"))return false;
 }
 return true;
 }
 static boolean nation(String s){
 if(s.isEmpty())return false;
 for(String iso:Locale.getISOCountries())if(new Locale("",iso).getDisplayCountry(Locale.ENGLISH).equalsIgnoreCase(s))return true;
 return false;
 }
 static String normalize(String title,String output,String roles){
 try{
 JSONObject j=new JSONObject(output);
 if(!j.getBoolean("attack"))return new JSONObject().put("attack",false).toString();
 JSONObject extra;
 try{extra=new JSONObject(roles);}catch(Exception bad){extra=new JSONObject();}
 for(String field:new String[]{"attacker","target"})j.put(field,extra.opt(field));
 String attacker=value(j,"attacker"),target=value(j,"target"),country=value(j,"country"),city=value(j,"city"),origin=value(j,"origin");
 if(!city.isEmpty()&&(city.equalsIgnoreCase(country)||!keyText(title).contains(keyText(city))))city="";
 if(!supported(title,attacker)||attacker.equalsIgnoreCase(origin)||attacker.equalsIgnoreCase(target)||attacker.equalsIgnoreCase(city))attacker="";
 if(!keyText(title).contains(keyText(origin)))origin="";
 if(!origin.isEmpty()&&!keyText(title).contains(" from"+keyText(origin)))origin="";
 if(target.equalsIgnoreCase(city)&&!country.isEmpty())target=country;
 if(target.equalsIgnoreCase(origin)||target.equalsIgnoreCase(attacker))target="";
 if(!target.isEmpty()&&!target.equalsIgnoreCase(country)&&!target.equalsIgnoreCase(city)&&!supported(title,target))target="";
 if(!attacker.isEmpty()&&attacker.equalsIgnoreCase(country))country="";
 if(nation(target)&&country.isEmpty())country=target;
 if(target.isEmpty()&&!country.isEmpty())target=country;
 JSONObject result=new JSONObject().put("attack",true);
 String[] keys={"attacker","target","country","city","origin","type"};
 String[] vals={attacker,target,country,city,origin,value(j,"type")};
 for(int k=0;k<keys.length;k++)result.put(keys[k],vals[k].isEmpty()?JSONObject.NULL:vals[k]);
 return result.toString(2);
 }catch(Exception e){return output;}
 }
 static final class Event {
  final JSONObject data;
  final long time;
  final String source,headline,attacker,target,country,city,kind;
  final WarMap.Place hit;
  final List<WarMap.Place> actors=new ArrayList<>();
  Event(JSONObject j,WarMap map){
   data=j;time=j.optLong("time");source=j.optString("source");headline=j.optString("title");
   attacker=value(j,"attacker");target=value(j,"target");country=value(j,"country");city=value(j,"city");
   kind=category(value(j,"type"));hit=map.find(country,city);
   for(String name:attacker.split("(?i) +and +|,|&|/")){
    WarMap.Place a=map.country(name);
    if(a!=null&&hit!=null&&!a.iso.equals(hit.iso)&&!actors.contains(a))actors.add(a);
   }
  }
  static String category(String type){
   String k=type.toLowerCase(Locale.US);
   if(k.contains("drone")||k.contains("uav"))return "UAV";
   if(k.contains("missile")||k.contains("rocket"))return "MSL";
   if(k.contains("air")||k.contains("bomb"))return "AIR";
   if(k.contains("artillery")||k.contains("shell"))return "ART";
   if(k.contains("naval")||k.contains("ship"))return "NAV";
   if(k.contains("ground")||k.contains("invasion"))return "GND";
   return "UNK";
  }
 }
 static class Story{
  String title,src,tag,description;long time;
 }
 static synchronized void schedule(Context c){
  SharedPreferences p=Fix.prefs(c);
  JobScheduler js=c.getSystemService(JobScheduler.class);
  js.cancel(JOB);next=0;
  if(!p.getBoolean("war",false)||!supported()||!ready(c))return;
  js.schedule(new JobInfo.Builder(JOB,new ComponentName(c,WarJob.class))
   .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPersisted(true)
   .setPeriodic(p.getInt("warInterval",60)*60000L).build());
  tick(c);
 }
 static void tick(Context ctx){
  if(!busy&&!downloading&&System.currentTimeMillis()>=next)start(ctx,null);
 }
 static synchronized boolean start(Context ctx,Runnable finished){
  if(busy||downloading||System.currentTimeMillis()<next)return false;
  War w=new War(ctx);if(!w.p.getBoolean("war",false))return false;
  busy=true;stop=false;
  worker.execute(()->{
   android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND);
   try{w.run();}catch(InterruptedException e){state="PAUSED";next=System.currentTimeMillis()+30000;}
   catch(Exception|LinkageError e){state="RETRY / "+e.getClass().getSimpleName();next=System.currentTimeMillis()+300000;}
   finally{busy=false;if(finished!=null)finished.run();}
  });return true;
 }
 boolean wifiAllowed(){
  if(!p.getBoolean("warWiFi",false))return true;
  ConnectivityManager m=c.getSystemService(ConnectivityManager.class);
  NetworkCapabilities n=m.getNetworkCapabilities(m.getActiveNetwork());
  return n!=null&&n.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
 }
 boolean allowed(){
  if(!p.getBoolean("war",false)||!p.getBoolean("data3",true)){state="OFFLINE";return false;}
  if(OrbitaApp.sleep(c)){state="DEEP SLEEP";return false;}
  if(!wifiAllowed()){state="WAIT / WIFI";return false;}
  int battery=c.getSystemService(BatteryManager.class).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
  if(battery>=0&&battery<p.getInt("warBattery",20)){state="LOW BATTERY";return false;}
  return true;
 }
 void guard()throws InterruptedException{check();if(!allowed())throw new InterruptedException();}
 List<Event> restore(long now)throws Exception{
  List<Event> list=new ArrayList<>();
  JSONArray rows=new JSONArray(cache.getString("events","[]"));
  for(int i=0;i<rows.length();i++){
   JSONObject o=rows.optJSONObject(i);
   if(o!=null&&now-o.optLong("time")<DAY)list.add(new Event(o,WarMap.get(c)));
  }
  return list;
 }
 void publish(List<Event> items){
  items.sort((a,b)->Long.compare(b.time,a.time));
  reports=Collections.unmodifiableList(new ArrayList<>(items.subList(0,Math.min(100,items.size()))));
  restored=true;
 }
 void run()throws Exception{
  long now=System.currentTimeMillis();
  next=now+60000;
  if(!supported()){state="ARM64 REQUIRED";return;}
  if(!ready(c)){state="CFG > AI CORE";return;}
  List<Event> events=restore(now);
  publish(events);
  long due=cache.getLong("sync",0)+p.getInt("warInterval",60)*60000L;
  if(now<due&&due-now<=DAY){next=due;state="SYNC OK";return;}
  if(!allowed())return;
  Map<String,Story> pool=new LinkedHashMap<>();
  SharedPreferences.Editor ed=cache.edit();
  for(Map.Entry<String,?> entry:cache.getAll().entrySet())if(entry.getKey().startsWith("s:")&&entry.getValue() instanceof Long&&now-(Long)entry.getValue()>=DAY)ed.remove(entry.getKey());
  int feeds=0;
  for(int i=0;i<urls.length;i++){
   guard();state="RSS "+(i+1)+"/"+urls.length;
   try{
    String xml=new String(Feeds.read(urls[i],768000),"UTF-8");
    if(!xml.contains("<item>"))continue;
    feeds++;
    int pos=0;
    while((pos=xml.indexOf("<item>",pos))>=0){
     int end=xml.indexOf("</item>",pos);if(end<0)break;
     String block=xml.substring(pos,end);pos=end+7;
     Story a=new Story();a.title=Wire.get(block,"title");a.time=Wire.rssDate(Wire.get(block,"pubDate"),0);
     if(a.time<=now-DAY||a.time>now+300000||!war.matcher(a.title).find())continue;
     a.tag="s:"+keyText(a.title);
     if(cache.getLong(a.tag,0)>now-DAY)continue;
     a.src=sources[i];a.description=Wire.get(block,"description");
     pool.putIfAbsent(a.tag,a);
    }
   }catch(IOException ignored){}
  }
  if(feeds==0){state="RSS UNAVAILABLE";next=now+300000;return;}
  List<Story> stories=new ArrayList<>(pool.values());
  stories.sort((a,b)->Long.compare(b.time,a.time));
  int count=Math.min(stories.size(),p.getInt("warLimit",15));
  if(count>0){
   guard();state="LOADING QWEN3";
   if(!Qwen.load(file(c,0).getPath(),p.getInt("warThreads",2)))throw new IOException("GGUF");
   try{
    for(int i=0;i<count;i++){
     guard();Story a=stories.get(i);state="QWEN3 "+(i+1)+"/"+count;
     String text=a.title;
     if(!a.description.isEmpty()&&!a.description.startsWith(text))text+=". "+a.description;
     text=text.substring(0,Math.min(text.length(),300)).replace('<',' ').replace('>',' ');
     byte[] input=text.getBytes("UTF-8");
     try{
      String raw=new String(Qwen.run(input,false),"UTF-8"),roles="";
      if(new JSONObject(raw).getBoolean("attack")){
       guard();roles=new String(Qwen.run(input,true),"UTF-8");
       JSONObject row=new JSONObject(normalize(text,raw,roles));
       row.put("title",a.title).put("time",a.time).put("source",a.src);
       Event event=new Event(row,WarMap.get(c));
       boolean duplicate=false;
       for(Event prev:events){
        if(!event.city.isEmpty()&&event.city.equalsIgnoreCase(prev.city)&&event.country.equalsIgnoreCase(prev.country)
          &&event.kind.equals(prev.kind)&&Math.abs(prev.time-event.time)<3600000&&event.attacker.equalsIgnoreCase(prev.attacker)){
         duplicate=true;
         if(!prev.source.split(" ")[0].equals(a.src.split(" ")[0])&&!prev.data.optBoolean("multi")){
          prev.data.put("multi",true);
          if(now-a.time<3600000)alert(prev);
         }break;
        }
       }
       if(!duplicate)events.add(event);
      }
     }catch(JSONException invalid){/* A malformed classification never becomes an event. */}
     ed.putLong(a.tag,a.time);
     save(ed,events);ed=cache.edit();
    }
   }finally{Qwen.close();}
  }
  guard();long sync=System.currentTimeMillis();
  save(ed.putLong("sync",sync),events);
  next=sync+p.getInt("warInterval",60)*60000L;state="SYNC OK";
 }
 void save(SharedPreferences.Editor ed,List<Event> items){
  publish(items);JSONArray a=new JSONArray();for(Event e:reports)a.put(e.data);
  ed.putString("events",a.toString()).apply();
 }
 void alert(Event e){
  if(!p.getBoolean("warAlerts",false)||Build.VERSION.SDK_INT>=33&&c.checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)return;
  NotificationManager n=c.getSystemService(NotificationManager.class);
  n.createNotificationChannel(new NotificationChannel("warnews","War Room",NotificationManager.IMPORTANCE_DEFAULT));
  n.notify(83620,new Notification.Builder(c,"warnews").setSmallIcon(R.drawable.icon).setContentTitle("WAR ROOM / UNVERIFIED")
   .setContentText(e.source+" • "+e.headline).setVisibility(Notification.VISIBILITY_PRIVATE).setTimeoutAfter(3600000).build());
 }
}
