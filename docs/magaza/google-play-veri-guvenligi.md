# Google Play — Veri güvenliği (Data safety) formu önerilen cevaplar

> **Bu metin bir taslaktır; yayından önce bir hukukçu tarafından gözden geçirilmelidir.**

Dayanak: `docs/magaza/veri-envanteri.md` (12.12.2026, `v2` dalı).
Kaynak: [Provide information for Google Play's Data safety section](https://support.google.com/googleplay/android-developer/answer/10787469) — yalnızca cihazda işlenip cihazdan çıkmayan veri “toplanan” olarak bildirilmez; formu kapalı/açık test kanalları dahil tüm uygulamalar doldurur. Kullanıcı tarafı tanımlar: [support.google.com/googleplay/answer/11416267](https://support.google.com/googleplay/answer/11416267).

Yer: Play Console › Uygulama içeriği (App content) › Veri güvenliği (Data safety).

## Önkoşul (formu göndermeden önce kontrol)

- [ ] Android paketinde (`android/app/src/main/assets/index.html`) **Google Fonts bağlantısı ya kaldırılmış (yazı tipi gömülmüş) ya da hâlâ ağ izni yok.** Wi-Fi desteği için `INTERNET` izni eklenince WebView, `fonts.googleapis.com`'a IP adresini gönderir. Bu durumda aşağıdaki “Hayır” cevapları savunmasız kalır → bkz. “Alternatif B”.
- [ ] Çökme/hata kaydı (T8) yalnızca yerelde ve kullanıcı kendi paylaşıyorsa form değişmez. Sunucuya otomatik gönderim eklenirse “Uygulama etkinliği › Kilitlenme günlükleri / Tanılama” işaretlenmeli.
- [ ] Ödeme eklenirse: Google Play Faturalandırma kullanılıyorsa ödeme bilgisi Google tarafından işlenir; geliştirici bildirmez. Ancak satın alma geçmişini kendi sunucunuza gönderirseniz “Finansal bilgi › Satın alma geçmişi” gerekir.

## Önerilen cevaplar — Alternatif A (önerilen: yazı tipleri gömülü, sunucu yok)

### Bölüm 1 — Veri toplama ve güvenlik

| Soru | Cevap | Gerekçe |
|---|---|---|
| Uygulamanız gerekli kullanıcı veri türlerinden herhangi birini toplar veya paylaşır mı? | **Hayır** | Hiçbir veri cihazdan geliştiriciye veya üçüncü tarafa gönderilmiyor (envanter §2). VIN, km, sensör verisi, raporlar yalnızca cihazda (envanter §3). |

“Hayır” seçildiğinde şifreleme ve silme soruları sorulmaz; mağaza sayfasında “Veri toplanmıyor” ve “Üçüncü taraflarla veri paylaşılmıyor” görünür.

Notlar:
- **Kullanıcının başlattığı paylaşım** (paylaş menüsü, İndirilenler'e kaydetme) “paylaşım” sayılmaz: Google, kullanıcının kendi başlattığı ve makul olarak beklediği aktarımları paylaşım dışında tutar.
- **Android Otomatik Yedekleme** (`allowBackup=true`): veri kullanıcının kendi Google yedeğine gider, geliştiriciye değil. Yine de sade olmak için `allowBackup="false"` önerilir (android-gelistirici kararı).
- **Bluetooth MAC adresi**: yalnızca cihazda saklanıyor (`corsaobd.set.btAddr`) → bildirilmez.

### Bölüm 2 — Diğer beyanlar

| Soru | Cevap |
|---|---|
| Gizlilik politikası URL'si | `https://[ALAN_ADI]/gizlilik` (şimdilik `https://sbkaplan.github.io/corsa-obd/site/gizlilik.html` — W1 yönlendirmesine göre kesinleşecek) |
| Hesap oluşturma | Uygulamada hesap yok → “Hesap oluşturma” ve “Hesap silme URL'si” soruları için **Uygulamam hesap oluşturmayı desteklemiyor** |
| Bağımsız güvenlik incelemesi (MASA) | Hayır (isteğe bağlı) |
| Aile politikası / çocuklara yönelik | Hayır |

## Alternatif B — Google Fonts Android pakette kalır ve `INTERNET` izni eklenirse

Google Fonts isteği uygulama içindeki bir üçüncü taraf kaynaktan IP adresi aktarır. IP adresi Data safety formunda ayrı bir veri türü değildir; ancak “Cihaz veya diğer kimlikler” altında değerlendirilebilir ve inceleme riskini artırır. Önerilen yol: **yazı tiplerini gömmek**. Yine de kalacaksa:

| Soru | Cevap |
|---|---|
| Veri topluyor veya paylaşıyor mu? | Evet |
| Veri türü | Cihaz veya diğer kimlikler (IP adresi) — hukukçu/Play desteğiyle teyit edin |
| Toplanıyor / paylaşılıyor | Paylaşılıyor (Google Fonts) |
| Geçici işleniyor mu? | Google beyanına bağlı; teyit edilemiyorsa “Hayır” |
| Zorunlu mu? | Zorunlu |
| Amaç | Uygulama işlevselliği |
| Aktarımda şifreli mi? | Evet (HTTPS) |
| Silme talebi yolu sağlıyor musunuz? | Hayır (geliştiricide veri yok) |

## Değişiklik tetikleyicileri (formu yeniden düzenle)

- Sunucuya rapor yükleme / bulut yedek / hesap → “Kişisel bilgiler”, “Uygulama bilgileri ve performansı”, “Dosyalar ve belgeler” vb.
- Analiz veya çökme SDK'sı (Firebase vb.) → SDK'nın kendi Data safety rehberine bakın.
- Konum izni eklenirse → “Konum” (eklenmemesi önerilir).

Form, uygulamanın Google Play'de dağıtılan tüm sürümlerinin toplamını yansıtmalıdır; eski bir sürümde fazladan veri toplanıyorsa o da sayılır.
