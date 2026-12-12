package app.corsaobd;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

/** P2: araç başına satın alma mantığı (Play Billing'siz, JVM). */
public class VehicleBillingTest {

    private static final String VIN = "VIN:W0L0SDL0866123456";
    private static final String ACC = VehicleKeys.sha256Hex("cihaz-hesap");

    /** Bellek içi depolama. */
    static final class Mem implements VehicleEntitlementStore.Storage {
        String json = "{}";
        int saves;
        boolean fail;
        @Override public String load() { return json; }
        @Override public void save(String j) {
            if (fail) throw new RuntimeException("disk dolu");
            json = j; saves++;
        }
    }

    /** Sahte Play: başlatılan akışlar ve consume istekleri kaydedilir; consume sonucu elle verilir. */
    static final class FakeGw implements VehicleBilling.Gateway {
        final List<String[]> launches = new ArrayList<>();
        final List<String> consumeTokens = new ArrayList<>();
        final List<VehicleBilling.ConsumeCb> cbs = new ArrayList<>();
        Mem mem;
        String storeAtConsume;
        @Override public void launch(String productId, String acc, String prof) {
            launches.add(new String[]{productId, acc, prof});
        }
        @Override public void consume(String token, VehicleBilling.ConsumeCb cb) {
            storeAtConsume = mem.json;   // consume anında hak kaydı diske yazılmış mı
            consumeTokens.add(token);
            cbs.add(cb);
        }
    }

    static final class Ev implements VehicleBilling.Events {
        final List<String[]> events = new ArrayList<>();
        final List<Integer> consumeFails = new ArrayList<>();
        @Override public void emit(String type, String json) { events.add(new String[]{type, json}); }
        @Override public void consumeFailed(String productId, String token, int code) { consumeFails.add(code); }
        String[] last(String type) {
            for (int i = events.size() - 1; i >= 0; i--) if (events.get(i)[0].equals(type)) return events.get(i);
            return null;
        }
        int count(String type) {
            int n = 0;
            for (String[] e : events) if (e[0].equals(type)) n++;
            return n;
        }
    }

    private Mem mem;
    private FakeGw gw;
    private Ev ev;
    private VehicleBilling vb;

    @Before
    public void setUp() {
        mem = new Mem();
        gw = new FakeGw();
        gw.mem = mem;
        ev = new Ev();
        vb = new VehicleBilling(new VehicleEntitlementStore(mem), gw, ev, ACC);
    }

    private VehicleBilling.PurchaseInfo purchase(String vehKey, String token, String verify) {
        return new VehicleBilling.PurchaseInfo("arac_raporu", "GPA.1234-" + token, 1765500000000L, token,
                VehicleKeys.hash(vehKey), verify);
    }

    // ------------------------------------------------------------ hash

    @Test
    public void hash_bilinenDeger() {
        // echo -n abc | sha256sum
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", VehicleKeys.hash("abc"));
    }

    @Test
    public void hash_64HexVeOlduguGibi() {
        String h = VehicleKeys.hash(VIN);
        assertEquals(64, h.length());
        assertTrue(VehicleKeys.isHash(h));
        assertEquals(h, VehicleKeys.hash(VIN));
        // Java normalleştirmez: küçük harf / boşluk farklı hash verir (normalleştirme JS'in işi).
        assertFalse(h.equals(VehicleKeys.hash(VIN.toLowerCase())));
        assertFalse(h.equals(VehicleKeys.hash(VIN + " ")));
    }

    @Test
    public void hash_bosGecersiz() {
        assertNull(VehicleKeys.hash(null));
        assertNull(VehicleKeys.hash(""));
        assertNull(VehicleKeys.hash("   "));
    }

    // ------------------------------------------------------------ satın alma başlatma

    @Test
    public void buy_hakYoksaAkisiBaslatirVeKimlikleriGonderir() {
        assertNull(vb.buy("arac_raporu", VIN));
        assertEquals(1, gw.launches.size());
        String[] l = gw.launches.get(0);
        assertEquals("arac_raporu", l[0]);
        assertEquals(ACC, l[1]);
        assertEquals(VehicleKeys.hash(VIN), l[2]);
        assertTrue(l[1].length() <= 64 && l[2].length() <= 64);
    }

