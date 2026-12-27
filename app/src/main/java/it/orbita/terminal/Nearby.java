package it.orbita.terminal;

import android.net.*;
import android.os.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import java.nio.charset.StandardCharsets;

// Scoped to the active Wi-Fi interface and a single 14-second window.
final class Nearby {
 interface Receiver { void host(String ip,String label,int rank); }
 final Network network;
 final LinkProperties link;
 final Receiver result;
 final Set<String> asked=new HashSet<>();
 final CancellationSignal cancel=new CancellationSignal();
 final ExecutorService pool=Executors.newFixedThreadPool(6);
 Nearby(Network n,LinkProperties l,Receiver r){network=n;link=l;result=r;}
 void close(){cancel.cancel();pool.shutdownNow();}
 void start(){
  if(link==null||link.getInterfaceName()==null)return;
  listen("224.0.0.251",5353);
  listen("239.255.255.250",1900);
  listen("239.255.255.250",3702);
  listen(null,137);
  pool.execute(this::wsDiscovery);
 }
 boolean local(InetAddress sender){
  if(!(sender instanceof Inet4Address)||!LocalDiscovery.onLink(link,sender))return false;
  for(LinkAddress a:link.getLinkAddresses())if(sender.equals(a.getAddress()))return false;
  return true;
 }
 void listen(String group,int port){
  pool.execute(()->{
   try(MulticastSocket socket=new MulticastSocket(null)){
    NetworkInterface nic=NetworkInterface.getByName(link.getInterfaceName());if(nic==null)return;
    socket.setReuseAddress(true);network.bindSocket(socket);
    socket.bind(new InetSocketAddress(port));socket.setSoTimeout(350);
    if(group!=null)socket.joinGroup(new InetSocketAddress(group,port),nic);
    receive(socket,port,13000,null);
   }catch(Exception unavailable){/* Some Android builds reserve the multicast or broadcast port. */}
  });
 }
 void receive(DatagramSocket socket,int port,int duration,String id)throws Exception{
  long until=SystemClock.elapsedRealtime()+duration;
  byte[] buf=new byte[4096];Set<String> seen=new HashSet<>();
  for(int j=0;j<384&&!cancel.isCanceled()&&SystemClock.elapsedRealtime()<until;j++){
   DatagramPacket packet=new DatagramPacket(buf,buf.length);
   try{socket.receive(packet);}catch(SocketTimeoutException timeout){continue;}
   InetAddress sender=packet.getAddress();
   if(!local(sender)||packet.getLength()==buf.length)continue;
   byte[] content=Arrays.copyOf(buf,packet.getLength());
   if(id!=null&&!new String(content,StandardCharsets.UTF_8).contains(id))continue;
   String label=Announcements.identify(port,content,sender.getAddress());
   String ip=sender.getHostAddress();
   if(label!=null&&seen.size()<128&&seen.add(ip+"|"+label))
    result.host(ip,label,Announcements.generic(label)?1:4);
  }
 }
 void wsDiscovery(){
  // Standard WS-Discovery multicast for local printers and Windows devices.
  String id="urn:uuid:"+UUID.randomUUID();
  String ns="http://schemas.xmlsoap.org/ws/2005/04/discovery";
  String xml="<s:Envelope xmlns:s=\"http://www.w3.org/2003/05/soap-envelope\" xmlns:a=\"http://schemas.xmlsoap.org/ws/2004/08/addressing\" xmlns:d=\""+ns+"\"><s:Header><a:Action>"+ns+"/Probe</a:Action><a:MessageID>"+id+"</a:MessageID><a:To>urn:schemas-xmlsoap-org:ws:2005:04:discovery</a:To></s:Header><s:Body><d:Probe/></s:Body></s:Envelope>";
  try(MulticastSocket socket=new MulticastSocket(0)){
   network.bindSocket(socket);socket.setTimeToLive(1);socket.setSoTimeout(350);
   byte[] bytes=xml.getBytes(StandardCharsets.UTF_8);
   if(cancel.isCanceled())return;
   socket.send(new DatagramPacket(bytes,bytes.length,InetAddress.getByName("239.255.255.250"),3702));
   receive(socket,3702,3800,id);
  }catch(Exception unavailable){}
 }
 // Recheck only previously observed peers. No address range or service ports are scanned.
 void confirm(Map<String,String> previous,Map<String,String> current){
  if(link==null||link.getInterfaceName()==null)return;
  List<String> missing=new ArrayList<>(previous.keySet());missing.removeAll(current.keySet());
  pool.execute(()->{
   try{
    NetworkInterface nic=NetworkInterface.getByName(link.getInterfaceName());if(nic==null)return;
    long deadline=SystemClock.elapsedRealtime()+4100;
    for(String ip:missing){
     if(cancel.isCanceled()||SystemClock.elapsedRealtime()>=deadline)break;
     if(!ip.matches("[0-9]{1,3}([.][0-9]{1,3}){3}"))continue;
     try{
      InetAddress a=InetAddress.getByName(ip);
      if(local(a)&&a.isSiteLocalAddress()&&a.isReachable(nic,1,400))result.host(ip,"DEVICE",0);
     }catch(Exception ignored){}
    }
   }catch(Exception ignored){}
  });
 }
 void names(Collection<String> ips){
  if(link==null||Build.VERSION.SDK_INT<29||link.isPrivateDnsActive()||link.getDnsServers().isEmpty())return;
  for(InetAddress dns:link.getDnsServers())if(!dns.isSiteLocalAddress()||!LocalDiscovery.onLink(link,dns))return;
  for(String ip:ips){
   if(asked.size()>=32||!ip.matches("[0-9]{1,3}([.][0-9]{1,3}){3}")||!asked.add(ip))continue;
   try{
    InetAddress a=InetAddress.getByName(ip);
    if(local(a)&&a.isSiteLocalAddress())Ptr.lookup(this,ip,Bonjour.reverseName(a.getAddress()));
   }catch(Exception ignored){}
  }
 }
 @android.annotation.TargetApi(29)
 static class Ptr {
  static void lookup(Nearby job,String ip,String q){
   DnsResolver.getInstance().rawQuery(job.network,q,1,12,DnsResolver.FLAG_NO_RETRY,
    Runnable::run,job.cancel,new DnsResolver.Callback<byte[]>(){
     public void onAnswer(byte[] bytes,int rcode){
      if(rcode!=0||job.cancel.isCanceled())return;
      String name=Bonjour.ptr(bytes,q);if(name!=null)job.result.host(ip,name,5);
     }
     public void onError(DnsResolver.DnsException error){}
    });
  }
 }
}
