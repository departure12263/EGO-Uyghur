package top.dana.voice;
import android.content.*;
import android.content.res.*;
import android.media.*;
import android.os.*;
import java.io.*;
import java.nio.*;
import java.nio.channels.FileChannel;
import java.lang.ref.WeakReference;
import java.util.*;

final class AudioIO {
    interface Level {void meter(double v);}
    static final class Pack implements Speech.Models {
        final Context context;
        final HashMap<String,WeakReference<ByteBuffer>> maps=new HashMap<>();
        Pack(Context c){context=c;}
        public String path(String name)throws Exception{return asset(context,name);}
        public ByteBuffer mapped(String name){
            // On 64-bit devices, load stored assets directly from the signed APK.
            // Smaller address spaces use an ordinary file-backed session.
            if(!android.os.Process.is64Bit())return null;
            WeakReference<ByteBuffer> old=maps.get(name);
            ByteBuffer backing=old==null?null:old.get();
            if(backing!=null)return backing.duplicate().order(ByteOrder.nativeOrder());
            try(AssetFileDescriptor fd=context.getAssets().openFd(name);
                FileInputStream in=new FileInputStream(fd.getFileDescriptor())){
                ByteBuffer buf=in.getChannel().map(FileChannel.MapMode.READ_ONLY,fd.getStartOffset(),fd.getLength());
                maps.put(name,new WeakReference<>(buf));
                return buf.duplicate().order(ByteOrder.nativeOrder());
            }catch(IOException|IllegalArgumentException|UnsupportedOperationException ignored){return null;}
        }
    }
    static String asset(Context c,String name)throws Exception{
        File dir=new File(c.getNoBackupFilesDir(),"speech4");dir.mkdirs();
        File file=new File(dir,name);
        long len;
        try(AssetFileDescriptor f=c.getAssets().openFd(name)){len=f.getLength();}
        if(file.isFile()&&file.length()==len)return file.getAbsolutePath();
        if(dir.getUsableSpace()<len+30000000)throw new Deep.Fail("noSpace");
        File temp=new File(dir,name+".part");
        try(InputStream in=c.getAssets().open(name);OutputStream out=new FileOutputStream(temp)){
            byte[] buf=new byte[262144];
            for(int n;(n=in.read(buf))!=-1;){Speech.check();out.write(buf,0,n);}
        }catch(Exception e){temp.delete();throw e;}
        if(temp.length()!=len||!temp.renameTo(file))throw new IOException("asset");
        return file.getAbsolutePath();
    }
    static short[] listen(int wait,int max,int silence,Level events)throws Exception{
        return listen(wait,max,silence,events,()->false);
    }
    static short[] listen(int wait,int max,int silence,Level events,java.util.function.BooleanSupplier jump)throws Exception{
        Speech.check();int min=AudioRecord.getMinBufferSize(16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);
        AudioRecord mic;
        try{
            mic=new AudioRecord(MediaRecorder.AudioSource.MIC,16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,Math.max(min*3,12800));
        }catch(Exception e){throw new Deep.Fail("micError");}
        try{
            if(mic.getState()!=AudioRecord.STATE_INITIALIZED)throw new Deep.Fail("micError");
            mic.startRecording();
            if(mic.getRecordingState()!=AudioRecord.RECORDSTATE_RECORDING)throw new Deep.Fail("micError");
            short[] frame=new short[Segment.FRAME];Segment seg=new Segment(max,silence);
            long start=SystemClock.elapsedRealtime();int ticks=0;
            while(true){
                Speech.check();
                if(jump.getAsBoolean())return null;
                int n=mic.read(frame,0,frame.length,AudioRecord.READ_BLOCKING);
                if(n<0)throw new Deep.Fail("micError");
                if(n!=frame.length)Arrays.fill(frame,Math.max(n,0),frame.length,(short)0);
                if(wait>0&&seg.count==0&&SystemClock.elapsedRealtime()-start>wait*1000L)return null;
                short[] result=seg.feed(frame);
                if(++ticks%5==0)events.meter(Math.min(1,Math.sqrt(seg.vol/2950)));
                if(result!=null)return result;
            }
        }finally{mic.release();events.meter(0);}
    }
    static void tone(boolean error)throws InterruptedException{
        ToneGenerator g=null;
        try{g=new ToneGenerator(AudioManager.STREAM_MUSIC,52);g.startTone(error?ToneGenerator.TONE_PROP_NACK:ToneGenerator.TONE_PROP_BEEP,120);Thread.sleep(280);}
        catch(RuntimeException ignored){}finally{if(g!=null)g.release();}
    }
    static void play(short[] pcm,Level events)throws Exception{
        Speech.check();if(pcm.length==0)return;
        final int mask=AudioFormat.CHANNEL_OUT_MONO,encoding=AudioFormat.ENCODING_PCM_16BIT;
        AudioTrack t=new AudioTrack.Builder().setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
          .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()).setAudioFormat(new AudioFormat.Builder()
          .setEncoding(encoding).setSampleRate(16000).setChannelMask(mask).build())
          .setTransferMode(AudioTrack.MODE_STREAM).setBufferSizeInBytes(Math.max(8192,AudioTrack.getMinBufferSize(16000,mask,encoding)*2)).build();
        try{
            t.play();
            int ticks=0;
            for(int pos=0;pos<pcm.length;){
                Speech.check();
                int n=t.write(pcm,pos,Math.min(1024,pcm.length-pos));
                if(n<=0)throw new Deep.Fail("playError");
                if(ticks++%2==0)events.meter(Math.min(1,Wake.rms(pcm,pos,n)/6500));
                pos+=n;
            }
            long until=SystemClock.elapsedRealtime()+1400;
            while(t.getPlaybackHeadPosition()<pcm.length&&SystemClock.elapsedRealtime()<until)Thread.sleep(25);
        }finally{t.release();events.meter(0);}
    }
}
