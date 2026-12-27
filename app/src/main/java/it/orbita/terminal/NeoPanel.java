package it.orbita.terminal;

import android.content.*;
import android.net.ConnectivityManager;
import android.os.PowerManager;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import static it.orbita.terminal.Neo.*;
import static java.lang.Math.*;

final class NeoPanel {
 static volatile NeoStore.Batch batch=new NeoStore.Batch();
 static volatile long next;
 static volatile boolean busy;
 static synchronized void update(Context c,SharedPreferences prefs,long now){
  if(busy||now<next&&next-now<=12*H)return;
  busy=true;
  Feeds.pool.execute(()->{
   try{
    String version=c.getPackageManager().getPackageInfo(c.getPackageName(),0).versionName;
    NeoStore store=new NeoStore(c.getFilesDir(),url->NeoStore.get(url,version),
     ()->prefs.getBoolean("neo",false)
       &&c.getSystemService(PowerManager.class).isInteractive()
       &&c.getSystemService(ConnectivityManager.class).getActiveNetwork()!=null);
    batch=store.refresh(now,b->{if(batch.close.isEmpty()&&batch.history.isEmpty()&&batch.risk.isEmpty())batch=b;});
    next=store.due;
   }catch(Exception failed){next=now+300000;}
   finally{busy=false;}
  });
 }
 String log="JPL";
 Event current;
 long announced;
 int turn,close,risk,history;
 float start;
 String lastRisk="";
 void reset(){current=null;}
 void tick(Panel p){
  long now=System.currentTimeMillis();
  update(p.ctx.getApplicationContext(),p.p,now);
  Event e=batch.inbound;
  if(e!=null&&e.inbound(now)&&announced!=e.updated&&p.p.getBoolean("events",true)){
   announced=e.updated;
   p.change(17);
  }
 }
 // Only the view holds the derived distance. No device location enters the JPL worker.
 static final double NEAR_KM=200;
 double distanceKm=Double.NaN;
 int localTurns,localIndex;
 final float[] metres=new float[1];
 static boolean usableFix(Panel p){
  if(p==null||!Fix.valid(p.p)||!Fix.fine(p.ctx))return false;
  String provider=p.p.getString("provider","");
  return "GPS".equals(provider)||"FUSED".equals(provider);
 }
 double distance(Panel p,Event e,long now){
  if(!usableFix(p))return Double.NaN;
  return distanceFromFix(p,e,now);
 }
 private double distanceFromFix(Panel p,Event e,long now){
  if(e.type!=HISTORY||e.time<=0||e.time>now||!Double.isFinite(e.lat)||!Double.isFinite(e.lon))
   return Double.NaN;
  float lat=p.p.getFloat("lat",Float.NaN),lon=p.p.getFloat("lon",Float.NaN);
  if(!(abs(lat)<=90&&abs(lon)<=180))return Double.NaN;
  android.location.Location.distanceBetween(lat,lon,e.lat,e.lon,metres);
  return metres[0]/1000d;
 }
 Event historyEvent(List<Event> events,long now,Panel p){
  if(usableFix(p)){
   List<Event> nearby=new ArrayList<>();
   for(Event e:events)if(distanceFromFix(p,e,now)<=NEAR_KM)nearby.add(e);
   if(!nearby.isEmpty()){
    if(localTurns++%2==0)return nearby.get(localIndex++%nearby.size());
    int count=min(8,events.size());
    for(int i=0;i<count;i++){
     Event next=events.get(history++%count);
     if(!nearby.contains(next))return next;
    }
    return nearby.get(localIndex++%nearby.size());
   }
  }
  return events.get(history++%Math.min(8,events.size()));
 }
 Event select(NeoStore.Batch b,long now){return select(b,now,null);}
 Event select(NeoStore.Batch b,long now,Panel p){
  if(b.inbound!=null&&b.inbound.inbound(now))return b.inbound;
  for(int i=0;i<3;i++){
   switch(turn++%3){
    case CAD:if(!b.close.isEmpty())return b.close.get(close++%Math.min(3,b.close.size()));break;
    case RISK:
     List<Event> list=(risk%2==0?b.risk:b.hazard);
     if(!list.isEmpty()){
      int idx=(risk++/2)%Math.min(4,list.size());
      if(list.get(idx).id.equals(lastRisk))idx=(idx+1)%list.size();
      lastRisk=list.get(idx).id;return list.get(idx);
     }break;
    case HISTORY:if(!b.history.isEmpty())return historyEvent(b.history,now,p);break;
   }
  }
  return null;
 }

