package it.orbita.terminal;

final class PowerPolicy {
 static final int LIGHT=1, COMPASS=2, LOG=4;
 static boolean sleeping(boolean deep,boolean interactive){return deep&&!interactive;}
 static int sensors(boolean compact,boolean adaptive,boolean heading,int row){
  // Warm up during the command preceding the SYSLOG measurement.
  return (adaptive||!compact?LIGHT:0)|(!compact&&heading?COMPASS:0)
    |(!compact&&(row==13||row==14)?LOG:0);
 }
 static int frame(int page,boolean eco,boolean transition,boolean scrolling){
  if(eco)return 125;
  if(transition||page<=2||page==8||page==15||page==17||page==18||page==19||page==20)return 42;
  if(scrolling)return 63;
  if(page==3||page==4||page==5||page==7||page==16)return 83;
  return 125;
 }
 static boolean fresh(long now,long stamp,long ttl){
  return stamp>0&&now>=stamp&&now-stamp<ttl;
 }
}
