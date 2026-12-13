# Testçi rehberi (kapalı test) — Karakutu

**Amaç:** Testçinin uygulamayı 14 gün boyunca doğru ve güvenli şekilde denemesi için tek sayfalık rehber. Sitedeki karşılığı: `web/site/test.html`.

> Yer tutucular: `[KAPALI_TEST_BAGLANTISI]` (Play Console › Kapalı test › "Testçiler" sekmesindeki katılım bağlantısı), `[GERI_BILDIRIM_FORMU]` (Google Forms bağlantısı), `[WHATSAPP_GRUBU]`, `destek@ornek.com`. Yayından önce değiştirin.

---

## 1. Nasıl katılırım? (5 dakika)

1. Gmail adresinizi (Play Store'da kullandığınız hesap) geliştiriciye gönderin.
2. Geliştirici sizi listeye ekledikten sonra şu bağlantıyı **telefonda** açın: `[KAPALI_TEST_BAGLANTISI]`
3. Sayfada **"Test kullanıcısı ol"** düğmesine basın.
4. Aynı sayfadaki "Google Play'den indir" bağlantısıyla uygulamayı yükleyin.
5. Uygulama görünmüyorsa: birkaç saat bekleyin, Play Store'da doğru Gmail hesabıyla oturum açtığınızı kontrol edin.

## 2. 14 gün neden önemli?

- Google, uygulamanın herkese açılması için **en az 12 kişinin 14 gün kesintisiz** testte kalmasını şart koşuyor.
- **Uygulamayı silmeyin ve testten çıkmayın.** Biri çıkarsa sayı 12'nin altına düşebilir ve 14 gün baştan başlar.
- **Haftada en az 2–3 kez açın.** Google, başvuruda testçilerin uygulamayı gerçekten kullanıp kullanmadığını soruyor; kullanılmayan test reddedilebilir.
- Uygulamanın güncellemesi gelirse yükleyin.

## 3. Hangi adaptör gerekiyor?

- **ELM327 OBD-II adaptör** (direksiyon altındaki 16 pimli sokete takılır).
- Android uygulaması üç bağlantı türünü destekler: **klasik Bluetooth**, **Wi-Fi**, **USB kablo** (USB-OTG dönüştürücüyle).
- Hangisinin telefonunuza uyduğunu görmek için: [Adaptör rehberi](../../web/site/adaptor.html) (sitede `adaptor.html`).
- Adaptörünüz yoksa geliştiriciye yazın; ödünç verilebilir.

## 4. Güvenlik (lütfen okuyun)

- Testleri **yalnızca güvenli ve yasal koşullarda** yapın; trafik kurallarına uyun.
- **Sürüş sırasında telefona bakmayın, dokunmayın.** Telefonu tutucuya takın veya cebinizde bırakın.
- **Ön Kontrol testleri** için telefonu **yolcu koltuğundaki biri** tutsun ve ekranı o izlesin.
- Hızlanma/frenleme ölçümünü yalnızca boş, güvenli bir yolda yapın. Ölçüm için hız sınırını aşmayın.
- Kabloyu pedallara ve direksiyona dolanmayacak şekilde yerleştirin.

## 5. Haftalık görevler

**Hafta 1 (Gün 1–7)**
- [ ] Adaptöre bağlanın (Bağlan düğmesi; Bluetooth / Wi-Fi / USB seçin).
- [ ] **Ayarlar › Adaptör testi › Testi çalıştır** — sonra **Rapor kopyala** ile sonucu kopyalayın (forma yapıştıracaksınız).
- [ ] **Arızalar** sayfasında arıza kodlarını okuyun. (Kodu silmek zorunda değilsiniz.)
- [ ] **Kayıt** sayfasında **30 sn** veri kaydı alın (araç çalışırken, park halinde olabilir).

**Hafta 2 (Gün 8–14)**
- [ ] **Ön Kontrol** sekmesinde bir Araç Veri Değerlendirmesini baştan sona tamamlayın (telefonu yolcu tutsun).
- [ ] **Yakıt** sayfasına en az 2 km'lik bir sürüşten sonra bakın.
- [ ] Uygulamayı daha önce kullanmadığınız bir **yol tipinde** açın (şehir içi / otoyol / trafik).

## 6. Sorun bildirme

- **Kısa yol:** `[GERI_BILDIRIM_FORMU]` formunu doldurun (2–3 dakika). En az bir kez, tercihen ikinci hafta sonunda.
- **Acil sorun / çökme:** `[WHATSAPP_GRUBU]` veya `destek@ornek.com` adresine yazın.
- Bildirimde şunlar olsun:
  - Ne yaptınız, ne bekliyordunuz, ne oldu?
  - Araç (marka, model, yıl, motor) ve adaptör türü
  - Telefon modeli ve Android sürümü
  - Varsa ekran görüntüsü ve **Adaptör testi** raporu
- Play Store'daki uygulama sayfasından **"Geliştiriciye özel geri bildirim"** de gönderebilirsiniz.

Teşekkürler! Katkınız uygulamanın farklı araçlarda çalışmasını sağlıyor.
