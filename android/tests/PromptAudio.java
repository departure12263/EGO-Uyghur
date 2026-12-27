package top.dana.voice;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;

/** Pre-render short local prompts so an interrupted connection or a model
 * error is understandable even with the screen off. Only test speech is read. */
public final class PromptAudio {
  static final String[][] lines={
    {"network","تورغا ئۇلىنالمىدىم. تور ئۇلىنىشىنى تەكشۈرۈپ بېقىڭ."},
    {"unclear","ئاۋازىڭىزنى ئېنىق ئاڭلىيالمىدىم. يەنە بىر قېتىم سۆزلەپ بېرىڭ."},
    {"funds","ھېساباتتىكى پۇل يېتىشمىدى. ھېساباتقا پۇل قاچىلاش كېرەك."},
    {"account","ھېساباتقا ئۇلىنالمىدىم. تەڭشەكتىن ئاچقۇچنى تەكشۈرۈڭ."},
    {"model","ئاۋازنى بىر تەرەپ قىلالمىدىم. ئەپنى قايتا ئېچىپ بېقىڭ."},
    {"later","ھازىر جاۋاب بېرەلمىدىم. سەل تۇرۇپ قايتا سوراپ بېقىڭ."},
    {"microphone","مىكروفوننى ئاچالمىدىم. تەڭشەكلەرنى تەكشۈرۈپ بېقىڭ."}
  };
  static short[] record(Speech sp,String line,String tone,int rate)throws Exception{
    List<short[]> parts=new ArrayList<>();int length=0;
    for(String s:Pronounce.parts(line)){
      short[] pcm=sp.render(s,tone,rate);if(pcm.length<4000)throw new IOException("empty");
      parts.add(pcm);length+=pcm.length+3440;
    }
    int start=0;short[] data=new short[length-1950];
    for(short[] part:parts){System.arraycopy(part,0,data,start,part.length);start+=part.length+3440;}
    return data;
  }
  public static void main(String[] args)throws Exception{
    Path dir=Paths.get("app/assets/prompts");Files.createDirectories(dir);
    String[][] prompts=args.length>0&&"preview".equals(args[0])?
      new String[][]{{"sample","سالام ئېگو"},{"preview","ياخشىمۇسىز، مەن ئېگو. سىزگە قانداق ياردەم قىلاي؟"}}:lines;
    try(Speech sp=new Speech(new DecoderChecks.FileWeights())){
      for(String tone:new String[]{"clear","warm"}){
        ArrayList<List<short[]>> candidates=new ArrayList<>();
        for(String[] item:prompts){
          ArrayList<short[]> clips=new ArrayList<>();
          for(int rate:prompts==lines?new int[]{97,100,94}:new int[]{100,100,100})clips.add(record(sp,item[1],tone,rate));
          candidates.add(clips);
        }
        int i=0;
        for(String[] item:prompts){
          String target=String.join(" ",Pronounce.parts(item[1]));
          short[] best=null;String words="";int error=Integer.MAX_VALUE;
          for(short[] clip:candidates.get(i++)){
            String pred=sp.transcribe(AudioTest.pad(clip));
            int e=DecoderChecks.distance(pred,target);
            if(e<error){best=clip;words=pred;error=e;}
          }
          System.out.printf("%s %s %.2f s edits %d/%d · %s%n",tone,item[0],best.length/16000.,error,target.length(),words);
          ByteBuffer b=ByteBuffer.allocate(best.length*2).order(ByteOrder.LITTLE_ENDIAN);
          b.asShortBuffer().put(best);
          Files.write(dir.resolve(tone+"_"+item[0]+".raw"),b.array());
          AudioTest.pcm(best,tone+"_"+item[0]);
        }
      }
    }
  }
}
