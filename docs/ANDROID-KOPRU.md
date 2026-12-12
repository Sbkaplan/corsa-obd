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
| `exit()` | — | (A3) Bağlantıyı kapatır, uygulamayı kapatır (`finishAndRemoveTask`: son uygulamalar listesinden de kalkar) |

## Olaylar (`AndroidOBD_onEvent`)

| type | msg |
|---|---|
| `perm` | izin sonucu; BT: msg `ok` / `denied`, USB: msg `usb` (izin verildi; bağlantı kendiliğinden sürer). USB izni reddedilirse `error` gelir |
| `open` | bağlantı açıldı; msg = `bt` / `wifi` / `usb` |
| `error` | bağlanamadı; msg = Türkçe açıklama |
| `closed` | bağlantı koptu; msg = sebep |
| `usb-attached` | bir USB seri cihaz takıldı; msg = cihaz `id` (ör. `6790:29987:/dev/bus/usb/001/002`) |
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

Google Play Faturalandırma (uygulama içi satın alma). Java: `android/app/src/main/java/app/corsaobd/BillingBridge.java`, kütüphane `com.android.billingclient:billing:9.1.0` (`com.android.vending.BILLING` izni kütüphaneyle gelir). **Ürün kimlikleri Java'da sabit değildir; JS verir.**

### Ürün türleri (`type` parametresi)

| type | Play Console'daki karşılığı | Java ne yapar |
|---|---|---|
| `inapp` | Tek seferlik ürün, **kalıcı kilit** (ör. `premium_omur_boyu`) | Satın alınınca **otomatik onaylar** (acknowledge) |
| `consumable` | Tek seferlik ürün, **tüketilebilir** (ör. `on_kontrol_raporu`) | Onaylamaz; JS içeriği verip `billingConsume(token)` çağırır (consume = onay) |
| `subs` | Abonelik (şimdilik yok) | Otomatik onaylar; ilk teklifin `offerToken`ı ile satın alır |

- Play'de tüketilebilir/kalıcı ayrımı yoktur; ikisi de "tek seferlik ürün"dür. Ayrımı uygulama yapar. Java bunu bilmek için tüketilebilir kimlikleri kalıcı olarak saklar (SharedPreferences): `type:"consumable"` ile çağrılan her kimlik ya da `billingSetConsumables(...)` listesi.
- **Önemli:** uygulama açılır açılmaz (ilk satın alımdan önce) `billingSetConsumables('["on_kontrol_raporu"]')` çağırın. Aksi halde bilinmeyen kimlik **kalıcı** sayılır ve otomatik onaylanır (onaylı ürün yine tüketilebilir, ama `ack:true` gelir).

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

### Örnek JS akışı (ön kontrol raporu)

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
- Uygulamanın **en az bir sürümü bir test kanalına (iç test yeterli) yüklenmiş** olmalı; ürün sayfası ancak AAB'de BILLING izni görülünce açılır. Gerçek kullanıcı denemesi için uygulama Play'den (iç test bağlantısıyla) yüklenmelidir; `applicationId` (`app.corsaobd`) ve sürüm kodu Play'dekiyle uyumlu olmalı.
- **Lisans test kullanıcıları** (Play Console → Ayarlar → Lisans testi) gerçek para ödemeden test kartlarıyla alır: "Her zaman onaylanan test kartı", "Her zaman reddedilen test kartı", "Yavaş test kartı (birkaç dk sonra onaylanır/reddedilir)" → PENDING akışı bununla denenir. Google'a göre lisans test kullanıcıları imzası farklı (debug, yandan yüklenmiş) derlemelerde de satın alabilir; yine de ilk denemeyi iç test kanalından yapın.
- Geliştirici hesabının sahibi kendi ürününü satın alamaz: testi **başka bir Google hesabıyla** (lisans test kullanıcısı) yapın.
- Test satın alımları ~3 gün sonra (onaylanmazsa birkaç dakikada) iade edilir; kalıcı ürünü sıfırlamak için Play Console → Sipariş yönetimi → iade.
- Araç multimedya ekranında (Play Store yoksa) `billingReady()` hep `false`'tur; satın alma düğmesi gizlenmeli.
- Hata kodlarını cihazsız denemek için: Play Billing Lab (lisans test kullanıcısı gerekir).

### Güvenlik: sunucu doğrulaması yok (risk)

- Sunucumuz olmadığı için satın alma **yalnızca cihazda** doğrulanıyor. Köklü (root) cihazlarda sahte satın alma araçları (Lucky Patcher vb.) `billing-purchased` olayını taklit edebilir veya WebView'e doğrudan `AndroidOBD_onEvent('billing-purchased', …)` çağrısı enjekte edebilir → premium/rapor ücretsiz açılabilir.
- Risk şu an kabul edilebilir: içerik cihazda üretiliyor, kayıp yalnızca gelir kaybı; kullanıcı verisine zarar yok.
- İleride önerilen:
  1. **Sunucu doğrulaması:** küçük bir uç nokta (ör. Cloud Run/Firebase Functions) `purchases.products.get` (Google Play Developer API) ile `token`ı doğrular, onaylar/tüketir; JS içeriği sunucunun "geçerli" yanıtından sonra açar. Gerçek zamanlı geliştirici bildirimleri (RTDN) ile iadeler yakalanır.
  2. **Play Integrity API:** uygulama/cihaz bütünlüğü kararını sunucuda doğrulamak (sahte/değiştirilmiş APK'yı ayırt eder).
  3. Ara çözüm (sunucusuz, zayıf): Play Console'daki lisans anahtarıyla `Purchase.getOriginalJson()` imzasını cihazda doğrulamak — köklü cihazlarda atlatılabilir.
