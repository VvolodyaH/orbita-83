package it.orbita.terminal;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.os.Build;
import android.os.SystemClock;
import java.io.*;

/** Each tube receives one unmodified draw of the live module, in its original units. */
final class Crt83 {
 static final String KEY="crt83Shell";
 static boolean enabled(SharedPreferences prefs){return prefs.getBoolean(KEY,false);}
 private final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
 private final Tube[] tubes=new Tube[9];
 private final long boot=SystemClock.elapsedRealtime();
 private final String program;
 private Canvas output;
 private float density;
 private final Shader plate=ramp(-6,21,0xfffff5dc,0xffd6cbb6,0xffc3b598,0xff968870);
 private final Shader rocker=ramp(-1,15,0xffffb56b,0xffe96125,0xff9b3010);
 private static final int[] STRIPES={0xfffacc59,0xfff08d43,0xffc54f35,0xff739e99};
 private static final int[] ORDER={0,4,1,2,3,6,5,7,8};
 Crt83(Context context){
  String source=null;
  if(Build.VERSION.SDK_INT>=33){
   try(BufferedReader in=new BufferedReader(new InputStreamReader(context.getAssets().open("crt83.agsl"),"UTF-8"))){
    StringBuilder s=new StringBuilder();String line;
    while((line=in.readLine())!=null)s.append(line).append('\n');
    source=s.toString();
   }catch(IOException ignored){}
  }
  program=source;
 }
 void scale(float k){density=Math.min(k,3.5f);}
 private static Shader ramp(float y,float end,int... colors){
  return new LinearGradient(0,y,0,end,colors,null,Shader.TileMode.CLAMP);
 }
 private void box(Canvas c,float x,float y,float w,float h,float r,int color){
  brush.setColor(color);c.drawRoundRect(x,y,x+w,y+h,r,r,brush);
 }
 private void grad(Canvas c,float x,float y,float w,float h,float r,Shader shader){
  brush.setShader(shader);box(c,x,y,w,h,r,Color.WHITE);brush.setShader(null);
 }
 private void led(Canvas c,float x,float y){
  box(c,x-3.5f,y-2,7,4,2,0xff39332c);
  box(c,x-5,y-3,10,6,3,0x4595ff41);
  box(c,x-2.5f,y-1.25f,5,2.5f,1,0xffb4ff61);
 }
 void header(Canvas c,float w){
  grad(c,-5,-6,w+10,27,3,plate);
  box(c,1,-1,103,17,1,0xff38352e);
  brush.setTypeface(Typeface.MONOSPACE);brush.setFakeBoldText(true);
  brush.setTextSize(12);brush.setColor(0xffffefd5);c.drawText("ORBITA-83",6,12,brush);
  for(int j=0;j<4;j++)box(c,78+j*6,2,5,11,0,STRIPES[j]);
  box(c,109,-1,w-161,17,2,0xff252920);
  led(c,w-45,7);
  brush.setTextSize(7);brush.setColor(0xff494239);c.drawText("PWR",w-39,10,brush);
  brush.setFakeBoldText(false);
  box(c,w-25,-2,26,19,3,0xff433c35);grad(c,w-23,-1,22,16,2,rocker);
  box(c,w-13,2,2,8,1,0xfffff6d2);
  // Keep the original status marker, update prompt, bar graph and link readout.
  c.save();c.translate(112,2);c.scale((w-167)/(w-90),1);c.translate(-90,0);
 }
 private static final class Tube {
  final float w,h,x,y,W,H,outer,side;
  final int pw,ph;
  final Shader shell,lid,recess,lip,shine;
  final Path clip=new Path();
  final boolean strip;
  Mesh mesh;
  final Optics optics;
  Bitmap bitmap;
  Canvas buffer;
  Tube(int id,float w,float h,float density,String program){
   this.w=w;this.h=h;strip=id>=7;
   outer=strip?.45f:2.1f;side=strip?2:2.8f;
   float rim=strip?1.55f:id==3?11:id==5?7:8;
   x=rim-side;y=rim-outer;W=w-2*x;H=h-2*y;
   pw=Math.max(1,Math.round(w*density));ph=Math.max(1,Math.round(h*density));
   shell=ramp(-outer,h+outer,0xfffff9e8,0xffe4dac3,0xffb2a689,0xff776d5d);
   lid=ramp(0,h,0xffe1d6be,0xffcfc3aa);
   recess=ramp(0,h,0xff807664,0xff9c907a,0xffbcb299,0xfffbefd7);
   lip=ramp(y,h-y,0xff151616,0xff383b34,0xff746d5c);
   shine=new RadialGradient(W*.24f,H*.12f,W*.35f,0x44ceeaff,0x00ceeaff,Shader.TileMode.CLAMP);
   clip.addRoundRect(0,0,W,H,strip?2:7,strip?2:7,Path.Direction.CW);
   Optics effect=null;
   if(program!=null&&Build.VERSION.SDK_INT>=33){
    try{effect=new Optics(program,this,id);}catch(RuntimeException unavailable){
     android.util.Log.w("Orbita83","CRT shader unavailable, using mesh",unavailable);
    }
   }
   optics=effect;
  }
  Canvas record(boolean hardware){
   Canvas c;
   if(hardware&&optics!=null)c=optics.record();
   else{
    if(bitmap==null){mesh=new Mesh(W,H,strip);bitmap=Bitmap.createBitmap(pw,ph,Bitmap.Config.ARGB_8888);buffer=new Canvas(bitmap);}
    c=buffer;
   }
   c.save();c.drawColor(0xff020908);c.scale(pw/w,ph/h);
   return c;
  }
 }
 @android.annotation.TargetApi(33)
 private static final class Optics {
  final RuntimeShader shader;
  final RenderNode node=new RenderNode("Orbita CRT");

