package it.orbita.terminal;
import android.net.*;
import android.os.SystemClock;
import android.system.*;
import static android.system.OsConstants.*;
import android.util.Log;
import java.io.FileDescriptor;
import java.net.*;
import java.util.*;

final class Presence {
 static final String TAG="OrbitaPresence";
 static void start(Lan.Cycle cycle, LinkProperties lp){
  if(lp==null)return;
  for(LinkAddress link:lp.getLinkAddresses()){
   InetAddress self=link.getAddress();
   int bits=link.getPrefixLength();
   if(!(self instanceof Inet4Address)||!self.isSiteLocalAddress()||bits<24||bits>30)continue;
   Presence p=new Presence(cycle,self,bits);
   new Thread(p::listen,"Orbita-WiFi").start();
   p.check();
   return;
  }
 }
 final Lan.Cycle cycle;
 final InetAddress self;
 final int mask;
 volatile boolean stopped;
 Presence(Lan.Cycle c,InetAddress ip,int bits){cycle=c;self=ip;mask=(1<<(32-bits))-1;}
 void check(){
  Lan lan=Lan.instance;
  if(lan.active!=cycle){stopped=true;return;}
  if(!stopped)lan.main.postDelayed(this::check,300);
 }
 void listen(){
  FileDescriptor socket=null;
  try{
   socket=Os.socket(AF_INET,SOCK_DGRAM,IPPROTO_ICMP);
   cycle.net.bindSocket(socket);
   Os.bind(socket,self,0);
   Os.setsockoptTimeval(socket,SOL_SOCKET,SO_RCVTIMEO,StructTimeval.fromMillis(180));
   byte[] addr=self.getAddress();
   int base=(addr[3]&255)&~mask;
   Set<InetAddress> pending=new LinkedHashSet<>();
   for(int i=1;i<mask;i++){
    addr[3]=(byte)(base+i);
    InetAddress dst=InetAddress.getByAddress(addr);
    if(!dst.equals(self))pending.add(dst);
   }
   byte[] echo={8,0,0,0,0,0,0,1,79,82,66,0};
   byte[] reply=new byte[64];
   long deadline=SystemClock.elapsedRealtime()+10500;
   for(int pass=0;pass<2&&!pending.isEmpty()&&!stopped;pass++){
    echo[7]=(byte)(pass+1);
    for(InetAddress dst:pending){
     if(stopped||SystemClock.elapsedRealtime()>deadline)return;
     try{Os.sendto(socket,echo,0,echo.length,0,dst,0);}catch(ErrnoException ignored){}
     Thread.sleep(8);
    }
    long until=Math.min(deadline,SystemClock.elapsedRealtime()+1300);
    while(!stopped&&SystemClock.elapsedRealtime()<until){
     InetSocketAddress src=new InetSocketAddress(0);
     try{
      int count=Os.recvfrom(socket,reply,0,reply.length,0,src);
      if(count!=echo.length||reply[0]!=0||reply[1]!=0||reply[8]!=79||reply[9]!=82||reply[10]!=66||!pending.remove(src.getAddress()))continue;
      String ip=src.getAddress().getHostAddress();
      Lan.instance.main.post(()->{if(Lan.instance.active==cycle)cycle.devices.add(ip,"",0);});
     }catch(ErrnoException e){if(e.errno!=EAGAIN&&e.errno!=EINTR)throw e;}
    }
   }
  }catch(Exception e){Log.w(TAG,e.getClass().getSimpleName()+" "+(e instanceof ErrnoException?((ErrnoException)e).errno:""));}
  finally{
   stopped=true;
   if(socket!=null)try{Os.close(socket);}catch(Exception ignored){}
   Lan.instance.main.postDelayed(()->{if(Log.isLoggable(TAG,Log.DEBUG))Log.d(TAG,"hosts "+Lan.instance.hosts);},9000);
  }
 }
}
