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
 @Test public void localHistory() throws Exception {
  android.app.Application app=RuntimeEnvironment.getApplication();
  String fine=android.Manifest.permission.ACCESS_FINE_LOCATION;
  Shadows.shadowOf(app).grantPermissions(fine);
  Panel p=new Panel(app);
  long now=System.currentTimeMillis();
  Neo.Event e=Neo.parse(Neo.HISTORY,new String(Files.readAllBytes(Paths.get(System.getProperty("lab"),"fireball"))),now).get(0);
  p.p.edit().putBoolean("neo",true).putBoolean("gps",true).putString("provider","GPS")
   .putLong("fix",now).putInt("accuracy",10).putFloat("lat",-40.8f).putFloat("lon",-173.1f).commit();
  assertEquals(111.06,p.neo.distance(p,e,now),.15);
  assertTrue(Double.isNaN(p.neo.distance(p,e,e.time-1)));
  Neo.Event other=new Neo.Event();other.lat=e.lat;other.lon=e.lon;other.time=e.time;
  assertTrue(Double.isNaN(p.neo.distance(p,other,now)));
  other.type=Neo.HISTORY;other.lon=0;
  java.util.List<Neo.Event> reports=new ArrayList<>(Collections.nCopies(9,other));
  reports.add(e);
  assertSame(e,p.neo.historyEvent(reports,now,p));
  assertSame(other,p.neo.historyEvent(reports,now,p));
  // Keep the background refresh from replacing this test's recorded batch.
  long savedNext=NeoPanel.next;
  NeoPanel.next=now+3600000;
  NeoStore.Batch b=new NeoStore.Batch();b.history=Arrays.asList(e);NeoPanel.batch=b;
  p.p.edit().putInt("channel",17).commit();
  p.page=p.channel=17;p.last=android.os.SystemClock.elapsedRealtime();p.start=p.last;
  Bitmap bm=Bitmap.createBitmap(720,748,Bitmap.Config.ARGB_8888);
  Canvas canvas=new Canvas(bm);
  boolean old=Lang.italian;
  try{
   Lang.italian=true;
   p.draw(canvas,720,748);
   assertTrue(p.neo.log.startsWith("NEARBY EVENT / RECORDED 2026-10-04"));
   assertSame(other,p.neo.historyEvent(Arrays.asList(e,other),now,p));
   assertTrue(p.neo.lines.contains("PEAK BRIGHTNESS / REPORT MAY BE DELAYED"));
   assertTrue(p.neo.lines.contains("2026-10-04 03:14:45 UTC"));
   assertTrue(p.neo.lines.toString().contains("SURFACE DISTANCE 111."));
   assertEquals("NAV / TERRA",Lang.text("NAV / TERRA"));
   p.p.edit().putFloat("lat",-39.9f).commit();
   p.neo.lastSecond=-1;p.draw(canvas,720,748);
   assertEquals("IMPACT HISTORY / RECORDED",p.neo.log);
   p.p.edit().putLong("fix",now-6*Neo.H).commit();
   p.neo.lastSecond=-1;p.draw(canvas,720,748);
   assertTrue(p.neo.lines.contains("LOCATION UNAVAILABLE"));
   p.p.edit().putLong("fix",now).putString("provider","NET").commit();
   assertFalse(NeoPanel.usableFix(p));
   p.p.edit().putString("provider","FUSED").commit();
   assertTrue(NeoPanel.usableFix(p));
   e.lat=Double.NaN;assertTrue(Double.isNaN(p.neo.distance(p,e,now)));
   Shadows.shadowOf(app).denyPermissions(fine);
   assertFalse(NeoPanel.usableFix(p));
  }finally{Lang.italian=old;NeoPanel.batch=new NeoStore.Batch();NeoPanel.next=savedNext;}
 }
 @Test public void settingsAndUpdate() throws Exception {
  Main m=Robolectric.buildActivity(Main.class).create().get();
  android.widget.Switch neo=null;
  for(int i=0;i<m.menu.getChildCount();i++){
   android.view.View v=m.menu.getChildAt(i);
   if(v instanceof android.widget.Switch && ((android.widget.Switch)v).getText().toString().startsWith("NEO /"))neo=(android.widget.Switch)v;
  }
  assertNotNull(neo);assertFalse(neo.isChecked());
  neo.performClick();assertTrue(m.panel.p.getBoolean("neo",false));
  m.panel.p.edit().putInt("channel",17).putInt("theme",2).commit();
  neo.performClick();
  assertFalse(m.panel.p.getBoolean("neo",true));
  assertEquals(0,m.panel.p.getInt("channel",-1));
  assertEquals(2,m.panel.p.getInt("theme",-1));
  java.lang.reflect.Field installed=Updates.class.getDeclaredField("installed");
  installed.setAccessible(true);
  int previous=installed.getInt(null);
  try{
   installed.setInt(null,34);
   m.panel.p.edit().putInt(Updates.CODE,35).putString(Updates.VERSION,"6.10.1").commit();
   m.versionLabel();assertEquals("6.10.1",Updates.available(m));
   assertTrue(m.versionButton.getText().toString().contains("6.10.1"));
   installed.setInt(null,35);assertEquals("",Updates.available(m));
  }finally{installed.setInt(null,previous);}
 }
 @Test public void launcherDrawer(){
  Home home=Robolectric.buildActivity(Home.class).create().get();
  home.open();
  assertNotNull(home.drawer);
  android.widget.ListView list=(android.widget.ListView)home.drawer.getChildAt(1);
  android.widget.ListAdapter rows=list.getAdapter();
  assertTrue(((android.widget.TextView)rows.getView(0,null,list)).getText().toString().contains("FAVORITES"));
  assertTrue(((android.widget.TextView)rows.getView(5,null,list)).getText().toString().contains("OTHER APPS"));
  int before=home.orderMode();
  ((android.view.ViewGroup)home.drawer.getChildAt(0)).getChildAt(2).performClick();
  assertEquals(AppOrder.next(before),home.orderMode());
  home.close();assertNull(home.drawer);
 }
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
