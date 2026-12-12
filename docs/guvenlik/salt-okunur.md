# Salt okunur güvence (S1)

Amaç: uygulama araca **yalnızca okuma isteği** gönderir. Tek istisna arıza kodu silme (Mod 04); o da yalnızca kullanıcının onay penceresinden.

## Nasıl korunuyor
- Araca giden her satır tek noktadan geçer: `ELM.send()` → `RO.check()` (`web/index.html`, `const RO`).
- Taşıyıcının (`BleTx`, `SerialTx`, `AndroidTx`, `DemoTx`) `write()` işlevi sarılır: yalnızca ELM katmanının içinden çağrılabilir. Başka yerden doğrudan yazma engellenir.
- İzin listesi dışındaki her istek:
  - araca gönderilmez,
  - tarayıcı konsoluna `[salt-okunur] Engellendi: …` yazılır,
  - uygulama günlüğüne (Ayarlar › Gelişmiş › Konsol) `! Engellendi: …` yazılır,
  - hata fırlatılır (`e.name = 'ReadOnlyBlock'`).
- Kullanım koşulları kabul edilmeden (S2) hiçbir satır gönderilmez.

## İzin listesi
| Tür | İzin | Gerekçe |
|---|---|---|
| OBD Mod 01 | ✅ | Canlı veri |
| OBD Mod 02 | ✅ | Dondurulmuş veri |
| OBD Mod 03 | ✅ | Kayıtlı arıza kodları |
| OBD Mod 06 | ✅ | Öz test sonuçları |
| OBD Mod 07 | ✅ | Bekleyen arıza kodları |
| OBD Mod 09 | ✅ | Şasi no (VIN), kalibrasyon, beyin adı |
| OBD Mod 0A | ✅ | Kalıcı arıza kodları |
| UDS 22 (ReadDataByIdentifier) | ✅ | Mod 22 tarayıcı, konsol (yalnızca okuma) |
| OBD Mod 04 (kod silme) | ⚠️ yalnızca onay belirteciyle | Aşağıya bakın |
| AT komutları | ✅ (engelli liste hariç) | Adaptörü ayarlar, araca veri yazmaz. ATZ/ATWS/ATD adaptörü sıfırlar |
| STN komutları | yalnızca `STI`, `STDI`, `STSN` | `STPX` gibi komutlar ham çerçeve gönderebilir |
| Diğer her şey | ⛔ | — |

Kullanılmadığı için izin verilmeyen okuma servisleri: Mod 05, UDS 19, KWP 21, KWP 1A, 23 (bellek okuma).

### Engellenen servisler (örnek)
| Servis | Ne yapar | Risk |
|---|---|---|
| 08 | Araç üzerinde test çalıştırma | Bileşen sürer |
| 10 | Tanı oturumu değiştirme | Beyni programlama/özel oturuma alır |
| 11 | Beyin sıfırlama | Sürüşte motor stop, öğrenilmiş değerler gider |
| 14 | UDS kod silme | Onaysız silme |
| 27 | Güvenlik erişimi | Kilit açma, yazmaya hazırlık |
| 28 | İletişim kontrolü | Beyinler arası iletişimi keser |
| 2E / 3B / 3D | Veri / belleğe yazma | Ayar ve kodlama bozulur |
| 2F / 30 | Giriş-çıkış kontrolü | Fan, enjektör, gaz kelebeği sürülür |
| 31 | Rutin çalıştırma | Adaptasyon sıfırlama, test rutinleri |
| 34 / 35 / 36 / 37 | Yazılım indirme/yükleme | Beyin yazılımı bozulabilir |
| 3E | Oturumu canlı tutma | Özel oturumu açık tutar |
| 85 | Arıza kaydını açma/kapama | Arızalar kaydedilmez |
| 28, 83, 84, 86, 87 | Zamanlama, bağlantı vb. | İletişim bozulur |

