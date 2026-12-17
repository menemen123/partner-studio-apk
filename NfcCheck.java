package com.partnerstudio.runtime;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.widget.*;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

public final class NfcCheck {
    private static final String BANK="com.gt.payment.mpos";
    private static boolean enabled(Activity host){
        try {
            android.os.Bundle meta=host.getPackageManager().getApplicationInfo(
                host.getPackageName(),PackageManager.GET_META_DATA).metaData;
            return meta!=null && meta.getBoolean("studio.garanti_pilot",false);
        }catch(Exception e){return false;}
    }
    public static void attach(Activity host,LinearLayout page,EditText fare){
        if(!enabled(host))return;
        Button open=new Button(host);
        open.setAllCaps(false);
        open.setText("Garanti CepPOS’u aç · NFC");
        open.setOnClickListener(v->{
            if(host.isFinishing()||host.isDestroyed()||!open.isEnabled())return;
            try {
                String raw=fare.getText().toString().trim();
                if(!raw.matches("[0-9]{1,9}([.,][0-9]{1,2})?")||new BigDecimal(raw.replace(',','.')).signum()<=0){
                    fare.setError("Geçerli bir bilet fiyatı girin.");return;
                }
                NumberFormat f=NumberFormat.getNumberInstance(Locale.forLanguageTag("tr-TR"));
                f.setMinimumFractionDigits(2);f.setMaximumFractionDigits(2);
                String price=f.format(new BigDecimal(raw.replace(',','.')))+" TL";
                Intent intent=host.getPackageManager().getLaunchIntentForPackage(BANK);
                if(intent==null||intent.getComponent()==null||!BANK.equals(intent.getComponent().getPackageName())){
                    new AlertDialog.Builder(host).setTitle("Garanti BBVA CepPOS bulunamadı")
                        .setMessage("Uygulamanın bu telefonda kurulu ve etkin olduğunu kontrol edin.")
                        .setNegativeButton("Kapat",null)
                        .setPositiveButton("Google Play", (d,w)->{
                            try{host.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://play.google.com/store/apps/details?id="+BANK)).setPackage("com.android.vending"));}
                            catch(RuntimeException e){Toast.makeText(host,"Google Play açılamadı.",Toast.LENGTH_LONG).show();}
                        }).show();
                    return;
                }
                AlertDialog box=new AlertDialog.Builder(host)
                    .setTitle("Bilet fiyatı • "+price)
                    .setMessage("CepPOS’ta firma hesabını kontrol edin ve tutarı elle girin. Bu düğme yalnızca uygulamayı açar.\n\nİlk denemede tahsilat yapmadan geri dönün.")
                    .setNegativeButton("Vazgeç",null).setPositiveButton("CepPOS’u aç",null).create();
                box.setCanceledOnTouchOutside(false);
                box.setOnDismissListener(d->open.setEnabled(true));
                box.show();open.setEnabled(false);
                Button launch=box.getButton(AlertDialog.BUTTON_POSITIVE);
                launch.setOnClickListener(b->{
                    launch.setEnabled(false);
                    try{
                        host.startActivity(intent);
                        box.setTitle("Ödeme durumu doğrulanmadı");
                        box.setMessage("Bilet fiyatı • "+price+"\n\nPartner Studio banka sonucunu alamıyor. CepPOS işlem geçmişini kontrol edin. Sonuç belirsizse tekrar tahsilat yapmayın. Bilet otomatik kesilmedi.");
                        launch.setVisibility(android.view.View.GONE);
                        box.getButton(AlertDialog.BUTTON_NEGATIVE).setText("Satış formuna dön");
                    }catch(RuntimeException e){
                        box.dismiss();
                        Toast.makeText(host,"CepPOS açılamadı. Uygulamayı kontrol edin.",Toast.LENGTH_LONG).show();
                    }
                });
            }catch(RuntimeException e){
                open.setEnabled(true);
                Toast.makeText(host,"CepPOS ekranı açılamadı.",Toast.LENGTH_LONG).show();
            }
        });
        page.addView(open,-1,-2);
    }
}
