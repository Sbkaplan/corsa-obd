package app.corsaobd;

import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;

/**
 * P0-7: Play satın alma imzasının cihazda doğrulanması (Google'ın örnek "Security.verifyPurchase" mantığı).
 * Play, satın alma JSON'unu (Purchase.getOriginalJson) uygulamanın lisans anahtarının özel yarısıyla
 * SHA1withRSA imzalar; ortak yarı Play Console > Para kazanma kurulumu > Lisanslama'dadır
 * (BuildConfig.PLAY_LICENSE_KEY).
 *
 * Sınır: sunucusuz, en iyi çaba. Değiştirilmiş APK (anahtar/kod değiştirilir) ya da köklü cihazda
 * kanca (hook) ile atlatılabilir. Gerçek koruma sunucu doğrulamasıdır (purchases.products.get).
 */
final class PurchaseVerifier {

    /** Doğrulama sonucu: "ok" | "skipped" (anahtar yok) | "failed". */
    static final String OK = "ok", SKIPPED = "skipped", FAILED = "failed";

    private final PublicKey key;
    private final boolean configured;

    PurchaseVerifier(String base64Key) {
        PublicKey k = null;
        boolean conf = base64Key != null && !base64Key.trim().isEmpty();
        if (conf) {
            try {
                byte[] der = Base64.decode(base64Key.trim(), Base64.DEFAULT);
                k = KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(der));
            } catch (Exception e) {
                // Anahtar bozuk: "yapılandırılmış ama geçersiz" → her satın alma failed (sessizce geçirmek yerine).
                android.util.Log.e("satin-alma", "PLAY_LICENSE_KEY çözülemedi: " + e);
            }
        }
        this.key = k;
        this.configured = conf;
    }

    /** Lisans anahtarı derlemeye konmuş mu. */
    boolean configured() {
        return configured;
    }

    String verify(String signedData, String signature) {
        if (!configured) return SKIPPED;
        if (key == null || signedData == null || signedData.isEmpty() || signature == null || signature.isEmpty()) {
            return FAILED;
        }
        try {
            byte[] sig = Base64.decode(signature, Base64.DEFAULT);
            Signature s = Signature.getInstance("SHA1withRSA");
            s.initVerify(key);
            s.update(signedData.getBytes(StandardCharsets.UTF_8));
            return s.verify(sig) ? OK : FAILED;
        } catch (Exception e) {
            return FAILED;
        }
    }
}
