package it.orbita.terminal;
import java.util.Arrays;

public class DrawerMenuTest {
 public static void main(String[] args){
  for(boolean system:new boolean[]{false,true}){
   String[] other=DrawerMenu.labels(false,system);
   String[] fav=DrawerMenu.labels(true,system);
   assert Arrays.equals(Arrays.copyOfRange(fav,0,DrawerMenu.FAVORITE_COUNT),
    new String[]{"Replace or swap","Remove from favorites"});
   assert Arrays.equals(Arrays.copyOfRange(fav,DrawerMenu.FAVORITE_COUNT,fav.length),other);
   assert other.length==(system?4:5);
   assert Arrays.equals(Arrays.copyOf(other,4),new String[]{"Open","App info","Notifications","Share Play Store link"});
   if(!system)assert other[4].equals("Uninstall…");
  }
 }
}
