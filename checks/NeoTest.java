package it.orbita.terminal;

import java.nio.file.*;
import java.util.*;
import static it.orbita.terminal.Neo.*;
import static java.nio.charset.StandardCharsets.UTF_8;

class NeoTest {
 static String read(Path dir,String file)throws Exception{return new String(Files.readAllBytes(dir.resolve(file)),UTF_8);}
 public static void main(String[] args)throws Exception{
  long now=date("2026-12-27 15:18:00");
  assert utc(2457754.5+69.184/86400)==date("2017-01-01 00:00:00");
  assert Math.abs(Math.toDegrees(gmst(date("2000-01-01 12:00:00")))-280.46061837)<1e-6;
  assert NeoPanel.clock(-3661000).equals("T+01:01:01");
  assert NeoPanel.clock(90061000).equals("T-25:01:01");
  Event possible=new Event();possible.type=SCOUT;possible.time=now+H;possible.updated=now;possible.hits=9;
  assert possible.inbound(now)&&!possible.inbound(now+H);
  possible.time=now+2*H;assert !possible.inbound(now+H)&&!possible.inbound(now-1);
  Path dir=Files.createTempDirectory("neo");
  int[] calls={0};
  NeoStore.Fetch fetch=url->{calls[0]++;return calls[0]==1?"valid":"bad";};
  NeoStore.Reader<String> parser=(s,t)->{check(s.equals("valid"));return s;};
  for(long time:new long[]{now,now,now+H,now+12*H,now+12*H+1}){
   NeoStore cache=new NeoStore(dir.toFile(),fetch,()->true);
   assert cache.load(CAD,"cad",time,parser).equals("valid");
  }
  assert calls[0]==2;
  NeoStore offline=new NeoStore(dir.toFile(),fetch,()->false);
  assert offline.load(CAD,"cad",now+24*H,parser).equals("valid");
  assert offline.load(CAD,"changed",now+24*H,parser)==null&&calls[0]==2;
  try{parse(CAD,"{}",now);throw new AssertionError();}catch(Exception expected){}
  NeoStore.Batch b=new NeoStore.Batch();
  b.close=Arrays.asList(new Event(),new Event());b.risk=b.hazard=Arrays.asList(new Event());b.history=Arrays.asList(new Event());
  b.risk.get(0).id="risk";b.inbound=possible;
  NeoPanel panel=new NeoPanel();
  assert panel.select(b,now)==possible;
  assert panel.select(b,now+H)==b.close.get(0);
  assert panel.select(b,now+H)==b.risk.get(0);
  assert panel.select(b,now+H)==b.history.get(0);
  assert panel.select(b,now+H)==b.close.get(1);
  System.out.println("NeoTest UTC, rotation, stale, restart, backoff, disabled and offline OK");
  if(args.length==0)return;
  Path data=Paths.get(args[0]);
  for(int type=0;type<4;type++){
   List<Event> rows=parse(type,read(data,SOURCE[type].toLowerCase(Locale.US)),now);
   System.out.println(SOURCE[type]+" "+rows.size());
   if(type==HISTORY)assert rows.get(0).lat==-41.8&&rows.get(0).lon==-173.1;
   if(type==SCOUT)for(Event s:rows)if(s.id.equals("A11LnXU"))assert candidate(s,read(data,"sample"),now)==null;
   if(type==CAD)for(Event e:rows)if(e.id.equals("2026 YP")){
    Track a=new Track(read(data,"horizons"),e);double[] xyz=new double[3];
    assert !a.at(a.t[0]-1,xyz)&&!a.at(a.t[a.t.length-1]+1,xyz);
    double best=Double.MAX_VALUE;long near=0;
    for(long t=a.t[0];t<=a.t[a.t.length-1];t+=1000){
     assert a.at(t,xyz);
     if(norm(xyz)<best){best=norm(xyz);near=t;}
    }
    System.out.println("CAD "+e.min+" km vs Horizons "+best+" km, dt "+(near-e.time)+" ms");
    assert Math.abs(best-e.min)<1&&Math.abs(near-e.time)<2000;
   }
  }
 }
}
