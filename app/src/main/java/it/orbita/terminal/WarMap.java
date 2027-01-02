package it.orbita.terminal;
import java.io.*;
import java.util.*;
import java.text.Normalizer;
final class WarMap {
 static class Place {
  final String iso;
  final double lat,lon;
  final boolean city;
  Place(String[] row){iso=row[0];lat=Math.toRadians(Double.parseDouble(row[1]));lon=Math.toRadians(Double.parseDouble(row[2]));city=row.length>4;}
 }
 private static WarMap instance;
 static WarMap get(android.content.Context c)throws IOException{
  if(instance==null)instance=new WarMap(c.getAssets().open("war.tsv"));
  return instance;
 }
 static String key(String s){
  return Normalizer.normalize(s.toLowerCase(Locale.ROOT),Normalizer.Form.NFD).replaceAll("\\p{M}","").replaceAll("[^a-z0-9]+"," ").trim();
 }
 final Map<String,Place> nations=new HashMap<>(),cities=new HashMap<>();
 WarMap(InputStream in)throws IOException{
  try(BufferedReader r=new BufferedReader(new InputStreamReader(in,"UTF-8"))){
   for(String line;(line=r.readLine())!=null;){
    String[] row=line.split("\t");Place place=new Place(row);
    if(place.city)cities.putIfAbsent(row[0]+":"+row[3],place);
    else for(String k:row[3].split("[|]"))if(!k.isEmpty())nations.put(k,place);
   }
  }
 }
 Place country(String name){return nations.get(key(name));}
 Place find(String country,String city){
  Place c=country(country);if(c==null||city.isEmpty())return c;
  String k=key(city);
  if(k.equals("kiev"))k="kyiv";if(k.equals("odessa"))k="odesa";
  return cities.getOrDefault(c.iso+":"+k,c);
 }
}
