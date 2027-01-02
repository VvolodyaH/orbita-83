package it.orbita.terminal;
import static it.orbita.terminal.PowerPolicy.*;
import java.io.*;
import java.nio.file.*;
class PowerTest {
 public static void main(String[] args)throws Exception{
  assert sleeping(true,false)&&!sleeping(false,false)&&!sleeping(true,true);
  for(int row=0;row<18;row++){
   assert sensors(true,false,true,row)==0;
   assert sensors(true,true,true,row)==LIGHT;
   assert sensors(false,false,false,row)==(LIGHT|((row==13||row==14)?LOG:0));
   assert (sensors(false,true,true,row)&COMPASS)!=0;
  }
  for(int p=0;p<21;p++){
   assert frame(p,true,true,true)==125;
   assert frame(p,false,true,false)==42;
   assert frame(p,false,false,true)<=63;
  }
  assert frame(6,false,false,false)==125;
  assert frame(7,false,false,false)==83;
  assert frame(0,false,false,false)==42;
  for(String key:new String[]{"calendar","aqi","quote","mkt","gps"})assert !FeedCache.allowed(key);
  File dir=Files.createTempDirectory("orbita").toFile();
  FeedCache c=new FeedCache(dir,"ansa",600000);
  c.save("test è",1000);
  assert new FeedCache(dir,"ansa",600000).read(600999).equals("test è");
  assert c.read(601000)==null&&c.read(999)==null;
  Files.write(c.file.toPath(),new byte[]{0,1});
  assert c.read(1001)==null;
  c.file.delete();dir.delete();
  System.out.println("PowerTest OK");
 }
}
