package top.dana.voice;
import java.util.*;
import java.io.*;

public final class VoiceValidation {
  static final String[] original={
    "مەن بازارغا قاچان بارسام ياخشى",
    "بۇ يەردىن بېكەتكە قانداق بارىمەن",
    "كەچتە سىرتقا چىقسام سوغۇق بولامدۇ",
    "چۈشتە تاماق يەيمىز",
    "ئالما بىلەن نەشپۈتنىڭ قانداق پەرقى بار",
    "نەۋرەمنىڭ تۇغۇلغان كۈنىگە نېمە ئالسام بولىدۇ",
    "بۈگۈن ھەپتىنىڭ قايسى كۈنى",
    "ئەتە چۈشتىن كېيىن شامال چىقامدۇ",
    "قەشقەردىن ئاقسۇغا بارىدىغان پويىز بارمۇ",
    "خوتەندە يامغۇر ياغامدۇ",
    "قورۇما قورۇشنى ئۆگىتىپ قويۇڭ",
    "كۈندە قانچىلىك سۇ ئىچىش كېرەك",
    "ئىككى يۈز بەش يۈەنگە يەنە ئون يۈەن قوشساق قانچە بولىدۇ",
    "بىر كىلو ئالما ئون بەش يۈەن",
    "ئىككى گىرام ئالتۇن ئالسام قانچىلىك چىقىم بولىدۇ",
    "تۈنۈگۈن دۇنيادا قانداق ئىشلار يۈز بەردى",
    "ياخشى ئۇخلاش ئۈچۈن نېمە قىلاي",
    "يېقىن ئەتراپتا دوختۇرخانا بارمۇ",
    "ئۈرۈمچى بىلەن كورلىنىڭ ئارىلىقى قانچە كىلومېتىر",
    "قىش پەسلىدە قانداق مېۋە يېسەم ياخشى",
    "تېلېفوننىڭ ئاۋازىنى قانداق چوڭايتىمەن",
    "قۇياش نېمىشقا شەرقتىن چىقىدۇ",
    "ئاۋازىڭىزنى سەل ئاستا قىلالامسىز",
    "ئەمدى چۈشەندىم سىزگە كۆپ رەھمەت"
  };
  public static void main(String[] args)throws Exception{
    WordDecoder lex=new WordDecoder(new FileInputStream("app/assets/words.bin"),2.7);
    lex.commands=true;
    int count=0,n=0,g=0,b=0,wins=0,losses=0;
    for(String voice:new String[]{"clear","warm"}){
      long start=System.nanoTime(); List<short[]> clips=new ArrayList<>();
      try(Speech sp=new Speech(new DecoderChecks.FileWeights())){
        Random noise=new Random(1590);
        for(int i=0;i<original.length;i++){
          short[] audio=AudioTest.pad(sp.render(original[i],voice,92+(i*7)%17));
          for(int j=0;j<audio.length;j++)audio[j]=(short)Math.max(-32767,Math.min(32767,audio[j]*0.78+noise.nextGaussian()*(i%3==0?14:3)));
          clips.add(audio);
        }
        System.out.println(voice+" synthesized ms "+(System.nanoTime()-start)/1000000L);
        String[] baseline={null};int good=0,bad=0,cg=0,cb=0,total=0;
        sp.decoder=raw->{baseline[0]=WordDecoder.greedy(raw);return lex.decode(raw);};
        for(int i=0;i<clips.size();i++){
          String result=sp.transcribe(clips.get(i));
          int x=DecoderChecks.distance(baseline[0],original[i]),y=DecoderChecks.distance(result,original[i]);
          if(x!=y)System.out.println(voice+" "+i+" "+x+" -> "+y+" "+result);
          if(x>y)good++;else if(x<y)bad++;
          cg+=x;cb+=y;total+=original[i].length();count++;
        }
        System.out.println(voice+" characters="+total+" single best="+cg+" vocabulary beam="+cb+" improved="+good+" regressed="+bad);
        g+=cg;b+=cb;n+=total;wins+=good;losses+=bad;
      }
    }
    System.out.println("held-out="+count+" chars="+n+" baseline="+g+" test="+b+" wins="+wins+" losses="+losses);
  }
}
