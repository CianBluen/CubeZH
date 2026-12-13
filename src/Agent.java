import java.lang.instrument.*;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import java.security.ProtectionDomain;
import jdk.internal.org.objectweb.asm.*;

import com.fasterxml.jackson.core.*;
import java.io.IOException;
import java.security.MessageDigest;

public class Agent {
 private static Path home() throws Exception {
   return Path.of(Agent.class.getProtectionDomain().getCodeSource().getLocation().toURI()).getParent();
 }
 private static void require(boolean ok,String message) throws IOException {
   if(!ok)throw new IOException(message);
 }
 // The launcher and premain use the same parser and payload checks.
 static Map<String,String> read(Path home)throws Exception {
   String input=Files.readString(home.resolve("中文词库.json")).replaceFirst("^\uFEFF","");
   var words=new HashMap<String,String>();
   try(var parser=new JsonFactory().createParser(input)){
     require(parser.nextToken()==JsonToken.START_OBJECT,"词库须为 JSON 对象");
     while(parser.nextToken()!=JsonToken.END_OBJECT){
       require(parser.currentToken()==JsonToken.FIELD_NAME,"需要英文键");
       String key=parser.currentName();
       require(!key.isBlank()&&key.equals(key.strip())&&!words.containsKey(key),"空键、重复键或键首尾含空白");
       require(parser.nextToken()==JsonToken.VALUE_STRING,"译文须为字符串");
       String v=parser.getText();
       require(!v.isBlank()&&!v.contains("<")&&!v.contains(">")&&
               v.chars().noneMatch(Character::isISOControl)&&key.chars().noneMatch(Character::isISOControl),
               "空译文、标记或控制字符");
       words.put(key,v);
     }
     require(!words.isEmpty()&&parser.nextToken()==null,"词库为空或末尾有多余内容");
   }
   return words;
 }
 record Inputs(Map<String,String> words,Set<String> allowed,Set<String> history,String warning){}
 static Inputs preflight(Path home)throws Exception {
   try(var expected=Agent.class.getResourceAsStream("/display.sha256")){
     var digest=MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(home.resolve("Display.jar")));
     require(expected!=null&&HexFormat.of().formatHex(digest).equalsIgnoreCase(new String(expected.readAllBytes(),java.nio.charset.StandardCharsets.US_ASCII).strip()),"版本或文件校验失败");
   }catch(Exception e){throw new IOException("Display.jar 损坏或版本不匹配，请重新完整解压。",e);}
   Set<String> allowed;
   try{
     allowed=new HashSet<>(Files.readAllLines(home.resolve("static.txt")));
     require(allowed.stream().anyMatch(x->!x.isBlank())&&allowed.stream().noneMatch(x->x.indexOf(0)>=0),"名单异常");
   }catch(IOException e){throw new IOException("static.txt 损坏，请恢复原文件。",e);}
   Map<String,String> words;
   try{words=read(home);}
   catch(JsonProcessingException e){
     var loc=e.getLocation();
     throw new IOException("中文词库.json 格式错误"+(loc==null?"":"，第 "+loc.getLineNr()+" 行，第 "+loc.getColumnNr()+" 列"),e);
   }catch(IOException e){throw new IOException("中文词库.json 无效，请检查编码、空白、重复键和译文格式。",e);}
   Set<String> history=new HashSet<>();
   Path log=home.resolve("未翻译文本.txt");
   String warning="";
   try{
     if(Files.exists(log)){
       String old=Files.readString(log).replaceFirst("^\uFEFF","");
       require(old.indexOf(0)<0&&Files.isWritable(log),"日志编码或权限异常");
       old.lines().forEach(history::add);
     }else require(Files.isWritable(home),"无日志写入权限");
   }catch(IOException|SecurityException badLog){
     // Leave the user's file untouched and keep translation available.
     warning="缺词日志不可写或编码异常，已暂停记录。请将文件另存为可写的 UTF-8。";
   }
   return new Inputs(words,allowed,history,warning);
 }
 public static void main(String[] args){
   try{
     Inputs in=preflight(home());
     System.out.println(in.words.size()+(in.warning.isEmpty()?"":"|"+in.warning));
   }catch(Exception e){System.out.println("ERROR|"+e.getMessage());System.exit(1);}
 }
 public static void premain(String args,Instrumentation inst) throws Exception {
    String cmd=System.getProperty("sun.java.command","");
    if(!cmd.contains("STM32CubeMX") && !cmd.startsWith("CheckZH")) return;
    Path home=home();
    try {
      Inputs in=preflight(home);
      if(!in.warning.isEmpty())System.err.println(in.warning);
      inst.appendToBootstrapClassLoaderSearch(new JarFile(home.resolve("Display.jar").toFile()));
      Class<?> helper=Class.forName("cubezh.Display",true,null);
      helper.getMethod("init",Map.class,Set.class,Set.class,Path.class)
            .invoke(null,in.words,in.allowed,in.history,in.warning.isEmpty()?home.resolve("未翻译文本.txt"):null);
      inst.redefineModule(Object.class.getModule(),Set.of(),Map.of("jdk.internal.org.objectweb.asm",Set.of(Agent.class.getModule())),Map.of(),Set.of(),Map.of());
      inst.addTransformer(new UiHooks(),true);
      for(Class<?> c:inst.getAllLoadedClasses())
        if(UiHooks.target(c.getName().replace('.','/')) && inst.isModifiableClass(c)) inst.retransformClasses(c);
      System.err.println("CubeZH ready "+in.words.size());
    }catch(Throwable e){e.printStackTrace();System.err.println("CubeZH: "+e.getMessage());System.exit(2);}
 }
}
class UiHooks implements ClassFileTransformer {
 static boolean target(String n){
   return n!=null && (n.startsWith("javax/swing/plaf/")||n.startsWith("com/sun/java/swing/plaf/")||
     n.equals("sun/swing/MenuItemLayoutHelper")||n.endsWith("LabelUI")||n.endsWith("ButtonUI")||n.endsWith("MenuItemUI"));
 }
 public byte[] transform(ClassLoader l,String n,Class<?> c,ProtectionDomain d,byte[] data){
   if(!target(n))return null;
   ClassReader r=new ClassReader(data);
   ClassWriter w=new ClassWriter(r,ClassWriter.COMPUTE_MAXS);
   r.accept(new ClassVisitor(Opcodes.ASM8,w){
     public MethodVisitor visitMethod(int a,String m,String desc,String sig,String[] ex){
       MethodVisitor v=super.visitMethod(a,m,desc,sig,ex);
       if(n.equals("javax/swing/plaf/basic/BasicHTML") && m.equals("createHTMLView"))
         return new MethodVisitor(Opcodes.ASM8,v){
           public void visitCode(){
             super.visitCode();
             super.visitVarInsn(Opcodes.ALOAD,0);
             super.visitVarInsn(Opcodes.ALOAD,1);
             super.visitMethodInsn(Opcodes.INVOKESTATIC,"cubezh/Display","html","(Ljava/lang/Object;Ljava/lang/String;)Ljava/lang/String;",false);
             super.visitVarInsn(Opcodes.ASTORE,1);
           }
         };
       if(!(m.contains("aint")||m.contains("ayout")||m.contains("Size")||m.contains("Width")||m.equals("reset")||m.equals("getText")||m.equals("update")))return v;
       return new MethodVisitor(Opcodes.ASM8,v){
         public void visitMethodInsn(int op,String owner,String name,String type,boolean itf){
           boolean text=op==Opcodes.INVOKEVIRTUAL && type.equals("()Ljava/lang/String;") &&
             (name.equals("getText")||name.equals("getTipText")) && owner.startsWith("javax/swing/")&&!owner.contains("Text");
           boolean tab=op==Opcodes.INVOKEVIRTUAL && name.equals("getTitleAt")&&owner.equals("javax/swing/JTabbedPane")&&type.equals("(I)Ljava/lang/String;");
           if(text)super.visitInsn(Opcodes.DUP);
           if(tab)super.visitInsn(Opcodes.DUP2);
           super.visitMethodInsn(op,owner,name,type,itf);
           if(tab)super.visitMethodInsn(Opcodes.INVOKESTATIC,"cubezh/Display","tab","(Ljavax/swing/JTabbedPane;ILjava/lang/String;)Ljava/lang/String;",false);
           boolean measurement=m.contains("Size")||m.contains("Width");
           if(text)super.visitMethodInsn(Opcodes.INVOKESTATIC,"cubezh/Display",measurement?"measure":"show","(Ljava/lang/Object;Ljava/lang/String;)Ljava/lang/String;",false);
         }
       };
     }
   },0);
   return w.toByteArray();
 }
}
