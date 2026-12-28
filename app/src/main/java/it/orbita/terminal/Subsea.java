package it.orbita.terminal;

import java.io.*;
import java.util.*;
import java.util.zip.GZIPInputStream;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.regex.*;
import org.json.*;
import org.xmlpull.v1.XmlPullParser;
import static java.lang.Math.*;

final class Subsea {
 static final long H=3600000;
 static class Point {
  final double lon,lat;
  final float x,y,z;
  Point(double lon,double lat){
   if(!(abs(lon)<=180&&abs(lat)<=90))throw new IllegalArgumentException();
   this.lon=lon;this.lat=lat;
   double a=toRadians(lon),b=toRadians(lat);
   x=(float)(sin(a)*cos(b));y=(float)sin(b);z=(float)(cos(a)*cos(b));
  }
  double km(Point p){
   double h=pow(sin(toRadians(lat-p.lat)/2),2)+cos(toRadians(lat))*cos(toRadians(p.lat))*pow(sin(toRadians(lon-p.lon)/2),2);
   return 12742*asin(min(1,sqrt(h)));
  }
  double bearing(Point p){
   double d=toRadians(p.lon-lon),a=toRadians(lat),b=toRadians(p.lat);
   return (360+toDegrees(atan2(sin(d)*cos(b),cos(a)*sin(b)-sin(a)*cos(b)*cos(d))))%360;
  }
 }
 static final class Site extends Point {
  final String name,country;
  final List<Cable> links=new ArrayList<>();
  Site(JSONArray a)throws Exception{super(a.getDouble(2),a.getDouble(3));name=a.getString(0);country=a.getString(1);}
 }
 static final class Cable {
  String id,name,rfs,owners;
  int km;
  boolean planned;
  final List<Site> sites=new ArrayList<>();
  final Set<String> countries=new TreeSet<>();
  final List<Point[]> branches=new ArrayList<>();
  Point[] main;
 }
 // Short great-circle sections. Never interpolate longitudes across the date line.
 static void append(List<Point> line,Point p){
  if(!line.isEmpty()){
   Point q=line.get(line.size()-1);
   double d=q.km(p)/6371;
   int n=(int)ceil(d*32);
   for(int i=1;i<n;i++){
    double a=sin(d*(n-i)/n),b=sin(d*i/n);
    double x=a*q.x+b*p.x,z=a*q.z+b*p.z;
    line.add(new Point(toDegrees(atan2(x,z)),toDegrees(atan2(a*q.y+b*p.y,hypot(x,z)))));
   }
  }
  line.add(p);
 }
 final Map<String,Site> sites=new LinkedHashMap<>();
 final List<Cable> cables=new ArrayList<>();
 final Set<String> countries=new TreeSet<>();
 final Map<String,Point> centers=new HashMap<>();
 int planned,length,known;
 Subsea(InputStream src)throws Exception{
  ByteArrayOutputStream out=new ByteArrayOutputStream();
  try(InputStream in=new GZIPInputStream(src)){
   byte[] buf=new byte[8192];int n;
   while((n=in.read(buf))>0)out.write(buf,0,n);
  }
  JSONObject root=new JSONObject(out.toString("UTF-8")),s=root.getJSONObject("sites"),cc=root.getJSONObject("centers");
  for(Iterator<String> it=cc.keys();it.hasNext();){
   String key=it.next();JSONArray a=cc.getJSONArray(key);
   centers.put(key,new Point(a.getDouble(0),a.getDouble(1)));
  }
  JSONArray all=root.getJSONArray("cables");
  Set<String> ids=new HashSet<>();
  for(int j=0;j<all.length();j++){
   JSONArray a=all.getJSONArray(j);Cable c=new Cable();
   c.id=a.getString(0);c.name=a.getString(1);c.km=a.getInt(2);c.rfs=a.getString(3);c.owners=a.getString(4);c.planned=a.getBoolean(5);
   if(!ids.add(c.id))throw new IOException();
   if(c.planned)planned++;
   if(c.km>0){length+=c.km;known++;}
   JSONArray ports=a.getJSONArray(6),lines=a.getJSONArray(7);
   for(int k=0;k<ports.length();k++){
    String id=ports.getString(k);
    Site site=sites.get(id);
    if(site==null){site=new Site(s.getJSONArray(id));sites.put(id,site);}
    site.links.add(c);c.sites.add(site);c.countries.add(site.country);
   }
   countries.addAll(c.countries);
   for(int k=0;k<lines.length();k++){
    JSONArray branch=lines.getJSONArray(k);
    List<Point> path=new ArrayList<>();
    for(int i=0;i<branch.length();i+=2)append(path,new Point(branch.getDouble(i),branch.getDouble(i+1)));
    Point[] points=path.toArray(new Point[0]);
    if(points.length<2)throw new IOException();
    c.branches.add(points);
    if(c.main==null||points.length>c.main.length)c.main=points;
   }
   if(c.main==null)throw new IOException();
   cables.add(c);
  }
  if(cables.isEmpty())throw new IOException();
 }
 Site nearest(Point pos){
  Site best=null;double km=Double.MAX_VALUE;
  for(Site s:sites.values()){
   double d=pos.km(s);
   if(d<km){km=d;best=s;}
  }
  return best;
 }
 static class Report {
  long time,duration;
  String name,status,kind,code;
  Point center;
  Cable cable;
  double[] series;
  long step;
 }
 static class Feed extends ArrayList<Report>{
  final long stamp;
  Feed(long stamp){this.stamp=stamp;}
 }
 Feed events(String raw,long stamp)throws Exception{
  JSONObject root=new JSONObject(raw);
  if(!"outages.events".equals(root.getString("type"))||!root.isNull("error"))throw new IOException();
  Feed list=new Feed(stamp);
  JSONArray data=root.getJSONArray("data");
  for(int i=0;i<data.length();i++){
   JSONObject e=data.getJSONObject(i);
   String key=e.getString("location");
   if(!key.matches("country/[A-Z]{2}"))continue;
   Report r=new Report();r.code=key.substring(8);r.center=centers.get(r.code);
   r.name=e.getString("location_name");r.time=e.getLong("start")*1000;r.duration=e.getLong("duration");
   if(r.duration<0||r.time<=0||r.time>stamp||r.time+r.duration*1000<stamp-24*H)continue;
   r.kind=e.getString("datasource");r.status="OBSERVED";
   list.add(r);
  }
  list.sort((a,b)->Long.compare(b.time,a.time));
  return list;
 }
 static Report signal(String raw,Report r)throws Exception{
  JSONObject root=new JSONObject(raw);
  if(!"signals".equals(root.getString("type"))||!root.isNull("error"))throw new IOException();
  JSONArray groups=root.getJSONArray("data");
  for(int i=0;i<groups.length();i++){
   JSONArray group=groups.getJSONArray(i);
   for(int j=0;j<group.length();j++){
    JSONObject row=group.getJSONObject(j);
    if(!r.code.equals(row.getString("entityCode"))||!"bgp".equals(row.getString("datasource")))continue;
    JSONArray values=row.getJSONArray("values");
    if(values.length()<2||values.length()>128)throw new IOException();
    double[] v=new double[values.length()];
    for(int k=0;k<v.length;k++)v[k]=values.optDouble(k,Double.NaN);
    r.step=row.getLong("step");r.series=v;return r;
   }
  }
  throw new IOException();
 }
 static String classify(String t){
  if(t.matches(".*\\b(suspected|possible|court|funds|capacity|may|denies|drill|could|risk)\\b.*"))return null;
  if(t.matches(".*\\b(restores|restored|completes repairs|repairs completed)\\b.*"))return "RESTORED";
  if(t.matches(".*\\b(maintenance window|scheduled maintenance|schedules|plans repairs)\\b.*"))return "SCHEDULED WORK";
  if(t.matches(".*\\b(under repair|begins repairs|repairs underway)\\b.*"))return "UNDER REPAIR";
  if(t.matches(".*\\b(cable cut|severed|cable break|cable damage|cable fault|damaged|disrupted)\\b.*"))return "FAULT REPORT";
  return null;
 }
 Feed incidents(String raw,long stamp)throws Exception{
  XmlPullParser xml=android.util.Xml.newPullParser();
  xml.setInput(new StringReader(raw));
  String title=null,date=null;boolean rss=false,inside=false;
  Feed list=new Feed(stamp);
  for(int e=xml.next();e!=XmlPullParser.END_DOCUMENT;e=xml.next()){
   if(e==XmlPullParser.DOCDECL)throw new IOException();
   String tag=xml.getName();
   if(e==XmlPullParser.START_TAG){
    if("rss".equals(tag))rss=true;
    if("item".equals(tag)){title=date=null;inside=true;}
    if(inside&&"title".equals(tag))title=xml.nextText().toLowerCase(Locale.ROOT);
    if(inside&&"pubDate".equals(tag))date=xml.nextText();
   }
   if(e!=XmlPullParser.END_TAG||!"item".equals(tag))continue;
   inside=false;
   if(title==null||date==null)throw new IOException();
   String kind=classify(title);
   if(kind==null)continue;
   long when=ZonedDateTime.parse(date,DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli();
   if(when>stamp||stamp-when>30*24*H)continue;
   for(Cable c:cables){
    String name=c.name.toLowerCase(Locale.ROOT);
    if(name.endsWith(")")&&name.contains("("))name=name.substring(name.lastIndexOf('(')+1,name.length()-1);
    if(name.length()<3||name.length()<6&&!name.matches(".*[0-9].*"))continue;
    if(!Pattern.compile("(?<![a-z0-9])"+Pattern.quote(name)+"(?![a-z0-9])").matcher(title).find())continue;
    Report r=new Report();r.time=when;r.name=c.name;r.cable=c;r.kind=kind;r.status="REPORTED";
    list.add(r);
   }
  }
  if(!rss)throw new IOException();
  return list;
 }
}
