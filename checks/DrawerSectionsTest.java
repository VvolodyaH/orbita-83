package it.orbita.terminal;

import java.util.*;
import static it.orbita.terminal.AppOrder.*;

class DrawerSectionsTest {
 public static void main(String[] args){
  Set<String> fav=new HashSet<>(Arrays.asList("A","B"));
  Set<String> dock=new HashSet<>(Arrays.asList("B","C"));
  assert !DrawerSections.include(true,USE,"A",fav,dock);
  assert !DrawerSections.include(true,USE,"C",fav,dock);
  assert DrawerSections.include(true,USE,"D",fav,dock);
  for(int mode=ABC;mode<=USE;mode++){
   assert DrawerSections.include(false,mode,"B",fav,dock);
   assert !DrawerSections.include(true,mode,"B",fav,dock);
   assert DrawerSections.include(true,mode,"C",fav,dock)==(mode!=USE);
   for(int cols=4;cols<=9;cols++)for(int size=0;size<=100;size++){
    int rows=(size+cols-1)/cols;
    DrawerSections s=new DrawerSections(true,mode,size,cols,0);
    assert s.count==rows+6&&s.home==-1;
    for(int pins=1;pins<=6;pins++){
     DrawerSections h=new DrawerSections(true,mode,size,cols,pins);
     if(mode==USE){
      assert h.home==h.favorites+5;
      assert !h.homeRow(h.home)&&!h.favoriteRow(h.home);
      assert h.count==rows+7+(pins+cols-1)/cols;
      for(int i=h.home+1;i<h.count;i++)assert h.homeRow(i)&&!h.favoriteRow(i);
     }else assert h.home==-1&&h.count==s.count;
    }
    assert s.apps==(mode==USE?0:5);
    assert s.favorites==(mode==USE?rows+1:0);
    for(int i=1;i<=4;i++)assert s.favoriteRow(s.favorites+i);
    for(int i=1;i<=rows;i++)assert !s.favoriteRow(s.apps+i);
    s=new DrawerSections(false,mode,size,cols,0);
    assert s.apps==0&&s.favorites==-1&&s.count==rows+1&&!s.favoriteRow(1);
   }
  }
  Map<String,String> installed=new HashMap<>();
  for(String key:Arrays.asList("A","B","C","D"))installed.put(key,key);
  Set<String> slots=new LinkedHashSet<>(Arrays.asList("D","B","","C","D","missing"));
  List<String> pinned=new ArrayList<>();
  DrawerSections.collectHome(slots,fav,installed,pinned);
  assert pinned.equals(Arrays.asList("D","C"));
  fav.remove("B");
  DrawerSections.collectHome(slots,fav,installed,pinned);
  assert pinned.equals(Arrays.asList("D","B","C"));
  DrawerSections.collectHome(Collections.emptySet(),fav,installed,pinned);
  assert pinned.isEmpty();
  assert !DrawerSections.include(true,USE,"B",fav,dock);
  dock.remove("B");
  assert DrawerSections.include(true,USE,"B",fav,dock);
  System.out.println("DrawerSectionsTest OK");
 }
}
