package top.dana.voice;
import java.util.regex.Pattern;

/** Conservative guards for voice -> network only. Local commands run before this gate. */
final class VoiceGate {
    static final int FOLLOW_SECONDS=10;
    static final Pattern PROMPT=Pattern.compile("قانچ|قاچان|قانداق|نېمە|نېمى|قايسى|كىم|قەيەر|نەدە|نەگە|نەچ|چۇ$|مۇ$|مەن$|بەر|سۆزل|دېگىن|ئېيت|ئىزدە|كۆرسەت|چۈشەندۈر|ئوقۇ|ياردەم|تەرجىمە|باھا|ھاۋا|خەۋەر|كورلا|ئەتە|بۈگۈن|سالام|داۋام|چۆچەك|پاراڭ|بېلەت|بىلەت|سوراي|سۆھبەت");
    static boolean plausible(String raw,String last,boolean follow){
        String q=Family.clean(raw);
        if(q.length()<4||q.length()>512||q.matches("(.)\\1{3,}|(.{2,12} )\\1{2,}.*"))return false;
        if(q.matches("سالام ئېگو|ئېگو|مەن بۇ يەردە سۆزلەڭ|ياق|ھەئە|ماقۇل|رەھمەت|توغدا|ھەدە|ما قول|ھەرە|ياخشى"))return false;
        if(q.length()>5&&Family.clean(last).contains(q))return false;
        if(Family.has(q,"ئوغلىم|ئوغلۇم|قىزىمغا|نەۋرەمگە|كېلى فون|ئويغات|قوڭغۇراق"))return false;
        if(!Family.has(q,"ئاۋاز|تەڭشەك")&&Family.has(q,"تېل[ېى] ?(فون|تون|كون)|تىلى تون|تېلف|فون قىل|دورا|قوڭغۇ|ئەسكەرت|مىنۇت|مېنۇت|سۈتنى|قاينات|توختات|بىكار"))return false;
        if(PROMPT.matcher(q).find())return true;
        // Background follow-up snippets are more likely to be the TV or cross talk.
        return !follow&&q.length()>=12&&q.split(" ").length>=3;
    }
    static boolean signal(short[] samples){
        if(samples==null||samples.length<4800)return false;
        double peak=0,low=Double.MAX_VALUE;int voiced=0;
        for(int i=0;i+320<=samples.length;i+=320){
            double power=Wake.rms(samples,i,320);
            if(power>170)voiced++;
            peak=Math.max(peak,power);low=Math.min(low,power);
        }
        return voiced>=8&&peak>240&&peak>low*1.8;
    }
}
