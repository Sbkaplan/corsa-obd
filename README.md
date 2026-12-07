# Corsa OBD

Opel Corsa D (2011, 1.2 A12XER) için OBD-II uygulaması. Android multimedya ekranında tam ekran çalışır.

- `web/index.html`: arayüzün tamamı (gösterge, canlı veri, yakıt, arızalar, grafik, araç, konsol, ayarlar). Tarayıcıda tek başına da açılır.
- `android/`: arayüzü tam ekran gösteren ve ekranın klasik Bluetooth'uyla ELM327 adaptörüne bağlanan Android kabuğu.
- `.github/workflows/build-apk.yml`: her `main` gönderiminde APK'yı derler.

## APK'yı almak
1. GitHub'da depoyu açın → **Actions** → en son "APK derle" çalışması.
2. Alttaki **Artifacts** bölümünden `CorsaOBD-apk` dosyasını indirin, zip'i açın.
3. `app-debug.apk` dosyasını USB bellekle ekrana kopyalayıp kurun (bilinmeyen kaynaklara izin vermeniz gerekebilir).

## İlk bağlantı
1. Adaptörü OBD soketine takın, kontağı açın.
2. Ekranın Android Bluetooth ayarlarından adaptörle eşleştirin (PIN genelde 1234 veya 0000).
3. Corsa OBD → Bağlan → adaptörü seçin. Sonraki açılışlarda kendiliğinden bağlanır.
