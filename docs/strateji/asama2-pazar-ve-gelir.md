# Aşama 2 — Pazar, isim, fiyat ve gelir stratejisi

> Hazırlayan roller: Market_Growth_Monetization + PlayStore_Launch_ASO. Araştırma tarihi: **12.12.2026**.
> Bu belge hukuki/vergisel görüş değildir. Yönetmelik ve vergi kısımları yayından önce **avukat + mali müşavir** tarafından doğrulanmalıdır.
> Kurallar: her iddianın yanında kaynak var. Kaynak bulunamayan veya erişilemeyen yerler **"doğrulanamadı"** diye işaretlendi.
> Mağaza fiyatlarının bir kısmı App Store Türkiye sayfalarından alındı (Google Play sayfaları uygulama içi fiyat listesini göstermiyor). Fiyatlar kur/vergi değişikliğiyle sık değişir.

> **Ürün sahibi kararları (12.12.2026) — bu belgedeki önerilerin yerine geçer:**
> - Ürün adı **Karakutu** (bu belgedeki §1 adayları yerine). İsim kontrolü: `docs/strateji/isim-karakutu.md`.
> - Fiyat: **araç başına 149,99 TL**, tek ürün `arac_raporu` (tüketilebilir). §3.4'teki `veri_ozeti_1` / `veri_ozeti_3` ve 299,99 TL paketi **uygulanmıyor**. Bir ödeme = bir araç (VIN; okunamazsa araç parmak izi + plaka), hesap başına en çok 50 araç; aynı araçta sonraki testler ek ücretsiz (varsayım, onay bekliyor).
> - Rapor adı **Araç Veri Değerlendirmesi** (uygulamadaki ad; bu belgedeki "veri özeti" önerisi yerine). Sekme "Ön Kontrol".
> - Uygulamadaki eski "Kara kutu" özelliği → **"Olay kaydı"**.
> - Üyelik **onaylandı** (13.12.2026): Google ile giriş + bulut kayıt (Google Firebase, AB/ABD sunucuları); e-posta, araç listesi/VIN, rapor özetleri bulutta. Gizlilik taslağı: `web/site/gizlilik.html#uyelik`.
> - Ödeme **yalnızca Android uygulamasında** (Play Faturalandırma); web/iPhone'da ücretli bölüm önizleme.

---

## 0. Önce okunacak: Ekspertiz yönetmeliği — son durum

### 0.1 Ne biliniyor

