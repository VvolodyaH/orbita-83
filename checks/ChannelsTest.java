package it.orbita.terminal;
import java.util.function.IntPredicate;

class ChannelsTest {
 public static void main(String[] args){
  assert Channels.direction(499.9f,1000)==-1;
  assert Channels.direction(500,1000)==1;
  assert Channels.direction(500,1001)==-1;
  int[] order={0,14,15,16,17,18,19,20,21,1,2,3,4,5,6,7,8,9,10,11,12,13};
  for(int mask=0;mask<(1<<16);mask++){
   final int flags=mask;
   IntPredicate enabled=id->id<6||(flags&(1<<(id-6)))!=0;
   int prior=0;
   for(int i=1;i<=order.length;i++){
    int current=order[i%order.length];
    if(!enabled.test(current))continue;
    assert Channels.step(prior,1,enabled)==current;
    assert Channels.step(current,-1,enabled)==prior;
    prior=current;
   }
  }
  System.out.println("ChannelsTest OK");
 }
}
