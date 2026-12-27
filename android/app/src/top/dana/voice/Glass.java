package top.dana.voice;
import android.content.res.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.text.*;
import android.util.TypedValue;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.util.*;
import static top.dana.voice.J.*;

/** Native surfaces share the same local text catalog, icons and voice engine as the web renderer. */
class Glass {
    final Main a;
    final Engine e;
    final float density;
    final Typeface uy;
    static final int FULL=-1, WRAP=-2, CENTER=Gravity.CENTER, START=Gravity.START;
    final Map<String,String[]> catalog=new HashMap<>();
    final Map<String,Integer> icons=new HashMap<>();
    boolean rtl,dark;
    int ink,muted,accent,edge,soft,bubble,card,paper,active,boldInk,contrast,danger,unit;
    int width,height;
    String lang;
    Glass(Main host){
        a=host;e=a.engine;density=a.getResources().getDisplayMetrics().density;
        uy=Typeface.createFromAsset(a.getAssets(),"web/arabic.ttf");
        try(BufferedReader r=new BufferedReader(new InputStreamReader(a.getAssets().open("web/lang.js"),"UTF-8"))){
            for(String s;(s=r.readLine())!=null;){
                if(s.startsWith("\u0060"))s=s.substring(1);
                String[] fields=s.split("\\|",-1);
                if(fields.length==4)catalog.put(fields[0],fields);
            }
        }catch(Exception ignored){}
        palette();
    }
    void palette(){
        Configuration conf=a.getResources().getConfiguration();lang=e.lang();rtl=lang.equals("ug");
        width=conf.screenWidthDp;height=conf.screenHeightDp;
        String choice=str(e.cfg,"theme");
        dark=choice.equals("dark")||choice.equals("auto")&&(conf.uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;
        ink=dark?0xfff5f8ff:0xff0b1b33;muted=dark?0xffc6d4eb:0xff415571;
        accent=dark?0xffa5d6ff:0xff064faa;edge=dark?0x52e4eaff:0xf8ffffff;
        soft=dark?0x16d8deff:0x126d83af;bubble=dark?0xff26334f:0xffe6eefc;
        active=dark?0xff2b426e:0xffdeebff;paper=dark?0xff161927:0xfff5f8ff;
        card=dark?0xe1272e42:0xdcffffff;boldInk=dark?0xffeff3ff:0xff18203a;
        contrast=dark?0xff171d2a:0xffffffff;danger=dark?0xffff9eae:0xffad2b43;
        unit=e.cfg.optInt("font",17);
    }
    String t(String key){
        String[] s=catalog.get(key);return s==null?key:s[rtl?2:lang.equals("en")?3:1];
    }
    String first(String key,String other){String s=str(e.cfg,key);return s.isEmpty()?other:s;}
    String stage(String key){return t(key.equals("search")?"searching":key.equals("answer")?"fetch":key);}
    int d(float dp){return Math.round(dp*density);}
    int dim(int u){return u<0?u:d(u);}
    int dir(){return rtl?View.LAYOUT_DIRECTION_RTL:View.LAYOUT_DIRECTION_LTR;}
    LinearLayout line(boolean vertical){
        LinearLayout l=new LinearLayout(a);l.setOrientation(vertical?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
        if(!vertical)l.setGravity(Gravity.CENTER_VERTICAL|START);
        return l;
    }
    LinearLayout col(){return line(true);}
    LinearLayout row(){return line(false);}
    <T extends View> T putView(LinearLayout box,T child,int w,int h,float weight){
        box.addView(child,new LinearLayout.LayoutParams(dim(w),dim(h),weight));return child;
    }
    <T extends View> T add(LinearLayout box,T child,int w,int h){return putView(box,child,w,h,0);}
    <T extends View> T add(LinearLayout box,T child){return add(box,child,FULL,WRAP);}
    void gap(LinearLayout l,int dp){add(l,new Space(a),dp,dp);}
    void grow(LinearLayout l){putView(l,new Space(a),0,0,1);}
    void pad(View v,int h,int top,int bottom){v.setPadding(d(h),d(top),d(h),d(bottom));}
    void pad(View v,int h,int vertical){pad(v,h,vertical,vertical);}
    void show(View v,boolean on){v.setVisibility(on?View.VISIBLE:View.GONE);}
    GradientDrawable surface(int color,float radius,boolean stroke){
        GradientDrawable bg=new GradientDrawable();bg.setColor(color);bg.setCornerRadius(d(radius));
        if(stroke)bg.setStroke(Math.max(1,d(.8f)),edge);
        return bg;
    }
    void skin(View v,int color,float radius,boolean glossy){
        if(glossy){liquid(v,radius,false,color==card?0:color);return;}
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(dark?0x32ffffff:0x1b2c62ce),surface(color,radius,false),surface(Color.WHITE,radius,false)));
    }
    void glass(View v,float radius,boolean dense){liquid(v,radius,dense,0);}
    void liquid(View v,float radius,boolean dense,int tint){
        Liquid shape=new Liquid(d(radius),density,dark,dense,tint);
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(dark?0x2affffff:0x1b2c62ce),shape,surface(Color.WHITE,radius,false)));
        v.setElevation(d(dense?5:3));
        if(android.os.Build.VERSION.SDK_INT>=28){
            v.setOutlineAmbientShadowColor(0x49587fae);v.setOutlineSpotShadowColor(0x695476a6);
        }
    }
    void frosted(android.app.Dialog dialog){
        Window w=dialog.getWindow();
        if(w!=null){
            w.setBackgroundDrawable(new Liquid(d(28),density,dark,true,0));
            w.setDimAmount(dark?.46f:.24f);
            w.getDecorView().setLayoutDirection(dir());
        }
    }
    ImageView badge(String icon){
        int tint;
        switch(icon){
            case "profile":case "chat":case "voice":tint=0xff156cd8;break;
            case "sound":case "mic":case "trash":tint=0xffd93259;break;
            case "appearance":case "sliders":case "pro":tint=0xff7750d0;break;
            case "history":case "flash":case "key":tint=0xffbd6004;break;
            case "check":case "radio":case "plus":case "chart":tint=0xff048768;break;
            case "settings":case "lock":case "info":tint=0xff576983;break;
            default:tint=0xff007aaa;
        }
        ImageView mark=symbol(icon,Color.WHITE,19);pad(mark,5,5);
        mark.setBackground(new Liquid(d(9),density,dark,true,tint));
        return mark;
    }
    void on(View view,String desc,Runnable cb){
        if(!desc.isEmpty())view.setContentDescription(desc);
        view.setOnClickListener(v->{
            if(e.cfg.optBoolean("haptic"))v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            cb.run();
        });
        view.setFocusable(true);
    }
    TextView text(String s,float size,int color,boolean strong){
        TextView v=new TextView(a);
        v.setTextColor(color);v.setText(s);v.setTextSize(TypedValue.COMPLEX_UNIT_DIP,size);
        v.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);v.setGravity(START|Gravity.CENTER_VERTICAL);
        v.setIncludeFontPadding(false);
        if(Pronounce.ug(s)){v.setTypeface(uy,strong?Typeface.BOLD:Typeface.NORMAL);v.setLineSpacing(d(1),1.08f);v.setIncludeFontPadding(true);}
        else if(strong)v.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        return v;
    }
    TextView center(String s,float size,int color,boolean strong){
        TextView v=text(s,size,color,strong);v.setGravity(CENTER);return v;
    }
    void ellipsis(TextView v){v.setSingleLine(true);v.setEllipsize(TextUtils.TruncateAt.END);}
    ImageView symbol(String name,int color,int size){
        ImageView v=new ImageView(a);setIcon(v,name,color,size);return v;
    }
    void setIcon(ImageView view,String name,int color,int size){
        Integer id=icons.get(name);
        if(id==null){id=a.getResources().getIdentifier("i_"+name,"drawable",a.getPackageName());icons.put(name,id);}
        Drawable icon=a.getDrawable(id==0?R.drawable.i_info:id);
        if(icon!=null){
            icon=icon.mutate();icon.setTint(color);
            icon.setAutoMirrored(name.equals("back")||name.equals("arrow"));
            Drawable fixed=new InsetDrawable(icon,0);
            view.setImageDrawable(fixed);
        }
        view.setScaleType(ImageView.ScaleType.FIT_CENTER);
        view.setMinimumWidth(d(size));view.setMinimumHeight(d(size));
        view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    ImageView button(String icon,String label,int color,int background,int side,int imageSize,Runnable action){
        ImageView b=symbol(icon,color,imageSize);
        if(background!=0)skin(b,background,side/2f,background==card);
        else skin(b,Color.TRANSPARENT,side/2f,false);
        int space=Math.max(0,(d(side)-d(imageSize))/2);
        b.setPadding(space,space,space,space);b.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        on(b,t(label),action);return b;
    }
    ImageView orb(){ImageView v=new ImageView(a);v.setImageResource(R.drawable.orb);v.setScaleType(ImageView.ScaleType.FIT_CENTER);return v;}
    LinearLayout pill(String icon,String label,int color,int bg,int iconSize,float size,int horizontal,Runnable tap){
        LinearLayout r=row();r.setGravity(CENTER);
        if(icon!=null){add(r,symbol(icon,color,iconSize),iconSize,iconSize);if(label!=null)gap(r,5);}
        if(label!=null){TextView b=add(r,center(label,size,color,false),WRAP,WRAP);ellipsis(b);}
        skin(r,bg,24,bg==card);pad(r,horizontal,0);on(r,label==null?"":label,tap);return r;
    }
    int naturalWidth(View v){
        int spec=View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED);
        v.measure(spec,spec);return v.getMeasuredWidth();
    }
    void closeKeyboard(){
        View focus=a.getCurrentFocus();if(focus!=null){a.getSystemService(InputMethodManager.class).hideSoftInputFromWindow(focus.getWindowToken(),0);focus.clearFocus();}
    }
    void focus(EditText field){
        field.requestFocus();field.setSelection(field.length());
        field.post(()->a.getSystemService(InputMethodManager.class).showSoftInput(field,InputMethodManager.SHOW_IMPLICIT));
    }
    EditText field(String hint,int max,boolean single){
        EditText v=new EditText(a);v.setTextColor(ink);v.setTextSize(TypedValue.COMPLEX_UNIT_DIP,unit);
        v.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);v.setBackground(null);v.setHint(hint);v.setHintTextColor(muted);
        v.setContentDescription(hint);v.setSingleLine(single);v.setGravity(START|Gravity.CENTER_VERTICAL);v.setSaveEnabled(false);
        v.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        v.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});
        v.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING|EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        v.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS|(single?0:InputType.TYPE_TEXT_FLAG_MULTI_LINE));
        v.setMinLines(1);v.setMaxLines(single?1:5);
        if(rtl)v.setTypeface(uy);
        return v;
    }
    void command(String op){command(op,"");}
    void command(String op,String value){dispatch(o("op",op,"value",value));}
    void dispatch(JSONObject data){
        try{a.dispatch(data);}catch(Exception ex){e.notice(Engine.error(ex));}
    }
    void toast(String key){Toast.makeText(a,t(key),Toast.LENGTH_SHORT).show();}
    void setting(String key,Object value){
        if(key.equals("web")&&Boolean.TRUE.equals(value)&&"pro".equals(str(e.cfg,"model")))toast("webFlash");
        dispatch(o("op","settings","key",key,"value",value));
    }
    static String price(long units){
        if(units==0)return "¥0.00";
        String s=String.format(Locale.US,units>=100000000?"%.3f":units<10000?"%.8f":"%.5f",units/100000000.);
        return "¥"+s.replaceAll("(\\.\\d\\d\\d*?)0+$","$1");
    }
    static String num(long n){return String.format(Locale.US,"%,d",n);}
    static String name(String m){return m.contains("flash")?"Flash":m.contains("pro")?"Pro":m;}
    class Backdrop extends View {
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        Shader base,cold,air,sea,frost;
        final Path wave=new Path(),swell=new Path();
        Backdrop(){super(a);}
        protected void onSizeChanged(int w,int h,int oldW,int oldH){
            if(h==0||w==0)return;
            Shader.TileMode clamp=Shader.TileMode.CLAMP;
            base=new LinearGradient(0,0,w*.54f,h,dark?new int[]{0xff091426,0xff0d2242,0xff14142c}:
                new int[]{0xffe7f2ff,0xfff5f9ff,0xffe6ebff},null,clamp);
            float r=Math.max(w*.85f,h*.55f);
            cold=new RadialGradient(w*.03f,h*.31f,r,dark?0x99316dc0:0xa679c8ff,0x002c9eff,clamp);
            air=new RadialGradient(w*1.04f,h*.73f,r,dark?0x8d6041b5:0x939b94ff,0x007161ff,clamp);
            sea=new RadialGradient(w*.06f,h*.99f,r*.85f,dark?0x6341b4ce:0x947ce4ed,0x0057bbde,clamp);
            frost=new LinearGradient(0,h*.22f,w,h*.84f,dark?0x1388bdff:0x1e477df5,
                 dark?0x064bf9ff:0x4affffff,clamp);
            wave.reset();wave.moveTo(-w*.06f,h*.39f);
            wave.cubicTo(w*.42f,h*.63f,w*.69f,h*.1f,w*1.1f,h*.23f);
            wave.lineTo(w*1.1f,h*1.1f);wave.lineTo(-w*.06f,h*1.1f);wave.close();
            swell.reset();swell.moveTo(-w*.1f,h*.91f);
            swell.cubicTo(w*.26f,h*.56f,w*.53f,h*.91f,w*1.1f,h*.48f);
            swell.lineTo(w*1.1f,h*1.1f);swell.lineTo(-w*.1f,h*1.1f);swell.close();
        }
        protected void onDraw(Canvas c){
            paint.setStyle(Paint.Style.FILL);paint.setColor(Color.WHITE);
            paint.setShader(base);c.drawPaint(paint);
            paint.setShader(cold);c.drawPaint(paint);
            paint.setShader(air);c.drawPaint(paint);
            paint.setShader(sea);c.drawPaint(paint);
            paint.setShader(frost);c.drawPath(wave,paint);c.drawPath(swell,paint);
            paint.setShader(null);paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(density*.88f);paint.setColor(dark?0x25ffffff:0x91ffffff);
            c.drawPath(wave,paint);c.drawPath(swell,paint);
        }
    }
    static class Changed implements TextWatcher{
        final Runnable changed;
        Changed(Runnable r){changed=r;}
        public void beforeTextChanged(CharSequence s,int a,int b,int c){}
        public void afterTextChanged(Editable e){changed.run();}
        public void onTextChanged(CharSequence s,int start,int before,int count){}
    }
}
