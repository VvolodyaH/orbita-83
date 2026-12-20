package it.orbita.terminal;

import java.util.*;
import static it.orbita.terminal.AppOrder.*;

class DrawerSectionsTest {
 static List<String> ranked(Set<String> favorites,Set<String> dock){
  Set<String> excluded=new HashSet<>();
  for(String app:favorites)excluded.add(DrawerSections.key(USE,app));
  for(String app:dock)excluded.add(DrawerSections.key(USE,app));
  List<String> rows=new ArrayList<>();
  for(String app:Arrays.asList("A/main","A/alias","B/main","C/main","D/main","E/main"))
   if(DrawerSections.include(true,USE,app,excluded))rows.add(app);
  sort(rows,USE,s->0L,s->new long[]{90,80,70,2,8}[s.charAt(0)-'A']);
  return rows;
 }

 public static void main(String[] args){
  Set<String> fav=new HashSet<>(Arrays.asList("A/main","B/main"));
  Set<String> dock=new HashSet<>(Arrays.asList("B/main","C/main"));
  assert ranked(fav,dock).equals(Arrays.asList("E/main","D/main"));
  fav.remove("B/main");
  assert ranked(fav,dock).equals(Arrays.asList("E/main","D/main"));
  dock.remove("B/main");
  assert ranked(fav,dock).equals(Arrays.asList("B/main","E/main","D/main"));
  dock.clear();
  assert ranked(fav,dock).equals(Arrays.asList("B/main","C/main","E/main","D/main"));
  assert DrawerSections.include(false,USE,"A/main",Collections.singleton("A"));
  for(int mode=ABC;mode<=DATE;mode++){
   assert !DrawerSections.include(true,mode,"A/main",fav);
   assert DrawerSections.include(true,mode,"A/alias",fav);
  }
  for(int cols=4;cols<=9;cols++)for(int size=0;size<=100;size++){
   int rows=(size+cols-1)/cols;
   DrawerSections s=new DrawerSections(true,size,cols);
   assert s.favorites==0&&s.apps==5&&s.count==6+rows;
   for(int i=0;i<s.count;i++)assert s.favoriteRow(i)==(i>=1&&i<=4);
   s=new DrawerSections(false,size,cols);
   assert s.apps==0&&s.favorites==-1&&s.count==rows+1&&!s.favoriteRow(1);
  }
  System.out.println("DrawerSectionsTest OK");
 }
}
