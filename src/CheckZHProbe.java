import java.io.*;
import java.util.jar.JarFile;
import java.nio.charset.StandardCharsets;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

// The launcher runs this in a short-lived JVM with the selected installation's own flags.
public class CheckZHProbe {
 static String report;
 static void print(String s){new PrintStream(System.out,true,StandardCharsets.UTF_8).println(s.replace('\r',' ').replace('\n',' '));}
 static void fail(Throwable e){
   e.printStackTrace();
   print("ERROR|"+(e instanceof IOException?e.getMessage():"当前 Java 无法加载汉化模块或绘制双语控件。"));
   System.exit(2);
 }
 static void test(){
   String key="ZH-Test-Marker";
   JButton b=new JButton(key);
   b.setBorder(null);b.setMargin(new Insets(0,0,0,0));b.setFont(new Font("Dialog",Font.PLAIN,14));
   Dimension size=b.getPreferredSize();
   if(size.width<=b.getFontMetrics(b.getFont()).stringWidth(key))throw new IllegalStateException("Swing hook not active");
   JTabbedPane tabs=new JTabbedPane();
   tabs.addTab(key,new JPanel());tabs.addTab("File",new JPanel());
   tabs.setMnemonicAt(1,'F');tabs.setDisplayedMnemonicIndexAt(1,0);
   var g=new BufferedImage(650,96,BufferedImage.TYPE_INT_RGB).createGraphics();
   try{
     for(JComponent c:new JComponent[]{b,new JLabel("<html>Open Existing Projects</html>"),new JMenuItem(key),tabs}){
       c.setSize(650,96);c.doLayout();c.paint(g);
     }
   }finally{g.dispose();}
   if(!key.equals(b.getText())||!key.equals(b.getActionCommand())||!key.equals(tabs.getTitleAt(0))||!size.equals(b.getPreferredSize()))throw new IllegalStateException("Swing state changed");
 }
 public static void main(String[] args){
   try{
     if(report==null)throw new IOException("汉化模块未载入。");
     try(JarFile jar=new JarFile("STM32CubeMX.exe")){
       String main=jar.getManifest().getMainAttributes().getValue("Main-Class");
       if(main==null||!main.startsWith("com.st.")||jar.getEntry(main.replace('.','/')+".class")==null)
          throw new IOException("无法识别传统版 CubeMX 的 Java 入口。");
       Class.forName(main,false,CheckZHProbe.class.getClassLoader());
     }
     SwingUtilities.invokeAndWait(CheckZHProbe::test);
     print(report);System.exit(0);
   }catch(Throwable e){fail(e);}
 }
}
