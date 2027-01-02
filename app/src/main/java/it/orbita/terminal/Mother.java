package it.orbita.terminal;

import android.app.job.*;
import android.content.*;
import android.os.*;
import java.util.*;
import java.nio.charset.StandardCharsets;

final class Mother {
 static final int JOB=83620;
 static volatile boolean running,automatic,cancelled;
 static volatile String status="";
 static int day(Calendar c){return c.get(Calendar.YEAR)*1000+c.get(Calendar.DAY_OF_YEAR);}
 static boolean window(Calendar c,int last){return c.get(Calendar.HOUR_OF_DAY)==5&&day(c)!=last;}
 static long delay(Calendar now,int last){
  if(window(now,last))return 0;
  Calendar target=(Calendar)now.clone();
  if(now.get(Calendar.HOUR_OF_DAY)>=5||last==day(now))target.add(Calendar.DATE,1);
  target.set(Calendar.HOUR_OF_DAY,5);target.set(Calendar.MINUTE,0);
  target.set(Calendar.SECOND,0);target.set(Calendar.MILLISECOND,0);
  return Math.max(0,target.getTimeInMillis()-now.getTimeInMillis());
 }
 static boolean enabled(Context c){
  return Fix.prefs(c).getBoolean("mother",false)&&War.supported()&&War.ready(c);
 }
 static void schedule(Context c){
  JobScheduler js=c.getSystemService(JobScheduler.class);
  if(!enabled(c)){js.cancel(JOB);return;}
  long wait=delay(Calendar.getInstance(),Fix.prefs(c).getInt("motherDay",-1));
  js.schedule(new JobInfo.Builder(JOB,new ComponentName(c,MotherJob.class))
   .setMinimumLatency(wait).setRequiresCharging(true).setPersisted(true).build());
 }
 static boolean plugged(Context c){
  Intent i=c.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
  return i!=null&&i.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)!=0;
 }
 static boolean allowed(Context c){
  return enabled(c)&&plugged(c)&&window(Calendar.getInstance(),Fix.prefs(c).getInt("motherDay",-1));
 }
 static void stop(){
  if(!running)return;
  cancelled=true;
  try{Qwen.interrupt(true);}catch(LinkageError ignored){}
 }
 static boolean start(Context context,boolean auto,Runnable done){
  Context c=context.getApplicationContext();
  if(!enabled(c)||running||War.downloading||(auto&&!allowed(c)))return false;
  automatic=auto;cancelled=false;running=true;status="COMPOSING";
  War.worker.execute(()->{
   android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND);
   try{compose(c,auto);}
   catch(Exception|LinkageError ex){status="GENERATION FAILED";}
   finally{running=false;if(done!=null)done.run();}
  });
  return true;
 }
 static boolean aborted(Context c,boolean auto){
  if(cancelled||!enabled(c)||(auto&&!allowed(c))){status="PAUSED";return true;}
  return false;
 }
 static void compose(Context c,boolean auto){
  SharedPreferences p=Fix.prefs(c);
  Qwen.interrupt(false);
  if(aborted(c,auto))return;
  if(!Qwen.load(War.file(c,0).getAbsolutePath(),p.getInt("warThreads",2))){status="MODEL ERROR";return;}
  try{
   long now=System.currentTimeMillis();
   List<String> keys=new ArrayList<>();
   for(String k:MotherBrief.scripts.keySet()){
    if(MotherBrief.useful(k,p.getBoolean("gps",false),p.getInt("stepMode",0)>0,p.getBoolean("web",true),p.getBoolean("feeds",true),p.getBoolean("war",false)))keys.add(k);
   }
   SharedPreferences.Editor edit=p.edit();
   for(String k:MotherBrief.scripts.keySet())edit.remove("mb."+k);
   int n=0,count=0;
   for(String key:keys){
    if(aborted(c,auto))return;
    status="TX "+(++n)+" / "+keys.size();
    String line=new String(Qwen.message(MotherBrief.prompt(key).getBytes(StandardCharsets.UTF_8)),StandardCharsets.UTF_8).trim();
    if(MotherBrief.valid(key,line)){edit.putString("mb."+key,line);count++;}
   }
   if(aborted(c,auto))return;
   if(count==0){status="NO OUTPUT";return;}
   edit.remove("motherLog").putLong("motherTime",now).putLong("motherExpiry",MotherBrief.expires(now,TimeZone.getDefault())).putInt("motherCount",count);
   if(auto)edit.putInt("motherDay",day(Calendar.getInstance()));
   edit.apply();status="READY";
  }finally{Qwen.close();}
 }
}
