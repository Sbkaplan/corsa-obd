# Mağaza metinleri (Google Play) — TR + EN

> **Bu metin bir taslaktır; yayından önce bir hukukçu tarafından gözden geçirilmelidir.**

Kurallar (kaynak: [Metadata policy](https://support.google.com/googleplay/android-developer/answer/9898842), [Store listing best practices](https://support.google.com/googleplay/android-developer/answer/13393723)):
- Ad ≤ 30, kısa açıklama ≤ 80, uzun açıklama ≤ 4000 karakter.
- Adda/simgede “en iyi, 1 numara, ücretsiz, indirim” gibi ifadeler, emoji, büyük harf abartısı yok.
- Başka markaların adları (Opel, Corsa, Torque, Car Scanner…) adda yok; açıklamada yalnızca uyumluluk için ölçülü kullanım. Uygulama bir otomobil üreticisiyle bağlantılı görünmemeli.
- Anahtar kelime tekrarı / doldurma yok; kullanıcı yorumu alıntısı yok.
- Karakter sayıları `python3` ile kontrol edildi (aşağıda parantez içinde).

---

## 1. Uygulama adı önerileri (marka adı içermez)

| # | Türkçe | Kar. | İngilizce | Kar. |
|---|---|---|---|---|
| 1 | OBD Ön Kontrol: Arıza Kodları | 29 | OBD2 Pre-Check & Fault Codes | 28 |
| 2 | Motor Işığı: OBD2 Teşhis | 24 | Engine Light: OBD2 Diagnostics | 30 |
| 3 | Sürüş Testi OBD – Araç Verisi | 29 | Drive Test OBD – Car Data | 25 |
| 4 | Oto Teşhis: OBD2 Tarayıcı | 25 | Auto Check: OBD2 Scanner | 24 |
| 5 | Kaput Altı: OBD2 Canlı Veri | 27 | Under the Hood: OBD2 Live | 25 |

Öneri: **1** (işlevi doğrudan anlatıyor; uygulama içi sekme adıyla — “Ön Kontrol” — aynı). Seçmeden önce Play'de ve TÜRKPATENT'te aynı/benzer ad araması yapın (👤 K1).

**L2 gözden geçirme (Aralık 2026, ekspertiz yönetmeliği taslağı):** Hiçbir öneri “ekspertiz/eksper” içermez. #3'teki “Araç Raporu” → “Araç Verisi” yapıldı (“rapor” kelimesi ekspertiz raporu algısı yaratabilir). Ayrıntı: `docs/hukuk/ekspertiz-yonetmeligi-analizi.md`.

Kaçınılanlar: “Ekspertiz/Eksper” ve türevleri (ör. “CepEkspertiz”) — taslak yönetmelik md. 5'e göre yetki belgesi olmadan ekspertiz hizmeti verilemez/rapor düzenlenemez; adda bu kelime yönetmelik ve Play “yanıltıcı meta veri” riski taşır. Ayrıca “Hasar”, “Tramer”, “Kilometre kontrolü”, “Sertifika/Onaylı” (ölçemediğimiz veya yetkimiz olmayan iddialar), “ELM327” (başka şirketin ürün adı; açıklamada uyumluluk için geçebilir), “Pro/Ultimate”.

---

## 2. Kısa açıklama (≤ 80)

- **TR:** `Arıza kodlarını oku ve sil, canlı veriyi izle, kısa sürüşle ön kontrol yap.` (75) — ekspertiz iddiası yok; uyarı uzun açıklamanın ilk paragrafında.
- **EN:** `Read and clear fault codes, view live data, run a quick pre-check while driving.` (80)

Alternatif TR: `ELM327 adaptörle motor arızalarını gör, sil ve sürüş verisini değerlendir.` (74)

---

## 3. Uzun açıklama — TR (2586 karakter)

```
Aracınızın OBD-II soketine takılan ELM327 uyumlu bir adaptörle motor arızalarını görün, canlı verileri izleyin ve kısa bir sürüşte okunan verilerden bilgilendirme amaçlı bir Araç Veri Değerlendirmesi alın.

Ekspertiz raporu değildir: uygulama ekspertiz hizmeti vermez; değerlendirme yalnızca OBD verilerine dayanır ve sorumluluk kabul edilmez.

ARIZA KODLARI
• Kayıtlı ve bekleyen arıza kodlarını Türkçe açıklamalarıyla okuyun
• Kodları onayınızla silin; silme öncesi uyarılar ve silme geçmişi
• Emisyon hazırlık testlerinin durumunu görün

CANLI VERİ
• Hız, devir, motor sıcaklığı, akü voltajı, gaz konumu, yakıt düzeltmeleri ve aracınızın desteklediği diğer değerler
• Grafikler ve göstergeler, gece kullanımına uygun koyu tema
• Sürüş kaydı: verileri CSV, PDF veya HTML olarak dışa aktarın

ÖN KONTROL
• Normal sürüş sırasında ölçümler kendiliğinden yapılır: marş ve akü, rölanti, gaz tepkisi, hızlanma, sabit hız, serbest yavaşlama, frenleme
• Süspansiyon için telefonun hareket sensörü kullanılır
• Sonunda veri değerlendirme skorlu, paylaşılabilir bir Araç Veri Değerlendirmesi
• İkinci el araç bakarken ilk fikir için yardımcı olur; karar vermeden önce sonucu yetkili bir ekspertiz firmasına gösterin

YAKIT VE SÜRÜŞ
• Anlık ve ortalama tüketim tahmini
• Depo dolumu kaydı ile hesabı kendi aracınıza göre düzeltme

BAĞLANTI
• Bluetooth (klasik ve BLE) adaptörler
• Wi-Fi ve USB adaptör desteği [T2/T3 tamamlanınca bırakın, yoksa silin]
• Adaptör testi: sahte/eksik komutlu klon adaptörleri tanımaya yardım eder [T6 tamamlanınca]

GİZLİLİK
• Hesap gerekmez
• Verileriniz yalnızca telefonunuzda saklanır; sunucuya gönderilmez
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

Gizlilik politikası: [ALAN_ADI]/gizlilik
Destek: [E-POSTA]
```

## 4. Uzun açıklama — EN (2544 karakter)

```
Plug an ELM327-compatible adapter into your car's OBD-II port to see engine fault codes, watch live data and get an informational Vehicle Data Assessment from a short drive.

Not an appraisal report: the app does not provide vehicle appraisal services; the assessment is based only on OBD data and no liability is accepted.

FAULT CODES
• Read stored and pending trouble codes with plain-language descriptions
• Clear codes after confirmation, with warnings and a clear history
• See emission readiness monitor status

LIVE DATA
• Speed, RPM, coolant temperature, battery voltage, throttle, fuel trims and other values your car supports
• Gauges and charts with a dark theme for night use
• Trip recording: export as CSV, PDF or HTML

PRE-CHECK
• Measurements run automatically during normal driving: starting and battery, idle, throttle response, acceleration, steady speed, coasting, braking
• Uses the phone's motion sensor for the suspension check
• A shareable Vehicle Data Assessment with a data assessment score
• Useful as a first idea when looking at a used car; show the result to an authorised appraisal company before deciding

FUEL AND DRIVING
• Instant and average consumption estimates
• Log fill-ups to calibrate the estimate for your car

CONNECTION
• Bluetooth (classic and BLE) adapters
• Wi-Fi and USB adapters [keep after T2/T3, otherwise remove]
• Adapter test helps detect clone adapters with fake versions or missing commands [after T6]

PRIVACY
• No account needed
• Your data stays on your phone and is not uploaded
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

Privacy policy: [DOMAIN]/privacy
Support: [E-MAIL]
```

Not: “Türkçe açıklamalı arıza kodları” EN metinde “plain-language” olarak verildi; EN arayüzde kod açıklamaları İngilizce değilse bu ifadeyi düzeltin.

---

## 5. Kategori ve etiketler

- **Kategori:** Otomobil ve Araçlar (Auto & Vehicles)
- **Etiketler (Play Console “Etiketler”, en fazla 5):** Araç bakımı / Car maintenance, Araç teşhis / Vehicle diagnostics, Yardımcı program / Utilities — Console'daki listede bulunanları seçin.
- **İletişim:** `[E-POSTA]`, web sitesi `[ALAN_ADI]`, gizlilik politikası URL'si zorunlu.

## 6. Anahtar kelimeler

Play'de ayrı anahtar kelime alanı yoktur; aşağıdakiler açıklamada **doğal cümleler içinde** birer kez geçmelidir (tekrar/liste yığma politikaya aykırı).

- **TR:** OBD2, OBD-II, ELM327, arıza kodu, arıza lambası, motor ışığı, canlı veri, ikinci el araç kontrolü, yakıt tüketimi, araç teşhis, Bluetooth adaptör, hata kodu silme
- **EN:** OBD2, OBD-II, ELM327, fault codes, check engine light, live data, used car check, fuel consumption, car diagnostics, Bluetooth adapter, clear codes

## 7. Ekran görüntüsü başlıkları (6 adet, telefon)

| # | Ekran | TR başlık | EN başlık |
|---|---|---|---|
| 1 | Gösterge paneli (canlı) | Aracınızın verileri canlı | Your car's data, live |
| 2 | Arıza kodları listesi | Arıza kodlarını okuyun, anlayın | Read and understand fault codes |
| 3 | Kod silme onayı + hazırlık testleri | Onayınızla silin, riskini görün | Clear codes with clear warnings |
| 4 | Ön Kontrol sekmesi (sürüş) | Sürüşte verileri kendiliğinden okur | Reads data automatically as you drive |
| 5 | Araç Veri Değerlendirmesi | Veri değerlendirme skoru · Ekspertiz raporu değildir | Data assessment score · Not an appraisal report |
| 6 | Bağlantı / adaptör testi | Bluetooth, Wi-Fi veya USB | Bluetooth, Wi-Fi or USB |

Ekran görüntülerinde gerçek bir VIN veya plaka görünmesin (demo VIN kullanın). Ekspertiz izlenimi veren mühür/rozet, “onaylı/sertifikalı” ifadesi kullanmayın; görsellerdeki uygulama ekranında “Ekspertiz” kelimesi görünmemeli (L2: görseller yeniden üretilecek, bkz. `docs/magaza/gorseller/BENIOKU.md`).

## 8. “Yenilikler” (Release notes) şablonu — ≤ 500 karakter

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

İlk sürüm için: `İlk sürüm: arıza kodu okuma/silme, canlı veri, Ön Kontrol ile Araç Veri Değerlendirmesi (ekspertiz raporu değildir), yakıt tüketimi.` / `First release: read/clear fault codes, live data, Pre-Check with Vehicle Data Assessment (not an appraisal report), fuel consumption.`