  Optics(String program,Tube v,int id){
   shader=new RuntimeShader(program);
   shader.setFloatUniform("pixels",v.pw,v.ph);
   shader.setFloatUniform("size",v.W,v.H);
   shader.setFloatUniform("boost",ORDER[id]*.123f);
   node.setPosition(0,0,v.pw,v.ph);
  }
  Canvas record(){return node.beginRecording();}
  void emit(Canvas c,Tube v,float time,float phase){
   shader.setFloatUniform("time",time);
   shader.setFloatUniform("phase",phase);
   c.scale(v.W/v.pw,v.H/v.ph);
   node.endRecording();
   node.setRenderEffect(RenderEffect.createRuntimeShaderEffect(shader,"signalMap"));
   c.drawRenderNode(node);
  }
 }
 // Software surfaces and Android 8–12: prebent raster grid.
 private static final class Mesh {
  static final int NX=32,NY=20;
  final ColorFilter phosphor=new ColorMatrixColorFilter(new float[]{
   1.28f,0,0,0,3, 0,1.28f,0,0,11, 0,0,1.28f,0,8, 0,0,0,1,0
  });
  final float[] vertices=new float[(NX+1)*(NY+1)*2];
  final int[] colors=new int[(NX+1)*(NY+1)];
  Mesh(float w,float h,boolean slim){
   for(int j=0,n=0;j<=NY;j++)for(int i=0;i<=NX;i++,n++){
    float u=2f*i/NX-1,v=2f*j/NY-1;
    vertices[2*n]=w*.5f*(1+u*(slim?.97f:.93f-.042f*v*v));
    vertices[2*n+1]=h*.5f*(1+v*(slim?.98f:.90f-.053f*u*u));
    int value=(int)(255-43*(u*u*u*u+v*v*v*v));colors[n]=Color.rgb(value,value,value);
   }
  }
  void emit(Canvas c,Tube v,float time,float phase,Paint p){
   c.clipPath(v.clip);c.drawColor(0xff051910);p.setColor(Color.WHITE);
   c.save();c.scale(1,Math.max(.02f,Math.min(1,phase*2.7f)),v.W/2,v.H/2);
   p.setColorFilter(phosphor);
   c.drawBitmapMesh(v.bitmap,NX,NY,vertices,0,colors,0,p);
   p.setColorFilter(null);c.restore();
   float sweep=v.H*((time*.29f)%1);
   for(int i=-5;i<=5;i++){
    float band=v.H*.022f;
    p.setColor(((6-Math.abs(i))*3<<24)|0x66ffbe);
    c.drawRect(0,sweep+i*band,v.W,sweep+(i+1)*band,p);
   }
   p.setColor(0x27000000);p.setStrokeWidth(.48f);
   for(float y=0;y<v.H;y+=2)c.drawLine(0,y,v.W,y,p);
   p.setColor(Color.WHITE);p.setShader(v.shine);c.translate(v.W*.04f*(float)Math.sin(time*.45f),0);
   c.drawRect(-v.W*.1f,0,v.W*1.1f,v.H,p);p.setShader(null);
  }
 }
 Canvas begin(Canvas c,int index,float w,float h){
  Tube v=tubes[index];
  if(v==null||v.w!=w||v.h!=h||v.pw!=Math.round(w*density)||v.ph!=Math.round(h*density))
   tubes[index]=v=new Tube(index,w,h,density,program);
  output=c;
  float X=-v.side,Y=-v.outer,sw=w+2*v.side,sh=h+2*v.outer;
  float r=v.strip?2:7,b=v.strip?1:index==3?7:5;
  grad(c,X,Y,sw,sh,v.strip?2:5,v.shell);
  grad(c,X+1,Y+1,sw-2,sh-2.5f,v.strip?1:4,v.lid);
  grad(c,v.x-b,v.y-b,v.W+b*2,v.H+b*2,r+b,v.recess);
  float inset=v.strip?.6f:2;
  grad(c,v.x-inset,v.y-inset,v.W+2*inset,v.H+2*inset,r+inset,v.lip);
  box(c,v.x,v.y,v.W,v.H,r,0xff05110d);
  if(!v.strip){
   float bottom=h+v.outer;
   for(int j=0;j<9;j++){
    box(c,8+j*3,bottom-5,1.7f,3,1,0xfffff1d3);
    box(c,8+j*3,bottom-5.8f,1.7f,3,1,0xff6d6354);
   }
   box(c,w-29,bottom-6,14,3,1.4f,0xff625a50);
   for(int j=0;j<5;j++)box(c,w-28+j*2.5f,bottom-5.8f,1,2.7f,.3f,0xff958c7c);
   led(c,w-8,bottom-4);
  }
  return v.record(c.isHardwareAccelerated());
 }
 Canvas end(Canvas signal,int index,float time){
  Tube v=tubes[index];signal.restore();
  Canvas c=output;output=null;
  float phase=(SystemClock.elapsedRealtime()-boot)*.001f-ORDER[index]*.042f;
  c.save();c.translate(v.x,v.y);
  if(c.isHardwareAccelerated()&&v.optics!=null)v.optics.emit(c,v,time,phase);
  else v.mesh.emit(c,v,time,phase,brush);
  c.restore();return c;
 }
}
