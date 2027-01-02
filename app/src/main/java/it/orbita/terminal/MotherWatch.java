package it.orbita.terminal;

import android.content.*;
import android.os.*;
import java.util.*;
import java.time.*;
import java.text.SimpleDateFormat;

final class MotherWatch {
 static final long MIN=60000L,H=60*MIN;
 static long lastLinkCheck,checked,shown,until,lastView,down,atFix,changeAt,restored,zoneAt;
 static double lat,lon;
 static int moved,rankShown;
 static String key="",message="",value="",zone="";
 static boolean live(long now){return now>=shown&&now<until&&!message.isEmpty();}
 static String time(long t){return new SimpleDateFormat("HH:mm",Locale.US).format(new Date(t));}
 static void forgetPosition(){lat=lon=0;atFix=changeAt=0;moved=0;}
 static void reset(Context c){
  forgetPosition();checked=shown=until=lastView=down=restored=zoneAt=0;message=key=value=zone="";
  c.getSharedPreferences("mother-stats",0).edit().clear().apply();
  SharedPreferences.Editor e=Fix.prefs(c).edit().remove("motherLog").remove("motherExpiry").remove("motherTime").remove("motherCount").remove("motherDay");
  for(String k:MotherBrief.scripts.keySet())e.remove("mb."+k);
  e.apply();Mother.status="";
 }
 static void tick(Panel panel,long now){
  if(!panel.p.getBoolean("mother",false)||(now>=checked&&now-checked<10000))return;
  if(!panel.power.isInteractive()||Lan.instance.locked(panel.ctx))return;
  checked=now;
  new MotherWatch(panel,now).scan();
 }
 final SharedPreferences p,h;
 final SharedPreferences.Editor edit;
 final Panel a;
 final long now,day;
 final String today;
 int priority;
 String winner="",detail="";
 MotherWatch(Panel panel,long ms){
  a=panel;now=ms;p=a.p;h=a.ctx.getSharedPreferences("mother-stats",0);edit=h.edit();
  day=Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay();
  today=day+".";
 }
 void offer(String k,String data,int rank){
  if(k.equals(key)&&live(now)){value=data;matching=true;return;}
  if(rank<=priority||!p.contains("mb."+k)||!MotherBrief.due(now,h.getLong("last",0),h.getLong("seen."+k,0),rank))return;
  winner=k;detail=data;priority=rank;
 }
 boolean matching;
 int mean(String metric,int min){
  int n=0,sum=0;
  for(int i=1;i<=7;i++){int v=h.getInt((day-i)+"."+metric,-1);if(v>=0){sum+=v;n++;}}
  return n>=min?sum/n:-1;
 }
 void scan(){
  if(h.getLong("date",0)!=day){
   for(String k:h.getAll().keySet())if(Character.isDigit(k.charAt(0))){
    long d=Long.parseLong(k.substring(0,k.indexOf('.')));
    if(d<=day-30||d>day)edit.remove(k);
   }
   edit.putLong("date",day);
  }
  habits();power();navigation();environment();world();system();
  if(now<p.getLong("motherTime",0)||now>=p.getLong("motherExpiry",0)){until=0;edit.apply();return;}
  if(!matching)until=0;
  if(!winner.isEmpty()&&(!live(now)||priority>rankShown)){
   rankShown=priority;
   key=winner;value=detail;message=p.getString("mb."+key,"");shown=now;until=now+75*1000;
   edit.putLong("seen."+key,now).putLong("last",now);
  }
  edit.apply();
 }
 void habits(){
  LocalTime clock=Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalTime();
  int minutes=clock.getHour()*60+clock.getMinute();
  if(minutes>=240){
   int first=h.getInt(today+"first",-1);
   if(first<0){first=minutes;edit.putInt(today+"first",minutes);}
   int avg=mean("first",4);
   if(avg>=0&&minutes-first<30&&Math.abs(first-avg)>=45)
    offer(first<avg?"early":"late",Math.abs(first-avg)+" MIN VS AVG",1);
  }
  int sessions=h.getInt(today+"visits",0);
  long previous=lastView==0?h.getLong("view",0):lastView;
  if(sessions==0||now-previous>=10*MIN)edit.putInt(today+"visits",++sessions);
  lastView=now;
  if(now-h.getLong("view",0)>=MIN)edit.putLong("view",now);
  int avg=mean("visits",4);
  if(avg>=3&&sessions>=avg*1.5)offer("visits",sessions+" VS "+avg+" AVG",1);
  String steps=Steps.live.line;
  if(a.radioVisible&&Steps.mode(a.ctx)>0&&steps.matches("STEPS COUNTER  [0-9]{1,7}")){
   int n=Integer.parseInt(steps.substring(15));
   if(n>0&&n!=h.getInt(today+"steps",0))edit.putInt(today+"steps",n);
   int max=0;boolean week=true;
   for(int i=1;i<=7;i++){int v=h.getInt((day-i)+".steps",0);week&=v>0;max=Math.max(max,v);}
   avg=mean("steps",4);
   if(week&&n>max&&n>=3000)offer("record",n+" STEPS / "+max+" PREV",2);
   else if(avg>0&&n>=Math.max(3000,avg*1.3))offer("steps",n+" STEPS / "+avg+" AVG",1);
  }
 }
 void power(){
  int b=a.bat;
  if(b<0||b>100)return;
  if(!a.charging&&b<=20)offer(b<=10?"critical":"reserve",b+"% LEFT",b<=10?4:2);
  if(b==100&&a.charging)offer("full","100% / EXT POWER",1);
  if(a.battery!=null){
   int deg=a.battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,0);
   if(deg>=410&&deg<800)offer("heat",deg/10f+" C",3);
  }
  long dt=now-h.getLong("powerAt",0);
  int loss=h.getInt("powerLevel",b)-b;
  if(a.charging||dt<0||dt>3*H||loss<0){
   if(h.contains("powerAt"))edit.remove("powerAt").remove("powerLevel");
   if(a.charging){if(h.contains("rateAt"))edit.remove("rateAt");return;}
   dt=0;
  }
  if(dt>=30*MIN||dt==0){
   edit.putLong("powerAt",now).putInt("powerLevel",b);
   if(dt>=30*MIN&&loss>=2){
    int rate=(int)Math.round(loss*3600000d/dt);
    int prior=h.getInt(today+"rate",0);
    edit.putInt(today+"rate",prior==0?rate:(prior+rate)/2).putInt("rate",rate).putLong("rateAt",now);
   }
  }
  long age=now-h.getLong("rateAt",0);
  int rate=h.getInt("rate",0),avg=mean("rate",4);
  if(age>=0&&age<20*MIN&&rate>0&&!a.charging&&b>20){
   if(b<2*rate)offer("range","EST "+(60*b/rate)+" MIN / "+rate+"%/H",2);
   else if(avg>=2&&rate>=avg*2&&rate>=10)offer("drain",rate+"%/H VS "+avg+"%/H",2);
   else if(rate>=18)offer("fast",rate+"%/H EST",2);
  }
 }
 void navigation(){
  String tz=TimeZone.getDefault().getID();
  if(!zone.isEmpty()&&!zone.equals(tz))zoneAt=now;
  zone=tz;
  if(now-zoneAt<30*MIN)offer("zone",tz,2);
  if(!a.fix){forgetPosition();return;}
  long at=p.getLong("fix",0);
  int distance=h.getInt(today+"km",0);
  if(at>atFix){
   if(atFix>0&&at-atFix<6*H){
    float[] r=new float[1];
    android.location.Location.distanceBetween(lat,lon,a.latitude,a.lng,r);
    int km=Math.round(r[0]/1000);
    if(km>=3&&km<1100d*(at-atFix)/H+5){
     distance+=km;edit.putInt(today+"km",distance);
     moved=km;changeAt=at;
    }
   }
   atFix=at;lat=a.latitude;lon=a.lng;
  }
  if(moved>=40&&now-changeAt<H)offer("move",moved+" KM / FIX TO FIX",2);
  int avg=mean("km",4);
  if(avg>0&&distance>=Math.max(50,avg*2))offer("travel",distance+" KM VS "+avg+" AVG",1);
 }
 void environment(){
  if(!p.getBoolean("web",true)||!Fix.key(p).equals(p.getString("place","")))return;
  long age=now-p.getLong("time",0);
  if(age<0||age>H)return;
  String sky=p.getString("sky","");
  String wx=a.temp+" / "+a.wind;
  if(sky.equals("TEMPORALE"))offer("storm",wx,3);
  if(sky.equals("NEVE"))offer("snow",wx,2);
  if(sky.equals("NEBBIA"))offer("fog",wx,2);
  if(sky.equals("PIOGGIA")||sky.equals("ROVESCI"))offer("rain",wx,1);
  if(a.wind.matches("[0-9]{1,3} KM/H")&&Integer.parseInt(a.wind.split(" ")[0])>=45)offer("wind",wx,2);
  if(!a.temp.matches("-?[0-9]{1,2}°C"))return;
  int degrees=Integer.parseInt(a.temp.replace("°C",""));
  if(degrees<=0)offer("cold",wx,2);
  if(degrees>=35)offer("hot",wx,2);
  int hour=Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).getHour();
  String tag="temp"+hour;
  if(!h.contains(today+tag))edit.putInt(today+tag,degrees);
  String prior=(day-1)+"."+tag;
  if(h.contains(prior)&&Math.abs(degrees-h.getInt(prior,0))>=8)
   offer(degrees>h.getInt(prior,0)?"warmer":"cooler",degrees+" C VS "+h.getInt(prior,0)+" C",1);
 }
 void world(){
  if(p.getBoolean("feeds",true)){
   for(Scope.Quake q:Feeds.events)if(q.mag>=6&&now>=q.at&&now-q.at<6*H){
    offer("quake",String.format(Locale.US,"M%.1f %s",q.mag,q.area()),3);break;
   }
   if(a.kp>=5)offer("solar",String.format(Locale.US,"Kp %.1f",a.kp),2);
   if(a.speed>=700)offer("windspace",Math.round(a.speed)+" KM/S",1);
   long dt=a.passAt-now;
   if(a.satOK&&dt>0&&dt<=15*MIN&&(a.fix||Fix.key(p).equals(p.getString("wxKey",""))||Fix.key(p).equalsIgnoreCase("Nepi")))
    offer("iss","EST "+time(a.passAt)+" / >10 DEG",3);
  }
  if(p.getBoolean("war",false))for(War.Event e:War.reports){
   if(e.time<=now&&now-e.time<3*H&&!e.country.isEmpty()){
    offer("conflict",e.country+" / UNVERIFIED",2);break;
   }
  }
  if(Radio.active(p,13)&&p.getBoolean("sun",true))for(Wire.Item item:Radio.slots[26].rows){
   if(item.time>now&&item.time-now<=30*MIN)
    offer(item.title.equals(Lang.text("Alba"))?"dawn":"dusk","EST "+time(item.time),1);
  }
 }
 void system(){
  if(now-lastLinkCheck>2*MIN){down=restored=0;}
  lastLinkCheck=now;
  if(a.offline){
   if(down==0)down=now;
   if(now-down>=10*MIN)offer("offline","NO NETWORK / "+(now-down)/MIN+" MIN",2);
  }else{
   if(down!=0&&now-down>=10*MIN)restored=now;
   down=0;if(now-restored<3*MIN)offer("back","LINK / "+time(restored),1);
  }
  int mb=(int)(a.ctx.getFilesDir().getUsableSpace()/1048576);
  if(mb<=0)return;
  if(!h.contains(today+"disk"))edit.putInt(today+"disk",mb);
  int delta=mb-h.getInt((day-1)+".disk",mb);
  if(mb<2048)offer("space",mb+" MiB FREE",3);
  else if(Math.abs(delta)>=3072)offer(delta<0?"loss":"gain",String.format(Locale.US,"%+.1f GiB",delta/1024f),1);
 }
}
