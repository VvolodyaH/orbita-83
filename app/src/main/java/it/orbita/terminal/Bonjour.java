package it.orbita.terminal;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

// DNS-SD service type enumeration. Accept replies from local senders only.
// A service announcement identifies its sender, not all addresses in its records.
final class Bonjour {
 private static final String TYPES="_services._dns-sd._udp.local";
 static byte[] question() throws IOException {
  ByteArrayOutputStream buf=new ByteArrayOutputStream();
  DataOutputStream d=new DataOutputStream(buf);
  d.writeShort(0);d.writeShort(0);d.writeShort(1);d.writeShort(0);d.writeShort(0);d.writeShort(0);
  for(String l:TYPES.split("[.]")){d.writeByte(l.length());d.writeBytes(l);}
  d.writeByte(0);d.writeShort(12);d.writeShort(1);
  return buf.toByteArray();
 }
 static String reverseName(byte[] ip){
  if(ip.length!=4)return "";
  return (ip[3]&255)+"."+(ip[2]&255)+"."+(ip[1]&255)+"."+(ip[0]&255)+".in-addr.arpa";
 }
 static String ptr(byte[] data,String owner){
  if(data.length<12||data.length>8192)return null;
  try{return new Bonjour(data).ptrRecord(owner);}catch(IOException invalid){return null;}
 }
 private String ptrRecord(String expected)throws IOException{
  word();if((word()&0xfa0f)!=0x8000||word()!=1)return null;
  int an=word();word();word();
  if(an>32||!expected.equalsIgnoreCase(name())||word()!=12||word()!=1)return null;
  for(int i=0;i<an;i++){
   String owner=name();int type=word(),family=word();word();word();
   int len=word(),end=pos+len;if(end>b.length)return null;
   if(type==12&&family==1&&expected.equalsIgnoreCase(owner)){
    String target=name();if(pos!=end)return null;
    String label=target.split("[.]",2)[0];
    if(label.matches("[a-zA-Z0-9][a-zA-Z0-9_-]{0,62}"))return label;
   }
   pos=end;
  }
  return null;
 }
 private final byte[] b;
 private int pos;
 private Bonjour(byte[] data){b=data;}
 private int word()throws IOException{
  if(pos+2>b.length)throw new EOFException();
  int v=((b[pos]&255)<<8)|(b[pos+1]&255);pos+=2;return v;
 }
 private String name()throws IOException{
  StringBuilder s=new StringBuilder();
  int p=pos,after=-1;
  for(int n=0;n<64&&p<b.length;n++){
   int len=b[p++]&255;
   if(len==0){pos=after<0?p:after;return s.toString();}
   if((len&192)==192){
    if(p>=b.length)throw new EOFException();
    int next=((len&63)<<8)|(b[p]&255);
    if(next<12||next>=p-1)throw new IOException();
    if(after<0)after=p+1;
    p=next;continue;
   }
   if(len>63||p+len>b.length||s.length()+len>255)throw new IOException();
   if(s.length()>0)s.append('.');
   s.append(new String(b,p,len,StandardCharsets.UTF_8));p+=len;
  }
  throw new IOException();
 }
 static String advertised(byte[] data,byte[] sender){
  if(data.length<12||sender.length!=4)return null;
  try{return new Bonjour(data).read(sender);}catch(IOException invalid){return null;}
 }
 private String read(byte[] sender)throws IOException{
  word();if((word()&0xf80f)!=0x8000)return null;
  int q=word(),an=word(),ns=word(),ar=word();
  if(q>32||an==0||an+ns+ar>128)return null;
  for(int i=0;i<q;i++){name();word();word();}
  String display=null;
  for(int i=0;i<an+ns+ar;i++){
   String owner=name();int type=word(),family=word()&0x7fff;
   int ttl=word()|word(),len=word(),end=pos+len;
   if(end>b.length)throw new EOFException();
   if(family==1&&ttl!=0){
    if(type==12&&i<an&&TYPES.equalsIgnoreCase(owner)){
     String service=name().toLowerCase(Locale.ROOT);
     if(pos!=end)throw new IOException();
     if(service.matches("_[a-z0-9-]{1,63}[.]_(tcp|udp)[.]local")&&display==null)display="Bonjour";
    }
    if(type==1&&len==4&&owner.toLowerCase(Locale.ROOT).endsWith(".local")&&
       Arrays.equals(sender,Arrays.copyOfRange(b,pos,end))){
     String host=Devices.clean(owner.substring(0,owner.length()-6));
     if(!host.isEmpty())display=host;
    }
   }
   pos=end;
  }
  return display;
 }
}
