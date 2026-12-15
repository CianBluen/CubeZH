import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

// Only a flat JSON object with string values. No host application dependencies.
final class Dictionary {
 private final String input;
 private int pos;
 Dictionary(String s){input=s;}
 private void check(boolean ok)throws IOException{
   if(!ok){
     long line=1+input.substring(0,pos).chars().filter(c->c=='\n').count();
     throw new IOException("中文词库.json 第 "+line+" 行无效。请检查格式、空白和重复键。");
   }
 }
 private void skip(){while(pos<input.length()&&" \t\r\n".indexOf(input.charAt(pos))>=0)pos++;}
 private boolean take(char ch){
   if(pos==input.length()||input.charAt(pos)!=ch)return false;
   pos++;return true;
 }
 private String string()throws IOException{
   skip();check(take('"'));
   StringBuilder out=new StringBuilder();
   while(!take('"')){
     check(pos<input.length());char c=input.charAt(pos++);
     if(c=='\\'){
       check(pos<input.length());c=input.charAt(pos++);
       if(c=='u'){
         check(pos+4<=input.length());int v=0;
         for(int i=0;i<4;i++){
           char d=input.charAt(pos++);int n=Character.digit(d,16);
           check(n>=0&&d<128);v=v*16+n;
         }
         c=(char)v;
       }else check(c=='\\'||c=='"'||c=='/');
     }
     check(!Character.isISOControl(c));out.append(c);
   }
   skip();String s=out.toString();
   check(!s.isBlank() && s.codePoints().noneMatch(v->v>=0xd800&&v<=0xdfff));
   return s;
 }
 Map<String,String> read()throws IOException{
   Map<String,String> result=new HashMap<>();
   skip();check(take('{'));
   do{
     String key=string();check(key.equals(key.strip())&&!result.containsKey(key)&&take(':'));
     String value=string();check(!value.contains("<")&&!value.contains(">"));
     result.put(key,value);
   }while(take(','));
   check(take('}'));skip();check(pos==input.length());return result;
 }
}
