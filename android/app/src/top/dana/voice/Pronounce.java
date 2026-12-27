package top.dana.voice;
import java.util.*;
import java.util.regex.*;
import java.text.Normalizer;

/** Normalization is only applied to speech, never to the displayed answer. */
final class Pronounce {
    static final String[] ONE={"نۆل","بىر","ئىككى","ئۈچ","تۆت","بەش","ئالتە","يەتتە","سەككىز","توققۇز"};
    static final String[] TEN={"","ئون","يىگىرمە","ئوتتۇز","قىرىق","ئەللىك","ئاتمىش","يەتمىش","سەكسەن","توقسان"};
    static final String[] UNIT={"","مىڭ","مىليون","مىليارد","تىرىليون"};
    static final String LETTERS="ئابپتجچخدرزژسشغفقكگڭلم نھۋوۇۆۈېىييە";
    static String digits(String s){
        StringBuilder b=new StringBuilder();
        for(int i=0;i<s.length();i++) {
            int k=Character.digit(s.charAt(i),10);
            if(k>=0)b.append(' ').append(ONE[k]);
        }
        return b.toString().trim();
    }
    static String number(String s){
        if(s.length()>12||s.length()>1&&s.charAt(0)=='0')return digits(s);
        long x=Long.parseLong(s);if(x==0)return ONE[0];
        String end="";
        for(int i=0;x>0;i++,x/=1000){
            int v=(int)(x%1000);if(v==0)continue;
            StringBuilder part=new StringBuilder();
            if(v>=100){if(v>=200)part.append(ONE[v/100]).append(' ');part.append("يۈز ");}
            if(v/10%10!=0)part.append(TEN[v/10%10]).append(' ');
            if(v%10!=0&&!(i==1&&v==1))part.append(ONE[v%10]).append(' ');
            end=(part.toString()+UNIT[i]+" "+end).trim();
        }
        return end.replaceAll(" +"," ");
    }
    static final Pattern NUM=Pattern.compile("([+\\-−]?)([0-9]+)(?:[.٫]([0-9]+))?\\s*(°[cCfF]?|℃|[%٪])?");
    static final Pattern CLOCK=Pattern.compile("(?<![0-9:])([01]?\\d|2[0-3]):([0-5]\\d)(?![0-9:])");
    static String clock(String s){
        Matcher times=CLOCK.matcher(s);StringBuffer out=new StringBuffer();
        while(times.find()){
            int h=Integer.parseInt(times.group(1)),m=Integer.parseInt(times.group(2));
            String hour=number(Integer.toString(h)),value="سائەت "+hour;
            if(m==30)value+=" يېرىم";
            else if(m>0){
                boolean devoiced="پتكقخشسچف".indexOf(hour.charAt(hour.length()-1))>=0;
                value+=(devoiced?"تىن ":"دىن ")+number(Integer.toString(m))+" مىنۇت ئۆتتى";
            }
            times.appendReplacement(out,Matcher.quoteReplacement(value));
        }
        times.appendTail(out);return out.toString().replaceAll("سائەت\\s+سائەت","سائەت");
    }
    static String decimal(String s){
        if(s.length()>3)return " چېكىت "+digits(s);
        return " پۈتۈن "+(s.length()==1?"ئوندىن ":s.length()==2?"يۈزدىن ":"مىڭدىن ")+number(s.replaceFirst("^0+(?!$)",""));
    }
    static String clean(String raw){
        String s=Normalizer.normalize(raw,Normalizer.Form.NFKC)
          .replaceAll("(?s)\u0060\u0060\u0060.*?\u0060\u0060\u0060"," ").replaceAll("\\[([^\\]]{1,120})\\]\\([^)]+\\)","$1")
          .replaceAll("(?i)(?:https?://|www\\.)\\S+|\\[[0-9]+\\]"," ")
          .replace('ک','ك').replace('ی','ي').replace('ه','ھ').replace('ہ','ھ')
          .replaceAll("[ـ\\u064b-\\u065f\\p{Cf}]","")
          .replaceAll("(?i)deep\\s*seek","دىپسىك").replaceAll("(?i)chatgpt","چات جى پى تى")
          .replaceAll("(?i)\\bAI\\b","سۈنئىي ئەقىل").replaceAll("(?i)\\bEGO\\b","ئېگو")
          .replaceAll("(?i)(?<![a-z])USD\\s*([0-9.,]+)","$1 دوللار")
          .replaceAll("(?i)(?<![a-z])(?:CNY|RMB)\\s*([0-9.,]+)","$1 يۈەن")
          .replaceAll("(?i)(?<![a-z])USD(?![a-z])","دوللار").replaceAll("(?i)(?<![a-z])(?:CNY|RMB)(?![a-z])","يۈەن")
          .replaceAll("(?i)(\\d+(?:\\.\\d+)?)\\s*km/h(?![a-z])","سائىتىگە $1 كىلومېتىر")
          .replaceAll("(?i)(?<![a-z])km(?![a-z])","كىلومېتىر")
          .replaceAll("(?i)(?<![a-z])kg(?![a-z])","كىلوگىرام").replaceAll("(?i)(?<![a-z])g(?![a-z])","گىرام")
          .replaceAll("(?i)(?<![a-z])mg(?![a-z])","مىللىگىرام")
          .replaceAll("(?i)(?<![a-z])cm(?![a-z])","سانتىمېتىر")
          .replaceAll("(?i)(?<![a-z])mm(?![a-z])","مىللىمېتىر");
        StringBuilder src=new StringBuilder();
        for(char c:s.toCharArray())src.append(Character.isDigit(c)?(char)('0'+Character.digit(c,10)):c);
        s=src.toString().replaceAll("(?<=\\d)[,٬](?=\\d{3}(?:\\D|$))","")
          .replaceAll("(\\d{4})[/-]0?(\\d{1,2})[/-]0?(\\d{1,2})","$1 يىل $2 ئاي $3 كۈن")
          .replaceAll("([¥￥])\\s*(\\d+(?:\\.\\d+)?)","$2 يۈەن")
          .replaceAll("\\$\\s*(\\d+(?:\\.\\d+)?)","$1 دوللار")
          .replaceAll("(?<=\\d)\\s*[-–~～]\\s*(?=\\d)"," دىن ")
          .replaceAll("(?<=\\d)-(?=[\\u0600-\\u06ff])"," ");
        Matcher m=NUM.matcher(clock(s));StringBuffer b=new StringBuffer();
        while(m.find()){
            String sign=m.group(1),unit=m.group(4);
            String v=m.group(2).matches("1[3-9][0-9]{9}")?digits(m.group(2)):number(m.group(2));
            if(m.group(3)!=null)v+=decimal(m.group(3));
            if(unit!=null){
                if("%٪".contains(unit))v="يۈزدىن "+v;
                else v+=unit.toLowerCase(Locale.ROOT).endsWith("f")?" گىرادۇس فارېنھېيت":" گىرادۇس";
            }
            if(!sign.isEmpty()&&!sign.equals("+"))v=(unit!=null&&!"%٪".contains(unit)?"نۆلدىن تۆۋەن ":"مىنۇس ")+v;
            m.appendReplacement(b,Matcher.quoteReplacement(" "+v+" "));
        }
        m.appendTail(b);
        return b.toString().replaceAll("[。!?؟！；;\\n\\r]"," . ").replaceAll("[,،、:؛]"," ، ")
           .replaceAll("[^"+LETTERS+"\\u0626\\u06d5.،]"," ").replaceAll(" +"," ").trim();
    }
    static boolean ug(String s){return s!=null&&Pattern.compile("[\\u0621-\\u06ff]").matcher(s).find();}
    static List<String> parts(String raw){
        String s=clean(raw);ArrayList<String> parts=new ArrayList<>();
        for(String clause:s.split("\\s*\\.\\s*")){
            StringBuilder line=new StringBuilder();
            for(String w:clause.split(" +")){
                if(w.isEmpty())continue;
                if(w.equals("،")){
                    if(line.length()>25){parts.add(line.toString());line.setLength(0);}
                    continue;
                }
                if(line.length()+w.length()>72&&line.length()>0){parts.add(line.toString());line.setLength(0);}
                if(line.length()>0)line.append(' ');
                line.append(w.substring(0,Math.min(72,w.length())));
            }
            if(line.length()>0)parts.add(line.toString());
        }
        return parts;
    }
}
