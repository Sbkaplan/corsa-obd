package app.corsaobd;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * P2: kalıcı araç hakları kaydı. Anahtar satın alma token'ı; her kayıt:
 * {vehKeyHash, productId, orderId, purchaseTime, token, consumed, verified}.
 * Depolama soyut (Android'de SharedPreferences, testte bellek). İş parçacığı güvenli.
 */
final class VehicleEntitlementStore {

    /** Tek JSON metnini okur/yazar. */
    interface Storage {
        String load();
        void save(String json);
    }

    private final Storage storage;

    VehicleEntitlementStore(Storage storage) {
        this.storage = storage;
    }

    private JSONObject all() {
        try {
            String s = storage.load();
            return new JSONObject(s == null || s.isEmpty() ? "{}" : s);
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    /** Bu araç (hash) için hak var mı. */
    synchronized boolean has(String vehKeyHash) {
        if (vehKeyHash == null) return false;
        JSONObject a = all();
        JSONArray k = a.names();
        if (k == null) return false;
        for (int i = 0; i < k.length(); i++) {
            JSONObject r = a.optJSONObject(k.optString(i));
            if (r != null && vehKeyHash.equals(r.optString("vehKeyHash"))) return true;
        }
        return false;
    }

    synchronized JSONObject byToken(String token) {
        if (token == null) return null;
        return all().optJSONObject(token);
    }

    /** Kaydı ekler. Aynı token zaten varsa dokunmaz ve false döner. */
    synchronized boolean add(String vehKeyHash, String productId, String orderId, long purchaseTime,
                             String token, boolean verified) {
        if (token == null || token.isEmpty() || vehKeyHash == null || vehKeyHash.isEmpty()) return false;
        try {
            JSONObject a = all();
            if (a.has(token)) return false;
            JSONObject r = new JSONObject();
            r.put("vehKeyHash", vehKeyHash);
            r.put("productId", productId == null ? "" : productId);
            r.put("orderId", orderId == null ? "" : orderId);
            r.put("purchaseTime", purchaseTime);
            r.put("token", token);
            r.put("consumed", false);
            r.put("verified", verified);
            a.put(token, r);
            storage.save(a.toString());
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    synchronized void markConsumed(String token) {
        try {
            JSONObject a = all();
            JSONObject r = a.optJSONObject(token);
            if (r == null || r.optBoolean("consumed")) return;
            r.put("consumed", true);
            storage.save(a.toString());
        } catch (Exception ignored) { }
    }

    /** Farklı araç sayısı. */
    synchronized int vehicleCount() {
        Set<String> s = new HashSet<>();
        JSONObject a = all();
        JSONArray k = a.names();
        if (k != null) {
            for (int i = 0; i < k.length(); i++) {
                JSONObject r = a.optJSONObject(k.optString(i));
                if (r != null) s.add(r.optString("vehKeyHash"));
            }
        }
        return s.size();
    }

    /** Tüketilmemiş kayıtların token'ları. */
    synchronized List<String> unconsumedTokens() {
        List<String> out = new ArrayList<>();
        JSONObject a = all();
        JSONArray k = a.names();
        if (k != null) {
            for (int i = 0; i < k.length(); i++) {
                JSONObject r = a.optJSONObject(k.optString(i));
                if (r != null && !r.optBoolean("consumed")) out.add(r.optString("token"));
            }
        }
        return out;
    }

    /** JS'e liste (purchaseTime'a göre artan). */
    synchronized JSONArray list() {
        List<JSONObject> rs = new ArrayList<>();
        JSONObject a = all();
        JSONArray k = a.names();
        if (k != null) {
            for (int i = 0; i < k.length(); i++) {
                JSONObject r = a.optJSONObject(k.optString(i));
                if (r != null) rs.add(r);
            }
        }
        rs.sort((x, y) -> Long.compare(x.optLong("purchaseTime"), y.optLong("purchaseTime")));
        JSONArray out = new JSONArray();
        for (JSONObject r : rs) out.put(r);
        return out;
    }
}
