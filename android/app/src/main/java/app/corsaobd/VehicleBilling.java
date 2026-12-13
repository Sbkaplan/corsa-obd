package app.corsaobd;

import org.json.JSONObject;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * P2: araç başına satın alma mantığı (Play Billing kütüphanesinden bağımsız; JVM birim testleri bunu dener).
 * BillingBridge gerçek Play çağrılarını {@link Gateway} ile sağlar.
 *
 * Akış: buy(productId, vehKey) → hak varsa ALREADY_UNLOCKED, yoksa Play akışı (obfuscatedProfileId = hash).
 * Satın alma gelince onPurchase(): imza "failed" değilse hak kaydı → billing-vehicle-unlocked → SONRA consume.
 * Consume başarısızsa kayıt consumed:false kalır; sonraki açılışta Play satın alımı yine döndürür → yeniden consume.
 */
final class VehicleBilling {

    /** Play BillingResponseCode değerleri (kütüphaneye bağımlı olmamak için kopya). */
    static final int OK = 0, ITEM_NOT_OWNED = 8;
    /** Bir hesabın hak kaydı tutabileceği en çok farklı araç sayısı. */
    static final int MAX_VEHICLES = 50;

    static final String ALREADY_UNLOCKED = "ALREADY_UNLOCKED";
    static final String VEHICLE_LIMIT = "VEHICLE_LIMIT";
    static final String BAD_VEHICLE = "BAD_VEHICLE";

    interface Gateway {
        /** Play satın alma akışını başlatır (hataları kendisi bildirir). */
        void launch(String productId, String accountIdHash, String profileIdHash);
        /** Satın alımı tüketir; sonuç Play yanıt kodu. */
        void consume(String token, ConsumeCb cb);
    }

    interface ConsumeCb { void done(int code); }

    /** Play obfuscatedAccountId kaynağı; her satın almada yeniden okunur (oturum açılıp kapanabilir). */
    interface AccountIdSource { String get(); }

    interface Events {
        void emit(String type, String json);
        /** Consume Play hatası (BillingBridge Türkçe mesajla billing-error gönderir). */
        void consumeFailed(String productId, String token, int code);
    }

    /** Play satın alımından gereken alanlar. */
    static final class PurchaseInfo {
        final String productId, orderId, token, profileId, verify;
        final long purchaseTime;

        PurchaseInfo(String productId, String orderId, long purchaseTime, String token, String profileId, String verify) {
            this.productId = productId == null ? "" : productId;
            this.orderId = orderId == null ? "" : orderId;
            this.purchaseTime = purchaseTime;
            this.token = token == null ? "" : token;
            this.profileId = profileId == null ? "" : profileId;
            this.verify = verify == null ? "" : verify;
        }
    }

    private final VehicleEntitlementStore store;
    private final Gateway gw;
    private final Events ev;
    private final AccountIdSource accountId;
    /** Tüketme isteği yolda olan token'lar (çift consume olmasın). */
    private final Set<String> consuming = Collections.newSetFromMap(new ConcurrentHashMap<>());

    VehicleBilling(VehicleEntitlementStore store, Gateway gw, Events ev, String accountIdHash) {
        this(store, gw, ev, () -> accountIdHash);
    }

    VehicleBilling(VehicleEntitlementStore store, Gateway gw, Events ev, AccountIdSource accountId) {
        this.store = store;
        this.gw = gw;
        this.ev = ev;
        this.accountId = accountId;
    }

    VehicleEntitlementStore store() {
        return store;
    }

