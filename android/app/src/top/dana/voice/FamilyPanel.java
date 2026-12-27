package top.dana.voice;
import android.Manifest;
import android.app.*;
import android.app.role.RoleManager;
import android.appwidget.AppWidgetManager;
import android.content.*;
import android.graphics.*;
import android.media.AudioManager;
import android.net.Uri;
import android.os.*;
import android.provider.*;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.util.*;
import org.json.*;
import static top.dana.voice.J.*;

final class FamilyPanel extends Glass {
    final Household house;
    final Planner plan;
    final Alerts.AndroidDevice device;
    final SharedPreferences prefs;
    Dialog dialog;
    AlertDialog child;
    JSONObject draft;
    LinearLayout sheet,group;
    TextView title;
    View back;
    boolean standalone;
    LinearLayout list;
    ScrollView scroll;
    String page="home";
    FamilyPanel(Main activity){
        super(activity);house=e.house;prefs=house.prefs;plan=e.family.plan;device=Alerts.device(a);
    }
    AlertDialog.Builder box(){
        return new AlertDialog.Builder(a,dark?android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert);
    }
    void show(String initial){
        page=initial;standalone=initial.equals("homeMode");
        dialog=new Dialog(a,dark?android.R.style.Theme_Material_Dialog_NoActionBar:android.R.style.Theme_Material_Light_Dialog_NoActionBar);
        Window window=dialog.getWindow();window.addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        window.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        window.setDimAmount(dark?.45f:.26f);
        sheet=col();sheet.setLayoutDirection(dir());glass(sheet,32,true);sheet.setClipToOutline(true);
        LinearLayout header=add(sheet,row());pad(header,13,12,7);
        back=add(header,button("back","back",ink,card,44,19,()->go("home")),44,44);
        title=putView(header,text("",Math.min(unit+4,24),ink,true),0,WRAP,1);pad(title,10,5);
        if(rtl)title.setTypeface(uy,Typeface.BOLD);
        add(header,button("close","close",ink,card,44,19,this::close),44,44);
        scroll=new ScrollView(a);scroll.setVerticalScrollBarEnabled(false);
        list=col();pad(list,14,4,14);scroll.addView(list,new ScrollView.LayoutParams(-1,-2));
        add(sheet,scroll,FULL,WRAP);
        dialog.setContentView(sheet);
        dialog.setOnDismissListener(d->{if(a.familyPanel==this)a.familyPanel=null;});
        dialog.setOnKeyListener((d,k,event)->{
            if(k==KeyEvent.KEYCODE_BACK&&!standalone&&!page.equals("home")){
                if(event.getAction()==KeyEvent.ACTION_UP)go("home");return true;
            }return false;
        });
        dialog.show();refresh();
    }
    void close(){
        if(child!=null)child.dismiss();
        if(dialog!=null)dialog.dismiss();
        if(a.familyPanel==this)a.familyPanel=null;
        dialog=null;child=null;
    }
    void go(String target){page=target;refresh();scroll.scrollTo(0,0);}
    void info(String text){
        group=null;
        TextView v=add(list,text(text,Math.min(17,unit),muted,false));pad(v,9,9,13);v.setLineSpacing(d(2),1.12f);
    }
    void heading(String key){
        group=null;
        TextView v=add(list,text(t(key),Math.min(16,unit),muted,true));pad(v,10,14,7);
    }
    void row(String key,String icon,String value,Runnable action){
        String label=t(key);
        if(group==null){group=add(list,col());glass(group,22,false);group.setClipToOutline(true);}
        else{
            View rule=new View(a);rule.setBackgroundColor(dark?0x25e8efff:0x22234a7a);
            LinearLayout.LayoutParams margins=new LinearLayout.LayoutParams(-1,1);
            margins.setMarginStart(d(54));margins.setMarginEnd(d(14));group.addView(rule,margins);
        }
        LinearLayout r=add(group,row());skin(r,Color.TRANSPARENT,15,false);pad(r,12,11);r.setMinimumHeight(d(56));
        add(r,badge(icon),30,30);gap(r,11);
        LinearLayout desc=putView(r,col(),0,WRAP,1);
        add(desc,text(label,Math.min(21,Math.max(16,unit)),ink,true));
        if(!value.isEmpty()){
            gap(desc,3);add(desc,text(value,Math.min(17,unit),muted,false));
        }
        gap(r,7);
        boolean choice=page.equals("homeMode");
        if(choice){
            boolean selected=key.equals(a.simpleSelected()?"simpleMode":"standardMode");
            r.setSelected(selected);
            if(selected){
                skin(r,dark?0x342d9aff:0x1c297afa,18,false);
                ImageView mark=add(r,symbol("check",Color.WHITE,17),25,25);
                mark.setBackground(surface(0xff0869da,13,false));pad(mark,4,4);
            }else gap(r,25);
        }else if(key.equals("follow")||key.equals("practice")||key.equals("direct")){
            boolean on=value.equals(state(true));
            FrameLayout track=add(r,new FrameLayout(a),43,26);track.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            track.setBackground(surface(on?0xff17a761:0xff8a9bb4,14,false));
            View knob=new View(a);knob.setBackground(surface(Color.WHITE,11,false));
            FrameLayout.LayoutParams pos=new FrameLayout.LayoutParams(d(20),d(20),Gravity.CENTER_VERTICAL|(on?Gravity.RIGHT:Gravity.LEFT));
            pos.setMargins(d(3),0,d(3),0);track.addView(knob,pos);r.setSelected(on);
        }else add(r,symbol("arrow",muted,16),16,16);
        on(r,"",action);
    }
    void modes(){
        row("standardMode","chat",t("standardHint"),()->a.chooseLayout(false));
        gap(list,10);group=null;
        row("simpleMode","mic",t("simpleHint"),()->a.chooseLayout(true));
    }
    void row(String key,String icon,Runnable action){row(key,icon,"",action);}
    String state(boolean on){return t(on?"enable":"disable");}
    void confirm(String question,Runnable action){
        child=box().setMessage(question).setPositiveButton(t("ok"),(d,i)->action.run()).setNegativeButton(t("cancel"),null).show();frosted(child);
    }
    void start(Intent intent){
        try{a.startActivity(intent);}catch(Exception ex){toast("unsupported");}
    }
    void chooseLanguage(){
        child=box().setItems(new String[]{"简体中文","ئۇيغۇرچە","English"},(d,i)->{
            setting("lang",new String[]{"zh","ug","en"}[i]);close();a.openFamily("home");a.familyPanel.draft=draft;
        }).show();frosted(child);
    }
    void refresh(){
        if(dialog==null||!dialog.isShowing())return;
        palette();list.setLayoutDirection(dir());list.removeAllViews();
        group=null;sheet.setLayoutDirection(dir());
        dialog.getWindow().setLayout(d(Math.min(width-24,510)),WRAP);
        show(back,!standalone&&!page.equals("home"));
        title.setText(t(page.equals("home")?"familyTitle":page));
        try{
            switch(page){
                case "homeMode":modes();break;
                case "members":members();break;
                case "timeBasis":clocks();break;
                case "reminders":reminders();break;
                case "deviceCheck":diagnostics();break;
                default:overview();
            }
        }catch(Exception ex){info(t("storeError"));}
    }
    void overview(){
        row("homeMode","appearance",t(a.simpleSelected()?"simpleMode":"standardMode"),()->go("homeMode"));
        info(t("familyGuide"));heading("dailyGroup");
        row("lang","lang","中文  ·  ئۇيغۇرچە  ·  English",this::chooseLanguage);
        row("voiceCheck","sound",()->e.voiceSample(false));
        row("timeBasis","history",house.zone().isEmpty()?t("notSet"):clockName(house.zone()),()->go("timeBasis"));
        row("members","profile",()->go("members"));
        row("reminders","radio",()->go("reminders"));
        heading("entryGroup");
        row(e.busy?"stop":"startWake","mic",()->{
            close();if(e.busy)e.stop();else a.talk("wake");
        });
        info(t("wakeInfo"));
        row("follow","voice",state(e.cfg.optBoolean("follow")),()->{setting("follow",!e.cfg.optBoolean("follow"));refresh();});
        info(t("followInfo"));
        heading("moreGroup");
        row("widget","plus",()->{
            AppWidgetManager w=AppWidgetManager.getInstance(a);
            try{
                if(!w.isRequestPinAppWidgetSupported()||!w.requestPinAppWidget(new ComponentName(a,TalkWidget.class),null,null))toast("unsupported");
            }catch(Exception error){toast("unsupported");}
        });
        row("assistant","radio",this::assistant);
        row("deviceCheck","check",()->go("deviceCheck"));
        row("appInfo","settings",()->start(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+a.getPackageName()))));
        if(a.home!=null){row("advanced","chat",a::advanced);info(t("advancedHint"));}
    }
    void assistant(){
        if(Build.VERSION.SDK_INT>=29){
            try{
                RoleManager roles=a.getSystemService(RoleManager.class);
                if(roles!=null&&roles.isRoleAvailable(RoleManager.ROLE_ASSISTANT)&&!roles.isRoleHeld(RoleManager.ROLE_ASSISTANT)){
                    a.startActivityForResult(roles.createRequestRoleIntent(RoleManager.ROLE_ASSISTANT),79);return;
                }
            }catch(Exception ignored){}
        }
        start(new Intent(Settings.ACTION_VOICE_INPUT_SETTINGS));
    }
    String clockName(String id){
        return t(id.equals("phone")?"phoneClock":id.equals("Asia/Shanghai")?"bjClock":"homeClock")+" · "+plan.zone(id).getId();
    }
    void clocks(){
        info(t("chooseClock"));
        for(String id:new String[]{"phone","Asia/Shanghai","Asia/Urumqi"}){
            String example=plan.stamp(plan.d.wall(),id)+"\n"+t("nextExample")+" · "+plan.stamp(plan.next(id,480),"phone")+" ("+t("phoneClock")+")";
            row(clockName(id),id.equals(house.zone())?"check":"history",example,()->confirm(clockName(id)+"\n"+example,()->{
                e.family.reset();prefs.edit().putString("homeZone",id).apply();go("home");
            }));
        }
    }
    void members()throws Exception{
        info(t("memberHint"));
        row("addMember","plus",()->edit(null));
        JSONArray people=house.contacts();
        for(int i=0;i<people.length();i++){
            JSONObject c=people.getJSONObject(i);
            String phone=str(c,"number");
            row(str(c,"names"),"profile","•••• "+phone.substring(Math.max(0,phone.length()-4)),()->edit(c));
        }
        row("practice","train",state(prefs.getBoolean("practice",false)),()->{
            e.family.reset();prefs.edit().putBoolean("practice",!prefs.getBoolean("practice",false)).apply();refresh();
        });
        boolean direct=prefs.getBoolean("directCall",false)&&a.checkSelfPermission(Manifest.permission.CALL_PHONE)==0;
        row("direct","lock",state(direct),()->{
            e.family.reset();
            if(direct){prefs.edit().putBoolean("directCall",false).apply();refresh();return;}
            confirm(t("directInfo"),()->{
                if(a.checkSelfPermission(Manifest.permission.CALL_PHONE)!=0)a.requestPermissions(new String[]{Manifest.permission.CALL_PHONE},75);
                else{prefs.edit().putBoolean("directCall",true).apply();refresh();}
            });
        });
        info(t("directInfo"));
    }
    void edit(JSONObject entry){
        LinearLayout form=col();pad(form,20,12);
        add(form,text(t("aliases"),16,muted,false));
        EditText names=add(form,field("ئوغلىم, ئوغلۇم",140,false));names.setText(str(entry,"names"));names.setMinHeight(d(56));
        add(form,text(t("mobile"),16,muted,false));
        EditText phone=add(form,field("+86",26,true));phone.setInputType(InputType.TYPE_CLASS_PHONE);phone.setMinHeight(d(56));
        phone.setTextDirection(View.TEXT_DIRECTION_LTR);phone.setText(str(entry,"number"));
        phone.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        AlertDialog.Builder b=box().setView(form).setNegativeButton(t("cancel"),null).setPositiveButton(t("save"),null);
        if(entry!=null)b.setNeutralButton(t("removeMember"),(dialog,index)->confirm(t("removeMember")+" · "+Family.name(entry),()->{
            try{if(!house.edit(str(entry,"id"),"","",true))toast("storeError");refresh();}catch(Exception ex){toast("storeError");}
        }));
        AlertDialog editor=child=b.create();
        editor.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);editor.show();frosted(editor);
        editor.getButton(-1).setOnClickListener(v->{
            try{
                if(!house.edit(str(entry,"id"),names.getText().toString(),phone.getText().toString(),false)){names.setError(t("badMember"));return;}
                editor.dismiss();refresh();
            }catch(Exception ex){toast("storeError");}
        });
        TextView preview=add(form,center(t("voiceCheck"),17,accent,true));preview.setMinHeight(d(50));
        on(preview,t("voiceCheck"),()->{
            String label=names.getText().toString().split("[,，،/]",-1)[0].trim();
            if(Pronounce.ug(label))e.execute("play",null,()->e.nativeRead(label));else toast("onlyUg");
        });
    }
    void reminders()throws Exception{
        row("notifications","sound",state(device.nm.areNotificationsEnabled()),()->{
            if(Build.VERSION.SDK_INT>=33&&a.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=0&&
               (!prefs.getBoolean("notifyAsked",false)||a.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS))){
                prefs.edit().putBoolean("notifyAsked",true).apply();a.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},74);
            }else start(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,a.getPackageName()));
        });
        row("accurate","history",state(device.exact()),()->{
            if(Build.VERSION.SDK_INT>=31)start(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+a.getPackageName())));
            else toast("enable");
        });
        row("testTimer","play",()->confirm(t("testTimer"),()->{
            try{
                boolean ok=plan.replace(null,plan.after(0,120));toast(ok?"settingSaved":"alarmFailed");refresh();
            }catch(Exception ex){toast("alarmFailed");}
        }));
        row("clockFallback","external",()->start(new Intent(AlarmClock.ACTION_SET_TIMER).putExtra(AlarmClock.EXTRA_SKIP_UI,false)));
        List<JSONObject> rows=plan.all();
        if(rows.isEmpty())info(t("noTasks"));
        Family display=new Family(plan,house);display.lang=e.lang();
        for(JSONObject r:rows){
            row(display.describe(r),"trash",()->confirm(t(Planner.daily(r)?"cancelSeries":"cancelTask"),()->{
                try{if(!plan.replace(r,null))toast("generalError");e.refreshAlerts();}
                catch(Exception err){toast("storeError");}
            }));
        }
        info(t("alarmNote"));
    }
    void diagnostics()throws Exception{
        String model=Build.MANUFACTURER+" "+Build.MODEL;
        StringJoiner lines=new StringJoiner("\n");
        lines.add(model+" · Android "+Build.VERSION.RELEASE+" ("+Build.VERSION.SDK_INT+")");
        lines.add("EGO 2.0.0-rc2");
        lines.add(t("talk")+" · "+state(a.checkSelfPermission(Manifest.permission.RECORD_AUDIO)==0));
        lines.add(t("wake")+" · "+state(e.micLive&&e.mode.equals("wake")));
        boolean role=false;
        if(Build.VERSION.SDK_INT>=29){
            RoleManager roles=a.getSystemService(RoleManager.class);
            role=roles!=null&&roles.isRoleAvailable(RoleManager.ROLE_ASSISTANT)&&roles.isRoleHeld(RoleManager.ROLE_ASSISTANT);
        }
        lines.add(t("assistant")+" · "+state(role));
        lines.add(t("accurate")+" · "+state(device.exact()));
        lines.add(t("notifications")+" · "+state(device.nm.areNotificationsEnabled()));
        for(int i=0;i<4;i++)lines.add(device.label(i)+" · "+state(device.sound(i)));
        for(int stream:new int[]{AudioManager.STREAM_ALARM,AudioManager.STREAM_MUSIC}){
            String title=stream==AudioManager.STREAM_ALARM?t("reminders"):t("voiceCheck");
            lines.add(title+" · "+device.audio.getStreamVolume(stream)+"/"+device.audio.getStreamMaxVolume(stream));
        }
        List<JSONObject> rows=plan.all();int blocked=0;
        for(JSONObject r:rows)if(r.optBoolean("blocked"))blocked++;
        lines.add(t("reminders")+" · "+rows.size()+"  /  "+t("notSet")+" · "+blocked);
        lines.add(t("timeBasis")+" · "+(house.zone().isEmpty()?t("notSet"):clockName(house.zone())));
        lines.add(t("account")+" · "+state(e.connected));
        lines.add(t("deviceTest")+" · "+t("assistant")+" / "+t("wake"));
        long issue=prefs.getLong("issueAt",0);
        if(issue>System.currentTimeMillis()-7*86400000L)
            lines.add(prefs.getString("alertIssue","")+" · "+android.text.format.DateFormat.format("MM-dd HH:mm",issue));
        String summary=lines.toString();
        info(summary);
        if(!rows.isEmpty()){
            for(JSONObject row:rows)if(!Planner.ringing(row)){
                info(t("reminders")+" · "+plan.stamp(plan.due(row),"phone"));break;
            }
        }
        row("report","file",()->a.exportReport(summary));
        row("reminders","radio",()->go("reminders"));
        row("voiceCheck","sound",()->e.voiceSample(false));
        if(a.home!=null)row("advanced","chat",a::advanced);
    }
}
