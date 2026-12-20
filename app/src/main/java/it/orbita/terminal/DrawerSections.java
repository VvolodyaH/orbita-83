package it.orbita.terminal;

import java.util.Set;
import java.util.Map;
import java.util.List;

final class DrawerSections {
 final int favorites, apps, home, count;
 final boolean use;

 DrawerSections(boolean split,int mode,int size,int columns,int pinned){
  use=split&&mode==AppOrder.USE;
  int rows=(size+columns-1)/columns;
  favorites=!split?-1:use?1+rows:0;
  apps=favorites==0?5:0;
  int end=1+rows+(split?5:0);
  home=use&&pinned>0?end:-1;
  count=home<0?end:end+1+(pinned+columns-1)/columns;
 }

 boolean favoriteRow(int pos){
  return favorites>=0&&pos>favorites&&pos<=favorites+4;
 }

 boolean homeRow(int pos){
  return home>=0&&pos>home&&pos<count;
 }

 static <T> void collectHome(Iterable<String> dock,Set<String> favorites,Map<String,T> installed,List<T> result){
  result.clear();
  for(String key:dock){
   T app=installed.get(key);
   if(app!=null&&!favorites.contains(key))result.add(app);
  }
 }

 static boolean include(boolean split,int mode,String key,Set<String> favorites,Set<String> dock){
  return !split||(!favorites.contains(key)&&(mode!=AppOrder.USE||!dock.contains(key)));
 }
}
