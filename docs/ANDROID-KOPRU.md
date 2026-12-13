# Android ⇄ JavaScript köprüsü (v2 sözleşmesi)

Java tarafı `window.AndroidOBD` nesnesini açar. JS'e olaylar `window.AndroidOBD_onEvent(type, msg)` ile, gelen veri `window.AndroidOBD_onData(str)` ile iletilir. Aynı anda tek bağlantı açıktır; `write` ve `disconnect` hangi bağlantı açıksa onu kullanır.

## Var olan (değişmez, geriye uyumlu)

| Metot | Dönüş | Açıklama |
|---|---|---|
| `devices()` | JSON string | `{perm:true}` izin isteniyor ise; `{error:"…"}` BT yok/kapalı ise; aksi halde `{devices:[{name,address}]}` eşleşmiş klasik BT cihazları |
| `connect(address)` | — | Klasik BT (SPP) bağlantısı |
| `write(s)` | — | Açık bağlantıya yaz |
| `disconnect()` | — | Bağlantıyı kapat |
| `saveFile(name,text)` / `saveBase64(name,b64)` | string | İndirilenler'e kaydet; hata ise `HATA…` ile başlar |

## Yeni (v2)

| Metot | Dönüş | Açıklama |
|---|---|---|
| `transports()` | JSON string | `{"bt":true,"wifi":true,"usb":true}` cihazın desteklediği yollar |
| `connectWifi(host, port)` | — | TCP soketi (varsayılan `192.168.0.10`, `35000`). 5 sn bağlantı zaman aşımı |
| `usbDevices()` | JSON string | `[{"id":"1234:5678:/dev/bus/usb/001/002","name":"CH340","vid":6790,"pid":29987}]` |
| `connectUsb(id, baud)` | — | USB seri; `baud` 0 ise sırayla 38400, 9600, 115200 denenir. İzin gerekirse önce `perm` olayı gelir |
| `appVersion()` | string | ör. `"2.1 (22)"` |
| `insets()` | JSON string | `{"top":24,"bottom":48,"left":0,"right":0}` güvenli alan boşlukları, CSS px (sistem çubukları + çentik). Tam ekran / çubuklar gizliyken hepsi `0` |
| `clearDtcToken()` | string | (A3) Mod 04 için tek kullanımlık, 15 sn geçerli belirteç. Aşağıya bakın |
| `armClear(token)` | `"true"` / `"false"` | (A3) Belirteç geçerliyse bir sonraki `04` satırına izin verir |
| `exit()` | — | (A3) Bağlantıyı kapatır, ön plan hizmetini durdurur, uygulamayı kapatır (`finishAndRemoveTask`: son uygulamalar listesinden de kalkar) |
| `nativeClearConfirm()` | `"true"` / `"false"` | (2.2) Mod 04 yerel onay penceresi derlemede açık mı (`BuildConfig.RO_NATIVE_CONFIRM`) |
| `fgStart(text)` | — | (P0-10) Ön plan hizmeti + kalıcı bildirim. `text` boşsa "Araç verisi okunuyor — Karakutu" (uygulama adı `@string/app_name`). Tekrar çağrı metni günceller. Android 13+'ta ilk çağrıda bildirim izni istenir → `notif` olayı |
| `fgStop()` | — | (P0-10) Hizmeti ve bildirimi kaldırır |
| `fgRunning()` | `"true"` / `"false"` | Hizmet çalışıyor mu |
| `keepScreenOn(bool)` | — | (P0-10) `FLAG_KEEP_SCREEN_ON` aç/kapa. Açılışta **açık** (eski davranış) |
| `shareFile(name, b64, mime)` | `"ok"` / `"HATA…"` | (2.2) Dosyayı önbelleğe (`cache/share/`) yazar, `FileProvider` ile Android paylaşım penceresini (`ACTION_SEND`) açar. `b64` düz Base64 ya da `data:…;base64,…`. `mime` boşsa uzantıdan (`.pdf` → `application/pdf`). 1 günden eski paylaşım dosyaları silinir |
| `billingEntitlements()` | JSON string | (P0-7) Java'da tutulan yetkiler, eşzamanlı. Aşağıya bakın |
| `billingBuyForVehicle(productId, vehKey)` | — (async) | (P2, 2.3) Araç başına satın alma. Bkz. "Araç başına satın alma (P2)" |
| `vehicleEntitlements()` | JSON string | (P2) Araç hakları listesi |
| `hasVehicleEntitlement(vehKey)` | `"true"` / `"false"` | (P2) Bu araç için hak var mı (Java hash'leyip bakar) |
| `authSignIn()` / `authSignOut()` / `authState()` / `authDeleteAccount()` | bkz. | (Üyelik) Google ile giriş + Firebase Auth. Bkz. "Üyelik (auth)" |

## Olaylar (`AndroidOBD_onEvent`)

| type | msg |
|---|---|
| `perm` | izin sonucu; BT: msg `ok` / `denied`, USB: msg `usb` (izin verildi; bağlantı kendiliğinden sürer). USB izni reddedilirse `error` gelir |
| `open` | bağlantı açıldı; msg = `bt` / `wifi` / `usb` |
| `error` | bağlanamadı; msg = Türkçe açıklama |
| `closed` | bağlantı koptu; msg = sebep |
| `usb-attached` | bir USB seri cihaz takıldı; msg = cihaz `id` (ör. `6790:29987:/dev/bus/usb/001/002`) |
| `back` | (P0-9) Geri tuşu; WebView geçmişi yokken gönderilir. **İşleyici `true` döndürürse** JS işledi sayılır (pencere/sayfa kapattı). Başka her dönüşte uygulama arka plana alınır (kapatılmaz, bağlantı sürer) |
| `renderer-restarted` | (P0-9) WebView işlemcisi çöktü/öldürüldü, sayfa yeniden yüklendi. msg JSON: `{"crashed":true,"link":"bt","count":1}` — `link`: çökme anında açık olan bağlantı (`""` yok). Bağlantı Java'da **kapatıldı**, ön plan hizmeti durduruldu; JS isterse yeniden bağlanır ("Uygulama yeniden başlatıldı" bildirimi). 60 sn'de 3'ten fazla çökmede yeniden kurulum 5 sn gecikir |
| `notif` | (P0-10) Bildirim izni sonucu: `ok` / `denied` (reddedilse de hizmet çalışır; bildirim görünmez) |
| `fg` | (P0-10) `error: <Sebep>` — hizmet başlatılamadı (ör. uygulama arka plandayken çağrıldı) |
| `clear-confirm` | (RO_NATIVE_CONFIRM) Yerel onay penceresi sonucu: `ok` (15 sn içinde bir `04` serbest) / `cancel` |
| `blocked` | (A3) `write` ile gelen satır salt okunur izin listesine takıldı ve **araca gönderilmedi**; msg = satır (normalleştirilmiş, ör. `2E1234`, `(boş satır)`, kontrol karakterleri `\x0D` biçiminde) |

Klasik BT ve Wi-Fi koptuğunda Java tarafı **otomatik yeniden bağlanmaz**; JS `closed` olayını alıp kararı verir (yeniden bağlanma JS'te).

## Salt okunur koruma — Java tarafı (A3)

`web/index.html`'deki `RO.check()` (S1) korumasının ikinci katmanı. Kod: `android/app/src/main/java/app/corsaobd/ReadOnlyGuard.java`; kurallar `docs/guvenlik/salt-okunur.md` ile aynı.

- `write(s)` (BT / Wi-Fi / USB, hangisi açıksa) yazmadan önce satırı denetler. Engellenen satır **yazılmaz**, `AndroidOBD_onEvent('blocked', satır)` gelir, Logcat'e `salt-okunur` etiketiyle gerekçe yazılır.
- `write` her çağrıda **tek satır** bekler: sondaki tek `\r` (veya `\r\n`) atılır; içeride başka kontrol karakteri varsa engellenir.
- İzinli: Mod `01 02 03 06 07 09 0A`, UDS `22`; `AT…` (engelli liste hariç: `ATMA/MR/MT/MP`, `ATCSM0`, `ATWM`, `ATFC`, `ATPP…` (`ATPPS` hariç), `AT@3`, `ATSD`, `ATCV`, `ATBRD/BRT`, `ATLP`, `ATSPA/B/C`, `ATTPA/B/C`, `ATJ…`, `ATDM1`); `STI`, `STDI`, `STSN`.
- Engelli: boş satır, tanınmayan metin, listede olmayan her servis (`04` dışı yazma/oturum/güvenlik/rutin/indirme vb.), `ATCAF0` açıkken her hex istek (`ATCAF1`/`ATZ`/`ATD`/`ATWS` ile açılır; her yeni bağlantıda sıfırlanır), `04` dışında bayt içeren Mod 04 (`0400`).
- **Java'nın bilmediği tek kural:** "kullanım koşulları kabul edilmedi" (S2) yalnızca JS'te denetlenir.
- Engellenen satıra adaptörden yanıt gelmez: JS tarafında o istek zaman aşımına düşer (normalde JS zaten göndermeden engeller; bu olay yalnızca JS korumasının atlandığı durumlarda görülür).

### Mod 04 (arıza kodu silme) belirteci

1. Kullanıcı onay penceresinde "Anladım" + "Sil" → JS kendi belirtecini alır (`RO.grantClear`).
2. JS **hemen** `AndroidOBD.clearDtcToken()` çağırır → 32 karakterlik rastgele belirteç (15 sn geçerli; yeni çağrı öncekini geçersiz kılar).
3. `04\r` yazılmadan **hemen önce** `AndroidOBD.armClear(belirteç)` → `"true"` ise Java bir sonraki `04` satırına (15 sn içinde, bir kez) izin verir. Belirteç `armClear`'da tüketilir; ikinci `armClear` `"false"` döner.
4. `04` yazıldığında izin düşer. Yeni bağlantı da izni düşürür.

**Yerel onay penceresi (2.2):** `BuildConfig.RO_NATIVE_CONFIRM` (varsayılan **`false`**). `true` iken:
- `armClear(belirteç)` belirteci doğrular/tüketir, `"confirm"` döner ve Java kendi `AlertDialog`'unu gösterir ("Arıza kodları silinsin mi?" — Vazgeç / Sil). Sonuç `clear-confirm` olayıyla gelir; `ok` ise 15 sn içinde bir `04` yazılabilir. Geçersiz belirteçte `"false"`.
- Bu bayrak açıkken Mod 04 kendiliğinden **katı**dır (`RO_STRICT_CLEAR` ne olursa olsun): onaysız `04` engellenir.
- Amaç: Java gerçek bir kullanıcı dokunuşu görür (sayfa içi betik pencereye basamaz). JS penceresi + yerel pencere = iki onay; kullanıcı deneyimi için JS penceresi Android'de sadeleştirilebilir.

**Derleme bayrağı:** `BuildConfig.RO_STRICT_CLEAR` (`android/app/build.gradle`, varsayılan **`false`**).
- `false` (şimdiki): JS `armClear` çağırmasa da `04` geçer (geriye uyumluluk; JS tarafı S1 koruması geçerli). Belirteç akışı yine çalışır.
- `true`: `armClear` edilmemiş `04` engellenir (`blocked`). **index.html bağlantısı yapılıp cihazda denendikten sonra `true` yapılacak** (android-gelistirici).
- Diğer bütün engeller bayraktan bağımsız, her zaman açık.

Sınır: `clearDtcToken()` sayfadaki her betik tarafından çağrılabilir; Java gerçek kullanıcı dokunuşunu göremez. Koruma, uygulama hatası ve konsol/yanlış komuta karşıdır; aynı sayfada çalışan kötü amaçlı koda karşı tam güvence değildir (JS'teki `isTrusted` denetimi asıl kullanıcı onayıdır).

### index.html'de yapılacak bağlantı (PM / uygulama-gelistirici)

`web/index.html`'ye bu ajan dokunmadı. Bağlanacaklar:

```js
// 1) OBD.clear(tok) içinde, ELM.send('04', …, tok) çağrısından HEMEN ÖNCE (yalnızca Android köprüsü açıkken):
const A = window.AndroidOBD;
if (A && typeof A.clearDtcToken === 'function' && typeof A.armClear === 'function') {
  const jt = A.clearDtcToken();
  if (A.armClear(jt) !== 'true') throw new Error('Kod silme onayı Android tarafında doğrulanamadı');
}
// Not: AndroidTx.write kuyruktan sırayla yazar; armClear ile 04 yazımı arasında 15 sn'den az olmalı.
// Daha sağlam: armClear'ı AndroidTx.write içinde, satır '04\r' iken çağırmak (RO.through içinden).

// 2) AndroidTx'teki AndroidOBD_onEvent işleyicisine:
//    else if (t === 'blocked') { log('!', 'Engellendi (Android): ' + m); }   // bekleyen isteği hemen reddetmek isteğe bağlı

// 3) "Çık" düğmesi zaten exit() varsa onu çağırıyor (index.html: $('tmNo').onclick) — ek iş yok.

// 4) Sorumluluk reddi bağlantıları: APK'da artık assets/site/ var → 'site/kosullar.html', 'site/gizlilik.html' çalışır.
```

Bağlantı yapılıp gerçek cihazda kod silme denendikten sonra: `RO_STRICT_CLEAR` → `true` (android-gelistirici).

#### 2.2 (P0-7, P0-9, P0-10, paylaşım/seçici) — PM'in bağlayacakları

```js
// 0) TEK OLAY DAĞITICISI (önkoşul): AndroidTx._wait() window.AndroidOBD_onEvent'i her bağlanmada değiştiriyor
//    → back / renderer-restarted / notif / billing-* olayları kaybolur. Bir kez kurulacak:
//    window.AndroidOBD_onEvent = (t, m) => BRIDGE.emit(t, m);  // dönüş değeri 'back' için önemli (aşağı)

// 1) Geri tuşu (P0-9): açık pencere/çekmece/alt sayfa varsa kapat ve true döndür; yoksa false (uygulama arka plana gider).
BRIDGE.on('back', () => { if (ustPencereAcik()) { ustPencereyiKapat(); return true; } return false; });
//    Not: işleyici eşzamanlı true döndürmeli (Promise sayılmaz).

// 2) Renderer çökmesi (P0-9): sayfa sıfırdan açıldı; bilgi ver, bağlantı açıktıysa yeniden bağlanmayı öner/otomatik yap.
BRIDGE.on('renderer-restarted', m => { const d = JSON.parse(m || '{}');
  toast('Uygulama ekranı yeniden başlatıldı' + (d.link ? ' — adaptöre yeniden bağlanılıyor' : ''));
  if (d.link) yenidenBaglan(d.link); });
//    Ön kontrol sürüyorsa: EX durumunu IDB'ye ara ara yazmak gerekir, yoksa test kaybolur (UG).

// 3) Ön plan hizmeti (P0-10): bağlantı açılınca ve ön kontrol başlayınca
A.fgStart('Araç verisi okunuyor — Karakutu');           // ön kontrolde: 'Ön kontrol sürüyor — Karakutu'
//    bağlantı kapanınca ('closed' / disconnect) VE ön kontrol bitince/iptalde: A.fgStop();
//    (ikisi de bitmeden fgStop çağırmayın; ön kontrol sırasında kopma + yeniden bağlanmada hizmet açık kalsın)
//    visibilitychange 'hidden' → ön kontrolü duraklatma kararı JS'te (UG, P0-10 web kısmı).

// 4) Ekranı açık tut (P0-10): APK'da Ayarlar'daki "Ekranı açık tut" düğmesi Wake Lock yerine bunu çağırsın:
if (A && A.keepScreenOn) A.keepScreenOn(acik);           // açılışta Java zaten açık tutuyor

// 5) PDF paylaşımı (APK): "Paylaş" düğmesinde navigator.share yoksa ve köprü varsa
if (A && A.shareFile) { const r = A.shareFile('OnKontrol_34ABC123.pdf', pdfBase64, 'application/pdf');
  if (r !== 'ok') toast(r); }
//    PDF.build() çıktısı Blob ise FileReader.readAsDataURL ile data URL verilebilir (öneki Java atar).

// 6) GLB seçici: <input type=file accept=".glb"> APK'da artık çalışır (Java tüm dosyaları gösterir; uzantıyı JS denetlesin).

// 7) Satın alma (P0-7):
//  - billing-purchased'ta `verified !== true` ise içerik VERME (verify:"failed" → billing-error op:"verify" mesajını göster).
//    verify:"skipped" = lisans anahtarı derlemede yok (test/iç test). Yayın derlemesinde PLAY_LICENSE_KEY secret'ı ŞART;
//    o zamana kadar JS 'skipped'ı kabul edebilir: kosul = d.verified || (d.verify === 'skipped' && TEST_SURUMU)
//  - Premium/rapor hakkı için localStorage değil:
const E = JSON.parse(A.billingEntitlements());           // açılışta + billing-purchased/consumed/owned sonrası
// ESKİMİŞ (2.3): 'premium_omur_boyu' / 'on_kontrol_raporu' kullanılmıyor → araç başına 'arac_raporu' (P2):
//   const aracHakki = A.hasVehicleEntitlement(vehKey) === 'true';
//  - Rapor/PDF altına orderId yazılsın (destek/iade kanıtı): E.purchases[i].orderId
```

## Uygulama içi site sayfaları (A3)

CI, `web/site/` klasörünü `assets/site/` altına kopyalar (`.github/workflows/v2-build.yml`). `index.html`'den `site/kosullar.html`, `site/gizlilik.html` göreli bağlantıları WebView içinde açılır (`file://`, dış tarayıcıya gitmez). `site/style.css` yazı tiplerini `../fonts/` ile yükler → `assets/fonts/` (zaten kopyalanıyor).
- Not: site sayfalarındaki `./` ("Ana sayfa") bağlantısı WebView'de dizin listesi açamaz; uygulama içinde `index.html` olarak verilmeli ya da gizlenmeli (site-gelistirici).

## Güvenli alan CSS değişkenleri (A2)

Android 15+ (targetSdk 36) uygulamayı kenardan kenara çizer; WebView `env(safe-area-inset-*)` değerlerini her sürümde doğru vermeyebilir. Java tarafı `WindowInsets` (systemBars | displayCutout) değerlerini CSS px'e çevirip `:root` üzerine yazar:

| Değişken | Anlam |
|---|---|
| `--sat` | üst (durum çubuğu / çentik) |
| `--sab` | alt (gezinme çubuğu) |
| `--sal` | sol |
| `--sar` | sağ |

- Her sayfa yüklenişinde (`onPageFinished`) ve boşluklar değiştiğinde (döndürme, çubukların açılıp kapanması) yeniden yazılır. Değerler `px` birimlidir (ör. `24px`).
- Tam ekran temada (araç multimedya ekranı, gizli çubuklar) hepsi `0px` gelir.
- Tarayıcıda / iPhone'da bu değişkenler tanımsızdır.
- **index.html bunları env() yedeği olarak kullanmalı:** `padding-top: max(env(safe-area-inset-top), var(--sat,0px))` (alt için `env(safe-area-inset-bottom)` + `--sab`, sol/sağ için `--sal`/`--sar`).

## Faturalandırma (P1)

> **2.3 notu:** satılan ürün artık **araç başına** `arac_raporu`'dur (bkz. "Araç başına satın alma (P2)"). Bu bölümdeki `premium_omur_boyu` ve `on_kontrol_raporu` kimlikleri **eskimiştir** (yalnızca örnek; Play Console'da oluşturulmayacak). Genel `billing*` metotları geriye uyumlu olarak duruyor.

Google Play Faturalandırma (uygulama içi satın alma). Java: `android/app/src/main/java/app/corsaobd/BillingBridge.java`, kütüphane `com.android.billingclient:billing:9.1.0` (`com.android.vending.BILLING` izni kütüphaneyle gelir). **Ürün kimlikleri Java'da sabit değildir; JS verir.**

### Ürün türleri (`type` parametresi)

| type | Play Console'daki karşılığı | Java ne yapar |
|---|---|---|
| `inapp` | Tek seferlik ürün, **kalıcı kilit** (ör. `premium_omur_boyu`) | Satın alınınca **otomatik onaylar** (acknowledge) |
| `consumable` | Tek seferlik ürün, **tüketilebilir** (ör. `on_kontrol_raporu`) | Onaylamaz; JS içeriği verip `billingConsume(token)` çağırır (consume = onay) |
| `subs` | Abonelik (şimdilik yok) | Otomatik onaylar; ilk teklifin `offerToken`ı ile satın alır |

- Play'de tüketilebilir/kalıcı ayrımı yoktur; ikisi de "tek seferlik ürün"dür. Ayrımı uygulama yapar. Java bunu bilmek için tüketilebilir kimlikleri kalıcı olarak saklar (SharedPreferences): `type:"consumable"` ile çağrılan her kimlik ya da `billingSetConsumables(...)` listesi.
- **Önemli (genel `billingBuy` için):** uygulama açılır açılmaz (ilk satın alımdan önce) `billingSetConsumables('[…]')` çağırın. (`billingBuyForVehicle` ürünü kendisi tüketilebilir işaretler; çağırmaya gerek yok.) Aksi halde bilinmeyen kimlik **kalıcı** sayılır ve otomatik onaylanır (onaylı ürün yine tüketilebilir, ama `ack:true` gelir).

### Metotlar

| Metot | Dönüş | Açıklama |
|---|---|---|
| `billingReady()` | `"true"` / `"false"` | Play Faturalandırma bağlı mı. Play Store olmayan cihazda (ör. araç multimedya ekranı) hep `false` |
| `billingSetConsumables(jsonIds)` | — | Tüketilebilir kimlikler, ör. `'["on_kontrol_raporu"]'` (kalıcı kaydedilir, listeyi tümden değiştirir) |
| `billingProducts(jsonIds, type)` | — (async) | Ürün bilgileri → `billing-products`. `jsonIds`: `'["a","b"]'` (tek kimlik / virgüllü liste de olur). `type`: `inapp` \| `consumable` \| `subs` |
| `billingBuy(id, type)` | — (async) | Google Play satın alma penceresini açar → `billing-purchased` / `billing-cancelled` / `billing-pending` / `billing-error` |
| `billingConsume(token)` | — (async) | Tüketilebilir ürünü tüketir → `billing-consumed` / `billing-error` |
| `billingOwned()` | — (async) | Sahip olunan (iade edilmemiş) satın alımlar → `billing-owned` |

Bağlı değilken çağrılan metotlar kuyruğa alınır, bağlanınca çalışır; bağlanamazsa `billing-error` (`op:"connect"`) gelir.

### Olaylar (`AndroidOBD_onEvent(type, msg)`; msg JSON string)

| type | msg |
|---|---|
| `billing-ready` | `"true"` / `"false"` — bağlantı durumu değişti (sayfa yüklenince de bir kez gelir) |
| `billing-products` | `[{"id","type","title","name","description","price","priceMicros","currency"}]` — `price` biçimli (ör. `"₺49,99"`), `priceMicros` 1/1.000.000 birim (49,99 TL = `49990000`). Abonelikte ek `period` (ör. `P1M`). Bulunamayan kimlikler listede yer almaz |
| `billing-purchased` | `{"id","ids","token","orderId","state":"purchased","ack","type","time","quantity"}` — `ack:true` onaylandı (kalıcı/abonelik); tüketilebilirde `ack:false` (JS consume edecek) |
| `billing-pending` | `{"id","token"}` — ödeme bekliyor (nakit/yerel ödeme). **İçeriği verme**; tamamlanınca `billing-purchased` gelir (uygulama kapalıysa sonraki açılışta) |
| `billing-cancelled` | ürün kimliği — kullanıcı vazgeçti |
| `billing-consumed` | `{"id","token"}` |
| `billing-owned` | `[{…billing-purchased alanları…}]` (`state` `purchased` ya da `pending`) |
| `billing-unconsumed` | `{"id","token","ageMinutes"}` — tüketilebilir ürün **1 saattir** tüketilmedi (uygulama açıkken; oturum başına token başına bir kez). JS içeriği verip `billingConsume` çağırmalı |
| `billing-error` | `{"op","code","message","id?","token?","debug?"}` — `op`: `connect` \| `products` \| `buy` \| `consume` \| `owned` \| `acknowledge`; `message` Türkçe, kullanıcıya gösterilebilir; `code` Play `BillingResponseCode` |

Notlar:
- **Açılışta ve her geri dönüşte (`onResume`)** Java bekleyen/onaylanmamış satın alımları sorgular: onaylanmamış kalıcı ürünleri onaylayıp `billing-purchased` (`ack:true`), tüketilmemiş tüketilebilirleri `billing-purchased` (`ack:false`), bekleyenleri `billing-pending` olarak **yeniden** gönderir. İlk sorgu sayfa yüklendikten sonra yapılır (olay kaybolmasın). Uygulama açıkken 15 dk'da bir tekrarlanır.
- Aynı token birden çok kez gelebilir: **JS `token`a göre tekilleştirmeli** (ör. açılmış raporların token listesi `localStorage`'da).
- "Zaten sahipsiniz" (kod 7) durumunda Java mevcut satın alımı bulup `billing-purchased` olarak yeniden gönderir (tüketilmemiş rapor ya da önceden alınmış premium geri gelir).
- 3 gün içinde onaylanmayan/tüketilmeyen satın alımı Google **otomatik iade eder**. Kalıcı ürünü Java onaylar; tüketilebiliri JS consume etmezse iade olur.
- Bağlantı koparsa Java üstel geri çekilmeyle yeniden bağlanır (1, 2, 4 … en çok 60 sn, 8 deneme; sonra bir sonraki `onResume`'da yeniden). `BILLING_UNAVAILABLE` (Play yok/oturum yok) gelirse tekrar denemez.
- Satın alma yalnızca Android uygulamasında vardır: tarayıcı/iPhone'da `window.AndroidOBD?.billingReady` yoktur → JS satın alma düğmesini gizlemeli ya da "yalnızca Android uygulamasında" demeli.

### Örnek JS akışı (ESKİMİŞ — genel `billingBuy`; 2.3'te araç başına akış için P2 bölümüne bakın)

```js
const B = window.AndroidOBD;
const RAPOR = 'on_kontrol_raporu', PREMIUM = 'premium_omur_boyu';
const acilan = new Set(JSON.parse(localStorage.getItem('iap_tokens') || '[]'));

if (B && B.billingReady) {
  B.billingSetConsumables(JSON.stringify([RAPOR]));          // 1) önce sınıflandır
}

const eski = window.AndroidOBD_onEvent;
window.AndroidOBD_onEvent = function (type, msg) {
  if (!type.startsWith('billing-')) return eski && eski(type, msg);
  const d = /^[\[{]/.test(msg || '') ? JSON.parse(msg) : msg;
  switch (type) {
    case 'billing-ready':
      if (d === 'true') {                                     // 2) fiyatları getir
        B.billingProducts(JSON.stringify([RAPOR]), 'consumable');
        B.billingProducts(JSON.stringify([PREMIUM]), 'inapp');
      }
      break;
    case 'billing-products':
      d.forEach(p => fiyatGoster(p.id, p.price));             // 3) "Raporu al – ₺49,99"
      break;
    case 'billing-purchased':
      if (acilan.has(d.token)) { if (d.type === 'consumable') B.billingConsume(d.token); break; }
      if (d.id === PREMIUM) premiumAc();                      // ack:true gelir
      if (d.id === RAPOR) {
        raporuAc();                                           // 5) içeriği ver
        acilan.add(d.token); localStorage.setItem('iap_tokens', JSON.stringify([...acilan]));
        B.billingConsume(d.token);                            // 6) tüket (= onay); yeniden alınabilir olur
      }
      break;
    case 'billing-unconsumed': raporuAc(); B.billingConsume(d.token); break;
    case 'billing-pending':   bilgi('Ödemeniz onay bekliyor. Tamamlanınca rapor açılacak.'); break;
    case 'billing-cancelled': break;
    case 'billing-consumed':  break;
    case 'billing-error':     bilgi(d.message); break;
  }
};

// 4) kullanıcı "Raporu al" düğmesine bastı:
function raporSatinAl() { B.billingBuy(RAPOR, 'consumable'); }
```

Raporu açıp consume etmeden uygulama kapanırsa: sonraki açılışta aynı token `billing-purchased` ile yeniden gelir; `acilan` listesinde olduğu için JS yalnızca consume eder (rapor iki kez verilmez, kullanıcı da parasını kaybetmez). Premium durumu `billingOwned()` ile her açılışta doğrulanabilir (iade edilmişse listede olmaz → kilidi kapat).

### Test notları

- Satın alma, **Play Console'da ürünler oluşturulup etkinleştirilmeden** ve uygulama Play'e yüklenmeden çalışmaz (`billing-products` boş liste ya da `ITEM_UNAVAILABLE`/`DEVELOPER_ERROR`).
- Uygulamanın **en az bir sürümü bir test kanalına (iç test yeterli) yüklenmiş** olmalı; ürün sayfası ancak AAB'de BILLING izni görülünce açılır. Gerçek kullanıcı denemesi için uygulama Play'den (iç test bağlantısıyla) yüklenmelidir; `applicationId` (**`app.karakutu`**, 2.3'ten itibaren) ve sürüm kodu Play'dekiyle uyumlu olmalı.
- **Lisans test kullanıcıları** (Play Console → Ayarlar → Lisans testi) gerçek para ödemeden test kartlarıyla alır: "Her zaman onaylanan test kartı", "Her zaman reddedilen test kartı", "Yavaş test kartı (birkaç dk sonra onaylanır/reddedilir)" → PENDING akışı bununla denenir. Google'a göre lisans test kullanıcıları imzası farklı (debug, yandan yüklenmiş) derlemelerde de satın alabilir; yine de ilk denemeyi iç test kanalından yapın.
- Geliştirici hesabının sahibi kendi ürününü satın alamaz: testi **başka bir Google hesabıyla** (lisans test kullanıcısı) yapın.
- Test satın alımları ~3 gün sonra (onaylanmazsa birkaç dakikada) iade edilir; kalıcı ürünü sıfırlamak için Play Console → Sipariş yönetimi → iade.
- Araç multimedya ekranında (Play Store yoksa) `billingReady()` hep `false`'tur; satın alma düğmesi gizlenmeli.
- Hata kodlarını cihazsız denemek için: Play Billing Lab (lisans test kullanıcısı gerekir).

### Satın alma imza doğrulaması ve yetkiler (P0-7, 2.2)

- **İmza:** Java her satın alımda `Purchase.getOriginalJson()` + `getSignature()`'ı Play Console lisans anahtarıyla (`SHA1withRSA`, `PurchaseVerifier.java`) doğrular. Anahtar `BuildConfig.PLAY_LICENSE_KEY`: derlemede `PLAY_LICENSE_KEY` ortam değişkeni (CI: GitHub secret `PLAY_LICENSE_KEY`) ya da `-PplayLicenseKey=…`. Yer: Play Console › uygulama › Para kazanma kurulumu › Lisanslama (Base64 RSA ortak anahtar; gizli değildir).
- `billing-purchased` / `billing-owned` öğelerine yeni alanlar: `verified` (bool), `verify`: `ok` | `skipped` (anahtar yok) | `failed`.
- `failed`: satın alma **onaylanmaz/tüketilmez** (Google 3 günde iade eder), yetkilere yazılmaz, `billing-purchased` (`verified:false`) + `billing-error` (`op:"verify"`, Türkçe mesaj) gelir (oturum başına token başına bir kez).
- `skipped`: eski davranış (onaylanır, yetkiye yazılır) ama `verified:false`. **JS yayında bunu kabul etmemeli** (bkz. bağlantı 7).
- **Yetkiler Java'da:** SharedPreferences `billing` › `entitlements` (token → kayıt). Play sorgusu her başarılı olduğunda (açılış, `onResume`, 15 dk, `billingOwned`) **baştan kurulur** → iade edilen/tüketilen düşer. Çevrimdışıyken son bilinen liste. Yedeğe girmez (yedek kuralları yalnızca `app_webview/`).
- `billingEntitlements()` →
  `{"owned":["premium_omur_boyu"],"unconsumed":[{"id","ids","token","orderId","type","time","verified","verify"}],"purchases":[…hepsi…],"verifyKey":true,"checked":1765500000000,"ready":true}`
  - `owned`: kalıcı (inapp) + abonelik kimlikleri; `unconsumed`: tüketilmemiş tüketilebilir satın alımlar; `verifyKey`: derlemede anahtar var mı; `checked`: Play'den son başarılı sorgu (ms, 0 = hiç).

**Sınırlar (dürüst değerlendirme):**
- Bu **sunucusuz, en iyi çaba** korumadır. Engellediği: sayfaya enjekte edilmiş sahte `AndroidOBD_onEvent('billing-purchased', …)` çağrısı (JS `billingEntitlements()`'a bakarsa), basit sahte satın alma araçlarının imzasız/yanlış imzalı JSON'u, localStorage düzenlemesi.
- Engellemediği: **köklü cihazda** kanca (Xposed/Frida) ile `Signature.verify`'ın ya da `billingEntitlements()`'ın sahte sonuç döndürmesi; APK'nın açılıp lisans anahtarı/doğrulama kodu değiştirilerek yeniden imzalanması (`minifyEnabled false` bunu kolaylaştırır); WebView içinde `billingEntitlements` sonucunun JS'te değiştirilmesi (debug APK'da `chrome://inspect`).
- **Gerçek koruma sunucu doğrulamasıdır:** Google Play Developer API `purchases.products.get` + gerçek zamanlı geliştirici bildirimleri (RTDN) ile iade takibi; Play Integrity kararı da sunucuda çözülür. Sunucu kurulunca Java token'ı sunucuya gönderir, içerik sunucunun "geçerli" yanıtıyla açılır (P2).

### Güvenlik: sunucu doğrulaması yok (risk)

- Sunucumuz olmadığı için satın alma **yalnızca cihazda** doğrulanıyor. Köklü (root) cihazlarda sahte satın alma araçları (Lucky Patcher vb.) `billing-purchased` olayını taklit edebilir veya WebView'e doğrudan `AndroidOBD_onEvent('billing-purchased', …)` çağrısı enjekte edebilir → premium/rapor ücretsiz açılabilir.
- Risk şu an kabul edilebilir: içerik cihazda üretiliyor, kayıp yalnızca gelir kaybı; kullanıcı verisine zarar yok.
- İleride önerilen:
  1. **Sunucu doğrulaması:** küçük bir uç nokta (ör. Cloud Run/Firebase Functions) `purchases.products.get` (Google Play Developer API) ile `token`ı doğrular, onaylar/tüketir; JS içeriği sunucunun "geçerli" yanıtından sonra açar. Gerçek zamanlı geliştirici bildirimleri (RTDN) ile iadeler yakalanır.
  2. **Play Integrity API:** uygulama/cihaz bütünlüğü kararını sunucuda doğrulamak (sahte/değiştirilmiş APK'yı ayırt eder).
  3. Ara çözüm (sunucusuz, zayıf): Play Console'daki lisans anahtarıyla `Purchase.getOriginalJson()` imzasını cihazda doğrulamak — köklü cihazlarda atlatılabilir. **2.2'de yapıldı** (yukarıdaki P0-7 bölümü).

## Araç başına satın alma (P2, 2.3)

Ürün sahibi kararı (12.12.2026): uygulama **Karakutu**; rapor **her araç için ayrı** 149,99 TL. Bir hesap en çok **50 farklı araç** için hak tutar. Sunucu yok (bu sürüm); kayıt cihazda.

### Play Console ürünü (👤 kullanıcı oluşturacak)

| Alan | Değer |
|---|---|
| Ürün kimliği | `arac_raporu` |
| Tür | Tek seferlik ürün (uygulama tarafında **tüketilebilir**; Java otomatik tüketir) |
| Fiyat | 149,99 TL |
| Ad / açıklama önerisi | "Araç raporu (1 araç)" / "Seçili aracın Ön Kontrol raporu; her araç için ayrı satın alınır." |

`on_kontrol_raporu`, `premium_omur_boyu`: **eskimiş**, oluşturulmayacak.

### vehKey tanımı (JS üretir)

- VIN okunabiliyorsa (Mod 09 PID 02, 17 karakter, I/O/Q yok): `VIN:<17 karakter BÜYÜK harf>` — ör. `VIN:W0L0SDL0866123456`. Boşluk/ayraç temizlenip büyük harfe çevrilmiş olmalı.
- Okunamıyorsa: `FP:<sha256hex(CALID + "|" + CVN + "|" + ECU adı)>` (Mod 09 PID 04 / 06 / 0A; okunamayan alan boş dize; hex küçük harf). Kullanıcının girdiği **plaka ayrıca** (JS'te, araç kaydında) saklanır — eşleştirme anahtarına girmez.
- **Java normalleştirmez**: vehKey olduğu gibi UTF-8 SHA-256 ile hash'lenir → 64 küçük harf hex (`vehKeyHash`). Aynı araç için JS her seferinde **birebir aynı** dizeyi üretmeli.
- JS aynı hash'i isterse: `crypto.subtle.digest('SHA-256', new TextEncoder().encode(vehKey))` → hex (küçük harf).
- Sınır: FP anahtarı yazılım güncellemesinde (CALID/CVN değişir) değişebilir → aynı araç yeni araç sayılabilir. VIN tercih edilir.

### Metotlar

| Metot | Dönüş | Açıklama |
|---|---|---|
| `billingBuyForVehicle(productId, vehKey)` | — (async) | Önce hak var mı bakar: varsa satın almayı **başlatmaz**, `billing-error` `{op:"buy",code:"ALREADY_UNLOCKED",message:"Bu araç için rapor hakkınız zaten var."}`. Yoksa Play akışı: `setObfuscatedProfileId(vehKeyHash)` + `setObfuscatedAccountId(sha256(uid))` oturum açıksa, değilse `sha256(cihaz hesap kimliği)` (bkz. "Üyelik (auth)") |
| `vehicleEntitlements()` | JSON string | `[{"vehKeyHash","productId","orderId","purchaseTime","token","consumed","verified"}]` (satın alma zamanına göre) |
| `hasVehicleEntitlement(vehKey)` | `"true"` / `"false"` | Ham vehKey verilir; Java hash'leyip bakar |

Diğer `billing-error` kodları (string): `BAD_VEHICLE` (vehKey boş), `VEHICLE_LIMIT` ("Bu hesapla en çok 50 farklı araç için rapor alınabilir."). Play hataları eskisi gibi sayısal `code`.

### Olaylar

| type | msg |
|---|---|
| `billing-vehicle-unlocked` | `{"vehKey":"<64 hex hash>","orderId","verified","verify","id","token","time"}` — hak kaydedildi. `vehKey` **hash**'tir (ham değil) |
| `billing-consumed` | `{"id","token","vehKey"}` — Java otomatik tüketti; aynı ürün başka araç için yeniden alınabilir |
| `billing-pending` | `{"id","token","vehKey"}` — ödeme bekliyor (hak yok); tamamlanınca `billing-vehicle-unlocked` |
| `billing-cancelled` / `billing-error` | eskisi gibi |

Araç satın alımları için `billing-purchased` / `billing-unconsumed` **gönderilmez** ve `billingEntitlements()` listesine **girmez** (ayrı kayıt).

### Java akışı

1. Satın alım gelir (akıştan ya da açılış/`onResume`/15 dk sorgusundan). `PENDING` → yalnızca `billing-pending`.
2. İmza `failed` → hak yok, tüketme yok (Google 3 günde iade eder), `billing-error op:"verify"` (P0-7 aynen). `skipped` → hak verilir, `verified:false`.
3. `Purchase.getAccountIdentifiers().getObfuscatedProfileId()` = vehKeyHash ile **hak kaydı** (SharedPreferences `billing` › `vehicleEntitlements`, `commit()` ile diske yazılır). Kayıt yazılamazsa **tüketilmez**.
4. `billing-vehicle-unlocked` (kayıt yeniyse ya da akıştan geldiyse; sonraki açılışlarda tekrar gönderilmez).
5. **Sonra** `consumeAsync`. Başarılı (ya da `ITEM_NOT_OWNED` = zaten tüketilmiş) → `consumed:true` + `billing-consumed`. Başarısız → `billing-error op:"consume"`; kayıt `consumed:false` kalır, Play satın alımı bir sonraki açılışta yine döndürür → hak kaydı **zaten var mı** bakılır (çift kayıt/olay yok) → yeniden tüketilir.
6. Play'in artık döndürmediği `consumed:false` kayıtlar `consumed:true` işaretlenir (başka yerde tüketilmiş / iade). İade edilen hak cihazda **silinmez** (sunucusuz sınır).

- Hesap kimliği (üyelik): oturum açıksa Play'e `sha256(Firebase uid)` gider; oturum yoksa cihazda ilk açılışta bir kez üretilen rastgele 128 bit (prefs `accountId`) kimliğinin SHA-256'sı (eski davranış). Her satın almada yeniden okunur. Seçim: `AuthLogic.accountIdHash(uid, cihazKimliği)`.
- `ITEM_ALREADY_OWNED` (tüketilmemiş eski satın alım varken yeni araç için alma): Java eski satın alımı bulup **kendi aracı** için kaydeder/tüketir ve `billing-vehicle-unlocked` (o aracın hash'iyle) gönderir. JS gelen `vehKey`'i seçili aracın hash'iyle karşılaştırmalı; farklıysa "Önceki satın alma tamamlandı, yeniden deneyin" demeli.
- Birim testleri: `android/app/src/test/java/app/corsaobd/VehicleBillingTest.java` (hash, hak kaydı, ALREADY_UNLOCKED, 50 sınırı, consume sırası/yeniden deneme). CI `testDebugUnitTest` çalıştırır. Mantık `VehicleBilling.java` + `VehicleEntitlementStore.java` + `VehicleKeys.java` (Play'den bağımsız).

### Sınır: yeniden kurulum / cihaz değişimi (önemli)

- Tüketilmiş satın alımlar Play'den **geri gelmez** (`queryPurchasesAsync` yalnızca tüketilmemişleri döndürür). Uygulama silinip kurulursa, verisi temizlenirse ya da yeni telefona geçilirse **araç hakları kaybolur** (prefs yedeğe girmez: yedek kuralları yalnızca `app_webview/`). `queryPurchaseHistory` PBL 8'de kaldırıldı.
- Geçici destek yolu: kullanıcı `orderId` (rapor/PDF'te yazılı) ile başvurur → Play Console › Sipariş yönetimi'nden doğrulanır (elle).
- **Çözüm: üyelik + sunucu kaydı.** Satın alma token'ı + `obfuscatedAccountId` (üyelik kimliği hash'i) + `vehKeyHash` sunucuya gönderilir; sunucu Play Developer API `purchases.products.get` ile doğrular, kaydeder, gerekirse tüketir; RTDN ile iadeleri düşer. Uygulama açılışta hakları sunucudan çeker (çok cihaz, yeniden kurulum, iade). Bu yapılınca cihazdaki kayıt yalnızca önbellek olur.
- Aynı nedenle yerel kayıt köklü cihazda değiştirilebilir (P0-7 sınırları geçerli).

### index.html'de yapılacak bağlantı (PM)

`web/index.html`'ye bu ajan dokunmadı. Bağlanacaklar:

```js
const A = window.AndroidOBD;
const URUN = 'arac_raporu';
// 1) vehKey üret (bağlantı + Mod 09 okuması sonrası):
async function aracAnahtari(vin, calid, cvn, ecuAdi) {
  const v = (vin || '').replace(/[^A-Za-z0-9]/g, '').toUpperCase();
  if (/^[A-HJ-NPR-Z0-9]{17}$/.test(v)) return 'VIN:' + v;
  const fp = [calid || '', cvn || '', ecuAdi || ''].join('|');
  const d = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(fp));
  return 'FP:' + [...new Uint8Array(d)].map(b => b.toString(16).padStart(2, '0')).join('');
}
async function hashHex(s) { const d = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(s));
  return [...new Uint8Array(d)].map(b => b.toString(16).padStart(2, '0')).join(''); }
//    FP: kullanıcıdan plaka iste, araç kaydında (IDB) vehKey ile birlikte sakla.

// 2) Rapor kilidi: localStorage değil Java'ya sor
const acik = A && A.hasVehicleEntitlement && A.hasVehicleEntitlement(vehKey) === 'true';

// 3) Fiyat: BRIDGE.on('billing-ready', d => d === 'true' && A.billingProducts('["arac_raporu"]', 'consumable'));
//    billing-products → "Raporu al – ₺149,99" (price alanı; sabit yazmayın)

// 4) Satın al:
A.billingBuyForVehicle(URUN, vehKey);

// 5) Olaylar (tek dağıtıcı BRIDGE üzerinden):
BRIDGE.on('billing-vehicle-unlocked', async m => { const d = JSON.parse(m);
  if (!(d.verified || (d.verify === 'skipped' && TEST_SURUMU))) return;
  if (d.vehKey === await hashHex(vehKey)) raporuAc(d.orderId);       // orderId rapora/PDF'e yazılsın
  else bilgi('Önceki satın alma tamamlandı. Bu araç için yeniden deneyin.'); });
BRIDGE.on('billing-pending', () => bilgi('Ödemeniz onay bekliyor. Tamamlanınca rapor açılacak.'));
BRIDGE.on('billing-error', m => { const d = JSON.parse(m);
  if (d.code === 'ALREADY_UNLOCKED') raporuAc(); else if (d.op !== 'consume') bilgi(d.message); });
//    op:"consume" hatası kullanıcıya gösterilmeyebilir: hak kayıtlı, Java sonraki açılışta yeniden tüketir.

// 6) Araç listesi / "Raporlarım": JSON.parse(A.vehicleEntitlements()) → vehKeyHash ile araç kaydını eşle.
// 7) Eski kimlikler (on_kontrol_raporu, premium_omur_boyu) ve billingSetConsumables çağrısı kaldırılsın.
// 8) Metinlerde "Corsa OBD" → "Karakutu" (BRAND sabiti); fgStart metni "Araç verisi okunuyor — Karakutu".
// 9) Satın alma ekranına not: "Uygulamayı silerseniz ya da telefon değiştirirseniz satın alınmış araç hakları
//    bu sürümde geri gelmez; destek için sipariş numaranızı (GPA.…) saklayın." (üyelik gelene kadar)
```

### Kimlik değişikliği (2.3)

- `applicationId`: `app.corsaobd` → **`app.karakutu`**. Java paketi/namespace `app.corsaobd` kaldı. FileProvider yetkisi `${applicationId}.files` (kod `getPackageName()` kullanıyor).
- **applicationId Play'e ilk yüklemeden sonra değiştirilemez.** Eski `app.corsaobd` APK'sı kuruluysa yeni sürüm **ayrı uygulama** olarak kurulur (veri taşınmaz). Play'de `app.corsaobd` ile uygulama oluşturulduysa yeni uygulama kaydı gerekir.
- Uygulama adı `res/values/strings.xml` › `app_name` = "Karakutu". Sürüm 2.3 (24). CI çıktıları `Karakutu-2.3-debug.apk`, `Karakutu-2.3-<imzali|imzasiz>.aab`.

## Yaşam döngüsü, geri tuşu, çökme (P0-9, 2.2)

- **`configChanges`:** `uiMode|orientation|screenSize|smallestScreenSize|screenLayout|keyboardHidden|keyboard|navigation|density|fontScale`. Araç ekranında gece/gündüz (tema) geçişi, döndürme, yazı boyutu/ekran yoğunluğu değişimi Activity'yi **yeniden kurmaz** → WebView, bağlantı ve süren test korunur. Tema değişimini JS `matchMedia('(prefers-color-scheme: dark)')` `change` olayıyla görür.
- **Geri tuşu:** `android:enableOnBackInvokedCallback="true"`; Android 13+ `OnBackInvokedCallback`, öncesinde `onBackPressed`. Sıra: WebView geçmişi (ör. `site/kosullar.html`) → JS `back` olayı (işleyici `true` döndürürse biter) → `moveTaskToBack(true)` (uygulama kapanmaz).
- **Renderer çökmesi:** `WebViewClient.onRenderProcessGone` → `true` (uygulama çökmez), WebView yeniden kurulur, `renderer-restarted` olayı. `setAllowContentAccess(false)` (denetim 4c).
- `saveFile`/`saveBase64` dosya adı temizlenir (`/ \ : * ? " < > |` ve kontrol karakterleri `_`, baştaki noktalar atılır) — API < 29'da klasör dışına yazma kapandı.

## Ön plan hizmeti (P0-10, 2.2)

- `ObdService` (`foregroundServiceType="connectedDevice"`, `stopWithTask="true"`, `START_NOT_STICKY`): iş yapmaz, yalnızca süreci ön planda tutar; bağlantı `MainActivity`'dedir.
- Bildirim kanalı "Araç bağlantısı" (düşük önem, sessiz). Bildirime dokununca uygulama öne gelir.
- İzinler: `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_CONNECTED_DEVICE`, `CHANGE_NETWORK_STATE` (Android 14+ connectedDevice önkoşulu; normal izin — BT izni verilmeden Wi-Fi/USB ile bağlanılsa da hizmet başlar), `POST_NOTIFICATIONS` (Android 13+, çalışma zamanı; `fgStart` ilk çağrıldığında oturum başına bir kez).
- `fgStart` uygulama **ön plandayken** çağrılmalı (Android 12+ arka plandan başlatma yasağı; aksi halde `fg` olayı `error: …`).
- Kullanıcı uygulamayı son uygulamalardan kaydırırsa hizmet de durur; `exit()` ve `onDestroy` hizmeti durdurur.

## Üyelik (auth)

Üyelik zorunlu olacak: **Google ile giriş** + **Firebase Auth**. Google, WebView içinde OAuth girişini engeller → giriş **yerel** (Android Credential Manager, "Sign in with Google" penceresi), sonuç köprüyle JS'e gelir.
Java: `AuthBridge.java` (Credential Manager + Firebase), `AuthLogic.java` (saf mantık, birim testli: `AuthLogicTest.java`). Kütüphaneler: `firebase-bom:33.7.0` › `firebase-auth`, `androidx.credentials:credentials(-play-services-auth):1.3.0`, `googleid:1.1.1`.

### Metotlar

| Metot | Dönüş | Açıklama |
|---|---|---|
| `authSignIn()` | — (async) | Google hesap seçme penceresi → Google idToken → `FirebaseAuth.signInWithCredential`. Sonuç `auth-signed-in` ya da `auth-error` |
| `authSignOut()` | — (async) | Firebase oturumunu kapatır + Credential Manager durumunu temizler (sonraki girişte hesap yeniden sorulur) → `auth-signed-out` |
| `authState()` | JSON string (eşzamanlı) | `{"signedIn":true,"uid":"…","email":"…","displayName":"…","configured":true}`. Oturum yoksa `signedIn:false`, diğer alanlar `""`. `configured`: derlemede Firebase + Web client ID var mı |
| `authDeleteAccount()` | — (async) | Firebase kullanıcısını siler (Play kuralı: uygulama içinden hesap silme). Son giriş eskiyse Google penceresi yeniden açılır (yeniden doğrulama) → `auth-deleted` / `auth-error` |

Firebase oturumu kalıcıdır: uygulama yeniden açılınca `authState()` doğrudan `signedIn:true` döner (yeniden giriş gerekmez).

### Olaylar (`AndroidOBD_onEvent(type, msg)`; msg JSON string)

| type | msg |
|---|---|
| `auth-signed-in` | `authState()` ile aynı JSON |
| `auth-signed-out` | `{"uid":"<kapanan uid>"}` |
| `auth-deleted` | `{"uid":"<silinen uid>"}` — hesap silindi, oturum kapandı |
| `auth-error` | `{"op","code","message","debug?"}` — `op`: `signIn` \| `signOut` \| `delete`; `message` Türkçe, gösterilebilir |

`auth-error` kodları:

| code | Anlam |
|---|---|
| `NOT_CONFIGURED` | Derlemede `google-services.json` ya da Web client ID yok (Firebase projesi kurulmadan önceki her derleme). JS: giriş ekranında "Üyelik yakında" / test modunda girişsiz devam |
| `CANCELLED` | Kullanıcı pencereyi kapattı (sessizce geçilebilir) |
| `NO_CREDENTIAL` | Cihazda Google hesabı yok (araç ekranı / Play'siz cihaz olabilir) |
| `BAD_CREDENTIAL` | Google yanıtı okunamadı |
| `NETWORK` | İnternet yok |
| `FIREBASE` | Firebase isteği reddetti (ör. SHA parmak izi eksik, Google sağlayıcısı kapalı, hesap devre dışı) |
| `NOT_SIGNED_IN` | `authDeleteAccount()` oturum yokken çağrıldı |
| `BUSY` | Önceki giriş/silme sürüyor |
| `UNKNOWN` | Diğer (`debug` alanında istisna sınıfı) |

### Satın almaya etkisi

- Oturum açıksa `billingBuyForVehicle` Play'e `setObfuscatedAccountId(sha256(uid))` gönderir; oturum yoksa eskisi gibi cihaz kimliğinin hash'i. Sunucu doğrulaması gelince satın alma → hesap eşlemesi bununla yapılacak.
- Araç hakları hâlâ **cihazda** tutulur (hesaba bağlı sunucu kaydı ayrı iş: Firestore + Cloud Functions).

### index.html'de yapılacak bağlantı (PM)

`web/index.html`'ye bu ajan dokunmadı.

```js
const A = window.AndroidOBD;
const st = A && A.authState ? JSON.parse(A.authState()) : null;
// 1) Açılış: st && st.configured && !st.signedIn → giriş ekranı (zorunlu üyelik). st.configured false → girişsiz devam (geçiş dönemi).
// 2) "Google ile giriş yap" düğmesi (Google marka kurallarına uygun düğme): A.authSignIn();
BRIDGE.on('auth-signed-in', m => { const u = JSON.parse(m); oturumAc(u); });
BRIDGE.on('auth-signed-out', () => girisEkrani());
BRIDGE.on('auth-deleted', () => { yerelVeriyiTemizle(); girisEkrani(); toast('Hesabınız silindi.'); });
BRIDGE.on('auth-error', m => { const d = JSON.parse(m); if (d.code !== 'CANCELLED') bilgi(d.message); });
// 3) Ayarlar > Hesap: e-posta/ad gösterimi, "Çıkış yap" → A.authSignOut(),
//    "Hesabı sil" → onay penceresi ("Hesabınız ve buluttaki verileriniz kalıcı olarak silinir") → A.authDeleteAccount()
// 4) Tarayıcı/iPhone (köprü yok): üyelik yok; mevcut davranış.
```

### Ürün sahibinin yapacakları (👤 adım adım)

1. **Firebase projesi:** https://console.firebase.google.com › "Proje ekle" › ad: `Karakutu` (Google Analytics isteğe bağlı; kapalı bırakılabilir).
2. **Android uygulaması ekle:** Proje genel bakış › Android simgesi › paket adı **`app.karakutu`** (tam olarak bu; `app.corsaobd` değil) › takma ad `Karakutu`.
3. **SHA parmak izleri** (Proje ayarları › Genel › Android uygulaması › "Parmak izi ekle"):
   - Yükleme (upload) anahtarı SHA-256: `63:75:CD:37:44:F9:73:D0:05:7F:F6:61:B3:94:A3:7D:89:16:5A:70:F3:C1:D2:44:A2:EB:26:2F:BE:A0:E3:1E`
   - Aynı anahtarın **SHA-1**'i de eklenmeli (Google girişi SHA-1 ister): `keytool -list -v -keystore upload.jks -alias <alias>` çıktısındaki "SHA1" satırı.
   - **Play App Signing anahtarı:** Play'e ilk AAB yüklendikten sonra Play Console › uygulama › Test ve yayınla › Kurulum › Uygulama imzalama › "Uygulama imzalama anahtarı sertifikası"ndaki **SHA-1 ve SHA-256** Firebase'e eklenmeli. Play'den kurulan uygulama bu anahtarla imzalı olduğundan, eklenmezse Play sürümünde giriş `FIREBASE`/`UNKNOWN` (`DEVELOPER_ERROR`) hatası verir.
   - Debug APK ile denemek için debug anahtarının SHA-1'i de eklenebilir (CI'daki debug anahtarı her çalıştırmada değişebilir; asıl deneme imzalı AAB / iç test kanalıyla).
4. **Google girişini etkinleştir:** Firebase › Authentication › "Başlayın" › Sign-in method › **Google** › Etkinleştir › proje destek e-postası seç › Kaydet.
5. **google-services.json indir:** Proje ayarları › Genel › Android uygulaması › `google-services.json` (parmak izleri eklendikten **sonra** indirin; Web client ID içinde gelir).
6. **GitHub secret (dosya):** `base64 -w0 google-services.json` (macOS: `base64 -i google-services.json`) çıktısını GitHub › depo › Settings › Secrets and variables › Actions › New repository secret › ad **`GOOGLE_SERVICES_JSON_B64`**. Dosyayı depoya koymayın (`android/.gitignore`).
7. **GitHub secret (Web client ID):** Firebase › Authentication › Sign-in method › Google › "Web SDK yapılandırması" › **Web istemci kimliği** (`…apps.googleusercontent.com`) → secret **`GOOGLE_WEB_CLIENT_ID`**. (İsteğe bağlı: boşsa `google-services.json` içindeki `default_web_client_id` kullanılır; ama açıkça vermek daha güvenli.)
8. **OAuth izin ekranı:** Google Cloud Console (aynı proje) › APIs & Services › OAuth consent screen › uygulama adı Karakutu, destek e-postası, gizlilik politikası adresi (`site/gizlilik.html`'in yayındaki adresi), "Production" yayın durumu.
9. **Firestore (bulut kayıt gelince):** Firestore Database › Oluştur › konum `europe-west` (ör. `eur3`) › kurallar: `docs/firebase/firestore.rules` içeriği yapıştırılır › Yayınla.
10. **Play Console:** Uygulama içeriği › Veri güvenliği formunda "e-posta adresi, ad, kullanıcı kimliği — hesap yönetimi" beyan edilir; "Hesap silme" bölümüne uygulama içi yol (Ayarlar › Hesap › Hesabı sil) **ve** web'den silme talebi adresi (zorunlu) girilir.
11. Yeni derleme (v2'ye push) → CI loglarında "Firebase projesi: …" satırı görülmeli; `authState().configured` `true` olmalı.

### Sınırlar / yapılacaklar

- **Hesap silme yalnızca Firebase Auth kullanıcısını siler.** Firestore'a veri yazılmaya başlandığında `users/{uid}` altındaki belgeler de silinmeli: Firebase "Delete User Data" eklentisi ya da `auth.user().onDelete` Cloud Function (önerilen; istemciden silme yarıda kalabilir).
- Araç ekranı / Play hizmetleri olmayan cihazda giriş çalışmaz (`NO_CREDENTIAL`/`UNKNOWN`) → zorunlu üyelik bu cihazlarda uygulamayı kilitler; JS'te istisna (ör. girişsiz salt okuma modu) kararı ürün sahibinde.
- Firebase oturumu değişince (başka hesap) cihazdaki araç hakları **aynı kalır** (cihaz kaydı hesaba bağlı değil; sunucu kaydı gelene kadar).
- Firestore kuralları taslağı: `docs/firebase/firestore.rules` (kullanıcı yalnızca kendi `users/{uid}/vehicles/*` belgelerini okur/yazar; geri kalan her şey kapalı).
