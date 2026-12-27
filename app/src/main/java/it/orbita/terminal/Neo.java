package it.orbita.terminal;

import java.time.*;
import java.util.*;
import org.json.*;

/** UTC milliseconds throughout the UI. CAD and Horizons epochs are JD TDB. */
final class Neo {
 static final int CAD=0, RISK=1, HISTORY=2, SCOUT=3;
 static final long H=3600000;
 static final long[] TTL={12*H,12*H,6*H,H,12*H,12*H,H};
 static final double AU=149597870.7, LD=384400;
 static final String[] SOURCE={"CAD","Sentry","Fireball","Scout"};
 static final String[] VERSION={"1.5","2.0","1.2","1.3"};
 static final class Event {
  int type;
  String id,name="",orbit="",years="",torino="";
  long time,updated;
  double jd,min,velocity,diameter,ip,palermo,energy,alt,lat=Double.NaN,lon;
  int hits,total;
  volatile Track track;
  boolean fresh(long now){return now>=updated && now-updated<TTL[type];}
  boolean inbound(long now){return type==SCOUT&&hits>0&&fresh(now)&&time>now&&time-now<=24*H;}
 }
 // TAI-UTC = 37 s since 2017. For contemporary encounters only.
 static long utc(double jd){
  double g=Math.toRadians(357.53+.9856003*(jd-2451545));
  return Math.round((jd-2440587.5)*86400000-69184-1.658*Math.sin(g)-.014*Math.sin(2*g));
 }
 static double gmst(long ms){
  double d=ms/86400000d-10957.5;
  return Math.toRadians((280.46061837+360.98564736629*d)%360);
 }
 static long date(String s){return Instant.parse(s.trim().replace(' ','T')+(s.length()==16?":00":"")+"Z").toEpochMilli();}
 static void check(boolean ok){if(!ok)throw new IllegalArgumentException("Invalid JPL data");}
 static String str(JSONObject o,String k){return o.isNull(k)?"":o.optString(k).trim();}
 static double num(JSONObject o,String k){
  double n=o.optDouble(k,Double.NaN);
  return Double.isFinite(n)?n:Double.NaN;
 }
 static JSONObject row(JSONArray fields,JSONArray values)throws Exception{
  check(fields.length()==values.length());
  JSONObject o=new JSONObject();
  for(int j=0;j<fields.length();j++)o.put(fields.getString(j),values.get(j));
  return o;
 }
 static void signature(JSONObject j,int type)throws Exception{
  JSONObject s=j.getJSONObject("signature");
  check(!j.has("error")&&s.getString("version").equals(VERSION[type])&&
    s.getString("source").contains(type==CAD?"Close Approach":SOURCE[type]));
 }
 static List<Event> parse(int type,String raw,long stamp)throws Exception{
  JSONObject j=new JSONObject(raw);
  signature(j,type);
  List<Event> out=new ArrayList<>();
  int count=j.getInt("count");
  if(count==0)return out;
  JSONArray data=j.getJSONArray("data");
  check(count==data.length());
  for(int i=0;i<count;i++)try{
   JSONObject o=type==CAD||type==HISTORY?row(j.getJSONArray("fields"),data.getJSONArray(i)):data.getJSONObject(i);
   Event e=new Event();e.type=type;e.updated=stamp;
   e.id=str(o,type==SCOUT?"objectName":type==HISTORY?"date":"des");
   check(!e.id.isEmpty());
   e.name=str(o,"fullname");
   e.diameter=num(o,"diameter")*1000;
   if(type==CAD){
    e.jd=num(o,"jd");e.time=utc(e.jd);e.min=num(o,"dist")*AU;
    e.orbit=str(o,"orbit_id");e.velocity=num(o,"v_rel");
    check(e.min>0&&e.jd>2457754&&e.velocity>0&&!e.orbit.isEmpty());
   }else if(type==HISTORY){
    e.time=date(e.id);e.alt=num(o,"alt");e.energy=num(o,"impact-e");e.velocity=num(o,"vel");
    double la=num(o,"lat"),lo=num(o,"lon");
    String ns=str(o,"lat-dir"),ew=str(o,"lon-dir");
    if(la>=0&&la<=90&&lo>=0&&lo<=180&&ns.matches("[NS]")&&ew.matches("[EW]")){
     e.lat=la*(ns.equals("S")?-1:1);e.lon=lo*(ew.equals("W")?-1:1);
    }
    check(e.time<=stamp);
   }else if(type==RISK){
    e.ip=num(o,"ip");e.palermo=num(o,"ps_cum");e.torino=str(o,"ts_max");e.years=str(o,"range");
    check(e.ip>0&&e.ip<=1&&Double.isFinite(e.palermo));
   }else{
    e.min=num(o,"caDist");e.time=date(str(o,"lastRun"));
    e.total=o.optInt("nObs");
   }
   out.add(e);
  }catch(Exception invalid){/* A bad row never supplies zero-valued telemetry. */}
  check(!out.isEmpty());
  if(type==HISTORY)out.sort((a,b)->Long.compare(b.time,a.time));
  if(type==CAD)out.sort(Comparator.comparingDouble(e->e.min));
  if(type==SCOUT)out.sort(Comparator.comparingDouble(e->e.min));
  return out;
 }
 // Only show a cluster of virtual impactors. Sample counts are NOT probabilities.
 static Event candidate(Event summary,String raw,long stamp)throws Exception{
  JSONObject j=new JSONObject(raw);signature(j,SCOUT);
  check(summary.id.equals(str(j,"objectName"))&&summary.time==date(str(j,"lastRun")));
  JSONObject orbits=j.getJSONObject("orbits");
  JSONArray data=orbits.getJSONArray("data"),fields=orbits.getJSONArray("fields");
  check(data.length()==orbits.getInt("count"));
  List<Long> times=new ArrayList<>();
  for(int i=0;i<data.length();i++){
   JSONObject r=row(fields,data.getJSONArray(i));
   if(r.getInt("impFlag")==1){
    long t=utc(num(r,"tca"));
    if(t>stamp&&t-stamp<=24*H)times.add(t);
   }
  }
  if(data.length()<100||times.size()<Math.max(3,(data.length()+99)/100)||stamp<summary.time||stamp-summary.time>H)return null;
  Collections.sort(times);
  if(times.get(times.size()-1)-times.get(0)>H)return null;
  Event e=new Event();e.type=SCOUT;e.id=summary.id;e.updated=Math.min(summary.updated,stamp);
  e.time=times.get(times.size()/2);e.hits=times.size();e.total=data.length();
  return e;
 }
 static double norm(double[] p){return Math.sqrt(p[0]*p[0]+p[1]*p[1]+p[2]*p[2]);}
 static final class Track {
  final long[] t;
  final double[][] v;
  final double max,azimuth,elevation;
  Track(String raw,Event e)throws Exception{
   JSONObject j=new JSONObject(raw);
   JSONObject sig=j.getJSONObject("signature");
   check(!j.has("error")&&sig.getString("source").contains("Horizons")&&sig.getString("version").matches("1\\.[23]"));
   String s=j.getString("result");
   check(s.contains("Center body name: Earth (399)")&&s.contains("Reference frame : ICRF")&&
     s.contains("GEOMETRIC cartesian")&&s.contains("Output units    : KM-S")&&s.contains("JDTDB")&&
     s.contains("JPL#"+e.orbit+"}")&&s.substring(0,s.indexOf("Center body name")).contains(e.id));
   String[] lines=s.substring(s.indexOf("$$SOE")+5,s.indexOf("$$EOE")).trim().split("\\n");
   check(lines.length>=3&&lines.length<=300);
   t=new long[lines.length];v=new double[t.length][6];double far=0;
   for(int i=0;i<t.length;i++){
    String[] cols=lines[i].split(",");
    t[i]=utc(Double.parseDouble(cols[0]));
    check(i==0||Math.abs(t[i]-t[i-1]-600000)<5);
    for(int k=0;k<6;k++){
     v[i][k]=Double.parseDouble(cols[k+2]);check(Double.isFinite(v[i][k]));
    }
    far=Math.max(far,norm(v[i]));
   }
   max=far;
   // Look nearly along the orbit normal so the arc is not foreshortened.
   double[] m=v[t.length/2];
   double nx=m[1]*m[5]-m[2]*m[4],ny=m[2]*m[3]-m[0]*m[5],nz=m[0]*m[4]-m[1]*m[3];
   check(Math.hypot(nx,ny)+Math.abs(nz)>0);
   azimuth=Math.atan2(ny,nx);elevation=Math.atan2(nz,Math.hypot(nx,ny));
   double[] p=new double[3];
   check(t[0]<=e.time-11*H&&t[t.length-1]>=e.time+11*H&&at(e.time,p)&&Math.abs(norm(p)-e.min)<Math.max(10,e.min*.0001));
  }
  boolean at(long ms,double[] p){
   if(ms<t[0]||ms>t[t.length-1])return false;
   int i=Math.min(t.length-2,(int)((ms-t[0])/600000));
   if(t[i]>ms&&i>0)i--;
   if(t[i+1]<ms)i++;
   double dt=(t[i+1]-t[i])*.001,u=(ms-t[i])*.001/dt,b=u*u*(3-2*u);
   for(int k=0;k<3;k++)p[k]=(1-b)*v[i][k]+b*v[i+1][k]+dt*u*(1-u)*((1-u)*v[i][k+3]-u*v[i+1][k+3]);
   return true;
  }
 }
}
