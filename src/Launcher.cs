using System;
using System.Diagnostics;
using System.Drawing;
using System.IO;
using System.Linq;
using System.Text;
using System.Windows.Forms;
using System.Management;
using System.Text.RegularExpressions;
using System.Collections.Generic;

[assembly: System.Reflection.AssemblyTitle("STM32CubeMX-ZH")]
[assembly: System.Reflection.AssemblyProduct("STM32CubeMX-ZH")]
[assembly: System.Reflection.AssemblyDescription("STM32CubeMX 中英双语汉化启动器")]
[assembly: System.Reflection.AssemblyVersion("2.1.0.0")]
[assembly: System.Reflection.AssemblyFileVersion("2.1.0.0")]

class Launcher : Form {
    static string home = Path.GetDirectoryName(typeof(Launcher).Assembly.Location);
    static string Local(string file) { return Path.Combine(home,file); }
    static string Quote(string s) { return "\""+s+"\""; }
    string mx;
    Label version, info, status, hit;
    TextBox query;
    ChipCatalog catalog;
    ComboBox path;
    Button launch, original;
    CheckBox compact;
    readonly Color ink=Color.FromArgb(21,46,72), blue=Color.FromArgb(0,99,171);
    Label Caption(string text,int x,int y,int width,int size,bool bold) {
        Label l=new Label{Text=text,Bounds=new Rectangle(x,y,width,size*2+12),ForeColor=ink,
           Font=new Font("Microsoft YaHei UI",size,bold?FontStyle.Bold:FontStyle.Regular)};
        Controls.Add(l);return l;
    }
    Button ActionButton(string text,int x,int y,int w,int h,EventHandler fn,bool primary=false) {
        Button b=new Button{Text=text,Bounds=new Rectangle(x,y,w,h),FlatStyle=FlatStyle.Flat,
          ForeColor=primary?Color.White:blue,BackColor=primary?blue:Color.White,Cursor=Cursors.Hand};
        b.FlatAppearance.BorderColor=primary?blue:Color.FromArgb(184,205,223);
        b.Click+=fn;Controls.Add(b);return b;
    }
    string FileAt(string p){return Path.Combine(mx,p);}
    public Launcher(string selected=null) {
        Text="STM32CubeMX-ZH   ·   v2.1.0";
        AutoScaleMode=AutoScaleMode.Dpi;AutoScaleDimensions=new SizeF(96,96);
        Font=new Font("Microsoft YaHei UI",10);
        FormBorderStyle=FormBorderStyle.FixedSingle;MaximizeBox=false;
        StartPosition=FormStartPosition.CenterScreen;ClientSize=new Size(608,463);
        BackColor=Color.FromArgb(244,248,252);
        Caption("STM32CubeMX-ZH",27,20,333,22,true).ForeColor=blue;
        Caption("中英双语汉化启动器",365,32,215,12,true);
        Caption("CubeMX 安装目录    ·    可选择不同版本",30,87,490,10,true);
        path=new ComboBox{Bounds=new Rectangle(30,116,454,30),DropDownStyle=ComboBoxStyle.DropDownList,DropDownWidth=635,BackColor=Color.White};
        Controls.Add(path);
        ActionButton("浏览…",492,113,86,32,Browse);
        version=Caption("",30,155,548,10,false);
        info=Caption("",30,183,548,10,false);
        Caption("型号查询",30,220,85,10,true);
        query=new TextBox{Bounds=new Rectangle(115,216,174,30),MaxLength=42};
        Controls.Add(query);
        hit=Caption("",302,220,302,9,false);
        query.TextChanged+=delegate{if(catalog!=null)hit.Text=catalog.Search(query.Text);};
        compact=new CheckBox{Text="紧凑模式    优先显示中文，悬停查看中英对照",Bounds=new Rectangle(30,269,540,29),ForeColor=ink};
        Controls.Add(compact);
        launch=ActionButton("启动双语版",30,312,270,46,delegate{Run(false);},true);
        original=ActionButton("启动原版",311,312,267,46,delegate{Run(true);});
        compact.CheckedChanged+=delegate{launch.Text=compact.Checked?"启动紧凑版":"启动双语版";};
        ActionButton("编辑词库",30,377,120,34,delegate{Edit("中文词库.json");});
        ActionButton("查看缺词",161,377,120,34,delegate{Edit("未翻译文本.txt");});
        ActionButton("重新检查",292,377,120,34,delegate{Check();});
        ActionButton("使用说明",423,377,155,34,delegate{Edit("使用说明.md");});
        status=Caption("",30,425,554,9,false);
        if(!String.IsNullOrWhiteSpace(selected))path.Items.Add(Path.GetFullPath(selected));
        foreach(string dir in Locations()){
            if(File.Exists(Path.Combine(dir,"STM32CubeMX.exe"))&&path.FindStringExact(dir)<0)path.Items.Add(dir);
        }
        path.SelectedIndexChanged+=delegate{mx=Convert.ToString(path.SelectedItem);Check();};
        if(path.Items.Count>0)path.SelectedIndex=0;
        else {mx=""; Check();}
    }
    static IEnumerable<string> Locations(){
        yield return @"D:\stm32cubemx";
        yield return @"C:\STM32CubeMX";
        yield return @"C:\ST\STM32CubeMX";
        foreach(var pf in new[]{Environment.SpecialFolder.ProgramFiles,Environment.SpecialFolder.ProgramFilesX86}){
            var parent=Path.Combine(Environment.GetFolderPath(pf),"STMicroelectronics","STM32Cube");
            if(!Directory.Exists(parent))continue;
            string[] dirs;
            try{dirs=Directory.GetDirectories(parent,"STM32CubeMX*");}catch{continue;}
            foreach(string d in dirs)yield return d;
        }
    }
    internal static bool Supports(string v,int java){
        return Regex.IsMatch(v,@"^6\.(?:8|9|1[0-9])\.[0-9]+(?:-RC[0-9]+)?$",RegexOptions.IgnoreCase)
            && java>=11 && java<=25;
    }
    string Options(){
        string ini=FileAt("STM32CubeMX.l4j.ini");
        if(!File.Exists(ini))return "";
        foreach(string raw in File.ReadLines(ini)){
            string line=raw.Trim();
            if(line.Length==0||line.StartsWith("#"))continue;
            if(Regex.IsMatch(line,@"(?i)(?:^|\s)-(javaagent|agentlib|agentpath):"))throw new Exception("检测到其他代理，请先检查原版启动配置。");
            if(!Regex.IsMatch(line,@"^(-D|-X|-ea$|-da$|--add-(opens|exports|modules|reads)[= ])")||line.Contains("%EXEDIR%"))
                throw new Exception("当前 .l4j.ini 含未适配的启动参数，可使用原版。");
        }
        return "@STM32CubeMX.l4j.ini ";
    }
    string argsBase;
    string AgentArgs(bool probe){
        return argsBase+(probe?"-Djava.awt.headless=true ":"")+"-Dstm32cubemxzh.mode="+(!probe&&compact.Checked?"compact":"dual")+
               " "+Quote("-javaagent:"+Local("STM32CubeMX-ZH.jar"))+
               (probe?" -cp "+Quote(Local("STM32CubeMX-ZH.jar")+";STM32CubeMX.exe")+" CheckZHProbe":" -jar STM32CubeMX.exe");
    }
    void Browse(object sender,EventArgs e){
        using(var d=new FolderBrowserDialog{SelectedPath=mx,ShowNewFolderButton=false,Description="选择含有 STM32CubeMX.exe 的安装目录"}){
            if(d.ShowDialog()==DialogResult.OK){int i=path.FindStringExact(d.SelectedPath);if(i<0)i=path.Items.Add(d.SelectedPath);path.SelectedIndex=i;}
        }
    }
    void Edit(string f){try{Process.Start("notepad.exe",Quote(Local(f)));}catch(Exception e){MessageBox.Show(e.Message);}}
    void Check(){
        catalog=null;hit.Text="";version.Text=""; info.Text="";launch.Enabled=original.Enabled=false;
        try {
            if(mx.Length==0||!File.Exists(FileAt("STM32CubeMX.exe")))throw new Exception("请先选择 CubeMX 安装目录。");
            original.Enabled=true;
            var fi=FileVersionInfo.GetVersionInfo(FileAt("STM32CubeMX.exe"));
            string v=(String.IsNullOrWhiteSpace(fi.ProductVersion)?fi.FileVersion:fi.ProductVersion)??"";
            v=v.Trim().TrimStart('>').Trim();
            string release=FileAt(@"jre\release");
            if(!File.Exists(release))throw new Exception("未找到内置 Java，请选择传统版 CubeMX 根目录。");
            var match=Regex.Match(File.ReadAllText(release),"(?m)^JAVA_VERSION=\"([0-9]+)([^\"]*)\"");
            if(!match.Success)throw new Exception("无法识别内置 Java 版本。");
            int java=int.Parse(match.Groups[1].Value);
            version.Text="STM32CubeMX   "+v+"         Java   "+java+match.Groups[2].Value;
            if(!Supports(v,java))throw new Exception("支持传统版 CubeMX 6.8.x 至 6.19.x，内置 Java 11 至 25。");
            if(!File.Exists(FileAt(@"db\mcu\families.xml"))||!Directory.Exists(FileAt("plugins")))
                throw new Exception("缺少芯片数据库或插件目录，请检查安装。");
            catalog=new ChipCatalog(FileAt(@"db\mcu\families.xml"));
            hit.Text=catalog.Search(query.Text);
            argsBase=Options();
            foreach(string name in new[]{"STM32CubeMX-ZH.jar","Display.jar","中文词库.json","static.txt"})
                if(!File.Exists(Local(name)))throw new Exception("缺少 "+name+"，请完整解压。");
            if(!File.Exists(FileAt(@"jre\bin\javaw.exe"))) throw new Exception("未找到自带的 javaw.exe。");
            string warning="";
            var pi=new ProcessStartInfo(FileAt(@"jre\bin\java.exe"),AgentArgs(true)) {
                UseShellExecute=false,CreateNoWindow=true,RedirectStandardOutput=true,StandardOutputEncoding=Encoding.UTF8,WorkingDirectory=mx};
            using(var p=Process.Start(pi)){
                if(!p.WaitForExit(16000)){p.Kill();throw new Exception("兼容检查超时。");}
                string[] result=p.StandardOutput.ReadToEnd().Trim().Split(new[]{'|'},2);
                string n=result[0];
                if(n=="ERROR"&&result.Length==2)throw new Exception(result[1]);
                if(result.Length==2)warning=result[1];
                int count;
                if(p.ExitCode!=0||!int.TryParse(n,out count))throw new Exception("当前安装未通过 Java 与 Swing 兼容检查。");
                info.Text="本地词库   "+count.ToString("N0")+" 条       ·       已通过双语控件绘制检查";
            }
            status.ForeColor=Color.FromArgb(19,109,86);status.Text="型号按官方库的 x 通配匹配，不代表已安装固件包。请先关闭已打开的 CubeMX。";
            if(warning.Length>0){status.ForeColor=Color.DarkGoldenrod;status.Text=warning;}
            launch.Enabled=true;
        } catch(Exception e){status.ForeColor=Color.DarkRed;status.Text=e.Message;}
    }
    bool Running(){
        if(Process.GetProcessesByName("STM32CubeMX").Length>0)return true;
        using(var q=new ManagementObjectSearcher("SELECT CommandLine FROM Win32_Process WHERE Name='java.exe' OR Name='javaw.exe'"))
          foreach(ManagementObject p in q.Get())if(Convert.ToString(p["CommandLine"]).IndexOf("STM32CubeMX.exe",StringComparison.OrdinalIgnoreCase)>=0)return true;
        return false;
    }
    void Run(bool english){
        try {
            if(!english)Check();if(!(english?original:launch).Enabled)return;
            if(Running()){MessageBox.Show("请保存并关闭当前 CubeMX 窗口后再启动。");return;}
            var pi=new ProcessStartInfo{WorkingDirectory=mx,UseShellExecute=false};
            if(english)pi.FileName=FileAt("STM32CubeMX.exe");
            else {
                pi.FileName=FileAt(@"jre\bin\javaw.exe");
                pi.Arguments=AgentArgs(false);
            }
            using(var proc=Process.Start(pi)){
                if(!english&&proc.WaitForExit(1600))throw new Exception("启动提前结束，请检查所选安装的配置或改用原版。");
            }
            Close();
        }catch(Exception e){MessageBox.Show(e.Message,"STM32CubeMX-ZH");}
    }
    [System.Runtime.InteropServices.DllImport("user32.dll")] static extern bool SetProcessDPIAware();
    [STAThread] static void Main(string[] args){
        SetProcessDPIAware(); Application.EnableVisualStyles(); Application.SetCompatibleTextRenderingDefault(false); var form=new Launcher(args.FirstOrDefault(a=>!a.StartsWith("--")));
        if(args.Contains("--dual")&&form.launch.Enabled)form.Shown+=delegate{form.BeginInvoke((Action)(()=>form.Run(false)));};
        Application.Run(form);
    }
}
