package top.dana.voice;
import android.app.KeyguardManager;
import android.content.*;
import android.content.pm.PackageManager;
import android.media.AudioManager;
import android.net.Uri;
import android.os.*;
import android.telephony.*;
import android.util.Base64;
import org.json.*;
import java.util.concurrent.*;
import static top.dana.voice.J.*;
import static java.nio.charset.StandardCharsets.UTF_8;

/** No contacts permission, no global number lookup. Only the family editor writes the list. */
final class Household implements Family.Phone {
    final Engine e;
    final SharedPreferences prefs;
    static final String ALIAS="EgoHouseholdV2";
    Household(Engine engine){e=engine;prefs=e.vault.p;}
    public JSONArray contacts()throws Exception{
        String sealed=prefs.getString("family2","");
        if(sealed.isEmpty())return new JSONArray();
        return new JSONArray(new String(Vault.unseal(ALIAS,Base64.decode(sealed,Base64.NO_WRAP)),UTF_8));
    }
    synchronized boolean edit(String id,String names,String number,boolean remove)throws Exception{
        e.family.reset();
        JSONArray copy=new JSONArray(),old=contacts();
        String clean=names.trim().replaceAll("[，،/]",",").replaceAll("\\s*,\\s*",",");
        number=number.replaceAll("[ -]","");
        if(!remove&&(!Family.allowed(number)||!clean.matches("[\\p{L}\\p{M} ]{1,32}(,[\\p{L}\\p{M} ]{1,32}){0,8}")))return false;
        for(int i=0;i<old.length();i++){
            JSONObject person=old.getJSONObject(i);
            if(id.equals(str(person,"id")))continue;
            if(!remove&&Family.name(person).equals(clean.split(",")[0]))return false;
            copy.put(person);
        }
        if(!remove)copy.put(o("id",id.isEmpty()?J.id():id,"names",clean,"number",number));
        if(copy.length()>40)return false;
        String data=Base64.encodeToString(Vault.seal(ALIAS,copy.toString().getBytes(UTF_8)),Base64.NO_WRAP);
        return prefs.edit().putString("family2",data).commit();
    }
    public String zone(){return prefs.getString("homeZone","");}
    private volatile long checkedAt=-500;
    private volatile boolean calling;
    boolean inCall(){
        long now=SystemClock.elapsedRealtime();
        if(now-checkedAt<250)return calling;
        calling=phoneBusy();checkedAt=now;return calling;
    }
    private boolean phoneBusy(){
        int mode=e.ctx.getSystemService(AudioManager.class).getMode();
        return mode==AudioManager.MODE_IN_CALL||mode==AudioManager.MODE_IN_COMMUNICATION||mode==AudioManager.MODE_RINGTONE;
    }
    public boolean unlocked(){
        return e.visible&&!phoneBusy()&&!e.ctx.getSystemService(KeyguardManager.class).isKeyguardLocked()
            &&e.ctx.getSystemService(PowerManager.class).isInteractive();
    }
    public int dial(JSONObject c,long deadline,boolean voice)throws Exception{
        String number=str(c,"number");
        if(!Family.allowed(number)||!unlocked()||e.cancel)return Family.NO;
        int page=e.family.page;
        FutureTask<Integer> task=new FutureTask<>(()->{
            Main a=e.ui.get();
            if(a==null||!a.hasWindowFocus()||!unlocked()||page!=e.family.page||e.cancel||
              SystemClock.elapsedRealtime()>deadline||!e.busy)return Family.NO;
            if(prefs.getBoolean("practice",false))return Family.DEMO;
            boolean direct=voice&&!e.byTouch&&prefs.getBoolean("directCall",false)&&
              a.checkSelfPermission(android.Manifest.permission.CALL_PHONE)==PackageManager.PERMISSION_GRANTED;
            if(direct){
                try{
                    TelephonyManager phone=a.getSystemService(TelephonyManager.class);
                    if(phone==null||!phone.isVoiceCapable()||phone.getPhoneCount()!=1||PhoneNumberUtils.isEmergencyNumber(number))
                        direct=false;
                }catch(RuntimeException ignored){direct=false;}
            }
            Uri tel=Uri.fromParts("tel",number,null);
            try{
                a.startActivity(new Intent(direct?Intent.ACTION_CALL:Intent.ACTION_DIAL,tel));
                return direct?Family.CALL:Family.PAD;
            }catch(RuntimeException error){return Family.NO;}
        });
        e.handler.post(task);
        try{return task.get(3500,TimeUnit.MILLISECONDS);}
        catch(TimeoutException ex){return Family.NO;}
        finally{task.cancel(false);}
    }
}
