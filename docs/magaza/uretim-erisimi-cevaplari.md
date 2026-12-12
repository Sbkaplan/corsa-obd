# Üretim erişimi (Production access) başvurusu — şablon cevaplar

> **Bu metin bir taslaktır; yayından önce bir hukukçu tarafından gözden geçirilmelidir.**

Kişisel geliştirici hesabı (13 Kasım 2023 sonrası açılmış) için kural: kapalı testte **en az 12 testçi, son 14 gün boyunca kesintisiz kayıtlı** olmalı; ardından Pano'dan (Dashboard) “Üretime başvur” ile kapalı test, uygulama ve üretime hazırlık hakkındaki sorular cevaplanır.
Kaynak: [App testing requirements for new personal developer accounts](https://support.google.com/googleplay/android-developer/answer/14151465). İnceleme genellikle 7 gün veya daha kısa sürer.

Kullanım: `[KÖŞELİ PARANTEZ]` alanlarını gerçek test verisiyle doldurun. **Uydurma rakam yazmayın**; Google cevapları test kanalı istatistikleriyle karşılaştırabilir. Cevaplar İngilizce verilir (form İngilizce); Türkçe karşılığı altında.

---

## Bölüm 1 — Kapalı testiniz hakkında

### 1.1 Testçileri uygulamanıza katılmaya ikna etmek ne kadar kolaydı? (kolay / orta / zor)

**Öneri:** `[Orta]` — Gerekçe: test için ayrıca OBD-II adaptör gerekiyor.

### 1.2 Testçileri nasıl buldunuz? / How did you recruit testers?

**EN:**
> I recruited [N] testers from my own network: friends, family and colleagues who drive, plus members of [local car owners' group / forum, e.g. a used-car buyers' group in [CITY]]. I specifically looked for different car brands, model years and fuel types (petrol, diesel, LPG) and for different adapter types (Bluetooth, Wi-Fi, USB) so I could test compatibility. Testers without an adapter were [given one / lent one] ([K7: 3 adapters]).

**TR:** Testçileri kendi çevremden (araç kullanan arkadaş, aile, iş arkadaşları) ve `[YEREL ARAÇ GRUBU/FORUM]` üyelerinden buldum. Farklı marka, yıl, yakıt türü ve adaptör türü olmasına dikkat ettim.

### 1.3 Testçiler uygulamayı nasıl kullandı? Test nasıl yürütüldü? / Describe how testers engaged with your app

**EN:**
> Testers installed the closed-test build from Google Play, plugged an ELM327 adapter into their car and used the app during normal daily driving for 14 days. I gave each tester a short checklist:
> 1. Connect (Bluetooth / Wi-Fi / USB) and run the adapter test.
> 2. Read fault codes and view live data.
> 3. Run the drive-based pre-check at least once on a safe, empty road.
> 4. Export or share a report.
> 5. Report any connection drops, wrong values or crashes via [feedback form / e-mail / WhatsApp group].
> In total [X] cars ([brands]) and [Y] adapter models were tested. [Z] testers used the app on [N]+ days.

**TR:** Testçiler kapalı test sürümünü Play'den kurdu, adaptörü takıp 14 gün günlük sürüşte kullandı. Kontrol listesi: bağlan + adaptör testi, kod okuma + canlı veri, güvenli yolda ön kontrol, rapor paylaşma, sorun bildirme.

### 1.4 Hangi geri bildirimleri aldınız ve nasıl topladınız? / Summarise the feedback you received

**EN (doldurulacak; örnek yapı):**
> Feedback was collected through [Play Console private feedback, a Google Form and a WhatsApp group]. Main points:
> - [e.g. Cheap clone Bluetooth adapters disconnected after a few minutes on 3 cars.]
> - [e.g. Two diesel cars showed unsupported values as zero instead of hiding them.]
> - [e.g. Testers wanted a clearer warning before clearing fault codes.]
> - [e.g. Text too small on the dashboard on small phones.]

### 1.5 Geri bildirimle ne değiştirdiniz? / What changes did you make based on feedback?

**EN (doldurulacak; yalnızca gerçekten yapılanlar):**
> - [Added automatic reconnect and fallback AT commands for clone adapters (version X.Y).]
> - [Unsupported PIDs are now hidden instead of showing 0.]
> - [Added a confirmation screen explaining readiness monitors before clearing codes.]
> - [Larger gauge text on screens under 400 dp.]
> I released [N] updates during the test; testers confirmed the fixes on [cars/adapters].

---

## Bölüm 2 — Uygulamanız hakkında

### 2.1 Uygulamanın hedef kitlesi kim? / Who is the intended audience?

**EN:**
> Adult drivers and car owners, mainly in Türkiye (Turkish UI, English also available), who own an inexpensive ELM327 OBD-II adapter and want to understand a warning light, read or clear fault codes, monitor their car, or get a quick, objective first impression of a used car during a test drive. It is not aimed at children.

### 2.2 Uygulama ne sağlıyor / değeri ne? / Describe how your app provides value to users

**EN:**
> The app turns a low-cost adapter into a practical diagnostic tool: fault codes with Turkish explanations, live sensor data, fuel consumption estimates and a drive-based pre-check report that measures idle stability, throttle response, acceleration, steady-speed behaviour and braking automatically while the user drives normally. All data stays on the device; there is no account, no ads and no tracking. It clearly states that it is not an official inspection.

### 2.3 İlk yılda beklenen kurulum sayısı

**Öneri:** `[0–10.000]` — Gerçekçi tahmin seçin.

---

## Bölüm 3 — Üretime hazırlık

### 3.1 Uygulamanın üretime hazır olduğunu nasıl biliyorsunuz? / How did you decide your app is ready for production?

**EN:**
> - It was used by [N] testers on [X] different cars and [Y] adapter models for 14+ days.
> - Play Console pre-launch report and Android vitals show [no crashes / crash rate X% after fixes] and no ANRs.
> - All issues reported by testers were fixed or documented; the last [N] days of testing had no new critical issues.
> - Core flows (connect, read/clear codes, live data, pre-check, export) work on Android [6–16] devices tested.
> - Privacy policy, terms of use, data safety and content rating are complete; the app requests only Bluetooth / local network / USB access and no location.

### 3.2 Üretim sürümünde neler farklı olacak? / What changes will you make before production?

**EN (doldurulacak):**
> [e.g. Final store name and icon, localized screenshots, paid pre-check report via Google Play Billing.] / [No functional changes; same build as last closed-test version X.Y.]

---

## Hatırlatmalar

- Test ortasında testçiyi çıkarmayın; 12'nin altına düşerse 14 gün yeniden başlar. 15–20 testçiyle başlamak güvenli.
- Test süresince en az 2–3 güncelleme yayınlamak, “geri bildirimle değişiklik” cevabını somutlaştırır (büyük yeniden yazım yok, bkz. C3).
- Ret gelirse Google genellikle 14 gün daha test ister; gerekçeyi okuyup cevapları somut verilerle güncelleyin.
