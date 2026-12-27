package it.orbita.terminal;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import android.graphics.*;
import java.nio.file.*;
import java.util.*;
import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class)
@Config(sdk=35,application=android.app.Application.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PanelTest {
 @Test public void entryPoints(){
  Home home=Robolectric.buildActivity(Home.class).create().get();
  Panel p=home.wall.panel;
  p.p.edit().putBoolean("neo",true).putBoolean("cell60",false).putBoolean("hf60",false).commit();
  p.page=0;assertEquals(14,p.nextPage());p.page=14;home.wall.performClick();assertEquals(17,p.page);
  Orbit orbit=Robolectric.buildService(Orbit.class).create().get();
  Orbit.Live live=(Orbit.Live)orbit.onCreateEngine();
  live.panel.page=0;assertEquals(17,live.panel.nextPage());
  live.panel.tap();assertEquals(17,live.panel.page);
 }
 @Test public void renders()throws Exception{
  android.content.Context c=RuntimeEnvironment.getApplication();
  Panel p=new Panel(c);
  p.p.edit().putBoolean("neo",true).putInt("channel",17).putBoolean("rotate",true).commit();
  NeoPanel.next=System.currentTimeMillis()+3600000;
  java.nio.file.Path data=Paths.get(System.getProperty("lab"));
  java.nio.file.Path outDir=Files.createDirectories(Paths.get(System.getProperty("screens")));
  long now=System.currentTimeMillis();
  NeoStore.Batch b=new NeoStore.Batch();
  b.close=Neo.parse(0,new String(Files.readAllBytes(data.resolve("cad"))),now);
  Neo.Event e=b.close.stream().filter(x->x.id.equals("2026 YP")).findFirst().get();
  e.track=new Neo.Track(new String(Files.readAllBytes(data.resolve("horizons"))),e);
  b.close=Arrays.asList(e);b.history=Neo.parse(2,new String(Files.readAllBytes(data.resolve("fireball"))),now);
  b.hazard=b.risk=Neo.parse(1,new String(Files.readAllBytes(data.resolve("sentry"))),now);
  NeoPanel.batch=b;
  p.page=0;assertEquals(17,p.nextPage());p.change(17);assertEquals(1,p.nextPage());
  for(int[] wh:new int[][]{{1080,2400},{720,748},{2000,1200}}){
   Bitmap bm=Bitmap.createBitmap(wh[0],wh[1],Bitmap.Config.ARGB_8888);
   Canvas canvas=new Canvas(bm);
   android.os.SystemClock.sleep(60000);p.last=android.os.SystemClock.elapsedRealtime();
   p.channel=17;p.page=17;p.start=p.last-2100;
   p.neo.reset();p.neo.turn=0;
   p.draw(canvas,wh[0],wh[1]);
   assertEquals(17,p.page);assertSame(e,p.neo.current);
   try(java.io.OutputStream out=Files.newOutputStream(outDir.resolve("screen"+wh[0]+".png"))){bm.compress(Bitmap.CompressFormat.PNG,100,out);}
   if(wh[0]==720){
    try(java.io.OutputStream out=Files.newOutputStream(outDir.resolve("neo.png"))){Bitmap.createBitmap(bm,16,166,688,574).compress(Bitmap.CompressFormat.PNG,100,out);}
   }
   long begin=System.nanoTime();
   for(int i=0;i<30;i++){p.start-=40;p.draw(canvas,wh[0],wh[1]);}
   System.out.println("width "+wh[0]+", ms/frame "+(System.nanoTime()-begin)/30000000.0+", bitmap bytes "+bm.getAllocationByteCount());
   p.start-=11300;p.draw(canvas,wh[0],wh[1]);assertEquals(1,p.neo.current.type);
   p.start-=12500;p.draw(canvas,wh[0],wh[1]);assertEquals(2,p.neo.current.type);
   p.start-=12000;p.draw(canvas,wh[0],wh[1]);assertEquals(1,p.page);
  }
  p.p.edit().putBoolean("neo",false).commit();p.page=0;assertEquals(1,p.nextPage());
 }
}
