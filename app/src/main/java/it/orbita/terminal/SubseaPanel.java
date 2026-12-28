package it.orbita.terminal;
import it.orbita.terminal.Subsea.Point;

import android.graphics.*;
import android.content.*;
import java.io.*;
import java.util.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import static java.lang.Math.*;
import static it.orbita.terminal.Subsea.*;

final class SubseaPanel {
 static final String API="https://api.ioda.inetintel.cc.gatech.edu/v2/";
 static final String RSS="https://subtelforum.com/category/cable-faults-maintenance/feed/";
 static final String EVENTS=API+"outages/events?entityType=country&limit=500";
 static volatile Subsea map;
 static volatile Feed reports,events;
 static volatile long next;
 static boolean busy;
 static synchronized void tick(Panel p,long now){
  if(busy||now<next||!p.p.getBoolean("subsea",false)||!p.power.isInteractive())return;
  busy=true;
  Context app=p.ctx.getApplicationContext();
  Feeds.pool.execute(()->{
   long due=now+300000;
   try{
    if(map==null)map=new Subsea(app.getAssets().open("subsea.bin"));
    File dir=new File(app.getFilesDir(),"subsea");dir.mkdirs();
    String range="&from="+(now/1000-86400)+"&until="+now/1000;
    NeoStore store=new NeoStore(dir,key->NeoStore.get(key.startsWith(API)?key+range:key,"6.11"),
     ()->p.p.getBoolean("subsea",false)&&p.power.isInteractive());
    store.due=Long.MAX_VALUE;
    Feed data=store.load(0,EVENTS,now,H/2,map::events);
    if(data!=null&&!data.isEmpty()&&now-data.stamp<H/2){
     Report top=data.get(0);
     String url=API+"signals/raw/country/"+top.code+"?maxPoints=48&datasource=bgp";
     store.load(1,url,now,H/2,(raw,t)->now-t>=H/2?null:signal(raw,top));
    }
    events=data;
    reports=store.load(2,RSS,now,H,map::incidents);
    due=store.due;
   }catch(Exception ignored){}
   finally{synchronized(SubseaPanel.class){next=due;busy=false;}}
  });
 }
 static final String[] MODES={"GLOBAL NETWORK","CABLE PROFILE","LOCAL SECTOR","CABLE INCIDENTS","INTERNET DISRUPTIONS"};
 int mode=-1,cursor,profile,incident,anomaly;
 float start;
 String title="LOADING";
 final ArrayList<String> rows=new ArrayList<>();
 final Set<Cable> focus=new HashSet<>();
 Point user,target;
 Point[] guide;
 Report event;
 Cable cable;
 double lon,lat;
 static String date(long ms){return DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'UTC'",Locale.US).withZone(ZoneOffset.UTC).format(Instant.ofEpochMilli(ms));}
 void add(String s){rows.add(s.toUpperCase(Locale.US));}
 void wrap(String key,String value){
  if(value.isEmpty())return;
  String s=key+" "+value;
  while(s.length()>40){
   int end=s.lastIndexOf(' ',40);if(end<12)end=40;
   add(s.substring(0,end));s=s.substring(end).trim();
  }
  add(s);
 }
 Cable pick(Subsea m,Site near){
  int group=profile++%6;
  List<Cable> pool=new ArrayList<>();
  for(Cable c:m.cables){
   Point mid=c.main[c.main.length/2];
   if(group==0&&c.km>=6000||group==1&&c.km>=12000||group==2&&!c.planned&&c.rfs.matches("202[12].*")
    ||group==3&&mid.lat>=30&&mid.lat<=45&&mid.lon>=-5&&mid.lon<36||group==4&&c.countries.size()>=6
    ||group==5&&near!=null&&near.links.contains(c))pool.add(c);
  }
  if(pool.isEmpty())pool=m.cables;
  return pool.get((profile/6+group*7)%pool.size());
 }
 void select(Panel p,Subsea m,long now){
  user=NeoPanel.usableFix(p)?new Point(p.p.getFloat("lon",0),p.p.getFloat("lat",0)):null;
  Site near=user==null?null:m.nearest(user);
  Feed issues=reports,drops=events;
  boolean recent=drops!=null&&!drops.isEmpty()&&now-drops.stamp<H/2;
  int slot=cursor++%6;
  // Reserve a regional sample between two complete cycles, never two outage views in a row.
  if(slot==5)slot=0;
  else if(slot==0&&cursor>1)slot=5;
  mode=slot==5?(recent?4:1):slot;
  if(mode==2&&near==null){mode=3;cursor++;}
  start=p.elapsed;rows.clear();focus.clear();event=null;guide=null;cable=null;target=null;
  title=MODES[mode];
  lon=toRadians(-30+cursor*45%360);lat=.27;
  if(mode==0){
   add("TOTAL CABLE SYSTEMS "+m.cables.size());
   add("IN SERVICE "+(m.cables.size()-m.planned)+" / PLANNED "+m.planned);
   add("LANDING POINTS "+m.sites.size());
   add("COUNTRIES & TERRITORIES "+m.countries.size());
   add("KNOWN LENGTH "+m.length+" KM / "+m.known+" SYSTEMS");
   if(issues!=null&&now-issues.stamp<H)add("MATCHED REPORTS / 30 D "+issues.size());
   add("DASHED = PLANNED / PULSES = DECORATIVE");
   add("TELEGEOGRAPHY / CC BY-NC-SA 3.0");
  }else if(mode==1){
   cable=pick(m,near);focus.add(cable);
   wrap("SYSTEM",cable.name);wrap("ID",cable.id);
   if(cable.km>0)add("LENGTH "+cable.km+" KM");
   add(cable.planned?"PLANNED IN 2022":"IN SERVICE IN 2022");
   wrap(cable.planned?"TARGET RFS":"RFS",cable.rfs);
   if(!cable.planned&&cable.rfs.matches("[0-9]{4}.*")){
    int years=2022-Integer.parseInt(cable.rfs.substring(0,4));
    if(years>0)add("APPROX "+years+" YEARS BY 2022");
   }
   if(!cable.sites.isEmpty())add("LANDINGS "+cable.sites.size()+" / COUNTRIES "+cable.countries.size());
   wrap("OWNERS",cable.owners);
   add("TELEGEOGRAPHY / OPEN UNDERSEA MAP");
  }else if(mode==2){
   target=near;focus.addAll(near.links);
   List<Point> path=new ArrayList<>();path.add(user);append(path,near);guide=path.toArray(new Point[0]);
   wrap("NEAREST",near.name);
   double km=user.km(near);
   add(km<1?"APPROX <1 KM / SAME MAP CELL":"APPROX "+round(km)+" KM / "+(round(user.bearing(near))%360)+"° TRUE");
   add("CONNECTED CABLES "+focus.size());
   Set<String> countries=new TreeSet<>();int intl=0;
  for(Cable c:focus){countries.addAll(c.countries);if(c.countries.size()>1)intl++;}
   countries.remove(near.country);
   add("INTERNATIONAL SYSTEMS "+intl);
   add("OTHER COUNTRIES "+countries.size());
   add("DOTTED = DISTANCE ONLY / NOT YOUR ROUTE");
   for(Cable c:near.links)wrap("LINK",c.name);
  }else{
   Feed feed=mode==3?issues:drops;
   String source=mode==3?"SUBTEL FORUM":"IODA";
   if(feed==null){add(source+" / SOURCE UNAVAILABLE");return;}
   boolean stale=now-feed.stamp>=(mode==3?H:H/2);
   if(stale)title+=" / STALE";
   if(feed.isEmpty())add(mode==3?"NO MATCHED REPORTS / 30 DAYS":"NO EVENTS IN SAMPLE / 24 H");
   else{
    if(mode==3){
     event=feed.get(incident++%feed.size());
     cable=event.cable;focus.add(cable);
    }else{
     event=feed.get(slot==5?0:anomaly++%min(feed.size(),12));
     if(slot==5&&user!=null){
      double closest=1500;
      for(Report r:feed)if(r.center!=null&&user.km(r.center)<closest){event=r;closest=user.km(r.center);}
     }
     target=event.center;
    }
    wrap(event.status,event.name);
    add(event.kind+" / "+source);
    add((mode==3?"PUBLISHED ":"START ")+date(event.time));
    if(mode==3){
     add("REPORT AGE "+max(0,(now-event.time)/H)+" H");
     add("CURRENT STATUS UNKNOWN");
    }else{
     add("OBSERVED "+event.duration/60+" MIN / CAUSE UNKNOWN");
     add("NO CABLE FAILURE INFERRED");
    }
   }
   add(source+" / SYNC "+date(feed.stamp));
  }
  if(cable!=null)target=cable.main[cable.main.length/2];
  if(target!=null){lon=toRadians(target.lon);lat=toRadians(target.lat);}
 }
 final Path faint=new Path(),future=new Path(),bright=new Path(),proposed=new Path(),distance=new Path();
 final DashPathEffect dash=new DashPathEffect(new float[]{3,2},0),dots=new DashPathEffect(new float[]{1,3},0);
 float[] nodes=new float[0];
 float sn,cs,st,ct,r,x,y,z;
 void project(Point a){
  float d=a.z*cs+a.x*sn;
  x=(a.x*cs-a.z*sn)*r;y=(d*st-a.y*ct)*r;z=d*ct+a.y*st;
 }
 void trace(Path path,Point[] line){
  project(line[0]);boolean move=true;
  for(int i=1;i<line.length;i++){
   float u=x,v=y,d=z;project(line[i]);
   if(z<0&&d<0){move=true;continue;}
   if(d<0||z<0){
    float k=d/(d-z),a=u+k*(x-u),b=v+k*(y-v);
    if(d<0){path.moveTo(a,b);path.lineTo(x,y);move=false;}
    else{if(move)path.moveTo(u,v);path.lineTo(a,b);move=true;}
   }else{
    if(move)path.moveTo(u,v);
    path.lineTo(x,y);move=false;
   }
  }
 }
 void stroke(Panel p,Path path,int color,float weight,PathEffect effect){
  p.ink(color,weight);p.pen.setPathEffect(effect);p.c.drawPath(path,p.pen);p.pen.setPathEffect(null);
 }
 void pulse(Panel p,Point[] line,float t,int color){
  float f=(t%6)/6*(line.length-1);int i=min((int)f,line.length-2);
  project(line[i]);float u=x,v=y,d=z;project(line[i+1]);
  float k=f-i;if(d+(z-d)*k<0)return;
  float a=u+(x-u)*k,b=v+(y-v)*k;
  p.dot(a,b,3,color&0xffffff|0x35000000);p.dot(a,b,1.3f,p.white);
 }
 void globe(Panel p,Subsea m,float t,boolean eco){
  double angle=lon+(mode==0?t*.093:(t-6)*.027),tilt=lat;
  if(!eco&&cable!=null&&cable.km>4000){
   Point[] path=cable.main;
   double f=min(.999,t/12)*(path.length-1);
   int i=(int)f;Point a=path[i],b=path[i+1];
   angle=toRadians(a.lon+IEEEremainder(b.lon-a.lon,360)*(f-i));
   tilt=toRadians(a.lat+(b.lat-a.lat)*(f-i));
  }
  sn=p.sin(angle);cs=p.cos(angle);ct=p.cos(tilt);st=p.sin(tilt);
  p.geography(r,(float)angle,ct,st,sn,cs);p.ring(0,0,r,p.dim);
  faint.rewind();future.rewind();bright.rewind();proposed.rewind();distance.rewind();
  int color=mode>=3?0xffff964a:p.green;
  int skip=r<60?3:r<85?2:1;
  for(int j=0;j<m.cables.size();j++){
   Cable c=m.cables.get(j);boolean on=focus.contains(c);
   if(!on&&c.km>0&&c.km<skip*100&&skip>1)continue;
   Path path=on?(c.planned?proposed:bright):(c.planned?future:faint);
   for(int i=0;i<c.branches.size();i++)trace(path,c.branches.get(i));
  }
  int low=p.green&0xffffff|(focus.isEmpty()?0x74000000:0x34000000);
  stroke(p,faint,low,.62f,null);stroke(p,future,low,.66f,dash);
  stroke(p,bright,color&0xffffff|0x35000000,3,null);stroke(p,bright,color,1.4f,null);
  stroke(p,proposed,color,1.3f,dash);
  if(nodes.length<2*m.sites.size())nodes=new float[2*m.sites.size()];
  int i=0,count=0;
  for(Site s:m.sites.values()){
   if(++i%skip!=0)continue;
   project(s);if(z>=0){nodes[count++]=x;nodes[count++]=y;}
  }
  p.ink(low,1.35f);p.c.drawPoints(nodes,0,count,p.pen);
  for(Cable c:focus){
   for(Site site:c.sites){project(site);if(z>=0)p.dot(x,y,1.5f,color);}
   if(!eco)pulse(p,c.main,t,color);
  }
  if(mode==0&&!eco)for(int j=0;j<m.cables.size();j+=29)pulse(p,m.cables.get(j).main,t+j,p.green);
  if(guide!=null){
   trace(distance,guide);stroke(p,distance,p.white,1.2f,dots);project(user);
   if(z>=0){p.ring(x,y,4,p.white);p.dot(x,y,1,p.white);}
  }
  if(target!=null&&(mode==2||mode==4)){
   project(target);if(z>=0){p.ring(x,y,5+t%4,color);p.dot(x,y,2,color);}
  }
 }
 void graph(Panel p,float w,float top){
  double[] v=event.series;double lo=Double.MAX_VALUE,hi=-lo;
  for(double a:v)if(Double.isFinite(a)){lo=min(lo,a);hi=max(hi,a);}
  if(hi<lo)return;
  float k=(float)(12/max(1e-9,hi-lo)),last=0;
  p.neo.fit(p,"BGP / 24 H / RANGE "+round(lo)+" - "+round(hi),8,top+24,w-16,p.orange);
  p.line(9,top+14,w-9,top+14,p.dim);
  for(int i=0;i<v.length;i++){
   float y=top+13-(float)(v[i]-lo)*k,dx=(w-18)/(v.length-1);
   if(i>0&&Float.isFinite(last)&&Float.isFinite(y))p.line(9+(i-1)*dx,last,9+i*dx,y,p.orange);
   last=y;
  }
 }
 void draw(Panel p,float w,float h){
  if(!p.power.isInteractive()||w<60||h<70)return;
  long now=System.currentTimeMillis();
  if(now>=next)tick(p,now);
  Subsea m=map;
  if(m==null){p.neo.fit(p,busy?"LOADING MAP":"MAP UNAVAILABLE",8,29,w-16,p.orange);return;}
  if(mode<0||p.elapsed-start>=12||mode==2&&!NeoPanel.usableFix(p))select(p,m,now);
  boolean eco=p.p.getBoolean("eco",false)||p.power.isPowerSaveMode();
  float t=p.elapsed-start;
  int color=mode>=3?0xffff964a:p.white;
  p.neo.fit(p,title,8,28,w-16,color);
  boolean chart=mode==4&&event!=null&&event.series!=null&&h>138;
  int n=max(1,min(rows.size(),min(6,(int)((h-65-(chart?27:0))/22))));
  float bottom=h-18-11*n,top=bottom-(chart?27:0);
  r=min(w*.45f,(top-32)*.47f);
  if(r>6){
   p.c.save();p.c.clipRect(4,31,w-4,top);p.c.translate(w/2,(32+top)/2);
   if(mode==2)r*=min(3,1+1500/(500+user.km(target)));
   if(mode==3&&cable!=null&&cable.km>0&&cable.km<3000)r*=2;
   globe(p,m,eco?0:t,eco);p.c.restore();
  }
  if(chart){
   graph(p,w,top);

  }
  int page=(int)(t/12*ceil(rows.size()/(double)n));
  int first=max(0,min(rows.size()-n,page*n));
  for(int i=0;i<n;i++)p.neo.fit(p,rows.get(first+i),8,bottom+10+i*11,w-16,i==0?color:p.green);
  p.neo.fit(p,"SCHEMATIC / LATE 2022 / OPEN UNDERSEA MAP",8,h-5,w-16,p.white);
 }
}
