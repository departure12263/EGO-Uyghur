package top.dana.voice;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/**
 * A light-transmitting native surface. Shaders are allocated at layout time, never
 * per audio frame. The inner bevel runs in the opposite direction to the rim.
 */
final class Liquid extends Drawable {
    private final RectF rect=new RectF(), inset=new RectF();
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.DITHER_FLAG);
    private final float round,density;
    private final boolean dark,dense;
    private final int tint;
    private int opacity=255;
    private Shader body,edge,bevel,sheen;
    private float r,hair;
    Liquid(float radius,float density,boolean night,boolean solid,int tint){
        round=radius;this.density=density;dark=night;dense=solid;this.tint=tint;
    }
    private static int mix(int a,int b,float t){
        return Color.argb(Color.alpha(a), (int)(Color.red(a)*(1-t)+Color.red(b)*t),
             (int)(Color.green(a)*(1-t)+Color.green(b)*t),(int)(Color.blue(a)*(1-t)+Color.blue(b)*t));
    }
    @Override protected void onBoundsChange(Rect bounds){
        if(bounds.isEmpty())return;
        float w=bounds.width(),h=bounds.height(),x=bounds.left,y=bounds.top;
        r=Math.min(round,Math.min(w,h)*.5f);
        hair=Math.max(1,density*.92f);
        rect.set(bounds);rect.inset(hair*.5f,hair*.5f);
        inset.set(rect);inset.inset(hair*1.25f,hair*1.25f);
        Shader.TileMode clamp=Shader.TileMode.CLAMP;
        int[] shades;
        if(tint!=0){
            shades=new int[]{mix(tint,0xffffffff,.21f),tint,mix(tint,0xff06356c,.14f)};
        }else if(dark){
            shades=dense?new int[]{0xf436425c,0xef182235,0xf1222e44}:new int[]{0xbc596e8d,0x9a17243e,0xbb303f5d};
        }else{
            shades=dense?new int[]{0xf5ffffff,0xe2f8fbff,0xe9f2f7ff}:new int[]{0xdfffffff,0x86faffff,0xbdddeaff};
        }
        body=new LinearGradient(x,y,x+w*.12f,y+h,shades,new float[]{0,.5f,1},clamp);
        edge=new LinearGradient(x,y,x+w*.45f,y+h,
            dark||tint!=0?new int[]{0xcaffffff,0x47e5f1ff,0x186792ed,0x38bcdcff,0x9fffffff}:
                    new int[]{0xffffffff,0xf0ffffff,0x497494cf,0xaee4f5ff,0xffffffff},
            new float[]{0,.23f,.54f,.78f,1},clamp);
        bevel=new LinearGradient(x,y,x,y+h,new int[]{dark?0x42ffffff:0x96ffffff,0x00ffffff,0x00ffffff,
                dark?0x302e496b:0x2680a3d5,dark?0x57b7dcff:0x85ffffff},new float[]{0,.17f,.62f,.93f,1},clamp);
        sheen=new RadialGradient(x+w*.18f,y-h*.32f,Math.max(w*.49f,h*.67f),
            tint!=0?0x24ffffff:dark?0x16ddf7ff:0x41ffffff,0x00ffffff,clamp);
    }
    @Override public void draw(Canvas canvas){
        if(body==null||rect.isEmpty())return;
        paint.setAlpha(opacity);paint.setStyle(Paint.Style.FILL);paint.setShader(body);
        canvas.drawRoundRect(rect,r,r,paint);
        paint.setShader(sheen);canvas.drawRoundRect(rect,r,r,paint);
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(hair*1.65f);paint.setShader(bevel);
        if(!inset.isEmpty())canvas.drawRoundRect(inset,Math.max(0,r-hair),Math.max(0,r-hair),paint);
        paint.setStrokeWidth(hair);paint.setShader(edge);canvas.drawRoundRect(rect,r,r,paint);
    }
    @Override public void getOutline(Outline out){
        out.setRoundRect(getBounds(),r);out.setAlpha(.76f*opacity/255f);
    }
    @Override public void setAlpha(int alpha){opacity=alpha;invalidateSelf();}
    @Override public int getAlpha(){return opacity;}
    @Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
