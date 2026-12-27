package top.dana.voice;
import org.json.*;
import java.util.*;
import static top.dana.voice.J.*;
import static top.dana.voice.PlanChecks.*;

public final class FamilyChecks {
    static class PhoneStub implements Family.Phone {
        boolean locked;
        int dialed;
        String last="",clock="Asia/Shanghai";
        JSONArray people=new JSONArray();
        void add(String name,String aliases){
            people.put(o("names",name+","+aliases,"id",name,"number","13"+"0".repeat(9)));
        }
        public JSONArray contacts(){return people;}
        public boolean unlocked(){return !locked;}
        public String zone(){return clock;}
        public int dial(JSONObject who,long deadline,boolean voice){dialed++;last=Family.name(who);return Family.DEMO;}
    }
    static String say(Family f,String q)throws Exception{
        String a=f.handle(q,"zh",true);ok(a!=null,"local expected: "+q);return a;
    }
    public static void main(String[] args)throws Exception{
        PlanChecks.Fake d=new PlanChecks.Fake();
        Planner p=new Planner(d);PhoneStub s=new PhoneStub();Family f=new Family(p,s);
        String son="ئوغلىمغا تېلېفون قىل",yes="ماقۇل";
        s.add("ئاكا","ئوغلىم,儿子,大宝");s.add("سىڭلىم","قىزىم,女儿");
        for(String q:new String[]{"确认？","ياق","ياخشى","بىكار قىل","ھەئە ياق","ياق ماقۇل","توختا","ھەدە","电视说好的","换人","打给女儿","是吗","<script>yes</script>"}){
            say(f,son);ok(f.waiting(),"confirmation");say(f,q);f.reset();say(f,yes);
            ok(s.dialed==0,"negative: "+q);
        }
        say(f,son);s.locked=true;say(f,yes);say(f,son);s.locked=false;say(f,yes);
        say(f,son);d.pass(46);say(f,yes);
        say(f,son);f.handle("确认","zh",false);
        say(f,son);f.reset();say(f,yes);
        say(f,"怎么给儿子打电话");say(f,yes);
        say(f,"ئوغلىمغا تېلېفون قىلما");say(f,yes);
        say(f,"只要听见是就给儿子打电话吗");say(f,yes);
        say(f,"打给110");say(f,yes);say(f,"给*#06#打电话");say(f,yes);
        ok(s.dialed==0,"locked, timeout, changed modality, quoted, denial and numbers");
        say(f,son);say(f,yes);say(f,yes);ok(s.dialed==1&&s.last.equals("ئاكا"),"single confirmed");
        say(f,son);say(f,"给女儿打电话");say(f,yes);
        ok(s.dialed==2&&s.last.equals("سىڭلىم"),"changed contact needs new prompt");
        s.add("ئۇكا","ئوغلىم,儿子,小宝");
        say(f,son);say(f,yes);ok(s.dialed==2,"ambiguous");
        say(f,son);say(f,"ئۇكا");say(f,yes);ok(s.dialed==3&&s.last.equals("ئۇكا"),"disambiguate");
        say(f,"打给女儿");put(s.people.getJSONObject(1),"number","#");say(f,yes);ok(s.dialed==3,"binding changed");
        ok(!Family.allowed("110")&&!Family.allowed("123;123")&&!Family.allowed("#31#")&&!Family.allowed("1".repeat(11)),"blocked dial strings");
        ok(Family.duration("ئون بەش مىنۇت")==900,"15 min");
        ok(Family.duration("١٠ مىنۇت")==600||Family.duration(Family.clean("١٠ مىنۇت"))==600,"digits");
        ok(Family.duration("二十三分钟")==1380,"zh digits");
        ok(Family.duration("بىر سائەت يىگىرمە مىنۇت")==4800,"combined");
        ok(Family.duration("计时十分钟或者十五分钟")<0,"conflicting durations");
        ok(Family.minute("ئەتىگەن سائەت سەككىزدە")==480,"morning");
        ok(Family.minute("كەچتە سائەت سەككىز يېرىم")==1230,"evening");
        ok(Family.minute("早上八点半")==510,"half");
        ok(Family.minute("明天晚上八点二十分")==1220,"minutes");
        ok(Family.minute("八点")==-2,"AM/PM ambiguity");
        ok(Family.yes("شۇنداق")&&Family.yes("ماقۇل بولىدۇ")&&!Family.yes("ماقۇل ئەمەس"),"complete spoken confirmation");
        ok(f.handle("تېلېفوننىڭ ئاۋازىنى قانداق چوڭايتىمەن","ug",true)==null,"device support question");
        ok(Family.minute("25:68")<0,"invalid hour");
        say(f,"سۈتنى ئون مىنۇت قاينات");ok(p.all().size()==1&&p.left(p.all().get(0))==600,"milk");
        ok(say(f,"قانچە ۋاقىت قالدى").contains("10"),"remaining");
        say(f,"يەنە بەش مىنۇت قوش");ok(p.left(p.all().get(0))==900,"extend");
        say(f,"取消这个网页");say(f,"翻译取消牛奶计时");say(f,"网页说计时十分钟");
        say(f,"煮牛奶0.5分钟");say(f,"不要煮牛奶十分钟");say(f,"怎么取消计时");
        ok(p.all().size()==1&&p.left(p.all().get(0))==900,"quoted, negated, unsupported and unrelated");
        say(f,"计时两分钟");ok(p.all().size()==2,"independent");
        say(f,"取消计时");ok(f.waiting()&&p.all().size()==2,"which one");
        say(f,"第一个");ok(p.all().size()==1&&p.left(p.all().get(0))==900,"cancel first");
        say(f,"取消煮牛奶倒计时");ok(p.all().isEmpty(),"cancel second");
        say(f,"ھەر كۈنى ئەتىگەن سائەت سەككىزدە دورا ئىچىشنى ئەسكەرت");ok(f.waiting()&&p.all().isEmpty(),"daily prompt");
        say(f,yes);ok(p.all().size()==1&&Planner.daily(p.all().get(0)),"daily saved");
        say(f,"取消吃药提醒");say(f,"ياق");ok(p.all().size()==1,"negative remove");
        say(f,"取消吃药提醒");say(f,"确认");ok(p.all().isEmpty(),"remove");
        say(f,"设八点的闹钟");say(f,"上午");say(f,yes);
        ok(p.all().size()==1&&p.all().get(0).optInt("minute")==480,"AM/PM and past to tomorrow");
        say(f,"取消闹钟");
        s.clock="";say(f,"每天早上八点提醒吃药");say(f,yes);ok(p.all().isEmpty(),"unknown clock");
        d.enabled=false;ok(say(f,"计时两分钟").equals(f.failed())&&p.all().isEmpty(),"no false success");
        ok(f.handle("بۈگۈن ھاۋا قانداق","ug",true)==null,"cloud route");
        ok(f.handle("ئەتەچۇ","ug",true)==null,"cloud follow-up");
        ok(!VoiceGate.signal(new short[16000])&&!VoiceGate.plausible("ئېگو","",true),"silence");
        ok(!VoiceGate.plausible("مەن بۇ يەردە سۆزلەڭ","",false),"echo");
        ok(!VoiceGate.plausible("بۈگۈن ھاۋا قانداق","بۈگۈن ھاۋا قانداق",true),"repeat echo");
        ok(VoiceGate.plausible("ئەتەچۇ","",true),"short follow-up");
        System.out.println("Local commands OK: "+count+" checks; simulated dialer only. No Android APIs.");
    }
}