    @Test
    public void buy_gecersizAracBaslatmaz() throws Exception {
        assertEquals(VehicleBilling.BAD_VEHICLE, vb.buy("arac_raporu", ""));
        assertTrue(gw.launches.isEmpty());
        assertEquals("BAD_VEHICLE", new JSONObject(ev.last("billing-error")[1]).getString("code"));
    }

    @Test
    public void buy_hakVarsaAlreadyUnlocked() throws Exception {
        vb.onPurchase(purchase(VIN, "t1", "ok"), true);
        gw.launches.clear();
        assertEquals(VehicleBilling.ALREADY_UNLOCKED, vb.buy("arac_raporu", VIN));
        assertTrue(gw.launches.isEmpty());
        JSONObject e = new JSONObject(ev.last("billing-error")[1]);
        assertEquals("buy", e.getString("op"));
        assertEquals("ALREADY_UNLOCKED", e.getString("code"));
        assertEquals("Bu araç için rapor hakkınız zaten var.", e.getString("message"));
        // Başka araç için satın alma serbest.
        assertNull(vb.buy("arac_raporu", "VIN:WVWZZZ1JZXW000001"));
        assertEquals(1, gw.launches.size());
    }

    @Test
    public void buy_tuketildiktenSonraDaAyniAracIcinTekrarSatinAlinamaz() {
        vb.onPurchase(purchase(VIN, "t1", "ok"), true);
        gw.cbs.get(0).done(VehicleBilling.OK);
        assertEquals(VehicleBilling.ALREADY_UNLOCKED, vb.buy("arac_raporu", VIN));
    }

    @Test
    public void buy_50AracSiniri() {
        for (int i = 0; i < VehicleBilling.MAX_VEHICLES; i++) {
            vb.onPurchase(purchase("VIN:ARAC" + i, "t" + i, "ok"), true);
        }
        assertEquals(VehicleBilling.MAX_VEHICLES, vb.store().vehicleCount());
        assertEquals(VehicleBilling.VEHICLE_LIMIT, vb.buy("arac_raporu", "VIN:YENI"));
        // Hakkı olan araç için yine ALREADY_UNLOCKED.
        assertEquals(VehicleBilling.ALREADY_UNLOCKED, vb.buy("arac_raporu", "VIN:ARAC3"));
    }

    // ------------------------------------------------------------ satın alma gelince

    @Test
    public void satinAlma_hakKaydiSonraConsume() throws Exception {
        assertTrue(vb.onPurchase(purchase(VIN, "t1", "ok"), true));
        // Consume çağrıldığında kayıt diske yazılmış olmalı.
        assertEquals(1, gw.consumeTokens.size());
        assertTrue(new JSONObject(gw.storeAtConsume).has("t1"));

        JSONObject u = new JSONObject(ev.last("billing-vehicle-unlocked")[1]);
        assertEquals(VehicleKeys.hash(VIN), u.getString("vehKey"));
        assertEquals("GPA.1234-t1", u.getString("orderId"));
        assertTrue(u.getBoolean("verified"));

        JSONArray list = vb.store().list();
        assertEquals(1, list.length());
        JSONObject r = list.getJSONObject(0);
        assertEquals(VehicleKeys.hash(VIN), r.getString("vehKeyHash"));
        assertEquals("arac_raporu", r.getString("productId"));
        assertEquals("GPA.1234-t1", r.getString("orderId"));
        assertEquals(1765500000000L, r.getLong("purchaseTime"));
        assertEquals("t1", r.getString("token"));
        assertFalse(r.getBoolean("consumed"));

        gw.cbs.get(0).done(VehicleBilling.OK);
        assertTrue(vb.store().list().getJSONObject(0).getBoolean("consumed"));
        assertEquals(1, ev.count("billing-consumed"));
        assertTrue(vb.has(VIN));
    }

    @Test
    public void satinAlma_imzaBasarisizHakVermezTuketmez() {
        assertFalse(vb.onPurchase(purchase(VIN, "t1", PurchaseVerifier.FAILED), true));
        assertFalse(vb.has(VIN));
        assertTrue(gw.consumeTokens.isEmpty());
        assertEquals(0, ev.count("billing-vehicle-unlocked"));
    }

