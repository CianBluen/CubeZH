package stm32cubemxzh;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Match complete display phrases only. Keep peripheral instance names and channel numbers intact.
final class PeripheralText {
 private static final Pattern INSTANCE=Pattern.compile(
   "^((?:ADC|DAC|SDADC|OPAMP|COMP|I2C|I3C|SPI|I2S|SAI|UART|USART|LPUART|TIM|LPTIM|HRTIM|CAN|FDCAN|ETH|USB|USB_OTG_FS|USB_OTG_HS|OTG_FS|OTG_HS|UCPD|SDIO|SDMMC|FMC|FSMC|QUADSPI|OCTOSPI|XSPI|DMA|BDMA|MDMA|GPDMA|LPDMA|DMAMUX|DCMI|DCMIPP|LTDC|DMA2D|DSI|IWDG|WWDG|RTC|TAMP|CRC|AES|RNG|PWR|RCC|NVIC|GPIO|SYS|ICACHE|DCACHE|IPCC|HSEM|SUBGHZ|CORDIC|FMAC|DFSDM|MDF|ADF|CRS)[0-9]{0,2}) (.+)$");
 private static final Map<String,String> SUFFIX=Map.ofEntries(
   Map.entry("mode and configuration","模式与配置"),Map.entry("configuration","配置"),
   Map.entry("configuration settings","配置设置"),Map.entry("settings","设置"),
   Map.entry("parameter settings","参数设置"),Map.entry("parameters","参数"),
   Map.entry("mode","模式"),Map.entry("clock source","时钟源"),
   Map.entry("clock selection","时钟选择"),Map.entry("clock mux","时钟选择器"),
   Map.entry("clock","时钟"),Map.entry("prescaler","预分频器"),
   Map.entry("global interrupt","全局中断"),Map.entry("interrupts","中断"),
   Map.entry("interrupt","中断"),Map.entry("kernel clock","内核时钟"),
   Map.entry("input clock","输入时钟"),Map.entry("output clock","输出时钟"),
   Map.entry("dma settings","DMA 设置"),Map.entry("error interrupt","错误中断"),
   Map.entry("event interrupt","事件中断"),Map.entry("request","请求"),
   Map.entry("clock divider","时钟分频"),Map.entry("power mode","电源模式"));
 private static final Pattern UNIT=Pattern.compile("^(.*?)\\s*(\\((?:MHz|kHz|KHz|Hz|ms|ns|us|KB|kBytes|mV|mA|V|bits|bytes)\\))$");
 private static final Pattern INDEX=Pattern.compile("^(Channel|Stream|Slot|Rank|Bank|Filter|Trigger|Request|Clear Channel|DMA Channel|DMA Stream|Input Channel|Output Channel)\\s*([0-9]{1,3})$",Pattern.CASE_INSENSITIVE);
 private static final Pattern BANNER=Pattern.compile("^_+\\s*Parameters for Channel (\\d{1,3})\\s*_+$",Pattern.CASE_INSENSITIVE);
 private static final Map<String,String> NAMES=Map.ofEntries(Map.entry("channel","通道"),Map.entry("stream","数据流"),Map.entry("slot","时隙"),Map.entry("rank","转换序号"),Map.entry("bank","存储区"),Map.entry("filter","滤波器"),Map.entry("trigger","触发器"),Map.entry("request","请求"),Map.entry("clear channel","清零通道"),Map.entry("dma channel","DMA 通道"),Map.entry("dma stream","DMA 数据流"),Map.entry("input channel","输入通道"),Map.entry("output channel","输出通道"));
 static String match(String raw,Map<String,String> exact){
   String s=raw.trim();
   if(s.length()>108 || s.indexOf(' ')<0)return null;
   String unit="";
   Matcher u=UNIT.matcher(s);
   if(u.matches()){
     s=u.group(1).trim();unit=" "+u.group(2);
     String v=exact.get(s);if(v!=null)return v+unit;
   }
   Matcher ip=INSTANCE.matcher(s);
   String prefix="";
   if(ip.matches()){
     prefix=ip.group(1)+" "; s=ip.group(2);
     String known=SUFFIX.get(s.toLowerCase(java.util.Locale.ROOT));
     if(known!=null)return prefix+known+unit;
   }
   Matcher ch=INDEX.matcher(s);
   if(ch.matches())return prefix+NAMES.get(ch.group(1).toLowerCase(java.util.Locale.ROOT))+" "+ch.group(2)+unit;
   Matcher title=BANNER.matcher(s);
   if(title.matches())return prefix+"通道 "+title.group(1)+" 参数";
   return null;
 }
}
