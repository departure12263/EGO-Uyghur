package top.dana.voice;
import java.io.*;
import java.net.*;
import java.time.*;
import java.util.Locale;
import org.json.*;

final class Weather {
    static final String URL_KORLA="https://api.open-meteo.com/v1/forecast?latitude=41.76055&longitude=86.15231&current=temperature_2m,weather_code&daily=temperature_2m_max,temperature_2m_min,weather_code&timezone=Asia%2FShanghai&forecast_days=3";
    static final String fail="ھازىر كورلىنىڭ ھاۋا رايى ئۇچۇرىنى ئالالمىدىم. سەل تۇرۇپ قايتا سوراپ بېقىڭ.";
    static int request(String text, boolean follow){
        String q=text.toLowerCase(Locale.ROOT).replaceAll("[\\s\\p{P}ـ\\u200c\\u200d\\u064b-\\u065f]","").replace('ک','ك').replace('ی','ي');
        boolean city=q.matches(".*(كورل|كۆرل|قورل|گورل|كورۇلا|كۇرلا|库尔勒|korla|kurla|корла).*");
        boolean ask=q.matches(".*(ھاۋا|ھاۋۇ|تېمپېراتۇر|تېمپىراتۇر|گىراد|گېراد|گراد|گىرادۇس|دەرىجە|ئىسسىق|سوغۇق|يامغۇر|قاريا|天气|气温|温度|几度|多少度|temperature|weather).*");
        boolean generic=q.matches("(ھازىر|بۈگۈن|ئەتە|ئۆگۈن|ئۆگۈنى|بۈگۈنكى|ئەتەكى|بۇيەردە|今天|明天|后天|现在|ھازىرقى)*(ھاۋا|تېمپېراتۇر|نەچچەگىراد|قانچەگىراد|نەچچەگراد|قانچەگراد|天气|气温|几度|多少度).*");
        boolean next=follow&&q.matches("(ئۇنداقتا|ئەمسە|那)?(ئەتە|ئۆگۈن|بۈگۈن|ھازىر|明天|后天|今天|现在)(چۇ|呢|قانداق)?");
        if(!(city&&ask||generic||next))return -1;
        if(q.matches(".*(ھاۋايولى|ھاۋائى|ھاۋابوشلۇق|بېلەت|بىلەت|باھاسى|پويىز|ئالتۇن|خەۋەر|机票|航空|票价|金价|新闻|污染|质量|指数|湿度|能见度|气压|雷达|预警|ئۈرۈمچى|قەشقەر|ئاقسۇ|伊宁|北京|喀什|乌鲁木齐).*"))return -1;
        if(q.matches(".*(تۈنۈگۈن|كېلەرھەپتە|ئالدىنقى|بۇھەپتە|昨天|上周|下周|一周|去年).*"))return -1;
        if(q.contains("ئۆگۈن")||q.contains("后天"))return 2;
        if(q.contains("ئەتە")||q.contains("明天"))return 1;
        return 0;
    }
    static String degree(double degrees){
        int v=(int)Math.round(degrees),x=Math.abs(v);
        String[] units={"نۆل","بىر","ئىككى","ئۈچ","تۆت","بەش","ئالتە","يەتتە","سەككىز","توققۇز"};
        String[] tens={"","ئون","يىگىرمە","ئوتتۇز","قىرىق","ئەللىك","ئاتمىش","يەتمىش","سەكسەن","توقسان"};
        return (v<0?"نۆلدىن تۆۋەن ":"")+(x<10?units[x]:tens[x/10]+(x%10==0?"":" "+units[x%10]))+" گىرادۇس";
    }
    static String sky(int c){
        if(c==0)return "ھاۋا ئوچۇق";
        if(c==1||c==2)return "ھاۋا قىسمەن بۇلۇتلۇق";
        if(c==3)return "ھاۋا بۇلۇتلۇق";
        if(c==45||c==48)return "تۇمانلىق";
        if(c>=95)return "گۈلدۈرمامىلىق يامغۇر";
        if(c>=71&&c<=77||c==85||c==86)return "قارلىق";
        if(c>=51&&c<=67||c>=80&&c<=82)return "يامغۇرلۇق";
        return "";
    }
    static final class Stale extends IOException{}
    final String summary,voice,observation;
    final long fetchedAt;
    static double temp(double v)throws IOException{if(!Double.isFinite(v)||v< -80||v>65)throw new IOException();return v;}
    Weather(String raw,int day,long now)throws Exception{
        JSONObject root=new JSONObject(raw),cur=root.getJSONObject("current"),daily=root.getJSONObject("daily");
        String stamp=cur.getString("time");
        LocalDateTime t=LocalDateTime.parse(stamp);
        ZoneOffset zone=ZoneOffset.ofHours(8);
        long dt=now-t.toEpochSecond(zone);
        if(dt>5400||dt< -1200||!t.toLocalDate().plusDays(day).toString().equals(daily.getJSONArray("time").getString(day)))throw new Stale();
        double current=temp(cur.getDouble("temperature_2m"));
        observation=Math.round(current)+"°C · "+stamp.replace('T',' ')+" (UTC+8)";
        fetchedAt=now;
        double lo=temp(daily.getJSONArray("temperature_2m_min").getDouble(day));
        double hi=temp(daily.getJSONArray("temperature_2m_max").getDouble(day));
        if(lo>hi)throw new IOException();
        String desc=sky(day==0?cur.getInt("weather_code"):daily.getJSONArray("weather_code").getInt(day));
        String range="ئەڭ تۆۋەن تېمپېراتۇرا "+degree(lo)+"، ئەڭ يۇقىرى تېمپېراتۇرا "+degree(hi)+".";
        voice=(day==0?"ھازىر كورلىدا تېمپېراتۇرا تەخمىنەن "+degree(current)+". ":(day==1?"ئەتە":"ئۆگۈن")+" كورلىدا ")+(desc.isEmpty()?"":desc+". ")+(day==0?"بۈگۈن ":"")+range;
        summary="库尔勒  ·  "+(day==0?"当前 "+Math.round(current)+"°C   今日":day==1?"明天":"后天")+" "+Math.round(lo)+" 至 "+Math.round(hi)+"°C\nOpen-Meteo  ·  "+stamp.replace('T',' ')+" 北京时间";
    }
    static Weather fetch(int day)throws Exception{
        HttpURLConnection c=(HttpURLConnection)new URL(URL_KORLA).openConnection();
        c.setConnectTimeout(8500);c.setReadTimeout(9500);c.setUseCaches(false);c.setInstanceFollowRedirects(false);
        c.setRequestProperty("Cache-Control","no-cache");
        try{
            if(c.getResponseCode()!=200)throw new IOException("天气接口异常");
            ServiceClock.observe(c);
            try(InputStream in=c.getInputStream();ByteArrayOutputStream data=new ByteArrayOutputStream()){
                byte[] buf=new byte[2048];int n;
                while((n=in.read(buf))!=-1){
                    if(Thread.currentThread().isInterrupted()||data.size()>32768)throw new IOException();
                    data.write(buf,0,n);
                }
                if(ServiceClock.LIVE.needSecondSource(System.currentTimeMillis(),ServiceClock.mono())){
                    if(Thread.currentThread().isInterrupted())throw new InterruptedException();
                    try{Deep.reachable();}catch(IOException ignored){}
                }
                return new Weather(data.toString("UTF-8"),day,ServiceClock.now()/1000);
            }
        }finally{c.disconnect();}
    }
}
