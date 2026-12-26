package it.orbita.terminal;

import java.util.*;

final class DrawerMenu {
 private static final String[] FAVORITE={"Replace or swap","Remove from favorites"};
 static final int FAVORITE_COUNT=FAVORITE.length;

 static String[] labels(boolean favorite,boolean system){
  List<String> items=new ArrayList<>();
  if(favorite)Collections.addAll(items,FAVORITE);
  Collections.addAll(items,"Open","App info","Notifications","Share Play Store link");
  if(!system)items.add("Uninstall…");
  return items.toArray(new String[0]);
 }
}