 static String fmt(String f,Object... args){return String.format(Locale.US,f,args);}
 static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss",Locale.US).withZone(ZoneOffset.UTC);
 static String stamp(long t){return DATE.format(Instant.ofEpochMilli(t))+" UTC";}
 static String clock(long diff){
  long s=abs(diff)/1000;
  return (diff<0?"T+":"T-")+fmt("%02d:%02d:%02d",s/3600,s/60%60,s%60);
 }
 final ArrayList<String> lines=new ArrayList<>();
 void telemetry(Event e,long now,long epoch,String mode,double range){
  lines.clear();
  if(e.type==CAD){
   lines.add(mode);lines.add(stamp(epoch));
   if(range>0)lines.add(fmt("%.0f KM / %.4f LD",range,range/LD));
   lines.add(fmt("CA %.0f KM / %.4f LD",e.min,e.min/LD));
   lines.add("CA "+stamp(e.time));lines.add("NOW / CA "+clock(e.time-now));
   lines.add(fmt("V @ CA %.3f KM/S",e.velocity));
  }else if(e.type==HISTORY){
   lines.add("PEAK BRIGHTNESS / REPORT MAY BE DELAYED");
   if(Double.isFinite(distanceKm))lines.add(fmt("SURFACE DISTANCE %.1f KM",distanceKm));
   else if(Double.isFinite(e.lat))lines.add("LOCATION UNAVAILABLE");
   lines.add(stamp(e.time));lines.add(clock(e.time-now));
   if(Double.isFinite(e.lat))lines.add(fmt("LAT %+.2f° LON %+.2f°",e.lat,e.lon));
   if(e.alt>0)lines.add(fmt("ALT %.1f KM",e.alt));
   if(e.velocity>0)lines.add(fmt("V %.2f KM/S",e.velocity));
   if(e.energy>0)lines.add(fmt("E %.4G KT TNT",e.energy));
  }else if(e.type==RISK){
   lines.add("CUMULATIVE RISK "+e.years);
   lines.add(fmt("IP CUM %.4G %%",100*e.ip));
   lines.add(fmt("PALERMO CUM %+.2f",e.palermo));
   if(!e.torino.isEmpty())lines.add("TORINO MAX "+e.torino);
  }else{
   lines.add("PRELIMINARY CANDIDATE");
   lines.add("CA ~ "+stamp(e.time));lines.add("CA ~ "+clock(e.time-now));
   lines.add("VIRTUAL IMPACTORS "+e.hits+"/"+e.total);
   lines.add("PROBABILITY UNPUBLISHED");
  }
  if(e.diameter>0)lines.add(fmt("Ø ~ %.4G M",e.diameter));
  if(!e.name.isEmpty()&&!e.name.equals("("+e.id+")"))lines.add(e.name);
  lines.add("RX "+stamp(e.updated));
 }
 final double[] xyz=new double[3];
 float x,y;
 double extent;
 boolean project(Track a,long time,float span,float r,double ra,double tilt){
  if(!a.at(time,xyz))return false;
  double z=xyz[0]*cos(ra)+xyz[1]*sin(ra),scale=span/extent;
  x=(float)((xyz[1]*cos(ra)-xyz[0]*sin(ra))*scale);
  y=(float)((z*sin(tilt)-xyz[2]*cos(tilt))*scale);
  return z*cos(tilt)+xyz[2]*sin(tilt)>=0||x*x+y*y>(r+1)*(r+1);
 }
 void plot(Panel p,Event e,Track a,long epoch,float span,float r,double ra,double tilt,float phase){
  boolean prev=false;
  float px=0,py=0;
  long from=a.t[0],length=a.t[a.t.length-1]-from;
  for(int j=0;j<=240;j++){
   long t=from+length*j/240;
   boolean show=project(a,t,span,r,ra,tilt);
   if(show&&prev&&(t<=epoch||j%6<3))p.line(px,py,x,y,p.green);
   if(show&&((j-(int)(phase*16))%60==0))p.dot(x,y,1.4f,p.white);
   px=x;py=y;prev=show;
  }
  if(project(a,e.time,span,r,ra,tilt))p.ring(x,y,4,p.orange);
  if(project(a,epoch,span,r,ra,tilt)){
   float d=(float)hypot(x,y);
   if(d>r+6)p.line(x*r/d,y*r/d,x,y,p.dim);
   p.ring(x,y,4+p.sin(phase*4),p.green);p.dot(x,y,2,p.white);
  }
 }
 void fit(Panel p,String s,float left,float baseline,float width,int color){
  float size=10;
  p.pen.setTextSize(size);p.pen.setFakeBoldText(false);
  p.label(s,left,baseline,min(size,size*width/max(1,p.pen.measureText(s))),color);
 }
 long lastSecond=-1;
 String lastMode="";
 void draw(Panel p,float w,float h){
  if(!p.power.isInteractive()||h<54||w<60)return;
  long now=System.currentTimeMillis();
  if(current==null||p.elapsed-start>=12||current.type==SCOUT&&(!current.inbound(now)||batch.inbound!=current)){
   current=select(batch,now,p);start=p.elapsed;lastSecond=-1;
  }
  Event e=current;
  if(e==null){
   log=busy?"JPL RX":"NO DATA";
   fit(p,busy?"WAITING FOR DATA":"NO DATA",8,36,w-16,p.orange);return;
  }
  float dt=p.elapsed-start;
  boolean eco=p.p.getBoolean("eco",false)||p.power.isPowerSaveMode();
  float phase=eco?0:dt;
  int rows=max(1,min(6,(int)((h-84)/23)));
  float span=min(w*.43f,(h-61-rows*11)*.45f);
  float cy=34+max(0,(h-61-rows*11)/2);
  Track a=e.fresh(now)?e.track:null;
  long epoch=now;
  String mode="NOMINAL APPROACH";
  double range=0;
  if(a!=null){
   if((dt<3||eco)&&a.at(now,xyz))mode="LIVE";
   else if(dt>=10||eco){epoch=e.time;mode="CLOSEST APPROACH";}
   else{
    boolean future=now<e.time;
    long begin=future?max(now,a.t[0]):a.t[0],end=future?a.t[a.t.length-1]:min(now,a.t[a.t.length-1]);
    float offset=a.at(now,xyz)?3:0;
    double rate=(end-begin)/(1000*(10-offset));
    epoch=begin+Math.round((dt-offset)*rate*1000);
    mode=(future?"PREDICTED TRAJECTORY":"REPLAY")+fmt(" ×%.0f",rate);
   }
   if(a.at(epoch,xyz))range=norm(xyz);
  }
  String title=e.type==CAD?"CLOSE APPROACH":e.type==RISK?"IMPACT RISK":e.type==SCOUT?"INBOUND":"IMPACT HISTORY";
  String id=e.type==HISTORY?"":e.id;
  if(e.type==HISTORY&&lastSecond!=now/1000)distanceKm=distance(p,e,now);
  boolean near=e.type==HISTORY&&distanceKm<=NEAR_KM;
  if(e.type==HISTORY){
   if(lastSecond!=now/1000)log=near?fmt("NEARBY EVENT / RECORDED %s / %.1f KM",stamp(e.time).substring(0,10),distanceKm):
    "IMPACT HISTORY / RECORDED";
  }else log=title+" "+id;
  fit(p,log,8,28,w-16,near?p.orange:p.white);
  if(span>8){
   double ra=gmst(epoch)+phase*.055,tilt=.27;
   if(a!=null){
    // Tilt towards the encounter radius for distant, almost edge-on flybys.
    // Keep an orthographic projection and fit its true projected extent.
    a.at(e.time,xyz);
    double sweep=0;
    for(double[] v:a.v)sweep=max(sweep,hypot(hypot(v[0]-xyz[0],v[1]-xyz[1]),v[2]-xyz[2]));
    double angle=min(PI/2,atan2(sweep,e.min)*1.3);
    double along=cos(angle)/norm(xyz),normal=sin(angle);
    double dx=along*xyz[0]+normal*cos(a.elevation)*cos(a.azimuth);
    double dy=along*xyz[1]+normal*cos(a.elevation)*sin(a.azimuth);
    double dz=along*xyz[2]+normal*sin(a.elevation);
    ra=atan2(dy,dx)+.13*angle*sin(phase*.28);
    tilt=atan2(dz,hypot(dx,dy))+.10*angle*sin(phase*.24);
    extent=1;
    double ca=cos(ra),sa=sin(ra),ct0=cos(tilt),st0=sin(tilt);
    for(double[] v:a.v)extent=max(extent,hypot(v[1]*ca-v[0]*sa,(v[0]*ca+v[1]*sa)*st0-v[2]*ct0));
   }
   if(Double.isFinite(e.lat)){
    ra=gmst(epoch)+toRadians(e.lon)+.15*sin(phase*.28);tilt=toRadians(e.lat);
   }
   float lon=(float)(ra-gmst(epoch)),r=span*(a==null?.84f:(float)min(.31,max(.10,e.min/a.max*.52)));
   float ct=p.cos(tilt),st=p.sin(tilt);
   p.c.save();p.c.translate(w/2,cy);
   p.geography(r,lon,ct,st,p.sin(lon),p.cos(lon));p.ring(0,0,r,p.green);
   if(a!=null)plot(p,e,a,epoch,span,r,ra,tilt,phase);
   if(Double.isFinite(e.lat)){
    double dl=toRadians(e.lon)-lon;
    float u=r*ct*p.sin(dl),v=r*ct*st*(p.cos(dl)-1);
    p.line(u-6,v,u+6,v,p.orange);p.line(u,v-6,u,v+6,p.orange);
    p.dot(u,v,1.8f+p.cos(phase*4),p.white);
    for(int k=0;k<2;k++)p.ring(u,v,2+(phase*9+k*7)%14,k==0?p.green:p.dim);
   }
   p.c.restore();
  }
  if(lastSecond!=epoch/1000||!lastMode.equals(mode)){
   telemetry(e,now,epoch,mode,range);lastSecond=epoch/1000;lastMode=mode;
  }
  int groups=(lines.size()+rows-1)/rows;
  int first=((int)(dt*groups/12)*rows)%lines.size();
  for(int i=0;i<min(rows,lines.size());i++)
   fit(p,lines.get((first+i)%lines.size()),8,h-21-(rows-1-i)*11,w-16,p.green);
  fit(p,"JPL "+SOURCE[e.type]+(a==null?"":" + Horizons / NOT TO SCALE")+
   (e.fresh(now)?"":" / STALE"),8,h-7,w-16,p.orange);
 }
}
