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
| K1–K8 | Kararlar ve hesaplar | 👤 kullanıcı | 👤 |
