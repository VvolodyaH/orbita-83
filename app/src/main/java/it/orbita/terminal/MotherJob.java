package it.orbita.terminal;
import android.app.job.*;
import android.content.*;
import android.os.*;

public final class MotherJob extends JobService {
 private final BroadcastReceiver unplug=new BroadcastReceiver(){
  public void onReceive(Context c,Intent i){if(active!=null&&Mother.automatic)Mother.stop();}
 };
 public void onCreate(){super.onCreate();registerReceiver(unplug,new IntentFilter(Intent.ACTION_POWER_DISCONNECTED));}
 public void onDestroy(){unregisterReceiver(unplug);super.onDestroy();}
 JobParameters active;
 public boolean onStartJob(JobParameters args){
  if(!Mother.enabled(this))return false;
  if(!Mother.window(java.util.Calendar.getInstance(),Fix.prefs(this).getInt("motherDay",-1))){
   new Handler(getMainLooper()).post(()->Mother.schedule(this));return false;
  }
  active=args;
  if(!Mother.start(this,true,()->new Handler(getMainLooper()).post(()->{
   if(active!=args)return;
   active=null;
   boolean retry=Mother.enabled(this)&&Mother.window(java.util.Calendar.getInstance(),Fix.prefs(this).getInt("motherDay",-1));
   jobFinished(args,retry);
   if(!retry)Mother.schedule(this);
  }))){
   active=null;jobFinished(args,true);
  }
  return true;
 }
 public boolean onStopJob(JobParameters args){
  if(active==args){active=null;if(Mother.automatic)Mother.stop();}
  return Mother.enabled(this);
 }
 public static final class Clock extends BroadcastReceiver{
  public void onReceive(Context c,Intent i){Mother.schedule(c);}
 }
}
