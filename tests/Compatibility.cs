using System;
using System.Windows.Forms;
using System.Reflection;
using System.Drawing;
using System.IO;
class Compatibility {
    static void Assert(bool ok,string description){if(!ok)throw new Exception(description);}
    [STAThread]public static void Main(string[] args){
        Application.EnableVisualStyles();
        Application.SetCompatibleTextRenderingDefault(false);
        var asm=Assembly.LoadFrom(Path.GetFullPath("STM32CubeMX-ZH.exe"));
        Type launcher=asm.GetType("Launcher");
        var flags=BindingFlags.NonPublic|BindingFlags.Instance;
        var supports=launcher.GetMethod("Supports",BindingFlags.Static|BindingFlags.NonPublic);
        int n=0;
        foreach(int minor in new[]{7,8,9,10,11,12,13,14,15,16,17,18,19,20})
         foreach(int j in new[]{8,11,17,21,22,25,26})
          foreach(string suffix in new[]{"","-RC4"}){
            bool ok=(bool)supports.Invoke(null,new object[]{"6."+minor+".1"+suffix,j});
            Assert(ok==(minor>=8&&minor<=19&&j>=11&&j<=25),"version "+minor+" / "+j);n++;
          }
        Console.WriteLine(n+" version policy checks passed");
        foreach(string path in args){
          using(var form=(Form)Activator.CreateInstance(launcher,new object[]{path})){
            form.StartPosition=FormStartPosition.Manual;
            form.Location=new Point(-6000,-6000);form.ShowInTaskbar=false;form.Show();Application.DoEvents();
            var version=(Label)launcher.GetField("version",flags).GetValue(form);
            var hit=(Label)launcher.GetField("hit",flags).GetValue(form);
            var query=(TextBox)launcher.GetField("query",flags).GetValue(form);
            var status=(Label)launcher.GetField("status",flags).GetValue(form);
            Console.WriteLine(version.Text+" "+hit.Text+" "+status.Text);
            Assert(((Button)launcher.GetField("launch",flags).GetValue(form)).Enabled,"preflight "+status.Text);
            foreach(string chip in new[]{"STM32F407VGT6","H743ZIT6","g431cbt6","F103C8T6"}){
                query.Text=chip;
                Console.WriteLine(chip+" -> "+hit.Text);
                Assert(hit.Text.Contains("STM32"),"query "+chip);
            }
            query.Text="STM32Z999X";Assert(!hit.Text.Contains("STM32"),"missing part");
            query.Text="F103C8T6";
            using(Bitmap bitmap=new Bitmap(form.Width,form.Height)){
                form.DrawToBitmap(bitmap,new Rectangle(0,0,form.Width,form.Height));
                bitmap.Save("build/launcher-"+Path.GetFileName(path)+".png");
            }
          }
        }
    }
}
