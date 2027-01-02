package it.orbita.terminal;
import android.app.*;
import android.content.*;
import android.widget.*;
import android.os.*;
import android.graphics.*;
import java.io.*;
final class WarSettings {
 final Main m;
 final SharedPreferences p;
 final LinearLayout box;
 final boolean it=Lang.italian;
 String tr(String a,String b){return it?a:b;}
 Button button(String text){
  Button b=new Button(m);b.setText(text);b.setTextColor(0xff001511);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(m.mint));box.addView(b,-1,m.dp(54));return b;
 }
 TextView line(String text){
  TextView v=new TextView(m);v.setText(text);v.setTextColor(Color.WHITE);v.setTextSize(14);v.setPadding(0,m.dp(8),0,m.dp(8));box.addView(v);return v;
 }
 void choice(String name,String key,int def,int... options){
  Button b=button("");String[] rows=new String[options.length];
  for(int j=0;j<rows.length;j++)rows[j]=name+"  /  "+options[j];
  b.setText(name+"  /  "+p.getInt(key,def));
  b.setOnClickListener(v->new AlertDialog.Builder(m).setItems(rows,(dialog,index)->{
    p.edit().putInt(key,options[index]).apply();b.setText(rows[index]);War.schedule(m);
  }).show());
 }
 void toggle(String name,String key){
  Switch s=new Switch(m);s.setText(name);s.setTextColor(Color.WHITE);s.setChecked(p.getBoolean(key,false));box.addView(s,-1,m.dp(48));
  s.setOnCheckedChangeListener((b,on)->{
   if(on&&key.equals("warAlerts")&&Build.VERSION.SDK_INT>=33&&m.checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)
    m.requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},619);
   p.edit().putBoolean(key,on).apply();War.schedule(m);
  });
 }
 static void open(Main m){new WarSettings(m);}
 WarSettings(Main ctx){
  m=ctx;p=m.panel.p;
  ScrollView sc=new ScrollView(m);box=new LinearLayout(m);box.setOrientation(1);sc.addView(box);
  int d=m.dp(16);box.setPadding(d,d,d,d);box.setBackgroundColor(0xff061711);
  line(tr("Qwen3 1.7B · Download da Hugging Face, 1,11 GB. Analisi locale dei titoli e brevi estratti in inglese. Attiva WAR ROOM in CFG. Nessun GPS.","Qwen3 1.7B · 1.11 GB on Hugging Face. Local analysis of English headlines and excerpts. Enable WAR ROOM in CFG. No GPS."));
  TextView status=line("");status.setTextColor(m.mint);
  Button install=button(""),refresh=button(tr("Aggiorna ora","Refresh now"));
  install.setOnClickListener(v->{
   if(War.downloading){War.stop=true;return;}
   if(War.ready(m)){
    new AlertDialog.Builder(m).setMessage(tr("Eliminare il modello e i rapporti salvati?","Delete the model and saved reports?")).setNegativeButton(android.R.string.cancel,null).setPositiveButton(android.R.string.ok,(a,b)->{
     if(War.busy||Mother.running||War.downloading)return;
     if(!War.file(m,0).delete()){War.transfer="DELETE FAILED";return;}
     m.getSharedPreferences("war-cache",0).edit().clear().apply();
     MotherWatch.reset(m);
     War.reports=java.util.Collections.emptyList();War.transfer="";War.schedule(m);Mother.schedule(m);
    }).show();
   }else if(!new War(m).wifiAllowed())Toast.makeText(m,"Wi-Fi",Toast.LENGTH_SHORT).show();
   else m.startForegroundService(new Intent(m,WarDownload.class));
  });
  refresh.setOnClickListener(v->{m.getSharedPreferences("war-cache",0).edit().remove("sync").apply();War.next=0;War.tick(m);});
  choice(tr("Frequenza • min","Interval • min"),"warInterval",60,30,60,120,240);
  choice(tr("Articoli per ciclo","Articles per run"),"warLimit",15,5,10,15,20);
  choice("CPU threads","warThreads",2,1,2);
  choice(tr("Batteria minima %","Minimum battery %"),"warBattery",20,10,20,30,50);
  toggle(tr("Solo Wi-Fi","Wi-Fi only"),"warWiFi");
  toggle(tr("Notifiche • più testate","Alerts • multiple outlets"),"warAlerts");
  line(tr("Notizie non verificate, anche se riportate da più testate. Rispetta Dati online e Deep Sleep per gli aggiornamenti. I rapporti scadono dopo 24 ore.","Reports are unverified even when multiple outlets cover them. Refreshes respect Online Data and Deep Sleep. Reports expire after 24 hours."));
  line("BBC • Al Jazeera • The Guardian\nQwen3 / Apache 2.0 • llama.cpp / MIT\nNatural Earth • GeoNames.org (CC BY 4.0)");
  AlertDialog dialog=new AlertDialog.Builder(m).setTitle("AI CORE / QWEN3").setView(sc).setPositiveButton("OK",null).show();
  status.post(new Runnable(){public void run(){
   if(!dialog.isShowing())return;
   boolean ready=War.ready(m),supported=War.supported(),working=War.busy||Mother.running;
   status.setText(!supported?"ARM64 REQUIRED":!War.transfer.isEmpty()?War.transfer:!ready?"Q4_K_M / 1.11 GB":!p.getBoolean("war",false)?"WAR ROOM OFF":"QWEN3 / "+War.state);
   install.setEnabled(supported&&!working);
   install.setText(War.downloading?tr("Pausa","Pause"):ready?tr("Elimina modello","Delete model"):tr("Scarica / riprendi","Download / resume"));
   refresh.setEnabled(ready&&!working&&p.getBoolean("war",false));
   status.postDelayed(this,800);
  }});
 }
}
