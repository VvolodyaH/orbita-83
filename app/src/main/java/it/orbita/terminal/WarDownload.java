package it.orbita.terminal;
import android.app.*;
import android.content.*;
import android.os.*;
public final class WarDownload extends Service {
 public IBinder onBind(Intent i){return null;}
 public int onStartCommand(Intent i,int flags,int id){
  NotificationManager n=getSystemService(NotificationManager.class);
  n.createNotificationChannel(new NotificationChannel("qwen","AI Core",NotificationManager.IMPORTANCE_LOW));
  startForeground(83621,new Notification.Builder(this,"qwen").setSmallIcon(R.drawable.icon)
    .setContentTitle("Orbita 83 / Qwen3").setContentText("1.11 GB • CFG / AI CORE").build());
  if(War.downloading)return START_NOT_STICKY;
  if(War.busy||War.ready(this)){stopSelf();return START_NOT_STICKY;}
  War.downloading=true;War.stop=false;
  War.worker.execute(()->{
   try{
    War w=new War(this);
    if(!w.wifiAllowed())throw new java.io.IOException("Wi-Fi");
    w.download(0);War.transfer="";
   }catch(InterruptedException e){War.transfer="PAUSED";}
   catch(Exception e){War.transfer="RETRY / "+e.getClass().getSimpleName();}
   finally{War.downloading=false;War.schedule(this);Mother.schedule(this);stopSelf();}
  });
  return START_NOT_STICKY;
 }
}
