package top.dana.voice;
import java.util.Arrays;
// 20 ms mono frames at 16 kHz. Pre-roll protects the first syllable.
final class Segment {
    static final int FRAME=320;
    final short[] ring=new short[FRAME*9], p;
    final int silenceMs;
    int ptr,count,hot,quiet,spoken,blank;
    double noise=50,vol;
    Segment(int limitMs,int silenceMs){p=new short[limitMs*16+ring.length];this.silenceMs=silenceMs;}
    short[] feed(short[] frame){
        vol=Wake.rms(frame,0,FRAME);
        blank=vol<2?blank+1:0;
        boolean voice=vol>Math.max(140,noise*2.7);
        if(count==0){
            System.arraycopy(frame,0,ring,ptr,FRAME);ptr=(ptr+FRAME)%ring.length;
            if(!voice)noise=.94*noise+.06*vol;
            hot=voice?hot+1:0;
            if(hot>=3){
                System.arraycopy(ring,ptr,p,0,ring.length-ptr);System.arraycopy(ring,0,p,ring.length-ptr,ptr);
                count=ring.length;spoken=hot;
            }
        }else{
            System.arraycopy(frame,0,p,count,FRAME);count+=FRAME;
            if(vol>Math.max(105,noise*1.8)){quiet=0;spoken++;}else quiet++;
            if(quiet*20>=silenceMs||count+FRAME>p.length){
                if(spoken>=8)return Arrays.copyOf(p,Math.min(count,count-quiet*FRAME+FRAME*7));
                count=hot=quiet=spoken=0;
            }
        }
        return null;
    }
}
