package it.orbita.terminal;
import java.util.*;
import static java.lang.Math.*;
final class WarPanel {
 int next,step=-1;
 War.Event current;
 double center,tilt;
 float x,y,r;
 final int red=0xffff6052,yellow=0xffffcf66;
 final float[] a=new float[2],b=new float[2];
 void reset(){step=-1;current=null;}
 boolean point(WarMap.Place g,float[] out){
  double dl=g.lon-center,z=cos(g.lat)*cos(dl);
  out[0]=x+r*(float)(cos(g.lat)*sin(dl));
  out[1]=y+r*(float)(z*sin(tilt)-sin(g.lat)*cos(tilt));
  return z*cos(tilt)+sin(g.lat)*sin(tilt)>=0;
 }
 void globe(Panel p){
  p.ring(x,y,r,p.green);p.ring(x,y,r*.72f,p.dim);
  double ct=cos(tilt),st=sin(tilt),cs=cos(center),sn=sin(center);
  p.path.reset();boolean start=true;
  for(int i=0;i<p.earth.length;i+=4){
   if(p.earth[i+3]==2)break;
   double u=p.earth[i],v=p.earth[i+1],d=p.earth[i+2],z=d*cs+u*sn;
   if(z*ct+v*st<0){start=true;continue;}
   float px=x+r*(float)(u*cs-d*sn),py=y+r*(float)(z*st-v*ct);
   if(start||p.earth[i+3]==1)p.path.moveTo(px,py);else p.path.lineTo(px,py);
   start=false;
  }
  p.ink(p.green,.7f);p.c.drawPath(p.path,p.pen);
 }
 void draw(Panel p,float w,float h){
  long now=System.currentTimeMillis();
  List<War.Event> rows=War.reports;
  int count=rows.size();
  while(count>0&&now-rows.get(count-1).time>=War.DAY)count--;
  int phase=(int)((p.elapsed-4)/8);
  if(count==0||p.elapsed<4)reset();
  else if(step!=phase||current==null||now-current.time>=War.DAY){
   step=phase;current=rows.get(next%count);next=(next+1)%count;
  }
  War.Event e=current;
  boolean eco=p.p.getBoolean("eco",false)||p.power.isPowerSaveMode();
  float t=eco?0:p.elapsed;
  float top=34,bottom=h-31;
  boolean split=h<235||w>h*1.35;
  r=max(4,min(split?w*.19f:w*.425f,(bottom-top-(split?0:45))*.47f));
  x=split?w*.22f:w/2;y=top+r+3;
  center=t*.38;tilt=.24;
  if(e!=null&&e.hit!=null){
   center=e.hit.lon;tilt=e.hit.lat;
   if(!e.actors.isEmpty()){
    WarMap.Place q=e.actors.get(0);
    double d=atan2(sin(q.lon-center),cos(q.lon-center));
    center+=d*.5;tilt=(tilt+q.lat)*.5;
   }
   if(!eco)center+=.85*(1-p.smooth((p.elapsed-4)%8/1.6f));
  }
  globe(p);
  float left=split?w*.45f:9,width=w-left-8,mid=split?(top+bottom)/2:bottom-20;
  if(e==null){
   for(int i=0;i<count;i++){
    War.Event z=rows.get(i);
    if(z.hit!=null&&point(z.hit,b))p.dot(b[0],b[1],2,z.actors.isEmpty()?yellow:red);
   }
   p.neo.fit(p,"24H OVERVIEW   /   "+count+" REPORTS",8,28,w-16,p.orange);
   p.neo.fit(p,War.state,left,mid-3,width,p.white);
   p.neo.fit(p,count==0?"NO CURRENT REPORTS":"QWEN3 / LOCAL",left,mid+11,width,p.green);
   p.marquee("UNVERIFIED NEWS   /   SCHEMATIC MAP",8,h-8,w-16,10,yellow);
   return;
  }
  if(e.hit!=null&&point(e.hit,b)){
   for(WarMap.Place actor:e.actors)if(point(actor,a)){
    float mx=(a[0]+b[0])/2,my=max(35,min(a[1],b[1])-r*.36f);
    p.path.reset();p.path.moveTo(a[0],a[1]);p.path.quadTo(mx,my,b[0],b[1]);
    p.ink(p.orange,1.3f);p.c.drawPath(p.path,p.pen);p.dot(a[0],a[1],2.7f,p.orange);
    float f=eco?.5f:t*.65f%1,g=1-f;
    p.dot(g*g*a[0]+2*g*f*mx+f*f*b[0],g*g*a[1]+2*g*f*my+f*f*b[1],1.9f,p.white);
   }
   int color=e.actors.isEmpty()?yellow:red;
   p.dot(b[0],b[1],3,color);p.ring(b[0],b[1],5+(eco?2:8*(t%1)),color);
  }
  String area=e.hit==null?"NO MAP FIX":e.hit.city?"CITY":"COUNTRY";
  p.neo.fit(p,e.kind+"  /  "+area+"  /  UNVERIFIED  /  "+count+" IN 24H",8,28,w-16,yellow);
  String pair=(e.attacker.isEmpty()?"UNKNOWN":e.attacker)+" > "+(e.target.isEmpty()?"UNKNOWN":e.target);
  p.marquee(pair.toUpperCase(Locale.US),left,mid-10,width,11,p.orange);
  p.marquee(((e.city.isEmpty()?"":e.city+" / ")+e.country).toUpperCase(Locale.US),left,mid+3,width,10,p.white);
  p.neo.fit(p,e.source+"  /  "+max(0,(now-e.time)/60000)+" MIN AGO",left,mid+16,width,p.green);
  p.marquee(e.headline,8,h-12,w-16,11,p.white);
 }
}