### Engellenen AT komutları
| Komut | Neden |
|---|---|
| `ATMA`, `ATMR`, `ATMT`, `ATMP` | Dinleme (monitor) modu: adaptör sonsuz dinler, uygulamanın ihtiyacı yok (konsoldaki `ATMA` kısayolu kaldırıldı) |
| `ATCSM0` | Sessiz olmayan dinleme: adaptör hattaki çerçevelere yanıt verir |
| `ATWM…` | Uyandırma mesajı içeriği: araca periyodik özel mesaj |
| `ATFC…` | Akış kontrol içeriği/başlığı: araca özel çerçeve |
| `ATPP…` (`ATPPS` hariç) | Adaptör hafızasına kalıcı ayar |
| `AT@3`, `ATSD`, `ATCV` | Adaptör hafızasına kalıcı yazma |
| `ATBRD`, `ATBRT` | Seri hız değişimi: bağlantı kopar |
| `ATLP` | Adaptör uyku modu |
| `ATSPA/B/C`, `ATTPA/B/C`, `ATJ…`, `ATDM1` | J1939 (ağır vasıta): istekler farklı yorumlanır |

### Ek kurallar
- **Boş satır** engelli: ELM327 boş satırda son komutu tekrarlar (son komut 04 ise kodları tekrar silerdi).
- **Satırda kontrol karakteri** (`\r`, `\n`…) engelli: tek satırda iki komut gizlenemez.
- **`ATCAF0` açıkken hex istek** engelli: biçimlendirme kapalıyken ilk bayt servis değil PCI'dır, denetlenemez. Durum, satır gerçekten yazılırken (kuyruk sırasıyla) izlenir; `ATCAF1`, `ATZ`, `ATD`, `ATWS` sonrası serbest.
- Tanınmayan metin (ör. `HELLO`) engelli.

## Mod 04 (arıza kodu silme) nasıl korunur
1. Arızalar › Kodları sil → onay penceresi: kodlar, dondurulmuş veri ve hazırlık testleri silinir; arızayı gidermez; muayenede sorun çıkarabilir; sorumluluk kullanıcıda.
2. **"Anladım"** işaretlenmeden **Sil** etkin olmaz.
3. Sil'e dokununca `RO.grantClear(olay, işaretli)` **tek kullanımlık belirteç** üretir:
   - yalnızca gerçek kullanıcı dokunuşu (`isTrusted`, tarayıcının kendi doğrulamasıyla; sahte nesne veya betikle üretilmiş olay geçmez),
   - 15 saniye geçerli, bir kez kullanılır.
4. `OBD.clear(belirteç)` → `ELM.send('04', …, belirteç)`. Belirteçsiz, süresi geçmiş, yanlış veya ikinci kez kullanılan belirteç → engellenir. `04` dışında bayt eklenemez (`0400` engelli).

