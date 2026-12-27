package it.orbita.terminal;
import java.io.*;
import java.util.*;
import java.nio.charset.StandardCharsets;

class NearbyTest {
 static byte[] ip={10,0,0,9};
 static byte[] nb(String name,int op){
  byte[] packet=new byte[50];packet[2]=(byte)(op<<3);packet[5]=1;packet[12]=32;
  byte[] raw=String.format(Locale.US,"%-15s",name).getBytes(StandardCharsets.US_ASCII);
  for(int n=0;n<16;n++){int c=n<15?raw[n]:0;packet[13+n*2]=(byte)(65+(c>>4));packet[14+n*2]=(byte)(65+(c&15));}
  packet[47]=32;packet[49]=1;
  return packet;
 }
 static byte[] dns(String reverse)throws IOException{
  ByteArrayOutputStream buf=new ByteArrayOutputStream();DataOutputStream d=new DataOutputStream(buf);
  d.writeShort(12);d.writeShort(0x8180);d.writeShort(1);d.writeShort(1);d.writeInt(0);
  for(String p:reverse.split("[.]")){d.writeByte(p.length());d.writeBytes(p);}
  d.writeByte(0);d.writeShort(12);d.writeShort(1);d.writeShort(0xc00c);d.writeShort(12);d.writeShort(1);
  d.writeInt(120);d.writeShort(14);d.writeByte(6);d.writeBytes("Tablet");d.writeByte(5);d.writeBytes("local");d.writeByte(0);
  return buf.toByteArray();
 }
 public static void main(String[] args)throws Exception{
  String q=Bonjour.reverseName(ip);assert q.equals("9.0.0.10.in-addr.arpa");
  byte[] p=dns(q);
  assert "Tablet".equals(Bonjour.ptr(p,q));
  assert Bonjour.ptr(p,"1.0.0.10.in-addr.arpa")==null;
  for(int j=0;j<p.length;j++)assert Bonjour.ptr(Arrays.copyOf(p,j),q)==null;
  assert "DESKTOP".equals(Announcements.netbios(nb("DESKTOP",5)));
  assert Announcements.netbios(nb("OTHER",0))==null;
  assert Announcements.netbios(new byte[8])==null;
  assert "Computer".equals(Announcements.identify(3702,"/discovery/ProbeMatches pub:Computer".getBytes(),ip));
  assert Announcements.identify(3702,"/discovery/Bye".getBytes(),ip)==null;
  assert "UPnP".equals(Announcements.identify(1900,"NOTIFY * HTTP/1.1\r\nNTS: ssdp:alive".getBytes(),ip));
  assert Announcements.identify(1900,"NOTIFY * HTTP/1.1\r\nNTS: ssdp:byebye".getBytes(),ip)==null;
  Devices d=new Devices();
  d.add("10.0.0.9","Bonjour",1);d.add("10.0.0.9","Tablet",5);d.add("10.0.0.9","Studio",7);
  d.add("10.0.0.9","DEVICE",0);assert d.names.size()==1&&"Studio".equals(d.names.get("10.0.0.9"));
  Random r=new Random(987);
  for(int n=0;n<3000;n++){
   byte[] malformed=new byte[r.nextInt(512)];r.nextBytes(malformed);
   Bonjour.ptr(malformed,q);Announcements.netbios(malformed);Bonjour.advertised(malformed,ip);
  }
  System.out.println("NearbyTest OK");
 }
}
