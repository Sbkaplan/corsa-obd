# Android izin gerekçeleri

> **Bu metin bir taslaktır; yayından önce bir hukukçu tarafından gözden geçirilmelidir.**

Amaç: her izin için (a) uygulama içinde, sistem diyaloğundan **önce** gösterilecek kısa açıklama, (b) Google Play incelemesi / Play Console beyanları için gerekçe.
Dayanak: `AndroidManifest.xml` (12.12.2026) ve `docs/ANDROID-KOPRU.md` (v2 planı). Manifest değişikliği android-gelistirici'nin işidir (G3); bu belge yalnızca metinleri verir.

Kaynaklar:
- [Bluetooth permissions](https://developer.android.com/develop/connectivity/bluetooth/bt-permissions) — `BLUETOOTH_SCAN` için `neverForLocation` ile konum izni gerekmez.
- [Local network permission](https://developer.android.com/privacy-and-security/local-network-permission) — Android 17 (API 37) hedefleyen uygulamalarda yerel ağ erişimi `ACCESS_LOCAL_NETWORK` çalışma zamanı iznine bağlı; izin “Yakındaki cihazlar” grubunda, kullanıcı Bluetooth iznini verdiyse ayrıca sorulmayabilir. targetSdk 36'da (G1) zorunlu değil.
- [USB host](https://developer.android.com/develop/connectivity/usb/host) — manifest izni yok; sistem cihaz bazında onay diyaloğu gösterir.

## Genel ilke

- **Konum izni istenmez.** (Bluetooth taraması `neverForLocation`; Wi-Fi bağlantısı sabit IP'ye yapılır, ağ taraması yok.)
- İzin yalnızca kullanıcı ilgili bağlantı türünü seçip “Bağlan”a bastığında istenir; açılışta toplu izin istenmez.
- Reddedilirse uygulama çökmez; diğer bağlantı türleri ve kayıtlı raporlar kullanılabilir kalır.

## 1. Bluetooth

| İzin | API | Durum |
|---|---|---|
| `BLUETOOTH`, `BLUETOOTH_ADMIN` (`maxSdkVersion=30`) | ≤ 30 | Kurulumda verilir, diyalog yok |
| `BLUETOOTH_CONNECT` | ≥ 31 | Çalışma zamanı (“Yakındaki cihazlar”) |
| `BLUETOOTH_SCAN` + `usesPermissionFlags="neverForLocation"` | ≥ 31 | Çalışma zamanı (“Yakındaki cihazlar”) |

**Kullanıcıya (TR):**
> **Adaptörünüze bağlanmak için Bluetooth izni gerekiyor**
> Uygulama yalnızca telefonunuzla eşleştirdiğiniz OBD adaptörünü bulmak ve ona bağlanmak için “Yakındaki cihazlar” iznini kullanır. Konumunuz kullanılmaz, başka cihazlara bağlanılmaz.

**User (EN):**
> **Bluetooth permission is needed to connect to your adapter**
> The app uses “Nearby devices” only to find and connect to the OBD adapter you paired with this phone. Your location is not used.

**Google'a gerekçe:** Uygulamanın temel işlevi, araçtaki ELM327 OBD-II adaptörüyle Bluetooth seri (SPP/RFCOMM, UUID 00001101-…) veya BLE üzerinden haberleşmektir. `BLUETOOTH_CONNECT`: eşleşmiş cihaz listesini okumak ve sokete bağlanmak (`MainActivity.java` `devices()`, `connect()`). `BLUETOOTH_SCAN`: bağlanmadan önce `cancelDiscovery()` çağrısı ve ileride eşleşmemiş adaptör araması için; `neverForLocation` beyan edildi, tarama sonuçlarından konum türetilmez. Konum izni yoktur.

Not (android-gelistirici): şu anki kod yalnızca eşleşmiş cihazları listeliyor; `BLUETOOTH_SCAN` gerçekten gerekli değilse kaldırmak inceleme yüzeyini küçültür (`cancelDiscovery` API 31+ için `BLUETOOTH_SCAN` ister — kaldırılırsa bu çağrı try/catch içinde kalmalı; mevcut kod zaten öyle).

## 2. İnternet / yerel ağ (Wi-Fi adaptör)

| İzin | Not |
|---|---|
| `INTERNET` | Normal izin, diyalog yok. Wi-Fi adaptöre TCP soketi (`192.168.0.10:35000`) için zorunlu |
| `ACCESS_NETWORK_STATE` / `ACCESS_WIFI_STATE` (isteğe bağlı) | Normal izin. “Adaptörün Wi-Fi ağına bağlı mısınız?” kontrolü için kullanılacaksa |
| `ACCESS_LOCAL_NETWORK` | Yalnızca targetSdk ≥ 37 olunca; çalışma zamanı izni |

**Kullanıcıya (TR) — yalnızca `ACCESS_LOCAL_NETWORK` diyaloğundan önce:**
> **Wi-Fi adaptörüne bağlanmak için yerel ağ izni gerekiyor**
> Telefonunuz adaptörün Wi-Fi ağına (ör. “WiFi_OBDII”) bağlıyken uygulama yalnızca adaptörün adresine bağlanır. İnternete veri gönderilmez, ağdaki diğer cihazlar taranmaz.

**User (EN):**
> **Local network permission is needed for Wi-Fi adapters**
> While your phone is on the adapter's Wi-Fi (e.g. “WiFi_OBDII”), the app connects only to the adapter's address. No data is sent to the internet and other devices are not scanned.

**Google'a gerekçe:** Wi-Fi tipi ELM327 adaptörler kendi erişim noktasını açar ve TCP 35000 portunda seri köprü sunar. Uygulama kullanıcı “Wi-Fi” bağlantısını seçtiğinde bu adrese tek bir TCP soketi açar (`connectWifi(host, port)`, `docs/ANDROID-KOPRU.md`). Uygulamanın sunucusu, analiz veya reklam bağlantısı yoktur.

⚠ `INTERNET` eklenince WebView içindeki Google Fonts bağlantısı (`web/index.html:7-8`) da çalışmaya başlar → Data safety cevabı değişir. **Yazı tiplerini APK içine gömün** (bkz. `veri-envanteri.md`, `google-play-veri-guvenligi.md`). İsteğe bağlı sertleştirme: `WebViewClient.shouldInterceptRequest` ile `file://` dışı istekleri engellemek.

## 3. USB (OTG seri adaptör)

| Beyan | Not |
|---|---|
| `<uses-feature android:name="android.hardware.usb.host" android:required="false" />` | USB host'u olmayan telefonlara da kurulsun |
| (isteğe bağlı) `USB_DEVICE_ATTACHED` intent-filter + `device_filter.xml` (CH340, FTDI, PL2303, CP210x VID/PID) | Adaptör takılınca uygulamayı önerir |
| Çalışma zamanı | `UsbManager.requestPermission()` → sistem diyaloğu (cihaz bazında) |

**Kullanıcıya (TR) — sistem diyaloğundan önce:**
> **USB adaptöre erişim izni**
> Takılı USB OBD adaptörüyle haberleşmek için telefon sizden onay isteyecek. Uygulama yalnızca bu adaptörle veri alışverişi yapar.

**User (EN):**
> **Access to the USB adapter**
> Your phone will ask you to allow access to the connected USB OBD adapter. The app only exchanges data with this adapter.

**Google'a gerekçe:** Bazı kullanıcılar kablolu (USB-OTG) ELM327 adaptör kullanır; uygulama bu seri cihazla (CH340/FTDI/PL2303/CP210x) OBD komutları alışverişi yapar. Erişim, Android'in cihaz bazlı USB onay diyaloğuyla verilir.

## 3b. Ön plan hizmeti ve bildirim (2.2, P0-10)

| İzin | API | Durum |
|---|---|---|
| `FOREGROUND_SERVICE` | ≥ 28 | Normal izin, diyalog yok |
| `FOREGROUND_SERVICE_CONNECTED_DEVICE` | ≥ 34 | Normal izin; Play Console'da **ön plan hizmeti beyanı** gerekir |
| `CHANGE_NETWORK_STATE` | — | Normal izin. Android 14+ `connectedDevice` türünün çalışma anı önkoşulu (BT izni verilmeden Wi-Fi/USB adaptörle de hizmet başlayabilsin). Uygulama ağ ayarı değiştirmez |
| `POST_NOTIFICATIONS` | ≥ 33 | Çalışma zamanı; ilk kez araca bağlanırken/ön kontrol başlarken istenir |

**Kullanıcıya (TR) — bildirim izni diyaloğundan önce:**
> **Bağlantı sürerken bildirim gösterilecek**
> Araca bağlıyken ve ön kontrol sürerken bildirim çubuğunda “Araç verisi okunuyor” yazar. Böylece ekran kapansa ya da başka uygulamaya geçseniz de bağlantı kopmaz. Reklam ya da başka bildirim gönderilmez.

**User (EN):**
> **A notification is shown while connected**
> While connected to your car and during a pre-check, “Reading vehicle data” appears in the notification bar so the connection is not dropped when the screen turns off or you switch apps. No ads or other notifications are sent.

**Google'a gerekçe (Play Console › Uygulama içeriği › Ön plan hizmetleri — tür: Bağlı cihaz / `connectedDevice`):**
- **Ne yapıyor:** Kullanıcının araçtaki OBD-II adaptörüyle (Bluetooth SPP, Wi-Fi TCP ya da USB-OTG seri) kurduğu bağlantıyı ve ölçümü sürdürür. Hizmet yalnızca kullanıcı “Bağlan”a bastıktan sonra ya da “Ön Kontrol” testini başlattığında açılır; bağlantı kesilince / test bitince kapanır. Bildirimde sürekli “Araç verisi okunuyor — Karakutu” yazar (⬜ Android `ObdService` bildirim metninde hâlâ eski ad var; android-gelistirici değiştirecek — Play beyanındaki ekran görüntüsü/video ondan sonra alınmalı).
- **Neden `connectedDevice`:** Hizmetin tek amacı harici bir donanımla (OBD adaptörü) etkin haberleşmeyi sürdürmektir; Android'in tanımındaki “Bluetooth, USB, ağ üzerinden harici cihazla etkileşim” kapsamına girer. Konum, medya, veri eşitleme yoktur.
- **Kullanıcıya etkisi / ertelenemezlik:** Ön kontrol testi (rölanti, hızlanma, frenleme ölçümleri) sürüş sırasında saniyede birkaç kez veri okur; sistem süreci durdurursa ölçüm yarıda kalır ve kullanıcı testi baştan yapmak zorunda kalır. Bu iş WorkManager ile ertelenemez ya da bölünemez; kullanıcı tarafından başlatılır ve kullanıcı görürken sürer.
- **Kullanıcı kontrolü:** Bildirimden uygulamaya dönülür; uygulamada “Bağlantıyı kes” ya da uygulamayı kapatma hizmeti durdurur. Hizmet kendiliğinden yeniden başlamaz (`START_NOT_STICKY`).
- **Demo videosu (beyan formu ister):** bağlan → bildirim görünür → ekran kapat/aç, veri akıyor → bağlantıyı kes → bildirim kalkar. (👤 kaydedilecek)

## 4. Diğer (izin gerektirmeyen ama açıklanması iyi olanlar)

| Özellik | Not |
|---|---|
| Ekranı açık tutma (`FLAG_KEEP_SCREEN_ON`) | İzin gerekmez. Araç bağlıyken gösterge açık kalsın (uygulamadan aç/kapa: `keepScreenOn`) |
| Hareket sensörü (ivmeölçer) | Android'de izin gerekmez; yalnızca Ön Kontrol sekmesindeki süspansiyon testinde. Yüksek örnekleme (>200 Hz) istenirse `HIGH_SAMPLING_RATE_SENSORS` gerekir — şu an WebView `devicemotion` kullanıyor, gerekmez |
| Dosya paylaşma (PDF rapor) | İzin gerekmez: dosya uygulama önbelleğine yazılır, Android paylaşım penceresine geçici okuma izniyle (`FileProvider`) verilir |
| Dosya seçme (3D model .glb) | İzin gerekmez: sistem dosya seçicisi; yalnızca kullanıcının seçtiği dosya okunur |
| Dosya kaydetme (İndirilenler) | API 29+ MediaStore, izin yok. API 23–28'de uygulamaya özel klasör (`getExternalFilesDir`), izin yok |

## 5. Kesinlikle eklenmemesi gerekenler

`ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`, `ACCESS_BACKGROUND_LOCATION`, `READ/WRITE_EXTERNAL_STORAGE`, `MANAGE_EXTERNAL_STORAGE`, `QUERY_ALL_PACKAGES`, `READ_PHONE_STATE`. Bunlar ek beyan formları ve ret riski getirir; uygulamanın işlevi için gerekmez.
