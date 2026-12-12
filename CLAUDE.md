# Corsa OBD v2 — ekip kuralları

Bu klasör `Sbkaplan/corsa-obd` deposunun **`v2` dalıdır** (git worktree: `/home/claude/corsa-obd-v2`).
Canlı sürüm `main` dalıdır ve `/home/claude/corsa-obd-git` klasöründedir: **ona dokunma, main'e push etme, main'e birleştirme yapma.** Birleştirme yalnızca kullanıcı onayıyla, proje yöneticisi tarafından yapılır.

## Dosya yapısı
- `web/index.html` — tek dosyalık uygulama (OBD, ekspertiz, kayıt, yakıt…). Dev dosya; değiştirmeden önce ilgili bölümü `grep -n` ile bul.
- `web/arac-veritabani.js` — araç veritabanı.
- `web/site/` — tanıtım sitesi ve yasal sayfalar (v2'de eklenir).
- `android/` — WebView kabuğu; `MainActivity.java` JS köprüsü. Sözleşme: `docs/ANDROID-KOPRU.md`.
- `docs/YOL-HARITASI.md` — yol haritası. `docs/GOREVLER.md` — görev panosu (durumları burada güncelle).
- `.claude/agents/` — ekip rolleri.

## Çalışma kuralları
- Kullanıcı Türkçe konuşur; arayüz metinleri Türkçe, İngilizce çevirisi `index.html` içindeki `EN` haritasına eklenir.
- Kullanıcıya giden metinler: kısa, maddeli bölümler; uzun düz metin yok.
- `rm -rf` yok. Paket kurma yok (ağ kapalı). Android derlemesi yerelde yapılamaz: `v2` dalına push edip GitHub Actions sonucuna bak (`gh run list --branch v2`, `gh run view <id> --log-failed`).
- Push: `git -C /home/claude/corsa-obd-v2 -c push.negotiate=true push origin v2`
- Commit mesajı sonuna:
  ```
  Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>
  Claude-Session: https://claude.ai/code/session_01ETMBwabsU11WW47vvCePqz
  ```
- `index.html` sözdizimi kontrolü (her değişiklikten sonra):
  `node -e "const h=require('fs').readFileSync('web/index.html','utf8');const re=/<script(?: id=\"[^\"]*\")?>([\s\S]*?)<\/script>/g;let m;while(m=re.exec(h)){try{new Function(m[1])}catch(e){console.log(e.message)}}"`
- Tarayıcı testi: Playwright (python) kurulu; `file:///home/claude/corsa-obd-v2/web/index.html?test-demo` sahte araçla açılır (`#cbtn` bağlan).
- Bir dosyayı aynı anda iki ajan düzenlemez: görev panosundaki "dosya sahipliği"ne uy.
