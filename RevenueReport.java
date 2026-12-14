package com.partnerstudio.runtime;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import org.json.*;

/** Aggregate sales without retaining passenger records. */
final class RevenueReport {
    static final class Totals {
        int count;
        BigDecimal total=BigDecimal.ZERO;
        void add(BigDecimal fare){
            count++;
            total=total.add(fare);
        }
    }
    static final class Invalid extends Exception {
        Invalid(String message){super(message);}
    }
    final Totals all=new Totals();
    final Map<Long,Totals> byBranch=new LinkedHashMap<>();
    final Map<Long,String> names=new HashMap<>();
    static final class Detail {
        final int origin,destination;
        final BigDecimal unit;
        final Totals totals=new Totals();
        Detail(int origin,int destination,BigDecimal unit){
            this.origin=origin;this.destination=destination;this.unit=unit;
        }
    }
    final Map<Long,Map<String,Detail>> details=new LinkedHashMap<>();
    final Map<Integer,String> stationNames=new HashMap<>();
    static boolean byOrigin(String name){
        String key=name.toLowerCase(Locale.ROOT).replace("\u0307","").replace('ı','i').replace('ş','s')
            .replaceAll("[^a-z0-9]","");
        switch(key){
            case "obiletcom":case "wwwobiletcom":case "obilet":case "obiletcomsubesi":
            case "web":case "websubesi":case "websitesi":
            case "firmaweb":case "firmawebsitesi":case "websatis":return true;
            default:return false;
        }
    }
    String branchName(long id){
        return names.getOrDefault(id,id==0?"Şube belirtilmemiş":"Şube #"+id);
    }
    String stop(int id){
        return stationNames.getOrDefault(id,id>0?"Durak #"+id:"Durak belirtilmemiş");
    }
    void readStops(JSONArray stations){
        if(stations==null)return;
        for(int i=0;i<stations.length();i++){
            JSONObject row=stations.optJSONObject(i);
            if(row==null)continue;
            int id=row.optInt("station-id");
            String name=row.optString("station-name","").trim();
            if(name.isEmpty())name=row.optString("name","").trim();
            if(id>0&&!name.isEmpty())stationNames.put(id,name);
        }
    }
    private void addDetail(long branch,JSONObject ticket,BigDecimal fare){
        boolean online=byOrigin(branchName(branch));
        int origin=Math.max(0,ticket.optInt("origin-id"));
        int destination=online?0:Math.max(0,ticket.optInt("destination-id"));
        String key=online?Integer.toString(origin):origin+"/"+destination+"/"+fare.toPlainString();
        Map<String,Detail> rows=details.computeIfAbsent(branch,k->new LinkedHashMap<>());
        rows.computeIfAbsent(key,k->new Detail(origin,destination,online?null:fare)).totals.add(fare);
    }
    int unknown;
    String warning="";
    static boolean consistent(JSONObject data){
        JSONArray list=data.optJSONArray("passengers");
        return list!=null && list.length()==data.optInt("passenger-count",-1);
    }
    // Each response represents the same journey. Never sum snapshots from different offices.
    static JSONObject choose(JSONObject first,JSONObject second,long journey){
        if(second==null || second.optLong("id")!=journey || !second.optBoolean("is-active",false))
            return first;
        if(consistent(second))return second;
        JSONArray original=first.optJSONArray("passengers");
        JSONArray next=second.optJSONArray("passengers");
        if(next!=null && next.length()>0 && (original==null || original.length()==0))return second;
        return first;
    }
    boolean partial(){return unknown>0 || !warning.isEmpty();}
    boolean usedProcess;
    static RevenueReport calculate(JSONObject data,long journey,int station,JSONArray branches) throws Exception {
        if(data.optLong("id")!=journey || station<=0 || journey<=0)
            throw new Invalid("Sefer bilgisi değişti. Seferleri tekrar getirin.");
        JSONArray people=data.optJSONArray("passengers");
        int count=data.optInt("passenger-count",-1);
        String expected=count<0?"bildirilmedi":Integer.toString(count);
        if(people==null){
            String problem=data.isNull("passengers")?"Yolcu listesi gelmedi.":"Yolcu listesi okunamadı.";
            throw new Invalid(problem+" Servis sayacı "+expected+". Sefer #"+journey+". Satış tutarı doğrulanamadı.");
        }
        if(people.length()==0 && count!=0)
            throw new Invalid("Yolcu listesi boş. Servis sayacı "+expected+". Sefer #"+journey+". Satış tutarı doğrulanamadı.");
        RevenueReport report=new RevenueReport();
        report.readStops(data.optJSONArray("stations"));
        if(!consistent(data))
            report.warning="Servis sayacı "+expected+", gelen kayıt "+people.length()+". Yalnızca listedeki satışlar hesaplandı.";
        if(branches!=null)for(int i=0;i<branches.length();i++){
            JSONObject row=branches.optJSONObject(i);
            if(row==null)continue;
            long id=row.optLong("id");
            String name=row.optString("name","").trim();
            if(id>0&&!name.isEmpty())report.names.put(id,name);
        }
        Set<Long> seen=new HashSet<>();
        for(int i=0;i<people.length();i++){
            JSONObject p=people.optJSONObject(i);
            if(p==null)throw new Invalid("Yolcu kaydı okunamadı. Hasılat doğrulanamadı.");
            String state=p.optString("state","");
            if(!"Purchased".equals(state)){
                if(!Arrays.asList("Booked","PurchaseRefunded","PurchaseRefundPending","Cancelled","Canceled","BookingCancelled","BookingCanceled").contains(state))
                    report.unknown++;
                continue;
            }
            long id=p.optLong("id");
            if(p.optLong("journey-id")!=journey || id<=0 || !seen.add(id))
                throw new Invalid("Satış kayıtları eksik veya yinelenmiş. Hasılat hesaplanamadı.");
            BigDecimal fare;
            try{
                fare=new BigDecimal(p.optString("price","")).setScale(2,RoundingMode.UNNECESSARY);
                if(fare.signum()<0)throw new NumberFormatException();
            }catch(ArithmeticException|NumberFormatException e){
                throw new Invalid("Satış tutarı eksik veya geçersiz. Hasılat hesaplanamadı.");
            }
            long branch=p.optLong("branch-id");
            if(branch<=0){
                branch=Math.max(0L,p.optLong("process-branch-id"));
                if(branch>0)report.usedProcess=true;
            }
            report.addDetail(branch,p,fare);
            report.all.add(fare);
            report.byBranch.computeIfAbsent(branch,k->new Totals()).add(fare);
        }
        if(report.partial() && report.all.count==0)
            throw new Invalid(report.warning+" Satış doğrulanamadı. Sefer #"+journey+" · Tanınmayan durum sayısı "+report.unknown+".");
        return report;
    }
}
