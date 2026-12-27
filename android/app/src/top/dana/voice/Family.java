package top.dana.voice;

import org.json.*;
import java.util.*;
import java.util.regex.*;
import java.time.*;
import java.text.Normalizer;
import static top.dana.voice.J.*;

/** Local-only command dialogue. Receives a user utterance, never a model response or file. */
final class Family {
    interface Phone {
        JSONArray contacts()throws Exception;
        boolean unlocked();
        String zone();
        int dial(JSONObject contact,long deadline,boolean voice) throws Exception;
    }
    static final int NO=0,PAD=1,CALL=2,DEMO=3;
    final Phone phone;
    final Planner plan;
    String lang="ug";
    enum Step { CALL, ADD, REMOVE, PERSON, PICK, CLOCK, DURATION, HALFDAY }
    static final class Pending {
        final Step step;
        final JSONObject value;
        final boolean voice;
        final int page;
        final long deadline;
        Pending(Step s,JSONObject v,boolean spoken,int generation,long expires){
            step=s;value=v;voice=spoken;page=generation;deadline=expires;
        }
    }
    volatile Pending pending;
    volatile int page;
    int active;
    boolean voice;
    Family(Planner p,Phone f){plan=p;phone=f;}
    void reset(){page++;pending=null;}
    boolean waiting(){return pending!=null;}
    String reply(String zh,String ug,String en){return choose(lang,zh,ug,en);}
    String prompt(Step step,JSONObject value,String text){
        if(page==active)pending=new Pending(step,value,voice,active,plan.d.elapsed()+45000);
        return text;
    }
    String cancelled(){return reply("已取消这次操作。","بۇ مەشغۇلات بىكار قىلىندى.","Cancelled this action.");}
    String unclear(){return reply("没听清，请再说一遍。","ئېنىق ئاڭلىيالمىدىم، قايتا ئېيتىڭ.","Please say that again.");}
    String failed(){return reply("没有安排成功。请检查精确闹钟权限、通知和音量。","تەڭشەلمىدى. ئائىلىڭىزدىكىلەردىن قوڭغۇراق ھوقۇقى، ئۇقتۇرۇش ۋە ئاۋازنى تەكشۈرۈپ بېرىشنى سوراڭ.","Not scheduled. Check exact alarms, notifications and volume.");}
    static boolean has(String q,String re){return Pattern.compile(re).matcher(q).find();}
    static String clean(String raw){
        String s=Normalizer.normalize(raw,Normalizer.Form.NFKC).toLowerCase(Locale.ROOT)
          .replace('ک','ك').replace('ی','ي').replaceAll("[\\p{Cf}\\p{Mn}ـ]","")
          .replaceAll("[،。！？?!,.؛;\"“”]"," ").replaceAll("\\s+"," ").trim();
        StringBuilder n=new StringBuilder();
        for(char c:s.toCharArray())n.append(Character.isDigit(c)?Character.forDigit(Character.digit(c,10),10):c);
        return n.toString();
    }
    static final String[] ZH={"零","一","二","三","四","五","六","七","八","九"};
    static final Map<String,Integer> NUM=new HashMap<>();
    static {
        for(int i=0;i<100;i++){
            NUM.put(Pronounce.number(""+i),i);
            NUM.put(i<10?ZH[i]:(i>=20?ZH[i/10]:"")+"十"+(i%10>0?ZH[i%10]:""),i);
        }
        NUM.put("两",2);NUM.put("ئىكككى",2);NUM.put("يەتتى",7);NUM.put("ئالتى",6);
    }
    static final Pattern CHINESE=Pattern.compile("[一二两三四五六七八九十零]+");
    static String numbers(String q){
        Matcher m=CHINESE.matcher(q);StringBuffer buf=new StringBuffer();
        while(m.find())if(NUM.containsKey(m.group()))m.appendReplacement(buf,""+NUM.get(m.group()));
        m.appendTail(buf);
        // A suffix can also be the end of a number (e.g. يەتتە). Detach it only from known stems.
        String[] parts=buf.toString().split(" ");
        for(int i=0;i<parts.length;i++){
            String word=parts[i];
            if(!NUM.containsKey(word)){
                String stem=word.replaceFirst("(دە|دا|تە|تا|گە|غا|كە|قا|دىن|تىن)$","");
                if(NUM.containsKey(stem))word=stem;
            }
            if(NUM.containsKey(word)){
                int n=NUM.get(word);
                if(i>0&&parts[i-1].matches("[1-9]0")&&n>0&&n<10){
                    parts[i-1]=""+(Integer.parseInt(parts[i-1])+n);parts[i]="";
                }else parts[i]=""+n;
            }
        }
        return String.join(" ",parts).replaceAll("\\s+"," ").trim();
    }
    static final Pattern UNIT=Pattern.compile("(?<![\\d.])(\\d{1,6})\\s*(个?小时|分钟?|秒钟?|مىنۇت|مېنۇت|سېكۇنت|سائەت)");
    static long duration(String words){
        if(has(words,"\\d[.,٫]\\d|[-−]\\d|负|يېرىم.*\\d|\\d.*يېرىم|\\d.*半|半.*\\d"))return -1;
        String s=numbers(words).replace("يېرىم سائەت","30 مىنۇت").replace("半小时","30分钟");
        Matcher m=UNIT.matcher(s);long total=0;int prev=3601;
        while(m.find()){
            String unit=m.group(2);
            int scale=unit.contains("小时")||unit.equals("سائەت")?3600:unit.startsWith("秒")||unit.equals("سېكۇنت")?1:60;
            if(scale>=prev)return -1;
            total+=Long.parseLong(m.group(1))*scale;prev=scale;
        }
        if(has(m.replaceAll(""),"\\d"))return -1;
        return total<=604800?total:-1;
    }
    static final Pattern CLOCK=Pattern.compile("(?:سائەت\\s*|ساۋەت\\s*|^|[^0-9])(\\d{1,2})(?:\\s*[:点时]\\s*(\\d{1,2}|半)?|\\s+(\\d{1,2}|يېرىم))?(?![0-9])");
    static int minute(String words){
        String s=numbers(words);
        Matcher m=CLOCK.matcher(s);
        if(!m.find())return -1;
        int h=Integer.parseInt(m.group(1));String sub=m.group(2)!=null?m.group(2):m.group(3);
        int min=sub==null?0:sub.matches("半|يېرىم")?30:Integer.parseInt(sub);
        if(h>23||min>59||m.find()||has(s,"\\d+\\s*(?:ياكى|到|或)"))return -1;
        boolean pm=has(s,"下午|晚上|傍晚|چۈشتىن كېيىن|كەچ|ئاخشام|چۈشتە|中午");
        boolean am=has(s,"早|上午|凌晨|ئەتىگەن|سەھەر|تاڭ");
        if(am&&pm||am&&h>12||pm&&h==0)return -1;
        if(!pm&&!am&&h>=1&&h<=12&&!has(s,"\\b0[1-9]:"))return -2;
        if(h<12&&pm)h+=12;
        if(h==12&&am)h=0;
        return h*60+min;
    }
    static boolean allowed(String phone){return phone.matches("(?:\\+86)?1[3-9][0-9]{9}");}
    static boolean yes(String q){
        return q.matches("ھەئە|ھە ئە|ماقۇل|ما قۇل|ھەئە قىل|ھەئە شۇنداق|ھەئە ماقۇل|شۇنداق|ماقۇل بولىدۇ|ھە شۇنداق|是|是的|确认|好的|好|对|yes");
    }
    static boolean no(String q){return has(q,"ياق|بولدى|قىلما|قويما|ئۇرما|كەتمە|ئىچمە|ئويغاتما|ئەسكەرتمە|قايناتما|توشمى|不要|不打|别|不是|否|不用|不对|停止|^不$|^no$");}
    static boolean callWords(String q){return has(q,"تېلې\\s*فون|تېلى\\s*فون|تېل[ېى] تون|تېلې كون|تىلى تون|كېلى فون|قوڭغۇراق قىل|تېلفون|تېلېفۇن|电话|拨号|打给|呼叫");}
    static boolean callOrder(String q){
        return q.matches("[\\p{L} ]{2,36}(غا|گە|قا|كە) تېلېفون")||
          q.matches("(?:给|帮我给|请给)?.{1,32}打(?:个)?电话|(?:请|帮我)?(?:打给|呼叫).{1,32}")||
          q.matches(".{1,50} (?:تېلې ?فون|تېلفون|تېلېفۇن|تېلىفون|قوڭغۇراق) (?:قىل|قىلىڭ|قىلىپ بەر|قىلىپ بېرىڭ|ئۇر|ئۇرۇپ بەر|ئۇرۇڭ)");
    }
    static boolean named(String q,JSONObject who){
        String names=str(who,"names");
        for(String name:names.split("[,،，/\\n]")){
            String s=clean(name);if(s.isEmpty())continue;
            if(Pronounce.ug(s)){
                if(has(q,"(?:^| )"+Pattern.quote(s)+"(?:غا|گە|قا|كە|نى)?(?: |$)"))return true;
            }else if(q.contains(s))return true;
        }
        return false;
    }
    static String name(JSONObject row){return str(row,"names").split("[,،，/\\n]")[0].trim();}
    String locked(){return reply("请解锁手机，打开 EGO 后重新说要打给谁。","تېلېفوننى ئېچىپ ئېگوغا كىرىڭ، ئاندىن كىمگە تېلېفون قىلىشنى قايتا ئېيتىڭ.","Unlock and return to EGO, then ask again.");}
    String requestCall(String q,JSONArray people){
        if(!phone.unlocked())return locked();
        List<JSONObject> matches=new ArrayList<>();
        for(int i=0;i<people.length();i++)if(named(q,people.optJSONObject(i)))matches.add(people.optJSONObject(i));
        if(matches.size()!=1){
            if(people.length()==0)return reply("请家属先添加联系人。","ئالدى بىلەن ئائىلىڭىزدىكىلەر نومۇرنى قوشۇپ بەرسۇن.","Ask family to add a contact first.");
            return prompt(Step.PERSON,o(),reply("请说一个更具体的称呼。","كىمگە تېلېفون قىلاي؟ ئىسمىنى ئېيتىڭ.","Who should I call? Say their name."));
        }
        JSONObject target=matches.get(0);
        String label=name(target);
        if(voice&&!Pronounce.ug(label))return reply("请先把第一项称呼设为维文。","ئالدى بىلەن ئىسمىنى ئۇيغۇرچە كىرگۈزۈڭ.","Put the Uyghur name first.");
        return prompt(Step.CALL,target,reply("要打给"+label+"吗？请说确认或取消。",label+" بىلەن سۆزلىشەمسىز؟ شۇنداق ياكى ياق دەڭ.","Call "+label+"? Say yes or no."));
    }
    String call(Pending p,JSONArray contacts)throws Exception{
        if(!phone.unlocked())return locked();
        for(int i=0;i<contacts.length();i++){
            JSONObject c=contacts.optJSONObject(i);
            if(!str(c,"id").equals(str(p.value,"id"))||!str(c,"names").equals(str(p.value,"names"))||
              !str(c,"number").equals(str(p.value,"number"))||!allowed(str(c,"number")))continue;
            if(p.page!=page||p.deadline<plan.d.elapsed())return cancelled();
            switch(phone.dial(c,p.deadline,voice)){
                case PAD:return reply("已打开拨号盘，请按拨号键。","نومۇر ئېچىلدى، تېلېفون قىلىش كۇنۇپكىسىنى بېسىڭ.","Dialer opened. Press call.");
                case CALL:return reply("已请求拨号，请留意选卡提示。","تېلېفون قىلىشنى تەلەپ قىلدىم. كارتا تاللاشقا دىققەت قىلىڭ.","Call requested. Check for a SIM prompt.");
                case DEMO:return reply("模拟确认通过，没有拨号。","سىناق تامام، تېلېفون قىلمىدىم.","Practice complete. No call was made.");
            }
        }
        return reply("没有拨号，请检查联系人和电话权限。","تېلېفون قىلمىدىم. نومۇرنى تەكشۈرۈڭ.","No call made. Check the contact and permissions.");
    }
    String label(int k){
        switch(k){
          case Planner.MILK:return reply("牛奶倒计时","سۈت ۋاقتى","Milk timer");
          case Planner.ALARM:return reply("闹钟","قوڭغۇراق","Alarm");
          case Planner.DAILY:return reply("吃药提醒","دورا ئەسكەرتمىسى","Medicine reminder");
          default:return reply("倒计时","ۋاقىت ساناق","Timer");
        }
    }
    String basis(String zone){
        if(zone.equals("phone"))return reply("手机时间","تېلېفون ۋاقتى","Device time");
        if(zone.equals("Asia/Shanghai"))return reply("北京时间","بېيجىڭ ۋاقتى","Beijing time");
        return reply("家里时间","ئۆيدىكى ۋاقىت","Home time");
    }
    String clockText(long due,String zone){
        ZonedDateTime time=Instant.ofEpochMilli(due).atZone(plan.zone(zone));
        String date=time.toLocalDate().equals(plan.now(zone).toLocalDate())?reply("今天","بۈگۈن","Today"):
             time.toLocalDate().equals(plan.now(zone).toLocalDate().plusDays(1))?reply("明天","ئەتە","Tomorrow"):time.toLocalDate().toString();
        return basis(zone)+" "+date+" "+String.format(Locale.ROOT,"%02d:%02d",time.getHour(),time.getMinute());
    }
    String span(long n){
        StringBuilder out=new StringBuilder();
        if(n>=3600)out.append(n/3600).append(reply(" 小时 "," سائەت "," h "));
        if(n/60%60!=0)out.append(n/60%60).append(reply(" 分钟 "," مىنۇت "," min "));
        if(n%60>0||n==0)out.append(n%60).append(reply(" 秒"," سېكۇنت"," s"));
        return out.toString().trim();
    }
    String describe(JSONObject row){
        String head=(Planner.daily(row)?reply("每天","ھەر كۈنى ","Daily "):"")+label(row.optInt("kind"))+" ";
        if(Planner.ringing(row))return head+reply("正在响铃","چېلىنىۋاتىدۇ","ringing");
        String state=row.optBoolean("blocked")?reply("待恢复，","توختاپ قالدى، ","paused, "):"";
        return state+head+(Planner.timer(row)?reply("剩余 ","قالغىنى ","remaining ")+span(plan.left(row)):clockText(plan.due(row),str(row,"zone")));
    }
    String save(JSONObject row)throws Exception{
        if(page!=active||!plan.replace(null,row))return failed();
        if(Planner.timer(row)){
            String zone=phone.zone();if(zone.isEmpty())zone="phone";
            return label(row.optInt("kind"))+" "+span(row.optLong("duration")/1000)+reply("，到点时间 ","، توشىدىغان ۋاقتى ",", ends at ")+clockText(plan.due(row),zone);
        }
        return reply("已设好。","تەڭشەلدى. ","Scheduled. ")+describe(row);
    }
    String schedule(String q,boolean daily)throws Exception{
        String zone=phone.zone();
        if(zone.isEmpty())return reply("请家属先确认家里的时间基准。","ئائىلىڭىزدىكىلەر ئالدى بىلەن ۋاقىتنى بېكىتىپ بەرسۇن.","Ask family to choose the clock first.");
        int minute=minute(q);
        if(minute<0){
            if(minute==-2)return prompt(Step.HALFDAY,o("q",q,"daily",daily),reply("是上午还是下午？","ئەتىگەنمۇ ياكى چۈشتىن كېيىنمۇ؟","AM or PM?"));
            return prompt(Step.CLOCK,o("daily",daily,"tomorrow",has(q,"ئەتە|明天")),reply("几点？请说上午或下午。","سائەت قانچىدە؟ ئەتىگەن ياكى كەچلىكىنى قوشۇپ ئېيتىڭ.","What time, including AM or PM?"));
        }
        boolean tomorrow=has(q,"ئەتە|明天");
        JSONObject row=plan.clock(zone,minute,daily,tomorrow);
        boolean passed=!daily&&plan.due(row)<=plan.d.wall();
        if(passed)row=plan.clock(zone,minute,false,true);
        return prompt(Step.ADD,row,(passed?reply("今天已过。","بۈگۈن ئۆتۈپ كەتتى. ","That time has passed. "):"")+describe(row)+reply("，确认吗？","، شۇنداقمۇ؟",". Confirm?"));
    }
    String act(JSONObject row,String action,long delta)throws Exception{
        if(page!=active)return cancelled();
        if(action.equals("remove")){
            if(Planner.daily(row))return prompt(Step.REMOVE,row,describe(row)+reply("，永久取消吗？","، ھەر كۈنى ئەسكەرتىشنى بىكار قىلامسىز؟",". Cancel every day?"));
            return plan.replace(row,null)?reply("已取消。","بىكار قىلىندى.","Cancelled."):unclear();
        }
        if(action.equals("extend"))return plan.extend(row,delta)?reply("已追加 ","ئۇزارتتىم، ","Added ")+span(delta):failed();
        if(action.equals("stop")||action.equals("later")){
            boolean later=action.equals("later");
            if(!plan.silence(str(row,"token"),later))return failed();
            return later?reply("五分钟后再提醒。","بەش مىنۇتتىن كېيىن يەنە ئەسكەرتىمەن.","Snoozed for five minutes."):reply("已停止本次。","بۇ قېتىم توختاتتىم.","Stopped this alert.");
        }
        return describe(row);
    }
    String find(String action,int filter,long delta)throws Exception{
        List<JSONObject> rows=new ArrayList<>();
        boolean ringing=action.matches("stop|later");
        for(JSONObject r:plan.all()){
            if(Planner.ringing(r)!=ringing)continue;
            int kind=r.optInt("kind");
            if(filter>=0&&kind!=filter&&!(filter==0&&kind==1))continue;
            if(action.equals("extend")&&kind>1)continue;
            rows.add(r);
        }
        if(rows.isEmpty())return reply("没找到对应的提醒。","بۇنداق ئەسكەرتىش يوق.","No matching reminder.");
        if(rows.size()==1)return act(rows.get(0),action,delta);
        StringBuilder list=new StringBuilder();JSONArray tokens=new JSONArray();
        for(JSONObject r:rows){
            tokens.put(str(r,"token"));
            list.append(tokens.length()).append(". ").append(describe(r)).append("。\n");
        }
        if(action.equals("list"))return list.toString();
        return prompt(Step.PICK,o("tokens",tokens,"action",action,"delta",delta),list+reply("选第几个？","قايسىسى؟ نومۇرىنى ئېيتىڭ.","Which number?"));
    }
    static boolean question(String q){return has(q,"怎么|如何|什么是|可不可以|为什么|要多久|够不够|[吗么]$|مۇ$|قانداق|نېمىشقا|بولامدۇ|كېرەكمۇ|قىلامدۇ|دېگەن نېمە");}
    static boolean control(String q){return q.matches("توختا|توختات|توختىتىڭ|خوش|رەھمەت بولدى|بولدى|停|停止|再见");}
    static boolean repeat(String q){return q.matches("قايتا ئېيت|قايتا ئوقۇ|يەنە بىر قېتىم ئېيت|قايتا ئاڭلاش|قايتا قوي|قايتا ئوقۇپ بەر|تەكرارلا|重复|再说一遍|再听一遍|重新播放|重复播放|重播|play again|repeat that");}
    static boolean slow(String q){return q.matches("ئاستا سۆزلە|ئاستا ئېيت|ئاستىراق سۆزلە|سەل ئاستا|慢一点|慢点说");}
    String handle(String raw,String language,boolean spoken)throws Exception{
        active=page;voice=spoken;lang=spoken?"ug":language;
        String q=clean(raw);
        if(spoken)q=q.replace("ھەركۈنى","ھەر كۈنى").replace("يېرىمدا","يېرىم").replace("يېرىمدە","يېرىم");
        // An imperatively worded example or quoted question cannot arm an action.
        if(has(raw,"[“”「」\"<>]|翻译|例子|举例|转述|网页说|新闻说|تەرجىمە|مىسال")&&
           (callWords(q)||has(q,"计时|闹钟|提醒|取消|دورا|مىنۇت|قوڭغۇراق|ئەسكەرت|تېلېفون|ئويغات|بىكار|确认|ماقۇل|ھەئە"))){
            pending=null;return unclear();
        }
        Pending p=pending;pending=null;
        if(raw.length()>512)return has(q,"电话|تېلې|تېلفون|打给|[0-9]{7}")?unclear():p==null?null:cancelled();
        if(q.isEmpty())return unclear();
        boolean cancel=has(q,"بىكار قىل|ئۆچۈر|取消|删除|关掉|关闭");
        if(p!=null&&(p.page!=page||p.voice!=voice||plan.d.elapsed()>p.deadline))return cancelled();
        if(p!=null&&(cancel||no(q)||control(q)))return cancelled();
        if(p!=null&&p.step==Step.PICK){
            String pick=numbers(q.replace("第","").replace("个","").replace("بىرىنچى","1").replace("ئىككىنچى","2").replace("ئۈچىنچى","3"));
            if(!pick.matches("\\d{1,2}"))return cancelled();
            String token=arr(p.value,"tokens").optString(Integer.parseInt(pick)-1,"");
            for(JSONObject r:plan.all())if(token.equals(str(r,"token")))return act(r,str(p.value,"action"),p.value.optLong("delta"));
            return cancelled();
        }
        if(p!=null&&yes(q)){
            if(has(raw,"[?？؟]"))return cancelled();
            switch(p.step){
                case CALL:return call(p,phone.contacts());
                case ADD:return str(p.value,"zone").equals(phone.zone())?save(p.value):cancelled();
                case REMOVE:return plan.replace(p.value,null)?reply("已取消每日提醒。","كۈندىلىك ئەسكەرتىش بىكار قىلىندى.","Daily reminder cancelled."):unclear();
                default:return cancelled();
            }
        }
        if(yes(q)||q.matches("ياق|ماقۇل ئەمەس|不|否|no|取消|بىكار قىل"))return cancelled();
        if(p!=null&&p.step==Step.HALFDAY){
            if(!q.matches("上午|早上|下午|晚上|ئەتىگەن|سەھەر|كەچتە|چۈشتىن كېيىن"))return cancelled();
            return schedule(q+" "+str(p.value,"q"),p.value.optBoolean("daily"));
        }
        if(p!=null&&p.step==Step.CLOCK)return schedule((p.value.optBoolean("tomorrow")?"ئەتە ":"")+q,p.value.optBoolean("daily"));
        if(p!=null&&p.step==Step.DURATION){
            if(has(raw,"[0-9][.,٫][0-9]"))return unclear();
            long sec=duration(q);return sec<=0?unclear():save(plan.after(p.value.optInt("kind"),sec));
        }
        if(has(q,"[0-9]{7}|[0-9][0-9 +*#-]{6,}\\d|[*#]")&&has(q,"电话|打|拨|تېل|نومۇر|فون|ئۇر|呼叫|号码"))return cancelled();
        boolean phoneIntent=callWords(q)||p!=null&&p.step==Step.PERSON;
        JSONArray people=phone.contacts();
        boolean privateName=false;
        for(int i=0;i<people.length();i++)if(named(q,people.optJSONObject(i))){privateName=true;break;}
        if(phoneIntent||privateName){
            if(no(q)||cancel)return cancelled();
            if(!privateName&&p==null&&question(q)&&!has(q,"打|拨|号码|نومۇر|ئۇر|قىلى|[0-9]")&&has(q,"音量|系统|手机设置|ئاۋاز|تەڭشەك"))return null;
            if(question(q))return reply("说出家人称呼和打电话，听清名字后再确认。","كىمگە تېلېفون قىلىشنى ئېيتىڭ. ئىسمىنى ئاڭلىغاندىن كېيىن جەزملەشتۈرۈڭ.","Say who to call, then confirm the name.");
            if(callOrder(q)||p!=null&&p.step==Step.PERSON&&privateName&&!phoneIntentWithoutName(q))return requestCall(q,people);
            return unclear();
        }
        if(p!=null)return cancelled();
        boolean med=has(q,"دورا|吃药|服药");
        boolean milk=has(q,"سۈت|牛奶|煮奶|قاينات");
        boolean clock=has(q,"قوڭغۇراق|ئويغات|ئويغا$|闹钟|叫醒|叫我起床");
        boolean timer=has(q,"倒计时|计时|مىنۇت|مېنۇت|سېكۇنت|分钟|秒|小时|ساناق|توشسا|سائەتتىن كېيىن");
        boolean remind=has(q,"ئەسكەرت|提醒|ئەس كەت|ئەستە تۇت");
        boolean daily=has(q,"ھەر *كۈنى|كۈندە|每天|每日");
        boolean left=has(q,"قانچ[ەى].*قالدى|还剩|剩几|剩余");
        boolean add=has(q,"加时|延长|追加|再加|قوش$|ئۇزارت");
        boolean list=has(q,"查询|有哪些|查看|几点响|哪[些个]|نېمىلەر|قايسى.*بار|قاچان|قانچىدە.*(بار|چالىدۇ)");
        boolean stop=control(q)||q.matches("停止本次|بۇ قېتىم توختات");
        boolean later=has(q,"稍后提醒|过会再叫|كېيىنرەك ئەسكەرت|يەنە بەش مىنۇتتىن كېيىن ئەسكەرت");
        if(later||stop)return find(later?"later":"stop",-1,0);
        if(q.matches("سائەت قانچە( بولدى)?|ھازىر سائەت قانچە|现在几点(了)?|几点了")){
            String zone=phone.zone();return clockText(plan.d.wall(),zone.isEmpty()?"phone":zone);
        }
        int filter=med?3:milk?1:clock?2:(timer||left||add)?0:-1;
        if(!(med||milk||clock||timer||remind||left||cancel||add||list&&daily))return null;
        if(no(q))return cancelled();
        if(question(q)&&!(left||list))return med||cancel||privateName?unclear():null;
        if(cancel&&filter<0&&!remind)return unclear();
        if(cancel&&has(q,"[0-9]|[一二三四五六七八九十]|سائەت|مىنۇت")&&!has(q,"本次|这次"))return unclear();
        if(has(q,"\\d{4,}|都取消|全部|ھەممى|بارلىق|ھەر ھەپتە|ھەپتى|每周|星期|周[一二三四五六日天]|ھەر ئاي"))return unclear();
        if(cancel)return find("remove",filter,0);
        if(left||list)return find("list",filter,0);
        if(has(raw,"[0-9][.,٫][0-9]|[零一二三四五六七八九]点[零一二三四五六七八九]分(钟)?|[星期周每]周|ھەپتە|后天|昨天|ئۆگۈن|تۈنۈگۈن|\\d+月|\\d+日|\\d+号"))return unclear();
        if(add&&timer){
            long delta=duration(q);return delta>0?find("extend",0,delta):unclear();
        }
        if(med&&daily&&(remind||has(q,"دورا ئىچىش|设|定|闹钟")))return schedule(q,true);
        if(daily)return unclear();
        if(clock&&has(q,"定|设置|设|叫醒|叫我|ئويغات|ئويغا$|تەڭشە|تەنشە|قوي|قۇر")&&(!timer||has(q,"点|سائەت ")))return schedule(q,false);
        if(med)return unclear();
        if(has(q,"计时|分钟后提醒|秒后提醒|煮奶|煮牛奶|قاينات|ساناق|توشسا|مىنۇتتىن كېيىن|سېكۇنتتىن كېيىن|مىنۇتقا|مىنۇتلۇق|سېكۇنتقا")||
            timer&&(remind||milk)||numbers(q).matches("\\d+ *(分钟|秒|مىنۇت|سېكۇنت)")){
            long sec=duration(q);
            if(sec<0)return unclear();
            if(sec==0)return prompt(Step.DURATION,o("kind",milk?1:0),reply("要计时几分钟？","قانچە مىنۇت؟","How many minutes?"));
            return save(plan.after(milk?1:0,sec));
        }
        if(clock||remind||milk||timer)return unclear();
        return null;
    }
    static boolean phoneIntentWithoutName(String q){return has(q,"怎么|不要|号码|نومۇر|قانداق");}
}
