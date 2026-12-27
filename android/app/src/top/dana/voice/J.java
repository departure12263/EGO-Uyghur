package top.dana.voice;
import java.util.*;
import org.json.*;

final class J {
    static JSONObject o(Object... pairs){
        JSONObject obj=new JSONObject();
        for(int i=0;i<pairs.length;i+=2)put(obj,(String)pairs[i],pairs[i+1]);
        return obj;
    }
    static JSONObject put(JSONObject o,String k,Object v){
        try{o.put(k,v);}catch(JSONException e){throw new IllegalArgumentException(e);}return o;
    }
    static JSONObject read(String s){try{return new JSONObject(s);}catch(Exception e){return new JSONObject();}}
    static JSONObject obj(JSONObject o,String k){JSONObject v=o.optJSONObject(k);return v==null?new JSONObject():v;}
    static JSONArray arr(JSONObject o,String k){JSONArray v=o.optJSONArray(k);return v==null?new JSONArray():v;}
    static String str(JSONObject o,String k){return o==null||o.isNull(k)?"":o.optString(k,"");}
    static String ell(String s,int count){return s.length()<=count?s:s.substring(0,s.offsetByCodePoints(0,Math.min(count,s.codePointCount(0,s.length()))))+"…";}
    static String choose(String lang,String zh,String ug,String en){return lang.equals("ug")?ug:lang.equals("en")?en:zh;}
    static int clamp(int x,int lo,int hi){return Math.max(lo,Math.min(hi,x));}
    static String id(){return UUID.randomUUID().toString().replace("-","");}
}
