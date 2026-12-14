package com.partnerstudio.runtime;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import java.io.InputStream;

final class HomeDesign {
    static final int PAPER=0xfff5f7fc, INK=0xff0b1832;
    static final class Palette {
        final int primary,ink,accent;
        Palette(int rgb){
            primary=rgb|0xff000000;
            ink=Color.luminance(primary)>.179f?Color.BLACK:Color.WHITE;
            int accessible=primary;
            while(Color.luminance(accessible)>.24f)accessible=mix(accessible,Color.BLACK,.12f);
            accent=accessible;
        }
    }
    static int mix(int a,int b,float fraction){
        float left=1-fraction;
        return Color.rgb(Math.round(Color.red(a)*left+Color.red(b)*fraction),
            Math.round(Color.green(a)*left+Color.green(b)*fraction),
            Math.round(Color.blue(a)*left+Color.blue(b)*fraction));
    }
    static int dp(Context c,int n){return Math.round(c.getResources().getDisplayMetrics().density*n);}
    static GradientDrawable round(Context c,int color,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(c,radius));return d;
    }
    static TextView label(Context c,String value,int size,int color,boolean bold){
        TextView v=new TextView(c);v.setText(value);v.setTextSize(size);v.setTextColor(color);
        if(bold)v.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));
        v.setIncludeFontPadding(false);return v;
    }
    static final class Hero extends FrameLayout {
        private final Bitmap scene;
        final int sceneIndex;
        private final Drawable logo;
        private final TextView name;
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        Hero(Context c,String company){
            super(c);setWillNotDraw(false);
            int choice=StudioConfig.get(c).optInt("theme",1)-2;
            Bitmap sheet=null;
            if(choice>=0&&choice<9){
                try(InputStream in=c.getAssets().open("studio-scenes.jpg")){
                    sheet=BitmapFactory.decodeStream(in);
                }catch(Exception ignored){}
            }
            sceneIndex=sheet!=null?choice:-1;
            scene=sheet!=null?sheet:HomeScene.decode();
            Bitmap image=null;
            try(InputStream in=c.getAssets().open("studio-logo.png")){
                image=BitmapFactory.decodeStream(in);
            }catch(Exception ignored){}
            logo=image==null?c.getApplicationInfo().loadIcon(c.getPackageManager()):
                new BitmapDrawable(c.getResources(),image);
            name=label(c,company,27,Color.WHITE,true);
            name.setMaxLines(3);name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            name.setAutoSizeTextTypeUniformWithConfiguration(14,28,1,android.util.TypedValue.COMPLEX_UNIT_SP);
            name.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);
            addView(name);
        }
        @Override protected void onMeasure(int w,int h){
            int width=MeasureSpec.getSize(w);
            int height=Math.round(width*1.17f);
            name.measure(MeasureSpec.makeMeasureSpec(Math.round(width*.68f),MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(Math.round(width*.225f),MeasureSpec.EXACTLY));
            setMeasuredDimension(width,height);
        }
        @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
            int x=Math.round(getWidth()*.266f);
            int y=Math.round(getWidth()*.1f);
            name.layout(x,y,x+name.getMeasuredWidth(),y+name.getMeasuredHeight());
        }
        // All coordinates refer to the same source artwork, independent of device density.
        private void mark(Canvas c,float x,float y,float width,float height,float skew,float squeeze,int alpha){
            float iw=Math.max(1,logo.getIntrinsicWidth()),ih=Math.max(1,logo.getIntrinsicHeight());
            float k=Math.min(width/(iw*squeeze),height/ih);
            c.save();c.translate(x,y);c.skew(0,skew);c.scale(k*squeeze,k);
            c.translate(-iw/2,-ih/2);
            logo.setBounds(0,0,(int)iw,(int)ih);logo.setAlpha(alpha);logo.draw(c);
            c.restore();
        }
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);
            c.save();
            float scale=getWidth()/1122f;
            c.scale(scale,scale);
            float top=1402-getHeight()/scale;
            c.translate(0,-top);
            paint.setAlpha(255);
            if(sceneIndex<0){
                c.drawBitmap(scene,null,new RectF(0,0,1122,1402),paint);
                mark(c,273,1001,147,115,-.012f,.74f,229);
                mark(c,610,1061,116,48,0,.99f,242);
            }else{
                int row=sceneIndex/3,x=(sceneIndex%3)*374+2,y=row*467+2;
                RectF bounds=new RectF(0,top,1122,1402);
                c.drawBitmap(scene,new Rect(x,y,x+370,y+463),bounds,paint);
                paint.setShader(new LinearGradient(0,top,0,top+bounds.height()*.47f,0xae001733,0x00001733,Shader.TileMode.CLAMP));
                c.drawRect(bounds,paint);paint.setShader(null);
                float u=1122f/390f,dy=row==0?0:-10;
                mark(c,132*u,top+(382+dy)*u,65*u,46*u,-.035f,.84f,230);
                mark(c,307*u,top+(398+dy)*u,47*u,19*u,0,1,243);
            }
            float cy=top+238;
            paint.setColor(Color.WHITE);
            c.drawCircle(147,cy,89,paint);
            mark(c,147,cy,164,164,0,1,255);
            paint.setColor(0x99ffffff);paint.setStrokeWidth(2.5f);
            c.drawLine(268,cy-69,268,cy+69,paint);
            c.restore();
        }
    }
    static final class Symbol extends View {
        static final int TICKET=1,CHART=2,ARROW=3,ROUTE=4,PERSON=5,CALENDAR=6,RETURN=7,LINK=8,CHECK=9,BACK=10,SEARCH=11,PIN=12;
        final int type;
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        Symbol(Context c,int type,int color){
            super(c);this.type=type;p.setColor(color);p.setStyle(Paint.Style.STROKE);
            p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeCap(Paint.Cap.ROUND);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);drawSymbol(c,p,type,getWidth(),getHeight());
        }
        static void drawSymbol(Canvas c,Paint p,int type,int width,int height){
            c.save();c.translate(width/2f,height/2f);
            float k=type==ROUTE?Math.min(width/180f,height/32f):Math.min(height,width)/56f;
            c.scale(k,k);p.setStrokeWidth(2.35f);
            if(type==CHECK){
                p.setStrokeWidth(5);c.drawLine(-15,0,-5,10,p);c.drawLine(-5,10,16,-11,p);
            }else if(type==BACK){
                p.setStrokeWidth(4);c.drawLine(-15,0,16,0,p);c.drawLine(-15,0,-3,-12,p);c.drawLine(-15,0,-3,12,p);
            }else if(type==SEARCH){
                c.drawCircle(-4,-4,11,p);c.drawLine(4,4,15,15,p);
            }else if(type==PIN){
                c.drawCircle(0,-5,4,p);Path pin=new Path();pin.moveTo(0,16);pin.cubicTo(-36,-24,36,-24,0,16);c.drawPath(pin,p);
            }else if(type==PERSON){
                c.drawCircle(0,-8,7,p);c.drawArc(new RectF(-14,3,14,26),180,180,false,p);
            }else if(type==CALENDAR){
                c.drawRoundRect(-15,-13,15,15,4,4,p);c.drawLine(-15,-4,15,-4,p);
                for(int i:new int[]{-8,8})c.drawLine(i,-17,i,-9,p);
                c.drawLine(-6,5,-1,10,p);c.drawLine(-1,10,7,2,p);
            }else if(type==RETURN){
                c.drawArc(new RectF(-13,-12,13,14),-145,285,false,p);
                c.drawLine(-11,-6,-12,-16,p);c.drawLine(-11,-6,-2,-7,p);
            }else if(type==LINK){
                c.rotate(-42);c.drawRoundRect(-18,-7,-1,7,6,6,p);c.drawRoundRect(1,-7,18,7,6,6,p);c.drawLine(-7,0,7,0,p);
            }else if(type==TICKET){
                c.rotate(-43);Path ticket=new Path();
                ticket.moveTo(-16,-10);ticket.lineTo(16,-10);ticket.lineTo(16,-3);
                ticket.cubicTo(12,-3,12,3,16,3);ticket.lineTo(16,10);ticket.lineTo(-16,10);
                ticket.lineTo(-16,3);ticket.cubicTo(-12,3,-12,-3,-16,-3);ticket.close();c.drawPath(ticket,p);
                for(int i=-6;i<=6;i+=4)c.drawPoint(5,i,p);
            }else if(type==CHART){
                for(int n=0;n<3;n++)c.drawRoundRect(-14+n*11,4-n*10,-8+n*11,14,1,1,p);
            }else if(type==ARROW){
                p.setStrokeWidth(6);c.drawLine(-7,-15,8,0,p);c.drawLine(8,0,-7,15,p);
            }else{
                p.setStrokeWidth(2);
                for(int side:new int[]{-1,1}){
                    c.drawCircle(side*80,0,4,p);
                    for(int i=20;i<75;i+=7)c.drawPoint(i*side,0,p);
                    c.drawLine(7*side,8,7*side,11,p);
                    c.drawPoint(6*side,4,p);
                }
                c.drawRoundRect(-10,-11,10,8,4,4,p);
                c.drawLine(-10,-7,10,-7,p);c.drawLine(-10,1,10,1,p);
            }
            c.restore();
        }
    }
    static final class Card extends LinearLayout {
        private final TextView subtitle;
        Card(Context c,Palette colors,boolean user,String title,String note,OnClickListener click){
            super(c);setOrientation(HORIZONTAL);setGravity(Gravity.CENTER_VERTICAL);
            int pad=dp(c,15),gap=dp(c,12);
            setPadding(pad,pad,gap,pad);setMinimumHeight(dp(c,88));
            int fg=INK;
            int icon=colors.accent;
            GradientDrawable bg=round(c,Color.WHITE,18);
            bg.setStroke(dp(c,1),mix(Color.WHITE,colors.accent,.30f));
            setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf((fg&0xffffff)|0x27000000),bg,null));
            setElevation(dp(c,3));setFocusable(true);setOnClickListener(click);
            int glyph=user?Symbol.TICKET:Symbol.CHART;
            if(title.startsWith("Hesap"))glyph=Symbol.PERSON;
            else if(title.startsWith("Rezervasyon"))glyph=Symbol.CALENDAR;
            else if(title.startsWith("Bilet iadesi"))glyph=Symbol.RETURN;
            else if(title.startsWith("Açık"))glyph=Symbol.LINK;
            else if(title.startsWith("Bilet satışı"))glyph=Symbol.TICKET;
            Symbol badge=new Symbol(c,glyph,icon);
            badge.setBackground(round(c,mix(Color.WHITE,colors.accent,.13f),12));
            addView(badge,new LayoutParams(dp(c,52),dp(c,52)));
            LinearLayout words=new LinearLayout(c);words.setOrientation(VERTICAL);
            words.setPadding(gap,0,dp(c,4),0);
            words.addView(label(c,title,20,fg,true));
            subtitle=label(c,note,14,0xff435476,false);
            subtitle.setPadding(0,dp(c,4),0,0);words.addView(subtitle);
            addView(words,new LayoutParams(0,-2,1));
            addView(new Symbol(c,Symbol.ARROW,icon),new LayoutParams(dp(c,23),dp(c,23)));
            LayoutParams lp=new LayoutParams(-1,-2);lp.topMargin=dp(c,13);setLayoutParams(lp);
        }
        void note(String value){subtitle.setText(value);}
        @Override public CharSequence getAccessibilityClassName(){return Button.class.getName();}
    }
}
