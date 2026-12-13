# Veri envanteri — Karakutu (v2)

> **Bu metin bir taslaktır; yayından önce bir hukukçu tarafından gözden geçirilmelidir.**

İnceleme tarihi: 12 Aralık 2026 · İncelenen kod: `web/index.html` (3625 satır), `web/arac-veritabani.js`, `android/app/src/main/AndroidManifest.xml`, `android/app/src/main/java/app/corsaobd/MainActivity.java`, `.github/workflows/*.yml`.
Satır numaraları bu tarihteki `v2` dalına göredir; kod değiştikçe kayabilir.

## 1. Özet (en önemli bulgular)

- **Uygulama sunucuya veri göndermiyor.** `fetch`, `XMLHttpRequest`, `sendBeacon`, `WebSocket`, analiz/reklam SDK'sı, çerez yok (`grep` sonucu boş). Hesap/oturum açma yok.
- **[ÇÖZÜLDÜ 12.12.2026 — yazı tipleri web/fonts altına gömüldü, artık üçüncü taraf isteği yok]** ~~Tek üçüncü taraf isteği: Google Fonts.~~ `web/index.html:7-8` → `fonts.googleapis.com` (CSS) ve dolaylı olarak `fonts.gstatic.com` (yazı tipi dosyaları). Sayfa açılınca kullanıcının **IP adresi, tarayıcı bilgisi (User-Agent) ve Referer** Google'a gider.
  - Web sürümünde: her açılışta (önbellek yoksa) gerçekleşir.
  - Android uygulamasında: şu an `INTERNET` izni yok → istek başarısız olur, veri gitmez. **Wi-Fi adaptör desteği (T2) için `INTERNET` izni eklenince istek gerçekleşmeye başlar.**
  - **Öneri:** yazı tiplerini `web/` içine gömün (self-host). Böylece üçüncü taraf isteği tamamen kalkar ve metinlerdeki Google Fonts maddesi silinebilir.
- **Tüm veriler cihazda** (`localStorage` + `IndexedDB`). Kullanıcı yalnızca kendi isteğiyle dışa aktarır (paylaş menüsü, pano, İndirilenler).
- **Kişisel veri sayılabilecekler:** şasi numarası (VIN), kilometre, Bluetooth adaptörün MAC adresi, yakıt istasyonu adı, kayıt tarih-saatleri, kullanıcının yüklediği 3D model dosyası.
- **Konum yok.** GPS/`geolocation` kullanılmıyor; `BLUETOOTH_SCAN` izni `neverForLocation` ile tanımlı.
- **Dikkat:** `android:allowBackup="true"` (`AndroidManifest.xml:15`). Android Otomatik Yedekleme açıksa uygulama verileri (WebView depolaması dahil) kullanıcının Google hesabındaki yedeğe kopyalanabilir. Bu geliştiricinin erişebildiği bir aktarım değildir ama gizlilik metninde belirtildi. İstenmezse `allowBackup="false"` veya `dataExtractionRules` ile hariç tutulabilir (android-gelistirici kararı).
- **Web barındırma:** `.github/workflows/pages.yml` → web sürümü GitHub Pages'te. GitHub sunucuları ziyaretçi IP adresini teknik günlüklerde işler (barındırma sağlayıcısı). Alan adına geçişte (K6/W6) aynı not barındırma sağlayıcısı için geçerli.

## 2. Ağ istekleri

| Hedef | Nerede | Giden veri | Not |
|---|---|---|---|
| `fonts.googleapis.com`, `fonts.gstatic.com` | `web/index.html:7-8` | IP, User-Agent, Referer, istek zamanı | Self-host önerilir |
| GitHub Pages (web sürümü sunucusu) | `.github/workflows/pages.yml` | IP, User-Agent (sunucu günlüğü) | Barındırma; uygulama verisi gitmez |
| ELM327 adaptör (BT / BLE / USB seri; yakında Wi-Fi TCP `192.168.0.10:35000`) | `web/index.html:1588, 1600-1612, 1634-1638`; `MainActivity.java:155-211`; `docs/ANDROID-KOPRU.md` | OBD komutları ve araç yanıtları | Kullanıcının kendi cihazı; internet değil, yerel bağlantı |

