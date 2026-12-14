package com.partnerstudio.runtime;

import android.app.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;
import org.json.*;

final class RevenuePanel extends LinearLayout {
    private final Activity host;
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private Future<?> task;
    private int generation;
    private LocalDate date=LocalDate.now(ZoneId.of("Europe/Istanbul"));
    private final Button day,from,to,branch,search,plate,journey;
    private final TextView message;
    private final LinearLayout summary;
    private SalesQuery.Station origin,destination;
    private InventoryBranches.Branch boarding;
    private List<SalesQuery.Station> stops=Collections.emptyList();
    private List<InventoryBranches.Branch> offices=Collections.emptyList();
    private List<Trip> trips=Collections.emptyList();
    private String filter="";
    private SalesClient client;
    private SalesClient.Config account;
    private boolean busy;

    RevenuePanel(Activity host){
        super(host);
        this.host=host;
        setOrientation(VERTICAL);
        text("Sefer hasılatı",21,true);
        day=button("",v->new DatePickerDialog(host,(picker,y,m,d)->{
            date=LocalDate.of(y,m+1,d);
            clearResults();
        },date.getYear(),date.getMonthValue()-1,date.getDayOfMonth()).show());
        from=button("Nereden",v->choose("Nereden",stops,this::selectOrigin));
        to=button("Nereye",v->choose("Nereye",stops,this::selectDestination));
        branch=button("Kalkış şubesi",v->choose("Kalkış şubesi",offices,this::selectOffice));
        search=button("Seferleri getir",v->search());
        search.setTextColor(Color.WHITE);
        search.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff146453));
        message=text("",14,false);
        plate=button("Plaka",v->choosePlate());
        journey=button("Sefer seç",v->choose("Sefer seç",filtered(),this::selectTrip));
        summary=new LinearLayout(host);
        summary.setOrientation(VERTICAL);
        addView(summary,new LayoutParams(-1,-2));
    }
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView text(String label,int size,boolean bold){
        TextView t=new TextView(host);
        t.setText(label); t.setTextSize(size); t.setTextColor(bold?0xff142833:0xff455967);
        if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0,dp(14),0,dp(10)); addView(t,new LayoutParams(-1,-2)); return t;
    }
    private Button button(String label,OnClickListener listener){
        Button b=new Button(host);
        b.setText(label); b.setAllCaps(false); b.setTextSize(16);
        b.setTextColor(0xff142833); b.setMinHeight(dp(50));
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.WHITE));
        b.setOnClickListener(listener); addView(b,new LayoutParams(-1,-2)); return b;
    }
    private <T> void choose(String title,List<T> values,Consumer<T> selected){
        if(values.isEmpty())return;
        LinearLayout box=new LinearLayout(host); box.setOrientation(VERTICAL);
        EditText input=new EditText(host); input.setSingleLine(); input.setHint("Ara");
        if(values.size()>7)box.addView(input);
        ListView list=new ListView(host);
        ArrayAdapter<T> adapter=new ArrayAdapter<>(host,android.R.layout.simple_list_item_1,values);
        list.setAdapter(adapter);
        box.addView(list,new LayoutParams(-1,-2));
        AlertDialog dialog=new AlertDialog.Builder(host).setTitle(title).setView(box)
            .setNegativeButton("Vazgeç",null).create();
        input.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){}
            public void afterTextChanged(android.text.Editable e){adapter.getFilter().filter(e);}
        });
        list.setOnItemClickListener((p,v,i,id)->{dialog.dismiss();selected.accept(adapter.getItem(i));});
        dialog.show();
    }
    void close(){cancel();io.shutdownNow();}
    private void cancel(){generation++;if(task!=null)task.cancel(true);busy=false;}
    void showPanel(boolean visible){
        cancel();
        setVisibility(visible?VISIBLE:GONE);
        origin=destination=null; boarding=null; account=null; client=null;
        stops=Collections.emptyList(); offices=Collections.emptyList();
        clearResults();
        if(visible)load();
    }
    private void load(){
        try{account=AccountStore.config(host);}
        catch(Exception e){message.setText("Kullanıcı Paneli → Hesap bilgileri bölümünde OBUS hesabınızı kaydedin.");return;}
        SalesClient c=new SalesClient(account,new HttpSalesTransport(account.api));
        client=c;
        run("Duraklar yükleniyor…",()->{c.login();return new SalesQuery(c).stations();},items->{
            stops=items;
            message.setText(items.isEmpty()?"Hesabınız için durak bulunamadı.":"Kalkış ve varış duraklarını seçin.");
        });
    }
    private <T> void run(String notice,Callable<T> job,Consumer<T> done){
        int current=++generation;
        busy=true; refresh(); message.setText(notice);
        task=io.submit(()->{
            try{
                T value=job.call();
                host.runOnUiThread(()->{
                    if(current!=generation)return;
                    busy=false;
                    try{
                        if(!account.same(AccountStore.config(host))){showPanel(true);return;}
                    }catch(Exception e){showPanel(true);return;}
                    message.setText("");done.accept(value);refresh();
                });
            }catch(Exception e){
                host.runOnUiThread(()->{
                    if(current!=generation)return;
                    busy=false;refresh();
                    message.setText(e instanceof RevenueReport.Invalid ? e.getMessage() : "Sorgu tamamlanamadı. Hesap yetkisini ve bağlantıyı kontrol edip tekrar deneyin.");
                });
            }
        });
    }
    private void refresh(){
        day.setText("Tarih   ·   "+date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")));
        from.setText(origin==null?"Nereden":"Nereden   ·   "+origin.name);
        to.setText(destination==null?"Nereye":"Nereye   ·   "+destination.name);
        branch.setVisibility(offices.size()>1?VISIBLE:GONE);
        branch.setText(boarding==null?"Kalkış şubesi seç":"Şube   ·   "+boarding.name);
        day.setEnabled(!busy);
        from.setEnabled(!busy&&!stops.isEmpty());to.setEnabled(from.isEnabled());branch.setEnabled(!busy);
        search.setText(stops.isEmpty()&&!busy?"Durakları tekrar yükle":"Seferleri getir");
        search.setEnabled(!busy&&(stops.isEmpty()||(boarding!=null&&destination!=null&&origin.id!=destination.id)));
        plate.setEnabled(!busy);journey.setEnabled(!busy);
        plate.setVisibility(trips.isEmpty()?GONE:VISIBLE);journey.setVisibility(plate.getVisibility());
        plate.setText(filter.isEmpty()?"Plaka   ·   Tüm araçlar":"Plaka   ·   "+filter);
    }
    private void clearResults(){
        trips=Collections.emptyList();filter="";journey.setText("Sefer seç");summary.removeAllViews();
        message.setText("");refresh();
    }
    private void selectOrigin(SalesQuery.Station s){
        origin=s;if(destination!=null&&s.id==destination.id)destination=null;
        boarding=null;offices=Collections.emptyList();clearResults();
        SalesQuery query=new SalesQuery(client);
        run("Kalkış şubeleri yükleniyor…",()->query.branches(s.id),items->{
            offices=items;
            if(items.size()==1)boarding=items.get(0);
            if(items.isEmpty())message.setText("Bu kalkış durağında şube bulunamadı.");
        });
    }
    private void selectDestination(SalesQuery.Station s){
        destination=origin!=null&&s.id==origin.id?null:s;clearResults();
        if(destination==null)message.setText("Kalkış ve varış farklı olmalı.");
    }
    private void selectOffice(InventoryBranches.Branch b){boarding=b;clearResults();}
    private void search(){
        if(stops.isEmpty()){load();return;}
        clearResults();
        SalesClient active=client; LocalDate on=date; int a=origin.id,b=destination.id;long office=boarding.id;
        run("Seferler ve plakalar kontrol ediliyor…",()->find(active,on,a,b,office),items->{
            trips=items;
            message.setText(items.isEmpty()?"Bu güzergâh ve tarihte sefer bulunamadı.":
                items.size()+" sefer bulundu. Plakaya göre filtreleyebilir veya sefer seçebilirsiniz.");
        });
    }
    private static List<Trip> find(SalesClient c,LocalDate on,int a,int b,long office)throws Exception{
        JSONObject daily=c.dailyJourneys(on,a,b,office);
        List<InventoryJourneys.Item> items=InventoryJourneys.parse(daily);
        JSONArray rows=daily.getJSONArray("data");
        Map<Long,String> plates=new HashMap<>();
        for(int i=0;i<rows.length();i++){
            JSONObject row=rows.getJSONObject(i);
            plates.put(row.optLong("id"),readPlate(row));
        }
        List<Trip> result=new ArrayList<>();
        for(InventoryJourneys.Item item:items){
            if(Thread.currentThread().isInterrupted())throw new InterruptedException();
            if(!LocalDateTime.parse(item.departure).toLocalDate().equals(on))continue;
            JSONObject layout=c.journeyLayout(item.id,a,item.destination,office);
            InventoryLayout.Segment segment=InventoryLayout.segment(layout,item.id,a,b);
            if(segment==null)continue;
            LocalDateTime time=LocalDateTime.parse(segment.departure);
            if(!time.toLocalDate().equals(on))continue;
            String value=readPlate(layout.getJSONObject("data"));
            if(value.isEmpty())value=plates.get(item.id);
            result.add(new Trip(item.id,time,value==null||value.isEmpty()?"Plaka bilgisi yok":value));
        }
        result.sort(Comparator.comparing(t->t.time));
        return result;
    }
    private static String readPlate(JSONObject row){
        for(JSONObject obj:new JSONObject[]{row,row.optJSONObject("bus"),row.optJSONObject("vehicle")}){
            if(obj==null)continue;
            for(String key:new String[]{"bus-license-plate","license-plate","bus-plate","plate","plate-number"}){
                Object raw=obj.opt(key);
                if(raw instanceof String&&!((String)raw).trim().isEmpty())
                    return ((String)raw).trim().toUpperCase(Locale.ROOT);
            }
        }
        return "";
    }
    private static final class Trip {
        final long id;final LocalDateTime time;final String plate;
        Trip(long id,LocalDateTime time,String plate){this.id=id;this.time=time;this.plate=plate;}
        public String toString(){return time.format(DateTimeFormatter.ofPattern("HH:mm"))+"   ·   "+plate+"   ·   #"+id;}
    }
    private List<Trip> filtered(){
        List<Trip> matches=new ArrayList<>();
        for(Trip t:trips)if(filter.isEmpty()||t.plate.equals(filter))matches.add(t);
        return matches;
    }
    private void choosePlate(){
        Set<String> options=new TreeSet<>();for(Trip trip:trips)options.add(trip.plate);
        List<String> choices=new ArrayList<>(options);choices.add(0,"Tüm araçlar");
        choose("Plaka seç",choices,p->{
            filter=p.equals("Tüm araçlar")?"":p;
            summary.removeAllViews();journey.setText("Sefer seç");refresh();
            message.setText(filtered().size()+" sefer bulundu.");
        });
    }
    private void selectTrip(Trip trip){
        journey.setText(trip.toString());
        summary.removeAllViews();
        int a=origin.id,b=destination.id;
        SalesClient active=client;
        long office=boarding.id;
        run("Hasılat güncelleniyor…",()->{
            JSONObject layout=active.journeyLayout(trip.id,a,b,office);
            InventoryLayout.Segment seg=InventoryLayout.segment(layout,trip.id,a,b);
            JSONObject data=layout.getJSONObject("data");
            String currentPlate=readPlate(data);
            if(seg==null || !trip.time.equals(LocalDateTime.parse(seg.departure)) ||
               (!currentPlate.isEmpty()&&!currentPlate.equals(trip.plate)))
                throw new RevenueReport.Invalid("Sefer bilgisi değişti. Seferleri tekrar getirin.");
            JSONArray labels=null;
            try{labels=active.branches().optJSONArray("data");}
            catch(Exception ignored){/* Missing labels must not merge distinct branch IDs. */}
            return RevenueReport.calculate(data,trip.id,a,labels);
        },report->display(trip,report));
    }
    private TextView line(LinearLayout parent,String value,int size,boolean bold,int ink){
        TextView t=new TextView(host);
        t.setText(value);t.setTextSize(size);t.setTextColor(ink);
        if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0,dp(3),0,dp(3));parent.addView(t,new LayoutParams(-1,-2));
        return t;
    }
    private String amount(java.math.BigDecimal value){
        java.text.NumberFormat fmt=java.text.NumberFormat.getNumberInstance(new Locale("tr","TR"));
        fmt.setMinimumFractionDigits(2);fmt.setMaximumFractionDigits(2);
        return fmt.format(value)+" TL";
    }
    private void card(String name,RevenueReport.Totals totals,boolean header){
        LinearLayout block=new LinearLayout(host);block.setOrientation(VERTICAL);
        android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();
        bg.setCornerRadius(dp(12));bg.setColor(header?0xffe2f4ef:Color.WHITE);
        block.setBackground(bg);block.setPadding(dp(14),dp(10),dp(14),dp(10));
        LayoutParams lp=new LayoutParams(-1,-2);lp.topMargin=dp(10);summary.addView(block,lp);
        line(block,name,16,true,0xff142833);
        line(block,totals.count+" bilet  ·  "+amount(totals.total),header?19:16,true,0xff115f50);
        line(block,"Durağımızdan",13,false,0xff526574);
        line(block,totals.localCount+" bilet  ·  "+amount(totals.local),15,false,0xff142833);
    }
    private void display(Trip trip,RevenueReport report){
        message.setText(origin.name+" → "+destination.name);
        summary.removeAllViews();
        if(report.unknown>0)line(summary,report.unknown+" kaydın durumu tanınmadı. Yalnızca doğrulanan satışlar gösteriliyor.",14,true,0xff884400);
        card("Toplam hasılat",report.all,true);
        if(!report.byBranch.isEmpty()){
            line(summary,"Şubelere göre satışlar",16,true,0xff142833).setPadding(0,dp(18),0,0);
            for(Map.Entry<Long,RevenueReport.Totals> entry:report.byBranch.entrySet()){
                long id=entry.getKey();
                card(report.names.getOrDefault(id,id==0?"Şube belirtilmemiş":"Şube #"+id),entry.getValue(),false);
            }
        }
        if(report.usedProcess)line(summary,"Satış şubesi eksik olan kayıtlarda işlem şubesi kullanıldı.",13,false,0xff526574);
        Button reload=button("Hasılatı yenile",v->selectTrip(trip));
        removeView(reload);summary.addView(reload,new LayoutParams(-1,-2));
        summary.post(()->summary.requestRectangleOnScreen(new Rect(0,0,summary.getWidth(),dp(160)),false));
    }
}
