package app.corsaobd;

import android.app.Activity;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.util.Log;

import androidx.core.content.ContextCompat;
import androidx.credentials.ClearCredentialStateRequest;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.ClearCredentialException;
import androidx.credentials.exceptions.GetCredentialException;

import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;

import org.json.JSONObject;

import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Üyelik: yerel "Google ile giriş" (Credential Manager + googleid) → Firebase Auth (idToken).
 * WebView içinde Google OAuth yapılamaz (Google gömülü tarayıcıyı engeller); bu yüzden giriş yereldir.
 * Sonuçlar AndroidOBD_onEvent('auth-…', msg) olaylarıyla döner. Sözleşme: docs/ANDROID-KOPRU.md › "Üyelik (auth)".
 *
 * google-services.json olmadan derlenirse FirebaseApp başlatılmaz → her işlem auth-error NOT_CONFIGURED.
 */
final class AuthBridge implements BillingBridge.UidSource {

    interface Emitter { void emit(String type, String msg); }

    private interface TokenCb { void ok(String idToken); }

    private static final String TAG = "uyelik";

    private final Activity activity;
    private final Emitter out;
    private final Executor main;
    private final String webClientId;
    private final boolean firebaseReady;
    private final AtomicBoolean busy = new AtomicBoolean(false);
    private CredentialManager cm;

    AuthBridge(Activity activity, Emitter out) {
        this.activity = activity;
        this.out = out;
        this.main = ContextCompat.getMainExecutor(activity);
        boolean ready;
        try {
            ready = !FirebaseApp.getApps(activity).isEmpty();
        } catch (Throwable t) {
            ready = false;
        }
        this.firebaseReady = ready;
        String res = "";
        try {
            int id = activity.getResources().getIdentifier("default_web_client_id", "string", activity.getPackageName());
            if (id != 0) res = activity.getString(id);
        } catch (Throwable ignored) { }
        this.webClientId = AuthLogic.chooseWebClientId(BuildConfig.GOOGLE_WEB_CLIENT_ID, res);
        if (!configured()) Log.i(TAG, "Üyelik yapılandırılmamış (google-services.json / web client id yok).");
    }

    boolean configured() {
        return AuthLogic.configError(firebaseReady, webClientId) == null;
    }

    private FirebaseAuth auth() {
        return firebaseReady ? FirebaseAuth.getInstance() : null;
    }

    private FirebaseUser user() {
        try {
            FirebaseAuth a = auth();
            return a == null ? null : a.getCurrentUser();
        } catch (Throwable t) {
            return null;
        }
    }

    /** Oturum açık kullanıcının uid'i (satın almada obfuscatedAccountId için); yoksa null. */
    @Override
    public String uid() {
        FirebaseUser u = user();
        return u == null ? null : u.getUid();
    }

    String state() {
        FirebaseUser u = user();
        return u == null ? AuthLogic.stateJson(configured(), null, null, null)
                : AuthLogic.stateJson(configured(), u.getUid(), u.getEmail(), u.getDisplayName());
    }

    // ------------------------------------------------------------ işlemler

    void signIn() {
        main.execute(() -> {
            if (!configured()) { error("signIn", AuthLogic.NOT_CONFIGURED, null); return; }
            if (!busy.compareAndSet(false, true)) { error("signIn", AuthLogic.BUSY, null); return; }
            googleIdToken("signIn", idToken -> {
                AuthCredential cred = GoogleAuthProvider.getCredential(idToken, null);
                auth().signInWithCredential(cred).addOnCompleteListener(activity, t -> {
                    busy.set(false);
                    if (t.isSuccessful()) {
                        out.emit("auth-signed-in", state());
                    } else {
                        fail("signIn", t.getException());
                    }
                });
            });
        });
    }

    void signOut() {
        main.execute(() -> {
            if (!configured()) { error("signOut", AuthLogic.NOT_CONFIGURED, null); return; }
            String old = uid();
            try { auth().signOut(); } catch (Throwable ignored) { }
            clearCredentialState();
            out.emit("auth-signed-out", uidJson(old));
        });
    }

