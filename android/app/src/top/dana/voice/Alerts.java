package top.dana.voice;
import android.app.*;
import android.content.*;
import android.media.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.util.AtomicFile;
import org.json.*;
import java.io.*;
import java.time.ZoneId;
import java.util.*;
import java.util.concurrent.*;
import static java.nio.charset.StandardCharsets.UTF_8;
import static top.dana.voice.J.*;

public final class Alerts extends BroadcastReceiver {
    static final ExecutorService queue=Executors.newSingleThreadExecutor();
    static Planner plan;
    static synchronized Planner get(Context ctx){
        if(plan==null)plan=new Planner(new AndroidDevice(ctx.getApplicationContext()));
        return plan;
    }
    static AndroidDevice device(Context c){return (AndroidDevice)get(c).d;}
    static void refresh(Context ctx){
        Engine e=Engine.app;
        if(e!=null)e.send(o("type","alarms"));
    }
    static void recover(Context ctx){
        Context app=ctx.getApplicationContext();
        queue.execute(()->{
            try{get(app).recover();}catch(Exception ex){device(app).record("storage");}
            refresh(app);
        });
    }
    public void onReceive(Context context,Intent intent){
        Context ctx=context.getApplicationContext();
        String action=intent.getAction();
        String token=intent.getData()==null?"":intent.getData().getLastPathSegment();
        PendingResult job=goAsync();
        queue.execute(()->{
            try{
                Planner p=get(ctx);
                if("fire".equals(action))p.fire(token);
                else if("later".equals(action)||"stop".equals(action)){
                    if(!p.silence(token,"later".equals(action))&&"later".equals(action))device(ctx).problem();
                }else if("dismiss".equals(action))p.silence(token,false);
                else p.recover();
            }catch(Exception ex){device(ctx).record("schedule");}
            finally{refresh(ctx);job.finish();}
        });
    }
    static final class AndroidDevice implements Planner.Device {
        final Context c;
        final AlarmManager am;
        final NotificationManager nm;
        final AudioManager audio;
        final SharedPreferences prefs;
        final AtomicFile path;
        static final String KEY="EgoRemindersV2";
        AndroidDevice(Context app){
            c=app;am=c.getSystemService(AlarmManager.class);nm=c.getSystemService(NotificationManager.class);
            audio=c.getSystemService(AudioManager.class);prefs=c.getSharedPreferences("dana",0);
            path=new AtomicFile(new File(c.getNoBackupFilesDir(),"reminders2"));
        }
        public long wall(){return System.currentTimeMillis();}
        public long elapsed(){return SystemClock.elapsedRealtime();}
        public int boot(){return Settings.Global.getInt(c.getContentResolver(),Settings.Global.BOOT_COUNT,-1);}
        public ZoneId systemZone(){return ZoneId.systemDefault();}
        public JSONArray load()throws Exception{
            if(!path.getBaseFile().exists()&&!new File(path.getBaseFile()+".bak").exists())return new JSONArray();
            return new JSONArray(new String(Vault.unseal(KEY,path.readFully()),UTF_8));
        }
        public boolean store(JSONArray rows){
            FileOutputStream out=null;
            try{
                byte[] sealed=Vault.seal(KEY,rows.toString().getBytes(UTF_8));
                out=path.startWrite();out.write(sealed);path.finishWrite(out);out=null;
                return Arrays.equals(path.readFully(),sealed);
            }catch(Exception ex){if(out!=null)path.failWrite(out);record("storage");return false;}
        }
        String lang(){return read(prefs.getString("v4","{}")).optString("lang","zh");}
        String tone(){return "warm".equals(str(read(prefs.getString("v4","{}")),"tone"))?"warm":"clear";}
        String label(int k){
            String[] zh={"计时结束","牛奶计时结束","闹钟","吃药提醒"};
            String[] ug={"ۋاقىت توشتى","سۈتنىڭ ۋاقتى توشتى","قوپۇش ۋاقتى بولدى","دورا ئىچىش ۋاقتى بولدى"};
            String[] en={"Timer finished","Milk timer finished","Alarm","Medicine reminder"};
            return choose(lang(),zh[k],ug[k],en[k]);
        }
        String channel(int k){
            String key=tone()+"_alarm"+k;
            String id="family2_"+key;
            if(nm.getNotificationChannel(id)==null){
                NotificationChannel ch=new NotificationChannel(id,label(k)+" · "+tone(),NotificationManager.IMPORTANCE_HIGH);
                ch.enableVibration(true);
                ch.setSound(Uri.parse("android.resource://"+c.getPackageName()+"/raw/"+key),
                    new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
                ch.setLockscreenVisibility(Notification.VISIBILITY_PRIVATE);
                nm.createNotificationChannel(ch);
            }
            return id;
        }
        boolean exact(){return Build.VERSION.SDK_INT<31||am.canScheduleExactAlarms();}
        boolean sound(int k){
            NotificationChannel n=nm.getNotificationChannel(channel(k));
            return n!=null&&n.getImportance()>=NotificationManager.IMPORTANCE_DEFAULT&&n.getSound()!=null;
        }
        public boolean available(){return exact()&&nm.areNotificationsEnabled()&&audio.getStreamVolume(AudioManager.STREAM_ALARM)>0;}
        PendingIntent intent(String op,String token){
            Intent i=new Intent(c,Alerts.class).setAction(op).setData(Uri.parse("ego://alarm/"+token));
            return PendingIntent.getBroadcast(c,0,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        }
        public void schedule(JSONObject r){
            if(!exact()||!sound(r.optInt("kind")))throw new IllegalStateException();
            boolean duration=Planner.timer(r);
            long when=r.optLong(duration?"end":"due");
            am.setExactAndAllowWhileIdle(duration?AlarmManager.ELAPSED_REALTIME_WAKEUP:AlarmManager.RTC_WAKEUP,
                    when,intent("fire",str(r,"token")));
        }
        public void revoke(String token){am.cancel(intent("fire",token));}
        public void dismiss(String token){nm.cancel(token,201);}
        PendingIntent open(){
            return PendingIntent.getActivity(c,68,new Intent(c,Main.class).setAction("showAlarm")
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        }
        Notification.Action action(String text,String op,String token){
            return new Notification.Action.Builder((android.graphics.drawable.Icon)null,text,intent(op,token)).build();
        }
        public void ring(JSONObject row){
            int k=row.optInt("kind");String token=str(row,"token");
            Engine current=Engine.app;
            if(current!=null)current.family.reset();
            if(!available()||!sound(k)){missed(row);return;}
            String l=lang();
            Notification n=new Notification.Builder(c,channel(k)).setSmallIcon(R.drawable.status)
                .setCategory(Notification.CATEGORY_ALARM).setContentTitle(label(k))
                .setContentText(choose(l,"点此打开 EGO","ئېگونى ئېچىڭ","Open EGO"))
                .setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(open())
                .setDeleteIntent(intent("dismiss",token)).setTimeoutAfter(90000)
                .addAction(action(choose(l,"停止本次","توختىتىش","Stop"),"stop",token))
                .addAction(action(choose(l,"5 分钟后","5 مىنۇتتىن كېيىن","In 5 min"),"later",token)).build();
            n.flags|=Notification.FLAG_INSISTENT;
            try{nm.notify(token,201,n);}catch(RuntimeException e){missed(row);}
        }
        void record(String reason){prefs.edit().putString("alertIssue",reason).putLong("issueAt",wall()).apply();}
        void problem(){
            record("snooze");
            note(choose(lang(),"稍后提醒未安排成功","كېيىن ئەسكەرتىش تەڭشەلمىدى","Snooze failed"));
        }
        public void missed(JSONObject r){
            long time=r.optLong("due");record("missed");prefs.edit().putLong("missedAt",time).apply();
            note(choose(lang(),"错过提醒","ئۆتكۈزۈۋەتكەن ئەسكەرتىش","Missed alert")+" · "+android.text.format.DateFormat.format("MM-dd HH:mm",time));
        }
        void note(String text){
            if(!nm.areNotificationsEnabled())return;
            String id="reminder_status";
            nm.createNotificationChannel(new NotificationChannel(id,"EGO",NotificationManager.IMPORTANCE_LOW));
            nm.notify(202,new Notification.Builder(c,id).setSmallIcon(R.drawable.status).setContentTitle(text)
              .setContentIntent(open()).setAutoCancel(true).build());
        }
    }
}
