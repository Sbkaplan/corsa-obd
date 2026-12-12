package app.corsaobd;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * P2: araç anahtarı (vehKey) yardımcıları. Android bağımlılığı yok (JVM birim testinde çalışır).
 *
 * vehKey JS'te üretilir (docs/ANDROID-KOPRU.md › "Araç başına satın alma"):
 *   VIN okunabiliyorsa  "VIN:<17 karakter büyük harf>"
 *   okunamıyorsa        "FP:<CALID|CVN|ECU adı birleşiminin SHA-256'sı>"
 * Java vehKey'i OLDUĞU GİBİ (kırpma/büyütme yok) UTF-8 SHA-256 ile hash'ler → 64 küçük harf hex.
 * Bu değer Play'e obfuscatedProfileId olarak gider (Play sınırı 64 karakter) ve hak kaydının anahtarıdır.
 */
final class VehicleKeys {

    private VehicleKeys() { }

    /** SHA-256(UTF-8) → 64 küçük harf hex. */
    static String sha256Hex(String s) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
            StringBuilder b = new StringBuilder(64);
            for (byte x : d) {
                b.append(Character.forDigit((x >> 4) & 0xF, 16)).append(Character.forDigit(x & 0xF, 16));
            }
            return b.toString();
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 yok", e);
        }
    }

    /** vehKey geçerli mi (boş / yalnızca boşluk değil, makul uzunlukta). */
    static boolean valid(String vehKey) {
        return vehKey != null && !vehKey.trim().isEmpty() && vehKey.length() <= 512;
    }

    /** vehKey → hak anahtarı (ilk 64 hex = tamamı; Play obfuscatedProfileId sınırı 64). Geçersizse null. */
    static String hash(String vehKey) {
        if (!valid(vehKey)) return null;
        String h = sha256Hex(vehKey);
        return h.length() > 64 ? h.substring(0, 64) : h;
    }

    /** Zaten hash'lenmiş değer mi (64 küçük harf hex). */
    static boolean isHash(String s) {
        return s != null && s.matches("[0-9a-f]{64}");
    }
}
