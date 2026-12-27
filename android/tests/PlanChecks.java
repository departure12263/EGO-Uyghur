package top.dana.voice;
import org.json.*;
import java.time.*;
import java.util.*;
import static top.dana.voice.J.*;

public final class PlanChecks {
    static int count;
    static void ok(boolean result,String label){if(!result)throw new AssertionError(label);count++;}
    static final class Fake implements Planner.Device{
        long now=OffsetDateTime.parse("2026-12-27T23:58:00+08:00").toInstant().toEpochMilli();
        long mono=1234500;
        int boot=1;
        ZoneId system=ZoneId.of("Asia/Shanghai");
        String data="[]";
        boolean enabled=true,full,error;
        int fired,missed;
        Set<String> live=new HashSet<>(),ringing=new HashSet<>();
        public long wall(){return now;}
        public long elapsed(){return mono;}
        public int boot(){return boot;}
        public ZoneId systemZone(){return system;}
        public JSONArray load()throws Exception{return new JSONArray(data);}
        public boolean store(JSONArray r){if(full)return false;data=r.toString();return true;}
        public boolean available(){return enabled;}
        public void schedule(JSONObject r)throws Exception{
            if(error||!enabled)throw new Exception();
            live.add(str(r,"token"));
        }
        public void revoke(String token){live.remove(token);}
        public void dismiss(String token){ringing.remove(token);}
        public void ring(JSONObject r){fired++;ringing.add(str(r,"token"));}
        public void missed(JSONObject r){missed++;}
        void pass(long seconds){now+=seconds*1000;mono+=seconds*1000;}
        void reboot(){boot++;mono=3000;live.clear();}
        void fire(Planner plan,JSONObject row)throws Exception{
            String token=str(row,"token");live.remove(token);plan.fire(token);
        }
    }
    public static void main(String[] args)throws Exception{
        Fake d=new Fake();Planner p=new Planner(d);
        JSONObject milk=p.after(1,300);
        ok(p.replace(null,milk),"save timer");
        ok(!p.replace(null,p.after(1,300))&&p.all().size()==1,"rapid duplicate");
        d.pass(45);d.now+=3600000;
        p.recover();ok(p.left(p.all().get(0))==255,"elapsed after manual time change");
        d.pass(32);d.reboot();p=new Planner(d);p.recover();p.recover();
        ok(p.left(p.all().get(0))==223&&d.live.size()==1,"reboot by wall and de-dup");
        ok(p.extend(p.all().get(0),77),"extend");ok(d.live.size()==1,"old token retired");
        d.fire(p,milk);ok(d.fired==0,"ghost ignored");
        JSONObject extended=p.all().get(0);
        ok(p.left(extended)==300,"new duration");
        d.full=true;ok(!p.replace(extended,p.after(0,600))&&d.live.contains(str(extended,"token"))&&d.live.size()==1,"disk failure rollback");d.full=false;
        d.error=true;ok(!p.replace(null,p.after(0,120))&&p.all().size()==1,"schedule failure");d.error=false;
        d.enabled=false;ok(!p.replace(null,p.after(0,120)),"denied");
        p.recover();ok(p.all().get(0).optBoolean("blocked"),"disabled status");
        d.enabled=true;p.recover();ok(!p.all().get(0).optBoolean("blocked")&&d.live.size()==1,"permission restored");
        d.pass(300);d.fire(p,extended);d.fire(p,extended);
        ok(d.fired==1&&p.all().size()==1,"single ring");
        String firing=str(p.all().get(0),"token");ok(p.silence(firing,true),"snooze");
        ok(!p.silence(firing,true)&&p.all().size()==1&&d.ringing.isEmpty(),"repeat snooze ignored");
        d.pass(301);d.fire(p,p.all().get(0));ok(d.fired==2,"snoozed ring");
        ok(p.silence(str(p.all().get(0),"token"),false)&&d.live.isEmpty()&&p.all().isEmpty(),"stop once");
        d=new Fake();p=new Planner(d);
        JSONObject daily=p.clock("phone",0,true,false),once=p.clock("Asia/Shanghai",0,false,true);
        ok(p.left(daily)==120&&p.left(once)==120,"midnight");
        ok(p.replace(null,daily)&&p.replace(null,once)&&d.live.size()==2,"same second");
        ok(!p.replace(null,p.clock("phone",0,true,false)),"duplicate daily");
        d.pass(120);d.fire(p,daily);d.fire(p,once);
        ok(d.fired==2&&p.all().size()==3&&d.live.size()==1,"two rings and tomorrow");
        for(String k:new ArrayList<>(d.ringing))ok(p.silence(k,false),"dismiss");
        ok(p.all().size()==1&&Planner.daily(p.all().get(0))&&p.left(p.all().get(0))==86400,"next day");
        d.system=ZoneId.of("Asia/Urumqi");p.recover();ok(p.left(p.all().get(0))==93600,"phone zone change");
        d.pass(3*86400);d.reboot();p.recover();p.recover();
        ok(d.missed==1&&d.fired==2&&p.all().size()==1&&d.live.size()==1,"missed tasks not replayed");
        ok(p.replace(p.all().get(0),null)&&p.all().isEmpty()&&d.live.isEmpty(),"permanent cancel");
        ok(p.replace(null,p.after(0,600)),"one shot");d.pass(810);d.reboot();p.recover();
        ok(d.missed==2&&p.all().size()==0&&d.live.size()==0,"missed one shot");
        ok(p.replace(null,p.after(0,50))&&p.replace(null,p.after(1,55)),"reboot fixture");
        d.pass(60);d.reboot();p.recover();
        ok(d.missed==4&&p.all().isEmpty()&&d.live.isEmpty(),"no missed timer burst on boot");
        d=new Fake();p=new Planner(d);
        daily=p.clock("phone",0,true,false);ok(p.replace(null,daily),"group setup");
        d.pass(120);d.fire(p,daily);
        ok(p.silence(str(p.all().get(0),"token"),true),"daily snooze");
        ok(p.all().size()==2&&d.live.size()==2,"snooze and next day");
        ok(p.replace(p.all().get(1),null)&&p.all().isEmpty()&&d.live.isEmpty(),"no ghost snooze after permanent cancellation");
        System.out.println("Planner OK: "+count);
    }
}
