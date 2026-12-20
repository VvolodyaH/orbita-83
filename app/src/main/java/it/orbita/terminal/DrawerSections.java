package it.orbita.terminal;

import java.util.Set;

final class DrawerSections {
 final int favorites, apps, count;
 final boolean use;

 DrawerSections(boolean split,int mode,int size,int columns){
  use=split&&mode==AppOrder.USE;
  int rows=(size+columns-1)/columns;
  favorites=!split?-1:use?1+rows:0;
  apps=favorites==0?5:0;
  count=1+rows+(split?5:0);
 }

 boolean favoriteRow(int pos){
  return favorites>=0&&pos>favorites&&pos<=favorites+4;
 }

 static boolean include(boolean split,int mode,String key,Set<String> favorites,Set<String> dock){
  return !split||(!favorites.contains(key)&&(mode!=AppOrder.USE||!dock.contains(key)));
 }
}
