package app.corsaobd;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.app.PendingIntent;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.content.BroadcastReceiver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.hardware.usb.UsbDevice;
import android.hardware.usb.UsbDeviceConnection;
import android.hardware.usb.UsbManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.ValueCallback;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;
import android.view.DisplayCutout;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import com.hoho.android.usbserial.driver.Ch34xSerialDriver;
import com.hoho.android.usbserial.driver.Cp21xxSerialDriver;
import com.hoho.android.usbserial.driver.FtdiSerialDriver;
import com.hoho.android.usbserial.driver.ProlificSerialDriver;
import com.hoho.android.usbserial.driver.UsbSerialDriver;
import com.hoho.android.usbserial.driver.UsbSerialPort;
import com.hoho.android.usbserial.driver.UsbSerialProber;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.Closeable;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ConnectException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import androidx.core.content.FileProvider;

/**
 * Karakutu (eski adı Corsa OBD): arayüz assets/index.html içindeki web uygulaması.
 * Bu sınıf onu tam ekran gösterir ve OBD adaptörü bağlantılarını
 * (klasik Bluetooth SPP, Wi-Fi TCP, USB-OTG seri) window.AndroidOBD köprüsüyle
 * JavaScript'e açar. Sözleşme: docs/ANDROID-KOPRU.md
 */
public class MainActivity extends Activity {

    private static final UUID SPP = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");
    private static final String ACTION_USB_PERMISSION = "app.corsaobd.USB_PERMISSION";
    private static final String WIFI_HOST = "192.168.0.10";
    private static final int WIFI_PORT = 35000;
    private static final int WIFI_TIMEOUT_MS = 5000;
    private static final int[] USB_BAUDS = {38400, 9600, 115200};

    /** Açık bağlantı (BT / Wi-Fi / USB) için ortak arayüz. */
    private interface Link {
        void write(byte[] b) throws IOException;
        void close();
    }

    /** Okuma döngüsü kaynağı: -1 akış bitti, 0 veri yok, >0 okunan bayt. */
    private interface Source {
        int read(byte[] buf) throws IOException;
    }

    private WebView web;
    private UsbManager usb;
    /** Google Play Faturalandırma (P1). */
    private BillingBridge billing;
    /** Üyelik: Google ile giriş + Firebase Auth (yapılandırma yoksa NOT_CONFIGURED). */
    private AuthBridge auth;
    /** Salt okunur izin listesi (A3): araca giden her satır yazılmadan önce denetlenir. */
    // RO_NATIVE_CONFIRM açıkken Mod 04 her zaman katı: yerel onay atlanarak "04" yazılamasın.
    private final ReadOnlyGuard guard = new ReadOnlyGuard(BuildConfig.RO_STRICT_CLEAR || BuildConfig.RO_NATIVE_CONFIRM);

    private static final int REQ_BT = 1;
    private static final int REQ_NOTIF = 2;
    private static final int REQ_FILE = 3;

    /** input type=file seçicisinin bekleyen geri çağrısı (onShowFileChooser). */
    private ValueCallback<Uri[]> fileCb;
    /** Bu oturumda bildirim izni bir kez istendi mi (fgStart). */
    private boolean notifAsked;
    /** WebView çökme/yeniden kurulma sayacı (kısa sürede çok çökerse döngüye girmesin). */
    private int renderCrashes;
    private long renderCrashWindow;
    /** Yeniden kurulan sayfa yüklenince JS'e gönderilecek 'renderer-restarted' iletisi (null: yok). */
    private String restartMsg;
    /** Bağlı bağlantı türü ("bt"/"wifi"/"usb"), 'renderer-restarted' iletisi için. */
    private volatile String linkKind = "";
    private final Handler ui = new Handler(Looper.getMainLooper());
    private Object backCallback;

    /** Son güvenli alan boşlukları (CSS px = dp): üst, alt, sol, sağ. */
    private volatile int insetT, insetB, insetL, insetR;

    private final Object lock = new Object();
    /** Her yeni bağlantı/kapatma oturum numarasını artırır; eski iş parçacıkları sessizce biter. */
    private volatile int gen;
    private Link link;
    /** Bağlanma sürerken kapatılabilmesi için yarım açılmış soket/port. */
    private Closeable pending;

    private String usbPendingId;
    private int usbPendingBaud;

