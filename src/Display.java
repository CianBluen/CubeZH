package stm32cubemxzh;
import java.awt.*;
import java.awt.event.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import javax.swing.*;
import javax.swing.table.JTableHeader;

public class Display {
 private static final Map<String,String> words=new HashMap<>();
 private static final Map<String,String> exact=new HashMap<>();
 private static final Set<String> known=new HashSet<>(),seen=ConcurrentHashMap.newKeySet();
 private static final Map<String,String> SHORT=Map.of(
     "gpio output level","电平",
     "gpio pull-up/pull-down","上下拉",
     "maximum output speed","速度",
     "pinout view","引脚",
     "system view","系统",
     "show only modified pins","仅看修改项");
 private static Path log;
 private static final ExecutorService writer=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"STM32CubeMX-ZH");t.setDaemon(true);return t;});
 private static String key(String s){return s.trim().replaceAll("[.:…]+$","").trim().toLowerCase(Locale.ROOT);}
 private static final boolean compact="compact".equals(System.getProperty("stm32cubemxzh.mode"));
 private static final Set<String> ambiguous=new HashSet<>();
 private static boolean protectedArea(Component c){
   for(Component a=c;a!=null;a=a.getParent()){
     if(a instanceof javax.swing.text.JTextComponent || a instanceof JFileChooser ||
        a instanceof CellRendererPane && !(a.getParent() instanceof JTableHeader) ||
        a instanceof JComboBox<?> && ((JComboBox<?>)a).isEditable())return true;
   }
   return false;
 }
 public static void init(Map<String,String> src,Set<String> allowed,Set<String> history,Path logFile){
   exact.putAll(src);
   src.forEach((k,v)->{
     String normalized=key(k),zh=v.replaceFirst("[：:。…]+$","");
     String old=words.putIfAbsent(normalized,zh);
     if(old!=null&&!old.equals(zh))ambiguous.add(normalized);
   });
   ambiguous.forEach(words::remove);
   log=logFile;
   seen.addAll(history);
   known.addAll(allowed);
   Toolkit.getDefaultToolkit().addAWTEventListener(new Hover(),AWTEvent.MOUSE_EVENT_MASK|AWTEvent.MOUSE_MOTION_EVENT_MASK|AWTEvent.KEY_EVENT_MASK|AWTEvent.WINDOW_EVENT_MASK|AWTEvent.MOUSE_WHEEL_EVENT_MASK);
 }
 // Swing may build HTML views before attaching a renderer to its parent.
 // Only translate known UI fragments, never arbitrary table/list content.
 private static final Set<String> htmlLabels=Set.of(
   "<html> <br> Other Services <br></html>",
   "<html><a><u>Data collection information notice</u></a></html>",
   "<html><br>Existing Projects<br><br><br></html>",
   "<html><br>Manage software installations<br><br></html>",
   "<html><br>New Project<br><br><br></html>",
   "<html>I need to :<br><br></html>",
   "<html>Open Existing Projects</html>",
   "<html>Recent Opened Projects<br><br></html>",
   "<html>Other Projects</html>",
   "<html>Commercial<br>Part Number</html>",
   "<html> Select Pins from table to configure them.<b> Multiple selection is Allowed.</b>");
 private static boolean uiHtml(JComponent c,String s){
   if(c instanceof javax.swing.plaf.UIResource || c instanceof javax.swing.table.TableCellRenderer ||
      c instanceof javax.swing.tree.TreeCellRenderer || c instanceof ListCellRenderer<?>)return false;
   return (c.getClass()==JLabel.class && htmlLabels.contains(s)) ||
          (c.getClass().getName().startsWith("com.st.")&&c.getClass().getSimpleName().equals("SliderLabel"));
 }
 public static String html(Object owner,String s){
   if(!(owner instanceof JComponent))return s;
   JComponent c=(JComponent)owner;
   if(protectedArea(c)||s==null||s.length()>2048||!uiHtml(c,s))return s;
   if(s.contains("Select Pins from table to configure them.")&&s.contains("Multiple selection is Allowed.")&&s.length()<120)
     return "<html>请在表格中选中要配置的引脚，支持多选。</html>";
   if(s.equalsIgnoreCase("<html>Commercial<br>Part Number</html>"))return "<html>订购型号<br>Part No.</html>";
   if(c.getClass().getSimpleName().equals("SliderLabel")){
     var match=java.util.regex.Pattern.compile("<html><b>([^<]+)</b>&nbsp; From (-?[0-9.]+) to (-?[0-9.]+)([^<>]*)</html>").matcher(s);
     if(match.matches()){
       String zh=chinese(match.group(1));
       if(zh==null)zh=match.group(1).trim();
       return "<html><b>"+zh.replace("&","&amp;")+"</b>&nbsp; "+match.group(2)+" – "+match.group(3)+match.group(4)+"</html>";
     }
   }
   return java.util.regex.Pattern.compile("(?<=>)[^<>]+(?=<)").matcher(s).replaceAll(m->{
     String v=compact?chinese(m.group()):translate(m.group());
     String raw=m.group();
     if(v==null)return java.util.regex.Matcher.quoteReplacement(raw);
     int i=raw.indexOf(raw.trim());
     String escaped=v.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;");
     return java.util.regex.Matcher.quoteReplacement(raw.substring(0,i)+escaped+raw.substring(i+raw.trim().length()));
   });
 }
 static String chinese(String s){
   if(s==null||s.isBlank()||s.length()>500)return null;
   String zh=exact.get(s.trim());
   if(zh==null)zh=words.get(key(s));
   if(zh==null)zh=PeripheralText.match(s,exact);
   if(zh==null||zh.equalsIgnoreCase(s.trim()))return null;
   return zh;
 }
 static String translate(String s){
   String zh=chinese(s);
   return zh==null?null:zh+" ("+s.trim()+")";
 }
 // Keep the original string whenever Swing indexes an underlined character.
 public static String tab(JTabbedPane tabs,int i,String s){
   if(i<0||i>=tabs.getTabCount()||tabs.getDisplayedMnemonicIndexAt(i)>=0)return s;
   return render(tabs,s,false);
 }
 private static boolean mnemonicTab(Object obj,String s){
   if(obj instanceof JTabbedPane && s!=null){
     JTabbedPane tabs=(JTabbedPane)obj;
     for(int i=0;i<tabs.getTabCount();i++)
       if(tabs.getDisplayedMnemonicIndexAt(i)>=0&&s.equals(tabs.getTitleAt(i)))return true;
   }
   return false;
 }
 public static String measure(Object obj,String s){
   return mnemonicTab(obj,s)?s:render(obj,s,false);
 }
 public static String show(Object obj,String s){
   return mnemonicTab(obj,s)?s:render(obj,s,true);
 }
 private static String render(Object obj,String s,boolean fit){
   if(s==null||!(obj instanceof JComponent))return s;
   JComponent c=(JComponent)obj;
   try{
     if(!(c instanceof JLabel||c instanceof AbstractButton||c instanceof JTabbedPane||c instanceof JToolTip))return s;
     if(c.getParent() instanceof CellRendererPane && c.getParent().getParent() instanceof JComboBox<?> && !((JComboBox<?>)c.getParent().getParent()).isEditable()
        && (s.equals("Group By Peripherals")||s.equals("Group By GPIOs")) && chinese(s)!=null)return compact?chinese(s):translate(s);
     if(protectedArea(c) || c.getClass().getSimpleName().equals("labelForScale"))return s;
     if(c instanceof AbstractButton && ((AbstractButton)c).getDisplayedMnemonicIndex()>=0)return s;
     if(c instanceof JLabel && ((JLabel)c).getDisplayedMnemonicIndex()>=0)return s;
     String both=translate(s);
     if(both==null){
       if((c instanceof JMenuItem||c instanceof AbstractButton||c instanceof JTabbedPane)&&known.contains(s)){
         String line=c.getClass().getSimpleName()+"\t"+s;
         if(log!=null&&seen.add(line))writer.execute(()->{try{Files.writeString(log,line+System.lineSeparator(),StandardOpenOption.CREATE,StandardOpenOption.APPEND);}catch(Exception ignored){}});
       }
       return s;
     }
     String zh=chinese(s);
     if(c.getFont()==null||c.getFont().canDisplayUpTo(zh)>=0)return s;
     if(c instanceof JToolTip)return both;
     if(compact||s.trim().startsWith("ACCESS TO ")||s.trim().endsWith(" Selector")||c.getParent() instanceof CellRendererPane)both=zh;
     if(fit&&!(c instanceof JMenuItem||c instanceof JTabbedPane||c instanceof JToolTip)&&c.getWidth()>0){
       Insets i=c.getInsets();
       Icon icon=c instanceof JLabel?((JLabel)c).getIcon():((AbstractButton)c).getIcon();
       int space=c.getWidth()-i.left-i.right-(icon==null?0:icon.getIconWidth()+5);
       FontMetrics metrics=c.getFontMetrics(c.getFont());
       if(metrics.stringWidth(both)>space){
         if(metrics.stringWidth(zh)<=space)return zh;
         String shortText=SHORT.getOrDefault(key(s),s);
         return metrics.stringWidth(shortText)<=space?shortText:s;
       }
     }
     return both;
   }catch(RuntimeException e){return s;}
 }
 static class Hover implements AWTEventListener {
   Popup popup; Component over; Point p;
   final javax.swing.Timer timer=new javax.swing.Timer(520,e->open());
   Hover(){timer.setRepeats(false);}
   public void eventDispatched(AWTEvent e){
     if(!EventQueue.isDispatchThread())return;
     if(e instanceof WindowEvent && e.getID()!=WindowEvent.WINDOW_DEACTIVATED)return;
     timer.stop();over=null;p=null;
     if(popup!=null){Popup old=popup;popup=null;old.hide();}
     if(e instanceof MouseEvent && e.getID()==MouseEvent.MOUSE_MOVED){
       MouseEvent m=(MouseEvent)e;
       over=m.getComponent();p=m.getPoint();timer.restart();
     }
   }
   void open(){
     try{
       if(over==null||!over.isShowing())return;
       Component c=SwingUtilities.getDeepestComponentAt(over,p.x,p.y);
       if(c==null)c=over;
       if(protectedArea(c))return;
       Point q=SwingUtilities.convertPoint(over,p,c);
       String s=null;
       if(c instanceof AbstractButton)s=((AbstractButton)c).getText();
       else if(c instanceof JLabel)s=((JLabel)c).getText();
       else if(c instanceof JTable&&((JTable)c).rowAtPoint(q)>=0&&((JTable)c).columnAtPoint(q)>=0){
         JTable t=(JTable)c;
         int row=t.rowAtPoint(q),col=t.columnAtPoint(q);
         String column=t.getColumnName(col).toLowerCase(Locale.ROOT);
         if(column.contains("label")||column.contains("path")||column.contains("project")||column.contains("file")||column.contains("user name")||t.isEditing())return;
         s=String.valueOf(t.getValueAt(row,col));
       }
       else if(c instanceof JTableHeader&&((JTableHeader)c).columnAtPoint(q)>=0)s=String.valueOf(((JTableHeader)c).getColumnModel().getColumn(((JTableHeader)c).columnAtPoint(q)).getHeaderValue());
       else if(c instanceof JTree&&((JTree)c).getPathForLocation(q.x,q.y)!=null)s=((JTree)c).getPathForLocation(q.x,q.y).getLastPathComponent().toString();
       else if(c instanceof JComboBox<?>)s=String.valueOf(((JComboBox<?>)c).getSelectedItem());
       else if(c instanceof JList<?>&&((JList<?>)c).locationToIndex(q)>=0&&((JList<?>)c).getCellBounds(((JList<?>)c).locationToIndex(q),((JList<?>)c).locationToIndex(q)).contains(q))s=String.valueOf(((JList<?>)c).getModel().getElementAt(((JList<?>)c).locationToIndex(q)));
       else if(c instanceof JTabbedPane&&((JTabbedPane)c).indexAtLocation(q.x,q.y)>=0)s=((JTabbedPane)c).getTitleAt(((JTabbedPane)c).indexAtLocation(q.x,q.y));
       if(s!=null&&s.regionMatches(true,0,"<html>",0,6)&&(!(c instanceof JComponent)||!uiHtml((JComponent)c,s)))return;
       if(s!=null&&s.startsWith("<html>")&&c.getClass().getSimpleName().equals("SliderLabel")&&s.contains("</b>"))s=s.substring(0,s.indexOf("</b>"));
       if(s!=null&&s.startsWith("<html>"))s=s.replaceAll("<[^>]+>"," ").replaceAll("\\s+"," ").trim();
       String both=translate(s);
       if(both==null||(!c.getClass().getSimpleName().equals("SliderLabel")&&Objects.equals(show(c,s),both)))return;
       if(c instanceof JComponent&&translate(((JComponent)c).getToolTipText())!=null)return;
       String escaped=both.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;");
       JLabel label=new JLabel(both.length()>45?"<html><body style='width:265px'>"+escaped+"</body></html>":both);
       label.setFont(new Font("Dialog",Font.PLAIN,14));label.setOpaque(true);label.setForeground(Color.WHITE);
       label.setBackground(new Color(32,56,82));label.setBorder(BorderFactory.createEmptyBorder(5,9,5,9));
       SwingUtilities.convertPointToScreen(q,c);
       Rectangle bounds=c.getGraphicsConfiguration().getBounds();
       int x=Math.max(bounds.x,Math.min(q.x+8,bounds.x+bounds.width-label.getPreferredSize().width-5));
       int h=label.getPreferredSize().height;
       int y=q.y+18+h<bounds.y+bounds.height?q.y+18:Math.max(bounds.y,q.y-h-8);
       popup=PopupFactory.getSharedInstance().getPopup(c,label,x,y);
       popup.show();
     }catch(RuntimeException ignored){}
   }
 }
}
