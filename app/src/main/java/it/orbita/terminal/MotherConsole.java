package it.orbita.terminal;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.widget.*;
import android.text.*;
import java.util.*;

final class MotherConsole {
 static String state(SharedPreferences p){
  if(!Mother.status.isEmpty())return Mother.status;
  return p.contains("motherLog")?"READY":"STANDBY";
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
  info.setText(it?"Nome salvato sul dispositivo, visibile sulla console. Generazione locale tra le 05:00 e le 06:00 solo sotto carica, anche in Deep Sleep. Il pulsante funziona anche a batteria.":"Name stored locally and shown on the console. Local generation from 05:00 to 06:00 only on external power, even in Deep Sleep. Manual generation also works on battery.");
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
   status.setText((!p.getBoolean("mother",false)?(it?"Attiva MOTHER in CFG":"Enable MOTHER in CFG"):!War.supported()?"ARM64 REQUIRED":!War.ready(m)?"DOWNLOAD QWEN3 / AI CORE":state(p))+"\n"+p.getString("motherLog","").replace("|","\n").replace("\n","\n\n"));
   status.postDelayed(this,800);
  }});
 }
 static void draw(Panel p,float w,float h){
  String name=p.p.getString("motherName","");
  String[] rows=p.p.getString("motherLog","").split("\n");
  int i=(int)(p.elapsed/9)%rows.length;
  String[] row=rows[i].split("\\|",2);
  boolean ready=row.length==2;
  String message=ready?row[1]:Mother.running?"COMPOSING ...":War.ready(p.ctx)?"05:00 / EXT POWER · CFG > MOTHER":"CFG > AI CORE / QWEN3";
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
  p.label((i+1)+"/"+rows.length,9-w,y,10,p.orange);
  float size=Math.max(8,Math.min(14,(float)Math.sqrt(Math.max(100,h-y-29)*(w-20)/(Math.max(65,message.length())*.9))));
  int end=eco?message.length():Math.min(message.length(),1+(int)((t%9)*29));
  p.wrap(message.substring(0,end)+(end<message.length()?"_":""),9,y+size+4,w-18,size,Math.max(1,(int)((h-25-y)/(size*1.25f))),p.white);
  p.line(8,h-20,w-8,h-20,p.dim);
  p.label(ready?row[0]:state(p.p),8,h-7,9,p.green);
  if(ready)p.label(android.text.format.DateFormat.format("dd/MM HH:mm",p.p.getLong("motherTime",0)).toString(),8-w,h-7,9,p.orange);
 }
}