Bulunmayanlar: `fetch(`, `XMLHttpRequest`, `sendBeacon`, `WebSocket`, `gtag`, `analytics`, `serviceWorker`, harici `<script src>`, harici görsel. `web/arac-veritabani.js` içinde ağ çağrısı yok (yalnızca statik veri).

## 3. Cihazda saklanan veriler

### 3.1 `localStorage`

| Anahtar | Yazıldığı yer | İçerik | Kişisel veri? |
|---|---|---|---|
| `corsaobd.set` | `index.html:1646, 1651` | Ayarlar: bağlantı türü, baud, protokol, dil (`1654`), tema, renk, motor hacmi, depo, yakıt fiyatı, araç kütlesi; **seçili aracım** `myVeh` (marka/model/yıl, **km, isteğe bağlı VIN**; `2929-2930, 2984`); **Ön Kontrol (Araç Veri Değerlendirmesi) aracı** `exVeh` (`3209`); **son Bluetooth adaptör MAC adresi** `btAddr` (`1636`) | Evet (VIN, km, MAC) |
| `corsaobd.an` | `index.html:1818-1819` | Sürüş analizi istatistikleri (hız/devir kutuları, en iyi değerler) | Dolaylı (araç kullanımı) |
| `corsaobd.px` | `index.html:1945-1946, 2058` | Yakıt: depo dolumları (tarih, **istasyon adı** — serbest metin ≤40 karakter, litre, km) | Dolaylı |
| `corsaobd.clr` | `index.html:2268, 2299` | Arıza kodu silme günlüğü: tarih, silinen kodlar, km (son 20) | Dolaylı |
| `corsaobd.ex` | `index.html:2989-2990` | Ön Kontrol modu bitiş zamanı (`until`) | Hayır |

### 3.2 `IndexedDB` — veritabanı `corsaobd`, depo `kv` (`index.html:2620`)

| Anahtar | Yazıldığı yer | İçerik |
|---|---|---|
| `glb` | `2631, 2637` | Kullanıcının yüklediği 3D model dosyası (.glb) ve dosya adı; "Varsayılana dön" ile silinir |
| `trends` | `2010` | Sürüş oturumu eğilimleri (tarih, km, yakıt) |
| `bb:list`, `bb:<id>` | `2070, 2086` | "Olay kaydı" (eski adı "Kara kutu"; ürün adıyla karışmaması için uygulamada yeniden adlandırılacak): olay anında sensör değerleri (hız, devir, sıcaklık, voltaj…; `BBK` listesi `2061`) |
| `rec:list`, `rec:<id>`, `rep:<id>`, `pdf:<id>` | `2406, 2440` | Sürüş kayıtları: CSV, HTML rapor, PDF; araç bilgisi |
| `ex:list`, `ex:<id>` | `3236` | Araç Veri Değerlendirmeleri (Ön Kontrol), son 30; araç bilgisi **VIN dahil** (`3203`), km, arıza kodları |

Silme: kayıtlar uygulama içinden tek tek silinebilir (`2086`, `2440`); tümü uygulama verisini temizleme / kaldırma veya tarayıcıda site verilerini silme ile silinir.

## 4. Araçtan okunan veriler

- Canlı sensör değerleri (OBD Mod 01): hız, devir, sıcaklıklar, gaz konumu, yakıt düzeltmeleri vb. (`index.html:888-917` PID tablosu).
- Arıza kodları: kayıtlı (Mod 03), bekleyen (Mod 07); silme (Mod 04) — kullanıcı onayıyla (`2299`).
- **VIN** (Mod 09 PID 02), kalibrasyon kimliği (09/04), motor beyni adı (09/0A), akü voltajı (`ATRV`) (`index.html:2453`); "Araç bilgisi" dışa aktarımında JSON'a yazılır (`2457`).
- VIN ayrıca kullanıcı tarafından elle girilebilir (isteğe bağlı alan, `2897`); yalnızca cihazda çözümlenir (`2888`).

## 5. Dışa aktarım (yalnızca kullanıcı başlatır)

