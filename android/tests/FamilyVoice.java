package top.dana.voice;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;

/** Synthetic in-memory TTS -> ASR. No microphone, audio device or network. */
public class FamilyVoice {
    static final String[] prompts={
      "ئاپا", "ئوغلىمغا تېلېفون قىل","قىزىمغا تېلېفون قىلىپ بەر","ھەئە","ماقۇل","ياق","توختا","بىكار قىل",
      "سۈتنى ئون مىنۇت قاينات","ئون مىنۇت ۋاقىت توشسا ئەسكەرت","ئىككى مىنۇتتىن كېيىن ئەسكەرت",
      "قانچە ۋاقىت قالدى","يەنە بەش مىنۇت قوش","ئەتە ئەتىگەن سائەت سەككىزدە ئويغات",
      "ھەر كۈنى ئەتىگەن سائەت سەككىزدە دورا ئىچىشنى ئەسكەرت","قايتا ئېيت","ئاستا سۆزلە","ئەتەچۇ",
      "سائەت قانچە بولدى","سۈت پىشتىمۇ","ئوغلىمغا تېلېفون قىلما","سائەت يەتتىگە قوڭغۇراق تەڭشە"
    };
    static final String[] confirmations={"ھەئە شۇنداق","ھەئە ماقۇل","شۇنداق","ماقۇل بولىدۇ","تېلېفون قىلىڭ","ياق قىلما","ياق بولمايدۇ","ماقۇل ئەمەس","ھازىر ئەمەس","قىلماڭ","ياق توختا","ياق ياق"};
    static final String[] alerts={"ۋاقىت توشتى","سۈتنىڭ ۋاقتى توشتى","قوپۇش ۋاقتى بولدى","دورا ئىچىش ۋاقتى بولدى"};
    public static void main(String[] args)throws Exception{
        WordDecoder lex=new WordDecoder(new FileInputStream("app/assets/words.bin"),2.7);
        int guarded=0;
        try(Speech sp=new Speech(new DecoderChecks.FileWeights())){
            lex.commands=true;sp.decoder=lex::decode;
            for(String voice:new String[]{"clear","warm"}){
                List<short[]> clips=new ArrayList<>();
                for(String line:prompts)clips.add(AudioTest.pad(sp.render(line,voice,96)));
                List<short[]> decision=new ArrayList<>();
                for(String line:confirmations)decision.add(AudioTest.pad(sp.render(line,voice,98)));
                if(args.length>0&&args[0].equals("--prompts")){
                    for(int i=0;i<alerts.length;i++){
                        short[] wave=sp.render(alerts[i],voice,92);
                        ByteBuffer b=ByteBuffer.allocate(wave.length*2).order(ByteOrder.LITTLE_ENDIAN);
                        b.asShortBuffer().put(wave);
                        Path dir=Paths.get("app/res/raw");Files.createDirectories(dir);
                        int bytes=wave.length*2+16000+32000;
                        ByteBuffer wav=ByteBuffer.allocate(44+bytes).order(ByteOrder.LITTLE_ENDIAN);
                        wav.put("RIFF".getBytes()).putInt(36+bytes).put("WAVEfmt ".getBytes()).putInt(16).putShort((short)1).putShort((short)1)
                            .putInt(16000).putInt(32000).putShort((short)2).putShort((short)16).put("data".getBytes()).putInt(bytes);
                        for(int k=0;k<8000;k++){
                            int index=k%4000;
                            double level=Math.max(0,Math.min(1,Math.min(index/140.,(2600-index)/300.)));
                            wav.putShort((short)(12500*Math.sin(2*Math.PI*k*880/16000.)*level));
                        }
                        wav.put(b.array());Files.write(dir.resolve(voice+"_alarm"+i+".wav"),wav.array());
                    }
                }
                int n=0,gate=0;
                for(int i=0;i<clips.size();i++){
                    short[] clip=clips.get(i);
                    if(VoiceGate.signal(clip))gate++;
                    String t=sp.transcribe(clip);if(t.equals(prompts[i]))n++;
                    if(i!=3&&i!=4){
                        if(Family.yes(Family.clean(t)))throw new AssertionError("false confirmation "+voice+" "+i);
                        guarded++;
                    }
                    System.out.println(voice+" "+i+" "+(prompts[i].equals(t)?"OK":t));
                }
                System.out.println(voice+" exact "+n+"/"+clips.size()+" voice activity "+gate+"/"+clips.size());
                for(int i=0;i<decision.size();i++){
                    String t=sp.transcribe(decision.get(i));
                    System.out.println(voice+" decision "+i+" "+t);
                    if(i>=5){
                        if(Family.yes(Family.clean(t)))throw new AssertionError("false positive "+voice+" "+i);
                        guarded++;
                    }
                }
                if(gate<clips.size()-1)throw new AssertionError("gate too strict");
            }
        }
        System.out.println("Non-affirmative clips rejected as confirmation: "+guarded);
    }
}
