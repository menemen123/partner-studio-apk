package com.partnerstudio.runtime;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.graphics.*;
import android.view.View;
import android.widget.*;
import java.time.*;
import java.util.function.Consumer;

final class StatementPanel extends LinearLayout {
    private final Activity host;
    private final Button year,start,end,submit;
    private final TextView notice;
    private final Consumer<StatementRequest> fetch;
    private final LinearLayout results;
    private LocalDate first,last;
    private android.app.Dialog picker;

    StatementPanel(Activity host, Consumer<StatementRequest> fetch){
        super(host);this.host=host;this.fetch=fetch;setOrientation(VERTICAL);
        year=action("Yıl",v->selectYear());
        start=action("Başlangıç",v->selectDate(true));
        end=action("Bitiş",v->selectDate(false));
        submit=action("Ekstreyi getir",v->{
            try{fetch.accept(new StatementRequest(first,last));}
            catch(IllegalArgumentException e){notice(e.getMessage());}
        });
        HomeStyle.button(submit,((BrandActivity)host).theme,true);
        notice=label(this,"",14,false,0xff465866);
        results=new LinearLayout(host);results.setOrientation(VERTICAL);
        addView(results,new LayoutParams(-1,-2));
        reset();
    }
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private Button action(String caption,OnClickListener click){
        Button b=new Button(host);b.setText(caption);b.setAllCaps(false);b.setTextSize(16);
        b.setTextColor(0xff142833);b.setMinHeight(dp(48));
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.WHITE));
        b.setOnClickListener(click);addView(b,new LayoutParams(-1,-2));HomeStyle.button(b,((BrandActivity)host).theme,false);return b;
    }
    private TextView label(LinearLayout root,String value,int size,boolean bold,int color){
        TextView t=new TextView(host);t.setText(value);t.setTextSize(size);t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0,dp(4),0,dp(4));root.addView(t,new LayoutParams(-1,-2));return t;
    }
    void reset(){
        if(picker!=null){picker.dismiss();picker=null;}
        setVisibility(GONE);busy(false);
        setYear(LocalDate.now(StatementRequest.TR).getYear());
    }
    void busy(boolean active){
        for(Button b:new Button[]{year,start,end,submit})b.setEnabled(!active);
        if(active){report=null;results.removeAllViews();notice("Ekstre yükleniyor…");}
    }
    void notice(String message){notice.setText(message);notice.setVisibility(message.isEmpty()?GONE:VISIBLE);}
    private void setYear(int y){first=LocalDate.of(y,1,1);last=LocalDate.of(y,12,31);update();}
    private void update(){
        report=null;results.removeAllViews();notice("");
        year.setText("Yıl   ·   "+first.getYear());
        start.setText("Başlangıç   ·   "+StatementRequest.DAY.format(first));
        end.setText("Bitiş   ·   "+StatementRequest.DAY.format(last));
    }
    private void selectYear(){
        int current=LocalDate.now(StatementRequest.TR).getYear();
        NumberPicker years=new NumberPicker(host);
        years.setMinValue(1900);years.setMaxValue(current);years.setValue(first.getYear());
        years.setWrapSelectorWheel(false);
        picker=new android.app.AlertDialog.Builder(host).setTitle("Ekstre yılı").setView(years)
            .setNegativeButton("Vazgeç",null).setPositiveButton("Seç",(d,w)->{years.clearFocus();setYear(years.getValue());}).show();
    }
    private void selectDate(boolean begin){
        LocalDate selected=begin?first:last;
        DatePickerDialog dialog=new DatePickerDialog(host,(p,y,m,d)->{
            LocalDate next=LocalDate.of(y,m+1,d);
            if(begin)first=next;else last=next;
            update();
        },selected.getYear(),selected.getMonthValue()-1,selected.getDayOfMonth());
        ZoneId local=ZoneId.systemDefault();
        dialog.getDatePicker().setMinDate((begin?first.withDayOfYear(1):first).atStartOfDay(local).toInstant().toEpochMilli());
        dialog.getDatePicker().setMaxDate((begin?last:LocalDate.of(first.getYear(),12,31)).atStartOfDay(local).toInstant().toEpochMilli());
        picker=dialog;dialog.show();
    }
    private String money(java.math.BigDecimal value){
        if(value==null)return "—";
        java.text.NumberFormat f=java.text.NumberFormat.getNumberInstance(new java.util.Locale("tr","TR"));
        f.setMinimumFractionDigits(2);f.setMaximumFractionDigits(Math.max(2,value.scale()));
        return f.format(value)+" TL";
    }
    private StatementReport report;
    private int shown;
    void render(StatementReport data){
        results.removeAllViews();
        report=data;shown=0;
        if(data.rows.isEmpty()){notice("Bu tarih aralığında hesap hareketi bulunamadı.");return;}
        notice((data.company.isEmpty()?"":data.company+"  ·  ")+data.rows.size()+" kayıt");
        appendPage();
        results.post(()->results.requestRectangleOnScreen(new Rect(0,0,results.getWidth(),dp(160)),false));
    }
    private void appendPage(){
        if(report==null)return;
        int endIndex=Math.min(shown+30,report.rows.size());
        String period=shown==0?"":report.rows.get(shown-1).period();
        for(;shown<endIndex;shown++){
            StatementReport.Row row=report.rows.get(shown);
            if(!period.equals(row.period())){
                period=row.period();
                label(results,period,15,true,0xff385366).setPadding(0,dp(18),0,dp(6));
            }
            boolean total="Toplam Tutar".equalsIgnoreCase(row.description);
            LinearLayout block=new LinearLayout(host);block.setOrientation(VERTICAL);
            android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();
            bg.setCornerRadius(dp(16));bg.setColor(total?HomeDesign.mix(Color.WHITE,((BrandActivity)host).theme.accent,.10f):Color.WHITE);
            block.setBackground(bg);block.setPadding(dp(12),dp(8),dp(12),dp(8));
            LayoutParams lp=new LayoutParams(-1,-2);lp.bottomMargin=dp(6);results.addView(block,lp);
            label(block,row.description.isEmpty()?"Hesap hareketi":row.description,16,true,0xff142833);
            if(!row.details.isEmpty())label(block,row.details,14,false,0xff465866);
            label(block,"Borç     "+money(row.debit),15,row.debit!=null&&row.debit.signum()!=0,0xff8b402d);
            label(block,"Alacak   "+money(row.credit),15,row.credit!=null&&row.credit.signum()!=0,0xff115f50);
        }
        if(shown<report.rows.size()){
            Button more=new Button(host);HomeStyle.button(more,((BrandActivity)host).theme,false);more.setAllCaps(false);more.setText("Devamını göster  ·  "+shown+" / "+report.rows.size());
            more.setOnClickListener(v->{results.removeView(v);appendPage();});
            results.addView(more,new LayoutParams(-1,-2));
        }
    }
}
