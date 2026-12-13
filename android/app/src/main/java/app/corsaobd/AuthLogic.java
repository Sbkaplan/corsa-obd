package app.corsaobd;

import org.json.JSONObject;

/**
 * Üyelik (Google ile giriş + Firebase Auth) için saf mantık. Android / Firebase bağımlılığı yok:
 * JVM birim testleri bunu dener (AuthLogicTest). Android tarafı: AuthBridge.
 */
final class AuthLogic {

    private AuthLogic() { }

    /** auth-error kodları (JS'e string olarak gider). */
    static final String NOT_CONFIGURED = "NOT_CONFIGURED";
    static final String CANCELLED = "CANCELLED";
    static final String NO_CREDENTIAL = "NO_CREDENTIAL";
    static final String BAD_CREDENTIAL = "BAD_CREDENTIAL";
    static final String NETWORK = "NETWORK";
    static final String FIREBASE = "FIREBASE";
    static final String NOT_SIGNED_IN = "NOT_SIGNED_IN";
    static final String BUSY = "BUSY";
    static final String UNKNOWN = "UNKNOWN";

    /**
     * Play obfuscatedAccountId: oturum açıksa sha256(uid), değilse sha256(cihaz kimliği) (eski davranış).
     * İkisi de boşsa null (Play'e hesap kimliği gönderilmez).
     */
    static String accountIdHash(String uid, String deviceId) {
        if (uid != null && !uid.trim().isEmpty()) return VehicleKeys.sha256Hex(uid.trim());
        if (deviceId != null && !deviceId.isEmpty()) return VehicleKeys.sha256Hex(deviceId);
        return null;
    }

    /** Web istemci kimliği: önce BuildConfig (secret GOOGLE_WEB_CLIENT_ID), yoksa google-services.json'dan üretilen kaynak. */
    static String chooseWebClientId(String buildConfigValue, String resourceValue) {
        String a = buildConfigValue == null ? "" : buildConfigValue.trim();
        if (!a.isEmpty()) return a;
        String b = resourceValue == null ? "" : resourceValue.trim();
        return b;
    }

    /**
     * Yapılandırma eksik mi. Dönüş null = hazır; aksi halde NOT_CONFIGURED.
     * @param firebaseReady FirebaseApp başlatıldı mı (google-services.json derlemeye girdi mi)
     */
    static String configError(boolean firebaseReady, String webClientId) {
        if (!firebaseReady) return NOT_CONFIGURED;
        if (webClientId == null || webClientId.trim().isEmpty()) return NOT_CONFIGURED;
        return null;
    }

    /** Kullanıcıya gösterilebilir Türkçe mesaj. */
    static String message(String code) {
        if (code == null) code = UNKNOWN;
        switch (code) {
            case NOT_CONFIGURED: return "Üyelik bu sürümde henüz yapılandırılmadı.";
            case CANCELLED: return "Giriş iptal edildi.";
            case NO_CREDENTIAL: return "Cihazda Google hesabı bulunamadı. Ayarlar'dan bir Google hesabı ekleyin.";
            case BAD_CREDENTIAL: return "Google hesabı bilgisi okunamadı. Yeniden deneyin.";
            case NETWORK: return "İnternet bağlantısı yok ya da zayıf. Bağlantıyı kontrol edip yeniden deneyin.";
            case FIREBASE: return "Giriş sunucusu isteği reddetti. Daha sonra yeniden deneyin.";
            case NOT_SIGNED_IN: return "Oturum açık değil.";
            case BUSY: return "Önceki işlem sürüyor.";
            default: return "Giriş yapılamadı. Yeniden deneyin.";
        }
    }

    /**
     * Credential Manager / Firebase istisna sınıf adından hata kodu (sınıf adıyla eşleşir ki
     * test Android kütüphanesi olmadan çalışsın).
     */
    static String errorCode(String exceptionClassName) {
        String n = exceptionClassName == null ? "" : exceptionClassName;
        int dot = n.lastIndexOf('.');
        if (dot >= 0) n = n.substring(dot + 1);
        if (n.contains("Cancellation") || n.contains("Interrupted")) return CANCELLED;
        if (n.startsWith("NoCredential")) return NO_CREDENTIAL;
        if (n.contains("Network")) return NETWORK;
        if (n.contains("Parsing") || n.contains("CreateCredentialUnknown") || n.contains("Unsupported")) return BAD_CREDENTIAL;
        if (n.startsWith("FirebaseAuth") || n.startsWith("FirebaseException") || n.startsWith("FirebaseTooMany")) return FIREBASE;
        return UNKNOWN;
    }

    /** authState() JSON. */
    static String stateJson(boolean configured, String uid, String email, String displayName) {
        boolean in = uid != null && !uid.isEmpty();
        JSONObject o = new JSONObject();
        try {
            o.put("signedIn", in);
            o.put("uid", in ? uid : "");
            o.put("email", in && email != null ? email : "");
            o.put("displayName", in && displayName != null ? displayName : "");
            o.put("configured", configured);
        } catch (Exception ignored) { }
        return o.toString();
    }

    /** auth-error JSON: {op, code, message}. */
    static String errorJson(String op, String code, String detail) {
        JSONObject o = new JSONObject();
        try {
            o.put("op", op == null ? "" : op);
            o.put("code", code == null ? UNKNOWN : code);
            o.put("message", message(code));
            if (detail != null && !detail.isEmpty()) o.put("debug", detail);
        } catch (Exception ignored) { }
        return o.toString();
    }
}
