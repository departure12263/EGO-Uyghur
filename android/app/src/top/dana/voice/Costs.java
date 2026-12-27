package top.dana.voice;
import org.json.*;
import java.time.*;
import java.util.*;
import static top.dana.voice.J.*;

final class Costs {
    static final ZoneId ZONE=ZoneId.of("Asia/Shanghai");
    static boolean peak(long time){
        ZonedDateTime t=Instant.ofEpochMilli(time).atZone(ZONE);
        int h=t.getHour();
        return t.getDayOfWeek().getValue()<=5&&((h>=9&&h<12)||(h>=14&&h<18));
    }
    // All cost arithmetic uses 1/100,000,000 CNY, not binary floating-point currency.
    static JSONObject row(JSONObject u,String model,long time){
        int in=Math.max(0,u.optInt("prompt_tokens",0)),out=Math.max(0,u.optInt("completion_tokens",0));
        int hit=clamp(u.optInt("prompt_cache_hit_tokens",obj(u,"prompt_tokens_details").optInt("cached_tokens",0)),0,in);
        boolean pro=model.contains("pro"),busy=peak(time);
        long amount=(hit*(pro?15L:2L)+(in-hit)*(pro?450L:100L)+out*(pro?1350L:400L))*(busy?2:1);
        return o("date",time,"model",model,"input",in,"cached",hit,"output",out,"units",amount,"calls",1,
          "searches",obj(u,"server_tool_use").optInt("tool_search",0),"peak",busy);
    }
    static final String[] KEYS={"calls","input","output","units","cached","searches"};
    static void add(JSONObject sum,JSONObject row){
        for(String k:KEYS)put(sum,k,sum.optLong(k,0)+row.optLong(k,0));
    }
    static String day(long now){return Instant.ofEpochMilli(now).atZone(ZONE).toLocalDate().toString();}
    static JSONObject summarize(JSONObject byDay,JSONArray recent,long now){
        String today=day(now),month=today.substring(0,7);
        JSONObject total=o(),monthly=o();
        Iterator<String> it=byDay.keys();
        while(it.hasNext()){
            String key=it.next();
            JSONObject v=obj(byDay,key);add(total,v);if(key.startsWith(month))add(monthly,v);
        }
        JSONArray days=new JSONArray();
        for(int i=6;i>=0;i--){String s=day(now-86400000L*i);days.put(o("day",s,"sum",obj(byDay,s)));}
        return o("today",obj(byDay,today),"month",monthly,"all",total,"recent",recent,"days",days);
    }
}
