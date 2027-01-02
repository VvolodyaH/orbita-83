package it.orbita.terminal;
import android.app.job.*;
public final class WarJob extends JobService {
 volatile boolean running;
 public boolean onStartJob(JobParameters args){
  running=true;
  if(War.start(this,()->{running=false;jobFinished(args,false);}))return true;
  running=false;return false;
 }
 public boolean onStopJob(JobParameters args){
  if(running)War.stop=true;
  running=false;return false;
 }
}
