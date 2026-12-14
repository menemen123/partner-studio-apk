package com.partnerstudio.runtime;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import org.json.*;

/** Only retain monetary totals and branch labels, never passenger records. */
final class RevenueReport {
    static final class Totals {
        int count, localCount;
        BigDecimal total=BigDecimal.ZERO, local=BigDecimal.ZERO;
        void add(BigDecimal fare, boolean here){
            count++;
            total=total.add(fare);
            if(here){localCount++;local=local.add(fare);}
        }
    }
    static final class Invalid extends Exception {
        Invalid(String message){super(message);}
    }
    final Totals all=new Totals();
    final Map<Long,Totals> byBranch=new LinkedHashMap<>();
    final Map<Long,String> names=new HashMap<>();
    int unknown;
    boolean usedProcess;
    static RevenueReport calculate(JSONObject data,long journey,int station,JSONArray branches) throws Exception {
        if(data.optLong("id")!=journey || station<=0 || journey<=0)
            throw new Invalid("Sefer bilgisi değişti. Seferleri tekrar getirin.");
        JSONArray people=data.optJSONArray("passengers");
        if(people==null || (!data.isNull("passenger-count") && data.optInt("passenger-count",-1)!=people.length()))
            throw new Invalid("Yolcu listesi eksik. Hasılat hesaplanamadı.");
        RevenueReport report=new RevenueReport();
        if(branches!=null)for(int i=0;i<branches.length();i++){
            JSONObject row=branches.optJSONObject(i);
            if(row==null)continue;
            long id=row.optLong("id");
            String name=row.optString("name","").trim();
            if(id>0&&!name.isEmpty())report.names.put(id,name);
        }
        Set<Long> seen=new HashSet<>();
        for(int i=0;i<people.length();i++){
            JSONObject p=people.getJSONObject(i);
            String state=p.optString("state","");
            if(!"Purchased".equals(state)){
                if(!Arrays.asList("Booked","PurchaseRefunded","PurchaseRefundPending","Cancelled","Canceled","BookingCancelled","BookingCanceled").contains(state))
                    report.unknown++;
                continue;
            }
            long id=p.optLong("id");
            int origin=p.optInt("origin-id");
            if(p.optLong("journey-id")!=journey || id<=0 || !seen.add(id) || origin<=0)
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
            boolean local=origin==station;
            report.all.add(fare,local);
            report.byBranch.computeIfAbsent(branch,k->new Totals()).add(fare,local);
        }
        return report;
    }
}
