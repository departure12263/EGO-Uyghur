package top.dana.voice;
import android.content.Context;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;
import static top.dana.voice.J.*;
import static top.dana.voice.PlanChecks.ok;

// Test ports replace the Android OS only. The release Engine, local router, planner,
// DeepSeek protocol, session IDs, wake loop and task cancellation run unmodified.
class Main {
    boolean ready=true;
    void deliver(JSONObject o){}
    void secure(){}
}
class Ear {void end(){}}
class Vault {
    static class Prefs {
        String getString(String k,String fallback){return fallback;}
        Prefs edit(){return this;}
        Prefs putString(String k,String v){return this;}
        void apply(){}
    }
    Prefs p=new Prefs();
    int keyCalls,charges;
    boolean linked;
    final Map<String,JSONArray> history=new HashMap<>();
    final JSONObject cfg=o("follow",true,"lang","ug","history",true,"web",false);
    Vault(Context c){}
    JSONObject settings(){return cfg;}
    JSONObject change(String k,Object v){return put(cfg,k,v);}
    JSONObject usage(){return o();}
    boolean linked(){return linked;}
    String key()throws Deep.Fail{keyCalls++;if(!linked)throw new Deep.Fail("needKey");return ProtocolChecks.key;}
    void record(JSONObject c){charges++;}
    void loadIndex(){}
    JSONArray rows(){return new JSONArray();}
    void store(String sid,JSONArray data){history.put(sid,data);}
    JSONArray load(String sid){return history.get(sid);}
    void modify(String op,String id,String name){}
    void saveKey(String k){}
}
class Alerts {
    static final PlanChecks.Fake d=new PlanChecks.Fake();
    static Planner get(Context c){return new Planner(d);}
    static void refresh(Context c){}
}
class Household extends FamilyChecks.PhoneStub {
    Household(Engine e){add("ئوغلىم","儿子");}
    boolean inCall(){return false;}
}
class SystemRead {
    static String last="";static int offline;
    static void play(Context c,String s,int speed){}
    static void playOffline(Context c,String s,int speed){last=s;offline++;}
}
class AudioIO {
    interface Level {void level(double v);}
    static final Queue<String> voice=new ArrayDeque<>();
    static volatile int silence,reads;
    static volatile boolean capture,hold,muted;
    static volatile CountDownLatch captured;
    static volatile boolean overlap;
    static class Pack {Pack(Context c){}}
    static short[] listen(int wait,int max,int end,Level level)throws InterruptedException{return listen(wait,max,end,level,()->false);}
    static short[] listen(int wait,int max,int end,Level level,java.util.function.BooleanSupplier cancel)throws InterruptedException{
        if(wait==0||capture){
            capture=false;muted=false;hold=true;
            try{
                if(captured!=null)captured.countDown();
                while(!cancel.getAsBoolean())Thread.sleep(5);return null;
            }finally{hold=false;muted=true;}
        }
        if(voice.isEmpty()){silence=wait;return null;}
        short[] pcm=new short[12000];Arrays.fill(pcm,1400,10000,(short)700);return pcm;
    }
    static void play(short[] clip,Level l){if(hold)overlap=true;reads++;}
    static void tone(boolean error){}
}
class Speech {
    interface Decoder {String run(float[][] f)throws Exception;}
    Decoder decoder;
    Speech(AudioIO.Pack p){}
    void interruptInference(){}
    void close(){}
    static void check()throws InterruptedException{if(Thread.interrupted())throw new InterruptedException();}
    short[] render(String text,String style,int speed){return new short[]{1};}
    String transcribe(short[] data){return AudioIO.voice.remove();}
}
public class EngineChecks {
    static void drain(Engine e)throws Exception{
        e.work.submit(()->{}).get(12,TimeUnit.SECONDS);e.local.submit(()->{}).get(5,TimeUnit.SECONDS);
        ok(!e.busy,"released");
    }
    static void awaitReplay(Engine e)throws Exception{
        long until=System.nanoTime()+4000000000L;
        while(e.replaying&&System.nanoTime()<until)Thread.sleep(10);
        ok(!e.replaying&&e.replayIndex==-1,"replay ended");
    }
    static void text(Engine e,String q)throws Exception{e.submit(q,-1);drain(e);}
    static void waitFor(Engine e,String phase)throws Exception{
        long until=System.nanoTime()+4000000000L;
        while(!phase.equals(e.phase)&&System.nanoTime()<until)Thread.sleep(10);
        ok(phase.equals(e.phase),phase);
    }
    public static void main(String[] args)throws Exception{
        ProtocolChecks.mock();Engine e=new Engine(new Context());Main ui=new Main();e.attach(ui);
        try{
            e.replayLast();e.speakTurn(-1);e.speakTurn(0);
            ok(!e.busy&&!e.canReplay()&&AudioIO.reads==0,"no empty or stale replay");
            e.change("lang","zh");text(e,"计时两分钟");
            String local=e.lastAnswer;
            ok(e.canReplay()&&local.equals(e.localReply()),"local reply is visible");
            e.replayLast();drain(e);
            ok(SystemRead.offline==1&&SystemRead.last.equals(local)&&e.vault.keyCalls==0,"offline Chinese replay");
            text(e,"再听一遍");text(e,"قايتا ئاڭلاش");
            ok(SystemRead.offline==3&&e.vault.keyCalls==0,"both localized replay labels stay local");
            ok(e.family.plan.all().size()==1,"replay does not schedule a second timer");
            ok(e.family.plan.all().size()==1&&e.vault.keyCalls==0,"no key local");
            e.change("lang","ug");text(e,"取消计时");
            AudioIO.voice.add("سۈتنى ئون مىنۇت قاينات");AudioIO.voice.add("قانچە ۋاقىت قالدى");
            e.runVoice(new Ear(),"talk");drain(e);
            ok(e.family.plan.all().size()==1&&e.lastAnswer.contains("10")&&AudioIO.silence==10,"continuous + timeout");
            ok(e.vault.keyCalls==0&&e.turns.length()==0&&e.vault.history.isEmpty(),"no local data sent or stored as chat");
            int plays=AudioIO.reads;
            e.replayLast();drain(e);
            ok(AudioIO.reads>plays&&e.vault.charges==0,"offline Uyghur replay");
            text(e,"打给儿子");text(e,"不要");ok(e.house.dialed==0,"deny");
            text(e,"打给儿子");text(e,"确认");ok(e.house.dialed==1,"single simulated confirmation");
            Family.Pending old=new Family.Pending(Family.Step.CALL,o(),true,e.family.page,Long.MAX_VALUE);
            e.phase="listen";e.family.pending=old;e.visible=true;
            e.acceptOnScreen(old);ok(e.screenReady(),"bound screen hold");
            e.family.reset();ok(!e.screenReady(),"stale hold discarded");
            e.phase="idle";
            text(e,"现在的金价");ok(e.failure.equals("needKey")&&e.vault.keyCalls==1,"only cloud requires key");
            text(e,"还剩多久");ok(e.failure.isEmpty()&&e.vault.keyCalls==1,"local after key failure");
            e.vault.linked=e.connected=true;
            new ProtocolChecks.Mock(200,ProtocolChecks.official());text(e,"今天有什么新闻");
            String session=e.session;
            ok(e.turns.length()==1&&e.vault.charges==1&&e.vault.history.containsKey(session),"history and one charge");
            int keyReads=e.vault.keyCalls;plays=AudioIO.reads;
            String answer=e.lastAnswer;
            e.speakTurn(0);drain(e);
            ok(AudioIO.reads>plays&&e.lastAnswer.equals(answer)&&e.localReply().isEmpty(),"saved answer replay");
            ok(e.vault.charges==1&&e.vault.keyCalls==keyReads&&e.turns.length()==1,"no second API request or transcript entry");
            AudioIO.capture=true;AudioIO.captured=new CountDownLatch(1);plays=AudioIO.reads;
            e.runVoice(new Ear(),"talk");
            ok(AudioIO.captured.await(4,TimeUnit.SECONDS)&&e.canReplay(),"listening replay enabled");
            e.replayLast();e.speakTurn(0);e.replayLast();drain(e);
            ok(AudioIO.muted&&!AudioIO.overlap&&AudioIO.reads==plays+1,"capture released and multiple taps coalesced");
            ok(e.vault.keyCalls==keyReads&&AudioIO.silence==10&&e.canReplay(),"resumed after replay without model");
            e.detach(ui);e.attach(ui);ok(session.equals(e.session)&&e.turns.length()==1,"retained on UI reattach");
            AudioIO.voice.add("ئەتەچۇ");
            ProtocolChecks.Mock next=new ProtocolChecks.Mock(200,ProtocolChecks.official());
            e.runVoice(new Ear(),"talk");drain(e);
            ok(e.turns.length()==2&&arr(next.req(),"messages").length()==4,"follow-up context");
            ok(!next.req().toString().contains("ئوغلىم")&&!next.req().toString().contains("سۈتنى"),"family excluded");
            text(e,"打给儿子");ok(e.family.waiting(),"awaiting confirmation");
            plays=AudioIO.reads;e.replayLast();e.speakTurn(0);
            ok(!e.canReplayTurn()&&!e.busy&&AudioIO.reads==plays&&e.house.dialed==1,"confirmation cannot be hijacked by replay");
            e.change("simpleHome",true);
            e.freshAfterRemoval();drain(e);
            ok(e.cfg.optBoolean("simpleHome")&&!e.canReplay(),"layout retained while previous reply cleared");
            e.replayLast();e.speakTurn(0);ok(!e.busy&&AudioIO.reads==plays,"stale replay ignored");
            ok(!e.session.equals(session)&&e.turns.length()==0&&!e.family.waiting()&&e.homeAnswer.isEmpty(),"task removed");
            ok(e.vault.history.get(session).length()==2&&e.family.plan.all().size()==1,"history + timer separate");
            text(e,"确认");ok(e.house.dialed==1,"no stale confirmation");
            ProtocolChecks.Mock fresh=new ProtocolChecks.Mock(200,ProtocolChecks.official());text(e,"明天有什么活动");
            ok(arr(fresh.req(),"messages").length()==2,"new chat excludes old turns");
            e.runVoice(new Ear(),"wake");waitFor(e,"armed");
            plays=AudioIO.reads;e.speakTurn(0);awaitReplay(e);waitFor(e,"armed");
            ok(!AudioIO.overlap&&AudioIO.reads==plays+1&&e.canReplay(),"standby resumes without microphone overlap");
            e.manual=true;waitFor(e,"armed");
            long end=System.nanoTime()+3000000000L;
            while((e.manual||!e.phase.equals("armed"))&&System.nanoTime()<end)Thread.sleep(10);
            ok(!e.manual&&e.phase.equals("armed"),"manual tap during standby returns to armed");
            e.replayLast();e.freshAfterRemoval();drain(e);
            ok(!e.canReplay()&&!e.replaying&&e.replayIndex==-1,"task removal cancels queued replay");
            ok(e.phase.equals("idle")&&!e.micLive&&e.turns.length()==0,"task removed while armed");
            ok(e.vault.charges==3&&ProtocolChecks.responses.isEmpty(),"no unexpected model calls");
            System.out.println("Engine and mock OS integration OK: "+PlanChecks.count);
        }finally{for(ExecutorService ex:new ExecutorService[]{e.local,e.work,e.net,e.synthesis})ex.shutdownNow();}
    }
}
