# Partner Studio V9.1 • NFC demosu

Bu bir V8 tabanlı V9 demo düzeltmesidir. Tek başına tam proje değildir. GitHub’a yüklenmedi. Ayrı demo APK’sı tek başına çalışır ve ağ izni istemez. Banka bağlantısı yoktur. Algılanan etiketin verisi okunmaz. Sonuç, test eden kişinin seçtiği senaryodur.

## Firma APK’sında deneme

V9 NFC Demo üzerine runtime.dex ve builder/build.py birlikte güncellenebilir. İlk kez kurulumda V8 GitHub paketinin orijinal runtime.dex SHA-256 değeri 4f87738ced9a04572545ce8de0a27d9a00f5e270e9b2de2b74eba1bd7606d55a olmalıdır. Farklıysa dosyaların üzerine yazmayın. Önce test dalında mevcut runtime.dex ve builder klasörünü yedekleyin. Bu arşivdeki runtime.dex ve builder dosyalarını aynı yollarla kopyalayın. Mevcut derleme ve imzalama yöntemiyle test firma APK’sını üretin. Geri dönüş için yedekleri birlikte geri alın.

Satış ekranında ödeme türünün altında “NFC ile ödeme · Demo 9.1” düğmesi yer alır. Tutar, Bilet fiyatı (TL) alanından alınır. Rezervasyonda düğme yoktur. Demo her test firmasında görünür. Canlıya dağıtmayın. Normal satış düğmeleri gerçek satış yapabilir. Demo kendiliğinden satış başlatmaz, ödeme türünü değiştirmez ve ödeme kanıtı değildir.

## Kontroller

Ayrı APK’da örnek fiyatı değiştirin. Firma sürümünde fiyatı satış formunda değiştirip demo ekranındaki tutarı kontrol edin. Onay, ret ve yanıt alınamadı senaryolarını birer kez seçin. Taramayı başlatın ve NFC etiketi yaklaştırın. Seçtiğiniz demo sonucu görünmelidir. Ayrıca iptal, 30 saniye bekleme, NFC kapalı, arka plana geçiş ve geri dönüşü deneyin. Mevcut ödeme seçiminin korunduğunu doğrulayın.

## Yeniden derleme

nfc/NfcCheck.java ve nfc/DemoHost.java dosyalarını Android 33 android.jar ile Java 8 hedefinde derleyin. D8 ile min-api 26 kullanın. Baksmali 2.5.2 ile orijinal GitHub V8 runtime.dex ve yeni D8 classes.dex dosyalarını sırasıyla sm ve newSm dizinlerine açın. python nfc/inject.py sm newSm çalıştırın. Smali 2.5.2 ile a --api 26 sm -o runtime.dex komutunu kullanın. nfc/AndroidManifest.xml yalnız bağımsız demo APK’sına aittir.
9.1 sürümünde NFC penceresi satış ekranının üzerinde açılır. Geri tuşu veya Demoyu kapat ile aynı forma dönüldüğünü kontrol edin. Yeni APK üretilmeden telefondaki firma uygulaması değişmez.
