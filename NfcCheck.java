package com.partnerstudio.runtime;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.nfc.NfcAdapter;
import android.nfc.Tag;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.view.View;
import android.widget.*;

public final class NfcCheck extends Activity {
    private final Handler timer = new Handler(android.os.Looper.getMainLooper());
    private NfcAdapter adapter;
    private TextView state, detail;
    private Button action;
    private EditText amount;
    private RadioGroup outcomes;
    private ProgressBar progress;
    private static boolean valid(String s){
        return s.matches("[0-9]{1,9}([.,][0-9]{1,2})?") && new java.math.BigDecimal(s.replace(',','.')).signum()>0;
    }
    private void lock(boolean busy){
        amount.setEnabled(!busy && !getIntent().hasExtra("fare"));
        for(int i=0;i<outcomes.getChildCount();i++)outcomes.getChildAt(i).setEnabled(!busy);
        progress.setVisibility(busy?View.VISIBLE:View.GONE);
    }
    private int generation;
    private boolean scanning;
    private static final int NAVY=0xff123456, BLUE=0xff135bc0;
    private int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
    public static void attach(Activity a, LinearLayout page, EditText fare){
        Button b=new Button(a, null, android.R.attr.borderlessButtonStyle);
        b.setAllCaps(false);
        b.setTextColor(BLUE);
        b.setText("NFC ile ödeme · Demo");
        b.setOnClickListener(v -> {
            String raw=fare.getText().toString().trim();
            if(!valid(raw)){fare.setError("Geçerli bir bilet fiyatı girin.");return;}
            a.startActivity(new Intent(a,NfcCheck.class).putExtra("fare",raw));
        });
        page.addView(b,-1,-2);
    }
    private TextView line(LinearLayout l,String text,int size,int color,boolean bold){
        TextView t=new TextView(this);
        t.setText(text); t.setTextSize(size); t.setTextColor(color);
        t.setLineSpacing(0,1.14f); t.setPadding(0,dp(8),0,dp(8));
        if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);
        l.addView(t,-1,-2); return t;
    }
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);
        getWindow().setStatusBarColor(NAVY);
        ScrollView sc=new ScrollView(this);sc.setBackgroundColor(0xfff2f6fb);
        sc.setFitsSystemWindows(true);
        LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(24),dp(32),dp(24),dp(24));sc.addView(l);
        line(l,"PARTNER STUDIO    /    V9 DEMO",13,BLUE,true);
        line(l,"Temassız ödeme",28,NAVY,true);
        line(l,"Simülasyon • Para çekilmez, bilet kesilmez. Kart bilgileri okunmaz.",16,0xff495d74,false);
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg=new GradientDrawable();bg.setColor(0xffffffff);bg.setCornerRadius(dp(18));
        box.setBackground(bg);box.setPadding(dp(18),dp(12),dp(18),dp(18));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(18);l.addView(box,p);
        line(box,"Bilet fiyatı (TL)",14,BLUE,true);
        amount=new EditText(this);amount.setId(100);amount.setTextColor(NAVY);amount.setTextSize(28);
        amount.setInputType(8194);amount.setSingleLine(true);
        amount.setText(getIntent().hasExtra("fare")?getIntent().getStringExtra("fare"):"1500,00");
        box.addView(amount,-1,-2);
        line(box,"Denenecek sonuç",14,BLUE,true);
        outcomes=new RadioGroup(this);outcomes.setId(101);
        String[] labels={"Onay","Ret","Yanıt alınamadı"};
        for(int i=0;i<labels.length;i++){
            RadioButton r=new RadioButton(this);r.setId(201+i);r.setText(labels[i]);r.setTextColor(NAVY);
            r.setMinHeight(dp(44));outcomes.addView(r);
        }
        outcomes.check(201);box.addView(outcomes,-1,-2);
        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        progress.setIndeterminate(true);box.addView(progress,-1,dp(8));lock(false);
        state=line(box,"",21,NAVY,true);detail=line(box,"",16,0xff425772,false);
        action=new Button(this);action.setAllCaps(false);action.setTextColor(0xffffffff);
        action.setBackgroundTintList(android.content.res.ColorStateList.valueOf(BLUE));
        box.addView(action,-1,-2);
        Button close=new Button(this,null,android.R.attr.borderlessButtonStyle);
        close.setText("Demoyu kapat");close.setTextColor(BLUE);close.setAllCaps(false);
        close.setOnClickListener(v->finish());l.addView(close,-1,-2);setContentView(sc);
    }
    private void show(String title,String text,String label,View.OnClickListener listener){
        state.setText(title);detail.setText(text);action.setText(label);
        action.setVisibility(listener==null?View.GONE:View.VISIBLE);
        action.setOnClickListener(listener);
    }
    @Override protected void onResume(){super.onResume();check();}
    private void check(){ lock(false);
        try {
            adapter=NfcAdapter.getDefaultAdapter(this);
            if(adapter==null){show("NFC bulunamadı","Bu cihazda kullanılabilir bir NFC okuyucusu yok.","",null);return;}
            if(!adapter.isEnabled()){
                show("NFC kapalı","Telefon ayarlarından NFC’yi açıp buraya dön.","NFC ayarlarını aç",v->{
                    try{startActivity(new Intent(Settings.ACTION_NFC_SETTINGS));}
                    catch(RuntimeException ex){show("Ayarlar açılamadı","NFC’yi telefonun ayarlar menüsünden aç.","Tekrar kontrol et",w->check());}
                });return;
            }
            ready("NFC açık","Bir senaryo seçip taramayı başlat.");
        }catch(RuntimeException ex){error();}
    }
    private void ready(String title,String msg){show(title,msg,"NFC demosunu başlat",v->startScan());}
    private void error(){stopScan();show("NFC kullanılamıyor","NFC ayarını ve uygulama iznini kontrol et.","Tekrar dene",v->check());}
    private void startScan(){
        if(scanning)return;
        String raw=amount.getText().toString().trim();
        if(!valid(raw)){amount.setError("Pozitif bir tutar girin. Örnek 1250,50");return;}
        amount.clearFocus();
        ((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(amount.getWindowToken(),0);
        final String price=java.text.NumberFormat.getCurrencyInstance(new java.util.Locale("tr","TR")).format(new java.math.BigDecimal(raw.replace(',','.')));
        final int mode=outcomes.getCheckedRadioButtonId();
        lock(true);
        final int id=++generation;
        scanning=true;
        show("Kartı yaklaştır","Demo • "+price+"\n30 saniye içinde kartı veya etiketi telefonun arkasına tut.","İptal et",v->{stopScan();ready("Demo iptal edildi","Tahsilat yapılmadı.");});
        try{
            adapter.enableReaderMode(this,(Tag ignored)->timer.post(()->{
                if(scanning && generation==id){
                    stopScan();
                    String title=mode==201?"Demo • Onay":mode==202?"Demo • Ret":"Demo • Yanıt alınamadı";
                    String info=mode==203?"Canlı işlemde tekrar denemeden önce bankadan durum sorgulanır.":"NFC algılandı. Seçilen senaryo gösterildi.";
                    ready(title,price+"\n"+info+"\nPara çekilmedi, bilet kesilmedi.");
                }
            }),NfcAdapter.FLAG_READER_NFC_A|NfcAdapter.FLAG_READER_NFC_B|NfcAdapter.FLAG_READER_NFC_F|NfcAdapter.FLAG_READER_NFC_V|NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK,null);
            timer.postDelayed(()->{
                if(scanning && generation==id){stopScan();ready("Süre doldu","Etiket algılanmadı. Telefonun arkasında farklı bir konum dene.");}
            },30000);
        }catch(RuntimeException ex){error();}
    }
    private void stopScan(){
        lock(false);++generation;timer.removeCallbacksAndMessages(null);
        if(scanning){scanning=false;try{adapter.disableReaderMode(this);}catch(RuntimeException ignored){}}
    }
    @Override protected void onPause(){stopScan();super.onPause();}
}
