package top.dana.voice;
import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.content.res.*;
import android.database.Cursor;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.provider.OpenableColumns;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.*;
import android.webkit.*;
import android.widget.*;
import android.util.Base64;
import java.io.*;
import java.util.*;
import org.json.*;
import static top.dana.voice.J.*;

public final class Main extends Activity {
    static final String HOST="https://ego.invalid/";
    WebView shell;
    NativeApp ui;
    Engine engine;
    String pending;
    boolean ready;
    FrameLayout root;
    LinearLayout container;
    SimpleHome home;
    boolean launchTalk,hideAdvanced;
    View familyBar;
    FamilyPanel familyPanel;
    // Only carried across a layout switch in this activity. Never persist drafts to disk.
    JSONObject parked;
    AlertDialog ring;
    int alarmRevision;
    String ringing="";
    long lastTap;
    AlertDialog consent;
    public void onCreate(Bundle saved){
        super.onCreate(saved);engine=Engine.get(this);engine.attach(this);
        if(saved!=null)pending=saved.getString("p");
        boolean firstProcessTask=engine.taskId<0;
        if(saved==null&&engine.taskId!=getTaskId())engine.freshAfterRemoval();
        // Restore a killed process only for Android's existing task, on this boot.
        // A launcher start after removal has neither this task ID nor this saved state.
        if(firstProcessTask&&saved!=null&&saved.getInt("task",-1)==getTaskId()&&
           saved.getInt("boot",-1)==Alerts.device(this).boot()&&!engine.temp){
            String sid=saved.getString("resume","");
            if(sid.matches("[0-9a-f]{32}"))engine.select(sid);
        }
        engine.taskId=getTaskId();
        launchTalk=saved==null&&voiceEntry(getIntent());
        root=new FrameLayout(this);
        container=new LinearLayout(this);container.setOrientation(LinearLayout.VERTICAL);
        container.addView(root,new LinearLayout.LayoutParams(-1,0,1));
        if(Build.VERSION.SDK_INT>=30){
            getWindow().setDecorFitsSystemWindows(false);
            container.setOnApplyWindowInsetsListener((v,w)->{
                Insets i=w.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
                v.setPadding(i.left,i.top,i.right,i.bottom);return w;
            });
        }
        setContentView(container);secure();theme();preferred();
    }
    boolean voiceEntry(Intent i){
        if(i==null||i.getComponent()==null||(i.getFlags()&Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)!=0)return false;
        String dest=i.getComponent().getClassName();
        return (dest.equals(getPackageName()+".Talk")&&"top.dana.voice.LISTEN".equals(i.getAction()))
            ||(dest.equals(getPackageName()+".Assistant")&&Intent.ACTION_ASSIST.equals(i.getAction()));
    }
    protected void onNewIntent(Intent i){
        super.onNewIntent(i);setIntent(i);launchTalk=voiceEntry(i);
        if(launchTalk||"showAlarm".equals(i.getAction())||Ear.RETURN.equals(i.getAction())){
            closeFamily();preferred();
            if(ui!=null)ui.dismiss();
            if(ready&&shell!=null)shell.evaluateJavascript("window.egoDismiss&&window.egoDismiss()",null);
        }
    }
    boolean simpleSelected(){return engine.cfg.optBoolean("simpleHome",false);}
    void preferred(){
        hideAdvanced=false;
        if(simpleSelected())simple();else advanced();
    }
    void leaveChat(){if(simpleSelected())simple();else moveTaskToBack(true);}
    void chooseLayout(boolean simple){
        if(simple&&home==null){
            if(ui!=null)parked=o("id",ui.session,"edit",ui.edit,"unsent",ui.input.getText().toString());
            else if(familyPanel!=null)parked=familyPanel.draft;
        }
        closeFamily();
        if(simpleSelected()!=simple)engine.change("simpleHome",simple);
        if(!simple&&familyBar!=null){container.removeView(familyBar);familyBar=null;}
        preferred();
    }
    void openFamily(String page){
        closeFamily();
        if(home!=null)home.releaseHold();
        if(engine.family.waiting()){
            engine.family.reset();engine.localAnswer(engine.family.cancelled());engine.state();
        }else engine.family.reset();
        familyPanel=new FamilyPanel(this);familyPanel.show(page);
    }
    void openFromWeb(String page,JSONObject cmd){
        openFamily(page);
        if(engine.session.equals(str(cmd,"id"))&&str(cmd,"unsent").length()<=120000)familyPanel.draft=cmd;
    }
    void fullSnapshot(){
        engine.snapshot();
        JSONObject input=parked;parked=null;
        if(input!=null&&engine.session.equals(str(input,"id"))&&!str(input,"unsent").isEmpty()&&!engine.stopWhenReady)
            engine.send(o("type","restore","id",engine.session,"text",str(input,"unsent"),"replace",input.optInt("edit",-1)));
    }
    void closeFamily(){if(familyPanel!=null)familyPanel.close();familyPanel=null;}
    void refreshPanel(){if(familyPanel!=null)familyPanel.refresh();}
    void simple(){
        closeFamily();dismissRing();
        hideAdvanced=false;
        if(home!=null){home.dismiss();home.alerts();return;}
        ready=false;
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(root.getWindowToken(),0);
        if(ui!=null){ui.destroy();ui=null;}
        if(shell!=null){
            WebView w=shell;shell=null;w.removeJavascriptInterface("EgoHost");root.removeView(w);w.destroy();
        }
        if(familyBar!=null){container.removeView(familyBar);familyBar=null;}
        engine.family.reset();root.removeAllViews();
        home=new SimpleHome(this);home.create();ready=true;theme();engine.snapshot();
    }
    void advanced(){
        closeFamily();hideAdvanced=false;
        if(ui!=null||shell!=null)return;
        if(home!=null){
            home.dismiss();home.closeKeyboard();engine.family.reset();
            if(simpleSelected()){
                TextView exit=home.center(home.t("easyBack"),16,home.accent,true);
                home.on(exit,home.t("easyBack"),this::simple);home.glass(exit,22,true);
                familyBar=exit;container.addView(exit,0,new LinearLayout.LayoutParams(-1,home.d(48)));
            }
        }
        home=null;root.removeAllViews();ready=false;
        boolean defaultNative=Build.SUPPORTED_ABIS.length>0&&Build.SUPPORTED_ABIS[0].startsWith("x86");
        if(engine.vault.p.getBoolean("nativeView",defaultNative)){nativeHome(false);return;}
        try{webHome();}catch(RuntimeException|LinkageError problem){nativeHome(true);}
    }
    void nativeHome(boolean remember){
        if(isDestroyed()||ui!=null||home!=null)return;
        ready=false;
        if(shell!=null){
            WebView old=shell;shell=null;root.removeView(old);
            try{old.destroy();}catch(RuntimeException ignored){}
        }
        if(remember)engine.vault.p.edit().putBoolean("nativeView",true).apply();
        ui=new NativeApp(this);ui.create();ready=true;fullSnapshot();theme();
    }
    void webHome(){
        shell=new WebView(this);shell.setOverScrollMode(View.OVER_SCROLL_NEVER);
        shell.setVerticalScrollBarEnabled(false);shell.setHorizontalScrollBarEnabled(false);
        root.addView(shell,new FrameLayout.LayoutParams(-1,-1));theme();
        WebSettings s=shell.getSettings();s.setJavaScriptEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);
        s.setAllowFileAccessFromFileURLs(false);s.setAllowUniversalAccessFromFileURLs(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);s.setDomStorageEnabled(false);s.setTextZoom(100);
        if(Build.VERSION.SDK_INT>=29)s.setForceDark(WebSettings.FORCE_DARK_OFF);
        if(Build.VERSION.SDK_INT>=33)s.setAlgorithmicDarkeningAllowed(false);
        shell.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        shell.addJavascriptInterface(new Bridge(shell),"EgoHost");
        shell.setWebViewClient(new WebViewClient(){
            public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;}
            public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest req){
                String u=req.getUrl().toString();
                if(u.startsWith(HOST)){
                    String f=u.substring(HOST.length());
                    if(f.matches("[a-z0-9_-]+\\.(html|css|js|svg|ttf|txt)")){
                        String type=f.endsWith("html")?"text/html":f.endsWith("css")?"text/css":f.endsWith("js")?"application/javascript":f.endsWith("svg")?"image/svg+xml":f.endsWith("ttf")?"font/ttf":"text/plain";
                        try{return new WebResourceResponse(type,f.endsWith("ttf")?null:"UTF-8",getAssets().open("web/"+f));}catch(Exception ignored){}
                    }
                }
                return new WebResourceResponse("text/plain","utf-8",404,"Not found",Collections.emptyMap(),new ByteArrayInputStream(new byte[0]));
            }
            public boolean onRenderProcessGone(WebView w,RenderProcessGoneDetail d){
                if(w==shell)nativeHome(true);
                return true;
            }
            public void onReceivedError(WebView w,WebResourceRequest r,WebResourceError er){
                if(r.isForMainFrame()&&w==shell)root.post(()->{if(w==shell)nativeHome(true);});
            }
        });
        WebView loading=shell;shell.loadUrl(HOST+"index.html");
        root.postDelayed(()->{if(!isDestroyed()&&shell==loading&&!ready&&ui==null)nativeHome(true);},12000);
    }
    void secure(){
        if(engine.cfg.optBoolean("quiet"))getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
    }
    void theme(){
        String choice=str(engine.cfg,"theme");
        boolean dark=choice.equals("dark")||choice.equals("auto")&&(getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;
        int bg=dark?0xff091426:0xffe7f2ff;
        container.setBackgroundColor(bg);root.setBackgroundColor(bg);if(shell!=null)shell.setBackgroundColor(bg);
        getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);
        if(Build.VERSION.SDK_INT>=29)getWindow().setNavigationBarContrastEnforced(false);
        if(Build.VERSION.SDK_INT>=30){
            int flags=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            WindowInsetsController c=getWindow().getInsetsController();if(c!=null)c.setSystemBarsAppearance(dark?0:flags,flags);
        }else getWindow().getDecorView().setSystemUiVisibility(dark?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        if(ready)deliver(o("type","nativeTheme","dark",dark));
    }
    public void onConfigurationChanged(Configuration c){super.onConfigurationChanged(c);theme();refreshPanel();}
    public void onResume(){
        super.onResume();engine.visible=true;
        if(hideAdvanced)preferred();
        if(ready&&engine!=null)engine.usage();
        Alerts.recover(this);
        if(home!=null)home.state();else checkRing();refreshPanel();
        if(launchTalk){
            launchTalk=false;
            root.post(()->{if(!isDestroyed()&&engine.visible)talk("talk");});
        }
    }
    public void onPause(){
        engine.visible=false;engine.family.reset();
        if(home!=null){home.releaseHold();home.state();}
        super.onPause();
    }
    public void onUserLeaveHint(){
        super.onUserLeaveHint();
        closeFamily();if(home!=null)home.dismiss();else if(!picking&&simpleSelected())hideAdvanced=true;
    }
    public void onStop(){
        if(getSystemService(KeyguardManager.class).isKeyguardLocked()){
            closeFamily();if(home!=null)home.dismiss();else if(simpleSelected())hideAdvanced=true;
        }
        super.onStop();
    }
    void dismissRing(){
        ++alarmRevision;
        if(ring!=null)ring.dismiss();
        ring=null;ringing="";
    }
    // Alarm actions must also remain accessible when the standard layout is active.
    void checkRing(){
        if(home!=null||!engine.visible)return;
        int revision=++alarmRevision;
        Alerts.queue.execute(()->{
            try{
                for(JSONObject r:engine.family.plan.all()){
                    long left=90000-(System.currentTimeMillis()-r.optLong("since"));
                    if(!Planner.ringing(r)||left<=0)continue;
                    engine.handler.post(()->{
                        if(isDestroyed()||home!=null||!engine.visible||revision!=alarmRevision)return;
                        String token=str(r,"token");
                        if(ring!=null&&ring.isShowing()&&token.equals(ringing))return;
                        dismissRing();ringing=token;
                        Glass g=new Glass(this);
                        ring=new AlertDialog.Builder(this,g.dark?android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert)
                            .setTitle(Alerts.device(this).label(r.optInt("kind")))
                            .setPositiveButton(g.t("stopOnce"),(d,i)->silence(token,false))
                            .setNegativeButton(g.t("laterFive"),(d,i)->silence(token,true)).show();
                        g.frosted(ring);
                        root.postDelayed(()->{if(!isDestroyed()&&token.equals(ringing))checkRing();},left+100);
                    });return;
                }
                engine.handler.post(()->{if(revision==alarmRevision)dismissRing();});
            }catch(Exception problem){engine.notice("storeError");}
        });
    }
    void silence(String token,boolean later){
        Alerts.queue.execute(()->{
            try{if(!engine.family.plan.silence(token,later))engine.notice("alarmFailed");}
            catch(Exception error){engine.notice("alarmFailed");}
            engine.refreshAlerts();
        });
    }
    void talk(String mode){
        if(pending!=null||engine.micStarting||engine.loading||!engine.visible||engine.house.inCall())return;
        long now=SystemClock.elapsedRealtime();
        if(now-lastTap<800)return;
        lastTap=now;
        if(engine.busy){
            if(mode.equals("talk")&&engine.phase.equals("armed"))engine.manual=true;
            return;
        }
        if(!engine.cfg.optBoolean("confirm")){
            if(consent!=null&&consent.isShowing())return;
            Glass g=home==null?new Glass(this):home;
            consent=new AlertDialog.Builder(this,g.dark?android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert).setTitle(g.t("firstUse")).setMessage(g.t("voicePrivacy"))
                .setPositiveButton(g.t("speakNow"),(d,i)->{engine.change("confirm",true);permission(mode);})
                .setNegativeButton(g.t("cancel"),null).show();g.frosted(consent);
        }else permission(mode);
    }
    boolean picking;
    String report;
    void exportReport(String summary){
        try{
            report=summary;
            startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType("text/plain").putExtra(Intent.EXTRA_TITLE,"EGO-check.txt"),96);
        }catch(Exception error){report=null;engine.notice("fileError");}
    }
    public void onBackPressed(){if(home!=null)moveTaskToBack(true);else if(ui!=null)ui.back();else if(ready&&shell!=null)shell.evaluateJavascript("window.egoBack&&window.egoBack()",null);else super.onBackPressed();}
    public void onSaveInstanceState(Bundle b){
        b.putString("p",pending);
        if(!engine.temp&&engine.turns.length()>0&&!engine.stopWhenReady){
            b.putInt("task",getTaskId());b.putInt("boot",Alerts.device(this).boot());b.putString("resume",engine.session);
        }
        super.onSaveInstanceState(b);
    }
    public void onDestroy(){
        closeFamily();dismissRing();if(consent!=null)consent.dismiss();
        if(home!=null)home.dismiss();
        ready=false;boolean owner=engine.ui.get()==this;engine.detach(this);
        if(ui!=null){ui.destroy();ui=null;}
        if(owner&&isFinishing()&&!isChangingConfigurations())engine.freshAfterRemoval();
        if(shell!=null){shell.removeJavascriptInterface("EgoHost");root.removeView(shell);shell.destroy();shell=null;}
        super.onDestroy();
    }
    void deliver(JSONObject event){
        if(!ready)return;
        if(event.has("id")&&"restore".equals(str(event,"type"))&&!engine.session.equals(str(event,"id")))return;
        if("session".equals(str(event,"type"))&&parked!=null&&!engine.session.equals(str(parked,"id")))parked=null;
        if("alarms".equals(str(event,"type"))){
            refreshPanel();if(home==null){checkRing();return;}
        }
        if(home!=null){home.receive(event);return;}
        if(ui!=null){ui.receive(event);return;}
        if(shell==null)return;
        String text=event.toString().replace("\u2028","\\u2028").replace("\u2029","\\u2029");
        shell.evaluateJavascript("window.egoReceive&&window.egoReceive("+text+")",null);
    }
    final class Bridge{
        final WebView owner;
        Bridge(WebView owner){this.owner=owner;}
        @JavascriptInterface public void post(String data){
            if(data==null||data.length()>550000)return;
            JSONObject cmd=read(data);
            runOnUiThread(()->{if(!isDestroyed()&&shell==owner){
                try{dispatch(cmd);}catch(Exception e){engine.notice(Engine.error(e));}
            }});
        }
    }
    void dispatch(JSONObject cmd)throws Exception{
        String op=str(cmd,"op"),v=str(cmd,"value"),lang=engine.lang();
        switch(op){
            case "init":ready=true;fullSnapshot();theme();checkRing();return;
            case "back":leaveChat();return;
            case "chooseLayout":openFromWeb("homeMode",cmd);return;
            case "familyPanel":openFromWeb("home",cmd);return;
            case "replayLast":if(engine.session.equals(str(cmd,"id")))engine.replayLast();return;
            case "haptic":if(engine.cfg.optBoolean("haptic",true))root.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);return;
            case "renderer":engine.vault.p.edit().putBoolean("nativeView",v.equals("native")).apply();recreate();return;
            case "pick":pick(v);return;
            case "detach":engine.clearFile();return;
            case "editKey":keyDialog();return;
            case "balance":engine.balance(null);return;
            case "diagnose":engine.diagnose();return;
            case "weatherPreview":engine.previewWeather();return;
            case "removeKey":engine.balance("");return;
            case "portal":startActivity(new Intent(this,Portal.class).putExtra("keys",v.equals("keys")).putExtra("lang",lang));return;
            case "browser":external("https://platform.deepseek.com/");return;
            case "price":external("https://api-docs.deepseek.com/"+(lang.equals("zh")?"zh-cn/":"")+"quick_start/pricing/");return;
            case "settings":engine.change(str(cmd,"key"),cmd.opt("value"));if(str(cmd,"key").equals("theme"))theme();return;
            case "refresh":engine.snapshot();return;
            case "history":engine.history(v,str(cmd,"id"),str(cmd,"name"));return;
            case "select":engine.select(v);return;
            case "more":engine.openOlder(cmd.optInt("end"));return;
            case "new":engine.startNew();return;
            case "send":engine.submit(v,cmd.optInt("replace",-1));return;
            case "stop":engine.stop();return;
            case "copy":getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("EGO",v));engine.notice("copied");return;
            case "share":if(!v.isEmpty())startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,v),"EGO"));return;
            case "read":if(engine.session.equals(str(cmd,"id")))engine.speakTurn(cmd.optInt("index",-1));return;
            case "preview":engine.voiceSample(false);return;
            case "resetWake":if(!engine.busy){if(engine.personal())deleteFile("mine.bin");engine.settings();}return;
            case "sample":engine.voiceSample(true);return;
            case "mic":
                if(!v.matches("talk|train|dictate|wake"))return;
                if(engine.busy||engine.micStarting||engine.loading){engine.notice("busy");return;}
                engine.phrase=ell(str(cmd,"phrase"),36);
                permission(v);return;
            case "openRef":
                JSONObject row=engine.turns.optJSONObject(cmd.optInt("index",-1));
                if(row==null)return;JSONObject ref=arr(row,"refs").optJSONObject(cmd.optInt("ref",-1));
                if(ref!=null)external(str(ref,"url"));return;
        }
    }
    void external(String url){
        try{
            Uri u=Uri.parse(url);if(!"https".equals(u.getScheme())&&!"http".equals(u.getScheme()))return;
            if(u.getHost()==null||u.getUserInfo()!=null)return;
            startActivity(new Intent(Intent.ACTION_VIEW,u).addCategory(Intent.CATEGORY_BROWSABLE));
        }catch(Exception e){engine.notice("browserMissing");}
    }
    void permission(String mode){
        pending=mode;
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},71);return;
        }
        if(mode.equals("wake")&&Build.VERSION.SDK_INT>=33&&!engine.vault.p.getBoolean("notifyAsked",false)&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=0){
            engine.vault.p.edit().putBoolean("notifyAsked",true).apply();requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},72);return;
        }
        pending=null;engine.micStarting=true;
        try{startForegroundService(new Intent(this,Ear.class).setAction(mode));}
        catch(Exception e){engine.micStarting=false;engine.notice("micError");}
    }
    public void onRequestPermissionsResult(int req,String[] perms,int[] result){
        super.onRequestPermissionsResult(req,perms,result);
        if(req==75){
            boolean grant=checkSelfPermission(Manifest.permission.CALL_PHONE)==0;
            engine.vault.p.edit().putBoolean("directCall",grant).apply();
            refreshPanel();return;
        }
        if(req!=71&&req!=72){refreshPanel();return;}
        if(pending==null)return;
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=0){pending=null;engine.notice("permission");return;}
        permission(pending);
    }
    void keyDialog(){
        String l=engine.lang();
        EditText edit=new EditText(this);
        edit.setSingleLine(true);edit.setSaveEnabled(false);edit.setHint("sk-…");
        edit.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        edit.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        edit.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        boolean dark=engine.cfg.optString("theme").equals("dark")||engine.cfg.optString("theme").equals("auto")&&(getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;
        int margin=Math.round(22*getResources().getDisplayMetrics().density);
        LinearLayout p=new LinearLayout(this);p.setPadding(margin,margin,margin,0);p.addView(edit,new LinearLayout.LayoutParams(-1,-2));
        edit.setTextColor(dark?Color.WHITE:0xff132038);edit.setHintTextColor(dark?0xffa7b4cc:0xff6b7794);
        AlertDialog dialog=new AlertDialog.Builder(this,dark?android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert)
            .setTitle("DeepSeek API Key").setMessage(choose(l,"粘贴开放平台密钥。验证成功后，将使用 Android 密钥库加密保存在这台设备。","ئوچۇق سۇپىدىكى ئاچقۇچنى چاپلاڭ. دەلىللەنگەندىن كېيىن بۇ ئۈسكۈنىدە شىفىرلىنىپ ساقلىنىدۇ.","Paste your platform key. After verification it is encrypted on this device with Android Keystore."))
            .setView(p).setPositiveButton(choose(l,"验证并保存","دەلىللەپ ساقلاش","Verify & save"),null)
            .setNegativeButton(choose(l,"取消","بىكار قىلىش","Cancel"),null).create();
        dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        dialog.show();new Glass(this).frosted(dialog);dialog.getButton(-1).setOnClickListener(v->{
            String value=edit.getText().toString().trim();
            if(!value.matches("[a-zA-Z0-9._-]{12,256}")){edit.setError(choose(l,"请检查密钥格式","ئاچقۇچنى تەكشۈرۈڭ","Check the key format"));return;}
            edit.setText("");dialog.dismiss();engine.balance(value);
        });
    }
    void pick(String kind){
        Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType(kind.equals("image")?"image/*":"text/*");
        try{picking=true;startActivityForResult(intent,kind.equals("image")?91:92);}catch(Exception e){picking=false;engine.notice("fileError");}
    }
    protected void onActivityResult(int req,int code,Intent data){
        super.onActivityResult(req,code,data);if(req==91||req==92)picking=false;
        if(req==96){
            String text=report;report=null;
            if(code==RESULT_OK&&text!=null&&data!=null&&data.getData()!=null){
                Uri uri=data.getData();if(!"content".equals(uri.getScheme()))return;
                engine.local.execute(()->{
                    try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
                        out.write(text.getBytes(java.nio.charset.StandardCharsets.UTF_8));engine.notice("settingSaved");
                    }catch(Exception ex){engine.notice("fileError");}
                });
            }
            return;
        }
        if(code!=RESULT_OK||data==null||data.getData()==null||(req!=91&&req!=92))return;
        Uri uri=data.getData();if(!"content".equals(uri.getScheme()))return;
        int serial=engine.generation;
        engine.local.execute(()->{
            try{
                String title=req==91?"Image":"Text";
                try(Cursor cur=getContentResolver().query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
                    if(cur!=null&&cur.moveToFirst()&&cur.getString(0)!=null)title=ell(cur.getString(0),48);
                }
                byte[] raw;
                try(InputStream in=getContentResolver().openInputStream(uri);ByteArrayOutputStream o=new ByteArrayOutputStream()){
                    byte[] b=new byte[32768];for(int n;(n=in.read(b))!=-1;){
                        if(o.size()+n>(req==91?16000000:400000))throw new Deep.Fail("tooLarge");
                        o.write(b,0,n);
                    }raw=o.toByteArray();
                }
                String image="",txt="";
                if(req==91){
                    BitmapFactory.Options opt=new BitmapFactory.Options();opt.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(raw,0,raw.length,opt);
                    if(opt.outWidth<1||opt.outHeight<1)throw new IOException();
                    opt.inJustDecodeBounds=false;opt.inSampleSize=1;
                    while(Math.max(opt.outWidth,opt.outHeight)/opt.inSampleSize>1700)opt.inSampleSize*=2;
                    Bitmap bm=BitmapFactory.decodeByteArray(raw,0,raw.length,opt);
                    ByteArrayOutputStream b=new ByteArrayOutputStream();
                    if(bm==null||!bm.compress(Bitmap.CompressFormat.JPEG,87,b))throw new IOException();
                    bm.recycle();image=Base64.encodeToString(b.toByteArray(),Base64.NO_WRAP);
                }else{
                    txt=new String(raw,"UTF-8");if(txt.contains("\u0000")||txt.trim().isEmpty())throw new IOException();
                }
                if(engine.generation!=serial||engine.busy)return;
                engine.image=image;engine.clipText=txt;engine.imageLabel=title;
                engine.send(o("type","file","name",title,"picture",req==91));
            }catch(Throwable e){engine.notice(e instanceof Deep.Fail?"tooLarge":"fileError");}
        });
    }
}
