package it.orbita.terminal;

import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import android.graphics.*;
import android.view.*;
import android.os.SystemClock;
import java.nio.file.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35,application=android.app.Application.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PublicIpTest {
 static final String TEST="{\"success\":true,\"ip\":\"192.0.2.83\",\"type\":\"IPv4\",\"city\":\"Rome\",\"country\":\"Italy\",\"latitude\":41.9,\"longitude\":12.5,\"connection\":{\"isp\":\"TEST FIXTURE / EXAMPLE NETWORK\"}}";
 static MotionEvent touch(long t,int action,float y){return MotionEvent.obtain(t,SystemClock.uptimeMillis(),action,110,y,0);}
 static long clock(){return SystemClock.elapsedRealtime();}
 static void draw(Panel p){
  p.last=clock();p.draw(new Canvas(Bitmap.createBitmap(720,748,Bitmap.Config.ARGB_8888)),720,748);
 }
 @Test public void contacts(){
  Home home=Robolectric.buildActivity(Home.class).create().get();
  Panel p=home.wall.panel;
  p.p.edit().putBoolean("rotate",true).putInt("channel",1).commit();
  SystemClock.sleep(60000);p.channel=1;p.change(1);p.start-=35000;
  long t=SystemClock.uptimeMillis();
  home.dispatchTouchEvent(touch(t,0,300));
  SystemClock.sleep(5000);draw(p);assertEquals(1,p.page);assertTrue(p.elapsed>=40);
  home.dispatchTouchEvent(touch(t,1,300));draw(p);assertEquals(1,p.page);
  assertNull(Shadows.shadowOf(home).getNextStartedActivity());
  SystemClock.sleep(1100);draw(p);assertEquals(2,p.page);
  home.wall.dispatchTouchEvent(touch(t,0,300));
  home.wall.dispatchTouchEvent(touch(t,1,300));assertEquals(2,p.page);
  assertNull(Shadows.shadowOf(home).getNextStartedActivity());
  t=SystemClock.uptimeMillis();home.wall.dispatchTouchEvent(touch(t,0,300));
  home.wall.dispatchTouchEvent(touch(t,1,300));assertEquals(3,p.page);
  home.wall.dispatchTouchEvent(touch(t,0,300));home.wall.dispatchTouchEvent(touch(t,1,20));
  assertNotNull(home.drawer);
  ((ViewGroup)home.drawer.getChildAt(0)).getChildAt(0).performClick();
  assertEquals(Main.class.getName(),Shadows.shadowOf(home).getNextStartedActivity().getComponent().getClassName());
 }
 @Test public void wallpaper(){
  Orbit orbit=Robolectric.buildService(Orbit.class).create().get();
  Orbit.Live live=(Orbit.Live)orbit.onCreateEngine();
  Panel p=live.panel;p.p.edit().putBoolean("rotate",true).putInt("channel",1).putBoolean("publicIp",true).commit();
  SystemClock.sleep(60000);p.channel=1;p.change(1);p.start-=35200;
  long t=SystemClock.uptimeMillis();live.onTouchEvent(touch(t,0,40));
  SystemClock.sleep(40000);draw(p);assertEquals(1,p.page);assertTrue(p.elapsed>75);
  live.onTouchEvent(touch(t,3,40));draw(p);assertEquals(1,p.page);
  SystemClock.sleep(1000);draw(p);assertEquals(2,p.page);
  t=SystemClock.uptimeMillis();live.onTouchEvent(touch(t,0,40));SystemClock.sleep(1500);
  live.onTouchEvent(touch(t,1,40));assertEquals(2,p.page);
  p.page=0;assertEquals(19,p.nextPage());p.page=18;assertEquals(19,p.nextPage());
  p.page=19;assertEquals(1,p.nextPage());
 }
 @Test public void settings(){
  Main m=Robolectric.buildActivity(Main.class).create().get();
  android.widget.Switch sw=null;
  for(int i=0;i<m.menu.getChildCount();i++){
   View v=m.menu.getChildAt(i);
   if(v instanceof android.widget.Switch&&((android.widget.Switch)v).getText().toString().startsWith("PUBLIC IP"))sw=(android.widget.Switch)v;
  }
  assertNotNull(sw);assertFalse(sw.isChecked());sw.performClick();
  Panel p=m.panel;p.page=17;assertEquals(19,p.nextPage());
  p.p.edit().putInt("channel",19).commit();sw.performClick();
  assertEquals(0,p.p.getInt("channel",-1));assertEquals(1,p.nextPage());
 }
 @Test public void samples()throws Exception{
  assertEquals("IPv4",new PublicIp.Sample(TEST).version);
  PublicIp.Sample v6=new PublicIp.Sample("{\"success\":true,\"ip\":\"2001:db8::1\"}");
  assertEquals("IPv6",v6.version);assertFalse(v6.mapped());assertEquals("",v6.area);
  for(String ip:new String[]{"127.0.0.1","::","10.0.0.1","abc","256.1.2.3","100.64.0.1","fe80::1"})
   try{new PublicIp.Sample(TEST.replace("192.0.2.83",ip));fail();}catch(Exception expected){}
  try{new PublicIp.Sample("{\"success\":false}");fail();}catch(Exception expected){}
 }
 static void waitForWorker()throws Exception{
  for(int i=0;i<200;i++){
   synchronized(PublicIp.class){if(!PublicIp.busy)return;}
   Thread.sleep(10);
  }
  fail("worker timeout");
 }
 @Test public void renderCache()throws Exception{
  Home home=Robolectric.buildActivity(Home.class).create().get();
  Panel p=home.wall.panel;
  AtomicInteger calls=new AtomicInteger();
  PublicIp.Route path=new PublicIp.Route(1,false);
  p.ip.source=ignored->path;p.ip.reader=()->{calls.incrementAndGet();return new PublicIp.Sample(TEST);};
  p.ip.update(p,clock());assertEquals(0,calls.get());
  p.p.edit().putBoolean("publicIp",true).putInt("channel",19).commit();
  p.ip.update(p,clock());p.ip.update(p,clock());waitForWorker();assertEquals(1,calls.get());
  Orbit orbit=Robolectric.buildService(Orbit.class).create().get();
  Panel live=((Orbit.Live)orbit.onCreateEngine()).panel;
  live.ip.source=p.ip.source;live.ip.reader=p.ip.reader;live.ip.update(live,clock());
  assertNotNull(live.ip.sample);assertEquals(1,calls.get());
  java.nio.file.Path dir=Files.createDirectories(Paths.get(System.getProperty("screens")));
  for(int[] wh:new int[][]{{720,748},{1080,2400},{2000,1200}}){
   home.flip=wh[0]==720;
   SystemClock.sleep(60000);p.channel=p.page=19;p.last=clock();p.start=p.last-5000;
   Bitmap bm=Bitmap.createBitmap(wh[0],wh[1],Bitmap.Config.ARGB_8888);
   p.draw(new Canvas(bm),wh[0],wh[1]);assertEquals("CACHED",p.ip.status);
   assertEquals("192.0.2.83",p.ip.sample.address);
   if(wh[0]==720)try(java.io.OutputStream out=Files.newOutputStream(dir.resolve("public-ip.png"))){
    Bitmap.createBitmap(bm,16,166,688,574).compress(Bitmap.CompressFormat.PNG,100,out);
   }
  }
  p.ip.source=ignored->null;p.ip.update(p,clock());assertEquals("OFFLINE",p.ip.status);assertNotNull(p.ip.sample);
  p.ip.source=ignored->new PublicIp.Route(2,true);p.ip.update(p,clock());
  assertNull(p.ip.sample);waitForWorker();assertEquals(2,calls.get());
  p.ip.update(p,clock());assertTrue(p.ip.caption.contains("VPN"));
  SystemClock.sleep(PublicIp.TTL+1);p.ip.reader=()->{throw new PublicIp.Limited();};
  p.ip.update(p,clock());waitForWorker();p.ip.update(p,clock());assertEquals("STALE",p.ip.status);
  assertTrue(p.p.getLong("ipRetry",0)>System.currentTimeMillis());
  PublicIp.clear();assertNull(PublicIp.cached);
 }
}