    /**
     * Araç için satın almayı başlatır. Dönüş: null = Play akışı başlatıldı; aksi halde hata kodu
     * (billing-error zaten gönderildi).
     */
    String buy(String productId, String vehKey) {
        String pid = productId == null ? "" : productId.trim();
        String h = VehicleKeys.hash(vehKey);
        if (pid.isEmpty() || h == null) {
            error(BAD_VEHICLE, "Araç kimliği okunamadı; satın alma başlatılmadı.", pid);
            return BAD_VEHICLE;
        }
        if (store.has(h)) {
            error(ALREADY_UNLOCKED, "Bu araç için rapor hakkınız zaten var.", pid);
            return ALREADY_UNLOCKED;
        }
        if (store.vehicleCount() >= MAX_VEHICLES) {
            error(VEHICLE_LIMIT, "Bu hesapla en çok " + MAX_VEHICLES + " farklı araç için rapor alınabilir.", pid);
            return VEHICLE_LIMIT;
        }
        gw.launch(pid, accountId == null ? null : accountId.get(), h);
        return null;
    }

    /**
     * PURCHASED durumundaki, obfuscatedProfileId taşıyan satın alım.
     * @param fresh satın alma akışından geldi (kayıt zaten olsa da olay gönderilir)
     * @return true: işlendi (hak kaydı var); false: imza başarısız ya da profil yok
     */
    boolean onPurchase(PurchaseInfo p, boolean fresh) {
        if (p.profileId.isEmpty() || p.token.isEmpty()) return false;
        if (PurchaseVerifier.FAILED.equals(p.verify)) return false;   // doğrulama: hak verilmez, tüketilmez
        boolean verified = PurchaseVerifier.OK.equals(p.verify);
        boolean added = store.add(p.profileId, p.productId, p.orderId, p.purchaseTime, p.token, verified);
        if (!added && store.byToken(p.token) == null) return false;   // kayıt yazılamadı: TÜKETME (hak kaybolmasın)
        if (added || fresh) emitUnlocked(p, verified);
        // Hak kaydı yapıldıktan SONRA tüket (Play bu satın alımı hâlâ döndürüyorsa tüketilmemiştir).
        consume(p);
        return true;
    }

    /**
     * Play sorgusu başarılı olunca: Play'in artık döndürmediği (tüketilmiş) kayıtları consumed işaretle.
     * @param activeTokens Play'in döndürdüğü tüm INAPP satın alma token'ları
     */
    void reconcile(Set<String> activeTokens) {
        for (String t : store.unconsumedTokens()) {
            if (!activeTokens.contains(t) && !consuming.contains(t)) store.markConsumed(t);
        }
    }

    boolean has(String vehKey) {
        String h = VehicleKeys.hash(vehKey);
        return h != null && store.has(h);
    }

    // ------------------------------------------------------------

    private void consume(final PurchaseInfo p) {
        if (!consuming.add(p.token)) return;
        gw.consume(p.token, code -> {
            consuming.remove(p.token);
            if (code == OK || code == ITEM_NOT_OWNED) {   // 8: zaten tüketilmiş
                store.markConsumed(p.token);
                try {
                    JSONObject o = new JSONObject();
                    o.put("id", p.productId);
                    o.put("token", p.token);
                    o.put("vehKey", p.profileId);
                    ev.emit("billing-consumed", o.toString());
                } catch (Exception ignored) { }
            } else {
                ev.consumeFailed(p.productId, p.token, code);   // hak kayıtlı; sonraki açılışta yeniden denenir
            }
        });
    }

    private void emitUnlocked(PurchaseInfo p, boolean verified) {
        try {
            JSONObject o = new JSONObject();
            o.put("vehKey", p.profileId);
            o.put("orderId", p.orderId);
            o.put("verified", verified);
            o.put("verify", p.verify);
            o.put("id", p.productId);
            o.put("token", p.token);
            o.put("time", p.purchaseTime);
            ev.emit("billing-vehicle-unlocked", o.toString());
        } catch (Exception ignored) { }
    }

    private void error(String code, String message, String id) {
        try {
            JSONObject o = new JSONObject();
            o.put("op", "buy");
            o.put("code", code);
            o.put("message", message);
            if (id != null && !id.isEmpty()) o.put("id", id);
            ev.emit("billing-error", o.toString());
        } catch (Exception ignored) { }
    }
}
