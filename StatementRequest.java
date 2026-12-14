package com.partnerstudio.runtime;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.json.JSONObject;

final class StatementRequest {
    static final String PATH="reporting/GetLogoCurrentTransactionDetails";
    static final ZoneId TR=ZoneId.of("Europe/Istanbul");
    static final DateTimeFormatter TIME=DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss",Locale.ROOT);
    static final DateTimeFormatter DAY=DateTimeFormatter.ofPattern("dd.MM.yyyy",Locale.ROOT);
    final LocalDate start,end;
    StatementRequest(LocalDate start,LocalDate end){
        if(start==null||end==null||start.getYear()!=end.getYear())
            throw new IllegalArgumentException("Aynı yıl içinde bir tarih aralığı seçin.");
        if(end.isBefore(start))throw new IllegalArgumentException("Bitiş tarihi başlangıçtan önce olamaz.");
        this.start=start;this.end=end;
    }
    JSONObject payload(long partner)throws Exception{
        if(partner<=0)throw new IllegalArgumentException("Firma bilgisi doğrulanamadı.");
        return new JSONObject().put("partner-id",partner)
            .put("start-date",TIME.format(start.atStartOfDay()))
            .put("end-date",TIME.format(end.atTime(23,59,59)))
            .put("year",start.getYear());
    }
}