| Konu | Bulgu | Kaynak |
|---|---|---|
| Taslağın görüşe açılması | Ticaret Bakanlığı "Motorlu Kara Taşıtı Ekspertiz Hizmetleri Hakkında Yönetmelik Taslağı"nı **05.05.2026**'da kamu kurumları ve sektörün görüşüne açtı | [Ticaret Bakanlığı duyurusu](https://ticaret.gov.tr/haberler/motorlu-kara-tasiti-ekspertiz-hizmetleri-hakkinda-yonetmelik-taslagi-goruse-acildi) |
| Yetki belgesi şartları | TSE Hizmet Yeterlilik Belgesi, mesleki yeterlilik belgeli teknik sorumlu, mesleki sorumluluk sigortası | aynı duyuru · [alomaliye](https://www.alomaliye.com/2026/05/05/motorlu-kara-tasiti-ekspertiz-hizmetleri-yonetmelik-taslagi-goruse-acildi/) |
| "Ekspertiz hizmeti" tanımı (taslak md. 4) | Teknik ekipman ve yöntemlerle yapılan **ölçüm, test ve değerlendirme** sonucunda yapılan **tespit ve raporlama**; "ekspertiz raporu" = bu sonuçları içeren fiziki **veya elektronik** belge | [Taslak metin (SESOB yayımı, PDF)](https://www.sesob.org.tr/assets/file/genelgeler/1753.pdf) — WebFetch ile okundu |
| Yasak (taslak md. 5/1) | "Yetki belgesi olmadan ekspertiz hizmeti verilemez veya ekspertiz raporu düzenlenemez." | aynı PDF |
| Yaptırım (taslak md. 17) | 6585 sayılı Kanun md. 18'deki idari para cezaları; yetkisiz her hizmet/rapor için **ayrı ceza** | aynı PDF |
| Kapsam dışı (md. 2) | Ticari ihale değerlendirmeleri, yetkili servis bakım/onarımı, sigorta hasar tespitleri, bazı finans kuruluşu incelemeleri | aynı PDF |
| Raporda yorum | "Ortak dil" standardı; **alıcı/satıcıyı yönlendiren subjektif yorumlara izin verilmeyecek** | [CNBC-e](https://www.cnbce.com/haberler/ekspertiz-hizmetlerine-yeni-duzenleme-yetki-belgesi-zorunlu-olacak-h29444) · [log.com.tr](https://www.log.com.tr/ticaret-bakanligi-motorlu-kara-tasiti-ekspertiz-hizmetleri-hakkinda-yonetmelik-taslagini-goruse-acti/) |
| Takvim (taslağa göre) | Yürürlük **1.1.2027**; mevcut işletmeler için yetki belgesi son tarihi **1.6.2027** | aynı PDF (md. 18, geçici md. 1) · [Gazete Oksijen](https://gazeteoksijen.com/ekonomi/oto-ekspertizde-yeni-donem-yetki-belgesi-almak-zorunlu-raporlar-sistem-uzerinden-hazirlanacak-274506) |
| Taşıt Ekspertiz Bilgi Sistemi | Tüm raporlar Bakanlık sistemine kaydedilecek, karekodla doğrulanabilecek | [Ticaret Bakanlığı](https://ticaret.gov.tr/haberler/motorlu-kara-tasiti-ekspertiz-hizmetleri-hakkinda-yonetmelik-taslagi-goruse-acildi) · [T24](https://t24.com.tr/ekonomi/arac-ekspertizinde-yeni-donem-yetki-belgesi-ve-karekodlu-rapor-zorunlulugu-geliyor,1319421) |

### 0.2 Yayımlandı mı?

- **Doğrulanamadı / yayımlandığına dair kayıt bulunamadı (12.12.2026).** Haber aramalarında yalnızca Mayıs–Temmuz 2026 taslak haberleri çıktı; Kasım 2026 Resmî Gazete özetlerinde (ör. [30.11.2026 sayı 33446](https://www.alparslandiyari.com/haber/resmi-gazete-de-yeni-yonetmelik-ve-mahkeme-kararlari_83866/), [22.11.2026 sayı 33438](https://mansethaber.com/haber/resm-gazetede-yeni-yonetmelikler-ve-ihaleler)) bu yönetmelik görünmüyor.
- mevzuat.gov.tr ve resmigazete.gov.tr bu oturumdan açılamadı → **kesin teyit yok**. 👤 Kullanıcı yapmalı: mevzuat.gov.tr'de "Ekspertiz Hizmetleri" araması + Resmî Gazete'nin Aralık 2026 sayıları.
- Not: Aynı Bakanlığın **araç kiralama** yönetmeliği taslaktan sonra 15.08.2026'da yayımlanıp 1.1.2027 yürürlük aldı ([alomaliye](https://www.alomaliye.com/2026/08/17/motorlu-tasit-kiralama-yeni-donem/)). Ekspertiz yönetmeliğinin de yıl sonuna doğru aynı takvimle çıkabileceğini **varsayarak** hareket etmek ihtiyatlı olur.

### 0.3 Ürüne etkisi (risk yorumu — avukata danışılmalı)

- Taslaktaki tanım geniş: "ölçüm, test, değerlendirme + raporlama". Uygulamamız teknik olarak bunların hepsini yapıyor. Fark: **hizmeti kullanıcı kendi telefonu ve adaptörüyle kendisi yapıyor**; biz yazılım satıyoruz. Bu farkın yeterli olup olmadığı **doğrulanamadı** (hukuki görüş gerekli).
- Riski azaltan tasarım kararları (öneri):
  - Ad, simge, mağaza başlığı, ekran görüntüsü ve PDF başlığında **"ekspertiz", "eksper", "ekspertiz raporu"** yok.
  - Ürün dili: "araç verilerinden **bilgilendirme amaçlı değerlendirme**", "veri özeti". PDF başlığı önerisi: **"Araç Veri Özeti — bilgilendirme amaçlıdır, ekspertiz raporu değildir"**.
  - **"Alınır / alınmaz", "tavsiye edilir"** gibi alıcıyı yönlendiren hüküm yok (taslağın yasakladığı türden yorum). Bölüm sonuçları: "Normal aralıkta / İzlenmeli / Veri yok".
  - Kaporta, boya, hasar kaydı, şasi gibi konularda **hiçbir iddia yok**; PDF'de "ölçülemeyenler" listesi.
  - PDF'de filigran: "Kullanıcının kendi ölçümüdür. Satış ilanı veya alım-satım belgesi olarak kullanılamaz." (Galericinin ilanına eklenmesi = üçüncü kişiye hizmet görüntüsü → risk.)
  - Kullanım koşullarına: işletmelerin (galeri, servis) uygulamayı müşterilerine **ücretli kontrol hizmeti** vermek için kullanamayacağı maddesi.

---

## 1. İsim araştırması (öncelikli)

### 1.1 Yöntem ve sınırlar

- **Mağaza çakışması:** Web araması (Play/App Store sayfaları dizinden). Google Play arama sayfası robots.txt nedeniyle açılamadı → Play içi arama **doğrulanamadı**; 👤 telefonda Play Store'da her aday için arama yapılmalı.
- **.com:** Verisign RDAP sorgusu (`rdap.verisign.com/com/v1/domain/<ad>.com`). Kayıt verisi dönenler = **kayıtlı**. "Bulunamadı (404)" dönenler = **kayıtlı görünmüyor** (aynı sorgu, uydurma bir alan adı için de 404 verdi; satın almadan önce kayıt firmasında tekrar kontrol edin).
- **.com.tr:** nic.tr / TRABIS bu oturumdan erişilemedi, siteler açılamadı → **tümü doğrulanamadı**.
- **TÜRKPATENT:** Bu oturumdan sorgulanamadı → aşağıda 1.5'teki adımlarla 👤 yapılmalı.

### 1.2 Aday tablosu

Yasal risk = "ekspertiz/değerlendirme" çağrışımı. Çakışma riski = aynı/benzer ad, aynı sektörde.

| # | Aday | Play başlığı önerisi (≤30) | Mağazada benzer uygulama | Aynı/benzer şirket-site | .com | .com.tr | Yasal risk | Telaffuz / EN | Çakışma riski |
|---|---|---|---|---|---|---|---|---|---|
| 1 | **Arabaskop** | Arabaskop: OBD2 Araç Verisi (27) | Bulunamadı | Bulunamadı | Kayıtlı görünmüyor | Doğrulanamadı | Düşük ("-skop" = bakma aleti; ölçüm/rapor iddiası yok) | Kolay; EN "Arabascope" anlaşılır | **Düşük** |
| 2 | **OBDCep** | OBDCep: Arıza Kodu, Canlı Veri (30) | Bulunamadı (benzer ön ekli: [OBD Connect](https://apps.apple.com/tr/app/obd-connect/id1518497239?l=tr), [ObdPlus](https://apps.apple.com/qa/app/obdplus/id1092157460)) | Bulunamadı | Kayıtlı görünmüyor | Doğrulanamadı | Düşük | "O-Be-De-Cep"; EN'de "cep" anlamsız | Düşük (ama "OBD" tanımlayıcı → marka tescili zayıf) |
| 3 | **CepTeşhis** | CepTeşhis: OBD2 Arıza Kodları (29) | Bulunamadı ("Cep Eksper" farklı ad/sektör: [Generali](https://apps.apple.com/us/app/id1551983012)) | Bulunamadı | Kayıtlı görünmüyor (cepteshis.com) | Doğrulanamadı | Düşük–orta ("teşhis" = arıza teşhisi; ekspertiz değil) | "ş" ASCII'de "s/sh"; EN zayıf | Düşük |
| 4 | MotorCep | MotorCep: OBD2 Arıza Kodları (28) | Bulunamadı | Bulunamadı | Kayıtlı görünmüyor | Doğrulanamadı | Düşük | Kolay; EN zayıf | Düşük |
| 5 | AraçDili | AraçDili: OBD2 Arıza Kodları (28) | Bulunamadı | Bulunamadı | Kayıtlı görünmüyor (aracdili.com) | Doğrulanamadı | Düşük | "araç" = tool anlamı da var → belirsiz | Düşük |
| 6 | Ön Bakış | Ön Bakış: OBD2 Araç Verisi (26) | Bulunamadı | Bulunamadı | Kayıtlı görünmüyor (onbakis.com) | Doğrulanamadı | Düşük | Kolay; EN yok | Düşük ama **genel ifade** → marka tescili çok zor |
| 7 | AraçNabız | — | **[Oto Nabız](https://otonabiz.com)**: yapay zekâlı araç teşhisi ve bakım uygulaması (App Store/Play bağlantılı destek sitesi) | otonabiz.com aktif | Kayıtlı görünmüyor | Doğrulanamadı | Düşük | Kolay | **Yüksek** (aynı kategori, aynı "nabız" kökü) |
| 8 | MotorNabız | — | aynı (Oto Nabız) | aynı | Kayıtlı görünmüyor | Doğrulanamadı | Düşük | Kolay | **Yüksek** |
| 9 | MotorSkor | — | Bulunamadı | **[Araç Skor](https://aracskor.com)**: ikinci el araç için satın alma öncesi risk skoru veren aktif site (kayıt 08.02.2026) | Kayıtlı görünmüyor | Doğrulanamadı | **Orta** ("skor" = değerlendirme vurgusu) | Kolay | Orta |
| 10 | OtoKarne | — | Bulunamadı | otokarne.com **kayıtlı** (2014, site açılamadı) + **[Araç Karnesi](https://arackarnesi.com)** servis yazılımı | Kayıtlı | Doğrulanamadı | Orta ("karne" = not verme) | Kolay | Orta–yüksek |
| 11 | AraçKarnesi | — | — | **arackarnesi.com aktif** (oto servis yazılımı, Bursa; 249 ₺/ay) | Kayıtlı (04.01.2026) | Doğrulanamadı | Orta | Kolay | **Yüksek** |
| 12 | OtoRöntgen | — | Chrome eklentisi | **[OtoRöntgen](https://otorontgen.com)** aktif: ilan analizi, 0–100 skor (kayıt 16.08.2026) | Kayıtlı | Doğrulanamadı | Orta–yüksek (inceleme/teşhis çağrışımı) | Kolay | **Yüksek** |
| 13 | KaputAltı | — | Bulunamadı | kaputalti.com kayıtlı (27.06.2025, Cloudflare; site açılamadı) | Kayıtlı | Doğrulanamadı | Düşük | "ı" sorunu; EN yok | Orta |
| 14 | Rölanti | — | Bulunamadı | rolanti.com **satılık** (HugeDomains'e yönleniyor) | Kayıtlı (satılık) | Doğrulanamadı | Düşük | "ö" sorunu; genel kelime → tescil zor | Orta |
| 15 | OtoPusula / VeriKarne | — | Bulunamadı | otopusula.com kayıtlı (23.12.2024); verikarne.com kayıtlı, park (18.09.2026) | Kayıtlı | Doğrulanamadı | Düşük / Orta | Kolay | Orta |

Kaynaklar (tablo): RDAP sorguları `rdap.verisign.com` (12.12.2026, bazıları ara bellekten); site içerikleri WebFetch ile okundu ([otonabiz.com](https://otonabiz.com), [aracskor.com](https://aracskor.com), [arackarnesi.com](https://arackarnesi.com), [otorontgen.com](https://otorontgen.com), [rolanti.com](https://rolanti.com)).

### 1.3 "CepEkspertiz" değerlendirmesi

| Kriter | Bulgu |
|---|---|
| .com | cepekspertiz.com **kayıtlı görünmüyor** (RDAP 404) |
| Benzer ad (aynı his) | **[ExperCep](https://expercep.com)**: ikinci el araç alıcısını puanlanmış ekspertiz firmalarıyla eşleştiren platform; alan adı 01.01.2026'da kaydedilmiş (RDAP), iletişim adresi gashga.tr alan adında. **[Cep Eksper](https://apps.apple.com/us/app/id1551983012)**: Generali Sigorta'nın telefon kontrol uygulaması |
| Benzer pazar oyuncuları | [EkspertizAI](https://apps.apple.com/us/app/id6747200897) (fotoğrafla "tahmini ekspertiz raporu", analiz başı ₺49,99), "Hayırlansın" uygulaması ("yapay zekâ destekli araç ekspertizi" + OBD) — [araclo forum](https://www.araclo.com/forum/threads/arac-almadan-once-yapay-zeka-ile-inceleme-yapabileceginiz-bir-uygulama) |
| Yasal risk | **Çok yüksek.** Taslak md. 5/1, yetkisiz "ekspertiz raporu düzenlenemez" diyor; adın kendisi hizmeti "ekspertiz" olarak sunuyor |
| Karıştırılma | Yüksek (ExperCep ile ses/anlam benzerliği; aynı müşteri kitlesi) |
| ASO | "ekspertiz" kelimesi aramada güçlü olabilir (hacim doğrulanamadı) ama uygulama yanlış beklentiyle indirilir → iade/kötü yorum |
| **Karar** | **Önerilmez.** |

### 1.4 En iyi 3 öneri

1. **Arabaskop** — "Arabaskop: OBD2 Araç Verisi"
   - Ayırt edici, uydurma bir kelime → marka tescili için en güçlü aday; ekspertiz/puanlama iddiası taşımıyor ("bakma aleti").
   - Bulunan çakışma: **yok** (web, App Store dizini); .com boş görünüyor. Play içi arama ve .com.tr doğrulanamadı.
2. **OBDCep** — "OBDCep: Arıza Kodu, Canlı Veri"
   - İşlevi ve arama kelimesini (OBD) adın içinde taşıyor → ASO avantajı; en kısa ad.
   - Çakışma: aynı ad **yok**; "OBD…" ön ekli çok uygulama var (genel terim). Zayıf yanı: "OBD" tanımlayıcı olduğundan TÜRKPATENT'te tek başına korunması zor (logo/şekil ile birlikte başvurulmalı).
3. **CepTeşhis** — "CepTeşhis: OBD2 Arıza Kodları"
   - Türk kullanıcı için anlamı anında net ("arıza teşhisi telefonda"); kullanıcının "CepEkspertiz" fikrine en yakın, ama riskli kelime yok.
   - Çakışma: aynı ad **yok**; "Cep Eksper" (Generali, telefon sigortası) uzak benzer. "ş" harfi alan adı/URL'de "s" olur (cepteshis.com — boş görünüyor).

Yedek: **MotorCep** (temiz ama sıradan). **Kaçınılacak:** "Nabız", "Skor", "Karne", "Röntgen" içeren adlar (bulunan aktif ürünler var).

### 1.5 TÜRKPATENT marka araştırması — kullanıcı nasıl yapar (👤)

1. turkpatent.gov.tr → **"Araştırma yap" → Marka** ([çevrim içi marka araştırma](https://www.turkpatent.gov.tr/arastirma-yap?form=trademark)); ücretsizdir ([kobitime](https://kobitime.com/marka-tescili-nasil-yapilir-2026/)).
2. Her aday için hem birleşik hem ayrık yazımı arayın: "arabaskop", "araba skop", "obdcep", "obd cep", "cepteshis", "cep teşhis", "cep teshis".
3. Sonuçları **Nice sınıfı** ile süzün: **9** (indirilebilir yazılım/uygulama), **42** (yazılım hizmeti/SaaS), **12** (araç aksesuarı — adaptör satılırsa). Aynı sınıfta aynı/benzer ad varsa adı eleyin.
4. Başvuru: e-Devlet şifresiyle **EPATS** üzerinden; başvuru tarihi koruma başlangıcı sayılır → seçilen ad için **yayından önce** başvurun ([ikas](https://ikas.com/tr/blog/marka-tescili-nedir-nasil-ve-nereden-yapilir), [kobitime](https://kobitime.com/marka-tescili-nasil-yapilir-2026/)).
5. Kararsız kalırsanız bir marka vekilinden "benzerlik araştırması" isteyin (ücretli).

### 1.6 İsme karar vermeden önce 👤 kontrol listesi

- [ ] Telefonda Google Play + App Store'da 3 adayı arayın (ekran görüntüsü alın).
- [ ] .com ve .com.tr'yi bir kayıt firmasında (ör. isimtescil, natro) sorgulayın.
- [ ] TÜRKPATENT 9 ve 42. sınıf araması.
- [ ] Instagram/YouTube/X kullanıcı adı boş mu?
- [ ] Paket adı (K2) seçilen ada göre: ör. `com.arabaskop.app` (ilk yüklemeden sonra değişmez).

---

## 2. Rakipler

### 2.1 Uygulama rakipleri

| Uygulama | Play puanı / indirme (TR sayfası) | Fiyat (₺, App Store TR; Play'de liste görünmüyor) | Model | Türkçe | Güçlü yan | Zayıf yan |
|---|---|---|---|---|---|---|
| **Car Scanner ELM OBD2** | 4,7 · 10 Mn+ ([Play](https://play.google.com/store/apps/details?id=com.ovz.carscanner&hl=tr&gl=TR)) | Süresiz Pro ₺499,99; 1 yıllık ₺31,99; 6 aylık ₺24,99 ([App Store TR](https://apps.apple.com/tr/app/id1259933623?l=tr)) | Freemium; tek seferlik **veya** abonelik | **Var** (App Store dil listesi) | Ücretsiz özellik bolluğu; TR'de forumlarda öneriliyor ([n11 yorumu](https://www.n11.com/urun/elm327-ariza-tespit-cihazi-bluetooth-ariza-okuma-silme-4864-16770350)) | Karmaşık arayüz; "ikinci el ön kontrol" akışı yok (doğrulanamadı: ayrıntılı özellik testi yapılmadı) |
| **Torque Pro** | 3,2 · 1 Mn+; son güncelleme 03.02.2025 ([Play](https://play.google.com/store/apps/details?id=org.prowl.torque&hl=tr&gl=TR)) | ₺10,75 ücretli uygulama (Play sayfasında; ara bellek olabilir) | Ücretli uygulama | Doğrulanamadı | Ünlü ad, eklentiler | Eski, güncelleme seyrek, düşük puan |
| **OBD Auto Doctor** | 4,1 · 1 Mn+; güncelleme 07.12.2026 ([Play](https://play.google.com/store/apps/details?id=com.obdautodoctor&hl=tr&gl=TR)) | Aylık ₺229,99; yıllık ₺999,99; 30 günlük geçiş ₺599,99; Pro (eski) ₺1.999,99 ([App Store TR](https://apps.apple.com/tr/app/id908897183?l=tr)) | Abonelik ağırlıklı | **Yok** ([App Store TR](https://apps.apple.com/tr/app/id908897183?l=tr); kullanıcı yorumu "Türkçe dil desteği yok") | Temiz arayüz, hazırlık testleri | TR için pahalı; Türkçe yok |
| **Infocar** | 3,6 · 10 Mn+; reklam içerir ([Play](https://play.google.com/store/apps/details?id=mureung.obdproject&hl=tr&gl=TR)) | Doğrulanamadı | Ücretsiz + reklam + abonelik/IAP | **Var** (Türkçe mağaza metni) | Sürüş stili, Türkçe | Reklam, düşük puan |
| **EOBD Facile** | 4,7 · 10 Mn+ ([Play](https://play.google.com/store/apps/details?id=org.eobdfacile.android&hl=tr&gl=TR)) | Basic ₺999,99; Plus ₺1.999,99 ([App Store TR](https://apps.apple.com/tr/app/eobd-facile/id713921569)) | Tek seferlik sürümler | **Var** | **Yerleşik ELM327 adaptör testi**; Plus'ta paylaşılabilir **PDF rapor** | Kod silme ücretli (TR kullanıcı yorumu) |
| **OBDeleven** | Doğrulanamadı | PRO ₺3.999,99; ULTIMATE ₺12.999,99–14.999,99; kredi paketleri ([App Store TR](https://apps.apple.com/tr/app/id1643119107?l=tr)) | Kendi cihazı + abonelik/kredi; ELM327 ile yalnız temel OBD2 | **Yok** (geliştirici "planlarda" demiş) | Kodlama, marka derin teşhis | Pahalı, kendi donanımı |
| **Carly** | Doğrulanamadı | All Brands ₺549,99; +Smart Mechanic ₺1.299,99 ([App Store TR](https://apps.apple.com/tr/app/app/id467344155?l=tr)) | Kendi tarayıcısı + yıllık lisans | **Yok** | **"Used Car Check"**: kilometre manipülasyonu kontrolü — ikinci el için doğrudan rakip özellik ([Carly blog](https://www.mycarly.com/blog/car-check/detect-odometer-rollback/), [CAR Magazine](https://carmagazine.co.uk/features/car-culture/carly-scanner-review)) | Kendi cihazı şart (ELM klon değil) |
| **LambdaOBD** | Doğrulanamadı | Doğrulanamadı | Doğrulanamadı | Doğrulanamadı | Açıklamasında "used-car check" ve "sağlık kararı" ([Play](https://play.google.com/store/apps/details?id=com.lambdaobd.app)) | Yeni, küçük |

**Türkiye'ye özgü / yerel:**

| Ürün | Ne yapıyor | Not |
|---|---|---|
| [Oto Nabız](https://otonabiz.com) | Yapay zekâ ile araç teşhisi, bakım takibi | Ad çakışması nedeniyle "Nabız" adayları elendi |
| "Hayırlansın" | Yapay zekâ "ekspertiz", ilan, **OBD arıza kontrolü**, masraf takibi ([araclo forum](https://www.araclo.com/forum/threads/arac-almadan-once-yapay-zeka-ile-inceleme-yapabileceginiz-bir-uygulama), [donanımarşivi](https://forum.donanimarsivi.com/posts/11520012/)) | "Ekspertiz" kelimesini açıkça kullanıyor → yönetmelik sonrası risk onlarda |
| [EkspertizAI](https://apps.apple.com/us/app/id6747200897) | Fotoğrafla boya/hasar tahmini, analiz başı ₺49,99 | **Rapor başı fiyat çapası** (düşük uç) |
| [Araç Skor](https://aracskor.com) | Kullanıcının girdiği bilgiye göre satın alma öncesi risk skoru | Veri girişi, OBD yok |
| [OtoRöntgen](https://otorontgen.com) | İlan analizi Chrome eklentisi, 0–100 skor | OBD yok |

**Bizim farkımız (konumlandırma):** Ucuz klon adaptörle çalışan, **tam Türkçe**, **adaptör testi** + **sürüşte kendiliğinden ölçüm** + **kod silinme izleri** + **PDF veri özeti**; abonelik yok; veri telefonda.

### 2.2 Yerel fiyat çapası: oto ekspertiz ücretleri (dikkatli kullan)

| Kaynak | Paket ve fiyat (2026) |
|---|---|
| [arabam.com Oto Ekspertiz](https://arabam.com/oto-ekspertiz) | Start **5.160 TL** (liste 6.450) · Avantaj 6.400 · Plus 8.200 · Full 8.800 · Premium **12.600 TL** |
| [Samsun örneği (habergazetesi)](https://www.habergazetesi.com.tr/samsun-oto-ekspertiz-fiyatlari) | Eko 5.500 · Bold 6.500 · Business 8.000 · First Class 9.500 · Black Box 13.500 TL |
| [araclo — 2026 masraf rehberi](https://www.araclo.com/blog/ikinci-el-arac-masraflari-2026-alimdan-kullanima-tum-gider-kalemleri) | Orta paket ekspertiz 5.500–9.000 TL |
| Taslak yönetmelik | Ekspertiz bedellerinin işletmede ve internet sitesinde ilan zorunluluğu (md. 14/g, [taslak PDF](https://www.sesob.org.tr/assets/file/genelgeler/1753.pdf)) |

**Nasıl kullanılmalı:**
- İç hesapta "kullanıcı 5 aday araca bakıyorsa 5 × 5.000+ TL" mantığı → **ön eleme** değeri güçlü ([araclo "kendi kontrolünüz" yazısı](https://www.araclo.com/blog/ekspertiz-nasil-yapilir-adim-adim-kendi-kontrolunuz-2026) aynı gerekçeyi kullanıyor).
- **Mağazada/paywall'da asla** "ekspertizden ucuz", "ekspertiz yerine" denmez (ikame iddiası = yönetmelik riski + yanıltıcı). Doğru çerçeve: "Profesyonel incelemeye götürmeden önce motor verilerine kendiniz bakın."

### 2.3 Pazar büyüklüğü (bağlam)

- 2025'te devri yapılan araç sayısı (tüm araç türleri) **11.213.405** (TÜİK, [Habertürk](https://www.haberturk.com/ikinci-el-arac-satislari-2025-te-rekor-kirdi-3853894-ekonomi)); ikinci el otomobil satışı **7,5 milyonu aştı** ([log.com.tr](https://www.log.com.tr/2025te-ikinci-el-otomobil-pazari-da-rekor-kirdi/)); 2Plan'a göre pazar 9,4 milyon adet ([Motor1](https://tr.motor1.com/news/785379/2025-ikinci-el-verileri-2plan/)) — kaynaklar farklı tanım kullanıyor.
- ELM327 klon adaptör fiyatları: ~322–1.437 TL aralığında ilanlar ([cimri](https://www.cimri.com/elm327-obd2)); n11'de bir ürün 505 değerlendirme, ₺379,90 ([n11](https://www.n11.com/urun/elm327-ariza-tespit-cihazi-bluetooth-ariza-okuma-silme-4864-16770350)).

---

## 3. Fiyatlandırma

### 3.1 Google Play Türkiye ücret yapısı (31.12.2026'dan itibaren)

- Google, Türkiye için yeni ücretleri ve alternatif ödeme seçeneklerini **31.12.2026'ya kadar** uygulayacağını, Play Faturalandırma kullanılırsa **%5 ek faturalandırma ücreti** olacağını, kullanıcıların uygulama dışı web sitesine yönlendirilebileceğini duyurdu ([Google TR blog, 20.11.2026](https://blog.google/intl/tr-tr/sirket-haberleri/google-play-is-modeli-ile-ilgili-guncellemeler/)).
- Oranlar ([Google yardım](https://support.google.com/googleplay/android-developer/answer/16954621?hl=en); TR = 31.12.2026):

| İşlem (yeni kurulumlar) | Standart | New Apps & Games programı | İlk 1 M$ yıllık kazanç |
|---|---|---|---|
| Tekrarlamayan uygulama içi / harici web bağlantısı | %20 | %15 | **%10** |
| Tekrarlayan (abonelik) | %10 | %10 | %10 |
| + Play Faturalandırma ücreti | **%5** (varsa) | %5 | %5 |

- "Yeni kurulum" = uygulamanın Play'den ilk kurulduğu/güncellendiği tarih yürürlük tarihinden sonra. Bizim uygulama 2027'de yayınlanacağı için **tüm kullanıcılar "yeni kurulum"**.
- İlk 1 M$ kademesi için **%15 hizmet ücreti kademesine kayıt** gerekiyor olabilir; TR tablosunda koşul yazmıyor → **kayıt olun** ([%15 kademe](https://support.google.com/googleplay/android-developer/answer/10632485)).
- **KDV:** Türkiye'deki alıcılar için KDV'yi Google belirler, tahsil eder, öder; fiyat KDV dahil girilir ([Google vergi sayfası](https://support.google.com/googleplay/android-developer/answer/138000)). KDV oranı %20 ([DigitalOcean TR vergi](https://docs.digitalocean.com/platform/billing/taxes/tur/)).
- **Gelir vergisi (GVK mük. 20/B):** Şartları sağlayan gerçek kişi geliştiricinin mağaza hasılatından banka **%15 stopaj** keser, 2026 sınırı **5.300.000 TL**; istisna belgesi + tek banka hesabı gerekir; 20/B kapsamındaki işlemler KDV'den istisna ([Vergi Merkezi](https://www.vergimerkezi.com.tr/mobile-app-developer-vergi-rehberi/), [fatiharas](https://www.fatiharas.com/?p=14864)). 👤 Mali müşavirle doğrulayın.
- **Fiyat kademesi:** Play, Türkiye'de TRY ile fiyatlandırmayı destekler ([desteklenen konumlar](https://support.google.com/googleplay/android-developer/answer/9306917)); ürün başına serbest fiyat girilir. TRY için kesin min/maks aralık bu oturumda okunamadı → **doğrulanamadı** ([fiyat aralıkları sayfası](https://support.google.com/googleplay/android-developer/answer/138294)). Pazarda yaygın uç ",99" (₺49,99 / ₺199,99 / ₺499,99 — yukarıdaki App Store TR fiyatları).

### 3.2 Net gelir tablosu (tek seferlik ürün, Play Faturalandırma)

Varsayımlar: KDV %20 fiyatın içinde; Google ücreti **KDV hariç** tutar üzerinden (Google'ın genel uygulaması; TR sayfasında açıkça yazmıyor → doğrulanamadı); 20/B stopajı Google'ın ödediği tutarın %15'i; kur farkı, banka masrafı yok.

**Senaryo A — %10 hizmet + %5 faturalandırma = %15** (ilk 1 M$, kademeye kayıtlı)

| Kullanıcı öder | KDV (%20 dahil) | KDV hariç | Google %15 | Size ödenen | 20/B %15 stopaj | **Net** | Net / fiyat |
|---|---|---|---|---|---|---|---|
| 99 TL | 16,50 | 82,50 | 12,38 | 70,12 | 10,52 | **59,61** | %60 |
| 149 TL | 24,83 | 124,17 | 18,62 | 105,54 | 15,83 | **89,71** | %60 |
| 199 TL | 33,17 | 165,83 | 24,88 | 140,96 | 21,14 | **119,81** | %60 |
| 249 TL | 41,50 | 207,50 | 31,12 | 176,38 | 26,46 | **149,92** | %60 |

**Senaryo B — standart %20 + %5 = %25** (kademeye kayıt yoksa)

| Kullanıcı öder | KDV hariç | Google %25 | Size ödenen | Stopaj | **Net** | Net / fiyat |
|---|---|---|---|---|---|---|
| 99 TL | 82,50 | 20,62 | 61,88 | 9,28 | **52,59** | %53 |
| 149 TL | 124,17 | 31,04 | 93,12 | 13,97 | **79,16** | %53 |
| 199 TL | 165,83 | 41,46 | 124,38 | 18,66 | **105,72** | %53 |
| 249 TL | 207,50 | 51,88 | 155,62 | 23,34 | **132,28** | %53 |

- Abonelik olsaydı ücret %10+%5 olurdu, ama ürünümüz tek seferlik fayda sağlıyor (bkz. 3.3).
- Web satışı (iyzico/Stripe) + Play'den harici bağlantı: harici web bağlantısı ücreti ilk 1 M$'da %10 ([Google yardım](https://support.google.com/googleplay/android-developer/answer/16954621?hl=en)) + ödeme kuruluşu komisyonu + KDV'yi **siz** beyan edersiniz → ilk aşamada değmez; web sürümü için ayrı değerlendirin.

### 3.3 Model seçenekleri

| Model | Artı | Eksi | Karar |
|---|---|---|---|
| **Rapor başına (tüketilebilir)** | Kullanım anıyla birebir; "bu araba için öde" anlaşılır; düşük giriş bedeli | Her araç için tekrar ödeme sürtünmesi | **Ana ürün** |
| **Çoklu rapor paketi** (ör. 3 rapor hakkı, süresiz) | Araç arayan kişi 3–5 araca bakar; birim fiyat düşer, sepet büyür | Hak takibi gerekir (uygulama tarafında sayaç) | **Ana ürünle birlikte** |
| Araç başına (VIN'e bağlı sınırsız) | Kendi aracını izleyene uygun | Klon adaptör/araç VIN vermeyebilir (Mode 09 desteklenmeyebilir) → destek yükü | Faz 2 ("Aracım" paketi) |
| 7 günlük "araç alırken" paketi | Hikâyesi güzel | Play'de bu bir tek seferlik ürün + uygulama içi süre takibi; süre dolunca şikâyet; saat/zaman manipülasyonu | Önerilmez (paketle aynı ihtiyaç, daha karmaşık) |
| Kalıcı premium (tek ödeme) | Basit; TR kullanıcısı aboneliği sevmez (Car Scanner süresiz Pro örneği) | Rapor gelirini yer; tek seferlik satış | Faz 2, rapordan pahalı (ör. 449,99) |
| Abonelik | Düzenli gelir, %10 düşük ücret | Play politikası: abonelik **sürekli/tekrarlayan değer** sunmalı; tek seferlik fayda uygulama içi ürün olarak satılmalı ([Abonelik politikası](https://support.google.com/googleplay/android-developer/answer/9900533?hl=en)); TR'de abonelik yorgunluğu (rakip yorumları) | **Hayır** |

### 3.4 Net öneri

| Ürün kimliği (öneri) | İçerik | Fiyat (KDV dahil) | Net (Senaryo A) |
|---|---|---|---|
| `veri_ozeti_1` (tüketilebilir) | 1 araç veri değerlendirmesi: tam ayrıntı + PDF + paylaşım | **149,99 TL** | ~90 TL |
| `veri_ozeti_3` (tüketilebilir, 3 hak) | Araç arayanlar için 3 değerlendirme, süre sınırı yok | **299,99 TL** | ~181 TL |
| Faz 2: `aracim_premium` (kalıcı) | Kendi aracım: sınırsız özet + gelişmiş kayıt | 449,99 TL (test edilecek) | — |

- **Kullanıcının 200 TL fikri:** Mantıksız değil (en ucuz ekspertiz paketinin %4'ü). Ama Türk kullanıcı bunu Car Scanner'ın **süresiz Pro ₺499,99**'u ve **EkspertizAI ₺49,99/analiz** ile kıyaslayacak; tek rapor için 199,99 dürtüsel satın alma eşiğinin üstünde kalabilir (bu bir yargıdır, veriyle **doğrulanmadı**).
- **Yapılacak:** Lansmanda 149,99 ile başlayın; ilk ~300 ödeme sayfası görüntülemesinden sonra Play Console **fiyat deneyi** ile **149,99 vs 199,99** A/B test edin (kontrol + en çok 2 varyant; [Google yardım](https://support.google.com/googleplay/android-developer/answer/13343030?hl=en)). Kazanan fiyatı uygulayın.
- `docs/magaza/odeme-kurulumu.md` içindeki örnek kimlikler (`on_kontrol_raporu`, `premium_omur_boyu`) bu öneriyle güncellenmeli → **uygulama-geliştirici/PM görevi** (bu belgede kod/dosya değiştirilmedi). Not: "ön kontrol raporu" ifadesindeki "rapor" kelimesi ürün içinde "veri özeti" ile değiştirilmeli.

---

## 4. Ücretsiz / ücretli sınır

### 4.1 İlke

- Ücretsiz kısım **güven** kazandırır ve kullanıcının adaptörünün çalıştığını kanıtlar. Ücretli kısım **zaman kazandıran derleme + kalıcı belge**dir.
- Güvenlik ve dürüstlük: kullanıcının **kendi aracında yanan arıza lambasının sebebini** ücret duvarının arkasına koymayın (kötü yorum + Play "yanıltıcı" riski).

### 4.2 Tablo

| Özellik | Ücretsiz | Ücretli (veri özeti) |
|---|---|---|
| Bağlantı (BT/Wi-Fi/USB) + **adaptör testi** (klon tespiti, desteklenen komutlar) | ✔ | |
| Canlı veri, göstergeler | ✔ | |
| Kayıtlı/bekleyen/kalıcı arıza kodlarını okuma + Türkçe açıklama | ✔ | |
| Kod silme (onaylı, uyarılı) | ✔ | |
| Hazırlık (readiness) testlerinin durumu | ✔ (tamam / tamamlanmadı sayısı) | Ayrıntılı yorum + "neden önemli" |
| Kodların silinme izleri (silinmeden beri km, süre, ısınma çevrimi) | Sonuç kategorisi: "İzlenmeli bulgu var / yok" | **Sayısal değerler**, açıklama, zaman çizgisi |
| Sürüşte otomatik testler (akü/şarj, rölanti, 0–50/0–60, soğutma, yakıt karışımı, frenleme…) | ✔ Testler **koşar**; her bölümün **durumu** görünür (Normal / İzlenmeli / Veri yok) | Ölçülen değerler, eşikler, grafikler, bölüm açıklamaları |
| Bölüm puanları | Genel durum + bölüm durumları | Bölüm bölüm sayısal değerlendirme |
| **PDF veri özeti**, paylaşma, arşiv | | ✔ |
| Sürüş kaydı | Son 1 kayıt, ekranda | Sınırsız + CSV/PDF dışa aktarma (Faz 2 premium'a da konabilir) |
| Yakıt analizi | Anlık/ortalama | Depo kaydıyla kalibrasyon raporu (Faz 2) |

### 4.3 "Aha!" anı ve önizleme mekaniği

- **Aha anı:** Kullanıcı aday araçta 10–15 dk normal sürüş yapar; dönüşte ekranda "**7 bölüm ölçüldü — 5 Normal, 1 İzlenmeli, 1 Veri yok**" ve "**Kodların yakın zamanda silindiğine dair iz: İzlenmeli**" görür. Bu, satıcıya soru sorma gerekçesi verir; ayrıntı ve belge ücretlidir.
- **Dürüst teaser kuralları:**
  - Bulanıklaştırma **gerçek** içeriğin üzerine yapılır (sahte sayı/rapor gösterilmez).
  - Ücretsiz ekranda kategori sonucu **doğru** ve tamdır; ücret yalnızca ayrıntı, açıklama, PDF ve paylaşım içindir.
  - "Veri yok" olan bölüm de açıkça yazılır; satın alma o bölümü ölçülebilir yapmaz → paywall'da bunu söyle (iade şikâyetini azaltır).
  - Satın almadan önce **örnek PDF** (demo araç verisiyle, "ÖRNEK" filigranlı) gösterilir.
  - Kapatma (X) düğmesi her zaman görünür; ücretsiz özellikler kilitlenmez ([Abonelik politikasındaki görünür kapatma/yanıltıcı ödeme ekranı ilkeleri](https://support.google.com/googleplay/android-developer/answer/9900533?hl=en) tek seferlik ürünlerde de iyi uygulama olarak alınmalı).
  - Satın alma, **o test oturumuna** bağlanır: kullanıcı önce test yapar, sonra öder → "ödedim ama aracım desteklemiyor" vakası azalır.

---

## 5. Paywall metni (Türkçe, tam metin)

> Ürün adı yerine `{URUN}` yazıldı. Fiyatlar 3.4'teki öneridir; Play'den gelen yerelleştirilmiş fiyat dizesi gösterilmelidir.

```
Başlık:
Bu aracın veri özetinin tamamını görün

Alt başlık:
Testler tamamlandı. Bölüm sonuçlarının ayrıntısı, ölçülen değerler ve PDF bu sayfadan açılır.

Neler açılır:
• Her bölüm için ölçülen değerler ve karşılaştırıldığı aralıklar (akü ve şarj, rölanti, hızlanma, soğutma, yakıt karışımı, frenleme)
• Arıza kodlarının silinmesine dair izler: silinmeden beri gidilen yol, geçen süre, ısınma çevrimi sayısı
• Kayıtlı, bekleyen ve kalıcı kodların açıklamalı listesi tek sayfada
• Paylaşılabilir PDF veri özeti; telefonunuzda arşivlenir
• "Veri yok" görünen bölümlerin neden ölçülemediğine dair açıklama

Fiyat:
1 veri özeti — 149,99 TL
3 veri özeti (araç bakarken) — 299,99 TL
Tek seferlik ödeme. Abonelik değildir, otomatik yenilenmez.

Bilmeniz gerekenler:
• Verileriniz telefonunuzda kalır; sunucuya gönderilmez, hesap gerekmez.
• {URUN} aracınızda salt okuma yapar. Arıza kodu silme yalnızca siz onaylarsanız yapılır.
• Ölçülebilen değerler aracınızın ve adaptörünüzün desteklediği verilerle sınırlıdır.
• Ödeme Google Play üzerinden alınır. İade talepleri Google Play iade politikasına tabidir.

Düğme:
149,99 TL ile veri özetini aç

İkincil bağlantılar:
Örnek PDF'i göster · Şimdilik geç

Yasal not:
Bu veri özeti ekspertiz raporu değildir. Aracın verilerinden bilgilendirme amaçlı hazırlanır; aracın alınıp alınmaması yönünde bir görüş içermez. Kaporta, boya, hasar ve kilometre geçmişi gibi konuları ölçmez. Satın alma kararı öncesinde yetkili bir kuruluşa inceleme yaptırmanız önerilir. Sonuçlar tahminidir.
```

- Google Play iade politikası bağlantısı: [support.google.com/googleplay/answer/2479637](https://support.google.com/googleplay/answer/2479637?hl=tr) (sayfa, iadelerde önce geliştiriciye başvurmayı öneriyor; uygulama içi ürün için sabit bir iade süresi yazmıyor).
- Kaçınılanlar: "en iyi", "1 numara", "kandırılmayın", "milyonlarca lira kaybetmeyin", "ekspertizden ucuz", geri sayım sayacı, sahte indirim.

---

## 6. ASO

### 6.1 Anahtar kelimeler

- **Arama hacmi: doğrulanamadı.** Google Play'in ve Google Keyword Planner'ın Türkiye verisine bu oturumdan erişilemedi. Aşağıdaki sıralama, satıcıların ürün başlıklarında kullandığı dil (kullanıcı dilinin göstergesi) ve rakip başlıklarına göre **nitel** tahmindir.

| Öncelik | Kelime | Gerekçe / kaynak |
|---|---|---|
| 1 | arıza tespit | TR pazaryerlerinde adaptörler "arıza tespit cihazı" diye satılıyor ([n11](https://www.n11.com/urun/elm327-ariza-tespit-cihazi-bluetooth-ariza-okuma-silme-4864-16770350), [akakce](https://www.akakce.com/ariza-tespit-cihazi,5.html), [cimri](https://www.cimri.com/elm327-obd2)) |
| 1 | ELM327, OBD2 | Ürün adlarında standart terim (aynı kaynaklar); rakip başlıklarında ([Car Scanner](https://play.google.com/store/apps/details?id=com.ovz.carscanner&hl=tr&gl=TR)) |
| 1 | arıza kodu okuma / silme | Satıcı başlıkları: "arıza okuma silme" ([n11](https://www.n11.com/urun/elm327-ariza-tespit-cihazi-bluetooth-ariza-okuma-silme-4864-16770350)) |
| 2 | motor arıza lambası | Kullanıcı yorumlarındaki ifade (aynı n11 sayfası) |
| 2 | canlı veri, yakıt tüketimi, akü voltajı | Özellik kelimeleri |
| 2 | ikinci el araç kontrolü | Ana kullanım senaryosu; "ekspertiz" yerine kullanılacak ifade |
| 3 | Bluetooth adaptör testi, Türkçe | Fark yaratan özellik; OBD Auto Doctor/OBDeleven/Carly'de Türkçe yok |

- Play'de ayrı anahtar kelime alanı yok; kelimeler başlık, kısa ve uzun açıklamada **doğal cümle içinde** geçmeli; tekrar/yığma yasak ([Metadata politikası](https://support.google.com/googleplay/android-developer/answer/9898842)).

### 6.2 "Ekspertiz" kelimesinin ASO riski

| Seçenek | Artı | Risk |
|---|---|---|
| Hiç kullanma | Yönetmelik/marka açısından en temiz | "ekspertiz" aramalarında görünmeme (hacim doğrulanamadı) |
| **Yalnızca uyarıda bir kez** ("…ekspertiz raporu değildir") | Kullanıcı beklentisini düzeltir; hukuken savunma | Play açıklamadaki kelimeleri dizinler → "ekspertiz" aramasında çıkabilirsiniz → yanlış beklentiyle indirme, 1 yıldız, iade; Bakanlık denetiminde "bu kelimeyle pazarlıyor" algısı (düşük ama sıfır değil) |
| Başlık/kısa açıklama/ekran görüntüsünde kullanma | Arama görünürlüğü | **Kabul edilemez** (yönetmelik + Play yanıltıcı meta veri) |

**Öneri:** Uyarıda **bir kez**, en sonda, olumsuz cümle içinde. Alternatif ifade (kelimesiz): "Bu uygulama yetkili bir kuruluşun araç incelemesi yerine geçmez." Avukat görüşüne göre ikisinden biri seçilsin.

### 6.3 Kısa açıklama (≤80)

```
Arıza kodlarını oku, canlı veriyi izle, sürüşte aracın verilerini özetle.
```
(73 karakter)

Alternatif: `ELM327 ile arıza tespit: kod oku ve sil, canlı veri, adaptör testi.` (68)

### 6.4 Uzun açıklama taslağı (≤4000)

```
{URUN}, aracınızın OBD-II soketine takılan ELM327 uyumlu bir adaptörle motor verilerini telefonunuzda gösterir. Arıza kodlarını okur, canlı verileri izler ve kısa bir sürüşte aracın verilerinden bilgilendirme amaçlı bir özet hazırlar. Tamamen Türkçe; hesap gerekmez.

ARIZA KODLARI
• Kayıtlı, bekleyen ve kalıcı arıza kodlarını Türkçe açıklamalarıyla okuyun
• Motor arıza lambasının neden yandığını görün
• Kodları yalnızca onayınızla silin; silmeden önce ne olacağını anlatan uyarılar
• Emisyon hazırlık testlerinin durumu

CANLI VERİ
• Hız, devir, motor sıcaklığı, akü voltajı, gaz konumu, yakıt düzeltmeleri ve aracınızın desteklediği diğer değerler
• Gösterge ve grafikler, gece kullanımına uygun koyu tema

SÜRÜŞTE VERİ DEĞERLENDİRMESİ
• Normal sürüş sırasında ölçümler kendiliğinden yapılır: akü ve şarj, rölanti, hızlanma, soğutma, yakıt karışımı, frenleme
• Her bölüm için durum: Normal aralıkta, İzlenmeli veya Veri yok
• Arıza kodlarının yakın zamanda silinip silinmediğine dair veriler
• İsteğe bağlı ücretli veri özeti: ölçülen değerler, açıklamalar ve paylaşılabilir PDF
• İkinci el araç bakarken satıcıya sormanız gereken soruları belirlemenize yardımcı olur

ADAPTÖR TESTİ
• Ucuz klon adaptörlerin gerçekte hangi komutları desteklediğini gösterir
• Bağlantı sorunlarında ne yapmanız gerektiğini anlatır

YAKIT VE SÜRÜŞ KAYDI
• Anlık ve ortalama yakıt tüketimi tahmini
• Sürüş kaydı ve dışa aktarma

BAĞLANTI
• Bluetooth (klasik ve BLE), Wi-Fi ve USB adaptörler

GİZLİLİK
• Verileriniz telefonunuzda saklanır, sunucuya gönderilmez
• Hesap yok, reklam yok

ÜCRETLER
• Bağlantı, adaptör testi, canlı veri, arıza kodu okuma ve silme ücretsizdir
• Ayrıntılı veri özeti ve PDF tek seferlik uygulama içi satın almadır; abonelik yoktur

GEREKENLER
• OBD-II soketi olan araç (Avrupa'da genellikle 2001 sonrası benzinli, 2004 sonrası dizel)
• ELM327 uyumlu OBD-II adaptör (ayrıca satın alınır)
• Android 6.0 veya üzeri

ÖNEMLİ
• Bu uygulama ekspertiz raporu düzenlemez; sonuçlar araç verilerinden bilgilendirme amaçlıdır ve aracın alınıp alınmaması konusunda görüş içermez.
• Kaporta, boya, hasar kaydı ve kilometre geçmişi ölçülmez. Satın almadan önce yetkili bir kuruluşa inceleme yaptırın.
• Gösterilen tüketim, performans ve durumlar tahminidir. Her araç her veriyi desteklemez; sonuçlar adaptörün kalitesine bağlıdır.
• Arıza kodu silmek arızayı gidermez.
• Sürüş sırasında telefona bakmayın. Testleri yalnızca güvenli yolda ve hız sınırlarına uyarak yapın.

Gizlilik politikası: [ALAN_ADI]/gizlilik
Destek: [E-POSTA]
```
(2527 karakter; {URUN} yerine 9 harfli bir adla ~2.530 — sınırın çok altında.)

- "Wi-Fi ve USB" satırı T2/T3 bitmeden yayına girerse silinmeli (bkz. `docs/magaza/magaza-metinleri.md`).
- `[ALAN_ADI]`, `[E-POSTA]` yayın öncesi doldurulacak alanlardır (paywall değil, mağaza metni).

### 6.5 Ekran görüntüsü başlıkları (6)

| # | Ekran | Başlık |
|---|---|---|
| 1 | Canlı gösterge paneli | Aracınızın verileri, canlı ve Türkçe |
| 2 | Arıza kodu listesi + açıklama | Arıza lambası neden yandı, görün |
| 3 | Adaptör testi sonucu | Adaptörünüz gerçekten ne destekliyor? |
| 4 | Sürüş sırasında test ilerlemesi | Normal sürüşte ölçümler kendiliğinden yapılır |
| 5 | Bölüm durumları (Normal / İzlenmeli / Veri yok) | Bölüm bölüm veri değerlendirmesi |
| 6 | PDF veri özeti (demo VIN, "ÖRNEK" filigranı) | Paylaşılabilir PDF veri özeti |

- Ekran görüntülerinde mühür, rozet, "onaylı", "sertifikalı", "ekspertiz" yok; gerçek VIN/plaka yok.

---

## 7. Satış kanalları ve ilk 1.000 kullanıcı

### 7.1 Kanallar

| Kanal | Nasıl | Neden işe yarar | Not |
|---|---|---|---|
| **Trendyol / Hepsiburada / n11 adaptör satıcıları** | Kutuya QR'lı kart: "Türkçe uygulama + adaptör testi"; satıcıya özel kodla **1 ücretsiz veri özeti** (Play promosyon kodu) | Satıcının derdi "çalışmıyor" iadeleri; adaptör testi bunu azaltır (doğrulanamadı: iade oranı verisi yok — satıcıya sorulmalı). Yorumlarda kullanıcılar zaten uygulama öneriyor ([n11 yorumu](https://www.n11.com/urun/elm327-ariza-tespit-cihazi-bluetooth-ariza-okuma-silme-4864-16770350)) | İlk 5 satıcıyla elden konuşun; gelir paylaşımı yerine ücretsiz kod ile başlayın |
| **Oto forumları** | [araclo forum](https://www.araclo.com/forum), donanımarşivi, marka kulüpleri (Opel/Fiat/Renault grupları) | Rakip yerel uygulamalar da buradan duyuruluyor ([araclo örneği](https://www.araclo.com/forum/threads/arac-almadan-once-yapay-zeka-ile-inceleme-yapabileceginiz-bir-uygulama)) | Reklam değil, "ELM327 klonu nasıl test edilir" rehberi + uygulama bağlantısı |
| **YouTube** | 3 video: (1) 400 TL'lik adaptör gerçek mi? (2) İkinci el araçta silinmiş arıza kodu izi nasıl görülür? (3) Corsa/Egea/Clio'da 10 dk test | Arama niyeti yüksek, Türkçe içerik az | Küçük oto kanallarına ücretsiz kod ile ürün gönderimi |
| **Web sitesi** | `/adaptor` rehberi, SSS (yol haritası W4/W5) | Google aramasından organik trafik | "ekspertiz" kelimesi sitede de yalnız uyarıda |

### 7.2 İlk 1.000 kullanıcı planı (kısa)

| Hafta | Hedef | Eylem |
|---|---|---|
| 0–2 (kapalı test) | 12–20 testçi | Farklı marka/yaş araçlar; her biri 1 ücretsiz veri özeti → ilk ekran görüntüsü ve geri bildirim |
| 3–4 (yayın) | 150 | Forumlarda adaptör test rehberi; tanıdık galeri **dışı** ikinci el alıcıları |
| 5–8 | 500 | 3–5 adaptör satıcısıyla QR kart; 2 YouTube videosu; Play fiyat deneyi başlat |
| 9–12 | 1.000 | Kazanan fiyatı uygula; yorum isteme (yalnızca başarılı testten sonra, Play In-App Review API); 3'lü paket vurgusu |

- Ölçülecekler: kurulum → başarılı bağlantı oranı, test tamamlama oranı, paywall görüntüleme → satın alma oranı, iade oranı, 1–2 yıldız sebepleri.

---

## Ek A — Karakter kontrolü

- Başlık önerileri (python ile sayıldı): "Arabaskop: OBD2 Araç Verisi" 27 · "OBDCep: Arıza Kodu, Canlı Veri" 30 · "CepTeşhis: OBD2 Arıza Kodları" 29 · "MotorCep: OBD2 Arıza Kodları" 28 · "AraçDili: OBD2 Arıza Kodları" 28 · "Ön Bakış: OBD2 Araç Verisi" 26.
- Kısa açıklama 73, alternatif 68, uzun açıklama 2527 karakter (python ile sayıldı).

## Ek B — Kullanıcının yapacakları (👤)

1. Yönetmeliğin Resmî Gazete'de yayımlanıp yayımlanmadığını mevzuat.gov.tr'den kontrol et; avukattan "kendi kendine kullanılan yazılım" için görüş al.
2. 3 isim adayını Play/App Store/TÜRKPATENT/alan adı kayıt firmasında kontrol et; birini seç, marka başvurusu + alan adı al.
3. Play Console'da %15 hizmet ücreti kademesine kaydol; mali müşavirle 20/B istisna belgesi.
4. Fiyat kararını onayla (öneri: 149,99 / 299,99 + 199,99 deneyi).
