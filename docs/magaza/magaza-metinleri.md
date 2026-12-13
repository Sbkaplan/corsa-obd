# Mağaza metinleri (Google Play) — Karakutu · TR + EN

> **Bu metin bir taslaktır; yayından önce bir hukukçu tarafından gözden geçirilmelidir.**
> Güncelleme: 12.12.2026 — ürün adı **Karakutu**, araç başına ödeme modeli (`arac_raporu`, 149,99 TL). İsim kontrolü: `docs/strateji/isim-karakutu.md`.

Kurallar (kaynak: [Metadata policy](https://support.google.com/googleplay/android-developer/answer/9898842), [Store listing best practices](https://support.google.com/googleplay/android-developer/answer/13393723)):
- Ad ≤ 30, kısa açıklama ≤ 80, uzun açıklama ≤ 4000 karakter.
- Adda/simgede/geliştirici adında fiyat, promosyon, "en iyi, 1 numara, ücretsiz, indirim" gibi ifadeler, emoji, büyük harf abartısı yok.
- Başka markaların adları (Opel, Torque, Car Scanner…) adda yok; açıklamada yalnızca uyumluluk için ölçülü kullanım. Uygulama bir otomobil üreticisiyle bağlantılı görünmemeli.
- Anahtar kelime tekrarı / doldurma yok; kullanıcı yorumu alıntısı yok.
- Terimler: sekme **Ön Kontrol**, rapor **Araç Veri Değerlendirmesi**, skor **Veri değerlendirme skoru**; "ekspertiz" yalnızca "ekspertiz raporu değildir" uyarısında. Uygulamadaki eski "Kara kutu" özelliği metinlerde **"Olay kaydı"** (ürün adıyla karışmasın).
- Karakter sayıları `python3 len()` ile kontrol edildi (parantez/sütun içinde).

---

## 1. Uygulama adı (Play başlığı) seçenekleri

| # | Türkçe | Kar. | İngilizce | Kar. |
|---|---|---|---|---|
| 1 | Karakutu: OBD2 Araç Verisi | 26 | Karakutu: OBD2 Car Data | 23 |
| 2 | Karakutu: OBD2 Arıza Kodları | 28 | Karakutu: OBD2 Fault Codes | 26 |
| 3 | Karakutu – OBD2 Ön Kontrol | 26 | Karakutu – OBD2 Pre-Check | 25 |

- **Öneri: 1** — "Araç Verisi" geniş ve dürüst (ekspertiz/rapor çağrışımı yok); kısa açıklama arıza kodlarını zaten taşıyor.
- **2** ASO açısından daha güçlü ("arıza kodu" araması; bkz. `docs/strateji/asama2-pazar-ve-gelir.md` §6.1), ama ürünün değer önerisi (Ön Kontrol) adda görünmüyor.
- **3** uygulama içi sekmeyle birebir aynı; "ön kontrol" arama hacmi doğrulanamadı.
- Kaçınılanlar: "Kara Kutu" (iki kelime: genel ifade, olay kaydedici beklentisi — dashcam/çarpışma), "Ekspertiz/Eksper", "Hasar", "Tramer", "Rapor", "Sertifika/Onaylı", "ELM327" adda, "Pro".
- 👤 Seçmeden önce: TÜRKPATENT araması ve Play'de "Karakutu" / "Kara Kutu" araması (`docs/strateji/isim-karakutu.md` §5).

---

## 2. Kısa açıklama (≤ 80)

- **TR:** `Arıza kodlarını oku ve sil, canlı veriyi izle, kısa sürüşle ön kontrol yap.` (75)
- **EN:** `Read and clear fault codes, view live data, run a quick pre-check while driving.` (80)

---

## 3. Fiyatı açıklamaya yazmalı mı?

- Play meta veri politikası fiyat/promosyon ifadesini **başlık, simge ve geliştirici adında** yasaklıyor; uzun açıklama için aynı açık yasak yok, genel "yanıltıcı/aşırı meta veri" kuralı geçerli ([Metadata policy](https://support.google.com/googleplay/android-developer/answer/9898842)).
- Play mağaza sayfası "Uygulama içi satın alma içerir" bilgisini kendisi gösterir.
- **Karar: rakamı açıklamaya yazmıyoruz**, modeli yazıyoruz ("araç başına tek seferlik uygulama içi satın alma; fiyat satın almadan önce gösterilir"). Gerekçe: (1) fiyat deneyi (149,99 / 199,99 — strateji §3.4) ve kur/vergi değişikliklerinde açıklama yanlış kalır → yanıltıcı meta veri riski; (2) yabancı mağazalarda yerel fiyat farklıdır. Rakam: tanıtım sitesinde (`web/site/index.html#fiyat`), SSS'de, koşullarda ve uygulama içi ödeme ekranında (Play'in verdiği yerel fiyat dizesiyle).
- Ücretsiz olanlar açıkça yazıldı → "ücretsiz sanıp indirdim" şikâyetini azaltır.

---

## 4. Uzun açıklama — TR (3257 karakter)

```
Karakutu, aracınızın OBD-II soketine takılan ELM327 uyumlu bir adaptörle motor arızalarını gösterir, canlı verileri izletir ve kısa bir sürüşte okunan verilerden bilgilendirme amaçlı bir Araç Veri Değerlendirmesi hazırlar.

Ekspertiz raporu değildir: uygulama ekspertiz hizmeti vermez; değerlendirme yalnızca OBD verilerine dayanır ve sorumluluk kabul edilmez.

ARIZA KODLARI
• Kayıtlı ve bekleyen arıza kodlarını Türkçe açıklamalarıyla okuyun
• Kodları onayınızla silin; silme öncesi uyarılar ve silme geçmişi
• Emisyon hazırlık testlerinin durumunu görün

CANLI VERİ
• Hız, devir, motor sıcaklığı, akü voltajı, gaz konumu, yakıt düzeltmeleri ve aracınızın desteklediği diğer değerler
• Grafikler ve göstergeler, gece kullanımına uygun koyu tema
• Sürüş kaydı: verileri CSV, PDF veya HTML olarak dışa aktarın
• Olay kaydı: olay anındaki araç verilerini (hız, devir, sıcaklık, voltaj) saklar

ÖN KONTROL
• Normal sürüş sırasında ölçümler kendiliğinden yapılır: marş ve akü, rölanti, gaz tepkisi, hızlanma, sabit hız, serbest yavaşlama, frenleme
• Süspansiyon için telefonun hareket sensörü kullanılır
• Her bölümün durumu ücretsiz görünür: Normal, İzlenmeli veya Veri yok
• İkinci el araç bakarken ilk fikir için yardımcı olur; karar vermeden önce sonucu yetkili bir ekspertiz firmasına gösterin

ARAÇ BAŞINA, ABONELİKSİZ
• Bağlantı, canlı veri, arıza kodları ve Ön Kontrol testleri ücretsizdir
• Bir aracın Araç Veri Değerlendirmesinin tamamı (ölçülen değerler, açıklamalar, PDF) araç başına tek seferlik uygulama içi satın almadır; fiyat satın almadan önce gösterilir
• Aynı araçta sonraki testler ek ücret gerektirmez; her yeni araç için ayrı ödeme yapılır
• Araç şasi numarasından (VIN) tanınır; VIN okunamazsa araç parmak izi ve plaka kullanılır
• Kişisel kullanım içindir; işletmeler üçüncü kişilere ücretli hizmet olarak sunamaz

YAKIT VE SÜRÜŞ
• Anlık ve ortalama tüketim tahmini
• Depo dolumu kaydı ile hesabı kendi aracınıza göre düzeltme

BAĞLANTI
• Bluetooth (klasik ve BLE), Wi-Fi ve USB adaptörler
• Adaptör testi: sahte veya eksik komutlu klon adaptörleri tanımaya yardım eder

GİZLİLİK
• Hesap gerekmez
• Araç verileri, VIN ve plaka yalnızca telefonunuzda saklanır; sunucuya gönderilmez
• Reklam ve izleme yok

GEREKENLER
• OBD-II soketi olan araç (genellikle 2001 sonrası benzinli, 2004 sonrası dizel araçlar)
• ELM327 uyumlu OBD-II adaptör (ayrıca satın alınır)
• Android 6.0 veya üzeri

ÖNEMLİ
• Araç Veri Değerlendirmesi ekspertiz raporu değildir; ekspertiz, servis veya muayenenin yerine geçmez. Kaporta, boya, şasi, kaza geçmişi ve mekanik aşınma değerlendirilmez; kilometre düşürme tespiti garanti edilmez.
• Geliştirici, sonuçlara dayanılarak verilen kararlardan kanunun izin verdiği ölçüde sorumluluk kabul etmez.
• Uygulama araca yalnızca okuma komutları gönderir; tek istisna onayınızla arıza kodu silmedir.
• Gösterilen tüketim, güç ve skorlar tahminidir.
• Arıza kodu silmek arızayı gidermez.
• Sürüş sırasında telefona bakmayın. Testleri yalnızca güvenli yolda ve hız sınırlarına uyarak yapın.
• Her araç her veriyi desteklemez; sonuçlar adaptörün kalitesine bağlıdır.
• Araç markaları sahiplerinin ticari markalarıdır; Karakutu hiçbir üreticiyle bağlantılı değildir.

Gizlilik politikası: [ALAN_ADI]/gizlilik
Destek: [E-POSTA]
```

## 5. Uzun açıklama — EN (3256 karakter)

```
Karakutu uses an ELM327-compatible adapter plugged into your car's OBD-II port to show engine fault codes, display live data and prepare an informational Vehicle Data Assessment from a short drive.

Not an appraisal report: the app does not provide vehicle appraisal services; the assessment is based only on OBD data and no liability is accepted.

FAULT CODES
• Read stored and pending trouble codes with plain-language descriptions
• Clear codes after confirmation, with warnings and a clear history
• See emission readiness monitor status

LIVE DATA
• Speed, RPM, coolant temperature, battery voltage, throttle, fuel trims and other values your car supports
• Gauges and charts with a dark theme for night use
• Trip recording: export as CSV, PDF or HTML
• Event log: keeps the car data (speed, RPM, temperature, voltage) at the moment of an event

PRE-CHECK
• Measurements run automatically during normal driving: starting and battery, idle, throttle response, acceleration, steady speed, coasting, braking
• Uses the phone's motion sensor for the suspension check
• The status of each section is free: Normal, Watch or No data
• Useful as a first idea when looking at a used car; show the result to an authorised appraisal company before deciding

PER VEHICLE, NO SUBSCRIPTION
• Connection, live data, fault codes and Pre-Check tests are free
• The full Vehicle Data Assessment of a car (measured values, explanations, PDF) is a one-time in-app purchase per vehicle; the price is shown before you buy
• Later checks of the same car cost nothing extra; each new car needs a separate purchase
• The car is identified by its VIN; if the VIN cannot be read, a vehicle fingerprint and the licence plate are used
• For personal use; businesses may not offer it to others as a paid service

FUEL AND DRIVING
• Instant and average consumption estimates
• Log fill-ups to calibrate the estimate for your car

CONNECTION
• Bluetooth (classic and BLE), Wi-Fi and USB adapters
• Adapter test helps detect clone adapters with fake versions or missing commands

PRIVACY
• No account needed
• Vehicle data, VIN and licence plate stay on your phone and are not uploaded
• No ads, no tracking

YOU NEED
• A car with an OBD-II port (most petrol cars from 2001 and diesel cars from 2004 in Europe)
• An ELM327-compatible OBD-II adapter (sold separately)
• Android 6.0 or later

IMPORTANT
• The Vehicle Data Assessment is not an appraisal report and does not replace an appraisal, service check or roadworthiness test. Bodywork, paint, chassis, accident history and mechanical wear are not assessed; odometer fraud detection is not guaranteed.
• To the extent permitted by law, the developer accepts no liability for decisions based on the results.
• The app sends only read commands to the car; the only exception is clearing fault codes after your confirmation.
• Consumption, power and scores are estimates.
• Clearing a fault code does not fix the fault.
• Do not look at your phone while driving. Run tests only on safe roads within speed limits.
• Not every car supports every value; results depend on adapter quality.
• Car brands are trademarks of their owners; Karakutu is not affiliated with any manufacturer.

Privacy policy: [DOMAIN]/privacy
Support: [E-MAIL]
```

⚠️ **Üyelik gelince değiştirin:** GİZLİLİK bölümündeki "Hesap gerekmez" ve "VIN ve plaka yalnızca telefonunuzda saklanır; sunucuya gönderilmez" maddeleri, üyelik (Google ile giriş + Firebase bulut) yayına çıktığında yanlış olur → "Hesap isteğe bağlı; üyelikte araç listesi ve özetler bulutta saklanır" gibi yeniden yazılmalı; Veri güvenliği formu da güncellenmeli. Ödeme yalnızca Android uygulamasında olduğundan Play metni bu açıdan doğrudur.

Not: "Türkçe açıklamalı arıza kodları" EN metinde "plain-language" olarak verildi; EN arayüzde kod açıklamaları İngilizce değilse bu ifadeyi düzeltin. Wi-Fi/USB ve adaptör testi (T2/T3/T6) tamamlandı olarak yazıldı; gerçek adaptörle denenmediği için yayından önce doğrulayın.

---

## 6. Kategori ve etiketler

- **Kategori:** Otomobil ve Araçlar (Auto & Vehicles)
- **Etiketler (en fazla 5):** Araç bakımı / Car maintenance, Araç teşhis / Vehicle diagnostics, Yardımcı program / Utilities — Console listesinde olanları seçin.
- **İletişim:** `[E-POSTA]`, web sitesi `[ALAN_ADI]`, gizlilik politikası URL'si zorunlu.

## 7. Anahtar kelimeler

Play'de ayrı anahtar kelime alanı yoktur; aşağıdakiler açıklamada **doğal cümleler içinde** birer kez geçer (tekrar/liste yığma politikaya aykırı). Arama hacmi doğrulanamadı (strateji §6.1).

- **TR:** OBD2, OBD-II, ELM327, arıza kodu, arıza kodu silme, motor arıza lambası, canlı veri, ikinci el araç, ön kontrol, yakıt tüketimi, akü voltajı, Bluetooth adaptör, Karakutu
- **EN:** OBD2, OBD-II, ELM327, fault codes, clear codes, check engine light, live data, used car, pre-check, fuel consumption, battery voltage, Bluetooth adapter, Karakutu
- **Kullanılmayanlar:** ekspertiz, eksper, hasar sorgulama, tramer, kilometre sorgulama, dashcam/kaza kamerası (ürün bunu yapmıyor; "Karakutu" adı bu beklentiyi zaten çağrıştırabilir — açıklamada "Olay kaydı" kamerasız veri kaydı olarak anlatıldı).

## 8. Ekran görüntüsü başlıkları (6 adet, telefon)

| # | Ekran | TR başlık | EN başlık |
|---|---|---|---|
| 1 | Gösterge paneli (canlı) | Karakutu ile aracınızın verileri canlı (38) | Your car's data, live with Karakutu (35) |
| 2 | Arıza kodları listesi | Arıza kodlarını okuyun, anlayın (31) | Read and understand fault codes (31) |
| 3 | Kod silme onayı + hazırlık testleri | Onayınızla silin, riskini görün (31) | Clear codes with clear warnings (31) |
| 4 | Ön Kontrol sekmesi (sürüş) | Sürüşte verileri kendiliğinden okur (35) | Reads data automatically as you drive (37) |
| 5 | Araç Veri Değerlendirmesi | Veri değerlendirme skoru · Ekspertiz raporu değildir (52) | Data assessment score · Not an appraisal report (47) |
| 6 | Paywall: ücretsiz bölüm durumları + araç başına açılan ayrıntı | Durumlar ücretsiz, ayrıntı araç başına (38) | Status free, full details per car (33) |

- Görsellerde gerçek VIN/plaka yok (demo VIN, "TEST/ÖRNEK" etiketi); ekspertiz izlenimi veren mühür/rozet, "onaylı/sertifikalı" yok; uygulama ekranında "Ekspertiz" ve eski ürün adı ve eski "Kara kutu" sekme adı görünmemeli.
- #6 ödeme ekranında **rakam görünürse** fiyat deneyi sırasında görsel yanlış kalır → fiyat alanını görselde göstermeyin ya da "Fiyat satın almadan önce gösterilir" yazın.
- ⬜ Mevcut görseller (`docs/magaza/gorseller/`, `web/site/img/*.webp`, `web/site/og-gorsel.png`) eski adla/eski terimlerle üretildi → yeniden üretilecek (`og-gorsel.png` içinde eski ürün adı ve "ön kontrol raporu" yazıyor).

## 9. "Yenilikler" (Release notes) şablonu — ≤ 500 karakter

**TR**
```
Sürüm [X.Y]
• Yeni: [kısa özellik]
• İyileştirme: [ör. ucuz klon adaptörlerle daha kararlı bağlantı]
• Düzeltme: [ör. bazı araçlarda arıza kodu okunamama sorunu]
Geri bildirim için: [E-POSTA]
```

**EN**
```
Version [X.Y]
• New: [short feature]
• Improved: [e.g. more stable connection with clone adapters]
• Fixed: [e.g. fault codes not read on some cars]
Feedback: [E-MAIL]
```

İlk sürüm: `Karakutu ilk sürüm: arıza kodu okuma/silme, canlı veri, Ön Kontrol ile Araç Veri Değerlendirmesi (ekspertiz raporu değildir; araç başına), yakıt tüketimi.` (154) / `Karakutu first release: read/clear fault codes, live data, Pre-Check with Vehicle Data Assessment (not an appraisal report; per vehicle), fuel consumption.`
