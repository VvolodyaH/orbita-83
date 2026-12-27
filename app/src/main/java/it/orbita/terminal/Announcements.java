package it.orbita.terminal;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

// Only interpret local device announcements. Never store payloads or names being queried.
final class Announcements {
 static String netbios(byte[] p) {
  // NBNS registration / refresh, workstation or file server name only.
  if(p.length<50||(p[2]&128)!=0||p[4]!=0||p[5]!=1||p[12]!=32||p[45]!=0||
     p[46]!=0||p[47]!=32||p[48]!=0||p[49]!=1)return null;
  int op=(p[2]>>>3)&15;
  if(op!=5&&op!=8&&op!=9&&op!=15)return null;
  byte[] name=new byte[16];
  for(int j=0;j<16;j++){
   int hi=p[13+2*j]-65,lo=p[14+2*j]-65;
   if(hi<0||lo<0||hi>15||lo>15)return null;
   name[j]=(byte)(hi*16+lo);
  }
  if(name[15]!=0&&name[15]!=32)return null;
  String s=new String(name,0,15,StandardCharsets.US_ASCII).trim();
  return s.matches("[A-Za-z0-9][A-Za-z0-9_ .-]{0,14}")?s:null;
 }
 static String identify(int port,byte[] data,byte[] source){
  if(port==137)return netbios(data);
  if(port==5353){
   String host=Bonjour.advertised(data,source);
   if(host!=null)return host;
   if(data.length>16&&data[0]==0&&data[1]==0&&data[2]==0&&data[4]==0&&data[5]>0&&data[12]>0)return "Bonjour";
   return null;
  }
  String msg=new String(data,StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);
  if(port==1900){
   if(msg.startsWith("notify * http/1.1")&&msg.contains("ssdp:alive"))return "UPnP";
   if(msg.startsWith("m-search * http/1.1")&&msg.contains("ssdp:discover"))return "UPnP";
  }
  if(port==3702&&msg.contains("discovery")&&!msg.contains("/bye")&&
     (msg.contains("/hello")||msg.contains("/probe")||msg.contains("/resolve"))){
   return msg.contains(":computer")?"Computer":"WS-Discovery";
  }
  return null;
 }
 static boolean generic(String name){
  return "Bonjour".equals(name)||"UPnP".equals(name)||"Computer".equals(name)||"WS-Discovery".equals(name);
 }
}
