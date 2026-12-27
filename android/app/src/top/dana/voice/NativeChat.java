package top.dana.voice;
import android.animation.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.text.*;
import android.text.style.*;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.util.*;
import java.util.regex.*;
import org.json.*;
import static top.dana.voice.J.*;

abstract class NativeChat extends Glass {
    final FrameLayout base;
    LinearLayout main,feed,suggestions,welcome,composer,tools,live,extras,footer,errors;
    ScrollView scroll;
    ImageView orb,send,dictate,plus;
    LinearLayout web,think,wake;
    TextView hello,liveText,liveHint,phase,words,model,account,context,brand,banner,wakeText;
    EditText input;
    ProgressBar meter;
    ObjectAnimator floating;
    String mode="",status="idle",step="",failure="",file="",editDraft="",partial="",pending="",fileInQuestion="";
    String localReply="";
    boolean replayable;
    String session="",wakePhrase="",composerLabel="",configKey="";
    boolean busy,linked,sendPending,personal,picture,temporary;
    int edit=-1,older,used,total;
    JSONArray turns=new JSONArray(),history=new JSONArray();
    JSONObject ledger=o(),balance=o(),diagnostic=null;
    NativeChat(Main host){super(host);base=a.root;linked=e.connected;balance=e.cached;wakePhrase=e.personal()?e.vault.p.getString("phrase",""):"سالام ئېگو";}
    abstract void open(String page,JSONObject item);
    abstract void redraw(String type);
    abstract void dismiss();
    abstract void confirm(String title,String question,String yes,boolean destructive,Runnable action);
    void open(String key){open(key,o());}
    ImageView lensButton(String icon,String key,int side,int glyph,Runnable tap){
        ImageView b=button(icon,key,ink,0,side,glyph,tap);
        glass(b,side/2,false);
        return b;
    }
    String design(){return e.lang()+"/"+str(e.cfg,"theme")+"/"+e.cfg.optInt("font")+"/"+e.cfg.optBoolean("motion")+"/"+a.getResources().getConfiguration().uiMode+"/"+a.getResources().getConfiguration().screenWidthDp;}
    void create(){
        String text=input==null?"":input.getText().toString();
        int last=scroll==null?0:scroll.getScrollY();
        if(floating!=null)floating.cancel();
        palette();configKey=design();
        if(main!=null)base.removeView(main);
        if(base.findViewWithTag("sky")!=null)base.removeView(base.findViewWithTag("sky"));
        Backdrop sky=new Backdrop();sky.setTag("sky");base.addView(sky,0,new FrameLayout.LayoutParams(-1,-1));
        main=col();main.setLayoutDirection(dir());main.setGravity(Gravity.CENTER_HORIZONTAL);
        base.addView(main,1,new FrameLayout.LayoutParams(width>840?d(840):-1,-1,Gravity.CENTER_HORIZONTAL));
        LinearLayout bar=add(main,row(),FULL,height<520?56:72);pad(bar,width<350?12:17,3);
        bar.setClipToPadding(false);
        add(bar,lensButton("menu","chats",46,22,()->open("chats")),46,46);grow(bar);
        LinearLayout pick=add(bar,row(),WRAP,46);pick.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        brand=add(pick,center("EGO",21,ink,true),WRAP,FULL);brand.setLetterSpacing(-.04f);brand.setTypeface(Typeface.DEFAULT_BOLD);gap(pick,8);
        model=add(pick,center(name(str(e.cfg,"model")),15,muted,false),WRAP,FULL);
        gap(pick,3);add(pick,symbol("down",muted,15),15,15);
        glass(pick,23,false);pad(pick,width<350?11:16,0);on(pick,t("model"),()->open("model"));grow(bar);
        add(bar,lensButton("new","new",46,21,this::fresh),46,46);
        banner=add(main,center(t("temp"),unit*.74f,muted,false),FULL,WRAP);
        scroll=putView(main,new ScrollView(a),FULL,0,1);scroll.setVerticalScrollBarEnabled(false);
        scroll.setFillViewport(true);scroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        LinearLayout flow=col();flow.setGravity(Gravity.CENTER);scroll.addView(flow,new FrameLayout.LayoutParams(-1,-2));
        welcome=add(flow,col(),FULL,WRAP);welcome.setGravity(CENTER);pad(welcome,15,12,height<610?8:24);
        int orbSize=Math.max(98,Math.min(194,Math.min((int)(width*.47),(int)(height*(unit>=22?.175:.21)))));
        orb=add(welcome,orb(),orbSize,orbSize);on(orb,t("talk"),()->{if(busy)e.stop();else voice("talk","");});
        if(e.cfg.optBoolean("motion",true)){
            floating=ObjectAnimator.ofFloat(orb,View.TRANSLATION_Y,0,-d(4),0);floating.setDuration(6200);
            floating.setRepeatCount(ValueAnimator.INFINITE);floating.start();
        }
        gap(welcome,height<600?6:15);
        float title=Math.min(unit*(rtl?1.46f:1.68f),rtl?(width<355?27:31):width<355?30:38);
        hello=add(welcome,center(t("hello"),title,ink,true));
        hello.setTypeface(rtl?uy:Typeface.DEFAULT,Typeface.BOLD);
        if(!rtl)hello.setLetterSpacing(-.033f);
        else hello.setLineSpacing(0,.91f);
        gap(welcome,13);
        wake=add(welcome,pill("radio",t("wake"),ink,card,19,Math.min(19,unit*.84f),13,()->open("wake")),WRAP,44);
        glass(wake,22,false);gap(wake,5);add(wake,symbol("arrow",muted,14),14,14);
        wakeText=add(welcome,center(wakePhrase,unit*1.13f,accent,false));
        feed=add(flow,col(),FULL,WRAP);feed.setGravity(START|Gravity.TOP);pad(feed,width<350?13:19,12,14);feed.setClipToPadding(false);
        LinearLayout dock=add(main,col());pad(dock,12,6,0);dock.setClipToPadding(false);
        errors=add(dock,row());glass(errors,21,false);pad(errors,12,5);
        live=add(dock,row());glass(live,30,true);pad(live,13,11);live.setMinimumHeight(d(72));
        add(live,orb(),44,44);gap(live,8);
        LinearLayout lines=putView(live,col(),0,WRAP,1);
        liveText=add(lines,text("",unit*.91f,ink,true));liveHint=add(lines,text("",unit*.75f,muted,false));
        liveText.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        meter=add(live,new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal),38,8);meter.setMax(100);
        gap(live,8);add(live,button("stop","stop",contrast,boldInk,42,17,e::stop),42,42);
        suggestions=add(dock,row());suggestions.setGravity(CENTER);pad(suggestions,0,0,13);
        int remaining=d(Math.min(width,840)-24);
        for(int i=0;i<3;i++){
            int n=i+1;
            LinearLayout c=pill(new String[]{"gold","cloud","train"}[i],t("starter"+n),muted,card,16,Math.min(15,unit*.78f),10,()->{
                if(!e.cfg.optBoolean("web"))setting("web",true);
                input.setText(t("seed"+n));focus(input);
            });
            glass(c,21,false);
            ((ImageView)c.getChildAt(0)).setColorFilter(new int[]{0xffcf8a34,0xff6486ec,0xff9977e6}[i]);
            remaining-=naturalWidth(c)+(i==0?0:d(7));
            if(remaining<0&&i>0)break;
            if(i>0)gap(suggestions,7);
            add(suggestions,c,WRAP,42);
        }
        composer=add(dock,col());glass(composer,31,true);pad(composer,11,10,10);
        extras=add(composer,col());
        input=add(composer,field(t("message"),120000,false));input.setMaxLines(height<480?2:5);input.setMinHeight(d(38));pad(input,6,4);
        input.setText(text);input.setSelection(text.length());input.setTextDirection(rtl?View.TEXT_DIRECTION_FIRST_STRONG_RTL:View.TEXT_DIRECTION_FIRST_STRONG_LTR);
        input.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        if(rtl)input.setHint("\u200f"+t("message"));
        input.setOnEditorActionListener((v,id,event)->{
            if(id==EditorInfo.IME_ACTION_SEND||event!=null&&event.getKeyCode()==KeyEvent.KEYCODE_ENTER&&event.isCtrlPressed()&&event.getAction()==KeyEvent.ACTION_DOWN){
                if(!v.getText().toString().trim().isEmpty()&&!busy)submit(input.getText().toString(),edit);return true;
            }
            return false;
        });
        gap(composer,7);
        tools=add(composer,row(),FULL,42);
        int side=width<=335?38:42;
        plus=add(tools,button("plus","add",ink,soft,side,21,()->open("add")),side,side);
        int room=d(Math.min(width,840))-2*d(12)-2*d(11)-3*d(side)-2*d(6)-d(4)-d(3);
        think=tool("think","reason",t("think"));web=tool("web","web",t("web"));
        if(naturalWidth(think)+naturalWidth(web)>room){
            think=tool("think","reason",t("thinkShort"));web=tool("web","web",t("searchShort"));
        }
        boolean roomy=naturalWidth(think)+naturalWidth(web)<=room;
        if(!roomy){think=tool("think","reason",null);web=tool("web","web",null);}
        gap(tools,6);
        add(tools,think,roomy?WRAP:side,side);
        gap(tools,6);
        add(tools,web,roomy?WRAP:side,side);
        grow(tools);
        dictate=add(tools,button("mic","mic",ink,0,side,22,()->voice("dictate","")),side,side);gap(tools,4);
        send=add(tools,button("voice","talk",Color.WHITE,0xff2b65ef,side,22,()->{
            if(busy||sendPending)e.stop();
            else if(!input.getText().toString().trim().isEmpty()||!file.isEmpty())submit(input.getText().toString(),edit);
            else voice("talk","");
        }),side,side);composerLabel="";
        input.addTextChangedListener(new Changed(this::actions));
        footer=add(dock,row(),FULL,height<520?28:38);footer.setGravity(CENTER);
        account=add(footer,center("",Math.min(15,unit*.69f),muted,false),WRAP,FULL);ellipsis(account);on(account,"",()->open(linked?"settings":"account"));
        gap(footer,8);
        context=add(footer,center("",Math.min(15,unit*.69f),accent,false),WRAP,FULL);context.setTextDirection(View.TEXT_DIRECTION_LTR);
        on(context,t("context"),()->open("context"));
        main.addOnLayoutChangeListener((v,l,top,r,b,ol,ot,or,ob)->{
            if((b-top)!=(ob-ot)){
                show(orb,b-top>d(440));show(hello,b-top>d(315));
                show(footer,b-top>d(420));actions();
            }
        });
        sessionView(false);state();extras();
        if(last>0)scroll.post(()->scroll.scrollTo(0,last));
    }
    LinearLayout tool(String key,String icon,String label){
        LinearLayout chip=pill(icon,label,muted,soft,18,Math.min(15,unit*.77f),label!=null?9:0,()->setting(key,!e.cfg.optBoolean(key)));
        chip.setContentDescription(t(key));return chip;
    }
    void toolStyle(LinearLayout chip,String k){
        boolean enabled=e.cfg.optBoolean(k);int c=enabled?accent:ink;
        if(Boolean.valueOf(enabled).equals(chip.getTag()))return;
        chip.setTag(enabled);
        if(enabled)glass(chip,22,false);else skin(chip,soft,22,false);
        ((ImageView)chip.getChildAt(0)).setColorFilter(c);
        if(chip.getChildCount()>1)((TextView)chip.getChildAt(chip.getChildCount()-1)).setTextColor(c);
        chip.setSelected(enabled);chip.setContentDescription(t(k)+" · "+t(enabled?"enable":"disable"));
    }
    void actions(){
        if(input==null||send==null)return;
        boolean occupied=busy||sendPending;
        for(ReplayControl r:replays)r.refresh();
        boolean filled=!input.getText().toString().trim().isEmpty()||!file.isEmpty();
        String ic=occupied?"stop":filled?"send":"voice";
        if(!ic.equals(composerLabel)){
            composerLabel=ic;
            boolean voice=ic.equals("voice");
            setIcon(send,ic,voice?Color.WHITE:contrast,22);
            send.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
            send.setContentDescription(t(voice?"talk":ic));
            liquid(send,24,true,voice?0xff145edb:boldInk);
        }
        dictate.setEnabled(!occupied);plus.setEnabled(!occupied);
        dictate.setAlpha(occupied?.4f:1);plus.setAlpha(occupied?.4f:1);
        boolean home=total==0&&pending.isEmpty()&&localReply.isEmpty();
        int h=main.getHeight();
        show(suggestions,home&&!occupied&&!filled&&failure.isEmpty()&&(h==0?height>560:h>d(555)));
        show(welcome,home);show(feed,!home);show(banner,temporary);
        LinearLayout flow=(LinearLayout)scroll.getChildAt(0);
        flow.setGravity(home?CENTER:Gravity.TOP|START);
        account.setText(t(linked?"hint":"setup"));account.setTextColor(linked?muted:accent);
        context.setText(used>0?num(used)+" / 1M":"");show(context,used>0);
        model.setText(name(str(e.cfg,"model")));
        toolStyle(web,"web");toolStyle(think,"think");
    }
    void extras(){
        extras.removeAllViews();
        if(!file.isEmpty())extraLine(file,picture?"image":"file",e::clearFile);
        if(edit>=0)extraLine(t("editNote"),"edit",()->{edit=-1;input.setText("");extras();});
        actions();
    }
    void extraLine(String label,String icon,Runnable clear){
        LinearLayout r=add(extras,row());skin(r,soft,13,false);pad(r,8,4);
        add(r,symbol(icon,muted,18),18,18);gap(r,5);putView(r,text(label,unit*.75f,muted,false),0,WRAP,1);
        add(r,button("close","remove",muted,0,34,17,clear),34,34);
    }
    void submit(String value,int index){
        if(busy||sendPending){toast("stopFirst");return;}
        String q=value.trim();if(q.isEmpty()&&file.isEmpty())return;
        closeKeyboard();sendPending=true;actions();e.submit(q.isEmpty()?t("describe"):q,index);
    }
    void voice(String kind,String phrase){
        if(busy||sendPending){toast("stopFirst");return;}
        if(kind.equals("talk")||kind.equals("wake")){
            if(!e.cfg.optBoolean("confirm")){
                confirm("firstUse","voicePrivacy",kind.equals("talk")?"speakNow":"startWake",false,()->{
                    setting("confirm",true);voice(kind,phrase);
                });return;
            }
        }
        dismiss();closeKeyboard();dispatch(o("op","mic","value",kind,"phrase",phrase));
    }
    void fresh(){
        Runnable start=()->{dismiss();closeKeyboard();e.startNew();};
        if(busy||sendPending)confirm("new","stopInfo","new",false,start);else start.run();
    }
    void state(){
        boolean voice=busy&&(!mode.equals("text")||status.equals("speak")||status.equals("synth"));
        boolean talking=voice&&(mode.equals("wake")||mode.equals("train")||mode.equals("talk"));
        boolean front=talking&&pending.isEmpty()&&total==0&&localReply.isEmpty();
        show(composer,!talking);show(live,voice);show(send,!voice);
        show(wake,!voice);show(wakeText,front);
        hello.setText(front?stage(status):t("hello"));orb.setContentDescription(t(busy?"stop":"talk"));
        if(front){
            wakeText.setText(status.equals("armed")?(wakePhrase.isEmpty()?t("yourWord"):wakePhrase):status.equals("training")?step:t("listeningHint"));
            if(Pronounce.ug(wakeText.getText().toString()))wakeText.setTypeface(uy);
        }
        liveText.setText(front?t(mode.equals("wake")?"wake":mode.equals("train")?"enroll":"voice"):stage(status)+" "+step);
        String hint=status.equals("armed")?wakePhrase:status.equals("listen")?t("listeningHint"):status.matches("thinking|search|fetch|answer")?"DeepSeek":t("local");
        liveHint.setText(front?t("local"):hint);
        liveHint.setTypeface(Pronounce.ug(liveHint.getText().toString())?uy:Typeface.DEFAULT);
        show(meter,status.matches("listen|training|speak|armed"));
        if(phase!=null)phase.setText(stage(status));
        errors.removeAllViews();show(errors,!failure.isEmpty());
        if(!failure.isEmpty()){
            putView(errors,text(t(failure),unit*.82f,danger,false),0,WRAP,1);
            if(failure.matches("network|server|badReply|interrupted"))add(errors,button("web","diagnose",accent,0,38,19,()->open("diagnose")),38,38);
            if(failure.matches("needKey|badKey|noMoney|keyStore"))add(errors,button("key","setup",accent,0,38,19,()->open("account")),38,38);
            add(errors,button("close","close",muted,0,38,18,()->{failure="";state();}),38,38);
        }
        actions();
    }
    static final Pattern EMPH=Pattern.compile("\\*\\*([^*\\n]{1,450})\\*\\*");
    static CharSequence rich(String value){
        if(value.length()>120000)return value;
        String s=value.replaceAll("(?m)^#{1,5} +","").replaceAll("(?m)^[-*] ","• ");
        SpannableStringBuilder text=new SpannableStringBuilder();
        Matcher m=EMPH.matcher(s);int p=0;
        while(m.find()){
            text.append(s,p,m.start());int k=text.length();text.append(m.group(1));
            text.setSpan(new StyleSpan(Typeface.BOLD),k,text.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);p=m.end();
        }
        text.append(s,p,s.length());return text;
    }
    boolean nearEnd(){return scroll.getChildAt(0).getHeight()-scroll.getHeight()-scroll.getScrollY()<d(120);}
    void end(){scroll.post(()->scroll.scrollTo(0,scroll.getChildAt(0).getHeight()));}
    void sessionView(boolean bottom){
        boolean stick=nearEnd()||bottom;int y=scroll.getScrollY();
        words=phase=null;replays.clear();feed.removeAllViews();
        if(older>0){
            TextView more=add(feed,center(t("older"),unit*.8f,accent,false),FULL,44);
            on(more,"",()->e.openOlder(older));
        }
        for(int i=0;i<turns.length();i++)message(turns.optJSONObject(i),false);
        if(!pending.isEmpty())message(o("q",pending,"file",fileInQuestion),true);
        else if(!localReply.isEmpty()){
            LinearLayout local=add(feed,col());glass(local,24,true);pad(local,15,14);
            LinearLayout info=add(local,row());add(info,orb(),27,27);gap(info,7);
            add(info,text("EGO",15,ink,true),WRAP,WRAP);
            gap(local,9);TextView body=add(local,text(localReply,unit,ink,false));
            body.setLineSpacing(d(3),1.16f);
            if(replayable){
                gap(local,12);
                ReplayControl r=new ReplayControl(-1);add(local,r.button,WRAP,WRAP);
            }
            gap(feed,10);
        }
        actions();
        if(stick)end();else scroll.post(()->scroll.scrollTo(0,y));
    }
    void control(LinearLayout bar,String ic,String key,Runnable todo){
        ImageView b=add(bar,button(ic,key,muted,0,44,18,todo),44,44);
        b.setTooltipText(t(key));
    }
    // A separate labeled local action is always visible, even at large text sizes.
    final ArrayList<ReplayControl> replays=new ArrayList<>();
    final class ReplayControl {
        final int index;
        final String owner=session;
        final LinearLayout button=row();
        final TextView label;
        final int fullWidth;
        ReplayControl(int index){
            this.index=index;
            button.setGravity(CENTER);glass(button,25,false);pad(button,13,5);button.setMinimumHeight(d(48));
            ImageView speaker=add(button,symbol("replay",Color.WHITE,18),29,29);
            speaker.setBackground(surface(dark?0xff1262cb:0xff0863dc,15,false));pad(speaker,5,5);
            gap(button,8);
            label=add(button,center(t("replay"),Math.min(20,Math.max(16,unit*.85f)),accent,true),WRAP,WRAP);
            int normal=naturalWidth(button);
            label.setText(t("replaying"));fullWidth=Math.max(normal,naturalWidth(button));
            label.setText(t("replay"));
            on(button,t("replay"),()->{
                if(!owner.equals(e.session)||sendPending||!e.canReplayTurn())return;
                closeKeyboard();
                if(index<0)e.replayLast();else e.speakTurn(index);
            });
            replays.add(this);
        }
        void refresh(){
            boolean playing=e.replaying&&e.replayIndex==index;
            boolean enabled=!sendPending&&!playing&&owner.equals(e.session)&&(index<0?e.canReplay():e.canReplayTurn());
            String title=t(playing?"replaying":"replay");
            if(!title.contentEquals(label.getText())){
                label.setText(title);button.setContentDescription(title);
            }
            button.setEnabled(enabled);button.setAlpha(enabled||playing?1f:.60f);
        }
    }
    void message(JSONObject rec,boolean work){
        if(rec==null)return;
        String q=str(rec,"q"),answer=str(rec,"a"),label=str(rec,"file");
        int index=rec.optInt("index");
        LinearLayout line=add(feed,row());line.setGravity(Gravity.END);
        TextView question=text((label.isEmpty()?"":label+"\n")+q,unit,ink,false);
        question.setMaxWidth(d(Math.min(730,(int)(width*.84f))));
        question.setLineSpacing(d(2),1.12f);question.setTextIsSelectable(true);glass(question,22,false);pad(question,16,12);
        add(line,question,WRAP,WRAP);gap(feed,18);
        LinearLayout info=add(feed,row());add(info,orb(),28,28);gap(info,6);
        TextView mark=add(info,text("EGO",14,ink,true),WRAP,WRAP);mark.setTypeface(Typeface.DEFAULT_BOLD);gap(info,8);
        TextView sub=add(info,text(work?stage(status):name(str(rec,"model")),Math.min(unit*.8f,17),muted,false),WRAP,WRAP);
        gap(feed,8);
        String s=work?partial:answer;
        TextView reply=add(feed,text(s,unit,ink,false));reply.setTextIsSelectable(true);reply.setLineSpacing(d(3),1.16f);
        if(work){words=reply;phase=sub;return;}
        reply.setText(rich(answer));
        if(rec.optBoolean("uncertain"))add(feed,text(t("unverified"),unit*.78f,danger,false));
        if(rec.optBoolean("cut"))add(feed,text(t("truncated"),unit*.78f,danger,false));
        if(rec.optInt("trim")>0)add(feed,text(t("trimmed"),unit*.78f,danger,false));
        gap(feed,12);
        ReplayControl replay=new ReplayControl(index);
        LinearLayout bar=row();
        control(bar,"copy","copy",()->command("copy",answer));
        if(label.isEmpty()){
            control(bar,"edit","edit",()->{
                if(busy){toast("stopFirst");return;}
                edit=index;input.setText(q);extras();focus(input);
            });
            if(index==total-1)control(bar,"refresh","retry",()->{
                if(busy||!file.isEmpty()){toast("stopFirst");return;}
                String sid=session;
                confirm("retry","retryInfo","retry",false,()->{
                    if(sid.equals(e.session)&&index==e.turns.length()-1&&file.isEmpty())submit(q,index);
                });
            });
        }
        control(bar,"share","share",()->command("share",answer));
        int available=d(Math.min(width,840))-feed.getPaddingLeft()-feed.getPaddingRight();
        if(replay.fullWidth+naturalWidth(bar)+d(10)<=available){
            LinearLayout actions=add(feed,row());
            add(actions,replay.button,WRAP,WRAP);grow(actions);add(actions,bar,WRAP,WRAP);
        }else{
            add(feed,replay.button,FULL,WRAP);
            gap(feed,3);add(feed,bar,WRAP,WRAP);
        }
        int n=arr(rec,"refs").length();
        if(n>0){
            String txt=t(rec.optBoolean("cited")?"citations":"results")+" "+n;
            LinearLayout src=pill("web",txt,accent,active,15,Math.min(15,unit*.78f),9,()->open("refs",rec));
            gap(feed,6);glass(src,21,false);add(feed,src,WRAP,41);
        }
        JSONObject cost=rec.optJSONObject("cost");
        if(cost!=null&&cost.has("units")){
            TextView val=add(feed,text(num(cost.optLong("input")+cost.optLong("output"))+" Token · ≈ "+price(cost.optLong("units")),Math.min(15,unit*.71f),muted,false),WRAP,32);
            val.setTextDirection(View.TEXT_DIRECTION_LTR);on(val,t("wordsUsed"),()->open("turnCost",cost));
        }
        gap(feed,26);
    }
    void receive(JSONObject data){
        String kind=str(data,"type");
        switch(kind){
            case "settings":
                linked=data.optBoolean("linked");balance=obj(data,"account");personal=data.optBoolean("customWake");wakePhrase=str(data,"phrase");
                if(!configKey.equals(design()))create();
                else {if(linked&&failure.matches("keyStore|badKey|needKey"))failure="";state();}
                redraw(kind);return;
            case "nativeTheme":
                if(!configKey.equals(design())){create();redraw(kind);}return;
            case "file":file=str(data,"name");picture=data.optBoolean("picture");extras();return;
            case "list":history=arr(data,"rows");redraw(kind);return;
            case "usage":ledger=obj(data,"data");balance=obj(data,"account");redraw(kind);return;
            case "checking":redraw(kind);return;
            case "diagnostic":diagnostic=data;redraw(kind);return;
            case "session":{
                boolean fresh=!session.equals(str(data,"id"));
                localReply=str(data,"localReply");replayable=data.optBoolean("replayable");
                session=str(data,"id");turns=arr(data,"turns");older=data.optInt("older");used=data.optInt("used");temporary=data.optBoolean("temp");
                int old=total;total=data.optInt("total");pending=str(data,"draft");if(pending.isEmpty())partial="";
                if(fresh){
                    edit=-1;sendPending=false;file="";failure="";input.setText("");extras();
                }
                sessionView(fresh||old<total&&words==null);state();return;
            }
            case "older":{
                if(!session.equals(str(data,"id"))||data.optInt("older")>=older)return;
                int prev=feed.getHeight(),pos=scroll.getScrollY();
                JSONArray items=arr(data,"items");for(int i=0;i<turns.length();i++)items.put(turns.optJSONObject(i));
                turns=items;older=data.optInt("older");sessionView(false);
                scroll.post(()->scroll.scrollTo(0,Math.max(0,pos+feed.getHeight()-prev)));return;
            }
            case "state":{
                boolean was=busy;
                mode=str(data,"mode");status=str(data,"phase");step=str(data,"step");busy=data.optBoolean("busy");
                failure=str(data,"failure");sendPending=false;state();if(was!=busy)redraw(kind);return;
            }
            case "clearInput":input.setText("");edit=-1;extras();return;
            case "homeReply":
                if(!session.equals(str(data,"id")))return;
                localReply=str(data,"localReply");replayable=data.optBoolean("replayable");
                sessionView(true);state();return;
            case "begin":
                localReply="";pending=str(data,"text");fileInQuestion=str(data,"file");partial=failure="";
                if(mode.equals("text")){input.setText("");edit=-1;extras();}
                sessionView(true);state();return;
            case "partial":
                partial=str(data,"text");
                if(words!=null){
                    boolean follow=nearEnd();words.setText(partial);
                    if(Pronounce.ug(partial)&&words.getTypeface()!=uy)words.setTypeface(uy);
                    if(follow)end();
                }return;
            case "level":meter.setProgress((int)(data.optDouble("n",0)*100));return;
            case "resetDraft":pending=partial="";sessionView(false);return;
            case "restore":
                if(input.length()==0){input.setText(str(data,"text"));edit=data.optInt("replace",-1);extras();}
                return;
            case "dictation":
                input.setText((input.length()>0?input.getText().toString().trim()+" ":"")+str(data,"text"));
                input.setSelection(input.length());return;
            case "toast":sendPending=false;actions();toast(str(data,"key"));return;
        }
    }
    void destroy(){if(floating!=null)floating.cancel();}
}
