# Play görselleri

- `ekran-1…6.png` (1080×1920), `ozellik-gorseli.png` (1024×500), `ikon-512.png`; ham ekran görüntüleri `ham/`. Test modunda sahte araçla alındı (üstte "TEST" etiketi).
- Sitedeki küçük kopyalar: `web/site/img/*.webp`.

## ⚠️ Yeniden üretilecek (L2, Aralık 2026)

**Neden:** başlık ve uygulama içi terimler değişti (ekspertiz yönetmeliği taslağı riski — `docs/hukuk/ekspertiz-yonetmeligi-analizi.md`).

- Görsellerdeki başlıklar `docs/magaza/magaza-metinleri.md` §7'deki yeni başlıklarla yeniden yazılacak (özellikle #4 "Sürüşte verileri kendiliğinden okur", #5 "Veri değerlendirme skoru · Ekspertiz raporu değildir").
- Uygulama içi ekranlarda "Ekspertiz" kelimesi görünmemeli. Yeni terimler:
  - sekme: **Ön Kontrol**
  - rapor: **Araç Veri Değerlendirmesi**
  - skor: **Veri değerlendirme skoru**
  - "Ekspertiz raporu değildir" uyarısı rapor ekranında görünmeli.
- Ham görüntüler, `web/index.html` bu terimlerle güncellendikten **sonra** yeniden alınmalı (uygulama-gelistirici / PM). Şu anki `ekran-4.png`, `ekran-5.png`, `ozellik-gorseli.png` ve `web/site/img/ekran-eksp-rapor.webp` eski terimleri içerebilir.
- Ürün adı kesinleşince (K1) adı içeren görseller de yenilenecek. "CepEkspertiz" ve benzeri ad kullanılmayacak.
