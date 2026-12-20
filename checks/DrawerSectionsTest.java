package it.orbita.terminal;

import java.util.*;
import static it.orbita.terminal.AppOrder.*;
import static it.orbita.terminal.DrawerSections.*;

class DrawerSectionsTest {
 static List<String> ranked(Set<String> favorites,Set<String> dock){
  Set<String> fav=new HashSet<>(),home=new HashSet<>();
  for(String app:favorites)fav.add(key(USE,app));
  for(String app:dock)home.add(key(USE,app));
  List<String> rows=new ArrayList<>(),last=new ArrayList<>();
  for(String app:Arrays.asList("A/main","A/alias","B/main","C/main","D/main","E/main")){
   int place=placement(true,USE,app,fav,home);
   if(place==NORMAL)rows.add(app);
   else if(place==LAST)last.add(app);
  }
  long[] counts={90,80,70,2,8};
  for(List<String> group:Arrays.asList(rows,last))
   sort(group,USE,s->0L,s->counts[s.charAt(0)-'A']);
  rows.addAll(last);
  return rows;
 }

 public static void main(String[] args){
  Set<String> fav=new HashSet<>(Arrays.asList("A/main","B/main"));
  Set<String> dock=new LinkedHashSet<>(Arrays.asList("C/main","B/main"));
  assert ranked(fav,dock).equals(Arrays.asList("E/main","D/main","C/main"));
  fav.remove("B/main");
  assert ranked(fav,dock).equals(Arrays.asList("E/main","D/main","B/main","C/main"));
  dock.remove("B/main");
  assert ranked(fav,dock).equals(Arrays.asList("B/main","E/main","D/main","C/main"));
  dock.remove("C/main");
  dock.add("E/main");
  assert ranked(fav,dock).equals(Arrays.asList("B/main","C/main","D/main","E/main"));
  dock.add("B/main");
  assert ranked(fav,dock).equals(Arrays.asList("C/main","D/main","B/main","E/main"));
  dock.clear();
  dock.addAll(Arrays.asList("B/main","E/main","","missing/main"));
  assert ranked(fav,dock).equals(Arrays.asList("C/main","D/main","B/main","E/main"));
  dock.clear();
  assert ranked(fav,dock).equals(Arrays.asList("B/main","C/main","E/main","D/main"));
  Set<String> pinned=Collections.singleton("A");
  assert placement(false,USE,"A/main",pinned,pinned)==NORMAL;
  assert placement(true,USE,"A/alias",pinned,pinned)==HIDDEN;
  assert placement(true,USE,"A/main",Collections.emptySet(),pinned)==LAST;
  for(int mode=ABC;mode<=DATE;mode++){
   assert placement(true,mode,"A/main",fav,fav)==HIDDEN;
   assert placement(true,mode,"A/alias",fav,Collections.singleton("A/alias"))==NORMAL;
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
