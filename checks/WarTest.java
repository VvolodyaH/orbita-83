package it.orbita.terminal;
import java.io.*;
import org.json.*;
class WarTest {
 public static void main(String[] args)throws Exception{
  WarMap m=new WarMap(new FileInputStream("app/src/main/assets/war.tsv"));
  assert m.country("US")==m.country("United States");
  assert m.country("unknown")==null;
  assert m.find("France","Paris").city;
  assert m.find("Italy","Rome").city;
  assert !m.find("Italy","Paris").city;
  assert m.find("Ukraine","Odesa").city;
  assert m.find("","Paris")==null;
  String first="{\"attack\":true,\"country\":\"France\",\"city\":\"Paris\",\"type\":\"missile\"}";
  String labels="{\"attacker\":\"Italy\",\"target\":\"France\"}";
  War.Event a=new War.Event(new JSONObject(War.normalize("Italy strikes France. Missiles hit Paris",first,labels)),m);
  assert a.hit.iso.equals("FR")&&a.hit.city&&a.actors.size()==1&&a.actors.get(0).iso.equals("IT");
  assert a.kind.equals("MSL");
  War.Event b=new War.Event(new JSONObject(War.normalize("Missiles strike Paris",first,labels)),m);
  assert b.actors.isEmpty()&&b.attacker.isEmpty();
  War.Event d=new War.Event(new JSONObject(War.normalize("Paris hit by missiles fired from Rome",first,labels.replace("Italy","Rome"))),m);
  assert d.actors.isEmpty();
  War.Event e=new War.Event(new JSONObject(War.normalize("US and Israel strike Iran near Tehran", first.replace("France","Iran").replace("Paris","Tehran"),labels.replace("Italy","US and Israel").replace("France","Iran"))),m);
  assert e.actors.size()==2&&e.hit.city;
  assert !new JSONObject(War.normalize("A denial","{\"attack\":false}",labels)).has("attacker");
  assert War.war.matcher("Missiles hit a city").find();
  assert Wire.rssDate("Sat, 02 Jan 2027 00:01:00 GMT",0)>0;
  System.out.println("WarTest OK");
 }
}
