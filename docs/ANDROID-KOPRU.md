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

## Olaylar (`AndroidOBD_onEvent`)

| type | msg |
|---|---|
| `perm` | izin sonucu; BT: msg `ok` / `denied`, USB: msg `usb` (izin verildi; bağlantı kendiliğinden sürer). USB izni reddedilirse `error` gelir |
| `open` | bağlantı açıldı; msg = `bt` / `wifi` / `usb` |
| `error` | bağlanamadı; msg = Türkçe açıklama |
| `closed` | bağlantı koptu; msg = sebep |
| `usb-attached` | bir USB seri cihaz takıldı; msg = cihaz `id` (ör. `6790:29987:/dev/bus/usb/001/002`) |

Klasik BT ve Wi-Fi koptuğunda Java tarafı **otomatik yeniden bağlanmaz**; JS `closed` olayını alıp kararı verir (yeniden bağlanma JS'te).
