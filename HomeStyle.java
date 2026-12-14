package com.partnerstudio.runtime;
import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import static com.partnerstudio.runtime.HomeDesign.*;
import org.json.JSONObject;

final class HomeStyle {
    static Palette colors(Context c){
        JSONObject cfg=StudioConfig.get(c);
        int primary=0xff176b56;
        try{primary=Color.parseColor(cfg.optString("color"));}catch(Exception ignored){}
        return new Palette(primary);
    }
    static final class Icon extends Drawable {
        final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG);
        final int type,tint;final boolean badge;
        Icon(Context c,int type,int tint,boolean badge){
            this.type=type;this.tint=tint;this.badge=badge;
            brush.setStrokeJoin(Paint.Join.ROUND);brush.setStrokeCap(Paint.Cap.ROUND);
            int n=dp(c,badge?39:21);setBounds(0,0,n,n);
        }
        @Override public void draw(Canvas canvas){
            Rect r=getBounds();canvas.save();canvas.translate(r.left,r.top);
            if(badge){
                brush.setStyle(Paint.Style.FILL);brush.setColor(mix(Color.WHITE,tint,.13f));
                float rad=r.width()*.24f;canvas.drawRoundRect(0,0,r.width(),r.height(),rad,rad,brush);
            }
            brush.setStyle(Paint.Style.STROKE);brush.setColor(tint);
            Symbol.drawSymbol(canvas,brush,type,r.width(),r.height());canvas.restore();
        }
        public void setAlpha(int a){brush.setAlpha(a);}
        public void setColorFilter(ColorFilter f){brush.setColorFilter(f);}
        public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }
    static int glyph(String label){
        String s=label.toLowerCase(new java.util.Locale("tr","TR"));
        if(s.equals("işlem merkezi")||s.contains("vazgeç")||s.startsWith("geri"))return Symbol.BACK;
        if(s.contains("ekstre")||s.contains("hasılat"))return Symbol.CHART;
        if(s.contains("nereden")||s.contains("nereye")||s.contains("şube"))return Symbol.PIN;
        if(s.contains("tarih")||s.contains("başlangıç")||s.contains("bitiş")||s.contains("yıl")||s.isEmpty())return Symbol.CALENDAR;
        if(s.contains("kaydet")||s.contains("onay")||s.contains("tamamla"))return Symbol.CHECK;
        if(s.contains("kontrol")||s.contains("güncelle")||s.contains("iade"))return Symbol.RETURN;
        if(s.contains("ara")||s.contains("getir")||s.contains("bul"))return Symbol.SEARCH;
        if(s.contains("hesap")||s.contains("yolcu"))return Symbol.PERSON;
        return Symbol.TICKET;
    }
    static void button(Button b,Palette p,boolean action){
        Context c=b.getContext();int x=dp(c,12),y=dp(c,11);
        boolean chosen=b.isSelected();
        b.setBackgroundTintList(null);
        GradientDrawable bg=round(c,Color.WHITE,16);
        bg.setStroke(dp(c,chosen?2:1),chosen?p.accent:mix(Color.WHITE,p.accent,.30f));
        b.setBackground(new RippleDrawable(ColorStateList.valueOf((p.accent&0xffffff)|0x18000000),bg,null));
        b.setTextColor(new ColorStateList(new int[][]{{-android.R.attr.state_enabled},{}},new int[]{0xff67768a,INK}));
        b.setPadding(x,y,x,y);b.setAllCaps(false);b.setMinHeight(dp(c,62));b.setMinimumHeight(dp(c,62));
        b.setTypeface(action||chosen?Typeface.DEFAULT_BOLD:Typeface.create("sans-serif-medium",0));b.setTextSize(16);
        b.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        b.setCompoundDrawablePadding(dp(c,11));
        int symbol=glyph(b.getText().toString());
        b.setCompoundDrawables(new Icon(c,symbol,p.accent,true),null,symbol==Symbol.BACK?null:new Icon(c,chosen?Symbol.CHECK:Symbol.ARROW,p.accent,false),null);
        b.setStateListAnimator(null);b.setElevation(dp(c,2));
        ViewGroup.LayoutParams lp=b.getLayoutParams();
        if(lp instanceof LinearLayout.LayoutParams){
            LinearLayout.LayoutParams l=(LinearLayout.LayoutParams)lp;
            l.topMargin=Math.max(l.topMargin,dp(c,9));l.height=-2;
        }
    }
    static void field(EditText t,Palette p){
        Context c=t.getContext();
        StateListDrawable states=new StateListDrawable();
        for(boolean focused:new boolean[]{true,false}){
            GradientDrawable bg=round(c,Color.WHITE,13);
            bg.setStroke(dp(c,focused?2:1),focused?p.accent:mix(Color.WHITE,p.accent,.25f));
            states.addState(focused?new int[]{android.R.attr.state_focused}:new int[0],bg);
        }
        t.setBackgroundTintList(null);t.setBackground(states);t.setTextColor(INK);t.setHintTextColor(0xff64748b);
        t.setHighlightColor(mix(Color.WHITE,p.accent,.24f));int x=dp(c,14);
        t.setPadding(x,dp(c,9),x,dp(c,9));t.setMinHeight(dp(c,52));
        if(t.getLayoutParams()!=null&&t.getLayoutParams().height>0)t.getLayoutParams().height=-2;
    }
    static void heading(TextView t,Palette p){
        Context c=t.getContext();t.setTextSize(23);t.setTextColor(INK);
        t.setTypeface(Typeface.DEFAULT_BOLD);t.setCompoundDrawables(new Icon(c,glyph(t.getText().toString()),p.accent,true),null,null,null);t.setCompoundDrawablePadding(dp(c,10));
        int x=dp(c,18);t.setPadding(0,x,0,x);t.setGravity(Gravity.CENTER_VERTICAL);
        t.setLayoutParams(new LinearLayout.LayoutParams(-1,-2));
    }
    private static void seats(View item,Palette p){
        if(item instanceof GridLayout){
            GridLayout grid=(GridLayout)item;
            for(int k=0;k<grid.getChildCount();k++){
                View v=grid.getChildAt(k);
                if(v instanceof Button&&v.isEnabled()){
                    Button b=(Button)v;Context c=b.getContext();GradientDrawable bg=round(c,Color.WHITE,9);
                    bg.setStroke(dp(c,1),p.accent);b.setBackgroundTintList(null);
                    b.setBackground(new RippleDrawable(ColorStateList.valueOf(mix(Color.WHITE,p.accent,.17f)),bg,null));
                    b.setPadding(0,0,0,0);b.setTextColor(INK);
                }
            }
        }else if(item instanceof HorizontalScrollView||item instanceof LinearLayout){
            ViewGroup g=(ViewGroup)item;for(int i=0;i<g.getChildCount();i++)seats(g.getChildAt(i),p);
        }
    }
    // Called immediately after installing each native form, before its first draw.
    static void attach(Activity a,View root){
        Palette p=colors(a);
        a.getWindow().setStatusBarColor(mix(p.primary,Color.BLACK,.48f));
        a.getWindow().setNavigationBarColor(PAPER);
        a.getWindow().getDecorView().setSystemUiVisibility(a.getWindow().getDecorView().getSystemUiVisibility()|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        root.setBackgroundColor(PAPER);
        root.post(()->{
            if(a.isDestroyed()||a.isFinishing()||!(root instanceof ScrollView))return;
            View child=((ScrollView)root).getChildAt(0);
            if(!(child instanceof LinearLayout))return;
            LinearLayout page=(LinearLayout)child;page.setBackgroundColor(PAPER);
            for(int i=0;i<page.getChildCount();i++){
                View item=page.getChildAt(i);
                if(item instanceof EditText)field((EditText)item,p);
                else if(item instanceof Button&&!(item instanceof CompoundButton)){
                    Button b=(Button)item;
                    String s=b.getText().toString();
                    button(b,p,!(s.equals("Vazgeç")||s.startsWith("Geri")||s.startsWith("İptal")));
                }else if(item instanceof TextView && !(item instanceof CompoundButton)){
                    TextView t=(TextView)item;
                    if(i==0)heading(t,p);
                    else switch(t.getCurrentTextColor()){
                        case 0xff203d32: case 0xff264439: t.setTextColor(INK);break;
                        case 0xff718074: t.setTextColor(0xff475975);break;
                    }
                }else if(item instanceof RadioGroup){
                    RadioGroup g=(RadioGroup)item;
                    for(int j=0;j<g.getChildCount();j++)if(g.getChildAt(j) instanceof RadioButton){
                        RadioButton r=(RadioButton)g.getChildAt(j);r.setTextColor(INK);r.setButtonTintList(ColorStateList.valueOf(p.accent));
                    }
                }else if(item instanceof ProgressBar)((ProgressBar)item).setIndeterminateTintList(ColorStateList.valueOf(p.accent));
            }
            seats(page,p);page.requestLayout();
        });
    }
}
