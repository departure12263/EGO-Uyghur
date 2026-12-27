package top.dana.voice;
import ai.onnxruntime.*;
import java.io.*;
import java.nio.*;
import java.util.*;

/** Platform-independent CPU inference. Both models run sequentially to limit peak memory. */
final class Speech implements AutoCloseable {
    interface Models {String path(String file)throws Exception;
        default ByteBuffer mapped(String file)throws Exception{return null;}
    }
    interface Decoder {String decode(float[][] output)throws Exception;}
    final Models models;
    Decoder decoder=WordDecoder::greedy;
    final OrtEnvironment env=OrtEnvironment.getEnvironment();
    static final String asrSymbols=" ئابتجخدرزسشغفقكلمنوىيپچژڭگھۆۇۈۋېە";
    static final String VOCAB="ى|اەلنرۇدئتقميبسكشڭغپېزۈوھچگخۋۆ-جف012654 ";
    private OrtSession voice,ear;
    private final Object runLock=new Object();
    private OrtSession.RunOptions running;
    private String loaded="";
    Speech(Models m){models=m;}
    private OrtSession load(String file)throws Exception{
        try(OrtSession.SessionOptions so=new OrtSession.SessionOptions()){
            so.setIntraOpNumThreads(Math.max(1,Math.min(4,Runtime.getRuntime().availableProcessors()-1)));
            so.setInterOpNumThreads(1);
            so.setMemoryPatternOptimization(false);
            so.setCPUArenaAllocator(false);
            so.addConfigEntry("session.intra_op.allow_spinning","0");
            so.addConfigEntry("session.inter_op.allow_spinning","0");
            so.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.BASIC_OPT);
            ByteBuffer buffer=models.mapped(file);
            if(buffer!=null){
                try{return env.createSession(buffer,so);}
                catch(OrtException|IllegalArgumentException badMapping){check();}
            }
            return env.createSession(models.path(file),so);
        }
    }
    void clearVoice()throws Exception{if(voice!=null){voice.close();voice=null;}}
    void clearEar()throws Exception{if(ear!=null){ear.close();ear=null;}}
    synchronized public void close(){try{clearVoice();clearEar();}catch(Exception ignored){}}
    void interruptInference(){
        synchronized(runLock){
            try{if(running!=null)running.setTerminate(true);}catch(OrtException ignored){}
        }
    }
    private OrtSession.Result infer(OrtSession model,Map<String,OnnxTensor> tensors)throws Exception{
        try(OrtSession.RunOptions options=new OrtSession.RunOptions()){
            synchronized(runLock){check();running=options;}
            try{return model.run(tensors,options);}
            finally{synchronized(runLock){running=null;}}
        }
    }
    static void check()throws InterruptedException{if(Thread.currentThread().isInterrupted())throw new InterruptedException();}
    synchronized String transcribe(short[] data)throws Exception{
        check();clearVoice();
        if(data==null||data.length<3200)return "";
        if(ear==null)ear=load("listen.onnx");
        StringBuilder words=new StringBuilder();
        for(int pos=0;pos<data.length;){
            check();
            int end=Math.min(pos+16000*11,data.length);
            if(end<data.length){
                double low=1e9;int best=end;
                for(int p=end-16000*3;p<end-1600;p+=480){
                    double v=Wake.rms(data,p,1600);if(v<low){low=v;best=p+800;}
                }end=best;
            }
            int count=end-pos;
            if(count<3200)break;
            float[] x=new float[count];double mean=0,energy=0;
            for(int i=0;i<count;i++){double v=data[pos+i]/32768.;mean+=v;energy+=v*v;}
            mean/=count;double scale=1/Math.sqrt(energy/count-mean*mean+1.e-7);
            for(int i=0;i<count;i++)x[i]=(float)((data[pos+i]/32768.-mean)*scale);
            try(OnnxTensor input=OnnxTensor.createTensor(env,FloatBuffer.wrap(x),new long[]{1,count});
                OrtSession.Result result=infer(ear,Collections.singletonMap("input_values",input))){
                float[][] logits=((float[][][])result.get(0).getValue())[0];
                if(words.length()>0)words.append(' ');
                words.append(decoder.decode(logits));
            }
            pos=end;
        }
        check();return words.toString().replaceAll(" +"," ").trim();
    }
    synchronized short[] render(String text,String style,int percent)throws Exception{
        check();clearEar();
        String file=style.equals("warm")?"warm.onnx":"clear.onnx";
        if(voice==null||!loaded.equals(file)){clearVoice();voice=load(file);loaded=file;}
        long[] raw=new long[text.length()*2+9];int len=1;
        for(int i=0;i<text.length();i++){
            int token=VOCAB.indexOf(text.charAt(i)=='ژ'?'ج':text.charAt(i));
            if(token>=0){raw[len++]=token;raw[len++]=0;}
        }
        if(len==1)return new short[0];
        while(len<7){raw[len++]=40;raw[len++]=0;}
        check();
        try(OnnxTensor ids=OnnxTensor.createTensor(env,LongBuffer.wrap(raw,0,len),new long[]{1,len});
            OnnxTensor speed=OnnxTensor.createTensor(env,new float[]{Math.max(.78f,Math.min(1.25f,percent*.01f))});
            OnnxTensor variance=OnnxTensor.createTensor(env,new float[]{.31f});
            OnnxTensor noise=OnnxTensor.createTensor(env,new float[]{.54f})){
            Map<String,OnnxTensor> map=new HashMap<>();
            map.put("ids",ids);map.put("speed",speed);map.put("variance",variance);map.put("noise",noise);
            try(OrtSession.Result result=infer(voice,map)){
                float[] pcm=((float[][])result.get(0).getValue())[0];
                check();return master(pcm);
            }
        }
    }
    static short[] master(float[] pcm){
        int start=0,end=pcm.length;
        float peak=.02f;
        for(float f:pcm)peak=Math.max(peak,Math.abs(f));
        while(start<end&&Math.abs(pcm[start])<peak*.025)start++;
        while(start<end&&Math.abs(pcm[end-1])<peak*.025)end--;
        start=Math.max(0,start-960);end=Math.min(pcm.length,end+1600);
        short[] data=new short[end-start];int out=0,quiet=0;
        double gain=Math.min(6,.88/peak);
        for(int i=start;i<end;i++){
            if(Math.abs(pcm[i])<peak*.013)quiet++;else quiet=0;
            if(quiet>3400)continue;
            double fade=Math.min(1.,Math.min(i-start,end-i)/180.);
            data[out++]=(short)(Math.max(-1,Math.min(1,pcm[i]*gain*fade))*32766);
        }
        return Arrays.copyOf(data,out);
    }
}
