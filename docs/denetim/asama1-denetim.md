# Aşama 1 denetimi: mimari, uç durumlar, güvenlik/QA

- Tarih: 12 Aralık 2026 · Rol: Codebase Auditor + EdgeCase/Failsafe + QA/Security · **Salt okuma** (kod değiştirilmedi)
- İncelenen: `web/index.html` (4.134 satır, 1.432.756 bayt; diğer ajanlar düzenlerken alınan anlık görüntü, satır no'ları ±25 kayabilir), `MainActivity.java`, `BillingBridge.java`, `AndroidManifest.xml`, `build.gradle`, `.github/workflows/v2-build.yml`
- Ölçüm betikleri: `/tmp/denetim/scripts/{shots,flow,drop,perf,stress}.py` · Ekran görüntüleri: `docs/denetim/ekran/` (75 dosya; `412-*` telefon, `1024-*` araç ekranı)
- Sınır: Playwright + SwiftShader (yazılımsal GPU) ve `?test-demo` sahte araç. Gerçek adaptör, gerçek Android WebView ve Android 16 davranışı **denenmedi**

---

## 1. Mimari haritası

### 1.1 `web/index.html` modülleri (satır aralıkları)
| Satır | Modül | Not |
|---|---|---|
| 7–122, 127–489, 900–998 | CSS (4 ayrı `<style>`) + yazı tipleri | Bölünmüş: `s123`, S2/S3 ekleri sonradan eklenmiş |
| **125** | `glbFast72`: gömülü 3D model (base64, **903.596 karakter**, tek satır) | Dosyanın **%63'ü** |
| 490–998 | HTML iskeleti: 8 sayfa (`p-dash`, `p-gauges`, `p-fuel`, `p-dtc`, `p-chart`, `p-live`, `p-info`→dash, `p-exp`, `p-settings`), modallar, dock | |
| 1008–1312 | `core`: PID tablosu, `parseResponse`, DTC çözümleme, `BRAND`, `DEMO` gölge depo, **`RO` salt okunur** (1118), **`ELM`** kuyruk (1174), **`OBD`** (1198), `DemoTx` (1253) | DOM'suz, en temiz bölüm |
| 1314–1835 | `car3d`: bağımlılıksız WebGL; prosedürel gövde + GLB ayrıştırıcı | Açılışta prosedürel ağ her durumda kuruluyor |
| 1836–3791 | Ana betik (tek `{…}` bloğu): taşıyıcılar `SerialTx`/`BleTx`/`AndroidTx` (1839–1915), durum `S` (1916+), S2 koşullar (1941), S3 demo (1961), PDF üretici (1994), konsol (2120), analiz/yakıt (2155–2283), gelişmiş analiz + kara kutu (2284–2428), muayene/Mod 06 (2429), Mod 22 (2447), **sorgu döngüsü** (2463), **bağlantı/yeniden bağlanma** (2485–2535), sayfalar (2536–2860), adaptör testi T6 (2883), kadranlar `GZ` (2949), çizim döngüsü `frame` (3070), 3D model seçimi (3083), **araç veritabanı `VDB`** (3105–3336), araç profili `VEH` (3337), **Ön kontrol `EX`** (3451–3766), açılış/`autoStart` (3786) | ~2.000 satırlık tek kapsam |
| 3793–4132 | `i18n`: `EN` haritası + DOM gezen çevirici (MutationObserver) | Satır 3780, 4106: 12 KB'lık tek satırlar |

### 1.2 Veri depoları
| Depo | Anahtar | İçerik | Sınır |
|---|---|---|---|
| localStorage | `corsaobd.set` | Ayarlar, araç, BT adresi, `terms` onayı | — |
| localStorage | `corsaobd.an` | Hız kutuları, kalibrasyon | — |
| localStorage | `corsaobd.px` | Harita, yol tipi, depo dolumları | `tanks` 50 |
| localStorage | `corsaobd.clr` | Kod silme günlüğü | 20 |
| localStorage | `corsaobd.ex` | **Ön kontrol süresi `until`** | (ücret kapısı adayı: düzenlenebilir) |
| IndexedDB `corsaobd` / `corsaobd-demo` → store `kv` | `rec:list`, `rec:<id>`, `rep:<id>`, `pdf:<id>` | Kayıt CSV/HTML/PDF | 20 kayıt (eskiler silinir) |
| aynı | `ex:list`, `ex:<id>` | Ön kontrol raporları | Liste 30; **eski `ex:<id>` silinmiyor** (yetim kayıt) |
| aynı | `bb:list`, `bb:<id>`, `trends`, `glb` | Kara kutu, eğilimler, kullanıcı modeli | 30 / 200 |
| Android SharedPreferences | `billing.consumables` | Tüketilebilir ürün kimlikleri | — |

- `idb()` (≈3084) **her çağrıda yeni bağlantı açıyor, kapatmıyor**: uzun oturumda tutamak sızıntısı, ileride sürüm yükseltmesi (`onblocked`) kilitlenir.

### 1.3 Köprü ve iş akışları
- JS → Java: `window.AndroidOBD.*` (BT/Wi-Fi/USB, `write`, `saveFile/Base64`, `billing*`). Java → JS: `AndroidOBD_onEvent/onData`.
- Bağlantı: `connect()` → `tx.open` → `ELM` → `OBD.init` (ATZ→ATWS→ATD yedekli, PID bitmap) → `online()` → `poll()`. Kopma: `lost()` 2/5/10 sn 3 deneme.
- Ön kontrol: `begin()` → `loop()` (sorgu döngüsünü duraklatır, kendi döngüsü) → `feed()` algılayıcılar → `finish()` → `scoreAll()` → IDB.
- Ödeme: Java köprüsü hazır, **JS tarafında tek satır yok** (yalnızca "Ücretli kullanım (200 TL) yakında" metni, ≈3677).

### 1.4 Teknik borç ve riskli noktalar
- **Dev tek dosya + global durum:** `S`, `AN`, `XS`, `PX`, `BB`, `REC`, `RC`, `SCAN` aynı kapsamda; modüller birbirinin durumunu doğrudan değiştiriyor (ör. `EX` `S.pausePoll`'u yönetiyor). Test edilebilir tek parça `core`.
- **Çift araç veritabanı:** `VDB` hem `index.html` içinde (3105) hem `web/arac-veritabani.js`'de; JS dosyası **hiç yüklenmiyor**, ama CI APK'ya kopyalıyor → sessizce ayrışır.
- **Tekrar eden kod:** 6+ ayrı canvas çizici (`drawChart`, `drawGrid`, `drawMap`, `drawSpark`, `drawBB`, `drawIdeal`, `PDF.lineChart`, `drawGauge`) aynı dpr/boyut kodunu tekrar ediyor; `avg/med/sdv` iki kez tanımlı (2289, 3456).
- **Ölü / artık kod:** `R.lost=true` (3741) set ediliyor ama hiçbir yerde okunmuyor; Ayarlar'da "Adaptör olmadan denemek için sahte bir araç." yardım metni kaldırılmış demo seçeneğine ait; "Ayarlar'dan Demo modunu seçin" boş durum metni (Canlı veri) da öyle.
- **i18n yaklaşımı:** DOM metnini sonradan çeviriyor; 12 KB'lık tek satır sözlükler, regex yedekleri (RX0/RX). Yeni metin eklemek hataya açık; EN taramasında görünür sayfalarda Türkçe kalan bulunmadı (iyi).
- **Performans (ölçüldü):**
  - Gömülü model: 903.596 base64 karakter → 662 KB GLB. Ek yük: DCL +70–80 ms (CPU 1×), **+180 ms (CPU 4×)**; `atob` 4 / 21 ms, ayrıştırma + GPU yükleme **55 / 179 ms**. Bellekte metin düğümü + `textContent` kopyası + `replace` kopyası + ArrayBuffer ≈ 2,5–3 MB geçici. Asıl sorun boyut değil, **3D'nin sürekli çizimi** (aşağıda).
  - Açılış (412×915): DCL 0,71 sn (1×) / **1,66–1,89 sn (4×)**; başlangıçta ~1 sn betik.
  - 10 dk demo sürüş (CPU 4×, SwiftShader): Sürüş sayfasında (3D açık) **15–33 FPS** ve sorgu hızı **7,6–19 istek/sn**; diğer sayfalarda 55–60 FPS ve **30–40 istek/sn** → **3D, sorgu döngüsünü yarıya/dörtte bire düşürüyor**. Bellek (GC sonrası) 3,6 → 6,1 MB, sızıntı yok; `S.hist` anahtar başına 5.000 ile sınırlı; DOM düğümü Arızalar'da geçici 14.300'e çıkıp geri düşüyor.
  - `Car3D` prosedürel gövdeyi (260×78 ızgara) GLB kullanılsa da açılışta kuruyor; 3D "Gizle" seçiliyken de model yükleniyor.
- **Sürüm dışı riskler:** `minifyEnabled false` (APK kolay değiştirilir), WebView `onRenderProcessGone` yok (düşük bellekli cihazda renderer ölürse uygulama kapanır).

---

## 2. Sağlam olanlar / amatör veya yarım görünenler

### Sağlam
- `RO` salt okunur katmanı: izin listesi, Mod 04 tek kullanımlık `isTrusted` belirteci, `ATCAF0` takibi. İyi düşünülmüş ve belgelenmiş.
- Klon dayanıklılığı: ATZ→ATWS→ATD, eksik AT komutlarını kaydetme, `SEARCHING` için 20 sn uzatma, adaptör testi (T6).
- DEMO ayrımı: gölge localStorage + ayrı IDB, damgalı PDF/dosya adları.
- "Kodlar silineli X km" (PID 31/4E/30) ön kontrolde kullanılıyor: satıcının kod silmesini yakalıyor (ürün için değerli).
- Kayıt kopmasında boşluk işaretleme (B2), 20 kayıt sınırı.

### Amatör / yarım görünen (ekran görüntüleriyle)
- **Terim karmaşası:** Dock ve başlık bir yerde "Ekspertiz" (`412-16-exp.png`, `1024-*`), başka yerde "Ön Kontrol" (`412-24`); rapor "Veri değerlendirme skoru", koşul ekranı "resmi ekspertiz yerine geçmez", başlatma onayı "Ekspertiz başlasın mı?", süre dolunca "Ekspertiz süresi doldu". Hukuki açıdan tek terime ("Ön kontrol") inmeli.
- **3D model ürünle uyumsuz:** Sürüş ekranında çatısında kompresör olan 70'ler "kas araba" (`412-10-dash.png`); ayar adı "Kas araba (Pixabay)". Türkiye'de Corsa/Clio kullanıcısına oyuncak görünüyor; ayrıca en pahalı bileşen.
- **Durum çubuğu:** 412'de "DEMO · De…" kesiliyor; 1024'te "Demo araç DEMO" + "DEMO · Demo araç" çift (`1024-10-dash.png`). Bağlı değilken başlıkta tek başına "–" (`412-01`).
- **Sayfa geçişinde üst boşluk kayması:** Bağlı değilken Canlı veri / Arızalar'da başlık ~60 px aşağı kayıyor, dock üstünde boş şerit (`412-02-bos-live.png`, `412-13-dtc.png`); `#main` yüksekliği 748 yerine 641 px.
- **Ayarlar › Bağlantı:** Demoda hiçbir seçenek seçili değil + kaldırılmış demo seçeneğinin yardım metni duruyor (`412-17-settings.png`, `1024-17-settings.png`).
- **Boş durum yanlış yönlendiriyor:** "Adaptörünüz yoksa Ayarlar'dan Demo modunu seçin" (Ayarlar'da demo yok).
- **Arızalar:** "Kodları sil" kodlar okunmadan etkin; "Okunmadı" etiketi ortalanmamış (`412-13`). Okuma hatası "Kod yok" gibi görünüyor (bkz. 3).
- **Kesik etiketler:** Kayıt ızgarasında "Silmeden beri …", "Komut edilen lam…", "Katalizör sıcaklığı …" (`412-14-chart-k2.png`); bazı kutularda grafik boş.
- **Jargon:** "Volumetrik verim (%)", "Komut edilen lambda", "Mod 03/07/0A" kullanıcı ekranında; "Benzin fiyatı" etiketi dizel araçta da aynı.
- **İlk açılış:** 412'de "Okudum, kabul ediyorum" düğme metni kenara dayanıyor (`412-00-sorumluluk.png`).
- **1024×600 araç ekranı:** DEMO şeridi + başlık + dock = 167 px (%28); içerik alanı 433 px. Ayarlar'da sol sütun yarı boş (`1024-17`). Ön kontrol formu tek ekrana sığmıyor.
- **Hata metinleri:** BT hatasında Java'nın ham İngilizce iletisi geçiyor ("Adaptöre bağlanılamadı: read failed, socket might closed or timeout, read ret: -1"; `MainActivity` 621, `AndroidTx` 1891). Wi-Fi'de `"Wi-Fi bağlantı hatası: " + e.getMessage()` aynı sorun.
- **Rapor:** 12 adımdan 6'sı, 9 kategoriden 4'ü ölçülmeden, arıza lambası yanıkken ve kategori %49 iken genel skor **80** (yeşil) çıktı (`412-26-exp-rapor*.png`).
- **APK'da çalışmayan düğmeler (kod incelemesi):** "Model yükle (.glb)" (WebChromeClient'ta `onShowFileChooser` yok), "Paylaş" (WebView'de `navigator.share` yok → yalnızca panoya metin; PDF paylaşılamıyor), "Ekranı açık tut" (WebView'de Wake Lock yok; zaten `FLAG_KEEP_SCREEN_ON` var → düğme gereksiz).

---

## 3. Kullanıcı hataları ve gerçek dünya senaryoları

| # | Senaryo | Şu an kod ne yapıyor (kanıt) | Risk | Önerilen çözüm |
|---|---|---|---|---|
| 1 | Kontak kapalı / motor çalışmıyor | Başlatmada `0100` yanıtsız → `ELM_ERR` "Kontağı açın" (1195, 1220) ✔. Sürüşte kontak kapanırsa `NO DATA` → `query01` `null` döner, `fails` artmaz (2476) → **değerler son haliyle donuk kalır**, kopma algılanmaz | Orta | `setVal` zaman damgası var: `fmt()`/kadranlarda `now - t > 3000` ise "—" göster; 10 sn tüm PID'ler `NO DATA` ise "Kontak kapandı" durumu + yoklamayı 2 sn'ye düşür |
| 2 | Yanlış araç seçimi (ön kontrolde) | Şasi no isteğe bağlı; "Araçtan oku" elle (≈3415); seçilen araç ile araçtan okunan VIN/PID 51 (yakıt türü)/motor hacmi **karşılaştırılmıyor**; beklenen 0–60, güç, ağırlık bu seçime göre puanlanıyor | **Yüksek** (ücretli rapor yanlış) | `begin()`'de `0902` otomatik oku; WMI/model yılı seçimle çelişirse engelleyici uyarı. PID 51 ≠ seçilen yakıt → durdur. Rapora "VIN: araçtan okundu / elle girildi / yok" yaz |
| 3 | Okuma hatası "kod yok" sanılır | Arızalar: `catch(e){DTCK[md]=[]}` (2650) → zaman aşımı "Kod yok" görünür. Ön kontrol: `d.dtc=null` (3511) ama `scoreAll` `(k.dtc||[]).length` → **0 kod gibi puanlanır** | **Yüksek** | Hata durumunu ayrı tut (`null` = okunamadı); UI "Okunamadı, tekrar deneyin"; puanda "Arıza kaydı" = ölçülmedi ve genel skor verilmez |
| 4 | Adaptör eşleşmemiş / PIN | Yalnızca eşleşmiş cihazlar listelenir; boşsa "Önce … eşleştirin" ✔ (1907). PIN (1234/0000) bilgisi yok; yanlış cihaz (kulaklık) seçilirse ATZ zaman aşımı → genel mesaj | Düşük | Boş listede "PIN genelde 1234 veya 0000" + Android BT ayarını açan düğme (`Settings.ACTION_BLUETOOTH_SETTINGS`); adı OBD/ELM/V-LINK içermeyen cihazlarda uyarı |
| 5 | Wi-Fi ağına bağlanmamış | Java 5 sn zaman aşımı + Türkçe mesaj ✔ (433). `findWifiNetwork` Wi-Fi yoksa `null` → soket mobil veriye gider | Düşük | Wi-Fi ağı yoksa bağlanmayı hiç deneme: "Telefon bir Wi-Fi ağına bağlı değil" + Wi-Fi ayarları düğmesi |
| 6 | Sahte klon | T6 adaptör testi ✔; init eksik komutları kaydediyor ✔. Ön kontrol öncesi adaptör testi **zorunlu değil** | Orta | Ücretli testten önce otomatik hızlı adaptör testi (≤3 sn); yanıt süresi >300 ms/PID veya `ATRV` yoksa "Bu adaptörle rapor güvenilir değil" ve satın almayı engelle |
| 7 | Test ortasında bağlantı kopması | **Doğrulandı (`drop.py`):** yeniden bağlanma ~2,5 sn'den uzun sürerse `EX.loop` `S.on=false` ile çıkıyor, yeniden bağlanınca **başlatılmıyor**; ekran "sürüyor" görünüyor, ölçüm `t` donuk, 30 dk sayaç akıyor (`R.lost` okunmuyor, 3741). Kısa kopmada ancak şans eseri devam ediyor | **Kritik** | `online()` içinde `if(EX.running()) EX.resume()`; `loop` `while(R&&!R.stop)` + `if(!S.on){await sleep(200);continue}`; kopmada başlıkta "Bağlantı koptu, test duraklatıldı" ve süre sayacını durdur |
| 8 | Motor soğukken test | Yalnızca rölanti testi 75 °C bekliyor (3536). **0–60, 3. viteste tam gaz (çekiş), gaz tepkisi (3000 dev/dk) soğuk motorda serbest**; demo raporunda 47 °C'de hızlanma ölçüldü | Yüksek (motor + yanlış puan) | Yol/tam gaz testleri `05 < 70 °C` iken kilitli: "Motor ısınıyor 47/70 °C"; soğuk ölçümler puana girmesin |
| 9 | Güvenli olmayan yerde hızlanma | Yalnızca metin uyarısı (3492, 3677). Testler pasif algılandığı için sürücüyü ekrana baktırıyor; sürerken dokunulabilir liste/"i" düğmeleri | **Yüksek** (can güvenliği + hukuk) | Hız > 5 km/s iken yalnızca büyük "sıradaki adım" metni, dokunma hedefleri gizli; sesli yönlendirme (Web Speech `speechSynthesis`); her yol testinden önce araç dururken "Güvenli, boş yoldayım" onayı; frenleme testinde "arkada araç yok" onayı |
| 10 | Ekran kapanması / arka plan | APK: `FLAG_KEEP_SCREEN_ON` ✔. Ama `visibilitychange`/`pagehide` yönetimi **yok**; arka planda `requestAnimationFrame` durur → `EX.tick` (süre dolumu, kara kutu) durur, sorgu `setTimeout` ile sürer; ön plan hizmeti yok → Android süreç öldürebilir. Tarayıcıda Chrome 5 dk sonra zincirli zamanlayıcıları dakikada 1'e kısar → ELM zaman aşımları kayar. iPhone/Bluefy'da JS tamamen durur | Yüksek | `visibilitychange` gizli → ön kontrolü duraklat + bildir; geri gelince devam. Android: bağlantı süresince `foregroundServiceType="connectedDevice"` hizmeti (bildirim: "Araca bağlı"). Tarayıcıda test sırasında Wake Lock'u otomatik iste |
| 11 | Düşük akü | `RV<11,8` kırmızı ✔. Marş testi "motoru kapatıp yeniden çalıştırın" diyor; akü zayıfsa **araç bir daha çalışmayabilir**; ELM düşük voltajda resetlenebilir | Orta | `mars` adımından önce dinlenme voltajı < 12,1 V ise testi atla + "Akü zayıf görünüyor, motoru kapatmayın" |
| 12 | Uygulamanın iki kez açılması | APK `singleTask` ✔. Tarayıcıda iki sekme aynı localStorage/IDB'ye yazar, ikinci BLE bağlantısı `NetworkError`. Aynı web sayfası APK + tarayıcıda farklı depo (sorun değil) | Düşük | `navigator.locks.request('corsaobd-conn')` veya `BroadcastChannel` ile "Uygulama başka sekmede açık" |
| 13 | Desteklenmeyen PID | `needed()` desteklenenle filtreliyor ✔; `q()` `supported` kontrolü ✔. 0D/0C yoksa ön kontrol adımları sonsuza dek "bekliyor" | Orta | `begin()`'de zorunlu PID'ler (0C, 0D, 05) yoksa testi başlatma, hangi adımların yapılamayacağını baştan göster |
| 14 | Dizel / hibrit / elektrikli / otomatik | `readCar()` şanzıman (`tr`) ve yakıta göre adım seçmiyor (3667). Dizel: O2 salınımı yok, 75 °C rölantide geç gelir. Hibrit: rölantide motor durur → `R.off` "Motor kapalı: şimdi çalıştırın" yanlış komutu. Elektrikli: devir yok. Otomatik/EDC/CVT: "3. vitese geçin", "boşa alın", "debriyaj" testleri uygulanamaz ama puan kategorisi var | Yüksek | Araç profiline göre adım listesi: `tr` A/EDC/CVT/DSG → debriyaj ve serbest yavaşlama kapalı; H → marş/rölanti kapalı; EV (PID 51 = 8) → ön kontrol desteklenmiyor, satın alma kapalı; D → O2 ölçütleri çıkar, ısınma eşiği 65 °C |
| 15 | 2001 öncesi araç | `UNABLE TO CONNECT` → "Kontağı açın, protokolü Otomatik yapın" (1195). Model yılına göre uyarı yok | Orta | Seçilen/VIN yılı < 2001 (benzin) / < 2004 (dizel, AB) ise bağlanmadan önce "Bu araçta OBD-II/EOBD olmayabilir"; satın almayı engelle |
| 16 | Satın aldıktan sonra rapor üretilemezse | Ödeme akışı yok. Köprüde tüketim JS'e bırakılmış; JS içerik verip `billingConsume` çağırmazsa Google 3 gün sonra **otomatik iade** eder (ANDROID-KOPRU.md) | **Yüksek** | Önerilen akış: test **ücretsiz** yapılır, puanlar gizli önizleme; "Raporu aç" = satın alma → rapor IDB'ye yazıldıktan **sonra** `consume`. Bağlantı/araç desteklenmiyorsa satın alma düğmesi hiç çıkmaz → iade ihtiyacı neredeyse sıfır. Yine de "Rapor açılmadı" durumunda token'ı tüketmeden bırak (otomatik iade) + Ayarlar'da "Satın alımlarım / destek" (orderId göster) |
| 17 | Sonuçları yanlış yorumlama | Genel skor, ölçülen kategorilerin ağırlıklı ortalaması (3622); kapsam/eşik yok. Demo: 4/9 kategori ölçülmeden, MIL yanık + 2 kayıtlı kod ile **80 (yeşil)**. "Beklenen" eğrisi yaşa göre tahmin | **Yüksek** (müşteri şikâyeti, hukuk) | Genel skor için en az 6/9 kategori + kayıt kontrolü şartı, yoksa "Yetersiz veri"; MIL yanık veya kayıtlı kod varsa genel skor en çok 60 ve kırmızı uyarı kartı; her kategoride "güven: düşük/orta/yüksek"; raporun en üstünde ölçülmeyenler listesi |
| 18 | Kod silme motor çalışırken / sürüşte | Onay penceresi "motor çalışmıyorken yapın" diyor, kod kontrol etmiyor (2655) | Orta | `0D > 0` ise engelle; `0C > 400` ise "Motoru durdurun" ve Sil pasif |
| 19 | Gece/gündüz geçişi (araç ekranı) | Manifest `configChanges` içinde `uiMode` yok → sistem tema değişince Activity yeniden kurulur, WebView yeniden yüklenir: **bağlantı ve süren test kaybolur** | Yüksek | `configChanges`'a `uiMode|density|fontScale|keyboard|navigation` ekle |
| 20 | Geri tuşu (Android 16, targetSdk 36) | `onBackPressed()` (264) kullanılıyor; targetSdk 36'da Android 16'da çağrılmadığı bildiriliyor → uygulama kapanır, bağlantı/test gider (**cihazda doğrulanmalı**) | Yüksek | `OnBackInvokedDispatcher` (API 33+) ile `moveTaskToBack(true)`; ya da WebView'e "geri" olayı gönder |

---

## 4. Güvenlik / QA

### (a) Ücretli modun atlatılabilirliği
- **Bugün:** kilit yok; tek "kapı" `corsaobd.ex.until` (localStorage). Tarayıcıda konsoldan `localStorage` düzenleme ya da `?demo` ile her şey açık.
- **Web/iPhone (Bluefy) sürümü ücretsiz kalırsa ücretli özellik zaten bedava** → iş kararı gerekli: web'de rapor kilitli + iyzico, ya da web'de yalnızca önizleme.
- **APK:** release WebView'de hata ayıklama kapalı (iyi), ama CI **debug APK** de üretiyor (debuggable → `chrome://inspect` ile konsol açık). `minifyEnabled false` + `assets/index.html` düz metin → APK açılıp yeniden imzalanabilir.
- **Sunucusuz gerçekçi önlemler (maliyet/fayda sırasıyla):**
  1. **Yetki Java'da tutulsun:** JS localStorage'a güvenmesin; `billingEntitled(id)` / `billingReportTokens()` köprü metodu Java'daki `queryPurchasesAsync` sonucunu döndürsün. Rapor açılırken token Java'dan alınır, rapora ve PDF altına `orderId` yazılır (destek/iade kanıtı). Efor: 0,5–1 gün.
  2. **İmza doğrulama (Java):** `Purchase.getOriginalJson()` + `getSignature()` Play Console lisans anahtarıyla (`SHA1withRSA`) doğrulansın; doğrulanmayan satın alım JS'e hiç iletilmesin. Sahte `AndroidOBD_onEvent('billing-purchased')` enjeksiyonu (yalnızca değiştirilmiş APK/debug'da mümkün) işe yaramaz. Efor: 0,5 gün.
  3. **Uygulama imzası kontrolü:** `PackageManager.GET_SIGNING_CERTIFICATES` SHA-256 sabitle karşılaştır; R8 (`minifyEnabled true` + köprü sınıfları için `-keep`) aç. Atlatılabilir ama eşiği yükseltir. Efor: 0,5 gün.
  4. **Play Integrity:** karar belirteci **sunucuda** çözülmeli (anahtarı APK'ya koymak anlamsız) → sunucu gerektirir. 200 TL'lik ürün ve ilk ay hacminde **fayda < maliyet**; sunucu (Cloud Functions ücretsiz kotası) kurulduğunda `purchases.products.get` doğrulamasıyla birlikte eklensin (P2).
- **Entegrasyon tuzağı (P0):** `AndroidTx._wait()` her bağlanmada `window.AndroidOBD_onEvent`'i **tamamen değiştiriyor** (1891) → ilk bağlantıdan sonra `billing-*` olayları kaybolur (satın alındı ama rapor açılmadı → otomatik iade, kullanıcı şikâyeti). Tek bir olay dağıtıcısı (`BRIDGE.on(type, fn)`) kurulmalı.

### (b) Salt okunur korumanın Java'da olmaması
- `Bridge.write(String)` (MainActivity ≈695) gelen her baytı doğrudan adaptöre yazar. Sayfada çalışan herhangi bir kod (değiştirilmiş APK, gelecekte eklenecek üçüncü taraf betik, XSS) `AndroidOBD.write('3101FF00\r')`, `'1101\r'` gönderebilir.
- **Öneri (android-gelistirici, 1 gün):**
  - `RO.check` mantığını Java'ya taşı (`ReadOnlyGuard.java`): satır satır (`\r` ile böl), kontrol karakteri/boş satır reddi, AT engelli listesi, servis izin listesi 01/02/03/06/07/09/0A/22, `ATCAF0` durumu.
  - **Mod 04 yalnızca Java'dan:** yeni `clearCodes()` köprü metodu yerel `AlertDialog` ("Anladım" kutucuğu) gösterir, onaylanırsa `04\r` yazar; `write("04…")` her zaman reddedilir. JS onay penceresi yerini buna bırakır (Android'de).
  - Engellenen satırda `AndroidOBD_onEvent('blocked', cmd)` → JS günlüğü.
  - JUnit testi: belgedeki 36 engelli + 16 izinli örnek.

### (c) WebView ayarları
| Konu | Durum | Öneri |
|---|---|---|
| Dosya erişimi | `setAllowFileAccess(true)` (file:///android_asset için gerekli); `AllowFileAccessFromFileURLs`/`Universal` varsayılan kapalı ✔ | Orta vadede `WebViewAssetLoader` (`https://appassets.androidplatform.net`) + `setAllowFileAccess(false)`. **Dikkat:** köken değişir → localStorage/IDB taşıma gerekir; yayından önce karar verin |
| İçerik erişimi | `setAllowContentAccess` varsayılan açık | `false` yapın |
| JS köprü yüzeyi | 18 metot; `write`, `saveFile/Base64`, `billingConsume` herkese açık | `write` korumalı (b); `saveBytes` API < 29'da `name` temizlenmiyor (`../` ile uygulama klasöründen çıkılabilir) → `name.replaceAll("[^A-Za-z0-9._-]","_")`; `billingConsume` yalnızca Java'nın bildiği token'lar için |
| Harici URL | `openExternal`: http/mailto dışarıda ✔; `intent:` dahil her şema `ACTION_VIEW`'e gidiyor | İzin listesi: `https`, `mailto`, `tel`; `intent:`/`market:` reddedin |
| Renderer çökmesi | `onRenderProcessGone` yok → uygulama kapanır | Yakala, WebView'i yeniden kur, kullanıcıya "Uygulama yeniden başlatıldı" |
| Dosya seçici / paylaşım | `onShowFileChooser` yok; paylaşım yok | GLB seçici ya kaldırılsın ya eklensin; PDF için Java `shareFile(name,b64)` + `FileProvider` |
| Hata ayıklama | Release'de kapalı ✔; debug APK dağıtımı açık | Testçilere yalnızca release (imzalı) APK |
| Yedekleme | `allowBackup=true`, yalnızca `app_webview/` ✔ | Satın alma token'ları (SharedPreferences) yedeğe girmesin (zaten girmiyor ✔) |

### (d) Düşük donanım stres testi (10 dk demo sürüş, CPU 4× yavaşlatma, SwiftShader)
- **Bellek:** GC sonrası JS yığını 3,6 → 6,1 MB; sızıntı yok. `S.hist` sınırlı (5.000/anahtar, 33 anahtar → üst sınır ≈10–15 MB). `S.log` 600 ile sınırlı.
- **FPS:** 3D açık Sürüş: **15–33**; Kadranlar 56–59; Grafik 40–50; diğerleri ~60.
- **Sorgu kuyruğu:** Sürüş (3D) **7,6–19 istek/sn**, diğer sayfalar 30–40 → ana iş parçacığı 3D'ye gidiyor. Gerçek BT ELM'de darboğaz çoğunlukla adaptör (≈10–15 PID/sn) olsa da ucuz araç ekranında (4 çekirdek A7, Mali-400) 3D aynı etkiyi yapar.
- **Öneriler:** 3D'yi düşük donanımda varsayılan kapalı (`navigator.hardwareConcurrency<=4 || deviceMemory<=2`), 3D çizimini 30 FPS'e sınırla ve araç dururken çizme; ön kontrol ve kayıt sırasında 3D'yi otomatik durdur; gömülü modeli `assets/` altında ayrı `.glb` dosyası yap (APK'da `fetch`), web'de tembel yükle; `Car3D` prosedürel ağı yalnızca "draw" seçilince kur.
- Ölçülemeyen: gerçek WebView'in GPU'su, termal kısma. **Gerçek düşük donanım cihazında (Android Go / ZLink ünitesi) aynı betikle `chrome://inspect` ölçümü gerekli.**

### (e) Çökme/hata kaydı (T8)
- **Yok:** `window.onerror` / `unhandledrejection` dinleyicisi yok; birçok `catch(e){}` sessiz yutuyor (ör. `finish()` IDB yazımı, 3700). `S.log` yalnızca ELM trafiği, bellekte, kalıcı değil. Java'da `WebChromeClient.onConsoleMessage` ve `Thread.setDefaultUncaughtExceptionHandler` yok. Play Console Vitals yalnızca yerel çökme/ANR görür; JS hataları görünmez.
- **Öneri (1 gün):** `corsaobd.err` halka arabellek (son 100: zaman, sürüm, sayfa, mesaj, yığın ilk 3 satır, son 20 ELM satırı); `onerror` + `unhandledrejection` + kritik `catch`'ler (`report(e)`); Java `onConsoleMessage(ERROR)` → aynı kayıt; Ayarlar › "Hata raporunu paylaş" (kişisel veri yok, VIN maskeli). Veri güvenliği formu değişmez (kullanıcı isterse paylaşır).

---

## 5. Öncelik listesi

Sahip kısaltmaları: **UG** uygulama-gelistirici · **AG** android-gelistirici · **S** site · **H** hukuk (mağaza-hukuk)

### P0 — yayından önce şart
| # | İş | Efor | Sahip |
|---|---|---|---|
| P0-1 | Ön kontrol kopma dayanıklılığı: `online()` sonrası `EX.loop` devam, duraklatma göstergesi, sayaç durdurma (§3-7) | 0,5 gün | UG |
| P0-2 | Okunamadı ≠ kod yok: DTC/monitor hata durumunu ayrı tut; puanda ölçülmedi (§3-3) | 0,5 gün | UG |
| P0-3 | Genel skor kuralları: kapsam eşiği, MIL/kod varken üst sınır, ölçülmeyenler listesi, güven etiketi (§3-17) | 1 gün | UG |
| P0-4 | Soğuk motorda tam gaz/yol testlerini kilitle; sürüşte dokunmasız UI + güvenli yol onayı (§3-8, §3-9) | 1–1,5 gün | UG |
| P0-5 | Araç uyumu: VIN otomatik okuma + PID 51 / yıl / yakıt çelişki kontrolü; profil bazlı adım listesi (otomatik şanzıman, hibrit, dizel, EV, 2001 öncesi) (§3-2, 13, 14, 15) | 2 gün | UG |
| P0-6 | Ödeme akışı: "önce test, sonra öde", rapor kaydedilince `consume`, tek olay dağıtıcısı (`AndroidOBD_onEvent` ezilmesin), orderId rapora (§3-16, §4a) | 2 gün | UG + AG |
| P0-7 | Satın alma imza doğrulaması + yetkinin Java'da tutulması (§4a-1,2) | 1 gün | AG |
| P0-8 | Java tarafı salt okunur koruma + Mod 04 yerel onay penceresi (§4b) | 1 gün | AG |
| P0-9 | `configChanges` += `uiMode…`; Android 16 geri tuşu (`OnBackInvokedCallback`); `onRenderProcessGone` (§3-19, 20, §4c) | 0,5 gün | AG |
| P0-10 | Arka plan/ekran: `visibilitychange` ile test duraklatma; bağlantı süresince ön plan hizmeti (§3-10) | 1–1,5 gün | UG + AG |
| P0-11 | Terim birliği: her yerde "Ön kontrol"; "ekspertiz" yalnızca "değildir" cümlesinde; mağaza ve site metinleri aynı (§2) | 0,5 gün | UG + S + H |
| P0-12 | Web/iPhone'da ücretli özellik kararı (kilitle / iyzico / önizleme) (§4a) | karar + 1 gün | 👤 + UG |
| P0-13 | Mesafeli satış / ön bilgilendirme + iade koşulları metni (dijital içerik, cayma hakkı istisnası onayı), raporda sorumluluk reddi | 1 gün | H |
| P0-14 | Çökme/hata kaydı T8 (§4e) | 1 gün | UG + AG |

### P1 — ilk sürümden hemen sonra (kapalı test süresince)
| # | İş | Efor | Sahip |
|---|---|---|---|
| P1-1 | Bayat veri göstergesi (>3 sn "—"), kontak kapandı algısı (§3-1) | 0,5 gün | UG |
| P1-2 | Marş testi öncesi akü eşiği (§3-11); kod silmeyi motor çalışırken engelle (§3-18) | 0,5 gün | UG |
| P1-3 | Ücretli testten önce otomatik adaptör kalite kontrolü (§3-6) | 0,5 gün | UG |
| P1-4 | 3D: düşük donanımda varsayılan kapalı, 30 FPS sınırı, test/kayıt sırasında durdur; modeli ayrı dosyaya taşı; ürüne uygun (kompakt hatchback) model veya 3D'yi kaldır | 1 gün | UG + AG |
| P1-5 | UI temizliği: başlık kayması, durum çubuğu kesilmesi/çift "DEMO", Ayarlar › Bağlantı artık metin, boş durum metinleri, "Kodları sil" okumadan önce pasif, kesik etiketler, jargon (§2) | 1 gün | UG |
| P1-6 | Java hata iletilerini Türkçeleştir (BT `read failed…`, Wi-Fi) | 0,25 gün | AG |
| P1-7 | PDF paylaşımı (`FileProvider` + `ACTION_SEND`), GLB seçici ya da düğmeyi APK'da gizle, "Ekranı açık tut"u APK'da gizle | 0,5 gün | AG + UG |
| P1-8 | `idb()` tek bağlantı; eski `ex:<id>` kayıtlarını sil | 0,25 gün | UG |
| P1-9 | WebView sertleştirme: `AllowContentAccess=false`, URL şema izin listesi, `saveBytes` ad temizliği | 0,25 gün | AG |
| P1-10 | R8 + imza sertifikası kontrolü (§4a-3) | 0,5 gün | AG |
| P1-11 | Gerçek düşük donanımlı cihazda (ZLink, Android Go) 10 dk ölçüm; 3 adaptörle (K7) uçtan uca test | 1 gün | 👤 + QA |

### P2 — sonra
| # | İş | Efor | Sahip |
|---|---|---|---|
| P2-1 | Tek dosyayı modüllere böl (core / transport / ui / exp / i18n) + derleme adımı (esbuild, tek dosya çıktısı korunur); `core` + `EX.scoreAll` birim testleri | 3–5 gün | UG |
| P2-2 | `web/arac-veritabani.js` ile gömülü `VDB` tekilleştirme (tek kaynak, derlemede göm) | 0,5 gün | UG |
| P2-3 | Sunucu doğrulama (Play Developer API) + RTDN + Play Integrity | 3–4 gün + aylık maliyet | AG + 👤 |
| P2-4 | `WebViewAssetLoader`'a geçiş (veri taşıma ile) | 1 gün | AG + UG |
| P2-5 | Sesli yönlendirme, araç ekranı (1024×600) için yoğun yerleşim | 1–2 gün | UG |
| P2-6 | i18n'i anahtar tabanlı yapıya taşı | 2 gün | UG |

---

Tamamlanma tahmini: %60 — özellik kapsamı geniş ve çekirdek (ELM/OBD/salt okunur) sağlam; ancak ücretli ürünün kendisi (ödeme bağlantısı, kopmaya dayanıklı test, güvenilir puan, araç uyumu, sürüş güvenliği) ve Android dayanıklılığı (Java koruma, yaşam döngüsü, hata kaydı) yayın için henüz hazır değil, gerçek adaptörle hiç denenmedi.
