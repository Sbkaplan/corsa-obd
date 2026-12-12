# Play Console: uygulama içi satın alma kurulumu (P1)

Uygulamadaki satın alma köprüsü hazır (`docs/ANDROID-KOPRU.md` → "Faturalandırma (P1)"). Satış başlaması için aşağıdakileri **hesap sahibi** Play Console'da yapmalı. Kaynaklar Aralık 2026'da kontrol edildi.

## Kısa cevap: bireysel hesapla satış olur mu, Türkiye destekleniyor mu?

- **Evet, bireysel (kişisel) hesapla da satış yapılabilir.** Google: kişisel ve kuruluş hesapları aynı işlevlere sahiptir ve ikisi de ödeme profiliyle Google Play'de para kazanabilir. — [Geliştirici hesabı türü seçme](https://support.google.com/googleplay/android-developer/answer/13634885)
- Para kazanmak için ayrıca bir **satıcı (merchant) hesabı** açılır; ödeme almak için ödeme profili gerekir (kimlik doğrulamada kullanılan profil ya da ayrı bir profil). — [Play Console hesabı için gerekli bilgiler](https://support.google.com/googleplay/android-developer/answer/13628312)
- **Türkiye destekleniyor:** desteklenen konumlar tablosunda Türkiye hem geliştirici hem satıcı kaydı için ✔, varsayılan para birimi **TRY**. — [Geliştirici ve satıcı kaydı için desteklenen konumlar](https://support.google.com/googleplay/android-developer/answer/9306917)
- **KDV:** Türkiye'deki alıcılar için KDV'yi Google belirler, tahsil eder ve öder (Google "merchant of record"); Türkiye vergi dahil fiyatlandırma listesinde. — [Vergi oranları ve KDV](https://support.google.com/googleplay/android-developer/answer/138000)
- ⚠️ Gelir vergisi (şahıs olarak yurt dışından gelen döviz/TL gelir, esnaf muafiyeti vb.) Türkiye mevzuatına tabidir: **mali müşavire danışın**. Google vergi danışmanlığı yapmaz.

## 1. Ödeme profili ve satıcı hesabı

1. Play Console → **Ayarlar → Para kazanma → Ödeme profili** (eski menüde: *Raporları indir → Finansal → Satıcı hesabı oluştur*).
2. **Ödeme profili oluştur** (zaten kimlik doğrulama profili varsa onu seçebilirsiniz):
   - Ülke: **Türkiye** (sonradan **değiştirilemez**).
   - Hesap türü: Bireysel.
   - Yasal ad ve **fiziksel adres** (posta kutusu kabul edilmez).
   - Herkese açık işletme bilgileri: web sitesi, ürün kategorisi, müşteri destek e-postası.
   - **Kart ekstresi adı** (alıcının banka ekstresinde görünür; ör. `CORSA OBD`) — tanınır ad itirazları (chargeback) azaltır.
3. **Gönder.** Profil Play Console'a otomatik bağlanır. **Dikkat:** Play Console ile ödeme profili **yalnızca bir kez** bağlanır, sonradan ayrılamaz/değiştirilemez.
   - [Ödeme profili oluşturma](https://support.google.com/googleplay/android-developer/answer/7161426) · [Geliştirici hesabını ödeme profiline bağlama](https://support.google.com/googleplay/android-developer/answer/3092739) · [Profil oluştururken sorun giderme](https://support.google.com/googleplay/android-developer/answer/7160669)

## 2. Banka hesabı (ödemeleri almak için)

1. [payments.google.com](https://payments.google.com) → Ayarlar → **Ödeme yöntemi ekle → Banka hesabı**.
2. **Banka hesabı, ödeme profilindeki ülkede (Türkiye) olmalı** ve hesap sahibi adı profildeki yasal adla eşleşmeli (TL hesap + IBAN).
3. Google küçük bir **doğrulama tutarı** yatırır; birkaç gün içinde hesap ekstresindeki tutarı payments.google.com'a girin.
4. Ödemeler aylık yapılır; eşik altı bakiye sonraki aya devreder.

## 3. Vergi bilgileri

1. payments.google.com → Ayarlar → **Vergi bilgileri**: T.C. kimlik no / vergi no, vergi dairesi, vergi durumu — Payments Center ne isterse (diğer Google ürünlerinde Türkiye için vergi no + vergi dairesi isteniyor; Play için ekranda görünen alanları doldurun).
2. **ABD vergi formu** (Payments Center sorarsa): ABD'de faaliyet yoksa **W-8BEN** (bireysel). Türkiye–ABD vergi anlaşması için "Turkey" seçilir. — [Vergi bilgisi raporlama ve stopaj](https://support.google.com/product-documentation/answer/13401799)
3. Satış vergisi oranlarını görmek: Ödeme profili → **Satış vergisini yönet**. Türkiye KDV'sini Google uygular; elle bir şey girmenize gerek yok.

## 4. Hizmet ücreti (bilgi)

- Google Play satış başına hizmet ücreti keser; yaygın düzen **yılın ilk 1 milyon USD gelirinde %15** (bunun için Play Console → *İlişkili geliştirici hesapları* sayfasından **%15 hizmet ücreti kademesine kaydolun**; kaydolmazsanız %30). — [%15 hizmet ücreti kademesi](https://support.google.com/googleplay/android-developer/answer/10632485) · [Hizmet ücretleri](https://support.google.com/googleplay/android-developer/answer/112622)
- ⚠️ **Türkiye'de ücret yapısı değişiyor:** Google 20 Kasım 2026'da Türkiye için yeni (daha düşük) hizmet ücretlerinin ve alternatif ödeme seçeneklerinin **31 Aralık 2026'ya kadar** uygulanacağını, Google Play Faturalandırma kullanılırsa ayrıca **%5 faturalandırma ücreti** ekleneceğini duyurdu. Satışa başlamadan önce güncel oranlara bakın. — [Google Türkiye blogu](https://blog.google/intl/tr-tr/sirket-haberleri/google-play-is-modeli-ile-ilgili-guncellemeler/) · [Hizmet ücreti değişiklikleri](https://support.google.com/googleplay/android-developer/answer/16954621?hl=tr)

## 5. Uygulamayı yükle (ürün sayfası ancak bundan sonra açılır)

1. v2 CI'nın ürettiği **imzalı AAB**'yi (BILLING izni kütüphaneyle gelir) **Test etme → Dahili test** kanalına yükleyin ve sürümü yayınlayın (G2: yükleme anahtarı gerekli).
2. Play Console ürün oluşturmayı ancak BILLING izinli bir sürüm yüklendikten sonra açar.

## 6. Ürünleri oluştur

Play Console → uygulama → **Google Play ile para kazanma → Ürünler → Tek seferlik ürünler** → **Ürün oluştur**. (Google "uygulama içi ürün" adını "tek seferlik ürün" olarak değiştirdi; her ürünün en az bir **satın alma seçeneği** olur.) — [Tek seferlik ürünler](https://support.google.com/googleplay/android-developer/answer/16430488) · [Uygulama içi ürün oluşturma](https://support.google.com/googleplay/android-developer/answer/1153481)

| Alan | `on_kontrol_raporu` (tüketilebilir) | `premium_omur_boyu` (kalıcı) |
|---|---|---|
| Ürün kimliği | `on_kontrol_raporu` | `premium_omur_boyu` |
| Ad | Araç Veri Değerlendirmesi | Premium (ömür boyu) |
| Açıklama | Tek seferlik Araç Veri Değerlendirmesi (PDF) — OBD verilerinden bilgilendirme amaçlı; ekspertiz raporu değildir | Tüm premium özellikler, tek ödeme |
| Satın alma seçeneği | Satın al (Buy) | Satın al (Buy) |
| Fiyat | Türkiye: ör. **₺49,99** (TRY, KDV dahil) | Türkiye: ör. **₺249,99** |
| Diğer ülkeler | "Fiyatları dönüştür" ile otomatik ya da satışı yalnızca Türkiye'ye aç | aynı |

Notlar:
- **Ürün kimliği sonradan değiştirilemez ve silinse bile yeniden kullanılamaz.** Küçük harf, rakam, `_` ve `.`; `android.test` ile başlayamaz. Kodda sabit değil: JS'e verdiğiniz kimlikle **birebir** aynı olmalı.
- Play'de "tüketilebilir/kalıcı" seçimi yoktur: ikisi de tek seferlik üründür; farkı uygulama yapar (rapor tüketilir, premium onaylanıp kalır).
- Fiyat KDV dahil girilir (Türkiye vergi dahil fiyatlandırmayı destekler). Kesin fiyatlar **K-kararı** (ürün sahibi) — tablo yalnızca örnek.
- Ürün kimliği `on_kontrol_raporu` kalabilir (kullanıcıya görünmez, değiştirilemez); kullanıcıya görünen **Ad/Açıklama**'da “ekspertiz” geçmemeli (L2).
- **Cayma hakkı onayı (L2):** satın alma düğmesinden önce paywall'da işaretlenmesi zorunlu kutucuk: “Raporun hemen oluşturulmasını onaylıyorum; cayma hakkımın sona ereceğini kabul ediyorum.” (Mesafeli Sözleşmeler Yönetmeliği md. 15/1-ğ; ayrıntı `web/site/kosullar.html#odeme`, `docs/hukuk/ekspertiz-yonetmeligi-analizi.md`). Onay zamanı ve metin sürümü cihazda saklanmalı.
- Ürünü **Etkinleştir**: etkin olmayan ürün uygulamada görünmez (`billing-products` boş gelir).
- Uygulamanın mağazadaki açıklamasına ve "Uygulama içi satın alma içerir" bildirimine dikkat; Veri güvenliği formunda **Satın alma geçmişi** kategorisi (Google toplar, uygulama toplamaz) gözden geçirilmeli → `docs/magaza/google-play-veri-guvenligi.md` (magaza-hukuk).

## 7. Lisans test kullanıcıları (para ödemeden deneme)

1. Play Console (uygulama dışı, hesap düzeyi) → **Ayarlar → Lisans testi**.
2. E-posta listesi oluşturun (en çok 2.000 adres) ya da Google Grubu seçin; test edecek **Gmail hesaplarını** ekleyin → **Değişiklikleri kaydet**. — [Lisans testiyle uygulama içi faturalandırmayı test etme](https://support.google.com/googleplay/android-developer/answer/6062777)
3. Aynı hesapları **Dahili test** kanalının test kullanıcı listesine ekleyip katılım bağlantısını telefonda açın; uygulamayı **Play'den** yükleyin.
4. Satın alma penceresinde test kartları çıkar: *Her zaman onaylanan*, *Her zaman reddedilen*, *Yavaş test kartı* (birkaç dakika sonra onay/ret → "ödeme bekliyor" durumu denenir). Para çekilmez. — [Faturalandırma entegrasyonunu test etme](https://developer.android.com/google/play/billing/billing_testing)
5. Geliştirici hesabı sahibinin kendi Google hesabı kendi ürününü satın alamaz: **farklı bir hesapla** test edin.
6. Test sonrası kalıcı ürünü sıfırlamak: Play Console → **Sipariş yönetimi** → siparişi iade et.

## Kontrol listesi

- [ ] Ödeme profili (Türkiye, bireysel) + satıcı hesabı
- [ ] Banka hesabı (TL, aynı ad) eklendi ve doğrulandı
- [ ] Vergi bilgileri (+ gerekirse W-8BEN); mali müşavire danışıldı
- [ ] %15 hizmet ücreti kademesine kayıt; Türkiye'deki yeni ücretler kontrol edildi
- [ ] İmzalı AAB dahili teste yüklendi
- [ ] `on_kontrol_raporu`, `premium_omur_boyu` oluşturuldu, fiyatlar girildi, **etkin**
- [ ] Lisans test kullanıcıları + dahili test kullanıcıları eklendi; Play'den yükleyip onaylanan/reddedilen/yavaş kartla denendi
- [ ] Kimlikler/fiyatlar uygulama-gelistirici'ye bildirildi (JS'e)
