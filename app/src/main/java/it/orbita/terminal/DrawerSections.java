package it.orbita.terminal;

import java.util.Set;

final class DrawerSections {
 final int favorites, apps, count;

 DrawerSections(boolean split,int size,int columns){
  favorites=split?0:-1;
  apps=split?5:0;
  count=apps+1+(size+columns-1)/columns;
 }

 boolean favoriteRow(int pos){
  return favorites>=0&&pos>favorites&&pos<apps;
 }

 // USE counts openings by package, including apps with multiple launcher activities.
 static String key(int mode,String component){
  int slash=component.indexOf('/');
  return mode==AppOrder.USE&&slash>0?component.substring(0,slash):component;
 }

 static final int HIDDEN=0, NORMAL=1, LAST=2;
 static int placement(boolean split,int mode,String component,Set<String> favorites,Set<String> home){
  if(!split)return NORMAL;
  String id=key(mode,component);
  if(favorites.contains(id))return HIDDEN;
  return mode==AppOrder.USE&&home.contains(id)?LAST:NORMAL;
 }
}