    @Test
    public void satinAlma_anahtarsizDerlemeHakVerirAmaVerifiedFalse() throws Exception {
        vb.onPurchase(purchase(VIN, "t1", PurchaseVerifier.SKIPPED), true);
        assertTrue(vb.has(VIN));
        assertFalse(new JSONObject(ev.last("billing-vehicle-unlocked")[1]).getBoolean("verified"));
    }

    @Test
    public void satinAlma_kayitYazilamazsaTuketmez() {
        mem.fail = true;
        assertFalse(vb.onPurchase(purchase(VIN, "t1", "ok"), true));
        assertTrue(gw.consumeTokens.isEmpty());
        assertEquals(0, ev.count("billing-vehicle-unlocked"));
    }

    @Test
    public void satinAlma_profilYoksaIslenmez() {
        VehicleBilling.PurchaseInfo p = new VehicleBilling.PurchaseInfo("arac_raporu", "o", 1, "t1", "", "ok");
        assertFalse(vb.onPurchase(p, true));
        assertTrue(gw.consumeTokens.isEmpty());
    }

    @Test
    public void consumeBasarisiz_sonrakiAcilistaTekrarDener_cifteKayitYok() {
        vb.onPurchase(purchase(VIN, "t1", "ok"), true);
        gw.cbs.get(0).done(6);   // ERROR
        assertEquals(Collections.singletonList(6), ev.consumeFails);
        assertFalse(vb.store().list().optJSONObject(0).optBoolean("consumed"));
        int saves = mem.saves;

        // Sonraki açılış: Play satın alımı yine döndürür (fresh=false).
        vb.onPurchase(purchase(VIN, "t1", "ok"), false);
        assertEquals(saves, mem.saves);                         // kayıt tekrar yazılmadı
        assertEquals(1, ev.count("billing-vehicle-unlocked"));  // olay tekrar gönderilmedi
        assertEquals(2, gw.consumeTokens.size());               // ama consume yeniden denendi
        gw.cbs.get(1).done(VehicleBilling.OK);
        assertTrue(vb.store().list().optJSONObject(0).optBoolean("consumed"));
        assertEquals(1, vb.store().list().length());
    }

    @Test
    public void consume_yoldaykenIkinciIstekGonderilmez() {
        vb.onPurchase(purchase(VIN, "t1", "ok"), true);
        vb.onPurchase(purchase(VIN, "t1", "ok"), false);
        assertEquals(1, gw.consumeTokens.size());
    }

    @Test
    public void consume_itemNotOwnedTuketilmisSayilir() {
        vb.onPurchase(purchase(VIN, "t1", "ok"), true);
        gw.cbs.get(0).done(VehicleBilling.ITEM_NOT_OWNED);
        assertTrue(vb.store().list().optJSONObject(0).optBoolean("consumed"));
        assertTrue(ev.consumeFails.isEmpty());
    }

    @Test
    public void reconcile_playDondurmuyorsaConsumedIsaretlenir() {
        vb.onPurchase(purchase(VIN, "t1", "ok"), true);
        gw.cbs.get(0).done(6);
        vb.reconcile(new HashSet<>(Collections.singletonList("t1")));
        assertFalse(vb.store().list().optJSONObject(0).optBoolean("consumed"));
        vb.reconcile(new HashSet<>());
        assertTrue(vb.store().list().optJSONObject(0).optBoolean("consumed"));
        assertTrue(vb.has(VIN));   // hak silinmez
    }

    @Test
    public void kalicilik_yeniNesneAyniDepodanOkur() {
        vb.onPurchase(purchase(VIN, "t1", "ok"), true);
        VehicleBilling vb2 = new VehicleBilling(new VehicleEntitlementStore(mem), gw, ev, ACC);
        assertTrue(vb2.has(VIN));
        assertNotNull(vb2.store().byToken("t1"));
        assertEquals(VehicleBilling.ALREADY_UNLOCKED, vb2.buy("arac_raporu", VIN));
    }
}
