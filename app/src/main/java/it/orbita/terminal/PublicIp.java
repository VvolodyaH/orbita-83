package it.orbita.terminal;

import android.app.KeyguardManager;
import android.net.*;
import android.os.SystemClock;
import java.io.*;
import java.net.*;
import java.util.Locale;
import javax.net.ssl.HttpsURLConnection;
import org.json.JSONObject;
import static java.lang.Math.*;

/** Opt-in, default route only. No address or location stored on disk. */
final class PublicIp {
 static final String SELF="https://ipwho.is/?fields=success,ip,type,country,region,city,latitude,longitude,connection.asn,connection.isp";
 static final long TTL=900000,DAY=86400000;
 static final class Sample {
  final String address,version,area,provider;
  final double lat,lon;
  Sample(String raw)throws Exception{
   JSONObject o=new JSONObject(raw);
   if(!Boolean.TRUE.equals(o.opt("success")))throw new IOException();
   address=o.getString("ip");
   boolean v6=address.contains(":");
   if(v6?!address.matches("[a-fA-F0-9:.]{2,45}"):!address.matches("[0-9]{1,3}(\\.[0-9]{1,3}){3}"))throw new IOException();
   if(!v6)for(String part:address.split("\\."))if(Integer.parseInt(part)>255)throw new IOException();
   InetAddress a=InetAddress.getByName(address);
   if(a.isLoopbackAddress()||a.isAnyLocalAddress()||a.isSiteLocalAddress()||a.isLinkLocalAddress()
    ||a.isMulticastAddress()||v6!=(a instanceof Inet6Address))throw new IOException();
   byte[] bytes=a.getAddress();
   if(v6?((bytes[0]&254)==252):((bytes[0]&255)==0||((bytes[0]&255)==100&&(bytes[1]&192)==64)))throw new IOException();
   version=v6?"IPv6":"IPv4";
   if(!version.equals(o.optString("type",version)))throw new IOException();
   String location="";
   for(String key:new String[]{"city","region","country"}){
    String part=field(o,key);
    if(!part.isEmpty()&&!location.equalsIgnoreCase(part))location+=(location.isEmpty()?"":" / ")+part;
   }
   area=location;
   JSONObject conn=o.optJSONObject("connection");
   long asn=conn==null?0:conn.optLong("asn");
   provider=((asn>0?"AS"+asn+" ":"")+field(conn,"isp")).trim();
   lat=o.optDouble("latitude",Double.NaN);lon=o.optDouble("longitude",Double.NaN);
  }
  boolean mapped(){return abs(lat)<=90&&abs(lon)<=180&&(lat!=0||lon!=0);}
  static String field(JSONObject o,String key){
   if(o==null||!(o.opt(key) instanceof String))return "";
   String s=o.optString(key).trim().replaceAll("\\p{C}","").toUpperCase(Locale.ROOT);
   return s.equals("NULL")||s.equals("UNKNOWN")?"":s;
  }
 }
 interface Reader {Sample read()throws Exception;}
 static final class Limited extends IOException {}
 static Sample request()throws Exception{
  HttpsURLConnection h=(HttpsURLConnection)new URL(SELF).openConnection();
  h.setInstanceFollowRedirects(false);h.setUseCaches(false);
  h.setConnectTimeout(6500);h.setReadTimeout(8000);
  h.setRequestProperty("User-Agent","Orbita83");
  try{
   int code=h.getResponseCode();
   if(code==429)throw new Limited();
   if(code!=200)throw new IOException();
   try(InputStream in=h.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
    byte[] b=new byte[1024];int n;
    while((n=in.read(b))>0){if(out.size()+n>16384)throw new IOException();out.write(b,0,n);}
    return new Sample(out.toString("UTF-8"));
   }
  }finally{h.disconnect();}
 }
 static final class Route {
  final long handle;
  final boolean vpn;
  Route(long id,boolean vpn){handle=id;this.vpn=vpn;}
  boolean same(Route r){return r!=null&&handle==r.handle&&vpn==r.vpn;}
 }
 interface Source {Route current(Panel p);}
 static Route active(Panel p){
  try{
   ConnectivityManager cm=p.ctx.getSystemService(ConnectivityManager.class);
   Network n=cm.getActiveNetwork();
   if(n==null)return null;
   NetworkCapabilities c=cm.getNetworkCapabilities(n);
   if(c==null||!c.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))return null;
   return new Route(n.getNetworkHandle(),c.hasTransport(NetworkCapabilities.TRANSPORT_VPN));
  }catch(Exception ignored){return null;}
 }
 static boolean allowed(Panel p){
  return p.power.isInteractive()&&p.p.getBoolean("publicIp",false)&&!(p.ctx instanceof Lock)
   &&!p.ctx.getSystemService(KeyguardManager.class).isDeviceLocked();
 }
 // Shared by Home, Flex and wallpaper, including negative cache and in-flight work.
 static Sample cached;
 static Route route;
 static long stamp,gate;
 static boolean busy;
 static volatile int epoch;
 static synchronized void clear(){cached=null;route=null;epoch++;}
 static synchronized void refresh(Panel p,Route r,long now,Reader reader,Source source){
  if(r==null||!allowed(p)||busy||now<gate||r.same(route)&&now-stamp<TTL)return;
  long left=p.p.getLong("ipRetry",0)-System.currentTimeMillis();
  if(left>0&&left<=DAY){gate=now+left;return;}
  busy=true;
  int ticket=epoch;
  Feeds.pool.execute(()->{
   Sample result=null;
   long delay=120000;
   try{
    if(!allowed(p)||!r.same(source.current(p))||ticket!=epoch)return;
    Sample candidate=reader.read();
    if(allowed(p)&&r.same(source.current(p)))result=candidate;
   }catch(Limited limited){
    delay=DAY;p.p.edit().putLong("ipRetry",System.currentTimeMillis()+DAY).apply();
   }catch(Exception ignored){}
   finally{
    synchronized(PublicIp.class){
     long end=SystemClock.elapsedRealtime();
     if(ticket==epoch&&result!=null){cached=result;route=r;stamp=end;}
     gate=end+delay;busy=false;
    }
   }
  });
 }
 String status="IDLE",caption="";
 long check;
 int generation;
 Sample sample;
 Reader reader=PublicIp::request;
 Source source=PublicIp::active;
 void update(Panel p,long now){
  Route r=source.current(p);
  refresh(p,r,now,reader,source);
  synchronized(PublicIp.class){
   generation=epoch;
   sample=r==null||r.same(route)?cached:null;
   long age=max(0,now-stamp);
   if(age>=DAY)sample=cached=null;
   status=r==null?"OFFLINE":sample==null?(busy?"LOOKUP":"UNAVAILABLE"):age>=TTL?"STALE":"CACHED";
   caption=(r!=null&&r.vpn?"VPN TRANSPORT / ":"")+status;
   if(sample!=null)caption+=" / "+(age/60000)+" MIN AGO";
   check=now+1000;
  }
 }
 void draw(Panel p,float w,float h){
  if(!allowed(p)){sample=null;check=0;status="PRIVATE";p.neo.fit(p,status,8,30,w-16,p.orange);return;}
  long now=SystemClock.elapsedRealtime();
  if(now>=check||generation!=epoch)update(p,now);
  Sample s=sample;
  p.neo.fit(p,caption,8,29,w-16,p.orange);
  if(s==null){
   p.neo.fit(p,"PUBLIC ADDRESS / NO DATA",8,h*.55f,w-16,p.white);
  }else{
   float size=min(18,(w-18)/max(1,(s.address.length()+6)*.63f));
   p.label(s.version+" "+s.address,8,49,size,p.white);
   float r=min(w*.43f,(h-104)*.46f);
   if(r>8&&s.mapped()){
    float lon=(float)toRadians(s.lon),lat=(float)toRadians(s.lat);
    float phase=p.p.getBoolean("eco",false)||p.power.isPowerSaveMode()?0:p.elapsed%3;
    p.c.save();p.c.translate(w/2,(h-104)/2+54);
    p.geography(r,lon,p.cos(lat),p.sin(lat),p.sin(lon),p.cos(lon));
    p.ring(0,0,r,p.green);p.ring(0,0,4+phase*3,p.orange);p.dot(0,0,2,p.white);
    p.c.restore();
   }
   if(h>90)p.neo.fit(p,s.area.isEmpty()?"LOCATION UNAVAILABLE":s.area,8,h-35,w-16,p.white);
   if(h>77&&!s.provider.isEmpty())p.neo.fit(p,s.provider,8,h-21,w-16,p.green);
  }
  p.neo.fit(p,"IPWHO.IS / EXIT ESTIMATE / NO GPS",8,h-6,w-16,p.green);
 }
}
