package top.dana.voice;

import org.json.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import static top.dana.voice.J.*;

/** Single writer for local schedules. Clock and platform side effects are replaceable in tests. */
final class Planner {
    static final int TIMER=0,MILK=1,ALARM=2,DAILY=3;
    interface Device {
        long wall();
        long elapsed();
        int boot();
        ZoneId systemZone();
        JSONArray load() throws Exception;
        boolean store(JSONArray tasks);
        boolean available();
        void schedule(JSONObject task) throws Exception;
        void revoke(String token);
        void dismiss(String token);
        void ring(JSONObject row);
        void missed(JSONObject row);
    }
    final Device d;
    Planner(Device device){d=device;}
    ZoneId zone(String zone){return zone.isEmpty()||zone.equals("phone")?d.systemZone():ZoneId.of(zone);}
    ZonedDateTime now(String zone){return Instant.ofEpochMilli(d.wall()).atZone(zone(zone));}
    static long at(LocalDate day, int minute, ZoneId zone){
        return day.atTime(LocalTime.of(minute/60,minute%60)).atZone(zone).toInstant().toEpochMilli();
    }
    long next(String zone,int minute){
        LocalDate date=now(zone).toLocalDate();
        long time=at(date,minute,zone(zone));
        return time>d.wall()?time:at(date.plusDays(1),minute,zone(zone));
    }
    String stamp(long due,String zone){
        return DateTimeFormatter.ofPattern("MM-dd HH:mm",Locale.ROOT).format(Instant.ofEpochMilli(due).atZone(zone(zone)));
    }
    static boolean timer(JSONObject row){return row.has("end");}
    static boolean ringing(JSONObject row){return row.optBoolean("ring");}
    static boolean daily(JSONObject row){return row.optInt("kind")==DAILY&&!timer(row)&&!ringing(row);}
    long due(JSONObject row){
        if(timer(row)&&row.optInt("boot")==d.boot())return d.wall()+row.optLong("end")-d.elapsed();
        return row.optLong("due");
    }
    long left(JSONObject row){return Math.max(0,(due(row)-d.wall()+999)/1000);}
    static JSONObject base(int kind){
        return o("id",id(),"token",id(),"kind",kind);
    }
    JSONObject after(int kind,long seconds){
        if(seconds<1||seconds>7*86400L)throw new IllegalArgumentException();
        return interval(base(kind),seconds*1000);
    }
    JSONObject interval(JSONObject row,long ms){
        put(row,"start",d.wall());put(row,"duration",ms);put(row,"end",d.elapsed()+ms);
        put(row,"boot",d.boot());put(row,"due",d.wall()+ms);return row;
    }
    JSONObject clock(String zone,int minute,boolean daily,boolean tomorrow){
        if(minute<0||minute>=1440||zone.isEmpty())throw new IllegalArgumentException();
        JSONObject row=base(daily?DAILY:ALARM);
        put(row,"boot",d.boot());put(row,"zone",zone);put(row,"scheduledZone",zone(zone).getId());put(row,"minute",minute);
        LocalDate date=now(zone).toLocalDate().plusDays(tomorrow?1:0);
        put(row,"day",date.toString());
        put(row,"due",daily?next(zone,minute):at(date,minute,zone(zone)));
        return row;
    }
    synchronized List<JSONObject> all() throws Exception {
        JSONArray saved=d.load();List<JSONObject> out=new ArrayList<>();
        for(int i=0;i<saved.length();i++)out.add(saved.getJSONObject(i));
        out.sort(Comparator.comparingLong(this::due));return out;
    }
    // Set the replacement first, then commit, then retire the previous token.
    // Old and failed intents do not match anything in the committed list.
    synchronized boolean replace(JSONObject previous,JSONObject fresh)throws Exception{
        List<JSONObject> rows=all();
        if(previous!=null&&!rows.removeIf(r->str(previous,"token").equals(str(r,"token"))))return false;
        List<JSONObject> retire=new ArrayList<>();
        if(previous!=null&&fresh==null&&daily(previous)){
            for(JSONObject row:rows)if(str(previous,"id").equals(str(row,"series")))retire.add(row);
            rows.removeAll(retire);
        }
        if(fresh!=null){
            for(JSONObject other:rows){
                if(ringing(other)||other.optInt("kind")!=fresh.optInt("kind"))continue;
                if(!timer(other)&&!timer(fresh)&&other.optLong("due")==fresh.optLong("due"))return false;
                if(previous==null&&timer(other)&&timer(fresh)&&other.optLong("duration")==fresh.optLong("duration")&&
                   Math.abs(other.optLong("end")-fresh.optLong("end"))<1800)return false;
            }
            if(rows.size()>=80||!d.available()||due(fresh)<=d.wall())return false;
            try{d.schedule(fresh);}catch(Exception failure){return false;}
            rows.add(fresh);
        }
        if(!d.store(new JSONArray(rows))){
            if(fresh!=null)d.revoke(str(fresh,"token"));return false;
        }
        if(previous!=null)retire.add(previous);
        for(JSONObject row:retire){
            if(ringing(row))d.dismiss(str(row,"token"));
            else d.revoke(str(row,"token"));
        }
        return true;
    }
    synchronized boolean extend(JSONObject row,long seconds)throws Exception{
        if(ringing(row)||!timer(row)||seconds<=0||left(row)==0||left(row)+seconds>604800)return false;
        JSONObject copy=read(row.toString());
        put(copy,"token",id());interval(copy,due(row)-d.wall()+1000*seconds);
        return replace(row,copy);
    }
    synchronized boolean silence(String token,boolean later)throws Exception{
        for(JSONObject r:all())if(ringing(r)&&str(r,"token").equals(token)){
            if(!later)return replace(r,null);
            JSONObject snooze=after(r.optInt("kind"),300);
            if(r.has("series"))put(snooze,"series",str(r,"series"));
            return replace(r,snooze);
        }
        return false;
    }
    synchronized void fire(String token)throws Exception{
        List<JSONObject> rows=all();
        for(JSONObject row:new ArrayList<>(rows)){
            if(!str(row,"token").equals(token)||ringing(row))continue;
            if(due(row)>d.wall()){d.schedule(row);return;}
            rows.remove(row);
            boolean late=d.wall()-due(row)>120000;
            JSONObject alarm=base(row.optInt("kind"));
            put(alarm,"due",due(row));put(alarm,"boot",d.boot());put(alarm,"ring",true);put(alarm,"since",d.wall());
            if(daily(row)||row.has("series"))put(alarm,"series",daily(row)?str(row,"id"):str(row,"series"));
            if(!late)rows.add(alarm);
            if(daily(row)){
                put(row,"token",id());put(row,"due",next(str(row,"zone"),row.optInt("minute")));
                try{d.schedule(row);row.remove("blocked");}catch(Exception error){put(row,"blocked",true);}
                rows.add(row);
            }
            if(!d.store(new JSONArray(rows))){
                if(daily(row))d.revoke(str(row,"token"));
                d.missed(alarm);return;
            }
            if(late)d.missed(alarm);else d.ring(alarm);
            return;
        }
    }
    // Reconcile on resume, boot/unlock, upgrade, clock changes and exact alarm grants.
    synchronized void recover()throws Exception{
        List<JSONObject> out=new ArrayList<>(),missed=new ArrayList<>();
        for(JSONObject row:all()){
            if(ringing(row)){
                long age=d.wall()-row.optLong("since");
                if(age>=0&&age<90000&&row.optInt("boot")==d.boot())out.add(row);else d.dismiss(str(row,"token"));
                continue;
            }
            boolean rebooted=row.optInt("boot")!=d.boot();
            String zone=str(row,"zone");int minute=row.optInt("minute");
            if(timer(row)){
                long remaining=due(row)-d.wall();
                if(row.optInt("boot")!=d.boot())interval(row,remaining);
                put(row,"due",d.wall()+remaining);
            }else{
                LocalDate date=daily(row)?Instant.ofEpochMilli(row.optLong("due")).atZone(ZoneId.of(row.optString("scheduledZone",zone(zone).getId()))).toLocalDate():LocalDate.parse(str(row,"day"));
                put(row,"due",at(date,minute,zone(zone)));
                put(row,"scheduledZone",zone(zone).getId());
            }
            if(due(row)<=d.wall()){
                // A just-due intent could already be queued. Do not race it on resume.
                if(!rebooted&&d.wall()-due(row)<30000 && d.available() && !row.optBoolean("blocked")){
                    try{d.schedule(row);out.add(row);continue;}catch(Exception ignored){}
                }
                missed.add(read(row.toString()));
                if(!daily(row))continue;
                put(row,"due",next(zone,minute));
            }
            put(row,"boot",d.boot());
            try{d.schedule(row);if(!d.available())put(row,"blocked",true);else row.remove("blocked");}
            catch(Exception err){put(row,"blocked",true);d.revoke(str(row,"token"));}
            out.add(row);
        }
        if(d.store(new JSONArray(out)))for(JSONObject row:missed)d.missed(row);
    }
}
