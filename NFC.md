# Partner Studio 9.2 • As Bafra için Garanti CepPOS kısayolu

Bu paket, 9.1.1 tabanlı firma APK üretimini günceller. Yönetim APK’sı değişmez. Mevcut 9.1.1 dosyalarını geri dönüş için saklayın. Kök dizindeki runtime.dex ve builder/build.py birlikte güncellenir. nfc klasörü kaynak kodudur. Partner Studio’dan asbafra koduyla yeni bir firma APK’sı üretip kurun. Önceki sürümü yeniden kurmak yeni dosyaları kullanmaz.

## İlk deneme

1. Yetkili test cihazında Garanti BBVA CepPOS’un kurulu olduğunu kontrol edin. Satış formunda fiyatı kontrol edip “Garanti CepPOS’u aç · NFC” düğmesine basın.
2. Açılan penceredeki fiyatı karşılaştırın. “CepPOS’u aç” ile banka uygulamasına geçin. İlk testte kart okutmayın ve ödeme başlatmayın.
3. Son uygulamalardan firma uygulamasına dönün. “Ödeme durumu doğrulanmadı” uyarısını kapatıp fiyatı, koltuğu ve seçili ödeme türünü kontrol edin. Android süreci kapatırsa veya oturum biterse form korunamayabilir.
4. CepPOS bulunamazsa Google Play seçeneği görünür. Diğer firma kodlarında ve rezervasyonda kısayol görünmemelidir.

## Kapsam

Kısayol yalnızca com.gt.payment.mpos paketini açar. Tutar, kart, yolcu ve oturum bilgisi göndermez. Otomatik sonuç, tahsilat doğrulama ve bilet kesimi yoktur. Telefonun NFC okuyucusunu banka uygulaması yönetir. Bu sürümde eski simülasyon düğmesi kaldırılmıştır. Normal satış işlemleri ve Sanal POS gerçek işlem yapabilir. CepPOS üzerinden alınan bir ödemeyi Sanal POS ile tekrarlamayın. Belirsiz sonuçlarda banka işlem geçmişini kontrol edin. Bu sürüm mükerrer tahsilatı önleyemez.

Pilot listesi builder/build.py içindeki GARANTI_PILOTS kümesinde tutulur. Boş küme için set() kullanın ve ilgili APK’yı yeniden üretin. Firma kodu küçük harfe çevrilerek tam eşleştirilir. Banka yetkileri CepPOS içinden yönetilir.

Kaynak derleme için V8 GitHub runtime.dex (SHA-256 4f87738ced9a04572545ce8de0a27d9a00f5e270e9b2de2b74eba1bd7606d55a) kullanılır. NfcCheck.java dosyasını Java 8 hedefi ve Android 33 android.jar ile derleyin. D8 min-api 26 kullanın. Baksmali 2.5.2 ile özgün V8 ve modül dex dosyalarını sm ve newSm klasörlerine açın. python nfc/inject.py sm newSm çalıştırıp smali 2.5.2 a --api 26 sm -o runtime.dex ile derleyin.
