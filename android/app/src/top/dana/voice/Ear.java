package top.dana.voice;
import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.os.*;
import static top.dana.voice.J.*;

public final class Ear extends Service {
    static final String HALT="halt",RETURN="return";
    PowerManager.WakeLock lock;
    Engine engine;
    // The phone can take audio focus while synthesis or a slow request is in progress.
    // Never resume an interrupted confirmation after a call.
    final Handler main=new Handler(Looper.getMainLooper());
    final Runnable phoneWatch=new Runnable(){
        public void run(){
            if(!engine.micLive)return;
            if(engine.house.inCall()){engine.stop();return;}
            main.postDelayed(this,350);
        }
    };
    public IBinder onBind(Intent i){return null;}
    public void onCreate(){super.onCreate();engine=Engine.get(this);}
    public int onStartCommand(Intent in,int flag,int id){
        if(in==null||HALT.equals(in.getAction())){engine.stop();stopSelf();return START_NOT_STICKY;}
        if(engine.busy||!engine.micStarting){if(!engine.micLive)stopSelf();return START_NOT_STICKY;}
        try{
            String lang=engine.lang();
            NotificationManager nm=getSystemService(NotificationManager.class);
            nm.createNotificationChannel(new NotificationChannel("voice4",choose(lang,"语音助手","ئاۋازلىق ياردەمچى","Voice assistant"),NotificationManager.IMPORTANCE_LOW));
            PendingIntent stop=PendingIntent.getService(this,2,new Intent(this,Ear.class).setAction(HALT),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
            PendingIntent open=PendingIntent.getActivity(this,1,new Intent(this,Main.class).setAction(RETURN).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
            Notification n=new Notification.Builder(this,"voice4").setContentIntent(open).setOngoing(true)
                .setSmallIcon(R.drawable.status).setContentTitle("EGO · "+choose(lang,"语音模式","ئاۋازلىق ھالەت","Voice mode"))
                .setContentText(choose(lang,"麦克风服务已开启 · 点击返回","مىكروفون ئېچىلدى","Microphone service active · Tap to return"))
                .setCategory(Notification.CATEGORY_SERVICE)
                .addAction(new Notification.Action.Builder((android.graphics.drawable.Icon)null,choose(lang,"停止","توختىتىش","Stop"),stop).build()).build();
            if(Build.VERSION.SDK_INT>=30)startForeground(48,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);else startForeground(48,n);
            lock=getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"EGO:voice");
            lock.acquire();
            engine.runVoice(this,in.getAction());main.post(phoneWatch);
        }catch(Exception e){engine.micStarting=false;engine.notice("micError");stopSelf();}
        return START_NOT_STICKY;
    }
    void end(){main.removeCallbacks(phoneWatch);if(lock!=null&&lock.isHeld())lock.release();stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();}
    public void onTaskRemoved(Intent root){engine.stop();engine.freshAfterRemoval();end();}
    public void onDestroy(){main.removeCallbacks(phoneWatch);if(lock!=null&&lock.isHeld())lock.release();if(engine.micLive)engine.stop();super.onDestroy();}
}
