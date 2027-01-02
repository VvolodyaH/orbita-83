package it.orbita.terminal;

import java.util.function.IntPredicate;

final class Channels {
 private static final int[] ORDER={0,14,15,16,17,18,19,20,21,1,2,3,4,5,6,7,8,9,10,11,12,13};

 static int direction(float x,int width){return x<width/2f?-1:1;}

 static int step(int current,int direction,IntPredicate enabled){
  int i=0;
  while(i<ORDER.length&&ORDER[i]!=current)i++;
  if(i==ORDER.length)return 0;
  for(int n=0;n<ORDER.length;n++){
   i=(i+direction+ORDER.length)%ORDER.length;
   if(enabled.test(ORDER[i]))return ORDER[i];
  }
  return current;
 }
}