    /** Play kuralı: uygulama içinden hesap silme. Son giriş eskiyse Google ile yeniden doğrulayıp siler. */
    void deleteAccount() {
        main.execute(() -> {
            if (!configured()) { error("delete", AuthLogic.NOT_CONFIGURED, null); return; }
            final FirebaseUser u = user();
            if (u == null) { error("delete", AuthLogic.NOT_SIGNED_IN, null); return; }
            if (!busy.compareAndSet(false, true)) { error("delete", AuthLogic.BUSY, null); return; }
            final String id = u.getUid();
            u.delete().addOnCompleteListener(activity, t -> {
                if (t.isSuccessful()) { deleted(id); return; }
                if (!(t.getException() instanceof FirebaseAuthRecentLoginRequiredException)) {
                    busy.set(false);
                    fail("delete", t.getException());
                    return;
                }
                // Yeniden doğrulama gerekiyor: Google hesabını yeniden seçtir.
                googleIdToken("delete", idToken -> u.reauthenticate(GoogleAuthProvider.getCredential(idToken, null))
                        .addOnCompleteListener(activity, r -> {
                            if (!r.isSuccessful()) { busy.set(false); fail("delete", r.getException()); return; }
                            u.delete().addOnCompleteListener(activity, d -> {
                                if (d.isSuccessful()) deleted(id);
                                else { busy.set(false); fail("delete", d.getException()); }
                            });
                        }));
            });
        });
    }

    private void deleted(String uid) {
        busy.set(false);
        try { auth().signOut(); } catch (Throwable ignored) { }
        clearCredentialState();
        out.emit("auth-deleted", uidJson(uid));
    }

    // ------------------------------------------------------------ Credential Manager

    /** "Sign in with Google" penceresi → Google idToken. Hata olursa auth-error gönderir ve busy'yi bırakır. */
    private void googleIdToken(String op, TokenCb cb) {
        try {
            if (cm == null) cm = CredentialManager.create(activity);
            GetSignInWithGoogleOption opt = new GetSignInWithGoogleOption.Builder(webClientId).build();
            GetCredentialRequest req = new GetCredentialRequest.Builder().addCredentialOption(opt).build();
            cm.getCredentialAsync(activity, req, new CancellationSignal(), main,
                    new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                        @Override
                        public void onResult(GetCredentialResponse r) {
                            Credential c = r.getCredential();
                            if (c instanceof CustomCredential
                                    && GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(c.getType())) {
                                try {
                                    Bundle data = c.getData();
                                    String tok = GoogleIdTokenCredential.createFrom(data).getIdToken();
                                    cb.ok(tok);
                                } catch (Throwable e) {
                                    busy.set(false);
                                    error(op, AuthLogic.BAD_CREDENTIAL, e.getClass().getSimpleName());
                                }
                            } else {
                                busy.set(false);
                                error(op, AuthLogic.BAD_CREDENTIAL, c == null ? "null" : c.getType());
                            }
                        }

                        @Override
                        public void onError(GetCredentialException e) {
                            busy.set(false);
                            fail(op, e);
                        }
                    });
        } catch (Throwable e) {
            busy.set(false);
            fail(op, e);
        }
    }

    private void clearCredentialState() {
        try {
            if (cm == null) cm = CredentialManager.create(activity);
            cm.clearCredentialStateAsync(new ClearCredentialStateRequest(), new CancellationSignal(), main,
                    new CredentialManagerCallback<Void, ClearCredentialException>() {
                        @Override public void onResult(Void v) { }
                        @Override public void onError(ClearCredentialException e) { Log.w(TAG, "clearCredentialState", e); }
                    });
        } catch (Throwable e) {
            Log.w(TAG, "clearCredentialState", e);
        }
    }

    // ------------------------------------------------------------ olaylar

    private void fail(String op, Throwable e) {
        String name = e == null ? "" : e.getClass().getName();
        Log.w(TAG, op + " başarısız", e);
        error(op, AuthLogic.errorCode(name), e == null ? null : e.getClass().getSimpleName());
    }

    private void error(String op, String code, String debug) {
        out.emit("auth-error", AuthLogic.errorJson(op, code, debug));
    }

    private static String uidJson(String uid) {
        JSONObject o = new JSONObject();
        try { o.put("uid", uid == null ? "" : uid); } catch (Exception ignored) { }
        return o.toString();
    }
}
