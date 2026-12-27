package top.dana.voice;
import android.app.*;
import android.net.*;
import android.content.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import android.webkit.*;
import static top.dana.voice.J.*;

/** Official website. No app bridge, no injected script and no access to user cookies. */
public final class Portal extends Activity {
    WebView site;
    String lang,home;
    LinearLayout root;
    ProgressBar bar;
    boolean failed;
    int foreground,background;
    void browser(){
        try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(home)).addCategory(Intent.CATEGORY_BROWSABLE));}
        catch(Exception e){Toast.makeText(this,choose(lang,"未安装浏览器","توركۆرگۈچ تېپىلمىدى","No browser available"),1).show();}
    }
    void fallback(){
        if(failed||isDestroyed())return;failed=true;
        if(site!=null){
            WebView old=site;site=null;root.removeView(old);
            try{old.destroy();}catch(RuntimeException ignored){}
        }
        bar.setVisibility(View.GONE);
        TextView notice=new TextView(this);notice.setTextSize(17);
        notice.setTextColor(foreground);notice.setGravity(Gravity.CENTER);
        int margin=Math.round(24*getResources().getDisplayMetrics().density);
        notice.setPadding(margin,margin,margin,margin);
        notice.setText(choose(lang,"系统网页组件无法打开开放平台。可用浏览器访问官方网页，再返回 EGO 粘贴密钥。","سىستېما تور بېتىنى ئاچالمىدى. توركۆرگۈچتە رەسمىي تور بېتىنى ئېچىڭ، ئاندىن EGO غا قايتىپ ئاچقۇچنى چاپلاڭ.","The system WebView could not open the platform. Use the official site in a browser, then return to EGO to paste your key."));
        root.addView(notice,new LinearLayout.LayoutParams(-1,-2));
        Button next=new Button(this);next.setAllCaps(false);next.setText(choose(lang,"在浏览器中打开","توركۆرگۈچتە ئېچىش","Open in browser"));
        next.setOnClickListener(v->browser());LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);params.setMargins(margin,0,margin,0);root.addView(next,params);
    }
    boolean safe(Uri u){
        return u!=null&&"https".equals(u.getScheme())&&u.getUserInfo()==null&&(u.getPort()==-1||u.getPort()==443)&&
          ("platform.deepseek.com".equals(u.getHost())||"accounts.deepseek.com".equals(u.getHost())||"auth.deepseek.com".equals(u.getHost()));
    }
    public void onCreate(android.os.Bundle saved){
        super.onCreate(saved);lang=getIntent().getStringExtra("lang");if(lang==null)lang="zh";
        home="https://platform.deepseek.com/"+(getIntent().getBooleanExtra("keys",false)?"api_keys":"");
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        String theme=str(Engine.get(this).cfg,"theme");
        boolean dark="dark".equals(theme)||"auto".equals(theme)&&(getResources().getConfiguration().uiMode&48)==32;
        background=dark?0xff151928:0xfff4f6ff;foreground=dark?0xffedf2ff:0xff182238;
        getWindow().setStatusBarColor(background);getWindow().getDecorView().setSystemUiVisibility(dark?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        int d=Math.round(getResources().getDisplayMetrics().density*10);
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(background);
        root.setFitsSystemWindows(true);root.setLayoutDirection(lang.equals("ug")?View.LAYOUT_DIRECTION_RTL:View.LAYOUT_DIRECTION_LTR);
        LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);top.setPadding(d,d,d,d);top.setBackgroundColor(background);
        TextView close=new TextView(this);close.setText("  ×  ");close.setTextSize(28);close.setTextColor(foreground);close.setOnClickListener(v->finish());
        close.setContentDescription(choose(lang,"关闭","تاقاش","Close"));
        top.addView(close);TextView label=new TextView(this);label.setTextColor(foreground);label.setTextSize(14);label.setGravity(Gravity.CENTER);
        label.setText("platform.deepseek.com");top.addView(label,new LinearLayout.LayoutParams(0,-2,1));
        TextView open=new TextView(this);open.setText("  ↗  ");open.setTextColor(dark?0xff9bc6ff:0xff3349af);open.setTextSize(23);open.setOnClickListener(v->browser());
        open.setContentDescription(choose(lang,"在浏览器中打开","توركۆرگۈچتە ئېچىش","Open in browser"));
        top.addView(open);root.addView(top);
        bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);root.addView(bar,new LinearLayout.LayoutParams(-1,Math.max(2,d/4)));
        setContentView(root);
        try{site=new WebView(this);}catch(RuntimeException|LinkageError ex){fallback();return;}
        root.addView(site,new LinearLayout.LayoutParams(-1,0,1));
        WebSettings s=site.getSettings();s.setAllowFileAccess(false);s.setAllowContentAccess(false);
        s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setSupportMultipleWindows(false);
        site.setWebChromeClient(new WebChromeClient(){
            public void onProgressChanged(WebView w,int n){bar.setProgress(n);bar.setVisibility(n<100?View.VISIBLE:View.GONE);}
        });
        site.setWebViewClient(new WebViewClient(){
            public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){
                if(!r.isForMainFrame()||safe(r.getUrl()))return false;
                Toast.makeText(Portal.this,choose(lang,"其他登录方式请使用右上角的浏览器","باشقا كىرىش ئۇسۇلى ئۈچۈن توركۆرگۈنى ئېچىڭ","For other providers use the browser arrow"),1).show();return true;
            }
            public void onPageFinished(WebView w,String url){Uri u=Uri.parse(url);if(safe(u))label.setText(u.getHost());flushCookies();}
            public boolean onRenderProcessGone(WebView w,RenderProcessGoneDetail d){if(site==w)fallback();return true;}
            public void onReceivedError(WebView w,WebResourceRequest request,WebResourceError error){
                if(request.isForMainFrame())root.post(()->{if(site==w)fallback();});
            }
        });
        site.loadUrl(home);
    }
    public void onBackPressed(){if(site!=null&&site.canGoBack())site.goBack();else finish();}
    void flushCookies(){if(site!=null)try{CookieManager.getInstance().flush();}catch(RuntimeException ignored){}}
    public void onPause(){flushCookies();super.onPause();}
    public void onDestroy(){if(site!=null){root.removeView(site);site.stopLoading();site.destroy();site=null;}super.onDestroy();}
}
