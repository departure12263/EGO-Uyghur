package top.dana.voice;
import java.io.*;
import java.util.*;

/** CTC prefix beam. A known word breaks close ties only. Unseen names remain legal. */
final class WordDecoder {
    final int root;
    boolean commands=false;
    // Give words in the home vocabulary a modest prior. Never complete a sentence,
    // infer a contact, or boost affirmative words over denials.
    static final Set<String> HOME=new HashSet<>(Arrays.asList((
        "سائەت سۈت سۈتنى مىنۇت ۋاقىت مىنۇتتىن سېكۇنت قاينات قالدى يەنە قوش يېرىم كېيىن توشسا "+
        "ئەتە ئەتەچۇ ئەتىگەن ھەر كۈنى دورا ئەسكەرت ئىچىشنى ئويغات قوڭغۇراق تەڭشە تەڭشىگىن قايتا ئېيت ئاستا "+
        "ئوغلىمغا قىزىمغا نەۋرەمگە تېلېفون قىلما قىلماڭ قىلىپ قىل بەر بېرىڭ ياق توختا بىكار بولدى سۆزلە سەككىزدە يەتتىدە يەتتىگە سەككىزگە "+
        String.join(" ",Pronounce.ONE)+" "+String.join(" ",Pronounce.TEN)).split(" ")));
    static final Set<String> PREFIX=new HashSet<>();
    static {
        for(String word:HOME)for(int i=2;i<word.length();i++)PREFIX.add(word.substring(0,i));
    }
    static String tail(String text){return text.substring(text.lastIndexOf(' ')+1);}
    static double homeBonus(String text){
        String word=tail(text);
        if(!HOME.contains(word))return 0;
        // Avoid overcorrecting very short tokens that could be part of a denial.
        return word.length()<=3?1.25:Math.min(3.6,1.0+word.length()*.43);
    }
    final int[] offsets,edges;
    final double gain;
    private static final int WIDTH=18;
    private static final double NONE=-1e100;
    WordDecoder(InputStream data,double weight)throws IOException{
        try(DataInputStream in=new DataInputStream(new BufferedInputStream(data,65536))){
            if(in.readInt()!=0x45474f31)throw new IOException("lexicon header");
            root=in.readInt();int n=in.readInt(),m=in.readInt();
            if(n<2||root<0||root>=n-1||n>600000||m>900000||m<1)throw new IOException("lexicon size");
            offsets=new int[n];edges=new int[m];gain=weight;
            for(int i=0;i<n;i++)offsets[i]=in.readInt();
            for(int i=0;i<m;i++)edges[i]=in.readInt();
            if((offsets[n-1]>>>1)!=m)throw new IOException("lexicon length");
        }
    }
    int next(int state,int tok){
        if(state<0)return -1;
        int lo=offsets[state]>>>1,hi=(offsets[state+1]>>>1)-1;
        while(lo<=hi){
            int mid=(lo+hi)>>>1,label=edges[mid]&63;
            if(label==tok)return edges[mid]>>>6;
            if(label<tok)lo=mid+1;else hi=mid-1;
        }
        return -1;
    }
    boolean terminal(int state){return state>=0&&(offsets[state]&1)!=0;}
    static double add(double a,double b){
        if(a<b){double t=a;a=b;b=t;}
        return a-b>18?a:a+Math.log1p(Math.exp(b-a));
    }
    final class Hyp {
        final String text;
        final int last,index,length;
        final double language;
        double blank=NONE,letter=NONE,rank;
        Hyp(){text="";last=-1;index=root;length=0;language=0;}
        Hyp(Hyp old,int symbol,String value){
            text=value;last=symbol;
            if(symbol==0){index=root;length=0;language=old.language+old.bonus();}
            else{index=next(old.index,symbol);length=old.length+1;language=old.language;}
        }
        Hyp(Hyp old){text=old.text;last=old.last;index=old.index;length=old.length;language=old.language;}
        double sum(){return add(blank,letter);}
        double bonus(){
            if(length<2)return 0;
            if(commands&&homeBonus(text)>0)return gain*homeBonus(text);
            if(!terminal(index))return -gain*.24;
            return gain*Math.min(1.0,(length-1)/3.0);
        }
        double live(){
            double bias=0;
            if(commands&&length>1){
                bias=gain*Math.max(homeBonus(text)*.72,PREFIX.contains(tail(text))?Math.min(1.4,length*.35):0);
            }
            return sum()+language+bias+(index<0?-gain*.23:terminal(index)?gain*.24:0);
        }
        double finish(){return sum()+language+bonus();}
    }
    String decode(float[][] logits)throws InterruptedException{
        ArrayList<Hyp> beam=new ArrayList<>(WIDTH);Hyp start=new Hyp();start.blank=0;beam.add(start);
        HashMap<String,Hyp> interim=new HashMap<>(128);
        int[] shortlist=new int[34];
        for(int frame=0;frame<logits.length;frame++){
            if((frame&31)==0)Speech.check();
            float[] row=logits[frame];float max=row[0];
            for(int i=1;i<row.length;i++)max=Math.max(max,row[i]);
            int count=0;
            for(int tok=0;tok<34;tok++)if(row[tok]>=max-8.0f)shortlist[count++]=tok;
            if(count==0){for(Hyp h:beam){h.blank=h.sum();h.letter=NONE;}continue;}
            double blank=add(row[35],row[34])-max;
            interim.clear();
            for(Hyp h:beam){
                double sum=h.sum();Hyp same=interim.get(h.text);
                if(same==null){same=new Hyp(h);interim.put(h.text,same);}
                same.blank=add(same.blank,sum+blank);
                for(int j=0;j<count;j++){
                    int tok=shortlist[j];double p=row[tok]-max;
                    if(tok==h.last)same.letter=add(same.letter,h.letter+p);
                    double from=tok==h.last?h.blank:sum;
                    if(from<NONE/2||tok==0&&h.last==0)continue;
                    String key=h.text+Speech.asrSymbols.charAt(tok);
                    Hyp ext=interim.get(key);
                    if(ext==null){ext=new Hyp(h,tok,key);interim.put(key,ext);}
                    ext.letter=add(ext.letter,from+p);
                }
            }
            beam.clear();
            for(Hyp h:interim.values()){h.rank=h.live();beam.add(h);}
            Collections.sort(beam,(a,b)->Double.compare(b.rank,a.rank));
            if(beam.size()>WIDTH)beam.subList(WIDTH,beam.size()).clear();
        }
        Hyp best=beam.get(0);
        for(Hyp h:beam)if(h.finish()>best.finish())best=h;
        return best.text.trim();
    }
    static String greedy(float[][] logits){
        int last=-1;StringBuilder text=new StringBuilder();
        for(float[] row:logits){
            int best=0;
            for(int i=1;i<row.length;i++)if(row[i]>row[best])best=i;
            if(best!=last&&best<Speech.asrSymbols.length())text.append(Speech.asrSymbols.charAt(best));
            last=best;
        }
        return text.toString().trim();
    }
}
