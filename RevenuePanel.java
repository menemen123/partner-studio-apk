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
    private final Button day,from,to,search,journey;
    private final TextView message;
    private final LinearLayout sales;
    private final Button salesOption,statementOption;
    private final StatementPanel statement;
    private int available;
    private final LinearLayout summary;
    private SalesQuery.Station origin,destination;
    private List<SalesQuery.Station> stops=Collections.emptyList();
    private List<Trip> trips=Collections.emptyList();
    private Dialog popup;
    private SalesClient.Config account;
    private boolean busy;
    private RevenueAccess access;
    private final Consumer<Boolean> accessChanged;

    RevenuePanel(Activity host,Consumer<Boolean> accessChanged){
        super(host);
        this.host=host;this.accessChanged=accessChanged;
        setOrientation(VERTICAL);
        sales=new LinearLayout(host);
        sales.setOrientation(VERTICAL);
        salesOption=makeButton("Sefer Hasılatı",v->openSales());
        statementOption=makeButton("Obilet Hesap Ekstresi",v->openStatement());
        addView(salesOption,new LayoutParams(-1,-2));addView(statementOption,new LayoutParams(-1,-2));
        addView(sales,new LayoutParams(-1,-2));
        statement=new StatementPanel(host,this::fetchStatement);
        addView(statement,new LayoutParams(-1,-2));
        day=button("",v->{popup=new DatePickerDialog(host,(picker,y,m,d)->{
            date=LocalDate.of(y,m+1,d);
            clearResults();
        },date.getYear(),date.getMonthValue()-1,date.getDayOfMonth());popup.show();});
        from=button("Nereden",v->choose("Nereden",stops,this::selectOrigin));
        to=button("Nereye",v->choose("Nereye",stops,this::selectDestination));
        search=button("Seferleri getir",v->search());
        HomeStyle.button(search,((BrandActivity)host).theme,true);
        message=text("",14,false);
        journey=button("Sefer seç",v->choose("Sefer seç",trips,this::selectTrip));
        summary=new LinearLayout(host);
        summary.setOrientation(VERTICAL);
        sales.addView(summary,new LayoutParams(-1,-2));
    }
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView text(String label,int size,boolean bold){
        TextView t=new TextView(host);
        t.setText(label); t.setTextSize(size); t.setTextColor(bold?0xff142833:0xff455967);
        if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0,dp(14),0,dp(10)); sales.addView(t,new LayoutParams(-1,-2)); return t;
    }
    private Button button(String label,OnClickListener listener){
        Button b=makeButton(label,listener);sales.addView(b,new LayoutParams(-1,-2));HomeStyle.button(b,((BrandActivity)host).theme,false);return b;
    }
    private Button makeButton(String label,OnClickListener listener){
        Button b=new Button(host);
        b.setText(label); b.setAllCaps(false); b.setTextSize(16);
        b.setTextColor(0xff142833); b.setMinHeight(dp(50));
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.WHITE));
        b.setOnClickListener(listener); return b;
    }
    private <T> void choose(String title,List<T> values,Consumer<T> selected){
        if(values.isEmpty())return;
        LinearLayout box=new LinearLayout(host); box.setOrientation(VERTICAL);
        EditText input=new EditText(host); input.setSingleLine(); input.setHint("Ara");HomeStyle.field(input,((BrandActivity)host).theme);
        if(values.size()>7)box.addView(input);
        ListView list=new ListView(host);
        ArrayAdapter<T> adapter=new ArrayAdapter<T>(host,android.R.layout.simple_list_item_1,values){
            @Override public android.view.View getView(int pos,android.view.View recycled,android.view.ViewGroup parent){
                TextView row=(TextView)super.getView(pos,recycled,parent);
                HomeDesign.Palette p=((BrandActivity)host).theme;
                row.setBackgroundColor(Color.WHITE);row.setTextColor(HomeDesign.INK);
                row.setCompoundDrawablePadding(dp(10));row.setCompoundDrawables(new HomeStyle.Icon(host,title.startsWith("Sefer")?HomeDesign.Symbol.TICKET:HomeDesign.Symbol.PIN,p.accent,true),null,new HomeStyle.Icon(host,HomeDesign.Symbol.ARROW,p.accent,false),null);
                return row;
            }
        };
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
        popup=dialog;dialog.show();
    }
    void close(){cancel();io.shutdownNow();}
    private void cancel(){generation++;if(task!=null)task.cancel(true);busy=false;}
    void showPanel(boolean visible){
        cancel();
        if(popup!=null){popup.dismiss();popup=null;}
        setVisibility(GONE);
        sales.setVisibility(GONE);
        statement.reset();
        origin=destination=null;
        stops=Collections.emptyList();
        clearResults();
        if(visible){
            setVisibility(VISIBLE);
            updateOptions(available);
        }
    }
    private void updateOptions(int mask){
        available=mask;
        ((BrandActivity)host).updateAdminCaption(mask);
        salesOption.setVisibility((mask&RevenueAccess.SALES)!=0?VISIBLE:GONE);
        statementOption.setVisibility((mask&RevenueAccess.ACCOUNTING)!=0?VISIBLE:GONE);
        for(Button b:new Button[]{salesOption,statementOption}){
            boolean chosen=(b==salesOption?sales:statement).getVisibility()==VISIBLE;
            b.setSelected(chosen);
            HomeStyle.button(b,((BrandActivity)host).theme,chosen);
        }
    }
    private void openSales(){
        boolean wasOpen=sales.getVisibility()==VISIBLE;
        showPanel(true);
        if(!wasOpen)load();
    }
    private void openStatement(){
        boolean wasOpen=statement.getVisibility()==VISIBLE;
        showPanel(true);
        if(wasOpen)return;
        execute(RevenueAccess.Scope.STATEMENT,"Yetki kontrolü",c->Boolean.TRUE,ok->{
            statement.setVisibility(VISIBLE);
            statement.notice("Yıl veya tarih aralığı seçerek ekstreyi getirin.");
        });
    }
    private void fetchStatement(StatementRequest range){
        if(busy || statement.getVisibility()!=VISIBLE)return;
        RevenueAccess current=access;
        SalesClient.Config original=account;
        execute(RevenueAccess.Scope.STATEMENT,"Ekstre",c->current.statement(range,original),statement::render);
    }
    void resetAccess(){
        showPanel(false);
        access=null;account=null;available=0;
        accessChanged.accept(false);
    }
    void checkAccess(){
        resetAccess();
        try{account=AccountStore.config(host);}
        catch(Exception missing){return;}
        access=new RevenueAccess(account,new HttpSalesTransport(account.api));
        execute(RevenueAccess.Scope.MENU,"",c->Boolean.TRUE,ok->accessChanged.accept(true));
    }
    private void load(){
        if(access==null){deny();return;}
        run("Duraklar yükleniyor…",c->new SalesQuery(c).stations(),items->{
            sales.setVisibility(VISIBLE);
            stops=items;
            message.setText(items.isEmpty()?"Hesabınız için durak bulunamadı.":"Kalkış ve varış duraklarını seçin.");
        });
    }
    private void deny(){
        resetAccess();
        Toast.makeText(host,"Bu rapor için yetki doğrulanamadı.",Toast.LENGTH_LONG).show();
    }
    private interface AuthorizedQuery<T>{ T call(SalesClient active)throws Exception; }
    private <T> void run(String notice,AuthorizedQuery<T> job,Consumer<T> done){
        execute(RevenueAccess.Scope.REVENUE,notice,job,done);
    }
    private <T> void execute(RevenueAccess.Scope scope,String notice,AuthorizedQuery<T> job,Consumer<T> done){
        final SalesClient.Config original=account;
        final RevenueAccess guard=access;
        int current=++generation;
        busy=true; refresh(); message.setText(notice);
        if(scope==RevenueAccess.Scope.STATEMENT)statement.busy(true);
        task=io.submit(()->{
            try{
                if(original==null || !original.same(AccountStore.config(host)))throw new RevenueAccess.Denied();
                SalesClient authorized=guard.verify(original,scope);
                if(Thread.currentThread().isInterrupted())return;
                T value=job.call(authorized);
                int mask=guard.menu();
                host.runOnUiThread(()->{
                    if(current!=generation)return;
                    busy=false;
                    try{
                        if(!account.same(AccountStore.config(host))){deny();return;}
                    }catch(Exception e){deny();return;}
                    statement.busy(false);
                    message.setText("");done.accept(value);refresh();updateOptions(mask);
                });
            }catch(Exception e){
                host.runOnUiThread(()->{
                    if(current!=generation)return;
                    if(e instanceof RevenueAccess.Denied || getVisibility()!=VISIBLE){
                        if(notice.isEmpty())resetAccess();else deny();
                        return;
                    }
                    busy=false;refresh();
                    if(scope==RevenueAccess.Scope.STATEMENT){
                        statement.busy(false);
                        statement.setVisibility(VISIBLE);
                        statement.notice(e instanceof StatementReport.Invalid?e.getMessage():"Ekstre alınamadı. Bağlantınızı kontrol edip tekrar deneyin.");
                        updateOptions(available);
                        return;
                    }
                    sales.setVisibility(VISIBLE);updateOptions(available);
                    message.setText(e instanceof RevenueReport.Invalid ? e.getMessage() : "Sorgu tamamlanamadı. Hesap yetkisini ve bağlantıyı kontrol edip tekrar deneyin.");
                });
            }
        });
    }
    private void refresh(){
        salesOption.setEnabled(!busy);statementOption.setEnabled(!busy);
        day.setText("Tarih   ·   "+date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")));
        from.setText(origin==null?"Nereden":"Nereden   ·   "+origin.name);
        to.setText(destination==null?"Nereye":"Nereye   ·   "+destination.name);
        day.setEnabled(!busy);
        from.setEnabled(!busy&&!stops.isEmpty());to.setEnabled(from.isEnabled());
        search.setText(stops.isEmpty()&&!busy?"Durakları tekrar yükle":"Seferleri getir");
        search.setEnabled(!busy&&(stops.isEmpty()||(origin!=null&&destination!=null&&origin.id!=destination.id)));
        journey.setEnabled(!busy);
        journey.setVisibility(trips.isEmpty()?GONE:VISIBLE);
    }
    private void clearResults(){
        trips=Collections.emptyList();journey.setText("Sefer seç");summary.removeAllViews();
        message.setText("");refresh();
    }
    private void selectOrigin(SalesQuery.Station s){
        origin=s;if(destination!=null&&s.id==destination.id)destination=null;
        clearResults();
    }
    private void selectDestination(SalesQuery.Station s){
        destination=origin!=null&&s.id==origin.id?null:s;clearResults();
        if(destination==null)message.setText("Kalkış ve varış farklı olmalı.");
    }
    private void search(){
        if(stops.isEmpty()){load();return;}
        clearResults();
        LocalDate on=date; int a=origin.id,b=destination.id;
        run("Seferler ve plakalar kontrol ediliyor…",active->find(active,on,a,b),result->{
            trips=result.items;
            String notice=trips.isEmpty()?"Bu güzergâh ve tarihte sefer bulunamadı.":
                trips.size()+" sefer bulundu. Saat ve plakaya göre seçim yapın.";
            if(result.incomplete)notice=trips.isEmpty()?"Seferler alınamadı. Tekrar deneyin.":
                "Bazı seferler alınamadı. "+trips.size()+" sefer listelendi.";
            message.setText(notice);
            if(!trips.isEmpty()&&!host.isFinishing()&&!host.isDestroyed())
                choose("Sefer seç",trips,this::selectTrip);
        });
    }
    private static final class Results {
        final List<Trip> items=new ArrayList<>();
        boolean incomplete;
    }
    private static Results find(SalesClient c,LocalDate on,int a,int b)throws Exception{
        List<InventoryBranches.Branch> offices=new SalesQuery(c).branches(a);
        if(offices.isEmpty())throw new RevenueReport.Invalid("Bu kalkış durağı için erişilebilir sefer şubesi bulunamadı.");
        Results result=new Results();
        Map<Long,Trip> matched=new LinkedHashMap<>();
        Set<Long> failed=new HashSet<>();
        for(InventoryBranches.Branch office:offices){
            if(Thread.currentThread().isInterrupted())throw new InterruptedException();
            JSONObject daily;
            List<InventoryJourneys.Item> items;
            try{
                daily=c.dailyJourneys(on,a,b,office.id);
                items=InventoryJourneys.parse(daily);
            }catch(Exception unavailable){result.incomplete=true;continue;}
            JSONArray rows=daily.getJSONArray("data");
            Map<Long,String> plates=new HashMap<>();
            for(int i=0;i<rows.length();i++){
                JSONObject row=rows.getJSONObject(i);
                plates.put(row.optLong("id"),readPlate(row));
            }
            for(InventoryJourneys.Item item:items){
                if(Thread.currentThread().isInterrupted())throw new InterruptedException();
                if(matched.containsKey(item.id))continue;
                try{
                    if(!LocalDateTime.parse(item.departure).toLocalDate().equals(on))continue;
                    JSONObject layout=c.journeyLayout(item.id,a,item.destination,office.id);
                    InventoryLayout.Segment segment=InventoryLayout.segment(layout,item.id,a,b);
                    if(segment==null)continue;
                    LocalDateTime time=LocalDateTime.parse(segment.departure);
                    if(!time.toLocalDate().equals(on))continue;
                    String value=readPlate(layout.getJSONObject("data"));
                    if(value.isEmpty())value=plates.get(item.id);
                    matched.put(item.id,new Trip(item.id,item.destination,office.id,time,
                        value==null||value.isEmpty()?"Plaka bilgisi yok":value));
                    failed.remove(item.id);
                }catch(Exception unavailable){failed.add(item.id);}
            }
        }
        result.incomplete|=!failed.isEmpty();
        result.items.addAll(matched.values());
        result.items.sort(Comparator.comparing(t->t.time));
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
        final long id,office;final int lastStop;final LocalDateTime time;final String plate;
        Trip(long id,int lastStop,long office,LocalDateTime time,String plate){this.id=id;this.lastStop=lastStop;this.office=office;this.time=time;this.plate=plate;}
        public String toString(){return time.format(DateTimeFormatter.ofPattern("HH:mm"))+"   ·   "+plate+"   ·   #"+id;}
    }
    private void selectTrip(Trip trip){
        journey.setText(trip.toString());
        summary.removeAllViews();
        int a=origin.id,b=destination.id;
        long office=trip.office;
        run("Hasılat güncelleniyor…",active->{
            JSONObject layout=active.journeyLayout(trip.id,a,trip.lastStop,office);
            InventoryLayout.Segment seg=InventoryLayout.segment(layout,trip.id,a,b);
            JSONObject data=layout.getJSONObject("data");
            String currentPlate=readPlate(data);
            if(seg==null || !trip.time.equals(LocalDateTime.parse(seg.departure)) ||
               (!currentPlate.isEmpty()&&!currentPlate.equals(trip.plate)))
                throw new RevenueReport.Invalid("Sefer bilgisi değişti. Seferleri tekrar getirin.");
            if(!RevenueReport.consistent(data) && !Thread.currentThread().isInterrupted()){
                JSONObject request=InventoryLayout.request(trip.id,a,trip.lastStop,office);
                request.put("onlyPassengerAndSeatsLayoutLoading",true);
                try{
                    JSONObject retry=active.query("inventory/GetJourneyLayout",request);
                    JSONObject next=retry.optJSONObject("data");
                    if("Success".equalsIgnoreCase(retry.optString("status")) && next!=null){
                        String retryPlate=readPlate(next);
                        if(!retryPlate.isEmpty()&&!currentPlate.isEmpty()&&!retryPlate.equals(currentPlate))
                            throw new RevenueReport.Invalid("Araç değişti. Seferleri tekrar getirin.");
                        data=RevenueReport.choose(data,next,trip.id);
                    }
                }catch(RevenueReport.Invalid changed){throw changed;}
                catch(Exception unavailable){/* Retain the first snapshot with its own warning. */}
            }
            JSONArray labels=null;
            try{labels=active.branches().optJSONArray("data");}
            catch(Exception ignored){/* Missing labels must not merge distinct branch IDs. */}
            RevenueReport result=RevenueReport.calculate(data,trip.id,a,labels);
            if(data!=layout.optJSONObject("data"))result.readStops(layout.optJSONObject("data").optJSONArray("stations"));
            return result;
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
    private LinearLayout card(String name,RevenueReport.Totals totals,boolean header){
        LinearLayout block=new LinearLayout(host);block.setOrientation(VERTICAL);
        android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();
        bg.setCornerRadius(dp(16));bg.setColor(header?HomeDesign.mix(Color.WHITE,((BrandActivity)host).theme.accent,.10f):Color.WHITE);
        if(!header)bg.setStroke(dp(1),HomeDesign.mix(Color.WHITE,((BrandActivity)host).theme.accent,.30f));block.setBackground(bg);block.setPadding(dp(14),dp(10),dp(14),dp(10));
        LayoutParams lp=new LayoutParams(-1,-2);lp.topMargin=dp(10);summary.addView(block,lp);
        line(block,name,16,true,0xff142833);
        line(block,totals.count+" bilet  ·  "+amount(totals.total),header?19:16,true,HomeDesign.mix(((BrandActivity)host).theme.accent,Color.BLACK,.27f));
        return block;
    }
    private void showDetails(RevenueReport report,long id){
        String name=report.branchName(id);
        boolean online=RevenueReport.byOrigin(name);
        RevenueReport.Totals sum=report.byBranch.get(id);
        LinearLayout body=new LinearLayout(host);
        body.setOrientation(VERTICAL);
        body.setPadding(dp(20),dp(8),dp(20),dp(8));
        line(body,(report.partial()?"Ara toplam  ·  ":"")+sum.count+" bilet  ·  "+amount(sum.total),18,true,HomeDesign.mix(((BrandActivity)host).theme.accent,Color.BLACK,.27f));
        line(body,online?"Biniş durağına göre satışlar":"Güzergâh ve bilet fiyatına göre satışlar",14,false,0xff526574);
        for(RevenueReport.Detail detail:report.details.get(id).values()){
            View divider=new View(host);
            divider.setBackgroundColor(0xffdce5e9);
            LayoutParams lp=new LayoutParams(-1,dp(1));lp.topMargin=dp(10);lp.bottomMargin=dp(8);
            body.addView(divider,lp);
            String route=report.stop(detail.origin);
            if(!online)route+=" → "+report.stop(detail.destination);
            line(body,route,16,true,0xff142833);
            String qty=detail.totals.count+" bilet";
            if(!online)qty+=" × "+amount(detail.unit);
            line(body,qty+"  ·  "+amount(detail.totals.total),15,false,HomeDesign.mix(((BrandActivity)host).theme.accent,Color.BLACK,.27f));
        }
        ScrollView scroll=new ScrollView(host);scroll.addView(body);
        popup=new AlertDialog.Builder(host).setTitle(name).setView(scroll).setPositiveButton("Kapat",null).show();
    }
    private void display(Trip trip,RevenueReport report){
        for(SalesQuery.Station stop:stops){
            if(stop.name!=null&&!stop.name.trim().isEmpty())report.stationNames.putIfAbsent(stop.id,stop.name);
        }
        message.setText(origin.name+" → "+destination.name);
        summary.removeAllViews();
        if(!report.warning.isEmpty())line(summary,report.warning,14,true,0xff884400);
        if(report.unknown>0)line(summary,report.unknown+" kaydın durumu tanınmadı. Yalnızca doğrulanan satışlar gösteriliyor.",14,true,0xff884400);
        card(report.partial()?"Ara toplam · Doğrulanan satışlar":"Aracın toplam satışı",report.all,true);
        if(!report.byBranch.isEmpty()){
            line(summary,"Şubelere göre satışlar",16,true,0xff142833).setPadding(0,dp(18),0,0);
            for(Map.Entry<Long,RevenueReport.Totals> entry:report.byBranch.entrySet()){
                long id=entry.getKey();
                String name=report.branchName(id);
                LinearLayout block=card(name,entry.getValue(),false);
                String action=RevenueReport.byOrigin(name)?"Biniş duraklarını gör":"Güzergâh ve fiyatları gör";
                line(block,action+"  ›",14,true,((BrandActivity)host).theme.accent);
                block.setFocusable(true);
                block.setOnClickListener(v->{
                    if(busy)return;
                    String label=origin.name+" → "+destination.name;
                    run("Yetki kontrol ediliyor…",c->Boolean.TRUE,ok->{
                        message.setText(label);
                        showDetails(report,id);
                    });
                });
            }
        }
        if(report.usedProcess)line(summary,"Satış şubesi eksik olan kayıtlarda işlem şubesi kullanıldı.",13,false,0xff526574);
        Button reload=makeButton("Hasılatı yenile",v->selectTrip(trip));
        summary.addView(reload,new LayoutParams(-1,-2));
        summary.post(()->summary.requestRectangleOnScreen(new Rect(0,0,summary.getWidth(),dp(160)),false));
    }
}
