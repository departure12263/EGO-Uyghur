package top.dana.voice;
import android.app.*;
import android.content.*;
import android.os.*;
import android.net.*;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import java.lang.ref.*;
import org.json.*;
import static top.dana.voice.J.*;

final class Engine {
    static Engine app;
    static synchronized Engine get(Context c){
        if(app==null)app=new Engine(c.getApplicationContext());
        return app;
    }
    final Context ctx;
    final Handler handler=new Handler(Looper.getMainLooper());
    final Vault vault;
    final Household house;
    final Family family;
    int taskId=-1;
    volatile boolean visible,manual;
    volatile String lastAnswer="",homeAnswer="";
    // Only the existing speech worker may play. The UI can post one request while
    // a capture is waiting. Capture must release AudioRecord before synthesis.
    private static final class Replay {
        final String text;
        final int generation;
        Replay(String value,int generation){text=value;this.generation=generation;}
    }
    private volatile Replay requestedReplay;
    volatile boolean replaying;
    volatile int replayIndex=-1;
    volatile boolean endVoice;
    volatile Family.Pending tap;
    volatile boolean byTouch;
    void acceptOnScreen(Family.Pending target){
        if(!visible||target==null||family.pending!=target||!phase.equals("listen")||!target.voice||!house.unlocked())return;
        if(target.step==Family.Step.ADD||target.step==Family.Step.CALL||target.step==Family.Step.REMOVE)tap=target;
    }
    boolean screenReady(){
        Family.Pending target=family.pending;
        return target!=null&&target==tap&&target.voice;
    }
    long lastSubmitAt;
    String lastSubmit="";
    void refreshAlerts(){Alerts.refresh(ctx);}
    void localAnswer(String message){
        homeAnswer=message;
        send(o("type","homeReply","text",message,"id",session,"localReply",localReply(),
               "replayable",!message.isEmpty()&&message.equals(lastAnswer)&&!family.waiting()));
    }
    // Local commands never enter the cloud transcript or the history store.
    String localReply(){
        String text=homeAnswer;
        JSONArray current=turns;
        JSONObject tail=current.optJSONObject(current.length()-1);
        return text.isEmpty()||tail!=null&&text.equals(str(tail,"a"))?"":text;
    }
    final AudioIO.Pack weights;
    WordDecoder vocabulary;
    final ExecutorService local=Executors.newSingleThreadExecutor();
    final ExecutorService work=Executors.newSingleThreadExecutor();
    final ExecutorService synthesis=Executors.newSingleThreadExecutor();
    volatile Future<short[]> nextAudio;
    final ExecutorService net=Executors.newSingleThreadExecutor();
    WeakReference<Main> ui=new WeakReference<>(null);
    volatile String phase="idle",mode="",draft="",partial="",phrase="",progress="",failure="";
    volatile boolean busy,micStarting,micLive,cancel,skip,stopWhenReady,connected,loading;
    volatile Deep request;
    volatile Speech speech;
    volatile Thread thread;
    volatile JSONObject cfg;
    volatile String session=id();
    volatile JSONArray turns=new JSONArray();
    volatile boolean temp;
    volatile String image="",imageLabel="",clipText="";
    volatile boolean attached;
    volatile int generation=0,editing=-1;
    volatile JSONObject cached;
    volatile boolean diagnosing,checking;
    volatile Weather previewWeather;
    long lastLevel;
    Engine(Context c){
        ctx=c;vault=new Vault(c);weights=new AudioIO.Pack(c);cfg=vault.settings();temp=cfg.optBoolean("private")||!cfg.optBoolean("history",true);
        house=new Household(this);family=new Family(Alerts.get(ctx),house);
        connected=vault.linked();cached=read(vault.p.getString("balance","{}"));
        local.execute(()->{try{vault.loadIndex();list();}catch(Exception e){notice("storeError");}});
    }
    String lang(){return cfg.optString("lang","zh");}
    boolean personal(){return ctx.getFileStreamPath("mine.bin").isFile();}
    void attach(Main m){ui=new WeakReference<>(m);attached=true;}
    void detach(Main m){if(ui.get()==m){attached=false;ui.clear();}}
    void send(JSONObject data){
        if(!attached)return;
        handler.post(()->{Main m=ui.get();if(m!=null&&m.ready)m.deliver(data);});
    }
    void notice(String k){send(o("type","toast","key",k));}
    void state(){
        send(o("type","state","phase",phase,"mode",mode,"busy",busy,"step",progress,"failure",failure,
            "canReplay",canReplay(),"canReplayTurn",canReplayTurn(),"replaying",replaying,"replayIndex",replayIndex));
    }
    void set(String p){if(cancel)return;phase=p;state();}
    void meter(double n){
        long t=SystemClock.elapsedRealtime();if(t-lastLevel<72)return;lastLevel=t;
        send(o("type","level","n",n));
    }
    void settings(){
        send(o("type","settings","prefs",cfg,"linked",connected,"phrase",personal()?vault.p.getString("phrase",""):"سالام ئېگو",
               "customWake",personal(),"account",cached));
    }
    void list(){send(o("type","list","rows",vault.rows()));}
    void usage(){send(o("type","usage","data",vault.usage(),"account",cached));}
    void snapshot(){
        settings();local.execute(this::list);usage();view();state();
        send(o("type","checking","on",checking));
        if(diagnosing)send(o("type","diagnostic","active",true,"api","checking","meteo","checking"));
        if(!partial.isEmpty())send(o("type","partial","text",partial));
        if(!imageLabel.isEmpty())send(o("type","file","name",imageLabel,"picture",!image.isEmpty()));
    }
    static JSONObject display(JSONObject row,int k){
        return o("q",str(row,"display").isEmpty()?str(row,"q"):str(row,"display"),"a",str(row,"a"),"ts",row.optLong("ts"),"cost",row.optJSONObject("cost"),
             "refs",arr(row,"refs"),"model",str(row,"model"),"cited",row.optBoolean("cited"),"uncertain",row.optBoolean("uncertain"),
             "cut",row.optBoolean("cut"),"trim",row.optInt("trim"),"voice",row.optBoolean("voice"),"file",str(row,"file"),"index",k);
    }
    void view(){
        JSONArray all=turns,out=new JSONArray();int size=editing<0?all.length():Math.min(editing,all.length()),n=0,i=size-1;
        int wanted=28;
        for(;i>=0&&size-i<=wanted;i--){
            JSONObject row=all.optJSONObject(i);if(row==null)break;
            n+=str(row,"q").length()+str(row,"a").length();
            if(n>300000&&size-1>i)break;
        }
        for(int k=i+1;k<size;k++){
            out.put(display(all.optJSONObject(k),k));
        }
        int used=size==0?0:all.optJSONObject(size-1).optInt("used");
        send(o("type","session","id",session,"turns",out,"older",i+1,"total",size,"temp",temp,"draft",draft,"used",used,
               "localReply",draft.isEmpty()?localReply():"",
               "replayable",!lastAnswer.isEmpty()&&lastAnswer.equals(homeAnswer)&&!family.waiting()));
    }
    void openOlder(int end){
        JSONArray all=turns,out=new JSONArray();
        end=clamp(end,0,all.length());int start=end,n=0;
        while(start>0&&end-start<20){
            JSONObject r=all.optJSONObject(start-1);n+=str(r,"q").length()+str(r,"a").length();
            if(n>250000&&start!=end)break;
            start--;
        }
        for(int i=start;i<end;i++)out.put(display(all.optJSONObject(i),i));
        send(o("type","older","id",session,"items",out,"older",start));
    }
    void save(){
        if(temp||!cfg.optBoolean("history",true)||cfg.optBoolean("private")||turns.length()==0)return;
        String sid=session;JSONArray all=turns;
        local.execute(()->{try{vault.store(sid,all);list();}catch(Exception e){notice("storeError");}});
    }
    void clearFile(){image=imageLabel=clipText="";send(o("type","file","name",""));}
    void blank(){
        clearReplay();family.reset();homeAnswer=lastAnswer=lastSubmit="";
        generation++;session=id();turns=new JSONArray();temp=cfg.optBoolean("private")||!cfg.optBoolean("history",true);
        failure=draft=partial="";editing=-1;clearFile();view();
    }
    void freshAfterRemoval(){
        if(busy){stopWhenReady=true;stop();}else{micStarting=false;blank();state();}
    }
    void startNew(){
        if(busy){stopWhenReady=true;stop();return;}
        if(micStarting)stop();
        blank();state();
    }
    void select(String sid){
        if(busy||loading)return;
        int serial=++generation;loading=true;
        local.execute(()->{
            try{
                JSONArray history=vault.load(sid);
                handler.post(()->{
                    loading=false;if(serial!=generation||busy)return;
                    family.reset();homeAnswer=lastAnswer="";
                    session=sid;temp=cfg.optBoolean("private")||!cfg.optBoolean("history",true);
                    turns=history;
                    if(history.length()>0)homeAnswer=lastAnswer=str(history.optJSONObject(history.length()-1),"a");
                    failure=partial=draft="";clearFile();view();state();
                });
            }catch(Exception e){loading=false;notice("storeError");}
        });
    }
    void change(String k,Object v){
        if(k.equals("private")||k.equals("history")){
            if(busy){notice("stopFirst");return;}
        }
        cfg=vault.change(k,v);settings();
        if(k.equals("private")||k.equals("history"))blank();
        if(k.equals("quiet")){Main m=ui.get();if(m!=null)m.secure();}
    }
    void history(String op,String sid,String title){
        if(busy){notice("stopFirst");return;}
        boolean reset=op.equals("clear")||op.equals("delete")&&session.equals(sid);
        if(reset)blank();
        local.execute(()->{
            try{vault.modify(op,sid,title);list();}catch(Exception e){notice("storeError");}
        });
    }
    void balance(String replacement){
        if(checking)return;
        if(!connected&&replacement==null){notice("needKey");return;}
        checking=true;
        send(o("type","checking","on",true));
        net.execute(()->{
            try{
                if(replacement!=null&&replacement.isEmpty()){
                    vault.saveKey("");connected=false;cached=o();settings();usage();notice("removedKey");return;
                }
                String key=replacement==null?vault.key():replacement;
                JSONObject b=new Deep().balance(key);
                if(replacement!=null)vault.saveKey(key);
                connected=true;cached=b;vault.p.edit().putString("balance",b.toString()).apply();settings();usage();
                notice(replacement==null?"updated":"linked");
            }catch(Exception e){notice(error(e));}
            finally{checking=false;send(o("type","checking","on",false));}
        });
    }
    void diagnose(){
        if(diagnosing)return;
        diagnosing=true;previewWeather=null;
        send(o("type","diagnostic","active",true,"api","checking","meteo","checking"));
        net.execute(()->{
            String api="network",meteo="network";
            try{
                if(connected){
                    JSONObject b=new Deep().balance(vault.key());
                    cached=b;vault.p.edit().putString("balance",b.toString()).apply();
                    api=b.optBoolean("available")?"connectionOK":"noMoney";settings();usage();
                }else api=Deep.reachable()?"connectionNoKey":"network";
            }catch(Exception e){api=Deep.diagnostic(e,false);}
            send(o("type","diagnostic","active",true,"api",api,"meteo","checking"));
            Weather weather=null;
            try{weather=Weather.fetch(0);meteo="connectionOK";}catch(Exception e){meteo=Deep.diagnostic(e,true);}
            previewWeather=weather;diagnosing=false;
            send(o("type","diagnostic","active",false,"api",api,"meteo",meteo,"observation",weather==null?"":weather.observation,"adjusted",ServiceClock.adjusted()));
            usage();
        });
    }
    void previewWeather(){
        Weather data=previewWeather;
        if(data==null||Math.abs(ServiceClock.now()/1000-data.fetchedAt)>900){
            notice("recheck");diagnose();return;
        }
        execute("play",null,()->nativeRead(data.voice));
    }
    static String error(Throwable e){
        if(e instanceof Deep.Fail)return ((Deep.Fail)e).why;
        if(e instanceof UnknownHostException||e instanceof SocketException||e instanceof SocketTimeoutException||e instanceof javax.net.ssl.SSLException)return "network";
        if(e instanceof JSONException)return "badReply";
        if(e instanceof java.security.GeneralSecurityException)return "keyStore";
        if(e instanceof SecurityException)return "permission";
        if(e instanceof OutOfMemoryError)return "memory";
        if(e instanceof LinkageError||e.getClass().getName().contains("onnxruntime"))return "modelError";
        return "generalError";
    }
    interface Task {void run()throws Exception;}
    void execute(String kind,Ear service,Task job){
        if(busy||loading){notice("busy");if(service!=null)service.end();return;}
        busy=true;micLive=service!=null;mode=kind;failure="";cancel=false;skip=false;progress="";
        phase=kind.equals("text")?"fetch":"prepare";state();
        work.execute(()->{
            thread=Thread.currentThread();Thread.interrupted();
            try{check();job.run();}
            catch(Throwable e){
                if(!cancel&&!(e instanceof InterruptedException)){
                    failure=error(e);notice(failure);
                    if(micLive){
                        if(kind.equals("talk")||kind.equals("wake"))spokenFailure(failure);
                        else try{AudioIO.tone(true);}catch(Exception ignore){}
                    }
                }
            }finally{
                thread=null;Thread.interrupted();request=null;
                if(!draft.isEmpty()&&!stopWhenReady&&kind.equals("text")){send(o("type","restore","text",draft,"replace",editing));}
                draft=partial="";editing=-1;
                if(speech!=null){speech.close();speech=null;}
                handler.post(()->{
                    clearReplay();
                    if(micLive){tap=null;family.reset();}
                    micLive=false;
                    if(service!=null)service.end();
                    phase="idle";mode=progress="";busy=cancel=skip=false;
                    if(stopWhenReady){stopWhenReady=false;blank();}else view();
                    state();
                });
            }
        });
    }
    void check()throws InterruptedException{if(cancel)throw new InterruptedException();Speech.check();}
    void stop(){
        if(family.waiting())homeAnswer=lastAnswer;
        family.reset();tap=null;manual=false;micStarting=false;cancel=true;requestedReplay=null;
        Deep d=request;if(d!=null)d.cancel();
        Thread t=thread;if(t!=null)t.interrupt();
        Future<short[]> future=nextAudio;if(future!=null)future.cancel(true);
        Speech sp=speech;if(sp!=null)sp.interruptInference();
        if(!busy){phase="idle";cancel=false;state();}
    }
    Speech speech()throws Exception{
        check();
        if(speech==null)speech=new Speech(weights);
        return speech;
    }
    String transcribe(short[] samples)throws Exception{
        Speech localSpeech=speech();
        if(vocabulary==null){
            try{vocabulary=new WordDecoder(ctx.getAssets().open("words.bin"),2.7);}
            catch(IOException ignored){}
        }
        if(vocabulary!=null){
            vocabulary.commands=mode.equals("talk")||mode.equals("wake");
            localSpeech.decoder=vocabulary::decode;
        }
        return localSpeech.transcribe(samples);
    }
    Future<short[]> render(Speech model,String line,String tone,int speed){
        return synthesis.submit(()->{check();return model.render(line,tone,speed);});
    }
    void nativeRead(String text)throws Exception{ nativeRead(text,cfg.optInt("speed",100)); }
    void nativeRead(String text,int speed)throws Exception{
        List<String> parts=Pronounce.parts(text);
        if(parts.isEmpty())throw new Deep.Fail("onlyUg");
        Speech model=speech();
        String tone=cfg.optString("tone","clear");
        // Synthesize just one sentence ahead while the current sentence plays.
        nextAudio=render(model,parts.get(0),tone,speed);
        try{
            for(int i=0;i<parts.size();i++){
                check();progress=(i+1)+" / "+parts.size();
                if(!nextAudio.isDone())set("synth");
                short[] pcm;
                try{pcm=nextAudio.get();}
                catch(ExecutionException e){
                    Throwable cause=e.getCause();
                    if(cause instanceof Exception)throw (Exception)cause;
                    if(cause instanceof Error)throw (Error)cause;
                    throw e;
                }
                check();
                nextAudio=i+1<parts.size()?render(model,parts.get(i+1),tone,speed):null;
                set("speak");AudioIO.play(pcm,this::meter);
                if(i+1<parts.size())Thread.sleep(130);
            }
        }finally{
            if(nextAudio!=null&&!nextAudio.isDone()){nextAudio.cancel(true);model.interruptInference();}
            nextAudio=null;progress="";
        }
    }
    void say(String text)throws Exception{
        if(Pronounce.ug(text))nativeRead(text);
        else{
            set("speak");SystemRead.play(ctx,text,cfg.optInt("speed",100));
        }
    }
    JSONArray context(){
        JSONArray old=turns;
        if(editing<0||editing>=old.length())return old;
        JSONArray copy=new JSONArray();
        for(int i=0;i<editing;i++)copy.put(old.optJSONObject(i));
        return copy;
    }
    void accepted(JSONObject turn){
        JSONArray copy=new JSONArray(),old=context();
        for(int i=0;i<old.length();i++)copy.put(old.optJSONObject(i));
        lastAnswer=homeAnswer=str(turn,"a");
        copy.put(turn);turns=copy;editing=-1;draft=partial="";
        save();view();usage();
    }
    boolean localWeather(String q,JSONObject prefs,boolean voice)throws Exception{
        if(!voice||!prefs.optBoolean("web",true))return false;
        int day=Weather.request(q,turns.length()>0&&turns.optJSONObject(turns.length()-1).optBoolean("korla"));
        if(day<0||q.length()>64)return false;
        set("weather");Weather data;
        try{data=Weather.fetch(day);}catch(Exception e){check();return false;}
        check();
        JSONArray refs=new JSONArray().put(o("url","https://open-meteo.com/","host","open-meteo.com","title","Open-Meteo · "+data.summary.split("·")[data.summary.split("·").length-1].replace("北京时间","UTC+8"),"date",""));
        JSONObject turn=o("q",q,"a",data.voice,"ts",ServiceClock.now(),"web",true,"korla",true,"refs",refs,"voice",true,"model","Open-Meteo","cited",true,
          "used",(turns.length()==0?0:turns.optJSONObject(turns.length()-1).optInt("used"))+(q.length()+data.voice.length()));
        accepted(turn);nativeRead(data.voice);return true;
    }
    boolean localAction(String q,boolean voice,boolean follow)throws Exception{
        String norm=Family.clean(q);
        if(voice&&norm.length()>6&&Family.clean(homeAnswer).equals(norm)){
            family.reset();endVoice=true;return true;
        }
        if(Family.control(norm)){
            boolean ringing=false;
            for(JSONObject r:family.plan.all())if(Planner.ringing(r))ringing=true;
            if(!ringing){
                family.reset();endVoice=true;localAnswer(choose(lang(),"已停止","توختىتىلدى","Stopped"));return true;
            }
        }
        boolean slow=Family.slow(norm);
        if(slow||Family.repeat(norm)){
            if(!voice)send(o("type","clearInput"));
            Family.Pending target=family.pending;
            if(target!=null&&(target.page!=family.page||target.voice!=voice||family.plan.d.elapsed()>target.deadline)){
                family.reset();localAnswer(family.cancelled());return true;
            }
            String text=target==null?lastAnswer:homeAnswer;
            if(text.isEmpty())text=choose(voice?"ug":lang(),"还没有可重复的回答。","تېخى جاۋاب يوق.","No previous reply.");
            localAnswer(text);
            replaying=true;
            try{readOffline(target==null?lastSpokenText(text):text,slow?80:cfg.optInt("speed",100));}
            finally{clearReplay();}
            return true;
        }
        String answer=family.handle(q,lang(),voice);
        if(answer==null&&voice&&!VoiceGate.plausible(q,lastAnswer,follow)){
            answer=family.unclear();endVoice=true;
        }
        if(answer==null)return false;
        check();
        if(!family.waiting())lastAnswer=answer;
        editing=-1;draft=partial="";
        if(!voice)send(o("type","clearInput"));
        localAnswer(answer);refreshAlerts();
        if(voice){
            if(house.inCall()){endVoice=true;return true;}
            nativeRead(answer);
        }
        return true;
    }
    void ask(String q,boolean voice)throws Exception{ask(q,voice,false);}
    void ask(String q,boolean voice,boolean follow)throws Exception{
        check();JSONObject prefs=cfg;
        String img=voice?"":image,file=voice?"":imageLabel,doc=voice?"":clipText;
        // Never parse attachment content, history edits or assistant text as actions.
        if(img.isEmpty()&&doc.isEmpty()&&editing<0&&localAction(q,voice,follow))return;
        family.reset();
        partial="";draft=q;
        send(o("type","begin","text",q,"file",file));
        if(localWeather(q,prefs,voice))return;
        String key=vault.key();
        String user=doc.isEmpty()?q:q+"\n\n<reference_document>\n"+doc+"\n</reference_document>";
        Deep bot=request=new Deep();check();
        set(prefs.optBoolean("think")?"thinking":"fetch");
        JSONObject turn=bot.ask(key,prefs,context(),user,img,voice,new Deep.Events(){
            public void status(String p){set(p);}
            public void update(String text){
                if(cancel)return;
                partial=text;
                if(!phase.equals("answer"))set("answer");
                send(o("type","partial","text",text));
            }
            public void account(JSONObject cost){vault.record(cost);usage();}
        });
        check();request=null;
        if(!file.isEmpty()){
            put(turn,"file",file);put(turn,"display",q);clearFile();
        }
        accepted(turn);
        if(voice||prefs.optBoolean("read")||prefs.optBoolean("ugReply")){
            String text=str(turn,"a");
            if((voice||prefs.optBoolean("ugReply"))&&!Pronounce.ug(text))text="كەچۈرۈڭ، جاۋابنى ئۇيغۇرچە ئوقۇيالمىدىم. قايتا سوراپ بېقىڭ.";
            if(turn.optBoolean("uncertain")&&Pronounce.ug(text))text="بۇ ئۇچۇر تور مەنبەسىدىن دەلىللەنمىدى. "+text;
            say(text);
        }
    }
    void submit(String q,int replace){
        if(busy||loading){notice("busy");return;}
        if(q.trim().isEmpty()||q.length()>120000){notice("tooLarge");return;}
        long now=SystemClock.elapsedRealtime();
        if(q.equals(lastSubmit)&&now-lastSubmitAt<1200){state();return;}
        lastSubmit=q;lastSubmitAt=now;
        if(replace>=0&&replace<turns.length()){
            editing=replace;view();
        }
        execute("text",null,()->ask(q.trim(),false));
    }
    boolean canReplayTurn(){
        if(loading||micStarting||cancel||stopWhenReady||replaying||manual||family.waiting())return false;
        if(!busy)return true;
        return micLive&&(mode.equals("wake")||mode.equals("talk"))&&
            (phase.equals("armed")||phase.equals("listen"));
    }
    boolean canReplay(){
        return !lastAnswer.isEmpty()&&homeAnswer.equals(lastAnswer)&&canReplayTurn();
    }
    private String spokenText(JSONObject row){
        String text=str(row,"a");
        if(row.optBoolean("uncertain")&&Pronounce.ug(text))return "بۇ ئۇچۇر تور مەنبەسىدىن دەلىللەنمىدى. "+text;
        return text;
    }
    private String lastSpokenText(String answer){
        JSONArray all=turns;
        JSONObject latest=all.optJSONObject(all.length()-1);
        return latest!=null&&answer.equals(str(latest,"a"))?spokenText(latest):answer;
    }
    void replayLast(){
        if(canReplay())requestReplay(lastSpokenText(lastAnswer),-1);
    }
    void speakTurn(int index){
        JSONObject row=turns.optJSONObject(index);
        if(row!=null&&!row.optBoolean("error"))requestReplay(spokenText(row),index);
    }
    private void readOffline(String text,int speed)throws Exception{
        check();
        if(house.inCall())throw new InterruptedException();
        if(Pronounce.ug(text))nativeRead(text,speed);
        else{set("speak");SystemRead.playOffline(ctx,text,speed);}
    }
    private synchronized void requestReplay(String text,int index){
        if(text.trim().isEmpty()||!canReplayTurn()||house.inCall())return;
        replayIndex=index;replaying=true;
        Replay job=new Replay(text,generation);
        if(micLive){
            requestedReplay=job;state();
        }else{
            execute("play",null,()->playReplay(job));
        }
    }
    private synchronized void clearReplay(){
        requestedReplay=null;replayIndex=-1;replaying=false;
    }
    private void playReplay(Replay job)throws Exception{
        if(job.generation!=generation)return;
        readOffline(job.text,cfg.optInt("speed",100));
    }
    private boolean replayAfterCapture()throws InterruptedException{
        final Replay job;
        synchronized(this){
            // Close the admission window before processing captured speech, even
            // if the last audio frame and the touch arrived at the same instant.
            job=requestedReplay;requestedReplay=null;
            phase=job==null?"transcribe":"synth";
        }
        if(job==null)return false;
        try{
            manual=false;tap=null;state();
            try{playReplay(job);}
            catch(InterruptedException ex){throw ex;}
            catch(Exception ex){check();notice(error(ex));}
            check();Thread.sleep(350);
        }finally{clearReplay();}
        return true;
    }
    void spokenFailure(String reason){
        if(cancel||Thread.currentThread().isInterrupted())return;
        String prompt;
        switch(reason){
            case "network":case "interrupted":prompt="network";break;
            case "badKey":case "keyStore":case "needKey":prompt="account";break;
            case "noMoney":prompt="funds";break;
            case "micError":case "permission":prompt="microphone";break;
            case "emptyMic":prompt="unclear";break;
            case "memory":case "modelError":case "noSpace":prompt="model";break;
            default:prompt="later";
        }
        try{
            set("speak");check();
            playAsset("prompts/"+("warm".equals(str(cfg,"tone"))?"warm":"clear")+"_"+prompt+".raw");
        }catch(Throwable ex){
            if(!cancel)try{AudioIO.tone(true);}catch(Exception ignored){}
        }
    }
    void runVoice(Ear svc,String action){
        micStarting=false;
        execute(action,svc,()->{
            if(action.equals("train")){enroll();return;}
            if(action.equals("dictate")){
                set("listen");short[] x=AudioIO.listen(10,38000,1120,this::meter);
                if(x==null)throw new Deep.Fail("emptyMic");
                set("transcribe");String text=transcribe(x);check();
                if(text.isEmpty())throw new Deep.Fail("emptyMic");
                send(o("type","dictation","text",text));return;
            }
            boolean armed=action.equals("wake");
            manual=false;endVoice=false;
            if(!armed){set("ready");AudioIO.tone(false);}
            List<float[][]> refs=armed?Wake.read(personal()?ctx.openFileInput("mine.bin"):ctx.getAssets().open("ego.bin")):null;
            double threshold=(personal()?.455:.53)+(cfg.optInt("sens",1)-1)*.053;
            do{
                check();family.reset();endVoice=false;
                if(house.inCall())throw new InterruptedException();
                if(armed){
                    if(speech!=null){speech.close();speech=null;}
                    set("armed");
                    short[] word=AudioIO.listen(0,3400,460,this::meter,()->requestedReplay!=null||manual||house.inCall());check();
                    if(replayAfterCapture())continue;
                    if(house.inCall())throw new InterruptedException();
                    if(!manual&&(word==null||Wake.score(Wake.features(word),refs)>threshold))continue;
                    manual=false;set("ready");AudioIO.tone(false);
                }
                boolean answered=false;
                for(;;){
                    try{
                        check();tap=null;set("listen");
                        short[] audio=AudioIO.listen(VoiceGate.FOLLOW_SECONDS,36000,1450,this::meter,()->requestedReplay!=null||screenReady()||house.inCall());
                        check();
                        if(replayAfterCapture()){
                            check();AudioIO.tone(false);continue;
                        }
                        set("transcribe");
                        if(house.inCall())throw new InterruptedException();
                        if(screenReady()){
                            // A deliberate hold can confirm only the currently visible prompt.
                            // It never grants the optional direct calling capability.
                            byTouch=true;
                            try{ask("ماقۇل",true,true);}finally{byTouch=false;tap=null;}
                        }else{
                            if(audio==null){
                                if(family.waiting())localAnswer(family.cancelled());
                                family.reset();break;
                            }
                            if(!VoiceGate.signal(audio))throw new Deep.Fail("emptyMic");
                            String q=transcribe(audio);
                            if(q.isEmpty())throw new Deep.Fail("emptyMic");check();
                            if(house.inCall())throw new InterruptedException();
                            ask(q,true,answered);
                        }
                        answered=true;
                        if(endVoice||(!family.waiting()&&!cfg.optBoolean("follow",true)))break;
                        Thread.sleep(350);AudioIO.tone(false);
                    }catch(Exception e){
                        if(!armed||cancel||e instanceof InterruptedException)throw e;
                        String problem=error(e);
                        if(problem.matches("micError|permission|modelError|noSpace|playError"))throw e;
                        notice(problem);
                        send(o("type","resetDraft"));draft=partial="";
                        spokenFailure(problem);
                        break;
                    }
                }
            }while(armed);
        });
    }
    void voiceSample(boolean phrase){
        execute("play",null,()->{
            String style="warm".equals(str(cfg,"tone"))?"warm":"clear";
            if(cfg.optInt("speed",100)==100)playAsset("prompts/"+style+(phrase?"_sample.raw":"_preview.raw"));
            else nativeRead(phrase?"سالام ئېگو":"ياخشىمۇسىز، مەن ئېگو. سىزگە قانداق ياردەم قىلاي؟");
        });
    }
    void playAsset(String f)throws Exception{
        try(InputStream in=ctx.getAssets().open(f);ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] b=new byte[8192];for(int n;(n=in.read(b))!=-1;)out.write(b,0,n);
            short[] a=new short[out.size()/2];java.nio.ByteBuffer.wrap(out.toByteArray()).order(java.nio.ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(a);
            AudioIO.play(a,this::meter);
        }
    }
    void enroll()throws Exception{
        ArrayList<float[][]> refs=new ArrayList<>();
        for(int k=0;k<3;k++){
            progress=(k+1)+" / 3";set("training");Thread.sleep(350);AudioIO.tone(false);
            short[] clip=AudioIO.listen(11,3600,580,this::meter);
            float[][] f=clip==null?null:Wake.features(clip);
            if(f==null||!refs.isEmpty()&&Wake.distance(f,refs.get(0))>.62)throw new Deep.Fail("trainFail");
            refs.add(f);Thread.sleep(300);
        }
        check();Wake.save(ctx.openFileOutput("mine.tmp",Context.MODE_PRIVATE),refs);
        if(!ctx.getFileStreamPath("mine.tmp").renameTo(ctx.getFileStreamPath("mine.bin")))throw new Deep.Fail("storeError");
        vault.p.edit().putString("phrase",phrase).apply();settings();notice("trainOK");
    }
}
