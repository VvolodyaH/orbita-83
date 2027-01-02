package it.orbita.terminal;
import android.app.Application;
import android.content.*;
import android.os.*;
import android.content.res.Configuration;
import android.content.res.Resources;

public final class OrbitaApp extends Application {
 private boolean updateLanguage(){
  boolean old=Lang.italian;
  Lang.italian=Lang.usesItalian(Resources.getSystem().getConfiguration().getLocales().get(0));
  return old!=Lang.italian;
 }
 static volatile boolean asleep;
 static boolean sleep(Context c){
  return PowerPolicy.sleeping(Fix.prefs(c).getBoolean("deepSleep",false),c.getSystemService(PowerManager.class).isInteractive());
 }
 final BroadcastReceiver display=new BroadcastReceiver(){
  public void onReceive(Context c,Intent intent){
   boolean resume=asleep;
   asleep=sleep(c);
   if(asleep){
    Fix.suspend(c);
    Steps.live.pause();
    Lan lan=Lan.instance;
    if(lan.active!=null)lan.active.end(false);
    for(Panel panel:new java.util.ArrayList<>(Panel.active))panel.sensors(0);
   }else if(resume){
    if(Fix.background(c)||!Fix.clients.isEmpty())Fix.check(c,null);
   }
  }
 };
 public void onCreate(){
  super.onCreate();updateLanguage();asleep=sleep(this);
  if(Fix.prefs(this).getBoolean("mother",false)&&getSystemService(android.app.job.JobScheduler.class).getPendingJob(Mother.JOB)==null)Mother.schedule(this);
  IntentFilter filter=new IntentFilter(Intent.ACTION_SCREEN_OFF);
  filter.addAction(Intent.ACTION_SCREEN_ON);
  if(Build.VERSION.SDK_INT>=33)registerReceiver(display,filter,RECEIVER_NOT_EXPORTED);
  else registerReceiver(display,filter);
 }
 public void onConfigurationChanged(Configuration config){
  super.onConfigurationChanged(config);
  if(updateLanguage())FlexWidget.sync(this);
 }
}
