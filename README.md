# Erneys Launcher v0.2
Android 11+ rootsuz, Samsung Galaxy A56 5G odaklı yerel Java launcher. Özgün koyu, cam görünümlü tasarım.

## Kurulum
Actions → Android APK → başarılı çalışma → Artifacts → APK ZIP. ZIP'i aç ve app-debug.apk dosyasını kur. Başlatıcının ayarlarında **Varsayılan başlatıcı olarak seç** düğmesini kullan veya Ayarlar → Uygulamalar → Varsayılan uygulamalar → Ana ekran uygulaması. Android seçim ekranı kullanıcı onayı ister.

## Özellikler
- Yerel ana ekran, kayan çekmece, gerçek uygulama simgeleri, paket araması, sıralama, gizleme, sabitleme, isim değiştirme, uygulama bilgisi/kaldırma, kullanım geçmişi, sayfalama.
- Animasyon ayarları: süre, yay kuvveti, mesafe, üç eğri, basma esnemesi, parmağa bağlı sürükleme, sistem animasyonlarına saygı, azaltılmış hareket, dokunsal geri bildirim.
- Dört yönlü hareketler için 12 atanabilir eylem.
- Dokuz tema, altı vurgu rengi, kart opaklığı, köşe yarıçapı, etiket, saat, tarih, pil, düzen, grid ve arama ayarları.
- Launcher içi kontrol merkezi: medya/zil ses düzeyi, launcher parlaklığı, flaş desteklenirse fener, sistem ayar panelleri.
- İzin verilirse NotificationListenerService ile cihaz üzerindeki bildirimler; açma, tek tek silme, tüm silinebilirleri temizleme, önizleme ve kalıcı bildirim filtreleme.
- Sistem araçları: cihazın desteklediği ayar sayfaları ve telefon/kamera/dosya/alarm/zamanlayıcı kısayolları.
- Çevrimdışı, telemetri ve internet izni yok.

Sistem kontrol merkezi / durum çubuğu değiştirilmez; özel paneller başlatıcının içindedir. Wi-Fi, Bluetooth ve benzeri kısayollar Android'in kendi sayfalarını açar. Bazı ayar sayfaları ROM'a göre bulunmayabilir. Bildirim erişimi isteğe bağlıdır. APK debug imzalıdır; farklı CI imzaları nedeniyle eski sürüm kaldırılması gerekebilir. Cihaz üstü performans testi gerekir.

## Build
Android SDK 35, Java 17, Gradle 8.11.1. GitHub Actions debug APK üretir.
