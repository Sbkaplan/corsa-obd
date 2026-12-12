# Kapalı test takip tablosu (14 gün)

**Amaç:** 12+ testçinin 14 gün kesintisiz testte kalmasını izlemek ve üretim erişimi başvurusu (`docs/magaza/uretim-erisimi-cevaplari.md`) için gerçek verileri tek yerde toplamak.

Kurallar:
- **Uydurma sayı yazmayın.** Her rakam bu tablodan, geri bildirim formundan veya Play Console'dan sayılarak gelir.
- 15–20 testçiyle başlayın; biri çıkarsa 12'nin altına düşmezsiniz.
- Testçi adı yerine takma ad kullanın (formdaki soru 1 ile aynı). Gmail adresleri yalnızca Play Console'da ve kendi özel listenizde dursun; bu dosyaya yazmayın (depo paylaşılabilir).

---

## 1. Testçi tablosu

Kontrol sütunları: ✅ uygulama yüklü ve açılmış · ⚠️ mesaj atıldı, cevap yok · ❌ çıktı/sildi · — henüz o gün değil

| # | Testçi (takma ad) | Araç (marka/model/yıl/motor) | Adaptör (BT/Wi-Fi/USB) | Katılım tarihi | Gün 3 | Gün 7 | Gün 11 | Geri bildirim alındı mı | Notlar |
|---|---|---|---|---|---|---|---|---|---|
| 1 | | | | | | | | | |
| 2 | | | | | | | | | |
| 3 | | | | | | | | | |
| 4 | | | | | | | | | |
| 5 | | | | | | | | | |
| 6 | | | | | | | | | |
| 7 | | | | | | | | | |
| 8 | | | | | | | | | |
| 9 | | | | | | | | | |
| 10 | | | | | | | | | |
| 11 | | | | | | | | | |
| 12 | | | | | | | | | |
| 13 | | | | | | | | | |
| 14 | | | | | | | | | |
| 15 | | | | | | | | | |

- **Katılım tarihi:** testçinin "Test kullanıcısı ol"a bastığı gün. 14 gün, **12. testçinin** katıldığı günden itibaren sayılır.
- **Gün 3/7/11:** o gün `hatirlatma-mesajlari.md` mesajını gönderin, cevaba göre işaretleyin.
- Hatırlatma günleri ve kapalı test bitiş tarihi: `[BASLANGIC_TARIHI]` → `[BITIS_TARIHI]`

## 2. Sürüm günlüğü (test sırasında yayınlanan güncellemeler)

| Tarih | Sürüm (versionName / versionCode) | Değişiklik | Hangi geri bildirimden geldi (testçi #) |
|---|---|---|---|
| | | | |

- Test ortasında büyük yeniden yazım yok (YOL-HARITASI C3); küçük düzeltme sürümleri yeterli.

## 3. Başvuru verilerini toplama

Aşağıdaki her alan `uretim-erisimi-cevaplari.md`'deki bir yer tutucuyu doldurur. Kaynak sütunundan başka yerden rakam almayın.

| Başvurudaki alan | Bölüm | Nasıl toplanır | Kaynak |
|---|---|---|---|
| Testçi sayısı `[N]` | 1.2, 1.3, 3.1 | Play Console › Test › Kapalı test › Testçiler: kayıtlı ve 14 gün kalan sayı | Play Console |
| Testçileri nereden buldunuz `[YEREL ARAÇ GRUBU/FORUM]` | 1.2 | Tablodaki "Notlar"a kaynak yazın (aile / arkadaş / iş / grup adı) | Bu tablo |
| Test edilen araç sayısı ve markalar `[X]`, `[brands]` | 1.3, 3.1 | "Araç" sütunundaki farklı araçlar; formdaki soru 2 ile doğrulayın | Bu tablo + form |
| Adaptör modeli sayısı `[Y]` | 1.3, 3.1 | Formdaki soru 4 + soru 5 (Adaptör testi raporundaki gerçek sürüm/çip) | Form |
| Aktif kullanım `[Z] testers used the app on [N]+ days` | 1.3 | Gün 3/7/11 sütunlarında ✅ olan testçi sayısı; Play Console istatistikleriyle karşılaştırın. Gün sayısını yalnızca gerçekten biliyorsanız yazın | Bu tablo + Play Console |
| Ana geri bildirimler | 1.4 | Formdaki soru 9 ve 11 + WhatsApp/e-posta bildirimleri; tekrar edenleri gruplayın | Form + mesajlar |
| Yapılan değişiklikler, güncelleme sayısı | 1.5 | Bölüm 2 sürüm günlüğü | Bu tablo |
| Çökme oranı, ANR | 3.1 | Play Console › Android vitals ve Lansman öncesi rapor | Play Console |
| Test edilen Android sürümleri `[6–16]` | 3.1 | Formdaki soru 6'daki en düşük ve en yüksek sürüm | Form |
| Testçi bulma zorluğu | 1.1 | Kendi deneyiminiz (kaç kişiye sorup kaçının katıldığı) | Bu tablo |

## 4. Başvuru öncesi kontrol

- [ ] Play Console'da en az 12 testçi **son 14 gün** kesintisiz kayıtlı
- [ ] Geri bildirim formu en az birkaç farklı araç/adaptörden doldurulmuş
- [ ] Sürüm günlüğünde en az bir düzeltme sürümü var (varsa)
- [ ] `uretim-erisimi-cevaplari.md`'deki tüm `[KÖŞELİ PARANTEZ]` alanları bu belgeden gelen gerçek verilerle dolu; bilinmeyen alan silinmiş, tahminle doldurulmamış
