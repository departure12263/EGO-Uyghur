package top.dana.voice;
import android.content.Context;
import android.speech.tts.*;
import java.util.Locale;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

final class SystemRead {
    static void play(Context ctx,String body,int speed)throws Exception{
        play(ctx,body,speed,false);
    }
    static void playOffline(Context ctx,String body,int speed)throws Exception{
        play(ctx,body,speed,true);
    }
    private static boolean offlineVoice(TextToSpeech synth,Locale locale){
        java.util.Set<Voice> voices=synth.getVoices();
        if(voices==null)return false;
        Voice match=null;
        for(Voice voice:voices){
            if(voice==null||voice.isNetworkConnectionRequired()||!voice.getLocale().getLanguage().equals(locale.getLanguage()))continue;
            if(voice.getFeatures()!=null&&voice.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED))continue;
            if(match==null||locale.equals(voice.getLocale()))match=voice;
            if(locale.equals(voice.getLocale()))break;
        }
        if(match==null||synth.setVoice(match)!=TextToSpeech.SUCCESS)return false;
        Voice actual=synth.getVoice();
        return actual!=null&&!actual.isNetworkConnectionRequired()&&actual.getName().equals(match.getName());
    }
    private static void play(Context ctx,String body,int speed,boolean offline)throws Exception{
        CountDownLatch ready=new CountDownLatch(1);AtomicBoolean ok=new AtomicBoolean(false);
        TextToSpeech synth=new TextToSpeech(ctx,result->{ok.set(result==TextToSpeech.SUCCESS);ready.countDown();});
        try{
            if(!ready.await(9,TimeUnit.SECONDS)||!ok.get())throw new Deep.Fail("noTts");
            Locale locale=body.matches("(?s).*\\p{IsHan}.*")?Locale.SIMPLIFIED_CHINESE:Locale.US;
            if(offline?!offlineVoice(synth,locale):synth.setLanguage(locale)<0)throw new Deep.Fail("noTts");
            synth.setSpeechRate(speed*.01f);
            for(int pos=0;pos<body.length();pos+=2500){
                CountDownLatch end=new CountDownLatch(1);
                synth.setOnUtteranceProgressListener(new UtteranceProgressListener(){
                    public void onStart(String id){}
                    public void onDone(String id){end.countDown();}
                    public void onError(String id){ok.set(false);end.countDown();}
                });
                if(synth.speak(body.substring(pos,Math.min(body.length(),pos+2500)),TextToSpeech.QUEUE_FLUSH,null,"EGO"+pos)!=TextToSpeech.SUCCESS||
                  !end.await(300,TimeUnit.SECONDS)||!ok.get())throw new Deep.Fail("noTts");
            }
        }finally{synth.stop();synth.shutdown();}
    }
}
