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
    DrawerSections s=new DrawerSections(true,mode,size,cols);
    assert s.count==rows+6;
    assert s.apps==(mode==USE?0:5);
    assert s.favorites==(mode==USE?rows+1:0);
    for(int i=1;i<=4;i++)assert s.favoriteRow(s.favorites+i);
    for(int i=1;i<=rows;i++)assert !s.favoriteRow(s.apps+i);
    s=new DrawerSections(false,mode,size,cols);
    assert s.apps==0&&s.favorites==-1&&s.count==rows+1&&!s.favoriteRow(1);
   }
  }
  fav.remove("B");
  assert !DrawerSections.include(true,USE,"B",fav,dock);
  dock.remove("B");
  assert DrawerSections.include(true,USE,"B",fav,dock);
  System.out.println("DrawerSectionsTest OK");
 }
}
