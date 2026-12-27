package top.dana.voice;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;
public class AudioTest{
 static short[] pad(short[] raw){short[] pre=new short[raw.length+4800];System.arraycopy(raw,0,pre,2400,raw.length);return pre;}
 static void pcm(short[] raw,String name)throws Exception{
    ByteBuffer b=ByteBuffer.allocate(44+raw.length*2).order(ByteOrder.LITTLE_ENDIAN);
    b.put("RIFF".getBytes()).putInt(raw.length*2+36).put("WAVEfmt ".getBytes()).putInt(16).putShort((short)1).putShort((short)1);
    b.putInt(16000).putInt(32000).putShort((short)2).putShort((short)16).put("data".getBytes()).putInt(raw.length*2);
    b.asShortBuffer().put(raw);Files.write(Paths.get("lab/"+name+".wav"),b.array());
 }
 public static void main(String[] args)throws Exception{
   try(Speech sp=new Speech(f->"models/"+f)){
    List<float[][]> refs=new ArrayList<>();
    List<short[]> tests=new ArrayList<>();
    long a=System.currentTimeMillis();
    for(String v:new String[]{"warm","clear"}){
     for(int speed:new int[]{94,103}){
        short[] z=sp.render("سالام ئېگو",v,speed);pcm(z,v+"-wake-"+speed);float[][] features=Wake.features(pad(z));
        if(features==null)throw new Exception("too long");refs.add(features);
     }
     short[] t=sp.render("مەن بۇ يەردە سۆزلەڭ",v,98);pcm(t,"ready_"+v);tests.add(t);
     for(String q:new String[]{"ياخشىمۇسىز سىزگە قانداق ياردەم قىلاي","ئەتە كورلىدىن ئۈرۈمچىگە بارىدىغان پويىز بېلىتى قانچە پۇل","ئالتۇننىڭ بۈگۈنكى باھاسى قانچە پۇل","بۈگۈن ھاۋا قانداق"}){
        short[] result=sp.render(q,v,99);tests.add(result);pcm(result,v+tests.size());
     }
    }
    System.out.println("TTS + startup ms: "+(System.currentTimeMillis()-a));a=System.currentTimeMillis();
    Wake.save(new FileOutputStream("app/assets/ego.bin"),refs);
    for(short[] z:tests){
      System.out.println(String.format("%.2f",Wake.score(Wake.features(pad(z)),refs))+" "+sp.transcribe(pad(z)));
    }
    System.out.println("ASR ms: "+(System.currentTimeMillis()-a));
    for(String st:new String[]{"بۈگۈن -12°C.","2026-12-26، 136.05 يۈەن، 50%","ھەر گىرامى 681 يۈەن","123 1000 100000 28143 1000000","سالام دانا."})
      System.out.println(Pronounce.parts(st));
   }
 }
}
