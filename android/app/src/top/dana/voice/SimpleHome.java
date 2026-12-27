package top.dana.voice;
import android.app.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import org.json.*;
import static top.dana.voice.J.*;

/** Shared foreground for both renderers. No edit field, links or automatic requests. */
final class SimpleHome extends Glass {
    TextView headline,reply,sub,stop,accept;
    Family.Pending heldReply;
    final Runnable confirmHold=()->{
        Family.Pending target=heldReply;releaseReply();
        if(a.home==this&&a.hasWindowFocus()&&target!=null){
            accept.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);e.acceptOnScreen(target);
        }
    };
    void releaseReply(){
        heldReply=null;
        if(accept!=null){accept.removeCallbacks(confirmHold);accept.setPressed(false);}
    }
    ScrollView scroller;
    LinearLayout alarmRows;
    FrameLayout mic;
    ImageView gear;
    View halo;
    String style="";
    long holdAt;
    boolean held;
    int revision;
    LinearLayout replay;
    TextView replayLabel;
    ImageView replayIcon;
    SimpleHome(Main activity){super(activity);}
    String design(){return e.lang()+str(e.cfg,"theme")+e.cfg.optInt("font")+"/"+a.getResources().getConfiguration().toString();}
    void create(){
        releaseHold();palette();style=design();
        FrameLayout root=a.root;
        root.removeAllViews();
        root.addView(new Backdrop(),new FrameLayout.LayoutParams(-1,-1));
        LinearLayout base=col();base.setLayoutDirection(dir());base.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(base,new FrameLayout.LayoutParams(width>600?d(560):-1,-1,Gravity.CENTER_HORIZONTAL));
        boolean compact=height<500;
        pad(base,20,compact?2:10,compact?6:18);
        LinearLayout bar=add(base,row(),FULL,compact?48:58);
        TextView brand=add(bar,text("EGO",23,ink,true),WRAP,FULL);
        brand.setTypeface(Typeface.DEFAULT_BOLD);brand.setLetterSpacing(.075f);
        grow(bar);
        gear=add(bar,button("settings","holdFamily",ink,card,48,23,()->toast("holdFamily")),48,48);
        gear.setOnTouchListener((v,event)->{
            switch(event.getActionMasked()){
                case MotionEvent.ACTION_DOWN:
                    releaseHold();holdAt=event.getEventTime();held=true;
                    v.setPressed(true);v.postDelayed(enter,2000);return true;
                case MotionEvent.ACTION_MOVE:
                    if(event.getX()<0||event.getY()<0||event.getX()>v.getWidth()||event.getY()>v.getHeight())releaseHold();
                    return true;
                case MotionEvent.ACTION_UP:
                    boolean quick=held&&event.getEventTime()-holdAt<2000;
                    releaseHold();if(quick)v.performClick();return true;
                default:releaseHold();return true;
            }
        });
        alarmRows=add(base,col());
        scroller=putView(base,new ScrollView(a),FULL,0,1);
        scroller.setFillViewport(true);scroller.setVerticalScrollBarEnabled(false);
        LinearLayout content=col();content.setGravity(CENTER);pad(content,0,6,14);
        scroller.addView(content,new FrameLayout.LayoutParams(-1,-2));
        headline=add(content,center("",Math.max(20,Math.min(28,unit+5)),ink,true));
        headline.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        gap(content,compact?3:12);
        sub=add(content,center("",Math.max(16,unit),muted,false));
        reply=add(content,center("",Math.max(20,unit+2),ink,false));pad(reply,4,12,4);
        glass(reply,24,true);pad(reply,15,13);reply.setLinksClickable(false);reply.setAutoLinkMask(0);
        reply.setLineSpacing(d(4),1.11f);
        // Fixed controls outside the scrolling transcript, including in landscape.
        LinearLayout controls=add(base,line(!compact));controls.setGravity(CENTER);
        int size=compact?72:height<615?120:Math.min(184,(int)(width*.47));
        replay=putView(controls,row(),compact?0:FULL,compact?56:62,compact?1:0);
        replay.setGravity(CENTER);pad(replay,12,3);
        liquid(replay,31,true,0xff0759c2);
        replayIcon=add(replay,symbol("replay",Color.WHITE,26),26,26);gap(replay,9);
        replayLabel=add(replay,center(t("replay"),Math.min(23,Math.max(19,unit+2)),Color.WHITE,true),WRAP,WRAP);
        on(replay,t("replay"),()->{
            if(a.home==this&&e.canReplay()&&e.lastAnswer.contentEquals(reply.getText()))e.replayLast();
        });
        LinearLayout.LayoutParams space=(LinearLayout.LayoutParams)replay.getLayoutParams();
        if(compact)space.setMarginEnd(d(12));else space.bottomMargin=d(14);
        mic=new FrameLayout(a);add(controls,mic,size,size);
        halo=new View(a);glass(halo,size/2f,false);
        mic.addView(halo,new FrameLayout.LayoutParams(-1,-1));
        mic.addView(orb(),new FrameLayout.LayoutParams(d(size-10),d(size-10),CENTER));
        int disk=size*50/100,icon=disk*54/100;
        View center=new View(a);skin(center,0xfaffffff,disk/2f,true);
        mic.addView(center,new FrameLayout.LayoutParams(d(disk),d(disk),CENTER));
        ImageView glyph=symbol("mic",0xff234aab,icon);glyph.setElevation(d(3));
        mic.addView(glyph,new FrameLayout.LayoutParams(d(icon),d(icon),CENTER));
        on(mic,t("talk"),()->a.talk("talk"));
        gap(base,compact?3:height<615?10:17);
        accept=add(base,center("",Math.min(22,unit+2),Color.WHITE,true));
        accept.setMinHeight(d(52));skin(accept,0xff254db8,26,true);pad(accept,10,6);
        accept.setClickable(true);
        accept.setOnTouchListener((v,ev)->{
            switch(ev.getActionMasked()){
                case MotionEvent.ACTION_DOWN:
                    releaseReply();heldReply=e.family.pending;accept.setPressed(true);
                    v.postDelayed(confirmHold,1300);break;
                case MotionEvent.ACTION_MOVE:
                    if(ev.getX()<0||ev.getX()>v.getWidth()||ev.getY()<0||ev.getY()>v.getHeight())releaseReply();
                    break;
                default:releaseReply();
            }
            return true;
        });
        gap(base,6);
        stop=add(base,center(t("stop"),Math.min(25,unit+4),ink,true));
        stop.setMinHeight(d(compact?50:64));skin(stop,card,30,true);pad(stop,12,7);
        on(stop,t("stop"),e::stop);
        state();message(e.homeAnswer);alerts();
    }
    final Runnable enter=()->{
        if(!held||!e.visible||a.home!=this||!a.hasWindowFocus())return;
        releaseHold();gear.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        a.openFamily("home");
    };
    void releaseHold(){releaseReply();held=false;if(gear!=null){gear.removeCallbacks(enter);gear.setPressed(false);}}
    void dismiss(){releaseHold();a.closeFamily();}
    void setLabel(TextView view,String label){
        view.setTypeface(Pronounce.ug(label)?uy:Typeface.DEFAULT,view==headline?Typeface.BOLD:Typeface.NORMAL);
        view.setIncludeFontPadding(Pronounce.ug(label));view.setText(label);
    }
    void message(String value){
        if(!value.contentEquals(reply.getText())){setLabel(reply,value);scroller.scrollTo(0,0);}
        show(reply,!value.isEmpty());updateReplay();
    }
    void updateReplay(){
        boolean visible=alarmRows.getChildCount()==0&&!e.family.waiting()&&!e.lastAnswer.isEmpty()&&
            e.lastAnswer.equals(e.homeAnswer)&&e.lastAnswer.contentEquals(reply.getText());
        show(replay,visible);
        if(!visible)return;
        boolean playing=e.replaying&&e.replayIndex<0;
        String title=t(playing?"replaying":"replay");
        replayLabel.setText(title);replay.setContentDescription(title);
        boolean enabled=e.canReplay();replay.setEnabled(enabled);
        replay.setAlpha(enabled||playing?1:.58f);
    }
    void state(){
        updateReplay();
        boolean armed=e.phase.equals("armed");
        Family.Pending p=e.family.pending;
        boolean can=p!=null&&p.voice&&e.phase.equals("listen")&&
            (p.step==Family.Step.ADD||p.step==Family.Step.REMOVE||p.step==Family.Step.CALL);
        if(!can||heldReply!=p)releaseReply();
        show(accept,can&&alarmRows.getChildCount()==0);
        show(mic,!can&&alarmRows.getChildCount()==0);
        if(can)accept.setText(t(p.step==Family.Step.CALL?"holdDial":"holdAccept"));
        boolean active=e.busy||e.micStarting;
        String label=!e.failure.isEmpty()&&!e.busy?t(e.failure):!active?t("tapMic"):stage(e.phase);
        setLabel(headline,label);
        String caption=armed?(e.personal()?e.vault.p.getString("phrase",""):"سالام ئېگو"):
           e.phase.equals("listen")?t("listenHint"):!active&&e.homeAnswer.isEmpty()?t("easyHint"):"";
        setLabel(sub,caption);show(sub,!caption.isEmpty());
        stop.setEnabled(active);stop.setTextColor(active?danger:muted);stop.setAlpha(active?1f:.72f);
        stop.setText(t(armed?"endWake":"stop"));
        mic.setEnabled(!active||armed);mic.setAlpha(active&&!armed&&!e.phase.equals("listen")?.65f:1);
        if(!active||armed){halo.setScaleX(1);halo.setScaleY(1);}
    }
    void alerts(){
        int pass=++revision;
        Alerts.queue.execute(()->{
            try{
                List<JSONObject> all=e.family.plan.all();ArrayList<JSONObject> current=new ArrayList<>();
                for(JSONObject r:all)if(Planner.ringing(r)&&System.currentTimeMillis()-r.optLong("since")<90000)current.add(r);
                e.handler.post(()->{
                    if(pass!=revision||a.home!=this||a.isDestroyed())return;
                    alarmRows.removeAllViews();
                    show(mic,current.isEmpty());show(stop,current.isEmpty());
                    if(current.isEmpty()){state();return;}
                    releaseReply();show(accept,false);show(replay,false);
                    JSONObject r=current.get(0);
                    add(alarmRows,center(Alerts.device(a).label(r.optInt("kind")),unit+3,ink,true));
                    for(boolean later:new boolean[]{false,true}){
                        String title=t(later?"laterFive":"stopOnce");
                        TextView b=add(alarmRows,center(title,unit+2,later?ink:Color.WHITE,true));
                        b.setMinHeight(d(56));skin(b,later?card:0xff284fc6,22,true);gap(alarmRows,7);
                        on(b,title,()->{
                            b.setEnabled(false);
                            Alerts.queue.execute(()->{
                                try{if(!e.family.plan.silence(str(r,"token"),later))e.notice("alarmFailed");}
                                catch(Exception error){e.notice("alarmFailed");}
                                e.refreshAlerts();
                            });
                        });
                    }
                    long left=90000-(System.currentTimeMillis()-r.optLong("since"));
                    alarmRows.postDelayed(()->{if(a.home==this)alerts();},Math.max(1000,left+200));
                });
            }catch(Exception err){e.notice("storeError");}
        });
    }
    void receive(JSONObject event){
        switch(str(event,"type")){
            case "nativeTheme":case "settings":
                if(!style.equals(design()))create();else state();break;
            case "state":state();break;
            case "session":message(e.draft.isEmpty()?e.homeAnswer:e.partial);break;
            case "begin":message("");break;
            case "homeReply":case "partial":message(str(event,"text"));break;
            case "toast":toast(str(event,"key"));break;
            case "alarms":alerts();break;
            case "level":
                if(e.cfg.optBoolean("motion",true)&&!e.phase.equals("armed")){
                    float level=(float)event.optDouble("n",0)*.09f+1f;
                    halo.setScaleX(level);halo.setScaleY(level);
                }break;
        }
    }
}
