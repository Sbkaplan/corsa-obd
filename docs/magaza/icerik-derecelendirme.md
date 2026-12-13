# İçerik derecelendirme (IARC) anketi — önerilen cevaplar

> **Bu metin bir taslaktır; yayından önce bir hukukçu tarafından gözden geçirilmelidir.**

Yer: Play Console › Uygulama içeriği › İçerik derecelendirmeleri › Anketi başlat.
Kaynak: [Content ratings for apps & games](https://support.google.com/googleplay/android-developer/answer/9898843) · [IARC](https://www.globalratings.com/).
Anketin soru sırası ve ifadeleri Play Console'da zaman zaman değişir; aşağıdaki cevaplar konu başlıklarına göre verilmiştir.

## 1. Başlangıç

| Alan | Cevap |
|---|---|
| İletişim e-postası | `[E-POSTA]` (IARC sertifikası buraya gelir) |
| Kategori | **Tüm Diğer Uygulama Türleri** (All Other App Types) — “Oyun”, “Sosyal/İletişim”, “Referans/Haber/Eğitim” değil. Uygulama bir araç/yardımcı program (utility). |

## 2. Sorular (hepsi “Hayır”, gerekçeli)

| Konu | Cevap | Gerekçe |
|---|---|---|
| Şiddet (gerçekçi/fantastik, kan) | Hayır | Araç teşhis uygulaması |
| Korku içeriği | Hayır | |
| Cinsellik, çıplaklık | Hayır | |
| Küfür / kaba dil | Hayır | Arayüz metinleri sade |
| Uyuşturucu, alkol, tütün | Hayır | |
| Kumar (gerçek para / simüle) | Hayır | |
| Ayrımcılık / nefret | Hayır | |
| **Kullanıcı etkileşimi / kullanıcılar arası iletişim** (sohbet, mesaj) | **Hayır** | Hesap, sohbet, sunucu yok |
| **Kullanıcı tarafından oluşturulan içerik başkalarıyla paylaşılıyor mu?** | **Hayır** | Raporlar yalnızca kullanıcının kendi paylaş menüsüyle gönderilir; uygulama içinde başkalarına gösterilen içerik yok |
| **Kullanıcının konumunu başkalarıyla paylaşır mı?** | **Hayır** | Konum hiç işlenmiyor |
| **Dijital ürün satın alma** | Şu an **Hayır**; ücretli Araç Veri Değerlendirmesi (K4) eklenince **Evet** → anketi yeniden doldurun | Karar 12.12.2026: `arac_raporu`, araç başına 149,99 TL (tüketilebilir). Satış henüz yok; uygulamadaki eski “200 TL yakında” notu (`web/index.html`) uygulama-gelistirici tarafından güncellenecek |
| Rastgele ödüller / ganimet kutusu | Hayır | |
| Uygulama bir web tarayıcısı / arama motoru mu? | Hayır | WebView yalnızca uygulamanın kendi arayüzünü (`file:///android_asset/index.html`) açar; serbest web gezintisi yok |
| Kısıtlanmamış internet erişimi | Hayır | |
| Ağırlıklı olarak haber / eğitim | Hayır | |

## 3. Beklenen sonuç

- IARC 3+ / PEGI 3 / ESRB Everyone / USK 0 düzeyi (uygulama içi satın alma eklenince “Uygulama içi satın alımlar” bilgi etiketi).
- Not: Derecelendirme içerikle ilgilidir; uygulama 18 yaş altına “yönelik” değildir. **Hedef kitle ve içerik** bölümünde yaş grubu olarak **18 ve üzeri** seçin (çocuklara yönelik olmadığı için Aileler politikası kapsamına girmez).

## 4. Hedef kitle ve içerik (ayrı bölüm, aynı sayfada)

| Soru | Cevap |
|---|---|
| Hedef yaş grupları | 18 ve üzeri |
| Uygulama çocukların ilgisini çekebilir mi? | Hayır (araç teşhis aracı, çocuk karakter/oyun öğesi yok) |

## 5. Diğer “Uygulama içeriği” beyanları (kısa)

| Beyan | Cevap |
|---|---|
| Reklam içeriyor mu? | Hayır |
| Uygulama erişimi (giriş gerekiyor mu?) | Tüm işlevler giriş olmadan kullanılabilir. İnceleme ekibi için not: “Gerçek kullanım için ELM327 OBD-II adaptör ve araç gerekir; demo modu: `[DEMO MODU NASIL AÇILIR — uygulama-gelistirici belirleyecek]`.” |
| Haber uygulaması | Hayır |
| Devlet uygulaması | Hayır |
| Finansal özellikler | Hayır |
| Sağlık | Hayır |
