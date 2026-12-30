package it.orbita.terminal;

import android.graphics.*;
import android.widget.*;
import android.os.SystemClock;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import static org.junit.Assert.*;
import java.nio.file.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35,application=android.app.Application.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ThemeTest {
 @Test public void independentSelection(){
  Main config=Robolectric.buildActivity(Main.class).create().get();
  assertFalse(Crt83.enabled(config.panel.p));
  config.panel.p.edit().putInt("theme",2).putInt("channel",7).commit();
  config.themesTab.performClick();
  RadioGroup options=(RadioGroup)config.themePane.getChildAt(0);
  options.getChildAt(1).performClick();
  assertTrue(Crt83.enabled(config.panel.p));
  assertTrue(Crt83.enabled(new Panel(config).p));
  config.configTab.performClick();
  config.themesTab.performClick();
  options.getChildAt(0).performClick();
  assertFalse(Crt83.enabled(config.panel.p));
  assertEquals(2,config.panel.p.getInt("theme",-1));
  assertEquals(7,config.panel.p.getInt("channel",-1));
 }
 @Test public void homeAndWallpaperTaps(){
  Home home=Robolectric.buildActivity(Home.class).create().get();
  Panel p=home.wall.panel;
  int next=p.nextPage();
  p.p.edit().putBoolean(Crt83.KEY,true).commit();
  assertEquals(next,p.nextPage());
  home.wall.performClick();
  assertEquals(next,p.page);
  Orbit service=Robolectric.buildService(Orbit.class).create().get();
  Orbit.Live engine=(Orbit.Live)service.onCreateEngine();
  assertTrue(Crt83.enabled(engine.panel.p));
  // Wallpaper has a different channel sequence from Home.
  engine.panel.p.edit().putBoolean(Crt83.KEY,false).commit();
  int nextWallpaper=engine.panel.nextPage();
  engine.panel.p.edit().putBoolean(Crt83.KEY,true).commit();
  assertEquals(nextWallpaper,engine.panel.nextPage());
  engine.panel.tap();
  assertEquals(nextWallpaper,engine.panel.page);
 }
 @Test public void dockFollowsShell(){
  Home home=Robolectric.buildActivity(Home.class).create().get();
  Panel p=home.wall.panel;
  p.p.edit().putBoolean(Crt83.KEY,true).putInt("shade",15).putBoolean("light",true).commit();
  Home.Tile tile=(Home.Tile)home.dock.getChildAt(0);
  tile.layout(0,0,120,144);
  tile.icon=Bitmap.createBitmap(12,12,Bitmap.Config.ARGB_8888);
  tile.icon.eraseColor(Color.RED);
  Bitmap b=Bitmap.createBitmap(120,144,Bitmap.Config.ARGB_8888);
  Canvas c=new Canvas(b);
  p.lux=100;home.syncDockShade();tile.draw(c);
  int bright=Color.red(b.getPixel(60,12));
  assertTrue(bright<200);
  for(int y=12;y<132;y++)assertEquals(b.getPixel(12,12),b.getPixel(12,y));
  assertEquals(Color.RED,b.getPixel(60,52));
  p.lux=0;home.syncDockShade();tile.draw(c);
  assertTrue(Color.red(b.getPixel(60,12))<bright);
  for(int y=12;y<132;y++)assertEquals(b.getPixel(12,12),b.getPixel(12,y));
  assertEquals(Color.RED,b.getPixel(60,52));
  p.p.edit().putBoolean(Crt83.KEY,false).commit();
  home.syncDockShade();
  assertEquals(-1,home.dockShade);
 }
 @Test public void acceleratedFrame()throws Exception{
  android.content.Context ctx=RuntimeEnvironment.getApplication();
  try(java.io.InputStream in=ctx.getAssets().open("crt83.agsl")){
   new RuntimeShader(new java.util.Scanner(in,"UTF-8").useDelimiter("\\A").next());
  }
  Panel p=new Panel(ctx);
  p.p.edit().putBoolean(Crt83.KEY,true).commit();
  RenderNode root=new RenderNode("test");
  root.setPosition(0,0,1080,2250);
  for(int i=0;i<2;i++){
   SystemClock.sleep(1200);
   Canvas c=root.beginRecording();
   assertTrue(c.isHardwareAccelerated());
   p.draw(c,1080,2250);
   root.endRecording();
   assertTrue(root.hasDisplayList());
  }
 }
 @Test public void sameGeometry()throws Exception{
  class Recorder extends Panel{
   StringBuilder trace=new StringBuilder();
   Recorder(){super(RuntimeEnvironment.getApplication());}
   @Override void module(float x,float y,float w,float h,int id){
    trace.append(id+" "+x+" "+y+" "+w+" "+h+";");
    super.module(x,y,w,h,id);
   }
  }
  Recorder p=new Recorder();
  p.p.edit().putBoolean("rotate",false).putBoolean("glitch",false).commit();
  SystemClock.sleep(8000);
  p.start=SystemClock.elapsedRealtime()-4000;
  p.channel=p.page=0;
  for(int[] size:new int[][]{{1080,2250},{720,748},{2000,1200}}){
   int w=size[0],h=size[1];
   String original=null;
   Bitmap before=null;
   for(boolean crt:new boolean[]{false,true,false}){
    p.p.edit().putBoolean(Crt83.KEY,crt).commit();p.trace.setLength(0);
    Bitmap bm=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
    Canvas c=new Canvas(bm);
    int save=c.getSaveCount();
    p.draw(c,w,h);
    if(crt){
     java.lang.reflect.Field skin=Panel.class.getDeclaredField("skin");
     skin.setAccessible(true);
     java.lang.reflect.Field boot=Crt83.class.getDeclaredField("boot");
     boot.setAccessible(true);
     boot.setLong(skin.get(p),SystemClock.elapsedRealtime()-1200);
     p.trace.setLength(0);
     p.draw(c,w,h);
    }
    assertEquals(save,c.getSaveCount());
    if(before==null)before=bm;
    else if(crt)assertFalse(before.sameAs(bm));
    else assertTrue(before.sameAs(bm));
    assertEquals(0,p.page);
    assertFalse(p.trace.toString().isEmpty());
    if(original==null)original=p.trace.toString();
    else assertEquals(original,p.trace.toString());
    java.nio.file.Path dir=Files.createDirectories(Paths.get(System.getProperty("screens")));
    try(java.io.OutputStream out=Files.newOutputStream(dir.resolve((crt?"crt":"original")+w+".png"))){
     assertTrue(bm.compress(Bitmap.CompressFormat.PNG,100,out));
    }
   }
  }
 }
}
