package top.dana.voice;

import android.content.Context;
import org.json.JSONObject;
import static top.dana.voice.J.*;
import static top.dana.voice.PlanChecks.ok;

public class LayoutChecks {
    public static void main(String[] args)throws Exception{
        for(int prior=0;prior<3;prior++){
            Context ctx=new Context();
            if(prior!=0){
                JSONObject seed=o("lang","ug","theme","dark","font",24,"history",true);
                if(prior==2){put(seed,"familyV2",true);put(seed,"follow",false);}
                ctx.getSharedPreferences("dana",0).edit().putString("v4",seed.toString()).apply();
            }
            Vault vault=new Vault(ctx);
            JSONObject cfg=vault.settings();
            ok(!cfg.optBoolean("simpleHome",true),"new and upgrade default to standard");
            ok(cfg.optBoolean("follow")== (prior!=2),"preserve explicit follow-up choice");
            if(prior!=0)ok(cfg.optInt("font")==24&&"ug".equals(str(cfg,"lang"))&&"dark".equals(str(cfg,"theme")),"migration preserves unrelated settings");
            for(boolean mode:new boolean[]{true,false,true}){
                vault.change("simpleHome",mode);
                Vault reopened=new Vault(ctx);
                ok(reopened.settings().optBoolean("simpleHome",!mode)==mode,"reopen after mode change");
                reopened.change("theme","light");
                reopened.change("lang","en");
                reopened.change("simpleHome","true");
                ok(reopened.settings().optBoolean("simpleHome",!mode)==mode,"theme, language and invalid value never reset home");
                reopened.modify("clear","","");
                ok(new Vault(ctx).settings().optBoolean("simpleHome",!mode)==mode,"erase history only");
            }
        }
        System.out.println("Layout preference migration, restart and history clear OK: "+PlanChecks.count);
    }
}
