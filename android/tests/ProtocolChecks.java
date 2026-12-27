package top.dana.voice;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import static top.dana.voice.J.*;
import static java.nio.charset.StandardCharsets.UTF_8;

// Local fixtures only. A URL handler intercepts every HTTPS connection in this JVM.
public final class ProtocolChecks {
    static int assertions;
    static void ok(boolean condition,String label){
        if(!condition)throw new AssertionError(label);
        assertions++;
    }
    static class Sink implements Deep.Events {
        StringBuffer progress=new StringBuffer(); String answer="";int n;
        JSONObject charge;
        public void status(String status){progress.append(status+" ");}
        public void account(JSONObject cost){charge=cost;n++;}
        public void update(String s){answer=s;}
    }
    static String stream(Object... frames){
        String result=": keep-alive\n\n";
        for(Object a:frames)result+="data: "+a+"\n\n";
        return result+"data: [DONE]\n\n";
    }
    static JSONObject choice(JSONObject delta,String finish){
        return o("choices",new JSONArray().put(o("index",0,"delta",delta,"finish_reason",finish==null?JSONObject.NULL:finish)));
    }
    static JSONObject use(){return o("prompt_tokens",1000,"prompt_cache_hit_tokens",400,"completion_tokens",135,
          "server_tool_use",o("tool_search",3,"web_search_requests",2));}
    static JSONObject cite(String link){
        return o("type","url_citation","url_citation",o("title","A & B","url",link,"start_index",0,"end_index",3));
    }
    static String official(){
        JSONObject refs=o("status","completed","kind","search","type","deepseek_web_search","action",o("type","search","queries",new JSONArray().put("test")),"sources",new JSONArray()
          .put(o("title","bad link","url","javascript:alert(1)")).put(o("title","Source \u202e","url","https://examples.org/news/2026","published_at","2026-11-24T12:00Z"))
          .put(o("url","https://a.b@bad.tld/")).put(o("url","http://127.0.0.1/")).put(o("url","https://examples.org/other")));
        JSONObject search=choice(o(),null);
        put(arr(search,"choices").optJSONObject(0),"server_tool_event",o("type","step_started"));
        return stream(choice(o("role","assistant","reasoning_content","internal"),null),search,choice(o("content","ئالتۇن "),null),
          choice(o("content","باھاسى"),null),
          choice(o("server_tool_calls",new JSONArray().put(o("calls",new JSONArray().put(refs),"reasoning_content","r1","index",0)),
               "annotations",new JSONArray().put(cite("https://examples.org/news/2026")).put(cite("https://examples.org/news/2026"))),"stop"),
          o("choices",new JSONArray(),"usage",use()));
    }
    static final String key="simulated-unit-test";
    static final ArrayDeque<Mock> responses=new ArrayDeque<>();
    static class Mock extends HttpURLConnection {
        final byte[] reply; final ByteArrayOutputStream buf=new ByteArrayOutputStream();
        boolean closed;
        Mock(int code,String body){super(null);responseCode=code;reply=body.getBytes(UTF_8);responses.add(this);}
        public void connect(){}
        public void disconnect(){closed=true;}
        public boolean usingProxy(){return false;}
        public int getResponseCode(){return responseCode;}
        public InputStream getInputStream(){return new ByteArrayInputStream(reply);}
        public InputStream getErrorStream(){return getInputStream();}
        public OutputStream getOutputStream(){return buf;}
        JSONObject req(){return read(new String(buf.toByteArray(),UTF_8));}
        void init(URL u){this.url=u;}
    }
    static void mock(){
        URL.setURLStreamHandlerFactory(protocol->!"https".equals(protocol)?null:new URLStreamHandler(){
            protected URLConnection openConnection(URL url)throws IOException{
                if(!url.getHost().equals("api.deepseek.com")&&!url.getHost().equals("api.open-meteo.com"))throw new AssertionError("Unexpected domain");
                Mock m=responses.remove();m.init(url);return m;
            }
        });
    }
    static void transport()throws Exception{
        Mock balance=new Mock(200,o("is_available",true,"balance_infos",new JSONArray().put(o("currency","CNY","total_balance","0.123456"))).toString());
        ok(new Deep().balance(key).getJSONArray("rows").getJSONObject(0).getString("total_balance").equals("0.123456"),"balance");
        ok("/user/balance".equals(balance.getURL().getPath())&&balance.getRequestMethod().equals("GET")&&!balance.getInstanceFollowRedirects(),"balance URL GET");
        ok(("Bearer "+key).equals(balance.getRequestProperty("Authorization")),"auth");
        JSONObject prefs=o("web",true,"model","flash","style","short","think",true);
        Sink s=new Sink();Mock reply=new Mock(200,official());
        JSONObject first=new Deep().ask(key,prefs,new JSONArray(),"ئالتۇننىڭ باھاسى قانچە پۇل؟","",true,s);
        ok("/chat/completions".equals(reply.getURL().getPath())&&reply.getRequestMethod().equals("POST")&&reply.closed,"POST");
        JSONObject body=reply.req();
        ok(body.getBoolean("stream")&&obj(body,"stream_options").optBoolean("include_usage"),"stream usage");
        ok(arr(body,"tools").getJSONObject(0).getString("type").equals("deepseek_web_search"),"web tool");
        ok(arr(body,"tools").length()==1&&str(body,"model").equals(Deep.FLASH),"Flash");
        ok(str(obj(body,"thinking"),"type").equals("enabled"),"thinking");
        ok(!body.toString().contains(key),"no credential in request body");
        ok(str(arr(body,"messages").getJSONObject(0),"content").contains("维吾尔语语音对话"),"speech instructions");
        String written=Deep.instruction(o("ugReply",true),false,true);
        ok(written.contains("不论用户用中文")&&written.contains("维吾尔文")&&!written.contains("跟随用户提问的语言"),"text-to-Uyghur preference");
        ok(Deep.instruction(o("ugReply",false),true,true).contains("维吾尔语语音对话"),"voice always in Uyghur");
        ok(Deep.instruction(o("ugReply",false),false,false).contains("跟随用户提问的语言"),"default follows typed language");
        ok(s.progress.toString().contains("search")&&s.progress.toString().contains("thinking"),"states");
        ok(!s.answer.contains("internal")&&str(first,"a").equals("ئالتۇن باھاسى"),"visible text");
        ok(s.n==1&&s.charge.optInt("searches")==3&&s.charge.optInt("cached")==400,"usage event");
        ok(first.getInt("used")==1135&&first.optBoolean("cited")&&!first.optBoolean("uncertain"),"usage");
        ok(arr(first,"refs").length()==1&&str(arr(first,"refs").getJSONObject(0),"date").equals("2026-11-24"),"deduplicate sources");
        ok(str(arr(first,"refs").getJSONObject(0),"host").equals("examples.org")&&!str(arr(first,"refs").getJSONObject(0),"title").contains("\u202e"),"strip misleading text");
        JSONObject raw=first.getJSONObject("raw");
        JSONArray history=new JSONArray().put(first);
        JSONObject second=Deep.payload(prefs,history,"这是哪个交易所？","",false,0,false);
        ok(arr(second,"messages").length()==4,"follow-up");
        JSONObject prev=arr(second,"messages").getJSONObject(2);
        ok(str(prev,"reasoning_content").equals("internal")&&arr(prev,"server_tool_calls").length()==1,"tool history");
        ok(!second.toString().contains("duration"),"private metadata excluded");
        JSONObject light=Deep.payload(prefs,history,"下一轮","",false,0,true);
        ok(!light.toString().contains("internal")&&!light.toString().contains("server_tool_calls"),"fallback");
        ok(Deep.payload(o("web",false,"model","pro"),history,"test","",false,0,false).getString("model").equals(Deep.PRO),"pro");
        ok(!Deep.payload(o("web",false,"model","pro"),history,"test","",false,0,false).has("tools"),"search disabled");
        JSONObject img=Deep.payload(o("web",false,"model","pro"),history,"test","dGVzdA==",false,0,false);
        ok(str(img,"model").equals(Deep.FLASH)&&img.toString().contains("base64,"),"image input");
        JSONObject link=Deep.payload(prefs,history,"阅读 https://example.org/","",false,0,false);
        ok(arr(link,"tools").length()==2,"web address");
        ok(arr(Deep.payload(prefs,history,"摘要\n\n<reference_document>https://example.com</reference_document>","",false,0,false),"tools").length()==1,"no auto-reading links in doc");
        JSONObject clean=Deep.payload(prefs,new JSONArray(),"another","",false,0,false);
        ok(arr(clean,"messages").length()==2&&!clean.toString().contains("internal"),"fresh conversation");
        ok(raw.toString().equals(first.optJSONObject("raw").toString()),"stored raw");
        new Mock(422,"missing server_tool_calls");
        Mock ok=new Mock(200,official());
        new Deep().ask(key,prefs,history,"again","",false,new Sink());
        ok(!ok.req().toString().contains("server_tool_calls"),"fallback after 422");
        new Mock(400,"context too long");Mock retry=new Mock(200,official());
        JSONObject trunc=new Deep().ask(key,prefs,history,"again","",false,new Sink());
        ok(trunc.optInt("trim")==1&&arr(retry.req(),"messages").length()==2,"context retry");
    }
    static void status()throws Exception{
        List<String> errors=Arrays.asList("badKey","noMoney","badKey","rate","tooLarge","server","request","unsupportedWeb");
        int[] codes={401,402,403,429,413,503,422,400};
        for(int i=0;i<codes.length;i++){
            new Mock(codes[i],i==7?"bad tools":"failed");
            try{new Deep().balance(key);throw new AssertionError("status "+codes[i]);}catch(Deep.Fail failure){ok(errors.get(i).equals(failure.why),"status "+codes[i]);}
        }
        String[] examples={
         stream(choice(o("content","ignored"),"content_filter")),
         stream(choice(o(),"length")),
         stream(choice(o(),"stop")),
         "data: "+choice(o("content","abc"),null).toString()+"\n\n",
         "data: "+o("error",o("type","overloaded"))
        };
        String[] expected={"restricted","limit","empty","interrupted","server"};
        for(int i=0;i<examples.length;i++){
            try{decode(examples[i],"test");throw new AssertionError("error "+i);}catch(Deep.Fail f){ok(f.why.equals(expected[i]),"SSE failure "+i);}
        }
        JSONObject noRef=decode(stream(choice(o("content","test"),"stop")),"今天金价");
        ok(noRef.optBoolean("uncertain"),"unverified current information");
        ok(!decode(stream(choice(o("content","test"),"stop")),"hello").optBoolean("uncertain"),"regular chat");
        ok("dns".equals(Deep.diagnostic(new UnknownHostException(),true)),"DNS error");
        ok("timeout".equals(Deep.diagnostic(new IOException(new SocketTimeoutException()),false)),"timeout through wrapper");
        ok("route".equals(Deep.diagnostic(new NoRouteToHostException(),false)),"no network path");
        ok("tls".equals(Deep.diagnostic(new javax.net.ssl.SSLException("fixture"),false)),"TLS safe error");
        ok("badKey".equals(Deep.diagnostic(new Deep.Fail("badKey"),false)),"balance check auth");
        JSONObject step=choice(o(),null);
        put(arr(step,"choices").getJSONObject(0),"server_tool_event",o("type","step_reasoning_done","step",0));
        JSONObject multi=decode(stream(choice(o("reasoning_content","first"),null),step,choice(o("reasoning_content","last"),null),
            choice(o("content","answer","server_tool_calls",new JSONArray().put(o("index",0,"reasoning_content","first"))),"stop")),"test");
        ok("last".equals(str(obj(multi,"raw"),"reasoning_content")),"previous search steps do not duplicate");
        ok("first".equals(str(arr(obj(multi,"raw"),"server_tool_calls").getJSONObject(0),"reasoning_content")),"original tool messages");
        ok(decode(stream(choice(o("content","answer"),"length")),"hello").optBoolean("cut"),"truncated");
        JSONObject nonStream=decode(o("choices",new JSONArray().put(o("message",o("content","OK"),"finish_reason","stop")),"usage",use()).toString(),"test");
        ok("OK".equals(str(nonStream,"a")),"non-stream payload");
        Deep d=new Deep();d.cancel();
        try{d.balance(key);throw new AssertionError("cancel");}catch(InterruptedException e){assertions++;}
        try{new Deep().balance("not valid");throw new AssertionError("validation");}catch(Deep.Fail f){ok(f.why.equals("needKey"),"invalid key blocked");}
    }
    static JSONObject decode(String response,String question)throws Exception{
        return new Deep().decode(new ByteArrayInputStream(response.getBytes(UTF_8)),Deep.FLASH,question,true,false,System.currentTimeMillis(),new Sink());
    }
    static long tm(String s){return LocalDateTime.parse(s).atZone(Costs.ZONE).toInstant().toEpochMilli();}
    static void cost(){
        long base=tm("2026-12-24T08:59:00"),peak=base+60000;
        ok(!Costs.peak(base)&&Costs.peak(peak),"weekday peak boundary");
        ok(!Costs.peak(tm("2026-12-24T12:00:00"))&&Costs.peak(tm("2026-12-24T14:00:00"))&&!Costs.peak(tm("2026-12-24T18:00:00")),"midday and evening rates");
        ok(!Costs.peak(tm("2026-12-26T11:00:00")),"weekend");
        JSONObject a=Costs.row(use(),Deep.FLASH,base),b=Costs.row(use(),Deep.PRO,peak);
        ok(a.optLong("units")==2*400+100*600+400*135,"flash CNY");
        ok(b.optLong("units")==2*(15*400+450*600+1350*135),"pro CNY");
        JSONObject high=Costs.row(o("prompt_tokens",1048576,"completion_tokens",384000),Deep.PRO,peak);
        ok(high.optLong("units")==2L*(450L*1048576L+1350L*384000),"long charges");
        JSONObject daily=o("2026-12-24",a,"2026-12-22",b,"2026-11-01",b);
        JSONObject sums=Costs.summarize(daily,new JSONArray().put(b),peak);
        ok(obj(sums,"today").optLong("calls")==1&&obj(sums,"month").optLong("calls")==2&&obj(sums,"all").optLong("calls")==3,"day, month, all");
        ok(arr(sums,"days").length()==7&&str(arr(sums,"days").optJSONObject(6),"day").equals("2026-12-24"),"seven days");
        ok(Costs.row(o("prompt_tokens",67,"prompt_tokens_details",o("cached_tokens",88)),Deep.FLASH,base).optInt("cached")==67,"cache cap");
    }
    static void window()throws Exception{
        JSONArray all=new JSONArray();for(int n=0;n<1024;n++)all.put(o("q","q"+n,"a","a"+n,"span",1024));
        int room=Deep.windowStart(o("web",false),all,"test","",false,8192);
        ok(room>8&&room<32,"reserve prompt and response");
        ok(Deep.windowStart(o("web",true),all,"维".repeat(100000),"",false,8192)>room+275,"large multilingual input");
        ok(Deep.first(all,1048576)==0,"1M context");
        ok(Deep.first(all,1048575)==1,"overflow one token");
        ok(Deep.first(all,1048576-16384)==16,"reserve completion");
        ok(Deep.first(all,0)==1024,"keep current question");
        JSONArray inputs=arr(Deep.payload(o("web",false),all,"new","",false,0,false),"messages");
        ok(inputs.length()==2050&&str(inputs.getJSONObject(1),"content").equals("q0")&&str(inputs.getJSONObject(2048),"content").equals("a1023"),"no fixed 28-message cap");
        JSONObject raw=o("role","assistant","content","answer"),item=o("raw",raw,"q","q","a","answer","web",true,"model",Deep.FLASH);
        Deep.payload(o("think",true),new JSONArray().put(item),"more","",false,0,false);
        ok(!raw.has("reasoning_content"),"previous result preserved on switch");
    }
    static void weather()throws Exception{
        ServiceClock sc=new ServiceClock();
        long actual=tm("2026-12-27T03:21:00"),local=actual-12702000L;
        sc.record(false,actual,local,2000);
        ok(sc.needSecondSource(local,2000),"request a second timestamp after VM clock drift");
        ok(sc.authoritative(local,2000)==local,"no unilateral change");
        sc.record(true,actual-3600000L,local,2000);
        ok(sc.authoritative(local,2000)==local,"conflicting service times rejected");
        sc.record(true,actual+1000,local+1000,3000);
        ok(sc.authoritative(local+26000,28000)==actual+26000,"agreement with monotonic elapsed time");
        ok(!sc.needSecondSource(local+2000,4000),"avoid duplicate time requests");
        ok(sc.authoritative(actual,5000)==actual,"device clock repaired");
        ok(sc.authoritative(local+1800000,1802000)==local+1800000,"expired time sample");
        ok(Weather.request("بۈگۈن كورلىدا ھاۋا قانداق؟",false)==0,"Uyghur local weather");
        ok(Weather.request("ئەتەچۇ؟",true)==1&&Weather.request("ئەتەچۇ؟",false)==-1,"follow-up weather");
        ok(Weather.request("后天库尔勒天气怎么样",false)==2,"Chinese weather");
        for(String s:new String[]{"明天从库尔勒到乌鲁木齐的火车票","بۈگۈن ئالتۇن باھاسى قانچە پۇل","特朗普有没有下台","喀什天气","上周库尔勒天气","ئۈرۈمچىدە ھاۋا قانداق","黄金一克多少度纯度"})
            ok(Weather.request(s,true)<0,"general search "+s);
        long when=tm("2026-12-26T11:31:00")/1000;
        String fixture=o("current",o("time","2026-12-26T11:30","temperature_2m",-2.4,"weather_code",0),
          "daily",o("time",new JSONArray().put("2026-12-26").put("2026-12-27"),
                    "temperature_2m_min",new JSONArray().put(-9.9).put(-10.3),
                    "temperature_2m_max",new JSONArray().put(3.21).put(2.8),
                    "weather_code",new JSONArray().put(1).put(85))).toString();
        Weather today=new Weather(fixture,0,when),tomorrow=new Weather(fixture,1,when);
        ok(today.voice.contains("ئىككى")&&today.voice.contains("ئوچۇق")&&today.voice.contains("تۆۋەن"),"negative temperature");
        ok(tomorrow.voice.contains("ئەتە")&&tomorrow.voice.contains("قارلىق"),"tomorrow snow");
        ok(today.observation.contains("-2°C")&&today.observation.contains("UTC+8"),"observation label");
        try{new Weather(fixture,1,when+43200);throw new AssertionError("stale");}catch(IOException e){ok("stale".equals(Deep.diagnostic(e,true)),"old forecast rejected");}
    }
    public static void main(String[] args)throws Exception{
        mock();transport();status();cost();window();weather();
        ok(responses.isEmpty(),"unused mock response");
        System.out.println("Protocol, streaming, usage, context, weather OK. Assertions: "+assertions);
    }
}
