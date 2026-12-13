package app.corsaobd;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import com.android.billingclient.api.AcknowledgePurchaseParams;
import com.android.billingclient.api.BillingClient;
import com.android.billingclient.api.BillingClient.BillingResponseCode;
import com.android.billingclient.api.BillingClient.ProductType;
import com.android.billingclient.api.BillingClientStateListener;
import com.android.billingclient.api.BillingFlowParams;
import com.android.billingclient.api.BillingResult;
import com.android.billingclient.api.ConsumeParams;
import com.android.billingclient.api.PendingPurchasesParams;
import com.android.billingclient.api.ProductDetails;
import com.android.billingclient.api.Purchase;
import com.android.billingclient.api.PurchasesUpdatedListener;
import com.android.billingclient.api.QueryProductDetailsParams;
import com.android.billingclient.api.QueryPurchasesParams;

import org.json.JSONArray;
import org.json.JSONObject;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Google Play Faturalandırma (uygulama içi satın alma) köprüsü.
 * Ürün kimlikleri Java'da sabit değildir: JS çağırırken verir.
 * Sonuçlar AndroidOBD_onEvent('billing-…', msg) olaylarıyla döner. Sözleşme: docs/ANDROID-KOPRU.md
 *
 * Ürün türleri:
 *  - "inapp"      kalıcı kilit (non-consumable): satın alınınca otomatik onaylanır (acknowledge).
 *  - "consumable" tüketilebilir tek seferlik ürün (Play'de yine "inapp"): onaylanmaz, JS billingConsume çağırır.
 *  - "subs"       abonelik (şimdilik kullanılmıyor; otomatik onaylanır).
 * Tüketilebilir kimlikler SharedPreferences'ta saklanır ki uygulama yeniden açıldığında da doğru sınıflansın.
 */
final class BillingBridge implements PurchasesUpdatedListener {

    /** Olayları JS'e iletir: AndroidOBD_onEvent(type, msg). */
    interface Emitter {
        void emit(String type, String msg);
    }

    private static final String PREFS = "billing";
    private static final String KEY_CONSUMABLES = "consumables";
    /** P0-7: yetkiler (token → kayıt JSON). Play sorgusu başarılı olunca baştan kurulur; çevrimdışıyken son bilinen. */
    private static final String KEY_ENTITLEMENTS = "entitlements";
    private static final String KEY_ENT_CHECKED = "entitlementsChecked";
    /** P2: araç hakları (token → kayıt) ve cihazda bir kez üretilen hesap kimliği. */
    private static final String KEY_VEHICLES = "vehicleEntitlements";
    private static final String KEY_ACCOUNT = "accountId";
    private static final String KEY_VEHICLE_PRODUCTS = "vehicleProducts";
    private static final long UNCONSUMED_WARN_MS = 60L * 60L * 1000L;   // 1 saat
    private static final long CHECK_EVERY_MS = 15L * 60L * 1000L;       // uygulama açıkken 15 dk'da bir
    private static final long BACKOFF_FIRST_MS = 1000L;
    private static final long BACKOFF_MAX_MS = 60_000L;
    private static final int BACKOFF_MAX_TRIES = 8;

    private final Activity activity;
    private final Emitter out;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final SharedPreferences prefs;
    private final BillingClient client;
    private final PurchaseVerifier verifier = new PurchaseVerifier(BuildConfig.PLAY_LICENSE_KEY);
    private final Object entLock = new Object();
    /** P2: araç başına satın alma (VehicleBilling: Play'den bağımsız mantık, birim testli). */
    private final VehicleBilling vehicle;

    private final Map<String, ProductDetails> details = new ConcurrentHashMap<>();
    /** token → ürün kimliği (consume sonucunda id göndermek için). */
    private final Map<String, String> tokenIds = new ConcurrentHashMap<>();
    /** Bu oturumda "tüketilmedi" uyarısı gönderilmiş tokenlar (tekrar tekrar uyarmasın). */
    private final Set<String> warned = Collections.newSetFromMap(new ConcurrentHashMap<>());
    /** Bağlantı kurulunca çalışacak işler. */
    private final List<Runnable> queue = new ArrayList<>();

    private boolean connecting;
    private int tries;
    private long backoff = BACKOFF_FIRST_MS;
    private volatile boolean resumed;
    private volatile boolean pageReady;
    private volatile boolean destroyed;

    private final Runnable retry = this::connect;
    private final Runnable periodic = new Runnable() {
        @Override
        public void run() {
            if (!resumed || destroyed) return;
            if (pageReady && client.isReady()) refresh();
            main.postDelayed(this, CHECK_EVERY_MS);
        }
    };

    BillingBridge(Activity activity, Emitter out) {
        this.activity = activity;
        this.out = out;
        this.prefs = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        this.client = BillingClient.newBuilder(activity)
                .setListener(this)
                // Bekleyen (PENDING) ödemeler: yerel ödeme yöntemleri, nakit vb.
                .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
                .build();
        VehicleEntitlementStore store = new VehicleEntitlementStore(new VehicleEntitlementStore.Storage() {
            @Override public String load() { return prefs.getString(KEY_VEHICLES, "{}"); }
            // commit(): hak kaydı tüketmeden ÖNCE diske yazılmış olmalı.
            @Override public void save(String json) { prefs.edit().putString(KEY_VEHICLES, json).commit(); }
        });
        this.vehicle = new VehicleBilling(store, new VehicleBilling.Gateway() {
            @Override public void launch(String productId, String acc, String prof) { launchForVehicle(productId, acc, prof); }
            @Override public void consume(String token, VehicleBilling.ConsumeCb cb) { consumeRaw(token, cb); }
        }, new VehicleBilling.Events() {
            @Override public void emit(String type, String json) { out.emit(type, json); }
            @Override public void consumeFailed(String productId, String token, int code) {
                error("consume", code, productId, token, null);
            }
        }, () -> AuthLogic.accountIdHash(uidSource == null ? null : uidSource.uid(), accountId()));
    }

    /** Üyelik: oturum açık kullanıcının Firebase uid'i (yoksa null). */
    interface UidSource { String uid(); }

    private volatile UidSource uidSource;

    /** Oturum açıksa Play obfuscatedAccountId = sha256(uid); değilse sha256(cihaz kimliği) (eski davranış). */
    void setUidSource(UidSource s) {
        this.uidSource = s;
    }

    /** Cihazda bir kez üretilen rastgele hesap kimliği (oturum yokken Play'e bunun hash'i gider). */
    private String accountId() {
        String id = prefs.getString(KEY_ACCOUNT, null);
        if (id == null || id.isEmpty()) {
            byte[] b = new byte[16];
            new SecureRandom().nextBytes(b);
            StringBuilder sb = new StringBuilder();
            for (byte x : b) sb.append(String.format("%02x", x));
            id = sb.toString();
            prefs.edit().putString(KEY_ACCOUNT, id).commit();
        }
        return id;
    }

    // ------------------------------------------------------------ yaşam döngüsü

    void start() {
        main.post(this::connect);
    }

    void onResume() {
        resumed = true;
        tries = 0;
        backoff = BACKOFF_FIRST_MS;
        main.removeCallbacks(periodic);
        main.post(() -> {
            if (client.isReady()) {
                if (pageReady) refresh();
            } else {
                connect();
            }
        });
        main.postDelayed(periodic, CHECK_EVERY_MS);
    }

    void onPause() {
        resumed = false;
        main.removeCallbacks(periodic);
    }

    /** Sayfa yüklendi: bundan önce gönderilen olaylar kaybolur, bu yüzden ilk sorgu burada. */
    void onPageReady() {
        pageReady = true;
        main.post(() -> {
            out.emit("billing-ready", client.isReady() ? "true" : "false");
            if (client.isReady()) refresh();
        });
    }

    void destroy() {
        destroyed = true;
        main.removeCallbacksAndMessages(null);
        try { client.endConnection(); } catch (Exception ignored) { }
    }

    // ------------------------------------------------------------ bağlantı (üstel geri çekilme)

    private void connect() {
        if (destroyed || connecting || client.isReady()) return;
        connecting = true;
        try {
            client.startConnection(new BillingClientStateListener() {
                @Override
                public void onBillingSetupFinished(BillingResult r) {
                    main.post(() -> setupFinished(r));
                }

                @Override
                public void onBillingServiceDisconnected() {
                    main.post(() -> {
                        connecting = false;
                        if (pageReady) out.emit("billing-ready", "false");
                        scheduleRetry();
                    });
                }
            });
        } catch (Exception e) {
            connecting = false;
            scheduleRetry();
        }
    }

    private void setupFinished(BillingResult r) {
        connecting = false;
        if (r.getResponseCode() == BillingResponseCode.OK) {
            tries = 0;
            backoff = BACKOFF_FIRST_MS;
            if (pageReady) out.emit("billing-ready", "true");
            drainQueue(true, null);
            if (pageReady) refresh();
            return;
        }
        if (pageReady) out.emit("billing-ready", "false");
        // Play Store yok / hesap yok / ülke desteklenmiyor: yeniden denemenin anlamı yok (onResume'da tekrar denenir).
        if (r.getResponseCode() == BillingResponseCode.BILLING_UNAVAILABLE) {
            drainQueue(false, r);
            return;
        }
        scheduleRetry();
    }

    private void scheduleRetry() {
        if (destroyed) return;
        main.removeCallbacks(retry);
        if (tries >= BACKOFF_MAX_TRIES) {
            drainQueue(false, null);
            return;
        }
        tries++;
        long d = backoff;
        backoff = Math.min(backoff * 2, BACKOFF_MAX_MS);
        main.postDelayed(retry, d);
    }

    /** Bağlıysa hemen, değilse bağlanınca çalıştırır. */
    private void whenReady(Runnable job) {
        main.post(() -> {
            if (client.isReady()) { job.run(); return; }
            synchronized (queue) { queue.add(job); }
            tries = 0;
            backoff = BACKOFF_FIRST_MS;
            connect();
        });
    }

    private void drainQueue(boolean ok, BillingResult r) {
        List<Runnable> jobs;
        synchronized (queue) { jobs = new ArrayList<>(queue); queue.clear(); }
        if (ok) {
            for (Runnable j : jobs) j.run();
        } else if (!jobs.isEmpty()) {
            error("connect", r == null ? BillingResponseCode.SERVICE_DISCONNECTED : r.getResponseCode(),
                    null, null, r);
        }
    }

    // ------------------------------------------------------------ JS metotları

    boolean ready() {
        return client.isReady();
    }

    /** jsonIds: '["arac_raporu"]'; type: inapp | consumable | subs */
    void products(String jsonIds, String type) {
        final List<String> ids = parseIds(jsonIds);
        final String pt = productType(type);
        if ("consumable".equals(type)) markConsumable(ids);
        if (ids.isEmpty()) {
            out.emit("billing-products", "[]");
            return;
        }
        whenReady(() -> queryDetails(ids, pt, (r, list) -> {
            if (r.getResponseCode() != BillingResponseCode.OK) {
                error("products", r.getResponseCode(), null, null, r);
                return;
            }
            JSONArray arr = new JSONArray();
            for (ProductDetails pd : list) {
                try { arr.put(detailsJson(pd)); } catch (Exception ignored) { }
            }
            out.emit("billing-products", arr.toString());
        }));
    }

    /** Satın alma akışını başlatır; sonuç onPurchasesUpdated → billing-purchased / cancelled / pending / error. */
    void buy(final String id, String type) {
        if (id == null || id.trim().isEmpty()) {
            error("buy", BillingResponseCode.DEVELOPER_ERROR, null, null, null);
            return;
        }
        final String pid = id.trim();
        final String pt = productType(type);
        if ("consumable".equals(type)) markConsumable(Collections.singletonList(pid));
        whenReady(() -> {
            ProductDetails pd = details.get(pt + ":" + pid);
            if (pd != null) {
                launch(pd);
                return;
            }
            queryDetails(Collections.singletonList(pid), pt, (r, list) -> {
                if (r.getResponseCode() != BillingResponseCode.OK) {
                    error("buy", r.getResponseCode(), pid, null, r);
                } else if (list.isEmpty()) {
                    error("buy", BillingResponseCode.ITEM_UNAVAILABLE, pid, null, r);
                } else {
                    launch(list.get(0));
                }
            });
        });
    }

    /** Tüketilebilir ürünü tüketir (bu aynı zamanda onaydır). Sonuç billing-consumed / billing-error. */
    void consume(final String token) {
        if (token == null || token.isEmpty()) {
            error("consume", BillingResponseCode.DEVELOPER_ERROR, null, null, null);
            return;
        }
        whenReady(() -> client.consumeAsync(ConsumeParams.newBuilder().setPurchaseToken(token).build(),
                (r, t) -> {
                    String id = tokenIds.get(token);
                    if (r.getResponseCode() == BillingResponseCode.OK) {
                        warned.remove(token);
                        removeEntitlement(token);
                        try {
                            JSONObject o = new JSONObject();
                            o.put("id", id == null ? "" : id);
                            o.put("token", token);
                            out.emit("billing-consumed", o.toString());
                        } catch (Exception ignored) { }
                    } else {
                        error("consume", r.getResponseCode(), id, token, r);
                    }
                }));
    }

    // ------------------------------------------------------------ P2: araç başına satın alma

    /** Araç için satın alma; hak varsa ALREADY_UNLOCKED. Sonuç billing-vehicle-unlocked / billing-error … */
    void buyForVehicle(final String productId, final String vehKey) {
        main.post(() -> vehicle.buy(productId, vehKey));
    }

    /** Araç hakları (JSON liste). */
    String vehicleEntitlements() {
        return vehicle.store().list().toString();
    }

    boolean hasVehicleEntitlement(String vehKey) {
        return vehicle.has(vehKey);
    }

    private void launchForVehicle(final String pid, final String acc, final String prof) {
        markConsumable(Collections.singletonList(pid));
        Set<String> vp = new HashSet<>(prefs.getStringSet(KEY_VEHICLE_PRODUCTS, Collections.emptySet()));
        if (vp.add(pid)) prefs.edit().putStringSet(KEY_VEHICLE_PRODUCTS, vp).apply();
        whenReady(() -> {
            ProductDetails pd = details.get(ProductType.INAPP + ":" + pid);
            if (pd != null) {
                launch(pd, acc, prof);
                return;
            }
            queryDetails(Collections.singletonList(pid), ProductType.INAPP, (r, list) -> {
                if (r.getResponseCode() != BillingResponseCode.OK) {
                    error("buy", r.getResponseCode(), pid, null, r);
                } else if (list.isEmpty()) {
                    error("buy", BillingResponseCode.ITEM_UNAVAILABLE, pid, null, r);
                } else {
                    launch(list.get(0), acc, prof);
                }
            });
        });
    }

    private void consumeRaw(final String token, final VehicleBilling.ConsumeCb cb) {
        whenReady(() -> client.consumeAsync(ConsumeParams.newBuilder().setPurchaseToken(token).build(),
                (r, t) -> main.post(() -> cb.done(r.getResponseCode()))));
    }

    private static String profileOf(Purchase p) {
        com.android.billingclient.api.AccountIdentifiers a = p.getAccountIdentifiers();
        String s = a == null ? null : a.getObfuscatedProfileId();
        return s == null ? "" : s;
    }

    private static Set<String> tokens(List<Object[]> all) {
        Set<String> s = new HashSet<>();
        for (Object[] e : all) s.add(((Purchase) e[0]).getPurchaseToken());
        return s;
    }

    /** Sahip olunan (iade edilmemiş, etkin) satın alımlar → billing-owned. */
    void owned() {
        whenReady(() -> queryAll((r, all) -> {
            if (r.getResponseCode() != BillingResponseCode.OK) {
                error("owned", r.getResponseCode(), null, null, r);
                return;
            }
            rebuildEntitlements(all);
            vehicle.reconcile(tokens(all));
            JSONArray arr = new JSONArray();
            for (Object[] e : all) {
                try { arr.put(purchaseJson((Purchase) e[0], (String) e[1])); } catch (Exception ignored) { }
            }
            out.emit("billing-owned", arr.toString());
        }));
    }

    /** Tüketilebilir ürün kimliklerini kaydeder (kalıcı). */
    void setConsumables(String jsonIds) {
        List<String> ids = parseIds(jsonIds);
        prefs.edit().putStringSet(KEY_CONSUMABLES, new HashSet<>(ids)).apply();
    }

    // ------------------------------------------------------------ satın alma sonuçları

    @Override
    public void onPurchasesUpdated(BillingResult r, List<Purchase> purchases) {
        main.post(() -> {
            int code = r.getResponseCode();
            if (code == BillingResponseCode.OK) {
                if (purchases != null) {
                    for (Purchase p : purchases) handle(p, ProductType.INAPP, true);
                }
            } else if (code == BillingResponseCode.USER_CANCELED) {
                out.emit("billing-cancelled", lastBuyId == null ? "" : lastBuyId);
            } else if (code == BillingResponseCode.ITEM_ALREADY_OWNED) {
                // Zaten sahip (kalıcı ürün ya da tüketilmemiş tüketilebilir): mevcut satın alımı yeniden bildir.
                final String id = lastBuyId;
                queryAll((qr, all) -> {
                    boolean found = false;
                    for (Object[] e : all) {
                        Purchase p = (Purchase) e[0];
                        if (id == null || p.getProducts().contains(id)) {
                            handle(p, (String) e[1], true);
                            found = true;
                        }
                    }
                    if (!found) error("buy", code, id, null, r);
                });
            } else {
                error("buy", code, lastBuyId, null, r);
            }
        });
    }

    private volatile String lastBuyId;

    /**
     * Tek satın alımı işler.
     * @param fresh true: satın alma akışından ya da "zaten sahip" durumundan geldi (onaylı olsa da bildir).
     */
    private void handle(final Purchase p, final String pt, final boolean fresh) {
        final String id = firstId(p);
        tokenIds.put(p.getPurchaseToken(), id);
        int st = p.getPurchaseState();
        if (st == Purchase.PurchaseState.PENDING) {
            try {
                JSONObject o = new JSONObject();
                o.put("id", id);
                o.put("token", p.getPurchaseToken());
                String prof = profileOf(p);
                if (!prof.isEmpty()) o.put("vehKey", prof);
                out.emit("billing-pending", o.toString());
            } catch (Exception ignored) { }
            return;
        }
        if (st != Purchase.PurchaseState.PURCHASED) return;

        // P0-7: imza doğrulaması. Başarısızsa: onaylanmaz/tüketilmez (Google 3 günde iade eder), yetki verilmez.
        if (PurchaseVerifier.FAILED.equals(verifyOf(p))) {
            // Oturum başına token başına bir kez bildir (15 dk'lık yenilemede tekrar tekrar uyarmasın).
            if (fresh || warned.add("verify:" + p.getPurchaseToken())) {
                android.util.Log.w("satin-alma", "İmza doğrulanamadı: " + id + " " + p.getOrderId());
                emitPurchased(p, pt, p.isAcknowledged());
                error("verify", BillingResponseCode.ERROR, id, p.getPurchaseToken(), null);
            }
            return;
        }
        // P2: araç başına satın alım (obfuscatedProfileId = vehKey hash): hak kaydı → olay → otomatik consume.
        String prof = profileOf(p);
        if (!prof.isEmpty() && ProductType.INAPP.equals(pt)) {
            vehicle.onPurchase(new VehicleBilling.PurchaseInfo(id, p.getOrderId(), p.getPurchaseTime(),
                    p.getPurchaseToken(), prof, verifyOf(p)), fresh);
            return;
        }
        recordEntitlement(p, pt);

        boolean consumable = ProductType.INAPP.equals(pt) && isConsumable(id);
        if (consumable) {
            // Onaylama yok: JS içeriği verip billingConsume çağırır (consume = onay).
            if (!p.isAcknowledged()) {
                emitPurchased(p, pt, false);
                checkUnconsumed(p);
            } else if (fresh) {
                emitPurchased(p, pt, true);
            }
            return;
        }
        if (p.isAcknowledged()) {
            if (fresh) emitPurchased(p, pt, true);
            return;
        }
        // Kalıcı kilit / abonelik: 3 gün içinde onaylanmazsa Google iade eder → hemen onayla.
        client.acknowledgePurchase(
                AcknowledgePurchaseParams.newBuilder().setPurchaseToken(p.getPurchaseToken()).build(),
                ar -> main.post(() -> {
                    boolean ok = ar.getResponseCode() == BillingResponseCode.OK;
                    emitPurchased(p, pt, ok);
                    if (!ok) error("acknowledge", ar.getResponseCode(), id, p.getPurchaseToken(), ar);
                }));
    }

    private void emitPurchased(Purchase p, String pt, boolean ack) {
        try {
            JSONObject o = purchaseJson(p, pt);
            o.put("ack", ack);
            out.emit("billing-purchased", o.toString());
        } catch (Exception ignored) { }
    }

    /** Tüketilebilir ürün 1 saattir tüketilmediyse uyarı (oturum başına token başına bir kez). */
    private void checkUnconsumed(Purchase p) {
        long age = System.currentTimeMillis() - p.getPurchaseTime();
        if (age < UNCONSUMED_WARN_MS || !warned.add(p.getPurchaseToken())) return;
        try {
            JSONObject o = new JSONObject();
            o.put("id", firstId(p));
            o.put("token", p.getPurchaseToken());
            o.put("ageMinutes", age / 60000L);
            out.emit("billing-unconsumed", o.toString());
        } catch (Exception ignored) { }
    }

    /** Açılışta / geri dönüşte: bekleyen, onaylanmamış, tüketilmemiş satın alımları işle. */
    private void refresh() {
        queryAll((r, all) -> {
            if (r.getResponseCode() != BillingResponseCode.OK) return;
            rebuildEntitlements(all);
            vehicle.reconcile(tokens(all));
            // Tüketilmemiş araç satın alımları burada yeniden işlenir: hak kaydı var mı bakılır, yoksa yazılır, sonra consume.
            for (Object[] e : all) handle((Purchase) e[0], (String) e[1], false);
        });
    }

    // ------------------------------------------------------------ yetkiler (P0-7)

    private String verifyOf(Purchase p) {
        return verifier.verify(p.getOriginalJson(), p.getSignature());
    }

    private JSONObject loadEnt() {
        try {
            return new JSONObject(prefs.getString(KEY_ENTITLEMENTS, "{}"));
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    private JSONObject entRecord(Purchase p, String pt) throws Exception {
        String id = firstId(p);
        JSONObject o = new JSONObject();
        o.put("id", id);
        o.put("ids", new JSONArray(p.getProducts()));
        o.put("token", p.getPurchaseToken());
        o.put("orderId", p.getOrderId() == null ? "" : p.getOrderId());
        o.put("type", ProductType.SUBS.equals(pt) ? "subs" : isConsumable(id) ? "consumable" : "inapp");
        o.put("time", p.getPurchaseTime());
        String v = verifyOf(p);
        o.put("verified", PurchaseVerifier.OK.equals(v));
        o.put("verify", v);
        return o;
    }

    /** Satın alınmış (PURCHASED) ve imzası "failed" olmayan satın alımı kaydeder. */
    private void recordEntitlement(Purchase p, String pt) {
        synchronized (entLock) {
            try {
                JSONObject all = loadEnt();
                all.put(p.getPurchaseToken(), entRecord(p, pt));
                prefs.edit().putString(KEY_ENTITLEMENTS, all.toString()).apply();
            } catch (Exception ignored) { }
        }
    }

    private void removeEntitlement(String token) {
        synchronized (entLock) {
            JSONObject all = loadEnt();
            if (all.remove(token) != null) prefs.edit().putString(KEY_ENTITLEMENTS, all.toString()).apply();
        }
    }

    /** Play'in güncel listesi esastır: iade edilen / tüketilen satın alımlar buradan düşer. */
    private void rebuildEntitlements(List<Object[]> purchases) {
        synchronized (entLock) {
            JSONObject all = new JSONObject();
            for (Object[] e : purchases) {
                Purchase p = (Purchase) e[0];
                if (p.getPurchaseState() != Purchase.PurchaseState.PURCHASED) continue;
                if (PurchaseVerifier.FAILED.equals(verifyOf(p))) continue;
                if (!profileOf(p).isEmpty()) continue;   // P2 araç satın alımları ayrı kayıtta
                try { all.put(p.getPurchaseToken(), entRecord(p, (String) e[1])); } catch (Exception ignored) { }
            }
            prefs.edit().putString(KEY_ENTITLEMENTS, all.toString())
                    .putLong(KEY_ENT_CHECKED, System.currentTimeMillis()).apply();
        }
    }

    /**
     * JS için yetki özeti (eşzamanlı):
     * {"owned":["…"],"unconsumed":[{…}],"purchases":[{…}],"verifyKey":true,"checked":ms,"ready":true}
     * owned: kalıcı (inapp) ve abonelik kimlikleri; unconsumed: tüketilmemiş tüketilebilir satın alımlar.
     */
    String entitlements() {
        try {
            JSONObject all;
            synchronized (entLock) { all = loadEnt(); }
            JSONArray owned = new JSONArray(), unconsumed = new JSONArray(), purchases = new JSONArray();
            Set<String> seen = new HashSet<>();
            JSONArray keys = all.names();
            if (keys != null) {
                for (int i = 0; i < keys.length(); i++) {
                    JSONObject r = all.optJSONObject(keys.optString(i));
                    if (r == null) continue;
                    // Tür kaydedildikten sonra değişmiş olabilir (billingSetConsumables): güncel sınıflandırma.
                    String id = r.optString("id");
                    if (!"subs".equals(r.optString("type"))) r.put("type", isConsumable(id) ? "consumable" : "inapp");
                    purchases.put(r);
                    if ("consumable".equals(r.optString("type"))) unconsumed.put(r);
                    else if (seen.add(id)) owned.put(id);
                }
            }
            JSONObject o = new JSONObject();
            o.put("owned", owned);
            o.put("unconsumed", unconsumed);
            o.put("purchases", purchases);
            o.put("verifyKey", verifier.configured());
            o.put("checked", prefs.getLong(KEY_ENT_CHECKED, 0));
            o.put("ready", client.isReady());
            return o.toString();
        } catch (Exception e) {
            return "{\"owned\":[],\"unconsumed\":[],\"purchases\":[],\"verifyKey\":false,\"checked\":0,\"ready\":false}";
        }
    }

    // ------------------------------------------------------------ yardımcılar

    private interface DetailsCb { void done(BillingResult r, List<ProductDetails> list); }
    private interface PurchasesCb { void done(BillingResult r, List<Object[]> all); }

    private void queryDetails(List<String> ids, final String pt, final DetailsCb cb) {
        List<QueryProductDetailsParams.Product> pl = new ArrayList<>();
        for (String id : ids) {
            pl.add(QueryProductDetailsParams.Product.newBuilder().setProductId(id).setProductType(pt).build());
        }
        client.queryProductDetailsAsync(QueryProductDetailsParams.newBuilder().setProductList(pl).build(),
                (r, result) -> {
                    List<ProductDetails> list = new ArrayList<>();
                    if (result != null && result.getProductDetailsList() != null) list.addAll(result.getProductDetailsList());
                    for (ProductDetails pd : list) details.put(pt + ":" + pd.getProductId(), pd);
                    main.post(() -> cb.done(r, list));
                });
    }

    /** INAPP + (destekleniyorsa) SUBS satın alımları; her öğe {Purchase, ürün türü}. */
    private void queryAll(final PurchasesCb cb) {
        final List<Object[]> all = new ArrayList<>();
        client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(ProductType.INAPP).build(),
                (r1, l1) -> {
                    if (l1 != null) for (Purchase p : l1) all.add(new Object[]{p, ProductType.INAPP});
                    boolean subsOk = client.isFeatureSupported(BillingClient.FeatureType.SUBSCRIPTIONS)
                            .getResponseCode() == BillingResponseCode.OK;
                    if (r1.getResponseCode() != BillingResponseCode.OK || !subsOk) {
                        main.post(() -> cb.done(r1, all));
                        return;
                    }
                    client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(ProductType.SUBS).build(),
                            (r2, l2) -> {
                                if (l2 != null) for (Purchase p : l2) all.add(new Object[]{p, ProductType.SUBS});
                                main.post(() -> cb.done(r1, all));
                            });
                });
    }

    private void launch(ProductDetails pd) {
        launch(pd, null, null);
    }

    private void launch(ProductDetails pd, String accountIdHash, String profileIdHash) {
        BillingFlowParams.ProductDetailsParams.Builder b =
                BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(pd);
        if (ProductType.SUBS.equals(pd.getProductType())) {
            List<ProductDetails.SubscriptionOfferDetails> offers = pd.getSubscriptionOfferDetails();
            if (offers == null || offers.isEmpty()) {
                error("buy", BillingResponseCode.ITEM_UNAVAILABLE, pd.getProductId(), null, null);
                return;
            }
            b.setOfferToken(offers.get(0).getOfferToken());
        }
        lastBuyId = pd.getProductId();
        BillingFlowParams.Builder fb = BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(Collections.singletonList(b.build()));
        // P2: Play sınırı 64 karakter; ikisi de SHA-256 hex (64).
        if (accountIdHash != null && !accountIdHash.isEmpty()) fb.setObfuscatedAccountId(accountIdHash);
        if (profileIdHash != null && !profileIdHash.isEmpty()) fb.setObfuscatedProfileId(profileIdHash);
        BillingFlowParams params = fb.build();
        activity.runOnUiThread(() -> {
            BillingResult r = client.launchBillingFlow(activity, params);
            if (r.getResponseCode() != BillingResponseCode.OK) {
                // Akış hiç açılmadı (sonuç onPurchasesUpdated'a da gelebilir; ikisi aynı kodla gelirse JS tekini dikkate alır).
                if (r.getResponseCode() == BillingResponseCode.USER_CANCELED) return;
                if (r.getResponseCode() == BillingResponseCode.ITEM_ALREADY_OWNED) return;
                error("buy", r.getResponseCode(), pd.getProductId(), null, r);
            }
        });
    }

    private JSONObject detailsJson(ProductDetails pd) throws Exception {
        JSONObject o = new JSONObject();
        o.put("id", pd.getProductId());
        o.put("type", ProductType.SUBS.equals(pd.getProductType()) ? "subs"
                : isConsumable(pd.getProductId()) ? "consumable" : "inapp");
        o.put("title", pd.getTitle());
        o.put("name", pd.getName());
        o.put("description", pd.getDescription());
        String price = "";
        long micros = 0;
        String cur = "";
        ProductDetails.OneTimePurchaseOfferDetails one = pd.getOneTimePurchaseOfferDetails();
        if (one != null) {
            price = one.getFormattedPrice();
            micros = one.getPriceAmountMicros();
            cur = one.getPriceCurrencyCode();
        } else {
            List<ProductDetails.SubscriptionOfferDetails> offers = pd.getSubscriptionOfferDetails();
            if (offers != null && !offers.isEmpty()) {
                List<ProductDetails.PricingPhase> ph = offers.get(0).getPricingPhases().getPricingPhaseList();
                if (!ph.isEmpty()) {
                    // Son evre = yenilenen (temel) fiyat; deneme/indirim evreleri öncedir.
                    ProductDetails.PricingPhase last = ph.get(ph.size() - 1);
                    price = last.getFormattedPrice();
                    micros = last.getPriceAmountMicros();
                    cur = last.getPriceCurrencyCode();
                    o.put("period", last.getBillingPeriod());
                }
            }
        }
        o.put("price", price);
        o.put("priceMicros", micros);
        o.put("currency", cur);
        return o;
    }

    private JSONObject purchaseJson(Purchase p, String pt) throws Exception {
        String id = firstId(p);
        JSONObject o = new JSONObject();
        o.put("id", id);
        o.put("ids", new JSONArray(p.getProducts()));
        o.put("token", p.getPurchaseToken());
        o.put("orderId", p.getOrderId() == null ? "" : p.getOrderId());
        o.put("state", p.getPurchaseState() == Purchase.PurchaseState.PURCHASED ? "purchased"
                : p.getPurchaseState() == Purchase.PurchaseState.PENDING ? "pending" : "unknown");
        o.put("ack", p.isAcknowledged());
        o.put("type", ProductType.SUBS.equals(pt) ? "subs" : isConsumable(id) ? "consumable" : "inapp");
        o.put("time", p.getPurchaseTime());
        o.put("quantity", p.getQuantity());
        String v = verifyOf(p);
        o.put("verified", PurchaseVerifier.OK.equals(v));
        o.put("verify", v);
        return o;
    }

    private static String firstId(Purchase p) {
        List<String> ids = p.getProducts();
        return ids == null || ids.isEmpty() ? "" : ids.get(0);
    }

    private static String productType(String type) {
        return "subs".equals(type) ? ProductType.SUBS : ProductType.INAPP;
    }

    private boolean isConsumable(String id) {
        Set<String> s = prefs.getStringSet(KEY_CONSUMABLES, null);
        Set<String> v = prefs.getStringSet(KEY_VEHICLE_PRODUCTS, null);
        return (s != null && s.contains(id)) || (v != null && v.contains(id));
    }

    private void markConsumable(List<String> ids) {
        Set<String> s = new HashSet<>(prefs.getStringSet(KEY_CONSUMABLES, Collections.emptySet()));
        if (s.addAll(ids)) prefs.edit().putStringSet(KEY_CONSUMABLES, s).apply();
    }

    private static List<String> parseIds(String json) {
        List<String> ids = new ArrayList<>();
        if (json == null) return ids;
        String t = json.trim();
        try {
            if (t.startsWith("[")) {
                JSONArray a = new JSONArray(t);
                for (int i = 0; i < a.length(); i++) {
                    String s = a.optString(i, "").trim();
                    if (!s.isEmpty() && !ids.contains(s)) ids.add(s);
                }
                return ids;
            }
        } catch (Exception ignored) { }
        // Tek kimlik ya da virgüllü liste de kabul edilir.
        for (String s : t.split(",")) {
            s = s.trim();
            if (!s.isEmpty() && !ids.contains(s)) ids.add(s);
        }
        return ids;
    }

    private void error(String op, int code, String id, String token, BillingResult r) {
        try {
            JSONObject o = new JSONObject();
            o.put("op", op);
            o.put("code", code);
            if (id != null) o.put("id", id);
            if (token != null) o.put("token", token);
            o.put("message", "verify".equals(op)
                    ? "Satın alma doğrulanamadı; içerik açılmadı. Uygulamayı Google Play'den yüklediğinizden emin olun. Ödeme alındıysa 3 gün içinde otomatik iade edilir."
                    : message(code));
            if (r != null && r.getDebugMessage() != null && !r.getDebugMessage().isEmpty()) {
                o.put("debug", r.getDebugMessage());
            }
            out.emit("billing-error", o.toString());
        } catch (Exception ignored) { }
    }

    static String message(int code) {
        switch (code) {
            case BillingResponseCode.FEATURE_NOT_SUPPORTED:
                return "Bu cihazdaki Google Play sürümü bu satın alma türünü desteklemiyor.";
            case BillingResponseCode.SERVICE_DISCONNECTED:
                return "Google Play bağlantısı koptu. Biraz sonra yeniden deneyin.";
            case BillingResponseCode.USER_CANCELED:
                return "Satın alma iptal edildi.";
            case BillingResponseCode.SERVICE_UNAVAILABLE:
                return "Google Play'e ulaşılamıyor. İnternet bağlantınızı kontrol edin.";
            case BillingResponseCode.BILLING_UNAVAILABLE:
                return "Bu cihazda Google Play ile satın alma yapılamıyor (Play Store yok, oturum açılmamış ya da ülke desteklenmiyor).";
            case BillingResponseCode.ITEM_UNAVAILABLE:
                return "Ürün bulunamadı ya da şu an satışta değil.";
            case BillingResponseCode.DEVELOPER_ERROR:
                return "Satın alma isteği hatalı (ürün kimliği/türü ya da uygulama Play'den yüklenmemiş).";
            case BillingResponseCode.ITEM_ALREADY_OWNED:
                return "Bu ürüne zaten sahipsiniz.";
            case BillingResponseCode.ITEM_NOT_OWNED:
                return "Bu satın alma bulunamadı (zaten tüketilmiş ya da iade edilmiş olabilir).";
            case BillingResponseCode.NETWORK_ERROR:
                return "Ağ hatası. İnternet bağlantınızı kontrol edip yeniden deneyin.";
            case BillingResponseCode.ERROR:
            default:
                return "Google Play satın alma hatası (kod " + code + ").";
        }
    }
}
