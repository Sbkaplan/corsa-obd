# Görev panosu

Durum: ⬜ bekliyor · 🔄 sürüyor · ✅ bitti · ⛔ engelli (sebep yaz) · 👤 kullanıcıda

## Dosya sahipliği (çakışma olmasın)
| Alan | Sahip ajan |
|---|---|
| `android/**`, `.github/workflows/v2-*.yml` | android-gelistirici |
| `web/index.html` | uygulama-gelistirici |
| `web/site/**` (tanıtım, adaptör rehberi, SSS) | site-gelistirici |
| `docs/magaza/**`, `web/site/gizlilik*`, `web/site/kosullar*` | magaza-hukuk |
| `docs/YOL-HARITASI.md`, `docs/GOREVLER.md`, birleştirme | proje-yoneticisi |

## Sprint 1 (12 Aralık 2026)
| # | Görev | Sahip | Durum |
|---|---|---|---|
| T1 | v2 dalı + CI (APK + AAB artefakt) | android-gelistirici | ✅ `.github/workflows/v2-build.yml` (secret yoksa imzasız AAB) |
| G1 | targetSdk/compileSdk 36, AGP/Gradle güncelleme | android-gelistirici | ✅ AGP 8.10.1, Gradle 8.11.1, sürüm 2.1 (22) |
| T2 | Wi-Fi TCP bağlantısı (köprü) | android-gelistirici | ✅ `connectWifi` (gerçek adaptörle denenmedi) |
| T3 | USB-OTG seri bağlantı (köprü) | android-gelistirici | ✅ `usbDevices`/`connectUsb` usb-serial 3.8.1 (gerçek adaptörle denenmedi) |
| G3 | Manifest izinleri ve gerekçeleri | android-gelistirici | ✅ konum izni yok; usb.host/wifi required=false |
| T5 | Bağlantı ekranında BT / Wi-Fi / USB seçimi | uygulama-gelistirici | ✅ |
| T6 | Adaptör testi ekranı | uygulama-gelistirici | ✅ |
| T7 | Klonlara dayanıklı ELM başlatma | uygulama-gelistirici | ✅ |
| T4 | Otomatik yeniden bağlanma | uygulama-gelistirici | ✅ |
| W1 | Tanıtım sayfası | site-gelistirici | ✅ `web/site/index.html` (uygulamanın `/app/` altına taşınması açık) |
| W4 | Adaptör rehberi sayfası | site-gelistirici | ✅ `web/site/adaptor.html` |
| W5 | SSS sayfası | site-gelistirici | ✅ `web/site/sss.html` (destek e-postası yer tutucu) |
| W2/W3 | Gizlilik + KVKK + kullanım koşulları | magaza-hukuk | ✅ taslak: `web/site/gizlilik.html`, `web/site/kosullar.html` (yer tutucular 👤, hukukçu kontrolü gerekli) |
| G4/G5/G6 | Veri güvenliği, içerik derecelendirme, mağaza metinleri | magaza-hukuk | ✅ taslak: `docs/magaza/*.md` (+ veri envanteri, izin gerekçeleri, üretim erişimi şablonu) |
| G7 | Play görselleri (6 ekran 1080×1920, özellik görseli 1024×500, ikon 512) + sitedeki ekran görüntüleri | site-gelistirici | ✅ `docs/magaza/gorseller/` (ham: `ham/`), `web/site/img/*.webp`; görüntüler test modu sahte araçla alındı, üstte "TEST" etiketi var |
| G2 | İmzalı AAB (yükleme anahtarı) | proje-yoneticisi | 👤 anahtar oluşturma + GitHub Secrets için kullanıcı onayı gerekli (otomatik mod engelledi) |
| QA | Uçtan uca test + rapor | proje-yoneticisi | ⬜ |
| F1 | Yazı tiplerini (Barlow) uygulamaya göm, Google Fonts isteğini kaldır (KVKK + Data safety "veri toplanmıyor") | proje-yoneticisi | ✅ web/fonts + @font-face; gizlilik/SSS metinleri güncellendi |
| D1 | Google inceleme ekibi için adaptörsüz deneme yolu (açıkça "DEMO" etiketli) | 👤 karar: kullanıcı demo modunu yanıltıcı bulup kaldırtmıştı | 👤 |
| A1 | `android:allowBackup` kararı (true: veriler kullanıcının Google yedeğine gider) | android-gelistirici | ✅ true kalır; `dataExtractionRules` + `fullBackupContent`: yalnızca `app_webview/` (önbellekler hariç), Google yedeği + cihaz aktarımı |
| C0 | Kapalı test materyalleri (rehber, form, mesajlar, takip) | magaza-hukuk | ✅ |
| B1 | Yakıt kesme algısı tek yerde (`fuelCutEval`): rozet + anlık tüketim aynı karar; sabit hızda rozet yanmaz | uygulama-gelistirici | ✅ λ>1,5 / yakıt sistemi "açık döngü" + kapalı gaz ya da (kapalı gaz, yük<%15, ivme<-0,8, O2 fakir, 0,6 sn); `docs/ekran/duzeltme-b1-*.png` (gerçek araçta denenmedi) |
| B2 | Kesintili kayıtta süre = veri alınan süre; raporda "Bağlantı kopması: X sn", grafikte boşluk | uygulama-gelistirici | ✅ dosya adı/PDF/HTML/CSV (`duration_s`, `elapsed_s`, `connection_lost`); `docs/ekran/duzeltme-b2-*.png` |
| B3 | Sayfa alt boşluğu: ortadaki yükseltilmiş düğme + güvenli alan (`viewport-fit=cover`, `env(safe-area-inset-*)`) | uygulama-gelistirici | ✅ 390×844 ve 412×915'te 7 sayfa + ekspertiz raporu; `docs/ekran/duzeltme-b3-*.png` (Android kenardan kenara: gerçek cihazda kontrol edilmeli) |
| B4 | Ayarlar'ın altında sürüm: "Uygulama 2.1 · APK 2.1 (22)" (`appVersion()`) | uygulama-gelistirici | ✅ `docs/ekran/duzeltme-b4-surum-*.png` |
| A2 | Android kenar boşlukları (insets) | android-gelistirici | ✅ |
| P1 | Google Play Faturalandırma köprüsü | android-gelistirici | ✅ `BillingBridge.java` (PBL 9.1.0), `billing*` metotları + `billing-*` olayları; `docs/magaza/odeme-kurulumu.md` (Play Console adımları 👤); gerçek satın alma Play'de ürün + iç test olmadan denenemez |
| S1 | Salt okunur güvence: araca giden her satır `ELM.send → RO.check` izin listesinden geçer (01/02/03/06/07/09/0A/22 + AT; yazma, sıfırlama, oturum, güvenlik, rutin, indirme vb. engelli, "Engellendi" günlüğü); Mod 04 yalnızca onay penceresinden tek kullanımlık belirteçle | uygulama-gelistirici | ✅ `docs/guvenlik/salt-okunur.md`; Playwright 78/78; `docs/ekran/s1-*.png` (Android köprüsünde Java tarafı koruma yok: android-gelistirici'ye öneri) |
| S2 | İlk açılış sorumluluk reddi (metin sürümü `TERMS_V`, kabul tarihi ayarlarda; kabul edilmeden bağlantı/istek yok), Ayarlar › "Sorumluluk reddi ve koşullar"; kod silme penceresi "Anladım" kutucuklu; ürün adı tek sabitte (`BRAND`) | uygulama-gelistirici | ✅ `docs/ekran/s2-*.png` · 👤 APK'da `site/kosullar.html`, `site/gizlilik.html` yok (CI yalnızca index.html kopyalıyor); "Çık" için köprüde `exit()` yok |
| S3 | Açıkça etiketli DEMO (`?demo`, "Adaptörüm yok — DEMO ile dene"): kapatılamaz kırmızı şerit, filigran, "DEMO · Demo araç"; raporlar/PDF/HTML/CSV/paylaşım damgalı, dosya adı `DEMO_`; demo verisi ayrı (bellek + `corsaobd-demo` IDB), çıkışta silinir; `?test-demo` aynı etiketlerle | uygulama-gelistirici | ✅ `docs/ekran/s3-*.png`; gerçek veriler demo sonrası birebir aynı (test) · D1 kararı için kullanıcıya gösterilebilir |
| L1 | 'Ekspertiz' ifadelerinin kaldırılması, her yerde 'ekspertiz raporu değildir' uyarısı | uygulama-gelistirici | ✅ |
| L2 | Yasal metinler ve ekspertiz yönetmeliği taslağı: site (6 sayfa) + `docs/magaza` + `docs/test` terimleri ("Ön Kontrol", "Araç Veri Değerlendirmesi", "Veri değerlendirme skoru"), her sayfada "Ekspertiz raporu değildir" altbilgisi; koşullar en başta "Önemli: sorumluluk reddi" (TBK 115 notu), cayma hakkı (MSY 15/1-ğ) + paywall onay metni; mağaza metinleri; görseller yeniden üretilecek | magaza-hukuk | ✅ `docs/hukuk/ekspertiz-yonetmeligi-analizi.md` (taslak, hukuki görüş değil; avukata 10 soru 👤) · `docs/ekran/l2-*.png` · ⬜ `web/index.html` terimleri/PDF uyarısı/paywall kutucuğu (PM) · ⬜ `docs/magaza/gorseller/BENIOKU.md` |
| A3 | Android: Java salt okunur izin listesi (`ReadOnlyGuard`, `write` öncesi; engelde `blocked` olayı), Mod 04 `clearDtcToken()`/`armClear()` (katı kontrol `BuildConfig.RO_STRICT_CLEAR=false`), `exit()`, CI `web/site` → `assets/site/` | android-gelistirici | ✅ `docs/ANDROID-KOPRU.md` (A3 + "index.html'de yapılacak bağlantı") · 👤 PM bağlayınca cihazda kod silme denenip `RO_STRICT_CLEAR=true` |
| P0-7 | Satın alma imza doğrulaması (`PurchaseVerifier`, `BuildConfig.PLAY_LICENSE_KEY` ← secret `PLAY_LICENSE_KEY`; olayda `verified`/`verify`), yetkiler Java'da (SharedPreferences) + `billingEntitlements()` | android-gelistirici | ✅ 2.2 (23) · 👤 Play Console lisans anahtarı → GitHub secret · ⬜ index.html: `verified` + `billingEntitlements()` kullanımı (PM) · sunucu doğrulaması P2 |
| P0-9 | `configChanges` += uiMode/density/fontScale…; geri tuşu `OnBackInvokedCallback` (geçmiş → JS `back` → arka plan); `onRenderProcessGone` → yeniden kurulum + `renderer-restarted` | android-gelistirici | ✅ 2.2 · ⬜ index.html: `back`/`renderer-restarted` işleyicileri (PM) · cihazda denenmedi |
| P0-10 (Android) | Ön plan hizmeti `ObdService` (connectedDevice, bildirim "Araç verisi okunuyor — Corsa OBD"), `fgStart/fgStop/fgRunning`, `keepScreenOn`, POST_NOTIFICATIONS | android-gelistirici | ✅ 2.2 · `docs/magaza/izin-gerekceleri.md` §3b (Play FGS beyanı + demo videosu 👤) · ⬜ index.html: bağlantı/ön kontrolde fgStart/fgStop + `visibilitychange` (UG/PM) |
| P1-7 (Android) | APK'da PDF paylaşımı `shareFile(name,b64,mime)` (FileProvider + ACTION_SEND), `input type=file` seçici (`onShowFileChooser`, GLB) | android-gelistirici | ✅ 2.2 · ⬜ index.html "Paylaş" düğmesi APK'da `shareFile` (PM) |
| A3+ | Mod 04 yerel Android onay penceresi (`RO_NATIVE_CONFIRM`, varsayılan kapalı; `armClear` → `"confirm"` + `clear-confirm` olayı) | android-gelistirici | ✅ 2.2 (kapalı) |
| P2 | Araç başına satın alma (VIN) + Karakutu kimliği | android-gelistirici | ✅ 2.3 (24), `app.karakutu`; `billingBuyForVehicle`/`vehicleEntitlements`/`hasVehicleEntitlement`, `billing-vehicle-unlocked`, Java otomatik consume, 50 araç sınırı; JVM testleri `VehicleBillingTest` · 👤 Play Console `arac_raporu` 149,99 TL · ⬜ index.html bağlantısı (PM, `docs/ANDROID-KOPRU.md` P2) · yeniden kurulumda hak kaybı → üyelik+sunucu |
| K1 | Ürün adı Karakutu (site, hukuk, mağaza) | magaza-hukuk | ✅ |
| P0-1 | Ön kontrol kopma dayanıklılığı: kopmada döngü durmaz, duraklar; bağlantı ne zaman gelirse (otomatik/elle) sürer; "Bağlantı koptu — test duraklatıldı" şeridi, 30 dk sayaç ve ölçüm zamanı durur, yarım ölçümler sıfırlanır; raporda "X sn bağlantı koptu" | uygulama-gelistirici | ✅ `docs/ekran/p0-1-*.png` · test: 17 sn ve 3 deneme başarısız + elle bağlanma (`__demoTx.drop()` + `failOpens`) |
| P0-2 | Okunamadı ≠ kod yok: Mod 03/07/0A hata/olumsuz yanıt/zaman aşımı → "Okunamadı — tekrar deneyin" (NO DATA = kod yok; 0101 kod sayısı >0 iken boş liste = okunamadı); ön kontrolde arıza kaydı "ölçülmedi", 3 kez yeniden deneme, raporda uyarı | uygulama-gelistirici | ✅ `docs/ekran/p0-2-*.png` |
| P0-3 | Genel skor kuralları: ölçülen ağırlık <%60 veya arıza kaydı yoksa "Yetersiz veri — skor hesaplanmadı"; MIL → en çok 59, kayıtlı kod → en çok 69 (gerekçe raporda); Ölçülmeyenler + Uygulanmaz listesi; Güven Yüksek/Orta/Düşük (kapsam, kopma ≥10 sn, araç uyuşmazlığı, MIL okunamadı); bölüm etiketleri Normal / İzlenmeli / Veri yok; ekran + PDF + paylaşım metni | uygulama-gelistirici | ✅ `docs/ekran/p0-3-*.png` · kısa testte motor ısınmadıysa soğutma "ölçülmedi" (yanlış alarm yok) |
| P0-4 | Güvenlik: <75 °C'de gaz tepkisi/0–50/0–60/kökleme kilitli ("Motor ısınınca açılır"); her başlatmada "Güvenli, boş ve yasal bir yoldayım…" kutucuklu onay; >5 km/s'de dokunmasız büyük görünüm (yalnızca yönerge + büyük İptal), sesli yönlendirme (Ayarlar › Görünüm'den kapatılır) | uygulama-gelistirici | ✅ `docs/ekran/p0-4-*.png` · gerçek araçta/sesle denenmedi |
| P0-5 | Araç uyumu (temel): bağlanınca VIN (09 02) + yakıt türü (PID 51); marka/model yılı/yakıt çelişkisinde uyarı (yıl yalnızca 10. haneyi yıl için kullandığı bilinen markalarda); elektrikli ve 0C/0D'siz araçta engel; 0100 yanıtsızsa açıklama; Şanzıman Manuel/Otomatik (veritabanından, belirsizse kullanıcı) → otomatikte kökleme/serbest yavaşlama/debriyaj uygulanmaz + P/N yönergesi; hibritte marş/rölanti/gaz uygulanmaz, "motoru çalıştırın" yok | uygulama-gelistirici | ✅ temel · `docs/ekran/p0-5-*.png` · ⬜ dizel eşikleri, 2001 öncesi uyarısı bağlanmadan önce, satın alma engeli (ödeme yok) |
| P0-6 (JS) | Tek olay dağıtıcısı `BRIDGE.on/off/once` (`window.BRIDGE`); `AndroidOBD_onEvent/onData` bir kez tanımlı, ezilemez (eski atamalar `*` dinleyicisi olur); AndroidTx open/error/closed/perm kayıt-sil; usb-attached, blocked kalıcı | uygulama-gelistirici | ✅ sahte `window.AndroidOBD` ile: billing-* bağlantıdan sonra da geliyor, perm→seçim→open, closed→yeniden bağlanma, kesince dinleyici 0 · ⬜ ödeme akışı (P0-6'nın kalanı) |
| P0-11 | Terim birliği: kalan "Demo modunu seçin" ve kaldırılmış demo yardım metni düzeltildi, kod içi "ekspertiz" yorumları; BT/Wi-Fi hatasında Türkçe açıklama + özgün ileti küçük gri satırda | uygulama-gelistirici | ✅ `docs/ekran/p0-11-*.png` |
| P0-14 | Hata kaydı: `onerror` + `unhandledrejection` + kritik catch'ler (bağlantı, DTC, IDB, PDF, köprü hataları); son 200 olay cihazda (`corsaobd.err`), VIN/MAC/e-posta/IP/URL maskeli; Ayarlar › Hata raporu: Kopyala / Temizle; sunucuya gönderim yok | uygulama-gelistirici | ✅ `docs/ekran/p0-14-*.png` · ⬜ Java `onConsoleMessage` (android-gelistirici) |
| P1-5 (kısmi) | Durum çubuğu: dar ekranda kısa metin, DEMO tek yerde (çift "DEMO" yok) | uygulama-gelistirici | ✅ `docs/ekran/p0-9-*.png` |
| K1–K8 | Kararlar ve hesaplar | 👤 kullanıcı | 👤 |
