package it.orbita.terminal;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.widget.*;
import android.text.*;
import java.util.*;

final class MotherConsole {
 static String state(SharedPreferences p){
  if(Mother.running)return Mother.status;
  return System.currentTimeMillis()<p.getLong("motherExpiry",0)?"READY":"STANDBY";
 }
 static void open(Main m){
  boolean it=Lang.italian;
  SharedPreferences p=m.panel.p;
  ScrollView sc=new ScrollView(m);
  LinearLayout box=new LinearLayout(m);box.setOrientation(1);sc.addView(box);
  int d=m.dp(16);box.setPadding(d,d,d,d);box.setBackgroundColor(0xff061711);
  EditText name=new EditText(m);name.setSingleLine();name.setHint(it?"Nome utente":"Operator name");
  name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(20)});
  name.setText(p.getString("motherName",""));name.setHintTextColor(Color.GRAY);name.setTextColor(m.mint);
  box.addView(name);
  name.addTextChangedListener(new TextWatcher(){
   public void onTextChanged(CharSequence s,int a,int b,int c){}
   public void beforeTextChanged(CharSequence s,int a,int b,int c){}
   public void afterTextChanged(Editable s){p.edit().putString("motherName",s.toString().trim()).apply();}
  });
  TextView info=new TextView(m);info.setTextColor(Color.WHITE);
  info.setText(it?"Messaggi in inglese. Qwen li prepara tra le 05:00 e le 06:00 locali solo sotto carica, anche in Deep Sleep. Genera ora funziona anche a batteria. Vedrai solo avvisi pertinenti. Riepiloghi numerici locali per 30 giorni. Disattiva MOTHER per cancellarli.":"English notices. Qwen prepares them on external power between 05:00 and 06:00 local time, including Deep Sleep. Generate now also works on battery. Only relevant notices appear. Numeric summaries stay on this device for 30 days. Disable MOTHER to erase them.");
  box.addView(info);
  Button gen=new Button(m);gen.setText(it?"Genera ora":"Generate now");box.addView(gen,-1,m.dp(54));
  gen.setOnClickListener(v->Mother.start(m,false,null));
  Button model=new Button(m);model.setText("AI CORE / QWEN3");box.addView(model,-1,m.dp(54));
  model.setOnClickListener(v->WarSettings.open(m));
  TextView status=new TextView(m);status.setTextColor(m.mint);status.setTypeface(Typeface.MONOSPACE);box.addView(status);
  AlertDialog dialog=new AlertDialog.Builder(m).setTitle("MOTHER / CFG").setView(sc).setPositiveButton("OK",null).show();
  status.post(new Runnable(){public void run(){
   if(!dialog.isShowing())return;
   gen.setEnabled(Mother.enabled(m)&&!Mother.running&&!War.downloading);
   long at=p.getLong("motherTime",0);
   String last=at==0?"":"\n"+android.text.format.DateFormat.format("dd/MM HH:mm",at)+" / "+p.getInt("motherCount",0)+(it?" messaggi disponibili":" conditional messages");
   status.setText(!p.getBoolean("mother",false)?(it?"Attiva MOTHER in CFG":"Enable MOTHER in CFG"):!War.supported()?"ARM64 REQUIRED":!War.ready(m)?"DOWNLOAD QWEN3 / AI CORE":(Mother.status.isEmpty()?state(p):Mother.status)+last);
   status.postDelayed(this,800);
  }});
 }
 static void draw(Panel p,float w,float h){
  boolean locked=Lan.instance.locked(p.ctx);
  String name=locked?"":p.p.getString("motherName","");
  long now=System.currentTimeMillis();
  boolean ready=MotherWatch.live(now)&&!locked;
  String message=ready?MotherWatch.message:War.ready(p.ctx)?"":"CFG > AI CORE / QWEN3";
  float t=p.elapsed;
  boolean eco=p.p.getBoolean("eco",false)||p.power.isPowerSaveMode();
  float cy=27+Math.max(0,h-155)*.3f;
  float radius=Math.min(32,Math.max(6,cy-19));
  float x=w*.5f;
  for(int j=0;j<3;j++)p.ring(x,cy,radius*(1-j*.25f),j==0?p.green:p.dim);
  p.dot(x,cy,radius*.23f,p.orange);
  for(int j=0;j<14;j++){
   float dx=radius+6+j*(x-radius-15)/14;
   float bar=1+radius*.42f*Math.abs(p.sin(j*.72+(eco?0:t*3)))*(1-j/16f);
   for(int sign=-1;sign<=1;sign+=2)p.box(x+sign*dx,cy-bar,2,bar*2,j%3==0?p.green:p.dim);
  }
  float y=cy+radius+14;
  p.label("> "+(name.isEmpty()?"OPERATOR":name),9,y,11,p.green);
  p.label(ready?"RX":"IDLE",9-w,y,10,p.orange);
  float size=Math.max(8,Math.min(14,(float)Math.sqrt(Math.max(100,h-y-29)*(w-20)/(Math.max(65,message.length())*.9))));
  int end=eco||!ready?message.length():Math.min(message.length(),1+(int)((now-MotherWatch.shown)/1000f*29));
  p.wrap(message.substring(0,end)+(end<message.length()?"_":""),9,y+size+4,w-18,size,Math.max(1,(int)((h-25-y)/(size*1.25f))),p.white);
  p.line(8,h-20,w-8,h-20,p.dim);
  p.label(ready?p.clipText(MotherWatch.value,(int)((w-55)/5.7f)):state(p.p),8,h-7,9,p.green);
  if(ready)p.label(MotherWatch.time(MotherWatch.shown),8-w,h-7,9,p.orange);
 }
}
