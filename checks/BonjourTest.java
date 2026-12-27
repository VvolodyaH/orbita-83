package it.orbita.terminal;
import java.io.*;
import java.util.*;
class BonjourTest {
 static byte[] answer(int ttl,boolean host)throws Exception{
  byte[] query=Bonjour.question();
  query[2]=(byte)132;query[7]=1;query[11]=(byte)(host?1:0);
  ByteArrayOutputStream buf=new ByteArrayOutputStream();
  DataOutputStream d=new DataOutputStream(buf);
  d.write(query);
  d.writeShort(0xc00c);d.writeShort(12);d.writeShort(1);d.writeInt(ttl);
  d.writeShort(12);d.writeByte(4);d.writeBytes("_ipp");d.writeByte(4);d.writeBytes("_tcp");d.writeShort(0xc023);
  if(host){
   d.writeByte(6);d.writeBytes("Office");d.writeShort(0xc023);
   d.writeShort(1);d.writeShort(0x8001);d.writeInt(ttl);d.writeShort(4);
   d.write(new byte[]{10,0,0,7});
  }
  return buf.toByteArray();
 }
 public static void main(String[] args)throws Exception{
  byte[] sender={10,0,0,7};
  assert Bonjour.advertised(Bonjour.question(),sender)==null;
  byte[] valid=answer(100,true);
  assert "Office".equals(Bonjour.advertised(valid,sender));
  assert "Bonjour".equals(Bonjour.advertised(valid,new byte[]{10,0,0,2}));
  assert "Bonjour".equals(Bonjour.advertised(answer(100,false),sender));
  assert Bonjour.advertised(answer(0,true),sender)==null;
  for(int n=0;n<valid.length;n++)assert Bonjour.advertised(Arrays.copyOf(valid,n),sender)==null;
  valid[12]=(byte)192;valid[13]=12;assert Bonjour.advertised(valid,sender)==null;
  System.out.println("BonjourTest OK");
 }
}
