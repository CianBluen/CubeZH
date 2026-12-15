import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.event.KeyEvent;
import javax.swing.text.View;
public class CheckZHRegression {
 static void ok(boolean b){ if(!b)throw new AssertionError(); }
 public static void main(String[] args)throws Exception{
   SwingUtilities.invokeAndWait(()->{
     try{
       var d=Class.forName("stm32cubemxzh.Display");
       var f=d.getMethod("show",Object.class,String.class);
       var tab=d.getMethod("tab",JTabbedPane.class,int.class,String.class);
       var b=new JButton("New Project"); b.setFont(new Font("Dialog",0,14));
       int pref=b.getPreferredSize().width;
       var gfx=new BufferedImage(800,120,2).createGraphics();
       for(int w=85;w<400;w+=2){
         b.setSize(w,40); b.paint(gfx);
         ok(pref==b.getPreferredSize().width);
         ok("New Project".equals(b.getActionCommand()));
       }
       JTabbedPane t=new JTabbedPane(); t.setFont(b.getFont());
       t.add("File",new JPanel());t.add("File",new JPanel());t.add("User Constants",new JPanel());
       t.setMnemonicAt(0,KeyEvent.VK_F);t.setDisplayedMnemonicIndexAt(0,0);
       t.setSize(600,110);t.doLayout();t.paint(gfx);
       ok(tab.invoke(null,t,0,"File").equals("File"));
       ok(tab.invoke(null,t,1,"File").toString().contains("文件"));
       ok(tab.invoke(null,t,2,"User Constants").toString().contains("用户常量"));
       ok(f.invoke(null,b,"Reset Configuration").toString().contains("重置配置"));
       ok(t.getDisplayedMnemonicIndexAt(0)==0 && t.getTitleAt(0).equals("File"));
       String raw="<html><b>File</b></html>";
       var table=new JTable(new Object[][]{{raw},{"<html>Open Existing Projects</html>"}},new String[]{"User Label"});
       for(int i=0;i<2;i++){
         JLabel label=(JLabel)table.prepareRenderer(table.getCellRenderer(i,0),i,0);
         var doc=((View)label.getClientProperty("html")).getDocument();
         ok(doc.getText(0,doc.getLength()).trim().equals(i==0?"File":"Open Existing Projects"));
       }
       ok(table.getValueAt(0,0).equals(raw));
       JLabel home=new JLabel("<html>Open Existing Projects</html>");
       var doc=((View)home.getClientProperty("html")).getDocument();
       ok(doc.getText(0,doc.getLength()).contains("打开现有工程"));
       JLabel chip=new JLabel(); chip.setFont(b.getFont());
       for(String id:new String[]{"STM32F103C8T6","STM32H743ZIT6","PA9","GPIO_PIN_13","USART1_TX","ADC1_IN0","SPI6","DMA2_Stream3"})
         ok(id.equals(f.invoke(null,chip,id)));
       for(String[] pair:new String[][]{
         {"FDCAN2 Mode and Configuration","FDCAN2 模式与配置"},
         {"GPDMA1 Channel 15","GPDMA1 通道 15"},
         {"TIM17 Clock Source","TIM17 时钟源"},
         {"LPUART1 global interrupt","LPUART1 全局中断"},
         {"SPI6 Clock (MHz)","SPI6 时钟 (MHz)"},
         {"SDMMC2 Settings","SDMMC2 设置"},
         {"without TrustZone activated ?","不启用 TrustZone"},
         {"with TrustZone activated ?","启用 TrustZone"}
       })ok(f.invoke(null,chip,pair[0]).toString().startsWith(pair[1]));
       gfx.dispose();
       System.out.println("PASS "+System.getProperty("stm32cubemxzh.mode")+" width "+pref);
     }catch(Exception ex){throw new RuntimeException(ex);}
   });
   System.exit(0);
 }
}
