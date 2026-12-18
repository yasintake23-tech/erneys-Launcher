# Erneys Launcher

Samsung Galaxy A56 5G odaklı, rootsuz kullanılabilen özgün Android launcher.

## v0.1.0
- HOME uygulaması olarak seçilebilir
- Yüklü uygulamaları listeleyen çekmece ve anlık arama
- Dinamik tarih/saat, hızlı erişim, gece teması
- Uygulamaları açma, geri ile ana ekrana dönme
- GitHub Actions ile her main push sonrası **debug APK**

## APK kurulumu
GitHub **Actions** > **Android APK** > başarılı çalışma > **Artifacts** > **Erneys-Launcher-v0.1-debug** ZIP dosyasını indir. ZIP'ten `app-debug.apk` çıkarıp kur. Android ayarlarından Varsayılan uygulamalar > Ana ekran uygulaması > Erneys Launcher seç.

## Notlar
Bu sürüm bir MVP'dir; sistem bildirim çubuğunun veya Quick Settings'in yerini almaz. Uygulama çekmecesinde cihazdaki uygulamaları listelemek için yalnızca LAUNCHER intent sorgusu kullanılır. Widget, bildirim listener ve overlay izinleri henüz eklenmedi. Root veya Shizuku gerektirmez.

## Derleme
Android SDK 35, Java 17, Gradle 8.11.1:
`gradle :app:assembleDebug`
