package com.partnerstudio.runtime;
import android.app.Activity;
import android.widget.*;
public final class DemoHost extends Activity {
    @Override protected void onCreate(android.os.Bundle saved){
        super.onCreate(saved);
        LinearLayout page=new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        int pad=(int)(24*getResources().getDisplayMetrics().density);
        page.setPadding(pad,2*pad,pad,pad);
        TextView title=new TextView(this);
        title.setText("Partner Studio • Demo 9.1\n\nBilet fiyatı (TL)");
        title.setTextSize(20);page.addView(title);
        EditText fare=new EditText(this);
        fare.setId(111);fare.setInputType(8194);fare.setText("1500,00");
        page.addView(fare,-1,-2);
        NfcCheck.attach(this,page,fare);
        TextView info=new TextView(this);
        info.setText("Bu test para çekmez veya bilet kesmez. Pencereyi kapatınca tutar bu ekranda kalır.");
        page.addView(info);
        setContentView(page);
    }
}