- Paylaş menüsü (`navigator.share`): `1675, 1782, 1786, 3293-3294` — kullanıcının seçtiği uygulamaya (WhatsApp, e-posta…) gider; bundan sonrası o uygulamanın sorumluluğunda.
- Pano: `1788, 2388, 3295`.
- Android: `AndroidOBD.saveFile/saveBase64` → İndirilenler klasörü (`MainActivity.java:218-251`; çağrı `index.html:1670, 2408`).
- Dosya türleri: CSV, JSON, HTML, PDF, TXT.

## 6. Diğer cihaz API'leri

| API | Yer | Amaç |
|---|---|---|
| Web Bluetooth (BLE) | `index.html:1600-1612` | BLE adaptöre bağlanma (tarayıcı kendi seçicisini gösterir) |
| Web Serial | `index.html:1588` | USB adaptör (masaüstü Chrome) |
| Hareket sensörü (`devicemotion`, ivmeölçer) | `index.html:3286-3291` | Ön Kontrol “Süspansiyon (telefon sensörü)” testi; yalnızca Ön Kontrol çalışırken dinlenir, değerler rapora puan olarak girer; Android'de izin gerekmez, iOS'ta sistem izni istenir |
| Screen Wake Lock | `index.html:2483` | Ekranı açık tutma (kullanıcı düğmesi) |
| `navigator.userAgent` | `index.html:1595, 1671, 1779` | Yalnızca iPhone tespiti; gönderilmez |
| `FLAG_KEEP_SCREEN_ON` | `MainActivity.java:49` | Bağlıyken ekran kapanmasın |
| Eşleşmiş BT cihaz listesi (ad + MAC) | `MainActivity.java:128-151` | Adaptör seçimi; yalnızca seçilen MAC saklanır |

## 7. Android izinleri (şu an)

| İzin | Satır | Not |
|---|---|---|
| `BLUETOOTH` (maxSdk 30) | `AndroidManifest.xml:5` | Android 11 ve öncesi |
| `BLUETOOTH_ADMIN` (maxSdk 30) | `:6` | Android 11 ve öncesi |
| `BLUETOOTH_CONNECT` | `:8` | Çalışma zamanında istenir (`MainActivity.java:131-132`) |
| `BLUETOOTH_SCAN` + `neverForLocation` | `:9` | Konum türetilmez |
| `uses-feature bluetooth required=false` | `:11` | BT'siz cihazlara da kurulur |

Planlanan (T2/T3, `docs/ANDROID-KOPRU.md`): `INTERNET` (Wi-Fi adaptör TCP), muhtemelen `ACCESS_NETWORK_STATE`/`ACCESS_WIFI_STATE`; Android 17 hedeflenince `ACCESS_LOCAL_NETWORK`; USB host (`uses-feature android.hardware.usb.host`, izin diyaloğu sistemden). Konum izni **eklenmemeli**.

## 8. Uygulamada olmayanlar

Hesap, e-posta, ad-soyad, telefon numarası, rehber, fotoğraf/kamera, mikrofon, konum, reklam kimliği, analiz, çökme raporu SDK'sı, uygulama içi satın alma (henüz yok; Araç Veri Değerlendirmesi "200 TL yakında" notu `3212`).

> Bu envanter değişirse (ör. çökme raporu T8 sunucuya gönderilirse, ödeme eklenirse, Google Fonts kaldırılırsa) `google-play-veri-guvenligi.md` ve `web/site/gizlilik.html` birlikte güncellenmelidir.

## 9. Yedekleme (A1)

- `android:allowBackup="true"` korunur; Android 12+ `dataExtractionRules` (`res/xml/data_extraction_rules.xml`), Android 11 ve öncesi `fullBackupContent` (`res/xml/backup_rules.xml`).
- Yedeğe yalnızca uygulama verisi (WebView localStorage/IndexedDB, `app_webview/`) girer: kullanıcının **kendi** Google yedeği ve cihazdan cihaza aktarım; önbellekler hariç. Geliştiriciye veri ulaşmaz — gizlilik metnindeki "kullanıcının kendi Google yedeğine kopyalanabilir" ifadesiyle uyumlu.
