package it.orbita.terminal;

import android.content.SharedPreferences;
import android.graphics.*;

/** Decorative shell only. Coordinates are in Panel's existing logical units. */
final class Crt83 {
 static final String KEY="crt83Shell";
 static boolean enabled(SharedPreferences prefs){return prefs.getBoolean(KEY,false);}
 private final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final Tube[] cache=new Tube[10];
 private static Shader ramp(float h,int... colors){
  return new LinearGradient(0,0,0,h,colors,null,Shader.TileMode.CLAMP);
 }
 private static final class Tube {
  final float w,h,rim,radius,ix,iy;
  final Shader shell,recess,glass,reflection;
  final Path face=new Path();
  Tube(float w,float h,int index){
   this.w=w;this.h=h;
   boolean strip=h<=20;
   rim=strip?1.1f:Math.min(8,h*.071f);
   radius=strip?2:rim+2;
   // Preserve round globes and radar rings on narrow and wide layouts.
   float dx=strip?3:rim+2,dy=strip?1.15f:rim+1;
   if(index==3||index==4){
    float fraction=Math.max(dx/w,dy/h);
    dx=w*fraction;dy=h*fraction;
   }
   ix=dx;iy=dy;
   shell=ramp(h,0xfffff3d9,0xffe6dac1,0xffccbea2,0xffa59880);
   recess=ramp(h,0xff564d40,0xff8a806b,0xffe6d9b8,0xfffff2d9);
   glass=ramp(h,0x73212724,0x19213230,0x0300110b,0x00000000,0x22000705,0x62000000);
   reflection=new RadialGradient(w*.23f,h*.05f,Math.max(w*.36f,1),
     new int[]{0x28edfaff,0x0ae2faff,0x00ffffff},null,Shader.TileMode.CLAMP);
   float e=rim*.82f,b=Math.min(2.2f,h*.015f);
   face.moveTo(e+radius,e);
   face.quadTo(w/2,e-b,w-e-radius,e);
   face.quadTo(w-e,e,w-e,e+radius);
   face.quadTo(w-e+b,h/2,w-e,h-e-radius);
   face.quadTo(w-e,h-e,w-e-radius,h-e);
   face.quadTo(w/2,h-e+b,e+radius,h-e);
   face.quadTo(e,h-e,e,h-e-radius);
   face.quadTo(e-b,h/2,e,e+radius);
   face.quadTo(e,e,e+radius,e);
   face.close();
  }
 }
 private void fill(Canvas c,Tube v,float inset,float rad,Shader shader,int color){
  brush.setShader(shader);brush.setColor(color);
  c.drawRoundRect(inset,inset,v.w-inset,v.h-inset,rad,rad,brush);
  brush.setShader(null);
 }
 // Draw the case, then give the unmodified module its full coordinate space.
 void begin(Canvas c,int index,float w,float h){
  Tube v=cache[index];
  if(v==null||v.w!=w||v.h!=h)cache[index]=v=new Tube(w,h,index);
  float e=v.rim;
  fill(c,v,0,v.radius*.56f,v.shell,Color.WHITE);
  fill(c,v,e*.31f,v.radius,v.recess,Color.WHITE);
  fill(c,v,e*.62f,v.radius,null,0xff26251f);
  brush.setColor(0xff020908);c.drawPath(v.face,brush);
  if(h>20){
   float y=h-e*.32f;
   brush.setColor(0xff645d51);
   for(int j=0;j<10;j++)c.drawRoundRect(9+j*2.7f,y-e*.19f,10.4f+j*2.7f,y+e*.19f,.6f,.6f,brush);
   c.drawCircle(w-11,y,e*.29f,brush);
   brush.setColor(0xffc7ff77);c.drawCircle(w-11,y,e*.18f,brush);
   brush.setColor(0xff60594c);c.drawRoundRect(w-33,y-.7f,w-19,y+.7f,.6f,.6f,brush);
  }
  c.save();
  c.translate(v.ix,v.iy);
  c.scale((w-2*v.ix)/w,(h-2*v.iy)/h);
  c.clipRect(-1,-1,w+2,h+2);
 }
 void end(Canvas c,int index,float time){
  c.restore();
  Tube v=cache[index];
  brush.setColor(Color.WHITE);brush.setShader(v.glass);c.drawPath(v.face,brush);
  brush.setShader(null);
  if(v.h<=20)return;
  c.save();c.clipPath(v.face);
  brush.setStyle(Paint.Style.STROKE);brush.setStrokeWidth(.8f);
  brush.setColor(0x7094b39b);
  c.drawArc(v.rim+1,v.rim,2*v.radius+v.rim,2*v.radius+v.rim,184,78,false,brush);
  brush.setStyle(Paint.Style.FILL);
  c.scale(1,v.h/v.w);
  c.translate(v.w*.045f*(float)Math.sin(time*.48f+index*.17f),0);
  brush.setShader(v.reflection);
  c.drawRect(-v.w*.1f,0,v.w*1.1f,v.w,brush);
  brush.setShader(null);brush.setColor(0x10e4ffff);
  c.drawOval(v.w*.068f,v.w*.048f,v.w*.405f,v.w*.113f,brush);
  c.restore();
 }
}
