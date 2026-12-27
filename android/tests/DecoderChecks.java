package top.dana.voice;
import java.util.*;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.nio.channels.*;
public final class DecoderChecks {
    static int distance(String a,String b){
        int[] prev=new int[b.length()+1];for(int j=1;j<prev.length;j++)prev[j]=j;
        for(int i=1;i<=a.length();i++){
            int[] next=new int[prev.length];next[0]=i;
            for(int j=1;j<next.length;j++){
                next[j]=Math.min(prev[j-1]+(a.charAt(i-1)==b.charAt(j-1)?0:1),Math.min(prev[j]+1,next[j-1]+1));
            }
            prev=next;
        }
        return prev[b.length()];
    }
    static final String[] prompts={
        "سالام دانا","مەن بۇ يەردە سۆزلەڭ","بۈگۈن كورلىدا ھاۋا قانداق","ئالتۇننىڭ بۈگۈنكى باھاسى قانچە پۇل",
        "ياخشىمۇسىز سىزگە قانداق ياردەم قىلاي","ئەتە كورلىدىن ئۈرۈمچىگە بارىدىغان پويىز بېلىتى قانچە پۇل",
        "بۈگۈن ھاۋا ئوچۇق تېمپېراتۇرا يىگىرمە بەش گىرادۇس","بۈگۈن ھاۋا قانداق","سالام ئېگو"
    };
    static class FileWeights implements Speech.Models{
        public String path(String f){return "models/"+f;}
        public ByteBuffer mapped(String name)throws Exception{
            try(FileChannel ch=FileChannel.open(Paths.get(path(name)),StandardOpenOption.READ)){
                return ch.map(FileChannel.MapMode.READ_ONLY,0,ch.size()).order(ByteOrder.nativeOrder());
            }
        }
    }
    static short[] wav(String path)throws Exception{
        byte[] b=Files.readAllBytes(Paths.get(path));
        short[] data=new short[(b.length-44)/2+4800];
        ByteBuffer.wrap(b,44,b.length-44).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(data,2400,data.length-4800);
        return data;
    }
    public static void main(String[] args)throws Exception{
        double[] weight={0,1.25,2,3,4,5,6};
        ArrayList<WordDecoder> decoders=new ArrayList<>();
        for(double w:weight)decoders.add(new WordDecoder(new FileInputStream("app/assets/words.bin"),w));
        Map<String,String> tests=new LinkedHashMap<>();
        for(String name:new String[]{"warm","clear"}){
            tests.put("ready_"+name,prompts[1]);int k=0;
            for(int i:new int[]{4,5,3,7})tests.put(name+((name.equals("warm")?2:7)+k++),prompts[i]);
            for(int speed:new int[]{94,103})tests.put(name+"-wake-"+speed,prompts[8]);
        }
        for(String voice:new String[]{"voice2-","voice7-"})for(int j=0;j<7;j++)tests.put(voice+j,prompts[j]);
        int[] errors=new int[weight.length+1];int total=0;
        try(Speech sp=new Speech(new FileWeights())){
            long t=System.currentTimeMillis();
            float[][][] scores={null};sp.decoder=raw->{scores[0]=raw;return WordDecoder.greedy(raw);};
            for(Map.Entry<String,String> test:tests.entrySet()){
                String name=test.getKey(),expected=test.getValue();total+=expected.length();
                String greedy=sp.transcribe(wav("lab/"+name+".wav"));
                int e=distance(greedy,expected);
                errors[0]+=e;
                for(int i=0;i<decoders.size();i++){
                    String beam=decoders.get(i).decode(scores[0]);int err=distance(beam,expected);
                    errors[i+1]+=err;
                    if(i==4&&!beam.equals(greedy))System.out.println(name+" "+e+" -> "+err+"\n  "+greedy+"\n  "+beam);
                }
            }
            System.out.println("clips="+tests.size()+", chars="+total+", edit distances greedy and beam "+Arrays.toString(weight)+" = "+Arrays.toString(errors)+", elapsed ms "+(System.currentTimeMillis()-t));
            for(String v:new String[]{"clear","warm"}){
              for(String line:new String[]{"ئەتە كورلىدا ھاۋا ئوچۇق","تېمپېراتۇرا نۆلدىن تۆۋەن ئون ئىككى گىرادۇس","ھەر گىرامى ئالتە يۈز سەكسەن بىر يۈەن"}){
                 short[] p=sp.render(line,v,100);if(p.length<4000)throw new AssertionError("short model output");
                 System.out.println("voice: "+v+" file="+line.length()+" length="+p.length);
              }
            }
        }
    }
}
