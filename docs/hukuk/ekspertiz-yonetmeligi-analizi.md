# Ekspertiz yönetmeliği taslağı — uygulamaya etkisi (L2)

> **Taslak — hukuki görüş değildir.** Bu not, ürün ekibinin risk değerlendirmesi ve avukata hazırlık içindir. Karar öncesi bir avukat (tercihen tüketici / ticaret hukuku) görüşü alınmalıdır.
>
> Ürün adı: **Karakutu** (karar 12.12.2026; isim notu `docs/strateji/isim-karakutu.md`).
> Hazırlayan: magaza-hukuk ajanı · Tarih: 12.12.2026 · Kapsam: `web/site/*`, `docs/magaza/*`, uygulama içi terimler

---

## 1. Güncel durum (12.12.2026 itibarıyla)

| Konu | Durum | Kaynak |
|---|---|---|
| Taslağın görüşe açılması | Ticaret Bakanlığı 05.05.2026'da "Motorlu Kara Taşıtı Ekspertiz Hizmetleri Hakkında Yönetmelik Taslağı"nı kurum ve sektör görüşüne açtı | [Ticaret Bakanlığı duyurusu](https://ticaret.gov.tr/haberler/motorlu-kara-tasiti-ekspertiz-hizmetleri-hakkinda-yonetmelik-taslagi-goruse-acildi), [AA](https://www.aa.com.tr/tr/ekonomi/motorlu-kara-tasiti-ekspertiz-hizmetlerine-cekiduzen-geliyor/3927307) |
| Resmî Gazete'de yayım | **Yayımlandığına dair kayıt bulunamadı** (12.12.2026 web taraması). Bakanlığın Aralık 2026 duyuruları kiralama yönetmeliği (RG 15.08.2026) hakkında; ekspertiz yönetmeliği için yayım haberi yok | [Bakanlık 07.12.2026 duyurusu](https://ticaret.gov.tr/haberler/motorlu-kara-tasitlarinin-kiralanmasina-iliskin-yonetmelik-1-ocak-2027-itibariyla-yururluge-giriyor), [Paraanaliz](https://www.paraanaliz.com/2026/ekonomi/ikinci-el-arac-alacaklar-dikkat-ekspertiz-hizmetlerinde-yetki-belgesi-donemi-basliyor-g-140453/) (görüşlerden sonra son şekli verilip RG'de yayımlanacak) |
| Taslaktaki yürürlük | 1/1/2027 (taslak md. 18); mevcut işletmelere yetki belgesi için 1/6/2027'ye kadar süre (taslak geçici md. 1) | [Taslak metni (SESOB genelgesi eki)](https://www.sesob.org.tr/assets/file/genelgeler/1753.pdf) |
| Metin değişti mi | Bilinmiyor. Yayımlanmış nihai metin yok; madde numaraları ve içerik değişebilir | — |

**Sonuç:** Hâlâ taslak. 1/1/2027 tarihi yayımlanırsa geçerli olur; yayım tarihi ertelenirse yürürlük de kayabilir. **Her ay RG kontrolü** önerilir (👤 PM takvimine).

---

## 2. Taslağın bizi ilgilendiren maddeleri (özet)

