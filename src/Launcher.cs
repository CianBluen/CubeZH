using System;
using System.Diagnostics;
using System.Drawing;
using System.IO;
using System.Linq;
using System.Text;
using System.Windows.Forms;
using System.Management;

class Launcher : Form {
    static string home = Path.GetDirectoryName(typeof(Launcher).Assembly.Location);
    static string Local(string file) { return Path.Combine(home,file); }
    static string Quote(string s) { return "\""+s+"\""; }
    string mx;
    Label version, info, status;
    TextBox path;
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
    public Launcher() {
        Text="CubeZH 2.0.1   ·   STM32CubeMX";
        AutoScaleMode=AutoScaleMode.Dpi;AutoScaleDimensions=new SizeF(96,96);
        Font=new Font("Microsoft YaHei UI",10);
        FormBorderStyle=FormBorderStyle.FixedSingle;MaximizeBox=false;
        StartPosition=FormStartPosition.CenterScreen;ClientSize=new Size(608,412);
        BackColor=Color.FromArgb(244,248,252);
        Caption("CubeZH",28,19,169,23,true).ForeColor=blue;
        Caption("STM32CubeMX 双语启动器",197,31,366,13,true);
        Caption("CubeMX 安装目录",30,87,260,10,true);
        path=new TextBox{Bounds=new Rectangle(30,116,454,30),ReadOnly=true,BackColor=Color.White};
        Controls.Add(path);
        ActionButton("浏览…",492,113,86,32,Browse);
        version=Caption("",30,155,548,10,false);
        info=Caption("",30,183,548,10,false);
        compact=new CheckBox{Text="紧凑模式    优先显示中文，悬停查看中英对照",Bounds=new Rectangle(30,218,540,29),ForeColor=ink};
        Controls.Add(compact);
        launch=ActionButton("启动双语版",30,261,270,46,delegate{Run(false);},true);
        original=ActionButton("启动原版",311,261,267,46,delegate{Run(true);});
        compact.CheckedChanged+=delegate{launch.Text=compact.Checked?"启动紧凑版":"启动双语版";};
        ActionButton("编辑词库",30,326,120,34,delegate{Edit("中文词库.json");});
        ActionButton("查看缺词",161,326,120,34,delegate{Edit("未翻译文本.txt");});
        ActionButton("重新检查",292,326,120,34,delegate{Check();});
        ActionButton("使用说明",423,326,155,34,delegate{Edit("使用说明.md");});
        status=Caption("",30,374,554,9,false);
        mx=new[]{@"D:\stm32cubemx",Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ProgramFiles),@"STMicroelectronics\STM32Cube\STM32CubeMX")}.FirstOrDefault(p=>File.Exists(Path.Combine(p,"STM32CubeMX.exe")))??"";
        Check();
    }
    void Browse(object sender,EventArgs e){
        using(var d=new FolderBrowserDialog{SelectedPath=mx,ShowNewFolderButton=false,Description="选择含有 STM32CubeMX.exe 的安装目录"}){
            if(d.ShowDialog()==DialogResult.OK){mx=d.SelectedPath;Check();}
        }
    }
    void Edit(string f){try{Process.Start("notepad.exe",Quote(Local(f)));}catch(Exception e){MessageBox.Show(e.Message);}}
    void Check(){
        path.Text=mx; version.Text=""; info.Text="";launch.Enabled=original.Enabled=false;
        try {
            if(mx.Length==0||!File.Exists(FileAt("STM32CubeMX.exe")))throw new Exception("请先选择 CubeMX 安装目录。");
            original.Enabled=true;
            string v=FileVersionInfo.GetVersionInfo(FileAt("STM32CubeMX.exe")).ProductVersion.TrimStart('>');
            string j=File.ReadLines(FileAt(@"jre\release")).First(a=>a.StartsWith("JAVA_VERSION=")).Split('"')[1];
            version.Text="STM32CubeMX   "+v+"         Java   "+j;
            if(v!="6.17.0-RC5"||!j.StartsWith("21."))throw new Exception("该版本未经本工具验证，请使用原版。");
            if(File.ReadAllText(FileAt("STM32CubeMX.l4j.ini")).IndexOf("-javaagent:",StringComparison.OrdinalIgnoreCase)>=0)
               throw new Exception("原版启动配置已加载其他代理，请先检查配置。");
            foreach(string name in new[]{"CubeZH.jar","Display.jar","中文词库.json","static.txt"})
                if(!File.Exists(Local(name)))throw new Exception("缺少 "+name+"，请完整解压。");
            if(!File.Exists(FileAt(@"jre\bin\javaw.exe"))) throw new Exception("未找到自带的 javaw.exe。");
            string warning="";
            var pi=new ProcessStartInfo(FileAt(@"jre\bin\java.exe"),"-Dstdout.encoding=UTF-8 -cp "+Quote(Local("CubeZH.jar")+";"+FileAt("STM32CubeMX.exe"))+" Agent") {
                UseShellExecute=false,CreateNoWindow=true,RedirectStandardOutput=true,StandardOutputEncoding=Encoding.UTF8,WorkingDirectory=mx};
            using(var p=Process.Start(pi)){
                if(!p.WaitForExit(6500)){p.Kill();throw new Exception("词库检查超时。");}
                string[] result=p.StandardOutput.ReadToEnd().Trim().Split(new[]{'|'},2);
                string n=result[0];
                if(n=="ERROR"&&result.Length==2)throw new Exception(result[1]);
                if(result.Length==2)warning=result[1];
                int count;
                if(p.ExitCode!=0||!int.TryParse(n,out count))throw new Exception("词库检查未通过，请检查 JSON 格式、重复键或空译文。");
                info.Text="本地词库   "+count.ToString("N0")+" 条       ·       关闭 CubeMX 后重新启动即可应用修改";
            }
            status.ForeColor=Color.FromArgb(19,109,86);status.Text="检查通过    ·    请先保存工程并退出已打开的 CubeMX。";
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
            Check();if(!(english?original:launch).Enabled)return;
            if(Running()){MessageBox.Show("请保存并关闭当前 CubeMX 窗口后再启动。");return;}
            var pi=new ProcessStartInfo{WorkingDirectory=mx,UseShellExecute=false};
            if(english)pi.FileName=FileAt("STM32CubeMX.exe");
            else {
                pi.FileName=FileAt(@"jre\bin\javaw.exe");
                pi.Arguments="-Djavax.net.ssl.trustStoreType=WINDOWS-ROOT -Dsun.java2d.d3d=false --add-exports java.desktop/sun.awt=ALL-UNNAMED --add-opens java.desktop/java.awt=ALL-UNNAMED -Dfile.encoding=UTF8 -Dcubezh.mode="+(compact.Checked?"compact":"dual")+" "+Quote("-javaagent:"+Local("CubeZH.jar"))+" -jar STM32CubeMX.exe";
            }
            using(var proc=Process.Start(pi)){
                if(!english&&proc.WaitForExit(1600))throw new Exception("启动提前结束。请使用同目录的启动中文版.bat 查看报错。");
            }
            Close();
        }catch(Exception e){MessageBox.Show(e.Message,"CubeZH");}
    }
    [System.Runtime.InteropServices.DllImport("user32.dll")] static extern bool SetProcessDPIAware();
    [STAThread] static void Main(){
        SetProcessDPIAware(); Application.EnableVisualStyles(); Application.SetCompatibleTextRenderingDefault(false); Application.Run(new Launcher());
    }
}

