package app.corsaobd;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.json.JSONObject;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/** Üyelik saf mantığı (Firebase / Credential Manager'sız, JVM). */
public class AuthLogicTest {

    // ------------------------------------------------------------ hesap kimliği seçimi

    @Test
    public void hesapKimligi_oturumAcikkenUidHash() {
        assertEquals(VehicleKeys.sha256Hex("uid123"), AuthLogic.accountIdHash("uid123", "cihaz"));
    }

    @Test
    public void hesapKimligi_oturumYokkenCihazHash() {
        assertEquals(VehicleKeys.sha256Hex("cihaz"), AuthLogic.accountIdHash(null, "cihaz"));
        assertEquals(VehicleKeys.sha256Hex("cihaz"), AuthLogic.accountIdHash("  ", "cihaz"));
    }

    @Test
    public void hesapKimligi_ikisiDeYoksaNull() {
        assertNull(AuthLogic.accountIdHash(null, null));
        assertNull(AuthLogic.accountIdHash("", ""));
    }

    @Test
    public void hesapKimligi_64Hex_PlaySiniri() {
        String h = AuthLogic.accountIdHash("bir-firebase-uid", "x");
        assertEquals(64, h.length());
        assertTrue(VehicleKeys.isHash(h));
    }

    /** Satın alma akışı her seferinde güncel kimliği okur (oturum sonradan açılabilir). */
    @Test
    public void satinAlma_oturumAcilincaUidHashGider() {
        final String[] uid = {null};
        final List<String> accs = new ArrayList<>();
        VehicleBilling vb = new VehicleBilling(new VehicleEntitlementStore(new VehicleEntitlementStore.Storage() {
            String j = "{}";
            @Override public String load() { return j; }
            @Override public void save(String json) { j = json; }
        }), new VehicleBilling.Gateway() {
            @Override public void launch(String productId, String acc, String prof) { accs.add(acc); }
            @Override public void consume(String token, VehicleBilling.ConsumeCb cb) { }
        }, new VehicleBilling.Events() {
            @Override public void emit(String type, String json) { }
            @Override public void consumeFailed(String productId, String token, int code) { }
        }, () -> AuthLogic.accountIdHash(uid[0], "cihaz"));

        vb.buy("arac_raporu", "VIN:W0L0SDL0866123456");
        uid[0] = "uid-42";
        vb.buy("arac_raporu", "VIN:W0L0SDL0866123457");
        uid[0] = null;
        vb.buy("arac_raporu", "VIN:W0L0SDL0866123458");

        assertEquals(VehicleKeys.sha256Hex("cihaz"), accs.get(0));
        assertEquals(VehicleKeys.sha256Hex("uid-42"), accs.get(1));
        assertEquals(VehicleKeys.sha256Hex("cihaz"), accs.get(2));
    }

    // ------------------------------------------------------------ NOT_CONFIGURED

    @Test
    public void yapilandirma_firebaseYoksaNotConfigured() {
        assertEquals(AuthLogic.NOT_CONFIGURED, AuthLogic.configError(false, "123.apps.googleusercontent.com"));
    }

    @Test
    public void yapilandirma_webClientIdYoksaNotConfigured() {
        assertEquals(AuthLogic.NOT_CONFIGURED, AuthLogic.configError(true, ""));
        assertEquals(AuthLogic.NOT_CONFIGURED, AuthLogic.configError(true, null));
    }

    @Test
    public void yapilandirma_tamsaHazir() {
        assertNull(AuthLogic.configError(true, "123.apps.googleusercontent.com"));
    }

    @Test
    public void webClientId_onceBuildConfigSonraKaynak() {
        assertEquals("a", AuthLogic.chooseWebClientId("a", "b"));
        assertEquals("b", AuthLogic.chooseWebClientId("", "b"));
        assertEquals("b", AuthLogic.chooseWebClientId(null, " b "));
        assertEquals("", AuthLogic.chooseWebClientId(null, null));
    }

    @Test
    public void notConfigured_hataJson() throws Exception {
        JSONObject o = new JSONObject(AuthLogic.errorJson("signIn", AuthLogic.NOT_CONFIGURED, null));
        assertEquals("signIn", o.getString("op"));
        assertEquals("NOT_CONFIGURED", o.getString("code"));
        assertFalse(o.getString("message").isEmpty());
        assertFalse(o.has("debug"));
    }

    // ------------------------------------------------------------ hata kodları, durum

    @Test
    public void hataKodu_istisnaAdindan() {
        assertEquals(AuthLogic.CANCELLED, AuthLogic.errorCode("androidx.credentials.exceptions.GetCredentialCancellationException"));
        assertEquals(AuthLogic.NO_CREDENTIAL, AuthLogic.errorCode("androidx.credentials.exceptions.NoCredentialException"));
        assertEquals(AuthLogic.NETWORK, AuthLogic.errorCode("com.google.firebase.FirebaseNetworkException"));
        assertEquals(AuthLogic.BAD_CREDENTIAL, AuthLogic.errorCode("com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException"));
        assertEquals(AuthLogic.FIREBASE, AuthLogic.errorCode("com.google.firebase.auth.FirebaseAuthInvalidCredentialsException"));
        assertEquals(AuthLogic.UNKNOWN, AuthLogic.errorCode("java.lang.IllegalStateException"));
        assertEquals(AuthLogic.UNKNOWN, AuthLogic.errorCode(null));
    }

    @Test
    public void durum_oturumYok() throws Exception {
        JSONObject o = new JSONObject(AuthLogic.stateJson(false, null, "x@y", "Ad"));
        assertFalse(o.getBoolean("signedIn"));
        assertEquals("", o.getString("uid"));
        assertEquals("", o.getString("email"));
        assertEquals("", o.getString("displayName"));
        assertFalse(o.getBoolean("configured"));
    }

    @Test
    public void durum_oturumAcik() throws Exception {
        JSONObject o = new JSONObject(AuthLogic.stateJson(true, "u1", "a@b.com", null));
        assertTrue(o.getBoolean("signedIn"));
        assertEquals("u1", o.getString("uid"));
        assertEquals("a@b.com", o.getString("email"));
        assertEquals("", o.getString("displayName"));
        assertTrue(o.getBoolean("configured"));
    }
}
