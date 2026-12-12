package app.corsaobd;

import android.Manifest;
import android.app.Activity;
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
import android.view.View;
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
import java.util.UUID;

/**
 * Corsa OBD: arayüz assets/index.html içindeki web uygulaması.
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
    /** Salt okunur izin listesi (A3): araca giden her satır yazılmadan önce denetlenir. */
    private final ReadOnlyGuard guard = new ReadOnlyGuard(BuildConfig.RO_STRICT_CLEAR);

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
        web = new WebView(this);
        web.setBackgroundColor(0xFF0A0D12);
        setContentView(web);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        s.setMediaPlaybackRequiresUserGesture(false);

        usb = (UsbManager) getSystemService(Context.USB_SERVICE);
        IntentFilter f = new IntentFilter(ACTION_USB_PERMISSION);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(usbReceiver, f, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(usbReceiver, f);
        }

        billing = new BillingBridge(this, (type, msg) -> js("AndroidOBD_onEvent", type, msg));
        billing.start();

        web.addJavascriptInterface(new Bridge(), "AndroidOBD");
        web.setWebChromeClient(new WebChromeClient());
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

        // Uygulama USB adaptör takılınca açıldıysa, sayfa yüklendikten sonra bildir.
        final Intent start = getIntent();
        if (start != null && UsbManager.ACTION_USB_DEVICE_ATTACHED.equals(start.getAction())) {
            web.postDelayed(() -> usbAttached(start), 2500);
        }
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

    @Override
    public void onBackPressed() {
        // Geri tuşu uygulamayı kapatmasın; arka plana alsın.
        moveTaskToBack(true);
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
        runOnUiThread(() -> web.evaluateJavascript(code, null));
    }

    private boolean hasPerm() {
        if (Build.VERSION.SDK_INT >= 31) {
            return checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        js("AndroidOBD_onEvent", "perm", hasPerm() ? "ok" : "denied");
    }

    // ---------------------------------------------------------------- oturum yönetimi

    /** Açık ya da bağlanmakta olan bağlantıyı kapatır ve yeni oturum numarası döndürür. */
    private int beginSession() {
        Link l;
        Closeable p;
        int g;
        synchronized (lock) {
            g = ++gen;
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
                            Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN}, 1));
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
            return guard.arm(token) ? "true" : "false";
        }

        /** Uygulamayı kapatır (bağlantıyı keser, görevi kaldırır). */
        @JavascriptInterface
        public void exit() {
            closeLink();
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

        /** Tüketilebilir ürün kimliklerini kalıcı kaydeder: '["on_kontrol_raporu"]' */
        @JavascriptInterface
        public void billingSetConsumables(String jsonIds) {
            if (billing != null) billing.setConsumables(jsonIds);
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

        private String saveBytes(String name, byte[] data) {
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
