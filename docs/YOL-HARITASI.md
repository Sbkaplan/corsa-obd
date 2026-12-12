# Yol haritası: Web + Google Play (sonra App Store)

Çalışma adı: **Corsa OBD** (mağaza adı değişecek, bkz. K1). Geliştirme `v2` dalında yapılır; `main` dalı ve canlı site (sbkaplan.github.io/corsa-obd) bu süreçte değişmez.

Durum işaretleri: ⬜ yapılmadı · 🔄 sürüyor · ✅ bitti · 👤 kullanıcı kararı/işi

---

## Faz 0 — Kararlar ve hesaplar (Gün 0–3) 👤

| # | İş | Sahip | Not |
|---|----|-------|-----|
| K1 | Uygulamanın mağaza adı | 👤 | "Corsa", "Opel" marka adı → mağazada kullanılamaz |
| K2 | Paket adı (ör. `com.<marka>.obd`) | 👤 | Play'e ilk yüklemeden sonra **asla değişmez** |
| K3 | Kişisel mi şirket hesabı mı | 👤 | Kişisel: 12 testçi × 14 gün zorunlu. Şirket: D-U-N-S gerekir |
| K4 | Fiyat modeli | 👤 | Öneri: kod okuma + canlı veri ücretsiz, ekspertiz raporu ücretli |
| K5 | Google Play Console hesabı aç (25 $) + kimlik doğrulama | 👤 | Birkaç gün sürer, hemen başla |
| K6 | Alan adı al (ör. `<marka>.com.tr`) | 👤 | GitHub Pages'e bağlanır |
| K7 | 3 test adaptörü sipariş et | 👤 | Super Mini V2.1 BT, Wi-Fi v1.5, V1.5 çift çip BT |
| K8 | 12+ testçi listesi (Gmail adresleri, farklı araçlar) | 👤 | Farklı marka/yaş araçlar = uyumluluk testi |

## Faz 1 — Teknik temel (Hafta 1)

| # | İş | Sahip |
|---|----|-------|
| T1 | `v2` dalı, CI: her push'ta debug APK + AAB | PM |
| T2 | Android: Wi-Fi (TCP 35000) bağlantısı | Android |
| T3 | Android: USB-OTG seri (CH340/FTDI/PL2303/CP210x) | Android |
| T4 | Bağlantı koptuğunda otomatik yeniden bağlanma (tüm yollar) | Web-uyg. |
| T5 | Uygulama: bağlantı ekranında BT / Wi-Fi / USB seçimi | Web-uyg. |
| T6 | Uygulama: **Adaptör testi** ekranı (gerçek sürüm, sahte klon tespiti, desteklenen komutlar, protokol) | Web-uyg. |
| T7 | ELM başlatmayı klonlara dayanıklı yap (eksik AT komutlarına yedek, zaman aşımı, yeniden deneme) | Web-uyg. |
| T8 | Çökme / hata kaydı (yerel, kullanıcı isterse paylaşır) | Web-uyg. |

## Faz 2 — Web sürümü (Hafta 1–2)

| # | İş | Sahip |
|---|----|-------|
| W1 | Tanıtım sayfası (`/`), uygulama `/app/` altına | Web |
| W2 | Gizlilik politikası + KVKK aydınlatma metni (`/gizlilik`) | Mağaza-hukuk |
| W3 | Kullanım koşulları (`/kosullar`) | Mağaza-hukuk |
| W4 | Adaptör rehberi: hangi cihaz hangi telefonda çalışır (`/adaptor`) | Web |
| W5 | SSS + destek e-postası | Web |
| W6 | Alan adı + HTTPS, çerezsiz ziyaret sayacı | PM + 👤 |
| W7 | Yayın: `v2` → `main` birleştirme (kullanıcı onayıyla) | PM + 👤 |

## Faz 3 — Google Play hazırlığı (Hafta 1–2)

| # | İş | Sahip |
|---|----|-------|
| G1 | targetSdk 36, AGP/Gradle güncelle | Android |
| G2 | İmzalı AAB (yükleme anahtarı GitHub Secrets'ta, yedeği kullanıcıda) | PM |
| G3 | İzin gerekçeleri (Bluetooth, yerel ağ, USB), konum izni yok | Android |
| G4 | Veri güvenliği formu cevapları | Mağaza-hukuk |
| G5 | İçerik derecelendirme anketi cevapları | Mağaza-hukuk |
| G6 | Mağaza metinleri TR + EN (kısa/uzun açıklama) | Mağaza-hukuk |
| G7 | Ekran görüntüleri (telefon 6 adet), özellik görseli 1024×500, ikon 512×512 | Web + QA |
| G8 | Paket adını K2'ye göre değiştir | Android (K2 sonrası) |

## Faz 4 — Kapalı test (Hafta 2–4) 👤

| # | İş | Sahip |
|---|----|-------|
| C1 | Play Console'da kapalı test kanalı, testçileri ekle | 👤 + PM |
| C2 | 14 gün boyunca 12+ testçi aktif kalsın (hatırlatma mesajları) | 👤 |
| C3 | Uyumluluk raporlarını topla, hataları düzelt (test ortasında büyük güncelleme yok) | Tüm ekip |

## Faz 5 — Yayın (Hafta 4–5)

| # | İş | Sahip |
|---|----|-------|
| P1 | Üretim erişimi başvurusu (test soruları) | 👤 + Mağaza-hukuk |
| P2 | Aşamalı yayın: %20 → %50 → %100 | PM |
| P3 | Yorum ve çökme takibi, haftalık düzeltme sürümü | Tüm ekip |

## Faz 6 — Gelir (Faz 5 ile paralel)

- Uygulama içi satış: Google Play Faturalandırma (mağaza kuralı).
- Web: iyzico / Stripe (ayrı onay süreci).

## Faz 7 — App Store (Faz 5 sonrası)

- Capacitor ile aynı arayüz; BLE + Wi-Fi bağlantı (iPhone klasik BT'yi desteklemez).
- Apple Developer (yıllık 99 $), TestFlight, inceleme.

---

## Riskler

- Ucuz klon adaptörler: sahte sürüm, eksik komut, Wi-Fi kopması → T6/T7 ile azaltılır.
- Google kapalı test: testçiler 14 gün aktif kalmazsa süre uzar.
- Marka adı: "Corsa/Opel" kullanımı ret sebebi → K1.
