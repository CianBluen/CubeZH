using System;
using System.Collections.Generic;
using System.IO;
using System.Linq;
using System.Xml;

// Read the selected installation's own model list. Do not infer that a
// different installation supports a part, or that its firmware is installed.
internal sealed class ChipCatalog {
    sealed class Entry {
        internal string Reference, Family, Package;
    }
    readonly List<Entry> entries=new List<Entry>();
    public int Count {get{return entries.Count;}}
    public int Families {get; private set;}
    public ChipCatalog(string file) {
        var seen=new HashSet<string>(StringComparer.OrdinalIgnoreCase);
        var groups=new HashSet<string>();
        string family="";
        var options=new XmlReaderSettings{DtdProcessing=DtdProcessing.Prohibit,XmlResolver=null};
        using(var xml=XmlReader.Create(file,options)){
            while(xml.Read()){
                if(xml.NodeType!=XmlNodeType.Element)continue;
                if(xml.LocalName=="Family")family=xml.GetAttribute("Name")??"";
                if(xml.LocalName!="Mcu")continue;
                string id=xml.GetAttribute("RefName")??xml.GetAttribute("Name");
                if(String.IsNullOrWhiteSpace(id)||!seen.Add(id))continue;
                entries.Add(new Entry{Reference=id.ToUpperInvariant(),Family=family,Package=xml.GetAttribute("PackageName")??""});
                groups.Add(family);
            }
        }
        Families=groups.Count;
        if(Count==0)throw new InvalidDataException("未从当前安装的 families.xml 中识别到任何芯片。");
    }
    static bool Match(string id,string q){
        if(q.Length>id.Length)return false;
        for(int i=0;i<q.Length;i++){
            if(id[i]!=q[i] && id[i]!='X')return false;
        }
        return true;
    }
    public string Search(string text){
        var q=text.Trim().ToUpperInvariant();
        if(q=="")return String.Format("当前库含 {0:N0} 个型号条目，{1} 个系列",Count,Families);
        if(!q.StartsWith("STM32"))q="STM32"+q;
        var hits=entries.Where(x=>Match(x.Reference,q)).ToList();
        if(hits.Count==0)return "当前库未匹配，请缩短型号再查";
        var e=hits[0];
        if(hits.Count==1)return e.Reference.Replace('X','x')+"   "+e.Package;
        return String.Format("{0} 个匹配，如 {1}",hits.Count,e.Reference.Replace('X','x'));
    }
}
