package it.orbita.terminal;
import java.io.*;
import java.util.zip.*;

// Public, non-personalized responses only. Each feed has one bounded entry.
final class FeedCache {
 static boolean allowed(String key){
  switch(key){
   case "ansa":case "world":case "tech":case "eco":case "nasa":case "science":
   case "gdacs":case "politics":case "lazio":case "movies":case "steam":
   case "wiki":case "hn":case "hug":case "arxiv":case "cve2":case "eurostat":
   case "spark":case "launch":case "euro":return true;
   default:return false;
  }
 }
 final File file;
 final long ttl;
 long stamp;
 FeedCache(File dir,String key,long ttl){
  if(!allowed(key))throw new IllegalArgumentException();
  file=new File(dir,"feed-v1-"+key+".gz");this.ttl=ttl;
 }
 String read(long now){
  try(DataInputStream in=new DataInputStream(new GZIPInputStream(new FileInputStream(file)))){
   long at=in.readLong();int n=in.readInt();
   if(!PowerPolicy.fresh(now,at,ttl)||n<=0||n>1600000)return null;
   byte[] bytes=new byte[n];in.readFully(bytes);
   if(in.read()!=-1)return null;
   stamp=at;return new String(bytes,java.nio.charset.StandardCharsets.UTF_8);
  }catch(IOException ignored){return null;}
 }
 void save(String value,long at){
  byte[] bytes=value.getBytes(java.nio.charset.StandardCharsets.UTF_8);
  if(bytes.length==0||bytes.length>1600000)return;
  File temp=null;
  try{
   temp=File.createTempFile("feed-", ".tmp",file.getParentFile());
   try(DataOutputStream out=new DataOutputStream(new GZIPOutputStream(new FileOutputStream(temp)))){
    out.writeLong(at);out.writeInt(bytes.length);out.write(bytes);
   }
   temp.renameTo(file);
  }catch(IOException ignored){}finally{if(temp!=null)temp.delete();}
 }
}
