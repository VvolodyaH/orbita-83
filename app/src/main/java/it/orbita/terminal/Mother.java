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
 static String clean(String s){
  s=s.trim().replaceAll("[\\r\\n]+"," ").replace("\"","");
  if(s.length()<6||s.length()>116||!s.matches(".*[.!?]")||s.matches(".*[0-9<>#{}].*"))return "";
  return s;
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
   boolean it=Lang.italian;
   long now=System.currentTimeMillis();
   int battery=c.getSystemService(BatteryManager.class).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
   long hours=SystemClock.elapsedRealtime()/3600000;
   long free=c.getFilesDir().getUsableSpace()/1073741824;
   int yesterday=p.getInt("motherRuns",0);
   String[] data={"LOG / "+(yesterday+1),"POWER / "+(battery>=0&&battery<=100?battery+"%":"--")+(plugged(c)?" EXT":" BAT"),"UPTIME / "+hours+" H","DISK / "+free+" GiB FREE"};
   String[] topics=it?new String[]{yesterday==0?"Saluta chi entra per la prima volta in plancia":"Dai il bentornato a bordo",plugged(c)?"Commenta la ricarica in corso":"Rifletti sull'energia della batteria",hours>=24?"Rifletti sulla lunga veglia del computer":"Saluta il nuovo ciclo del computer","Un pensiero sullo spazio libero in archivio"}:
    new String[]{yesterday==0?"Welcome a new operator aboard":"Welcome the operator back",plugged(c)?"Reflect on recharging":"Reflect on battery energy",hours>=24?"Reflect on a long watch":"Greet a new system cycle","Reflect on free archive space"};
   String[] lead=it?new String[]{yesterday==0?"Benvenuto":"Bentornato","Le batterie",hours>=24?"Ho vegliato":"Un nuovo ciclo","In archivio"}:new String[]{yesterday==0?"Welcome":"Welcome back","The batteries",hours>=24?"I kept watch":"A new cycle","The archive"};
   String[] themes=it?new String[]{"stelle","orbita","silenzio","alba","luna","luce","vuoto","orizzonte"}:new String[]{"stars","orbit","silence","dawn","moon","light","void","horizon"};
   ArrayList<String> logs=new ArrayList<>();
   for(int i=0;i<topics.length;i++){
    if(aborted(c,auto))return;
    status="TX "+(i+1)+" / 04";
    String prompt=(it?"Italiano. ":"English. ")+topics[i]+(it?". Tema: ":". Theme: ")+themes[(yesterday+i*3)%themes.length]+".|"+lead[i];
    String msg=clean(new String(Qwen.message(prompt.getBytes(StandardCharsets.UTF_8)),StandardCharsets.UTF_8));
    if(!msg.isEmpty())logs.add(data[i]+"|"+msg.replace("|"," "));
   }
   if(aborted(c,auto))return;
   if(logs.isEmpty()){status="NO OUTPUT";return;}
   SharedPreferences.Editor edit=p.edit().putString("motherLog",String.join("\n",logs)).putLong("motherTime",now).putInt("motherRuns",yesterday+1);
   if(auto)edit.putInt("motherDay",day(Calendar.getInstance()));
   edit.apply();status="READY";
  }finally{Qwen.close();}
 }
}
