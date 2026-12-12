# Geri bildirim formu (Google Forms)

**Amaç:** Testçilerden araç/adaptör uyumluluğu ve hata bilgisini tek formda toplamak; cevaplar üretim erişimi başvurusundaki (bkz. `docs/magaza/uretim-erisimi-cevaplari.md`) araç, adaptör ve geri bildirim maddelerine kaynak olur.

Kurulum notları:
- Forms › Ayarlar: **"E-posta adreslerini topla" kapalı**, "Yanıtları 1 ile sınırla" kapalı (testçi birden çok kez bildirebilsin).
- Formun başına şu cümleyi koyun: *"Kişisel bilgi (ad, telefon, plaka, şasi no) yazmayın. Cevaplar yalnızca uygulamayı geliştirmek için kullanılır."*
- Bağlantıyı `[GERI_BILDIRIM_FORMU]` yer tutucularının yerine koyun.
- Toplam 12 soru; zorunlu olanlar (*) ile işaretli.

---

| # | Soru | Tür | Seçenekler / not |
|---|---|---|---|
| 1 | Testçi takma adınız * | Kısa yanıt | Takip tablosuyla eşleştirmek için; gerçek ad gerekmez (ör. "Ahmet-Clio") |
| 2 | Aracınız: marka, model, yıl * | Kısa yanıt | ör. "Renault Clio 2016" |
| 3 | Motor ve yakıt türü | Kısa yanıt | ör. "1.5 dCi dizel", "1.4 benzin + LPG" |
| 4 | Adaptör bağlantı türü * | Çoktan seçmeli | Klasik Bluetooth · Wi-Fi · USB kablo · Bilmiyorum |
| 5 | "Adaptör testi" raporu | Paragraf | Ayarlar › Adaptör testi › Testi çalıştır › **Rapor kopyala** ile kopyaladığınız metni buraya yapıştırın |
| 6 | Telefon modeli ve Android sürümü * | Kısa yanıt | ör. "Samsung A54, Android 14" (Ayarlar › Telefon hakkında) |
| 7 | Adaptöre bağlanabildiniz mi? * | Çoktan seçmeli | Evet, sorunsuz · Evet ama bağlantı koptu · Hayır, hiç bağlanamadım |
| 8 | Hangi sayfalar sorunsuz çalıştı? | Onay kutuları | Sürüş · Kadranlar · Arızalar · Ekspertiz (ön kontrol) · Yakıt · Kayıt · Adaptör testi |
| 9 | Hata, çökme veya yanlış görünen değer oldu mu? Ne yaptınız, ne oldu? | Paragraf | "Yok" yazabilirsiniz. Ekran görüntüsünü WhatsApp'tan gönderin |
| 10 | Genel memnuniyetiniz * | Doğrusal ölçek 1–5 | 1 = hiç memnun değilim · 5 = çok memnunum |
| 11 | En çok istediğiniz özellik veya değişiklik | Paragraf | |
| 12 | Bu formu kaçıncı gün dolduruyorsunuz? | Çoktan seçmeli | 1–7. gün · 8–14. gün · Test bitti |

---

## Cevapları kullanma

- Forms › Yanıtlar › **E-Tablolar'a bağla**; her satırı `docs/test/test-takip.md` tablosundaki testçiyle (soru 1) eşleştirin.
- Soru 2–5 ve 7: test edilen **araç ve adaptör sayısı** buradan sayılır.
- Soru 9 ve 11: başvurudaki "aldığınız geri bildirim" ve "yaptığınız değişiklik" maddelerinin kaynağı.
