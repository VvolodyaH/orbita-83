import com.android.tools.smali.dexlib2.*;
import com.android.tools.smali.dexlib2.iface.*;
import com.android.tools.smali.dexlib2.immutable.*;
import java.util.*;
import java.io.*;

class MergeDrawer {
 public static void main(String[] args)throws Exception {
  var old=DexFileFactory.loadDexFile(new File("classes.dex"),Opcodes.forApi(26));
  var build=DexFileFactory.loadDexFile(new File("dex/classes.dex"),Opcodes.forApi(26));
  String pkg="Lit/orbita/terminal/", home=pkg+"Home;", rows=pkg+"Home$1Rows";
  Map<String,ClassDef> classes=new HashMap<>();
  for(ClassDef c:old.getClasses())classes.put(c.getType(),c);
  int changed=0;
  for(ClassDef c:build.getClasses()){
   String t=c.getType();
   if(t.equals(pkg+"Home$$ExternalSyntheticLambda0;")||t.equals(pkg+"DrawerMenu;")||t.startsWith(rows)||t.equals(pkg+"DrawerSections;")){
    classes.put(t,c);
    changed++;
   }
   if(!t.equals(home))continue;
   ClassDef base=classes.get(home);
   List<Method> methods=new ArrayList<>();
   for(Method method:c.getMethods())if(Set.of("actionListener","actionLabels","actions").contains(method.getName())||method.getName().startsWith("lambda$actionListener$")){
    methods.add(method);
    changed++;
   }
   for(Method m:base.getMethods()){
    if(m.getName().equals("actions")||m.getName().startsWith("lambda$actions$"))continue;
    if(m.getName().startsWith("lambda$open$")&&m.getParameterTypes().contains(rows+";")&&m.getParameterTypes().contains("Landroid/widget/ListView;")){
     for(Method replacement:c.getMethods())if(replacement.equals(m)){
      m=replacement;
      changed++;
      break;
     }
    }
    methods.add(m);
   }
   classes.put(home,new ImmutableClassDef(home,base.getAccessFlags(),base.getSuperclass(),base.getInterfaces(),base.getSourceFile(),base.getAnnotations(),base.getFields(),methods));
  }
  if(changed!=13||classes.size()!=old.getClasses().size()+2)throw new Error("Unexpected drawer classes or methods: "+changed);
  DexFileFactory.writeDexFile("merged.dex",new ImmutableDexFile(old.getOpcodes(),classes.values()));
 }
}
