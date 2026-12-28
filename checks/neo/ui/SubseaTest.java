package it.orbita.terminal;
import it.orbita.terminal.Subsea.Point;

import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import android.graphics.*;
import java.nio.file.*;
import java.util.*;
import static org.junit.Assert.*;
import static it.orbita.terminal.Subsea.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35,application=android.app.Application.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SubseaTest {
 @Test public void entry(){
  Main m=Robolectric.buildActivity(Main.class).create().get();
  android.widget.Switch s=null;
  for(int i=0;i<m.menu.getChildCount();i++){
   android.view.View v=m.menu.getChildAt(i);
   if(v instanceof android.widget.Switch&&((android.widget.Switch)v).getText().toString().startsWith("SUBSEA /"))s=(android.widget.Switch)v;
  }
  assertNotNull(s);assertFalse(s.isChecked());s.performClick();
  Home home=Robolectric.buildActivity(Home.class).create().get();
  Panel p=home.wall.panel;
  p.p.edit().putBoolean("neo",false).putBoolean("cell60",false).putBoolean("hf60",false).commit();
  p.page=14;home.wall.performClick();assertEquals(18,p.page);
  Orbit orbit=Robolectric.buildService(Orbit.class).create().get();
  Orbit.Live live=(Orbit.Live)orbit.onCreateEngine();
  live.panel.page=0;live.panel.tap();assertEquals(18,live.panel.page);
  p.p.edit().putBoolean("neo",true).putInt("channel",18).commit();
  p.page=17;assertEquals(18,p.nextPage());
  s.performClick();assertEquals(0,p.p.getInt("channel",-1));assertEquals(1,p.nextPage());
 }
 @Test public void geometryAndCache()throws Exception{
  Point a=new Point(179,0),b=new Point(-179,0);
  assertEquals(222.39,a.km(b),.01);assertEquals(90,a.bearing(b),.01);
  List<Point> arc=new ArrayList<>();arc.add(a);append(arc,b);
  assertEquals(180,Math.abs(arc.get(1).lon),.01);
  SubseaPanel p=new SubseaPanel();p.ct=p.cs=1;p.r=100;
  android.graphics.Path path=new android.graphics.Path();
  p.trace(path,new Point[]{a,b});assertTrue(path.isEmpty());
  p.trace(path,new Point[]{new Point(80,0),new Point(100,0)});assertFalse(path.isEmpty());
  assertNull(classify("possible cable damage"));assertNull(classify("funds cable repair capacity"));
  assertEquals("UNDER REPAIR",classify("link under repair"));
  assertEquals("RESTORED",classify("link restored"));
  java.io.File dir=Files.createTempDirectory("subsea").toFile();
  int[] calls={0};
  NeoStore.Fetch f=k->{calls[0]++;return calls[0]==1?"ok":"bad";};
  NeoStore.Reader<String> reader=(v,t)->{if(!v.equals("ok"))throw new java.io.IOException();return v;};
  for(long t:new long[]{1,2,H+2,H+3})
   assertEquals("ok",new NeoStore(dir,f,()->true).load(0,"rss",t,H,reader));
  assertEquals(2,calls[0]);
  assertNull(new NeoStore(dir,f,()->false).load(1,"ioda",1,H,reader));assertEquals(2,calls[0]);
 }
 @Test public void render()throws Exception{
  android.app.Application app=RuntimeEnvironment.getApplication();
  Shadows.shadowOf(app).grantPermissions(android.Manifest.permission.ACCESS_FINE_LOCATION);
  Panel p=new Panel(app);
  long now=System.currentTimeMillis();
  p.p.edit().putBoolean("subsea",true).putInt("channel",18).putBoolean("gps",true).putString("provider","GPS")
   .putLong("fix",now).putInt("accuracy",10).putFloat("lat",44.5f).putFloat("lon",11.34f).commit();
  Subsea m=SubseaPanel.map=new Subsea(app.getAssets().open("subsea.bin"));
  assertEquals(521,m.cables.size());assertEquals(1413,m.sites.size());assertEquals(65,m.planned);
  assertTrue(m.cables.stream().anyMatch(c->c.branches.size()>1));
  assertEquals("Italy",m.nearest(new Point(12.5,41.9)).country);
  SubseaPanel.next=Long.MAX_VALUE;
  String data=System.getProperty("subdata");
  if(data!=null){
   String raw=new String(Files.readAllBytes(Paths.get(data,"latest-events.json")));
   long captured=new org.json.JSONObject(raw).getJSONObject("requestParameters").getLong("until")*1000;
   SubseaPanel.events=m.events(raw,captured);
   signal(new String(Files.readAllBytes(Paths.get(data,"latest-signal.json"))),SubseaPanel.events.get(0));
   SubseaPanel.reports=m.incidents(new String(Files.readAllBytes(Paths.get(data,"fault-feed.xml"))),Files.getLastModifiedTime(Paths.get(data,"fault-feed.xml")).toMillis());
   assertFalse(SubseaPanel.reports.isEmpty());
  }
  assertTrue(m.incidents("<rss><channel><item><title>Possible cable damage</title><pubDate>Wed, 09 Dec 2026 21:00:00 +0000</pubDate></item></channel></rss>",now).isEmpty());
  try{m.events("{}",now);fail();}catch(Exception expected){}
  java.nio.file.Path dir=Files.createDirectories(Paths.get(System.getProperty("screens")));
  for(int[] wh:new int[][]{{720,748},{1080,2400},{2000,1200}}){
   Bitmap bm=Bitmap.createBitmap(wh[0],wh[1],Bitmap.Config.ARGB_8888);
   Canvas canvas=new Canvas(bm);
   android.os.SystemClock.sleep(60000);
   p.last=android.os.SystemClock.elapsedRealtime();p.channel=p.page=18;
   p.subsea.cursor=0;p.subsea.mode=-1;
   long begin=System.nanoTime();
   for(int i=0;i<5;i++){
    p.start=p.last;p.draw(canvas,wh[0],wh[1]);p.start-=3400;
    for(int j=0;j<6;j++){p.start-=40;p.draw(canvas,wh[0],wh[1]);}
    assertEquals(i,p.subsea.mode);assertEquals(18,p.page);
    if(wh[0]==720){
     try(java.io.OutputStream out=Files.newOutputStream(dir.resolve("subsea-"+i+".png"))){
      Bitmap.createBitmap(bm,16,166,688,574).compress(Bitmap.CompressFormat.PNG,100,out);
     }
    }
    p.subsea.start=-12;
   }
   System.out.println("SUBSEA "+wh[0]+" bytes "+bm.getAllocationByteCount()+" ms/frame incl capture "+(System.nanoTime()-begin)/35000000.0);
   p.start=p.last-37000;p.draw(canvas,wh[0],wh[1]);assertEquals(1,p.page);
  }
 }
}