## Araca giden istekler (ekran ekran)
| Ekran / özellik | İstekler | Tür | Risk |
|---|---|---|---|
| Bağlantı (başlatma) | `ATZ` (yanıt yoksa `ATWS`, `ATD`), `ATI`, `ATE0`, `ATL0`, `ATS0`, `ATH0`, `ATAT1`, `ATSP0` / `ATSP6` (`ATTP6`), `0100`, `0120`…, `ATDPN`, `ATDP` | Adaptör ayarı + Mod 01 | Düşük |
| Sürüş, Kadranlar, Yakıt, Canlı veri (sürekli sorgu) | `01xx` (desteklenen PID'ler), `0101`, `ATRV` | Mod 01 | Düşük |
| Arızalar | `03`, `07`, `0A`, `0101`, `0131`, `014E`, `0130`, `020200`, `02xx00` | Mod 01/02/03/07/0A | Düşük |
| Arızalar › Kodları sil | `04` (yalnızca onaylı) | Mod 04 | **Orta**: hazırlık testleri sıfırlanır |
| Muayene ön kontrolü | `0101`, `03`, `07`, `0A`, `06xx` | Mod 01/03/06/07/0A | Düşük |
| Araç bilgisi | `0902`, `0904`, `090A`, `ATRV` | Mod 09 | Düşük |
| Ekspertiz | `01xx`, `ATRV`, sonda `03`, `07` | Mod 01/03/07 | Düşük (sürüş testleri kullanıcı sürüşüne bağlı) |
| Kayıt (veri kaydı) | `01xx`, `ATRV` | Mod 01 | Düşük |
| Kara kutu, Yakıt istatistikleri | ek istek yok (sürekli sorgunun değerlerini kullanır) | — | — |
| Mod 22 tarayıcı (Ayarlar › Gelişmiş) | `ATSH<başlık>`, `22xxxx` (aralık), sonda `ATSH7DF` | UDS 22 | Düşük–orta: başka beyne (ör. 7E0 dışı) okuma gider |
| Adaptör testi | `ATI`, `AT@1`, `STI`, `ATDP`, `ATDPN`, `ATRV`, `ATAT1`, `ATCAF0`→`ATCAF1`, `ATSH7DF` / `ATSH686AF1`, `ATH1`, `ATS0`, `ATAL`, `ATH0`, `ATNL`, `ATTAF1`, `ATCSM1`, `ATFE`, `ATPPS`, `ATIGN`, `ATAMC`, 10 × `0100` | Adaptör + Mod 01 | Düşük |
| Konsol (Ayarlar › Gelişmiş) | Kullanıcının yazdığı her satır, aynı izin listesinden geçer | — | Engellenenler gitmez |

## Doğrulama (Playwright, `?test-demo`)
- 36 engelli örnek (`2E…`, `10…`, `11…`, `14…`, `27…`, `28…`, `2F…`, `31…`, `34/36/37`, `3B`, `3D`, `3E`, `85`, `08`, `05`, `19`, `21`, `23`, `ATMA`, `ATWM`, `ATFC`, `ATPP…SV`, `AT@3`, `ATSPA`, `STPX`, boş satır, `0100\r04`, `04`, `0400`…): hepsi "Engellendi", sahte araca hiçbiri ulaşmadı.
- 16 izinli istek gitti; `ATCAF0` iken `0322F190` engellendi; adaptör testi, Mod 22 tarayıcı ve muayene kontrolü engelsiz çalıştı.
- Mod 04: sahte olay/nesne/betik olayıyla belirteç alınamadı; süresi geçen ve ikinci kez kullanılan belirteç engellendi; onay penceresinden (kutucuk + Sil) silme çalıştı.
- Ekran görüntüleri: `docs/ekran/s1-konsol-engellendi-*.png`, `docs/ekran/s2-kod-silme-*.png`.

## Bilinen sınırlar
- **Okuma isteği bile risksiz değildir:** bazı eski veya hatalı beyinler (ECU) yoğun ya da beklenmedik okuma isteğine kötü tepki verebilir (yavaşlama, geçici iletişim hatası, nadiren uyarı lambası). Sürüş sırasında sürekli sorgu yapılır.
- **Mod 22 tarayıcı** başlık (`ATSH`) değiştirerek motor beyni dışındaki modüllere de okuma isteği gönderebilir; okuma olsa da üreticiye özel davranış bilinmez.
- **Kod silmek arızayı gidermez:** hazırlık testleri sıfırlanır; birkaç günlük sürüş tamamlanmadan muayeneye gidilirse araç kalabilir. Kalıcı kodlar (Mod 0A) silinmez.
- **Koruma uygulamanın kendi kodu içindir:** uygulama hatalarına, konsola yazılan komutlara ve yanlış dokunuşa karşı korur. Aynı sayfada çalışan kötü amaçlı koda karşı değil:
  - Android'de `window.AndroidOBD.write()` Java tarafında denetlenmiyor. **Öneri (android-gelistirici):** aynı izin listesi Java'da da uygulansın.
  - Web Bluetooth / seri port nesnelerine sayfa içinden doğrudan erişilebilir.
- Adaptörün kendi davranışı (ör. ISO 9141/KWP'de kendiliğinden gönderdiği canlı tutma mesajı, klonların hatalı yazılımı) uygulamanın denetiminde değildir.
- Adaptör açılışta kalıcı ayarla (`ATPP`) `CAF0` başlarsa uygulama bunu bilmez; başlatmada `ATZ`/`ATD` sonrası varsayılan kabul edilir.
