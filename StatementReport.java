package com.partnerstudio.runtime;

import org.json.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

final class StatementReport {
    static final class Invalid extends Exception {
        Invalid(String text){super(text);}
    }
    static final class Row {
        final String description,details;
        final BigDecimal debit,credit;
        final LocalDate from,to;
        Row(JSONObject item)throws Exception{
            description=string(item,"description");
            details=string(item,"details");
            from=date(item,"start-date");to=date(item,"end-date");
            debit=amount(item,"debit");credit=amount(item,"credit");
            if(debit==null && credit==null)throw new Invalid("Hareket tutarları bulunamadı.");
        }
        private static String string(JSONObject o,String key){
            return o.opt(key) instanceof String?o.optString(key).trim():"";
        }
        private static LocalDate date(JSONObject o,String key)throws Invalid{
            String raw=string(o,key);
            if(raw.isEmpty())return null;
            try{return LocalDate.parse(raw.substring(0,10));}
            catch(RuntimeException malformed){throw new Invalid("Ekstredeki dönem tarihi okunamadı.");}
        }
        private static BigDecimal amount(JSONObject o,String key)throws Invalid{
            if(o.isNull(key))return null;
            String raw=o.optString(key,"").trim();
            if(!raw.matches("-?[0-9]{1,20}([.][0-9]{1,10})?"))throw new Invalid("Ekstredeki tutar biçimi okunamadı.");
            return new BigDecimal(raw);
        }
        String period(){
            if(from==null && to==null)return "Dönem belirtilmemiş";
            if(from!=null && from.equals(to))return StatementRequest.DAY.format(from);
            return (from==null?"…":StatementRequest.DAY.format(from))+" – "+(to==null?"…":StatementRequest.DAY.format(to));
        }
    }
    final List<Row> rows=new ArrayList<>();
    String company="";
    static StatementReport parse(JSONObject response,long partner)throws Exception{
        if(response==null || !"Success".equals(response.opt("status")) ||
            (response.has("success")&&!Boolean.TRUE.equals(response.opt("success"))))
            throw new Invalid("Ekstre sorgusu onaylanmadı. Hesap yetkinizi kontrol edin.");
        JSONArray data=response.optJSONArray("data");
        if(data==null)throw new Invalid("Ekstre listesi okunamadı.");
        StatementReport result=new StatementReport();
        for(int i=0;i<data.length();i++){
            JSONObject item=data.optJSONObject(i);
            if(item==null || partner<=0 || !Long.toString(partner).equals(item.optString("provider-firm-id","")))
                throw new Invalid("Ekstre firma bilgisi doğrulanamadı.");
            if(result.company.isEmpty())result.company=Row.string(item,"company-name");
            result.rows.add(new Row(item));
        }
        return result;
    }
}