    private final BroadcastReceiver usbReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            if (!ACTION_USB_PERMISSION.equals(i.getAction())) return;
            boolean ok = i.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false);
            String id = usbPendingId;
            int baud = usbPendingBaud;
            usbPendingId = null;
            if (ok) {
                js("AndroidOBD_onEvent", "perm", "usb");
                if (id != null) startUsb(id, baud);
            } else {
                js("AndroidOBD_onEvent", "error", "USB izni verilmedi.");
            }
        }
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        usb = (UsbManager) getSystemService(Context.USB_SERVICE);
        IntentFilter f = new IntentFilter(ACTION_USB_PERMISSION);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(usbReceiver, f, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(usbReceiver, f);
        }

        auth = new AuthBridge(this, (type, msg) -> js("AndroidOBD_onEvent", type, msg));
        billing = new BillingBridge(this, (type, msg) -> js("AndroidOBD_onEvent", type, msg));
        // Oturum açıksa satın almada obfuscatedAccountId = sha256(uid); değilse cihaz kimliği (eski davranış).
        billing.setUidSource(auth);
        billing.start();

        createWebView();
        registerBack();

        // Uygulama USB adaptör takılınca açıldıysa, sayfa yüklendikten sonra bildir.
        final Intent start = getIntent();
        if (start != null && UsbManager.ACTION_USB_DEVICE_ATTACHED.equals(start.getAction())) {
            web.postDelayed(() -> usbAttached(start), 2500);
        }
    }

    /** WebView'i kurar ve index.html'yi yükler. Renderer çöktüğünde de yeniden çağrılır. */
    private void createWebView() {
        web = new WebView(this);
        web.setBackgroundColor(0xFF0A0D12);
        setContentView(web);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(false);
        s.setMediaPlaybackRequiresUserGesture(false);

        web.addJavascriptInterface(new Bridge(), "AndroidOBD");
        web.setWebChromeClient(new WebChromeClient() {
            // input type=file (ör. "Model yükle (.glb)") APK'da da çalışsın.
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams params) {
                return openFileChooser(cb, params);
            }
        });
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                return openExternal(r.getUrl());
            }

            @Override
            @SuppressWarnings("deprecation")
            public boolean shouldOverrideUrlLoading(WebView v, String url) {
                return openExternal(Uri.parse(url));
            }

            @Override
            public void onPageFinished(WebView v, String url) {
                super.onPageFinished(v, url);
                pushInsets();
                if (billing != null) billing.onPageReady();
                if (restartMsg != null) {
                    final String m = restartMsg;
                    restartMsg = null;
                    js("AndroidOBD_onEvent", "renderer-restarted", m);
                }
            }

            /** WebView işlemcisi çöktü / bellek için öldürüldü: uygulama kapanmasın, sayfa yeniden kurulsun. */
            @Override
            public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail detail) {
                boolean crashed = Build.VERSION.SDK_INT < 26 || detail == null || detail.didCrash();
                android.util.Log.e("webview", "Renderer gitti (çöktü=" + crashed + ")");
                recoverRenderer(v, crashed);
                return true;
            }
        });
        // Android 15+ (targetSdk 35+) kenardan kenara: sistem çubukları + çentik boşluklarını
        // CSS değişkenleri (--sat/--sab/--sal/--sar) olarak sayfaya ilet.
        web.setOnApplyWindowInsetsListener((v, insets) -> {
            readInsets(insets);
            pushInsets();
            return insets;
        });
        web.loadUrl("file:///android_asset/index.html");
        hideBars();
        web.requestApplyInsets();
    }

    /**
     * Renderer çökmesi (P0-9): eski WebView atılır, yenisi kurulur; sayfa yüklenince
     * AndroidOBD_onEvent('renderer-restarted', '{"crashed":true,"link":"bt","count":1}').
     * Sayfanın durumu (JS belleği) kaybolduğu için açık OBD bağlantısı kapatılır ve ön plan hizmeti durdurulur;
     * JS yeniden bağlanır. 60 sn içinde 3'ten fazla çökmede döngüye girmemek için 5 sn beklenir.
     */
    private void recoverRenderer(WebView dead, boolean crashed) {
        final String kind = linkKind;
        closeLink();
        stopFg();
        if (fileCb != null) { try { fileCb.onReceiveValue(null); } catch (Exception ignored) { } fileCb = null; }
        try {
            ViewGroup parent = (ViewGroup) dead.getParent();
            if (parent != null) parent.removeView(dead);
            dead.destroy();
        } catch (Exception ignored) { }
        if (web == dead) web = null;

        long now = System.currentTimeMillis();
        if (now - renderCrashWindow > 60_000L) { renderCrashWindow = now; renderCrashes = 0; }
        renderCrashes++;
        try {
            JSONObject o = new JSONObject();
            o.put("crashed", crashed);
            o.put("link", kind == null ? "" : kind);
            o.put("count", renderCrashes);
            restartMsg = o.toString();
        } catch (Exception e) {
            restartMsg = "{}";
        }
        long delay = renderCrashes > 3 ? 5000 : 0;
        ui.postDelayed(() -> { if (!isFinishing() && !isDestroyed()) createWebView(); }, delay);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent != null && UsbManager.ACTION_USB_DEVICE_ATTACHED.equals(intent.getAction())) {
            usbAttached(intent);
        }
    }

    @SuppressWarnings("deprecation")
    private void usbAttached(Intent intent) {
        UsbDevice d = intent.getParcelableExtra(UsbManager.EXTRA_DEVICE);
        js("AndroidOBD_onEvent", "usb-attached", d == null ? "" : usbId(d));
    }

    /** file:// sayfaları WebView'de kalır; diğer bağlantılar (http, mailto…) dış uygulamada açılır. */
    private boolean openExternal(Uri u) {
        String sc = u == null ? null : u.getScheme();
        if (sc == null || "file".equals(sc) || "about".equals(sc) || "data".equals(sc) || "blob".equals(sc) || "javascript".equals(sc)) return false;
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, u));
        } catch (Exception ignored) {
        }
        return true;
    }

    @SuppressWarnings("deprecation")
    private void readInsets(WindowInsets in) {
        int t, b, l, r;
        if (Build.VERSION.SDK_INT >= 30) {
            android.graphics.Insets i = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            t = i.top; b = i.bottom; l = i.left; r = i.right;
        } else {
            t = in.getSystemWindowInsetTop(); b = in.getSystemWindowInsetBottom();
            l = in.getSystemWindowInsetLeft(); r = in.getSystemWindowInsetRight();
            if (Build.VERSION.SDK_INT >= 28) {
                DisplayCutout c = in.getDisplayCutout();
                if (c != null) {
                    t = Math.max(t, c.getSafeInsetTop()); b = Math.max(b, c.getSafeInsetBottom());
                    l = Math.max(l, c.getSafeInsetLeft()); r = Math.max(r, c.getSafeInsetRight());
                }
            }
        }
        float d = getResources().getDisplayMetrics().density;
        if (d <= 0) d = 1;
        insetT = Math.round(t / d); insetB = Math.round(b / d);
        insetL = Math.round(l / d); insetR = Math.round(r / d);
    }

    private String insetsJson() {
        return "{\"top\":" + insetT + ",\"bottom\":" + insetB + ",\"left\":" + insetL + ",\"right\":" + insetR + "}";
    }

    /** Boşlukları :root CSS değişkenleri (--sat/--sab/--sal/--sar) olarak yazar. */
    private void pushInsets() {
        final String code = "(function(){var s=document.documentElement&&document.documentElement.style;if(!s)return;"
                + "s.setProperty('--sat','" + insetT + "px');s.setProperty('--sab','" + insetB + "px');"
                + "s.setProperty('--sal','" + insetL + "px');s.setProperty('--sar','" + insetR + "px');})()";
        runOnUiThread(() -> { if (web != null) web.evaluateJavascript(code, null); });
    }

    private void hideBars() {
        web.setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideBars();
    }

    /** Android 13+ (targetSdk 36 / Android 16'da onBackPressed çağrılmaz): OnBackInvokedCallback. */
    private void registerBack() {
        if (Build.VERSION.SDK_INT < 33) return;
        OnBackInvokedCallback cb = this::handleBack;
        getOnBackInvokedDispatcher().registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, cb);
        backCallback = cb;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        handleBack();
    }

    /**
     * Geri tuşu: WebView geçmişi varsa geri (ör. site/kosullar.html → index.html).
     * Yoksa JS'e 'back' olayı: AndroidOBD_onEvent('back','') true döndürürse JS işledi (pencere kapattı vb.).
     * İşlemezse uygulama arka plana alınır (kapatılmaz: bağlantı / test sürer).
     */
    private void handleBack() {
        if (web == null) { moveTaskToBack(true); return; }
        if (web.canGoBack()) { web.goBack(); return; }
        String code = "(function(){try{var f=window.AndroidOBD_onEvent;return !!(f&&f('back','')===true);}catch(e){return false;}})()";
        web.evaluateJavascript(code, r -> {
            if (!"true".equals(r)) moveTaskToBack(true);
        });
    }

    /** JavaScript'te window[fn](arg1, arg2...) çağırır. */
    private void js(String fn, String... args) {
        StringBuilder sb = new StringBuilder("window.").append(fn).append("&&window.").append(fn).append('(');
        for (int i = 0; i < args.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(JSONObject.quote(args[i] == null ? "" : args[i]));
        }
        sb.append(')');
        final String code = sb.toString();
        runOnUiThread(() -> { if (web != null) web.evaluateJavascript(code, null); });
    }

    private boolean hasPerm() {
        if (Build.VERSION.SDK_INT >= 31) {
            return checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        if (requestCode == REQ_NOTIF) {
            boolean ok = results != null && results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED;
            js("AndroidOBD_onEvent", "notif", ok ? "ok" : "denied");
            return;
        }
        js("AndroidOBD_onEvent", "perm", hasPerm() ? "ok" : "denied");
    }

    // ---------------------------------------------------------------- ön plan hizmeti (P0-10)

    private void startFg(String text) {
        if (Build.VERSION.SDK_INT >= 33 && !notifAsked
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notifAsked = true;
            runOnUiThread(() -> requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF));
        }
        Intent i = new Intent(this, ObdService.class);
        if (text != null && !text.trim().isEmpty()) i.putExtra(ObdService.EXTRA_TEXT, text.trim());
        try {
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(i);
            else startService(i);
        } catch (Exception e) {
            // Android 12+: uygulama arka plandayken başlatılamaz (ForegroundServiceStartNotAllowedException).
            js("AndroidOBD_onEvent", "fg", "error: " + e.getClass().getSimpleName());
        }
    }

    private void stopFg() {
        try { stopService(new Intent(this, ObdService.class)); } catch (Exception ignored) { }
    }

    // ---------------------------------------------------------------- dosya seçici (input type=file)

    private boolean openFileChooser(ValueCallback<Uri[]> cb, WebChromeClient.FileChooserParams params) {
        if (fileCb != null) { try { fileCb.onReceiveValue(null); } catch (Exception ignored) { } }
        fileCb = cb;
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        // accept=".glb" gibi uzantılar MIME değildir: Android'de yalnızca "x/y" biçimindekiler süzgece girer.
        List<String> mimes = new ArrayList<>();
        String[] acc = params == null ? null : params.getAcceptTypes();
        if (acc != null) {
            for (String a : acc) {
                if (a == null) continue;
                for (String t : a.split(",")) {
                    t = t.trim();
                    if (t.contains("/") && !mimes.contains(t)) mimes.add(t);
                }
            }
        }
        boolean onlyMime = acc != null && mimes.size() > 0;
        for (String a : acc == null ? new String[0] : acc) {
            if (a != null && a.contains(".")) onlyMime = false;   // uzantı da var → her dosyayı göster
        }
        if (onlyMime && mimes.size() == 1) {
            i.setType(mimes.get(0));
        } else {
            i.setType("*/*");
            if (onlyMime) i.putExtra(Intent.EXTRA_MIME_TYPES, mimes.toArray(new String[0]));
        }
        if (params != null && params.getMode() == WebChromeClient.FileChooserParams.MODE_OPEN_MULTIPLE) {
            i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        }
        try {
            startActivityForResult(Intent.createChooser(i, "Dosya seçin"), REQ_FILE);
            return true;
        } catch (Exception e) {
            fileCb = null;
            js("AndroidOBD_onEvent", "error", "Dosya seçici açılamadı: " + e.getMessage());
            return false;
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode != REQ_FILE) { super.onActivityResult(requestCode, resultCode, data); return; }
        ValueCallback<Uri[]> cb = fileCb;
        fileCb = null;
        if (cb == null) return;
        Uri[] res = null;
        if (resultCode == RESULT_OK && data != null) {
            ClipData cd = data.getClipData();
            if (cd != null && cd.getItemCount() > 0) {
                res = new Uri[cd.getItemCount()];
                for (int k = 0; k < res.length; k++) res[k] = cd.getItemAt(k).getUri();
            } else if (data.getData() != null) {
                res = new Uri[]{data.getData()};
            }
        }
        cb.onReceiveValue(res);   // iptalde null: WebView bir sonraki seçimi engellemesin
    }

    // ---------------------------------------------------------------- paylaşım (PDF vb.)

    /** Dosya adını güvenli hale getirir (klasör geçişi yok). */
    static String safeName(String name, String fallback) {
        String n = name == null ? "" : name.replaceAll("[\\\\/:*?\"<>|\\x00-\\x1F]", "_").trim();
        while (n.startsWith(".")) n = n.substring(1);
        if (n.isEmpty()) n = fallback;
        if (n.length() > 120) n = n.substring(n.length() - 120);
        return n;
    }

    private static String mimeOf(String name) {
        String n = name.toLowerCase(java.util.Locale.ROOT);
        if (n.endsWith(".pdf")) return "application/pdf";
        if (n.endsWith(".csv")) return "text/csv";
        if (n.endsWith(".json")) return "application/json";
        if (n.endsWith(".html") || n.endsWith(".htm")) return "text/html";
        if (n.endsWith(".png")) return "image/png";
        if (n.endsWith(".jpg") || n.endsWith(".jpeg")) return "image/jpeg";
        if (n.endsWith(".txt") || n.endsWith(".log")) return "text/plain";
        return "application/octet-stream";
    }

    private String shareBytes(String name, byte[] data, String mime) {
        try {
            File dir = new File(getCacheDir(), "share");
            if (!dir.isDirectory() && !dir.mkdirs()) return "HATA: önbellek klasörü oluşturulamadı";
            // 1 günden eski paylaşım dosyalarını tek tek sil (klasör silinmez).
            File[] old = dir.listFiles();
            long cut = System.currentTimeMillis() - 24L * 3600_000L;
            if (old != null) for (File f : old) if (f.isFile() && f.lastModified() < cut) //noinspection ResultOfMethodCallIgnored
                f.delete();
            String n = safeName(name, "dosya");
            File f = new File(dir, n);
            try (FileOutputStream o = new FileOutputStream(f)) { o.write(data); }
            final Uri u = FileProvider.getUriForFile(this, getPackageName() + ".files", f);
            final String type = mime == null || mime.trim().isEmpty() ? mimeOf(n) : mime.trim();
            runOnUiThread(() -> {
                try {
                    Intent send = new Intent(Intent.ACTION_SEND);
                    send.setType(type);
                    send.putExtra(Intent.EXTRA_STREAM, u);
                    send.putExtra(Intent.EXTRA_SUBJECT, n);
                    send.setClipData(ClipData.newRawUri(n, u));
                    send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    Intent ch = Intent.createChooser(send, "Paylaş");
                    ch.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(ch);
                } catch (Exception e) {
                    js("AndroidOBD_onEvent", "error", "Paylaşım açılamadı: " + e.getMessage());
                }
            });
            return "ok";
        } catch (Exception e) {
            return "HATA: " + e.getMessage();
        }
    }

    // ---------------------------------------------------------------- Mod 04 yerel onay (RO_NATIVE_CONFIRM)

    private void confirmClearNative() {
        runOnUiThread(() -> {
            if (isFinishing()) { js("AndroidOBD_onEvent", "clear-confirm", "cancel"); return; }
            final boolean[] done = {false};
            AlertDialog d = new AlertDialog.Builder(this)
                    .setTitle("Arıza kodları silinsin mi?")
                    .setMessage("Kayıtlı arıza kodları ve donmuş veri silinir, arıza lambası söner. "
                            + "Arıza giderilmediyse kod geri gelir. Motor çalışmıyorken, kontak açıkken yapın.")
                    .setNegativeButton("Vazgeç", (x, w) -> {
                        done[0] = true;
                        js("AndroidOBD_onEvent", "clear-confirm", "cancel");
                    })
                    .setPositiveButton("Sil", (x, w) -> {
                        done[0] = true;
                        guard.armNow();
                        js("AndroidOBD_onEvent", "clear-confirm", "ok");
                    })
                    .setOnDismissListener(x -> {
                        if (!done[0]) js("AndroidOBD_onEvent", "clear-confirm", "cancel");
                    })
                    .create();
            d.show();
        });
    }

    // ---------------------------------------------------------------- oturum yönetimi

    /** Açık ya da bağlanmakta olan bağlantıyı kapatır ve yeni oturum numarası döndürür. */
    private int beginSession() {
        Link l;
        Closeable p;
        int g;
        synchronized (lock) {
            g = ++gen;
            linkKind = "";
            l = link;
            p = pending;
            link = null;
            pending = null;
        }
        if (l != null) l.close();
        if (p != null) try { p.close(); } catch (Exception ignored) { }
        guard.reset();
        return g;
    }

    private void closeLink() {
        beginSession();
    }

    private boolean alive(int g) {
        return gen == g;
    }

    /** Bağlanma sırasında kapatılabilecek kaynağı kaydeder; oturum değiştiyse false. */
    private boolean setPending(int g, Closeable c) {
        synchronized (lock) {
            if (gen != g) return false;
            pending = c;
            return true;
        }
    }

    /** Bağlantıyı etkin yapar; bu arada yeni oturum başladıysa false (çağıran kapatmalı). */
    private boolean install(int g, Link l) {
        synchronized (lock) {
            if (gen != g) return false;
            link = l;
            pending = null;
            return true;
        }
    }

    /** Ortak okuma döngüsü: veriyi AndroidOBD_onData ile iletir, kopunca 'closed' olayı. */
    private void readLoop(int g, Source src) {
        byte[] buf = new byte[1024];
        String reason = "Bağlantı koptu";
        try {
            while (alive(g)) {
                int n = src.read(buf);
                if (n < 0) break;
                if (n > 0 && alive(g)) js("AndroidOBD_onData", new String(buf, 0, n, StandardCharsets.ISO_8859_1));
            }
        } catch (Exception e) {
            String m = e.getCause() != null ? e.getCause().getMessage() : e.getMessage();
            if (m != null) reason = m;
        }
        boolean mine;
        synchronized (lock) { mine = gen == g; }
        if (mine) {
            // Karşı taraf kopardı (kullanıcı kesmedi): kapat ve bildir.
            beginSession();
            js("AndroidOBD_onEvent", "closed", reason);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Bekleyen / onaylanmamış satın alımları sorgula (PENDING → PURCHASED geçişi uygulama kapalıyken olmuş olabilir).
        if (billing != null) billing.onResume();
    }

    @Override
    protected void onPause() {
        if (billing != null) billing.onPause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (billing != null) billing.destroy();
        closeLink();
        stopFg();
        if (Build.VERSION.SDK_INT >= 33 && backCallback != null) {
            try { getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback((OnBackInvokedCallback) backCallback); } catch (Exception ignored) { }
        }
        try { unregisterReceiver(usbReceiver); } catch (Exception ignored) { }
        super.onDestroy();
    }

    // ---------------------------------------------------------------- Wi-Fi

    /** Adaptörün Wi-Fi ağı: internetsiz (doğrulanmamış) Wi-Fi tercih edilir. Yoksa null. */
    @SuppressWarnings("deprecation")
    private Network findWifiNetwork() {
        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return null;
            Network any = null;
            for (Network n : cm.getAllNetworks()) {
                NetworkCapabilities c = cm.getNetworkCapabilities(n);
                if (c == null || !c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) continue;
                if (!c.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) return n;
                if (any == null) any = n;
            }
            return any;
        } catch (Exception e) {
            return null;
        }
    }

    private void startWifi(String host, int port) {
        final String h = host == null || host.trim().isEmpty() ? WIFI_HOST : host.trim();
        final int p = port <= 0 || port > 65535 ? WIFI_PORT : port;
        new Thread(() -> {
            int g = beginSession();
            Socket s = new Socket();
            if (!setPending(g, s)) { try { s.close(); } catch (Exception ignored) { } return; }
            try {
                Network n = findWifiNetwork();
                if (n != null) {
                    // Mobil veri açıkken soket varsayılan (hücresel) ağa gitmesin.
                    try { n.bindSocket(s); } catch (Exception ignored) { }
                }
                s.connect(new InetSocketAddress(h, p), WIFI_TIMEOUT_MS);
                s.setTcpNoDelay(true);
                final OutputStream out = s.getOutputStream();
                final InputStream in = s.getInputStream();
                final Socket sock = s;
                Link l = new Link() {
                    public void write(byte[] b) throws IOException { out.write(b); out.flush(); }
                    public void close() { try { sock.close(); } catch (Exception ignored) { } }
                };
                if (!install(g, l)) { l.close(); return; }
                linkKind = "wifi";
                js("AndroidOBD_onEvent", "open", "wifi");
                readLoop(g, in::read);
            } catch (Exception e) {
                try { s.close(); } catch (Exception ignored) { }
                if (!alive(g)) return;
                synchronized (lock) { if (pending == s) pending = null; }
                String msg;
                if (e instanceof SocketTimeoutException) {
                    msg = "Wi-Fi adaptörüne bağlanılamadı (zaman aşımı, " + h + ":" + p
                            + "). Telefonun adaptörün Wi-Fi ağına bağlı olduğundan emin olun.";
                } else if (e instanceof ConnectException) {
                    msg = "Wi-Fi adaptörü bağlantıyı reddetti (" + h + ":" + p + "). IP ve port ayarını kontrol edin.";
                } else {
                    msg = "Wi-Fi bağlantı hatası: " + e.getMessage();
                }
                js("AndroidOBD_onEvent", "error", msg);
            }
        }, "obd-wifi").start();
    }

    // ---------------------------------------------------------------- USB

    private static String usbId(UsbDevice d) {
        return d.getVendorId() + ":" + d.getProductId() + ":" + d.getDeviceName();
    }

    private static String chipName(UsbSerialDriver d) {
        if (d instanceof Ch34xSerialDriver) return "CH340";
        if (d instanceof FtdiSerialDriver) return "FTDI";
        if (d instanceof ProlificSerialDriver) return "PL2303";
        if (d instanceof Cp21xxSerialDriver) return "CP210x";
        return "USB seri";
    }

    private UsbSerialDriver findUsbDriver(String id) {
        if (usb == null) return null;
        UsbSerialDriver byVidPid = null;
        for (UsbSerialDriver d : UsbSerialProber.getDefaultProber().findAllDrivers(usb)) {
            UsbDevice dev = d.getDevice();
            String did = usbId(dev);
            if (did.equals(id) || dev.getDeviceName().equals(id)) return d;
            if (id != null && id.startsWith(dev.getVendorId() + ":" + dev.getProductId() + ":") && byVidPid == null) byVidPid = d;
        }
        return byVidPid;
    }

    private void requestUsbPermission(UsbDevice dev) {
        Intent i = new Intent(ACTION_USB_PERMISSION).setPackage(getPackageName());
        // Sistem EXTRA_PERMISSION_GRANTED ekler: Android 12+ için MUTABLE gerekir;
        // Android 14+ değişebilir PendingIntent'in açık (paketli) intent olması şart.
        int flags = Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0;
        PendingIntent pi = PendingIntent.getBroadcast(this, 0, i, flags);
        usb.requestPermission(dev, pi);
    }

    private void startUsb(final String id, final int baud) {
        final UsbSerialDriver drv = findUsbDriver(id);
        if (drv == null) {
            js("AndroidOBD_onEvent", "error", "USB adaptörü bulunamadı. Kabloyu çıkarıp yeniden takın.");
            return;
        }
        final UsbDevice dev = drv.getDevice();
        if (!usb.hasPermission(dev)) {
            usbPendingId = id;
            usbPendingBaud = baud;
            runOnUiThread(() -> requestUsbPermission(dev));
            return;
        }
        new Thread(() -> {
            int g = beginSession();
            UsbDeviceConnection conn = usb.openDevice(dev);
            if (conn == null) {
                if (alive(g)) js("AndroidOBD_onEvent", "error", "USB adaptörü açılamadı (izin ya da bağlantı sorunu).");
                return;
            }
            final UsbSerialPort port = drv.getPorts().get(0);
            Closeable pc = () -> { try { port.close(); } catch (Exception ignored) { } try { conn.close(); } catch (Exception ignored) { } };
            if (!setPending(g, pc)) { try { pc.close(); } catch (Exception ignored) { } return; }
            try {
                port.open(conn);
                int[] list = baud > 0 ? new int[]{baud} : USB_BAUDS;
                int found = 0;
                for (int b : list) {
                    if (!alive(g)) return;
                    port.setParameters(b, 8, UsbSerialPort.STOPBITS_1, UsbSerialPort.PARITY_NONE);
                    try { port.setDTR(true); port.setRTS(true); } catch (Exception ignored) { }
                    if (baud > 0) { found = b; break; }
                    if (probeElm(port)) { found = b; break; }
                }
                if (found == 0) {
                    try { pc.close(); } catch (Exception ignored) { }
                    synchronized (lock) { if (pending == pc) pending = null; }
                    if (alive(g)) js("AndroidOBD_onEvent", "error",
                            "USB adaptörü yanıt vermedi (38400, 9600, 115200 baud denendi).");
                    return;
                }
                Link l = new Link() {
                    public void write(byte[] b) throws IOException { port.write(b, 1000); }
                    public void close() { try { pc.close(); } catch (Exception ignored) { } }
                };
                if (!install(g, l)) { l.close(); return; }
                linkKind = "usb";
                js("AndroidOBD_onEvent", "open", "usb");
                readLoop(g, buf -> port.read(buf, 200));
            } catch (Exception e) {
                try { pc.close(); } catch (Exception ignored) { }
                if (!alive(g)) return;
                synchronized (lock) { if (pending == pc) pending = null; }
                js("AndroidOBD_onEvent", "error", "USB bağlantı hatası: " + e.getMessage());
            }
        }, "obd-usb").start();
    }

    /** "ATZ\r" gönderir, 1,5 sn içinde "ELM" yanıtı gelirse true. */
    private static boolean probeElm(UsbSerialPort port) throws IOException {
        try { port.purgeHwBuffers(true, true); } catch (Exception ignored) { }
        port.write("ATZ\r".getBytes(StandardCharsets.ISO_8859_1), 500);
        StringBuilder sb = new StringBuilder();
        byte[] buf = new byte[1024];
        long end = System.currentTimeMillis() + 1500;
        boolean elm = false;
        while (System.currentTimeMillis() < end) {
            int n = port.read(buf, 200);
            if (n > 0) sb.append(new String(buf, 0, n, StandardCharsets.ISO_8859_1));
            if (!elm && sb.indexOf("ELM") >= 0) elm = true;
            if (elm && sb.indexOf(">") >= 0) break;
        }
        return elm;
    }

    // ---------------------------------------------------------------- köprü

    private class Bridge {

        /** Eşleşmiş Bluetooth cihazları: {"devices":[{name,address}]} veya {"perm":true} / {"error":"..."} */
        @JavascriptInterface
        public String devices() {
            try {
                if (!hasPerm()) {
                    runOnUiThread(() -> requestPermissions(new String[]{
                            Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN}, REQ_BT));
                    return "{\"perm\":true}";
                }
                BluetoothAdapter a = BluetoothAdapter.getDefaultAdapter();
                if (a == null) return "{\"error\":\"Bu cihazda Android Bluetooth bulunamadı.\"}";
                if (!a.isEnabled()) return "{\"error\":\"Bluetooth kapalı. Ayarlardan açın.\"}";
                JSONArray arr = new JSONArray();
                for (BluetoothDevice d : a.getBondedDevices()) {
                    JSONObject o = new JSONObject();
                    o.put("name", d.getName() == null ? "(adsız)" : d.getName());
                    o.put("address", d.getAddress());
                    arr.put(o);
                }
                JSONObject r = new JSONObject();
                r.put("devices", arr);
                return r.toString();
            } catch (Exception e) {
                return "{\"error\":" + JSONObject.quote(String.valueOf(e.getMessage())) + "}";
            }
        }

        /** Klasik BT (SPP); arka planda bağlanır, sonuç AndroidOBD_onEvent('open'|'error'|'closed') ile döner. */
        @JavascriptInterface
        public void connect(final String address) {
            new Thread(() -> {
                int g = beginSession();
                BluetoothSocket s = null;
                try {
                    BluetoothAdapter a = BluetoothAdapter.getDefaultAdapter();
                    try { a.cancelDiscovery(); } catch (Exception ignored) { }
                    BluetoothDevice d = a.getRemoteDevice(address);
                    try {
                        s = d.createRfcommSocketToServiceRecord(SPP);
                        if (!setPending(g, s)) { s.close(); return; }
                        s.connect();
                    } catch (IOException first) {
                        if (!alive(g)) return;
                        try { if (s != null) s.close(); } catch (Exception ignored) { }
                        // Bazı ucuz ELM327 klonları yalnızca kanal 1'e doğrudan bağlanmayı kabul eder.
                        s = (BluetoothSocket) d.getClass().getMethod("createRfcommSocket", int.class).invoke(d, 1);
                        if (!setPending(g, s)) { s.close(); return; }
                        s.connect();
                    }
                    final BluetoothSocket sock = s;
                    final OutputStream out = sock.getOutputStream();
                    InputStream in = sock.getInputStream();
                    Link l = new Link() {
                        public void write(byte[] b) throws IOException { out.write(b); out.flush(); }
                        public void close() { try { sock.close(); } catch (Exception ignored) { } }
                    };
                    if (!install(g, l)) { l.close(); return; }
                    linkKind = "bt";
                    js("AndroidOBD_onEvent", "open", "bt");
                    readLoop(g, in::read);
                } catch (Exception e) {
                    try { if (s != null) s.close(); } catch (Exception ignored) { }
                    if (!alive(g)) return; // kullanıcı kesti ya da yeni bağlantı başladı
                    synchronized (lock) { pending = null; }
                    String msg = e.getCause() != null ? e.getCause().getMessage() : e.getMessage();
                    js("AndroidOBD_onEvent", "error", String.valueOf(msg));
                }
            }, "obd-bt").start();
        }

        /** Wi-Fi ELM327: ham TCP soketi (varsayılan 192.168.0.10:35000). */
        @JavascriptInterface
        public void connectWifi(String host, int port) {
            startWifi(host, port);
        }

        /** USB seri adaptörler: [{"id","name","vid","pid"}] */
        @JavascriptInterface
        public String usbDevices() {
            JSONArray arr = new JSONArray();
            try {
                if (usb != null) {
                    for (UsbSerialDriver d : UsbSerialProber.getDefaultProber().findAllDrivers(usb)) {
                        UsbDevice dev = d.getDevice();
                        String product = null;
                        try { product = dev.getProductName(); } catch (Exception ignored) { }
                        JSONObject o = new JSONObject();
                        o.put("id", usbId(dev));
                        o.put("name", chipName(d) + (product != null && !product.isEmpty() ? " – " + product : ""));
                        o.put("vid", dev.getVendorId());
                        o.put("pid", dev.getProductId());
                        arr.put(o);
                    }
                }
            } catch (Exception ignored) { }
            return arr.toString();
        }

        /** USB seri bağlantı; baud 0 ise 38400, 9600, 115200 sırayla denenir. */
        @JavascriptInterface
        public void connectUsb(String id, int baud) {
            startUsb(id, baud);
        }

        @JavascriptInterface
        public String transports() {
            try {
                PackageManager pm = getPackageManager();
                JSONObject o = new JSONObject();
                o.put("bt", BluetoothAdapter.getDefaultAdapter() != null);
                o.put("wifi", pm.hasSystemFeature(PackageManager.FEATURE_WIFI));
                o.put("usb", pm.hasSystemFeature(PackageManager.FEATURE_USB_HOST));
                return o.toString();
            } catch (Exception e) {
                return "{\"bt\":true,\"wifi\":true,\"usb\":false}";
            }
        }

        /** Güvenli alan boşlukları, CSS px: {"top":0,"bottom":0,"left":0,"right":0} */
        @JavascriptInterface
        public String insets() {
            return insetsJson();
        }

        @JavascriptInterface
        @SuppressWarnings("deprecation")
        public String appVersion() {
            try {
                PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
                long code = Build.VERSION.SDK_INT >= 28 ? pi.getLongVersionCode() : pi.versionCode;
                return pi.versionName + " (" + code + ")";
            } catch (Exception e) {
                return "?";
            }
        }

        /** Açık bağlantıya (BT / Wi-Fi / USB) yazar. */
        @JavascriptInterface
        public void write(String s) {
            Link l;
            int g;
            synchronized (lock) { l = link; g = gen; }
            if (l == null) return;
            // A3: izin listesi dışındaki satır araca gitmez; JS'e 'blocked' olayı (msg = satır).
            ReadOnlyGuard.Block b = guard.check(s);
            if (b != null) {
                android.util.Log.w("salt-okunur", "Engellendi: " + b.line + " — " + b.reason);
                js("AndroidOBD_onEvent", "blocked", b.line);
                return;
            }
            try {
                l.write(s.getBytes(StandardCharsets.ISO_8859_1));
            } catch (IOException e) {
                boolean mine;
                synchronized (lock) { mine = gen == g && link == l; }
                if (mine) {
                    beginSession();
                    js("AndroidOBD_onEvent", "closed", String.valueOf(e.getMessage()));
                }
            }
        }

        @JavascriptInterface
        public void disconnect() {
            closeLink();
        }

        /** Mod 04 (A3): onay penceresinden sonra çağrılır; tek kullanımlık, 15 sn geçerli belirteç. */
        @JavascriptInterface
        public String clearDtcToken() {
            return guard.newClearToken();
        }

        /** Mod 04 (A3): write('04\r') çağrısından hemen önce; belirteç geçerliyse "true". */
        @JavascriptInterface
        public String armClear(String token) {
            if (BuildConfig.RO_NATIVE_CONFIRM) {
                // Belirteç geçerliyse yerel onay penceresi; sonuç 'clear-confirm' olayıyla (ok / cancel).
                if (!guard.takeToken(token)) return "false";
                confirmClearNative();
                return "confirm";
            }
            return guard.arm(token) ? "true" : "false";
        }

        /** Mod 04 yerel onay penceresi derlemede açık mı: "true" / "false". */
        @JavascriptInterface
        public String nativeClearConfirm() {
            return BuildConfig.RO_NATIVE_CONFIRM ? "true" : "false";
        }

        // ------------------------------------------------ ön plan hizmeti / ekran (P0-10)

        /** Kalıcı bildirimli ön plan hizmeti; text boşsa "Araç verisi okunuyor — {uygulama adı}". Tekrar çağrı metni günceller. */
        @JavascriptInterface
        public void fgStart(String text) {
            startFg(text);
        }

        @JavascriptInterface
        public void fgStop() {
            stopFg();
        }

        /** Ön plan hizmeti çalışıyor mu: "true" / "false". */
        @JavascriptInterface
        public String fgRunning() {
            return ObdService.running ? "true" : "false";
        }

        /** Ekranı açık tut (FLAG_KEEP_SCREEN_ON). Açılışta açıktır. */
        @JavascriptInterface
        public void keepScreenOn(boolean on) {
            runOnUiThread(() -> {
                if (on) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            });
        }

        // ------------------------------------------------ paylaşım

        /** Dosyayı paylaşım penceresiyle paylaşır (PDF vb.). b64: Base64 içerik ("data:…;base64," öneki atılır). "ok" ya da "HATA…" */
        @JavascriptInterface
        public String shareFile(String name, String b64, String mime) {
            try {
                String d = b64 == null ? "" : b64;
                int comma = d.startsWith("data:") ? d.indexOf(',') : -1;
                if (comma >= 0) d = d.substring(comma + 1);
                return shareBytes(name, android.util.Base64.decode(d, android.util.Base64.DEFAULT), mime);
            } catch (Exception e) {
                return "HATA: " + e.getMessage();
            }
        }

        /** Uygulamayı kapatır (bağlantıyı keser, görevi kaldırır). */
        @JavascriptInterface
        public void exit() {
            closeLink();
            stopFg();
            runOnUiThread(() -> {
                finishAndRemoveTask();
            });
        }

        // ------------------------------------------------ Google Play Faturalandırma (P1)

        /** Play Faturalandırma bağlı mı: "true" / "false". */
        @JavascriptInterface
        public String billingReady() {
            return billing != null && billing.ready() ? "true" : "false";
        }

        /** Ürün bilgileri → billing-products. jsonIds: '["id1","id2"]'; type: inapp | consumable | subs */
        @JavascriptInterface
        public void billingProducts(String jsonIds, String type) {
            if (billing != null) billing.products(jsonIds, type);
        }

        /** Satın alma akışı → billing-purchased / billing-cancelled / billing-pending / billing-error */
        @JavascriptInterface
        public void billingBuy(String id, String type) {
            if (billing != null) billing.buy(id, type);
        }

        /** Tüketilebilir ürünü tüket → billing-consumed / billing-error */
        @JavascriptInterface
        public void billingConsume(String token) {
            if (billing != null) billing.consume(token);
        }

        /** Sahip olunan satın alımlar → billing-owned */
        @JavascriptInterface
        public void billingOwned() {
            if (billing != null) billing.owned();
        }

        /** Tüketilebilir ürün kimliklerini kalıcı kaydeder: '["arac_raporu"]' */
        @JavascriptInterface
        public void billingSetConsumables(String jsonIds) {
            if (billing != null) billing.setConsumables(jsonIds);
        }

        /** P0-7: Java'da tutulan yetkiler (eşzamanlı JSON). JS localStorage yerine bunu esas almalı. */
        @JavascriptInterface
        public String billingEntitlements() {
            return billing != null ? billing.entitlements()
                    : "{\"owned\":[],\"unconsumed\":[],\"purchases\":[],\"verifyKey\":false,\"checked\":0,\"ready\":false}";
        }

        // ------------------------------------------------ Üyelik (auth)

        /** Google ile giriş → auth-signed-in / auth-error (yapılandırma yoksa code:"NOT_CONFIGURED"). */
        @JavascriptInterface
        public void authSignIn() {
            if (auth != null) auth.signIn();
        }

        /** Oturumu kapat → auth-signed-out. */
        @JavascriptInterface
        public void authSignOut() {
            if (auth != null) auth.signOut();
        }

        /** {"signedIn","uid","email","displayName","configured"} (eşzamanlı). */
        @JavascriptInterface
        public String authState() {
            return auth != null ? auth.state()
                    : "{\"signedIn\":false,\"uid\":\"\",\"email\":\"\",\"displayName\":\"\",\"configured\":false}";
        }

        /** Hesabı sil (Play kuralı) → auth-deleted / auth-error. Gerekirse Google ile yeniden doğrulama ister. */
        @JavascriptInterface
        public void authDeleteAccount() {
            if (auth != null) auth.deleteAccount();
        }

        // ------------------------------------------------ P2: araç başına satın alma

        /** vehKey için satın alma (ürün tüketilebilir, ör. "arac_raporu"). Hak varsa billing-error ALREADY_UNLOCKED. */
        @JavascriptInterface
        public void billingBuyForVehicle(String productId, String vehKey) {
            if (billing != null) billing.buyForVehicle(productId, vehKey);
        }

        /** Araç hakları: [{vehKeyHash, productId, orderId, purchaseTime, token, consumed, verified}] */
        @JavascriptInterface
        public String vehicleEntitlements() {
            return billing != null ? billing.vehicleEntitlements() : "[]";
        }

        /** Bu vehKey (ham; Java hash'ler) için hak var mı: "true" / "false". */
        @JavascriptInterface
        public String hasVehicleEntitlement(String vehKey) {
            return billing != null && billing.hasVehicleEntitlement(vehKey) ? "true" : "false";
        }

        /** CSV / JSON / günlük dosyalarını İndirilenler klasörüne yazar. */
        @JavascriptInterface
        public String saveFile(String name, String text) {
            return saveBytes(name, text.getBytes(StandardCharsets.UTF_8));
        }

        @JavascriptInterface
        public String saveBase64(String name, String b64) {
            try {
                return saveBytes(name, android.util.Base64.decode(b64, android.util.Base64.DEFAULT));
            } catch (Exception e) {
                return "HATA: " + e.getMessage();
            }
        }

        private String saveBytes(String rawName, byte[] data) {
            final String name = safeName(rawName, "dosya.txt");
            try {
                if (Build.VERSION.SDK_INT >= 29) {
                    ContentValues v = new ContentValues();
                    v.put(MediaStore.Downloads.DISPLAY_NAME, name);
                    v.put(MediaStore.Downloads.MIME_TYPE,
                            name.endsWith(".csv") ? "text/csv" : name.endsWith(".json") ? "application/json" : name.endsWith(".pdf") ? "application/pdf" : name.endsWith(".html") ? "text/html" : "text/plain");
                    Uri u = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                    try (OutputStream o = getContentResolver().openOutputStream(u)) { o.write(data); }
                    return "İndirilenler/" + name;
                } else {
                    File f = new File(getExternalFilesDir(null), name);
                    try (FileOutputStream o = new FileOutputStream(f)) { o.write(data); }
                    return f.getAbsolutePath();
                }
            } catch (Exception e) {
                return "HATA: " + e.getMessage();
            }
        }
    }
}
