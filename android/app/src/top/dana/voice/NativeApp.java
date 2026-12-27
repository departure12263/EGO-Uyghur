package top.dana.voice;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.text.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.util.*;
import java.text.SimpleDateFormat;
import java.util.function.*;
import static top.dana.voice.J.*;

final class NativeApp extends NativeChat {
    static final class Page{
        String key; JSONObject item; int scroll;
        Runnable action;
        Page(String k,JSONObject o){key=k;item=o;}
    }
    final ArrayList<Page> stack=new ArrayList<>();
    String period="today",find="";
    FrameLayout cover;
    LinearLayout body;
    ScrollView pane;
    NativeApp(Main a){super(a);}
    Page page(){return stack.get(stack.size()-1);}
    String current(){return stack.isEmpty()?"":page().key;}
    void redraw(String type){
        String id=current();if(id.isEmpty()||id.matches("custom|rename|train|confirm|license"))return;
        if(type.equals("state")&&!id.matches("sound|wake|diagnose"))return;
        if(type.matches("usage|checking")&&!id.matches("account|usage|settings"))return;
        if(type.equals("list")&&!id.equals("chats"))return;
        if(type.equals("diagnostic")&&!id.equals("diagnose"))return;
        remember();paint();
    }
    void remember(){if(pane!=null&&!stack.isEmpty())page().scroll=pane.getScrollY();}
    void open(String key,JSONObject item){
        closeKeyboard();remember();stack.add(new Page(key,item));paint();
        if((key.equals("usage")||key.equals("account"))&&linked&&!e.checking&&System.currentTimeMillis()-balance.optLong("at")>90000L)e.balance(null);
    }
    void clearPanel(){
        if(cover!=null){base.removeView(cover);cover=null;}
        pane=null;
    }
    void dismiss(){
        closeKeyboard();clearPanel();stack.clear();find="";
        main.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
    }
    void back(){
        closeKeyboard();
        if(stack.size()>1){stack.remove(stack.size()-1);paint();}
        else if(!stack.isEmpty())dismiss();
        else if(edit>=0){input.setText("");edit=-1;extras();}
        else a.leaveChat();
    }
    void confirm(String title,String question,String yes,boolean destructive,Runnable action){
        remember();Page page=new Page("confirm",o("title",title,"detail",question,"yes",yes,"danger",destructive));
        page.action=action;stack.add(page);paint();
    }
    void paint(){
        clearPanel();Page activePage=page();
        String id=activePage.key;JSONObject data=activePage.item;
        boolean drawer=id.equals("chats");
        String heading=t(id);
        if(id.equals("refs"))heading=t(data.optBoolean("cited")?"citations":"results");
        if(id.equals("manage"))heading=t("more");
        if(id.equals("turnCost"))heading=t("wordsUsed");
        if(id.equals("train"))heading=t("enroll");
        if(id.equals("daily"))heading=str(data,"day");
        if(id.equals("confirm"))heading=t(str(data,"title"));
        main.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        cover=new FrameLayout(a);cover.setLayoutDirection(dir());cover.setBackgroundColor(dark?0x8b050817:0x45112348);
        cover.setOnClickListener(v->back());
        LinearLayout panel=col();panel.setClickable(true);panel.setFocusable(true);
        glass(panel,drawer?28:34,true);panel.setElevation(d(8));
        panel.setClipToOutline(true);
        int win=width>=620?d(508):FULL;
        LinearLayout bar=add(panel,row(),FULL,height<440?52:64);pad(bar,13,3);
        if(stack.size()>1)add(bar,button("back","back",ink,card,44,19,this::back),44,44);
        else if(!drawer)gap(bar,44);
        TextView title=putView(bar,center(drawer?"EGO":heading,drawer?21:Math.min(unit*1.05f,22),ink,true),0,FULL,1);
        title.setMaxLines(2);title.setEllipsize(TextUtils.TruncateAt.END);
        if(drawer){title.setGravity(START|Gravity.CENTER_VERTICAL);title.setTypeface(Typeface.DEFAULT_BOLD);pad(title,6,2);}
        add(bar,button("close","close",ink,card,44,19,this::dismiss),44,44);
        pane=new ScrollView(a);pane.setVerticalScrollBarEnabled(false);
        body=col();pad(body,15,2,15);pane.addView(body,new ScrollView.LayoutParams(-1,-2));
        if(drawer)putView(panel,pane,FULL,0,1);
        else add(panel,pane,FULL,WRAP);
        if(drawer){
            LinearLayout bottom=add(panel,row());pad(bottom,15,11,15);
            LinearLayout settings=add(bottom,row(),FULL,WRAP);glass(settings,24,false);pad(settings,12,12);
            add(settings,orb(),42,42);gap(settings,11);
            LinearLayout names=putView(settings,col(),0,WRAP,1);add(names,text(t("settings"),unit*.92f,ink,true));
            add(names,text(linked?"DeepSeek · "+t("linkedShort"):t("setup"),unit*.73f,muted,false));
            add(settings,symbol("settings",muted,21),21,21);
            on(settings,t("settings"),()->open("settings"));
        }
        contents(id,data);
        FrameLayout.LayoutParams pos=new FrameLayout.LayoutParams(drawer?Math.min(d(370),d(width*.88f)):win,drawer?FULL:WRAP,
                drawer?Gravity.START|Gravity.TOP:width>=620?CENTER:Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
        if(!drawer)pos.topMargin=d(18);
        cover.addView(panel,pos);base.addView(cover,new FrameLayout.LayoutParams(FULL,FULL));
        if(android.os.Build.VERSION.SDK_INT>=28)panel.setAccessibilityPaneTitle(heading);
        if(e.cfg.optBoolean("motion")&&activePage.scroll==0){
            panel.setTranslationY(d(9));panel.animate().translationY(0).setDuration(150).start();
        }
        if(activePage.scroll>0)pane.post(()->{if(pane!=null&&activePage.key.equals(current()))pane.scrollTo(0,activePage.scroll);});
    }
    void small(String label){TextView n=add(body,text(label,unit*.78f,muted,false));n.setLineSpacing(d(2),1.17f);pad(n,5,6,15);}
    void note(String key){small(t(key));}
    void section(String key){TextView n=add(body,text(t(key),unit*.77f,muted,true));pad(n,5,4,7);}
    LinearLayout box(){
        LinearLayout v=add(body,col());glass(v,22,false);v.setClipToOutline(true);gap(body,14);return v;
    }
    void lineBefore(LinearLayout p){
        if(p.getChildCount()>0&&p!=body){
            View divider=new View(a);divider.setBackgroundColor(dark?0x28ecf5ff:0x22234371);
            LinearLayout.LayoutParams spec=new LinearLayout.LayoutParams(-1,1);spec.setMarginStart(d(16));spec.setMarginEnd(d(16));p.addView(divider,spec);
        }
    }
    LinearLayout option(LinearLayout parent,String title,String ic,String sub,String value,Runnable click){
        lineBefore(parent);LinearLayout line=add(parent,row());pad(line,13,12);line.setMinimumHeight(d(54));
        if(ic!=null){add(line,badge(ic),29,29);gap(line,11);}
        LinearLayout label=putView(line,col(),0,WRAP,1);
        add(label,text(title,Math.min(unit*.9f,23),ink,false));
        if(sub!=null&&!sub.isEmpty()){
            TextView desc=add(label,text(sub,Math.min(unit*.765f,19),muted,false));desc.setLineSpacing(d(2),1.08f);pad(desc,0,5,0);
        }
        if(value!=null&&!value.isEmpty()){
            gap(line,9);TextView meta=add(line,text(value,Math.min(unit*.81f,20),muted,false),WRAP,WRAP);
            meta.setMaxWidth(d(Math.min(width,480)*.38f));meta.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
        }
        if(click!=null){on(line,"",click);skin(line,Color.TRANSPARENT,15,false);}
        return line;
    }
    void arrow(LinearLayout r,String icon){gap(r,8);add(r,symbol(icon,icon.equals("check")?accent:muted,16),16,16);}
    void nav(LinearLayout parent,String key,String ic){nav(parent,key,ic,"");}
    void nav(LinearLayout parent,String key,String ic,String value){
        arrow(option(parent,t(key),ic,null,value,()->open(key)),"arrow");
    }
    void run(LinearLayout p,String key,String icon,Runnable cb){option(p,t(key),icon,null,null,cb);}
    void chooseOne(LinearLayout p,String name,String sub,String ic,boolean checked,Runnable todo){
        LinearLayout b=option(p,name,ic,sub,null,todo);b.setSelected(checked);if(checked)arrow(b,"check");
    }
    void toggle(LinearLayout p,String label,String key,String help,String ic){
        boolean on=e.cfg.optBoolean(key);
        LinearLayout b=option(p,t(label),ic,help==null?"":t(help),null,()->setting(key,!on));
        gap(b,8);FrameLayout sw=add(b,new FrameLayout(a),45,27);sw.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        sw.setBackground(surface(on?0xff139e57:0xff95a1b6,16,false));
        View handle=new View(a);handle.setBackground(surface(Color.WHITE,11,false));
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(d(21),d(21),Gravity.CENTER_VERTICAL|(on?Gravity.END:Gravity.START));
        lp.setMargins(d(3),0,d(3),0);sw.addView(handle,lp);
        b.setContentDescription(t(label)+" · "+t(on?"enable":"disable")+(help==null?"":" · "+t(help)));b.setSelected(on);
    }
    void primary(String key,boolean dangerButton,Runnable task){
        TextView b=add(body,center(t(key),Math.min(22,unit*.92f),contrast,true),FULL,WRAP);
        b.setMinHeight(d(51));pad(b,12,10);liquid(b,25,true,dangerButton?danger:dark?0xffa5d6ff:0xff0759c2);
        on(b,t(key),task);gap(body,10);
    }
    void segment(String[] labels,int selected,IntConsumer change){
        LinearLayout r=add(body,row());skin(r,soft,17,false);pad(r,4,4);
        for(int i=0;i<labels.length;i++){
            int next=i;boolean yes=i==selected;
            TextView pick=putView(r,center(t(labels[i]),Math.min(18,unit*.8f),yes?ink:muted,yes),0,WRAP,1);
            pick.setMinimumHeight(d(43));pick.setSelected(yes);pad(pick,5,6);
            skin(pick,yes?card:0,14,yes);on(pick,"",()->change.accept(next));
        }
        gap(body,12);
    }
    void segmentedSetting(String title,String key,String... labels){
        section(title);segment(labels,Arrays.asList(labels).indexOf(str(e.cfg,key)),i->setting(key,labels[i]));
    }
    void slider(LinearLayout p,String key,int low,int high,String suffix){
        int chosen=e.cfg.optInt(key);lineBefore(p);
        LinearLayout field=add(p,col());pad(field,14,12);
        TextView value=add(field,text(t(key)+"  ·  "+chosen+suffix,unit*.9f,ink,false));
        SeekBar seek=add(field,new SeekBar(a),FULL,46);
        seek.setMax(high-low);seek.setProgress(chosen-low);seek.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        seek.setContentDescription(t(key));seek.setProgressTintList(android.content.res.ColorStateList.valueOf(accent));
        seek.setThumbTintList(android.content.res.ColorStateList.valueOf(accent));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            boolean tracking;
            public void onStartTrackingTouch(SeekBar s){tracking=true;}
            public void onProgressChanged(SeekBar b,int n,boolean user){
                if(!user)return;
                value.setText(t(key)+"  ·  "+(low+n)+suffix);
                if(key.equals("font"))value.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP,(low+n)*.9f);
                if(!tracking)setting(key,n+low);
            }
            public void onStopTrackingTouch(SeekBar s){tracking=false;setting(key,s.getProgress()+low);}
        });
    }
    EditText editor(String value,String hint,int max,boolean multi){
        EditText f=add(body,field(t(hint),max,!multi));f.setText(value);f.setSelection(f.length());
        f.setMinHeight(d(multi?130:50));f.setGravity(START|Gravity.TOP);f.setBackground(surface(soft,15,false));pad(f,12,10);
        gap(body,12);return f;
    }
    String language(){return lang.equals("ug")?"ئۇيغۇرچە":lang.equals("en")?"English":"简体中文";}
    void historyList(LinearLayout list){
        list.removeAllViews();String prefix=find.trim().toLowerCase(Locale.ROOT);
        for(int i=0;i<history.length();i++){
            JSONObject item=history.optJSONObject(i);if(item==null)continue;
            String title=str(item,"title"),id=str(item,"id");
            if(!title.toLowerCase(Locale.ROOT).contains(prefix))continue;
            LinearLayout r=add(list,row());pad(r,6,6);
            if(session.equals(id))r.setBackground(surface(active,16,false));
            if(item.optBoolean("pin")){add(r,symbol("pin",accent,16),16,16);gap(r,5);}
            TextView txt=putView(r,text(title,unit*.9f,ink,false),0,44,1);ellipsis(txt);
            on(txt,title,()->{if(busy){toast("stopFirst");return;}dismiss();e.select(id);});
            add(r,button("more","more",muted,0,36,18,()->open("manage",item)),36,36);
        }
        if(list.getChildCount()==0)add(list,center(t(prefix.isEmpty()?"noChats":"noResults"),unit*.8f,muted,false),FULL,72);
    }
    String balances(){
        if(!linked)return "";
        StringBuilder b=new StringBuilder();JSONArray amounts=arr(balance,"rows");
        for(int i=0;i<amounts.length();i++){
            JSONObject j=amounts.optJSONObject(i);if(j==null)continue;
            String currency=str(j,"currency");
            if(b.length()>0)b.append("  ");
            b.append(currency.equals("CNY")?"¥":currency.equals("USD")?"$":currency+" ").append(str(j,"total_balance"));
        }
        return b.toString();
    }
    static String stamp(long ms){return new SimpleDateFormat("MM/dd HH:mm",Locale.US).format(new Date(ms));}
    void balanceCard(){
        LinearLayout m=add(body,col());GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff337cee,0xff584fda});
        bg.setCornerRadius(d(22));m.setBackground(bg);pad(m,16,14);
        LinearLayout top=add(m,row());putView(top,text(t("balance"),unit*.79f,Color.WHITE,false),0,WRAP,1);
        add(top,button("refresh","refresh",Color.WHITE,0x23ffffff,38,18,()->e.balance(null)),38,38);
        TextView amount=add(m,text(e.checking?t("checking"):balances().isEmpty()?"—":balances(),Math.min(30,unit*1.56f),Color.WHITE,true));
        amount.setTextDirection(View.TEXT_DIRECTION_LTR);
        if(balance.has("at")){gap(m,5);add(m,text(t("cachedAt")+" "+stamp(balance.optLong("at")),unit*.74f,0xffe6eeff,false));}
        gap(body,12);
    }
    void stats(JSONObject s){
        LinearLayout p=box();pad(p,13,12);
        String[] labels={"estimate","requests","inTok","outTok","cached","webCount"};
        String[] keys={"units","calls","input","output","cached","searches"};
        for(int i=0;i<6;i+=2){
            LinearLayout line=add(p,row());line.setGravity(Gravity.TOP);
            for(int j=i;j<i+2;j++){
                LinearLayout pair=putView(line,col(),0,WRAP,1);pad(pair,3,6);
                add(pair,text(t(labels[j]),Math.min(unit*.76f,17),muted,false));gap(pair,2);
                long value=s.optLong(keys[j]);TextView n=add(pair,text(j==0?price(value):num(value),Math.min(unit,21),ink,true));n.setTextDirection(View.TEXT_DIRECTION_LTR);
            }
        }
        if(s.optLong("calls")==0)add(p,center(t("noUsage"),unit*.77f,muted,false),FULL,55);
    }
    void usage(){
        if(linked)balanceCard();else nav(box(),"account","key");
        String[] scopes={"today","month","all"};
        segment(new String[]{"day","month","all"},Arrays.asList(scopes).indexOf(period),i->{period=scopes[i];remember();paint();});
        stats(obj(ledger,period));
        JSONArray days=arr(ledger,"days");
        if(days.length()>0){
            LinearLayout week=box();pad(week,13,12);add(week,text(t("week"),unit*.8f,muted,true));
            LinearLayout chart=add(week,row(),FULL,114);chart.setGravity(Gravity.BOTTOM);chart.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            long max=1;
            for(int i=0;i<days.length();i++){
                JSONObject s=obj(days.optJSONObject(i),"sum");
                max=Math.max(max,s.optLong("input")+s.optLong("output"));
            }
            for(int i=0;i<days.length();i++){
                JSONObject day=days.optJSONObject(i),s=obj(day,"sum");String date=str(day,"day");
                long n=s.optLong("input")+s.optLong("output");
                LinearLayout tick=putView(chart,col(),0,FULL,1);tick.setGravity(Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
                add(tick,new View(a),19,4+(int)(67.*n/max)).setBackground(surface(n==0?soft:0xff598af1,6,false));
                add(tick,center(date.substring(Math.max(0,date.length()-2)),13,muted,false),WRAP,28);
                on(tick,date+" · "+num(n)+" Token",()->open("daily",day));
            }
        }
        LinearLayout b=box();run(b,"bill","profile",()->command("portal"));run(b,"price","external",()->command("price"));note("costInfo");
        JSONArray recents=arr(ledger,"recent");
        if(recents.length()>0){
            section("recent");LinearLayout items=box();
            for(int i=0;i<recents.length();i++){
                JSONObject item=recents.optJSONObject(i);if(item==null)continue;
                option(items,name(str(item,"model"))+" · "+stamp(item.optLong("date")),null,
                    num(item.optLong("input")+item.optLong("output"))+" Token",price(item.optLong("units")),()->open("turnCost",item));
            }
        }
    }
    void voiceOptions(boolean wakeOnly){
        boolean armed=busy&&mode.equals("wake");
        if(!wakeOnly){
            segmentedSetting("tone","tone","clear","warm");
            LinearLayout sound=box();slider(sound,"speed",80,120,"%");
            boolean preview=busy&&mode.equals("play");
            run(sound,preview?"stop":"playTest",preview?"stop":"play",()->command(preview?"stop":"preview"));
            LinearLayout how=box();
            toggle(how,"autoRead","read","autoReadInfo","sound");toggle(how,"follow","follow","followInfo","chat");
            note("voiceHelp");
        }
        LinearLayout word=box();
        TextView info=add(word,center(t("wakeWord"),unit*.78f,muted,false));pad(info,12,12,5);
        TextView phrase=add(word,center(wakePhrase.isEmpty()?t("yourWord"):wakePhrase,Math.min(unit*1.28f,31),accent,true));pad(phrase,14,4,12);
        if(!personal)run(word,busy&&mode.equals("play")?"stop":"sample","sound",()->command(busy&&mode.equals("play")?"stop":"sample"));
        arrow(option(word,t("enroll"),"mic",null,null,()->open("train")),"arrow");
        if(personal)run(word,"resetWake","refresh",()->{
            if(busy){toast("stopFirst");return;}
            confirm("resetWake","resetInfo","resetWake",true,()->command("resetWake"));
        });
        if(wakeOnly){
            LinearLayout sound=box();toggle(sound,"follow","follow","followInfo","chat");nav(sound,"sound","sliders");
        }else{
            section("sens");segment(new String[]{"low","medium","high"},e.cfg.optInt("sens",1),v->setting("sens",v));
        }
        note("wakeInfo");
        primary(armed?"endWake":"startWake",false,()->{if(armed){dismiss();e.stop();}else voice("wake","");});note("readWarn");
    }
    String credits(){
        try{
            String s=Deep.read(a.getAssets().open("web/notices.js"),1200000);
            int eq=s.indexOf('=');Object value=new JSONTokener(s.substring(eq+1)).nextValue();
            return String.valueOf(value);
        }catch(Exception ex){return t("storeError");}
    }
    void contents(String id,JSONObject data){
        LinearLayout b,group;
        switch(id){
            case "chats":{
                EditText search=editor(find,"search",64,false);
                run(body,"new","new",this::fresh);
                run(body,temporary?"tempOff":"temp","temp",()->{
                    if(busy){toast("stopFirst");return;}if(!e.cfg.optBoolean("history")){open("privacy");return;}
                    setting("private",!e.cfg.optBoolean("private"));dismiss();
                });
                LinearLayout list=add(body,col());historyList(list);
                search.addTextChangedListener(new Changed(()->{find=search.getText().toString();historyList(list);}));
                break;
            }
            case "settings":{
                b=box();
                arrow(option(b,t("homeMode"),"appearance",null,t(a.simpleSelected()?"simpleMode":"standardMode"),()->a.openFamily("homeMode")),"arrow");
                arrow(option(b,t("familyTitle"),"profile",null,null,()->a.openFamily("home")),"arrow");
                LinearLayout profile=option(body,"DeepSeek","profile",linked?t("linked")+(balances().isEmpty()?"":" · \u2066"+balances()+"\u2069"):t("setup"),null,()->open("account"));
                glass(profile,23,false);arrow(profile,"arrow");gap(body,12);
                JSONObject today=obj(ledger,"today");
                b=box();arrow(option(b,t("usage"),"chart",t("day")+" · "+num(today.optLong("input")+today.optLong("output"))+" Token","≈ "+price(today.optLong("units")),()->open("usage")),"arrow");
                nav(b,"model","flash",name(str(e.cfg,"model")));
                b=box();nav(b,"lang","lang",language());nav(b,"appearance","appearance",t(str(e.cfg,"theme")));
                nav(b,"sound","voice",t(str(e.cfg,"tone")));nav(b,"prefs","sliders",t(str(e.cfg,"style")));
                b=box();nav(b,"privacy","lock");nav(b,"diagnose","radio");nav(b,"about","info","2.0.0-rc2");break;
            }
            case "account":
                if(linked)balanceCard();
                b=box();run(b,"openPlatform","profile",()->command("portal"));run(b,"manageKeys","key",()->command("portal","keys"));run(b,"browser","web",()->command("browser"));
                note("portalInfo");
                primary(e.checking?"checking":linked?"replaceKey":"addKey",false,()->{if(!e.checking)command("editKey");});
                nav(box(),"diagnose","radio");
                if(linked){b=box();nav(b,"usage","chart");run(b,"unlink","trash",()->confirm("unlink","unlinkInfo","unlink",true,()->command("removeKey")));}
                break;
            case "diagnose":
                note("diagnosticNote");
                if(diagnostic!=null){
                    b=box();option(b,"DeepSeek API","web",t(str(diagnostic,"api")),null,null);
                    option(b,"Open-Meteo","cloud",t(str(diagnostic,"meteo")),null,null);
                    if(!str(diagnostic,"observation").isEmpty()){
                        boolean playing=busy&&mode.equals("play");
                        option(b,t("korla"),null,"\u2066"+str(diagnostic,"observation")+"\u2069",null,null);
                        run(b,playing?"stop":"weatherPreview",playing?"stop":"play",()->command(playing?"stop":"weatherPreview"));
                    }
                    if(diagnostic.optBoolean("adjusted"))note("timeCorrected");
                }
                primary(e.diagnosing?"checking":diagnostic==null?"testNow":"testAgain",false,e::diagnose);
                if(diagnostic!=null&&str(diagnostic,"api").matches("badKey|needKey|connectionNoKey|keyStore|noMoney"))nav(box(),"account","key");
                break;
            case "usage":usage();break;
            case "daily":stats(obj(data,"sum"));note("costInfo");break;
            case "turnCost":small(name(str(data,"model"))+" · "+stamp(data.optLong("date")));stats(data);note("costInfo");nav(box(),"usage","chart");break;
            case "model":
                for(String m:new String[]{"flash","pro"}){
                    chooseOne(box(),"DeepSeek "+name(m),t(m),m,m.equals(str(e.cfg,"model")),()->setting("model",m));
                }
                b=box();toggle(b,"think","think","thinkInfo","reason");toggle(b,"web","web","webInfo","web");note("modelInfo");
                nav(box(),"context","history",num(used)+" / 1M");break;
            case "lang":{
                b=box();String[] langs={"zh","ug","en"},names={"简体中文","ئۇيغۇرچە","English"};
                for(int i=0;i<3;i++){String key=langs[i];chooseOne(b,names[i],"",null,key.equals(lang),()->setting("lang",key));}break;
            }
            case "appearance":
                segmentedSetting("theme","theme","auto","light","dark");
                b=box();slider(b,"font",14,27," sp");
                TextView sample=add(b,text(t("previewText"),unit,ink,false));pad(sample,15,14);sample.setBackground(surface(bubble,18,false));
                b=box();toggle(b,"haptic","haptic",null,null);toggle(b,"motion","motion",null,null);
                option(box(),t("renderer"),"appearance",t("rendererInfo"),t("native"),()->confirm("renderer","rendererChange","switchWeb",false,()->command("renderer","web")));
                break;
            case "prefs":
                segmentedSetting("style","style","short","balanced","detail");
                toggle(box(),"ugReply","ugReply","ugReplyInfo","voice");
                b=box();nav(b,"custom","edit");toggle(b,"think","think","thinkInfo","reason");toggle(b,"web","web","webInfo","web");note("modelInfo");break;
            case "custom":{
                EditText value=editor(str(e.cfg,"custom"),"customHint",1400,true);note("customNote");
                primary("save",false,()->{setting("custom",value.getText().toString());back();toast("settingSaved");});break;
            }
            case "privacy":
                b=box();toggle(b,"history","history","historyInfo","history");if(e.cfg.optBoolean("history"))toggle(b,"temp","private","tempNote","temp");
                toggle(b,"quiet","quiet","quietInfo","eye");
                run(box(),"clearChats","trash",()->confirm("clearChats","clearInfo","clearChats",true,()->{command("history","clear");dismiss();}));
                section("terms");note("dataNote");note("voicePrivacy");break;
            case "about":
                LinearLayout about=add(body,col());about.setGravity(CENTER);add(about,orb(),94,94);
                add(about,center("EGO",26,ink,true));add(about,center(t("newVersion")+" 2.0.0-rc2",unit*.78f,muted,false));
                gap(body,10);note("offline");note("readWarn");b=box();nav(b,"privacy","lock");nav(b,"license","file");note("personal");break;
            case "license":{
                note("personal");TextView legal=add(body,text(credits(),13,ink,false));legal.setTextDirection(View.TEXT_DIRECTION_LTR);legal.setTextIsSelectable(true);break;
            }
            case "wake":case "sound":voiceOptions(id.equals("wake"));break;
            case "train":{
                note("trainInfo");EditText phrase=editor("","phraseName",36,false);primary("startTrain",false,()->voice("train",phrase.getText().toString().trim()));break;
            }
            case "context":
                b=box();TextView total=add(b,text(num(used)+" / 1,048,576",unit,ink,true));pad(total,15,12);total.setTextDirection(View.TEXT_DIRECTION_LTR);
                ProgressBar bar=add(b,new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal),FULL,22);
                bar.setMax(Deep.CONTEXT);bar.setProgress(used);pad(bar,16,0);note("contextInfo");b=box();nav(b,"usage","chart");run(b,"new","new",this::fresh);break;
            case "add":
                b=box();option(b,t("picture"),"image",t("pictureInfo"),null,()->{dismiss();if("pro".equals(str(e.cfg,"model")))setting("model","flash");command("pick","image");});
                option(b,t("document"),"file",t("documentInfo"),null,()->{dismiss();command("pick","doc");});
                b=box();nav(b,"wake","radio");nav(b,"context","history");nav(b,"settings","settings");note("attachNote");break;
            case "refs":{
                b=box();JSONArray refs=arr(data,"refs");
                for(int i=0;i<refs.length();i++){
                    JSONObject ref=refs.optJSONObject(i);int n=i;
                    String source=str(ref,"host")+(str(ref,"date").isEmpty()?"":" · "+str(ref,"date"));
                    arrow(option(b,str(ref,"title"),null,source,null,()->dispatch(o("op","openRef","index",data.optInt("index"),"ref",n))),"external");
                }
                note("sourceNote");break;
            }
            case "manage":{
                small(str(data,"title"));b=box();String sid=str(data,"id");
                run(b,data.optBoolean("pin")?"unpin":"pin","pin",()->{e.history("pin",sid,"");back();});
                run(b,"rename","edit",()->open("rename",data));
                run(b,"delete","trash",()->confirm("delete","deleteInfo","delete",true,()->{e.history("delete",sid,"");back();}));break;
            }
            case "rename":{
                EditText title=editor(str(data,"title"),"rename",64,false);
                primary("save",false,()->{
                    String value=title.getText().toString().trim();if(value.isEmpty())return;
                    e.history("rename",str(data,"id"),value);back();back();
                });break;
            }
            case "confirm":{
                note(str(data,"detail"));boolean danger=data.optBoolean("danger");
                primary(str(data,"yes"),danger,()->{Runnable action=page().action;back();action.run();});
                TextView cancel=add(body,center(t("cancel"),unit*.88f,accent,true),FULL,47);skin(cancel,active,18,false);on(cancel,"",this::back);break;
            }
        }
    }
}