Kaynak: [taslak metni](https://www.sesob.org.tr/assets/file/genelgeler/1753.pdf). Alıntılar kısa tutuldu; geri kalanı özettir.

| Madde | Özet | Bize etkisi |
|---|---|---|
| md. 4/1-b "ekspertiz hizmeti" | Teknik ekipman, cihaz ve yöntemlerle taşıtın durumuna ilişkin ölçüm, kontrol, test, inceleme, değerlendirme sonucu **tespit ve raporlama** faaliyeti | OBD adaptörü + uygulama = "cihaz ve yöntem"; sürüş testleri = "test"; puanlı rapor = "raporlama". **Tanım geniş; bizi kapsayabilir.** |
| md. 4/1-d "ekspertiz raporu" | Ekspertiz işletmelerinin hizmet sonucunda düzenlediği, ölçüm sonuçları ile arıza/hasar/kusurları içeren belge | "Rapor", "arıza tespiti", "puan" kelimeleri bu tanıma yaklaştırır |
| **md. 5/1** | "Yetki belgesi olmadan ekspertiz hizmeti verilemez veya ekspertiz raporu düzenlenemez." | Yetki belgemiz yok ve alamayız (TSE Hizmet Yeterlilik, teknik sorumlu, mesleki sorumluluk sigortası, işyeri şartları) |
| **md. 5/2** | Ölçüm/inceleme hizmeti sunanlar, "aksi Bakanlıkça tespit edilmedikçe" ekspertiz hizmeti vermiş **sayılır** | **En kritik madde.** İspat yükü fiilen bize döner: "ekspertiz değil" demek yetmeyebilir, ürünün kendisi de öyle görünmemeli |
| md. 11/2 | Ekspertiz işletmelerine yazılım/donanım/API sunanlar Bakanlıktan **entegratörlük yetkisi** alır | Şu an ekspertiz işletmelerine yazılım sunmuyoruz; ileride B2B (ekspertiz firmasına uygulama satışı) düşünülürse kapsam içi |
| md. 12 | Raporlar Taşıt Ekspertiz Bilgi Sistemi'nde düzenlenir; karekodsuz/sisteme kaydedilmemiş rapor geçersiz | Bizim çıktımız "rapor" adıyla dolaşırsa yanıltıcı görünebilir; resmi rapor izlenimi (karekod, mühür, rapor no) vermemeliyiz |
| md. 17 | 6585 sayılı Kanun md. 18'deki idari para cezaları; yetkisiz her hizmet/rapor için **ayrı ayrı** ceza | Her kullanıcı raporu ayrı ihlal sayılırsa risk büyür; özellikle ücretli rapor (K4) bu riski artırır |
| md. 18 / geçici md. 1 | Yürürlük 1/1/2027; mevcutlara 1/6/2027'ye kadar yetki belgesi süresi | Ücretli raporu 1/1/2027 öncesi başlatmak geçiş süresinden yararlanma anlamına gelmez (biz "ekspertiz işletmesi" değiliz) |

---

## 3. Uygulamamıza etkisi

- **Biz ne yapıyoruz:** OBD-II üzerinden motor beyninin sunduğu verileri okuyor, kısa sürüşteki değerleri kendi kurallarımızla karşılaştırıyor, bölüm puanları ve genel skor üretiyoruz; PDF/HTML/CSV dışa aktarıyoruz. Ücretli kısım **araç başına**: tüketilebilir ürün `arac_raporu`, 249,99 TL; bir ödeme = bir araç (VIN, okunamazsa araç parmak izi + plaka), aynı araçta sonraki testler ek ücretsiz (varsayım, ürün sahibi onaylayacak), hesap başına en çok 50 araç (karar 12.12.2026).
- **Neden riskli:** md. 4 tanımı "cihaz ve yöntemle ölçüm/test + değerlendirme + raporlama"yı kapsıyor; md. 5/2 karinesi aksini ispatı bize bırakıyor. Eski ad/ekran dili ("Ekspertiz" sekmesi, "ekspertiz raporu", "CepEkspertiz" ad adayı) bu karineyi güçlendirirdi.
- **Lehimize olanlar:**
  - Hizmeti bir **işletmede, araç başında, teknik personelle** vermiyoruz; kullanıcı kendi aracında kendi cihazıyla veriyi kendisi okuyor (kendi kendine kullanım aracı / yazılım).
  - Kaporta, boya, şasi, hasar, mekanik aşınma, tramer — taslağın ekspertiz raporunun çekirdeği olan fiziki/mekanik inceleme — **yapılmıyor ve yapılamaz**.
  - Rapor üçüncü kişiye "satılan bir aracın durumu belgesi" olarak düzenlenmiyor; kullanıcının kendi bilgisi için.
  - Taslağın gerekçesi ekspertiz **işletmelerini** düzenlemek (TSE, teknik sorumlu, sigorta, Bilgi Sistemi). Bir tüketici OBD uygulaması açıkça hedeflenmiyor — ama md. 5/2 karinesi nedeniyle bu belirsiz.
- **En riskli senaryo:** ücretli "rapor" + ikinci el alım-satımda alıcıya/satıcıya gösterilen belge gibi kullanılması + "ekspertiz" dili. → Bakanlık "ekspertiz hizmeti vermiş sayılır" diyebilir; her rapor için ayrı idari para cezası.

---

## 4. Risk azaltma önlemleri

| # | Önlem | Durum |
|---|---|---|
| 1 | **İsim:** üründe, mağaza adında, alan adında "ekspertiz/eksper" yok. "CepEkspertiz" **kullanılmasın** | ✅ ürün adı **Karakutu** (12.12.2026); site, hukuk ve mağaza metinleri güncellendi · 👤 TÜRKPATENT araması |
| 2 | **Terimler:** sekme "Ön Kontrol", rapor "Araç Veri Değerlendirmesi", skor "Veri değerlendirme skoru" | ✅ site, mağaza, test belgeleri · ⬜ `web/index.html` (uygulama-gelistirici / PM) |
| 3 | **Uyarılar:** her site sayfası altbilgisi + tanıtım sayfasında rapordan bahsedilen her yer: "Ekspertiz raporu değildir · OBD verilerinden bilgilendirme amaçlı değerlendirme · Sorumluluk kabul edilmez." | ✅ site · ⬜ uygulama içi rapor ekranı, PDF/HTML/CSV başlık ve altbilgisi |
| 4 | **Koşullar:** en üstte "Önemli: sorumluluk reddi" kutusu; md. 3 "Ekspertiz raporu değildir"; md. 8 sorumluluk (TBK 115 sınırı açıkça); md. 9 cayma/iade | ✅ `web/site/kosullar.html` |
| 5 | **"Değerlendirme" dili:** "tespit", "teşhis kesin", "hasarsız", "km doğru", "onaylı", "sertifikalı", "garantili" gibi ifadeler yok; sonuçlar "veriye göre … görünüyor / izlenmeli" biçiminde | ⬜ `web/index.html` metin taraması |
| 6 | **Rapor içeriği sınırları:** kaporta/boya/şasi/hasar/tramer/km doğruluğu hakkında hiçbir alan ya da skor yok; "Değerlendirilmeyenler" bölümü raporda açıkça listelenir | ⬜ `web/index.html` |
| 7 | **Resmi rapor görünümü yok:** rapor no, karekod, mühür, imza alanı, "ekspertiz firması" logosu yok; dosya adı `Arac-Veri-Degerlendirmesi_…` (ör. `Ekspertiz_…` değil) | ⬜ `web/index.html` |
| 8 | **Yönlendirme:** rapor sonunda "Alım-satım kararından önce bu değerlendirmeyi **yetkili bir ekspertiz firmasına** ve servise gösterin." | ✅ site/koşullar · ⬜ uygulama |
| 9 | **Ücretli rapor (K4):** yönetmelik yayımlanıp avukat görüşü gelene kadar fiyatlandırmada "rapor" yerine "değerlendirme / detaylı veri analizi" adı; ilk ücretli sürümü 1/1/2027 sonrasına bırakma seçeneği | 👤 K4 kararı |
| 10 | **Paylaşım:** paylaşılan dosyada uyarı her sayfada (PDF altbilgisi) — üçüncü kişinin "ekspertiz raporu" sanmasını önler | ⬜ `web/index.html` |
| 11 | **Mağaza:** kısa/uzun açıklama ve ekran görüntülerinde ekspertiz iddiası yok; uzun açıklamada "ekspertiz raporu değildir" | ✅ `docs/magaza/magaza-metinleri.md` · ⬜ görseller yeniden üretilecek |
| 12 | **Takip:** RG'de yayım ve nihai md. 4/5 metni çıkınca bu belge güncellenir | 👤 aylık |
| 13 | **Ticari kullanım yasağı:** galeriler/işletmeler uygulamayı veya değerlendirmeyi üçüncü kişilere ücretli hizmet olarak sunamaz, "ekspertiz/araç kontrol raporu" adıyla veremez; aykırılıkta hak iadesiz sona erdirilebilir | ✅ `web/site/kosullar.html#ticari` (md. 9A), mağaza uzun açıklaması |
| 14 | **Araç başına model:** satış "bir aracın değerlendirmesi" olarak yapılıyor → md. 4/1-b "raporlama" tanımına "rapor başına ödeme"den daha uzak değil. 50 araç sınırı tek kişide galeri kullanımını sınırlar ama engellemez. Önlem: ürün adı/açıklaması "Araç Veri Değerlendirmesi", "rapor" yok; 10+ araç alan hesaplara uygulama içinde "kişisel kullanım" hatırlatması (öneri) | ✅ metinler · ⬜ uygulama içi hatırlatma (PM kararı) |
| 15 | **KVKK — VIN/plaka:** plaka kişisel veri kabul ediliyor; VIN araç sahibine bağlanabildiği ölçüde kişisel veri sayılabilir. Şu an cihazda. Üyelik onaylandı (Google ile giriş + Firebase, AB/ABD) → yurt dışı aktarım (KVKK md. 9: yeterlilik kararı yoksa standart sözleşme + 5 iş günü içinde Kurum'a bildirim), veri güvenliği formu güncellenmeli | ✅ `web/site/gizlilik.html` md. 2 + md. 13 (taslak) · 👤 standart sözleşme/Firebase bölgesi |

### Paywall onay metni (cayma hakkı)

- Dayanak: Mesafeli Sözleşmeler Yönetmeliği md. 15/1-ğ — elektronik ortamda anında ifa edilen hizmetler ve tüketiciye anında teslim edilen gayrimaddi mallarda cayma hakkı kullanılamaz ([Lexpera, yürürlükteki metin](https://www.lexpera.com.tr/mevzuat/yonetmelikler/mesafeli-sozlesmeler-yonetmeligi); RG 27.11.2014/29188).
- TR metninde AB'deki gibi "açık onay" şartı bentte açıkça yazmıyor; yine de ön bilgilendirmede cayma hakkının olmadığının bildirilmesi gerekir (md. 5/1-h: hangi koşullarda cayma hakkının kaybedildiği bilgisi). Uyuşmazlıkta ispat için **işaretlenmesi zorunlu kutucuk** öneriyoruz:
  > ☐ Raporun hemen oluşturulmasını onaylıyorum; cayma hakkımın sona ereceğini kabul ediyorum.
- Not: metinde "Rapor" kelimesi ürün sahibinin istediği şekliyle bırakıldı; terim birliği için "Değerlendirmenin hemen oluşturulmasını…" seçeneği avukata soruldu (soru 9).
- Kutucuk işaretlenmeden "Satın al" etkin olmaz; onay zamanı + metin sürümü cihazda saklanır.
- İade: Google Play kuralları; Google'a göre satın almadan 48 saat sonra geliştiriciye başvurulur ([Google Play yardım](https://support.google.com/googleplay/answer/15574897)). Rapor teknik hatayla oluşmazsa ayıplı ifa — iade edilir.

### Sorumluluk reddinin sınırı

- TBK md. 115/1: borçlunun ağır kusurundan sorumlu olmayacağına ilişkin önceden yapılan anlaşma kesin hükümsüz. 115/3: izinle yürütülen uzmanlık gerektiren hizmetlerde hafif kusurdan sorumsuzluk da hükümsüz ([TBK 115 metni](https://av-saimincekas.com/kanun/turk-borclar-kanunu/madde-115-tbk/)).
- Bu yüzden metinlerde "hiçbir sorumluluk kabul edilmez" ifadesi **"kanunun izin verdiği ölçüde"** ile birlikte kullanıldı; kast/ağır ihmal ve 6502 sayılı Kanun hakları saklı tutuldu.
- Dikkat: Ekspertiz ileride "izinle yürütülen uzmanlık hizmeti" sayılırsa ve biz kapsamda görülürsek 115/3 hafif kusur sorumsuzluğunu da geçersiz kılabilir → "ekspertiz değiliz" çizgisini korumak sorumluluk reddi açısından da önemli.

---

## 5. Avukata sorulacak sorular

1. Taslak md. 4/1-b tanımı ve md. 5/2 karinesi, kullanıcının **kendi aracında kendi telefonu ve adaptörüyle** çalıştırdığı, yalnızca OBD verisi okuyan bir mobil uygulamayı kapsar mı? Kapsıyorsa "aksini ispat" için Bakanlığa hangi belgeler sunulmalı?
2. Ücretsiz sunulan değerlendirme ile **ücretli tek seferlik** değerlendirme (Google Play üzerinden) arasında, "ekspertiz hizmeti" sayılma bakımından fark var mı? Ücretli satışı yönetmelik yayımlanana kadar ertelemeli miyiz?
3. "Araç Veri Değerlendirmesi" ve "Veri değerlendirme skoru" adları, "rapor" ve "puan" kelimelerine göre riski yeterince azaltıyor mu? PDF çıktısının adı ve başlığı için öneriniz?
4. Ürün adında "Ön Kontrol" kalabilir mi? "CepEkspertiz" gibi ekspertiz içeren bir ad, yalnızca marka olarak (hizmet vermeden) kullanılabilir mi, yoksa md. 5 ve haksız rekabet (TTK md. 55) açısından kesin olarak kaçınmalı mıyız?
5. Taslak md. 17 ve 6585 sayılı Kanun md. 18 kapsamında idari para cezası **yazılım geliştiricisine** (gerçek kişi, Türkiye'de) uygulanabilir mi? Her kullanıcı değerlendirmesi ayrı ihlal sayılır mı?
6. "Sorumluluk kabul edilmez" altbilgisi ve koşullardaki "kanunun izin verdiği ölçüde hiçbir sorumluluk kabul etmez" ifadesi, TBK 115 ve 6502 sayılı Kanun md. 5 (haksız şart) karşısında geçerli mi? Hafif kusur için geçerli olacak bir ifade önerir misiniz?
7. Değerlendirme alım-satımda karşı tarafa (alıcıya) gösterilir ve alıcı zarar görürse, sözleşme ilişkimiz olmayan **üçüncü kişiye** karşı sorumluluğumuz (haksız fiil, TBK 49) doğar mı? Rapora eklenecek "yalnızca kullanıcının kendi bilgisi içindir, üçüncü kişilere karşı sorumluluk kabul edilmez" ifadesi işe yarar mı?
8. Kilometre bilgisi gösterilirken (OBD'den okunabildiği kadar) "kilometre düşürme tespiti garanti edilmez" uyarısı yeterli mi, yoksa km alanını tamamen kaldırmalı mıyız?
9. Paywall onay metni ("Raporun hemen oluşturulmasını onaylıyorum; cayma hakkımın sona ereceğini kabul ediyorum.") MSY md. 15/1-ğ için yeterli mi? "Rapor" yerine "Değerlendirme" yazmamız ve ön bilgilendirme formu (md. 5) için Google Play üzerinden satışta ayrıca ne gerekir?
10. Uygulama araca okuma dışı tek komut olarak kullanıcı onayıyla **arıza kodu silme** gönderiyor. Satıcının bu özelliği arızayı gizlemek için kullanması hâlinde bize yönelebilecek sorumluluk (yardım etme, TBK 61 / TCK) için koşullardaki uyarı yeterli mi, yoksa özelliği kaldırmalı ya da sınırlamalı mıyız?

11. Kullanım koşullarındaki **ticari kullanım yasağı** (md. 9A) ve hesap başına 50 araç sınırı, bir galerinin uygulamayı müşterilerine "kontrol" olarak sunması hâlinde bizi md. 5/2 karinesine karşı korur mu? Yasağın ihlalini fark edersek ne yapmalıyız (hesabı kapatma, Bakanlığa bildirim)?
12. VIN ve plakanın (yalnızca cihazda, sunucusuz) işlenmesi için aydınlatma metni yeterli mi? İleride Google ile giriş + bulut kayıt ("Araçlarım") gelince VIN/plaka için açık rıza gerekir mi, yoksa sözleşmenin ifası (md. 5/2-c) yeterli mi? Başkasına ait aracın (satın alınacak araç) VIN/plakası için durum ne?

**Öncelik:** 1, 2, 5, 11.
