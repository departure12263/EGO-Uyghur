package top.dana.voice;
import java.util.*;
import java.io.*;
public final class LocalAudioChecks {
    static int count=0;
    static void ok(boolean pass,String what){if(!pass)throw new AssertionError(what);count++;}
    static String spoken(String s){return String.join(" ",Pronounce.parts(s));}
    static void numberTest(){
        ok(spoken("−12°C").equals("نۆلدىن تۆۋەن ئون ئىككى گىرادۇس"),"negative temperature");
        ok(spoken("0℃").equals("نۆل گىرادۇس"),"zero");
        ok(spoken("¥1,235.08").equals("مىڭ ئىككى يۈز ئوتتۇز بەش پۈتۈن يۈزدىن سەككىز يۈەن"),"price");
        ok(spoken("15kg").equals("ئون بەش كىلوگىرام"),"kg");
        ok(spoken("12mg").equals("ئون ئىككى مىللىگىرام"),"mg");
        ok(spoken("100km/h").equals("سائىتىگە يۈز كىلومېتىر"),"speed");
        ok(spoken("CNY 225").equals("ئىككى يۈز يىگىرمە بەش يۈەن"),"CNY");
        ok(spoken("10:00").equals("سائەت ئون"),"full hour");
        ok(spoken("08:30").equals("سائەت سەككىز يېرىم"),"half hour");
        ok(spoken("سائەت 07:05").equals("سائەت يەتتىدىن بەش مىنۇت ئۆتتى")||spoken("سائەت 07:05").equals("سائەت يەتتەدىن بەش مىنۇت ئۆتتى"),"clock");
        ok(spoken("2026-12-26").contains("ئاي")&&!spoken("2026-12-26").contains("مىنۇس"),"date");
        ok(spoken("50%").equals("يۈزدىن ئەللىك"),"percent");
        ok(spoken("١٢٣").equals("يۈز يىگىرمە ئۈچ"),"arabic digits");
        ok(spoken("0.0025").equals("نۆل چېكىت نۆل نۆل ئىككى بەش"),"fraction leading zeroes");
        ok(spoken("13500000000").split(" ").length==11,"phone digits");
        ok(spoken("https://example.org/123 [test](https://example.org/1) [32]").isEmpty(),"links");
        ok(spoken("سالام دانا").contains("سالام"),"Uyghur");
        for(String s:Pronounce.parts("سۆز ".repeat(120)))ok(s.length()<=72,"parts");
    }
    static short[] frames(short[] data){
        Segment segment=new Segment(3400,460);short[] frame=new short[320];short[] result=null;
        for(int t=-12;t<data.length/320+31;t++){
            Arrays.fill(frame,(short)0);
            if(t>=0&&t<data.length/320)System.arraycopy(data,t*320,frame,0,320);
            result=segment.feed(frame);
            if(result!=null)break;
        }
        return result;
    }
    static void wakeTest()throws Exception{
        List<float[][]> refs=Wake.read(new FileInputStream("app/assets/ego.bin"));
        ok(refs.size()>=3,"wake template");
        ok(frames(new short[320*8])==null,"silent sample");
        short[] click=new short[320*8];Arrays.fill(click,0,320,(short)1611);
        ok(frames(click)==null,"click");
        Random rng=new Random(67);double positiveWorst=0,negativeBest=2;
        List<String> names=new ArrayList<>(Arrays.asList("clear-wake-94","clear-wake-103","warm-wake-94","warm-wake-103","clear10","warm5","ready_warm","ready_clear","clear7","warm2"));
        for(String v:new String[]{"clear","warm"})for(String p:new String[]{"sample","preview","network","unclear","account","funds","later","model","microphone"})names.add(v+"_"+p);
        for(String name:names){
            boolean hit=name.contains("-wake-")||name.endsWith("_sample");short[] src=DecoderChecks.wav("lab/"+name+".wav");
            for(double ratio:new double[]{1,.93,1.07}){
                short[] wave=new short[(int)(src.length/ratio)];
                for(int i=0;i<wave.length;i++)wave[i]=(short)(.66*src[(int)(i*ratio)]+rng.nextGaussian()*29);
                short[] cut=frames(wave);
                ok(cut!=null,"audio segmentation");
                double score=Wake.score(Wake.features(cut),refs);
                if(hit)positiveWorst=Math.max(positiveWorst,score);else negativeBest=Math.min(negativeBest,score);
                ok(hit==(score<=.53),"wake "+name+" "+ratio+" "+score);
            }
        }
        System.out.println("Synthetic wake template checks. Worst positive "+positiveWorst+" closest negative "+negativeBest);
    }
    public static void main(String[] args)throws Exception{
        numberTest();wakeTest();System.out.println("Pronunciation and wake checks passed: "+count);
    }
}
