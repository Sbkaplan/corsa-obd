package app.corsaobd;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.content.ContentValues;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * Corsa OBD: arayüz assets/index.html içindeki web uygulaması.
 * Bu sınıf onu tam ekran gösterir ve klasik Bluetooth (SPP) bağlantısını
 * window.AndroidOBD köprüsüyle JavaScript'e açar.
 */
public class MainActivity extends Activity {

    private static final UUID SPP = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");

    private WebView web;
    private volatile BluetoothSocket sock;
    private volatile OutputStream out;
    private volatile boolean reading;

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

        web.addJavascriptInterface(new Bridge(), "AndroidOBD");
        web.setWebChromeClient(new WebChromeClient());
        web.loadUrl("file:///android_asset/index.html");
        hideBars();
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

    private void closeSocket() {
        reading = false;
        try { if (sock != null) sock.close(); } catch (Exception ignored) { }
        sock = null;
        out = null;
    }

    @Override
    protected void onDestroy() {
        closeSocket();
        super.onDestroy();
    }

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

        /** Arka planda bağlanır; sonuç AndroidOBD_onEvent('open'|'error'|'closed') ile döner. */
        @JavascriptInterface
        public void connect(final String address) {
            new Thread(() -> {
                boolean opened = false;
                try {
                    closeSocket();
                    BluetoothAdapter a = BluetoothAdapter.getDefaultAdapter();
                    try { a.cancelDiscovery(); } catch (Exception ignored) { }
                    BluetoothDevice d = a.getRemoteDevice(address);
                    BluetoothSocket s;
                    try {
                        s = d.createRfcommSocketToServiceRecord(SPP);
                        s.connect();
                    } catch (IOException first) {
                        // Bazı ucuz ELM327 klonları yalnızca kanal 1'e doğrudan bağlanmayı kabul eder.
                        s = (BluetoothSocket) d.getClass().getMethod("createRfcommSocket", int.class).invoke(d, 1);
                        s.connect();
                    }
                    sock = s;
                    out = s.getOutputStream();
                    InputStream in = s.getInputStream();
                    reading = true;
                    opened = true;
                    js("AndroidOBD_onEvent", "open", address);
                    byte[] buf = new byte[1024];
                    while (reading) {
                        int n = in.read(buf);
                        if (n < 0) break;
                        if (n > 0) js("AndroidOBD_onData", new String(buf, 0, n, StandardCharsets.ISO_8859_1));
                    }
                    if (reading) {
                        reading = false;
                        js("AndroidOBD_onEvent", "closed", "Bağlantı koptu");
                    }
                } catch (Exception e) {
                    boolean wasReading = reading;
                    reading = false;
                    String msg = e.getCause() != null ? e.getCause().getMessage() : e.getMessage();
                    if (!opened) js("AndroidOBD_onEvent", "error", String.valueOf(msg));
                    else if (wasReading) js("AndroidOBD_onEvent", "closed", String.valueOf(msg));
                    // opened && !wasReading: kullanıcı kendisi kesti, olay gönderme.
                }
            }, "obd-bt").start();
        }

        @JavascriptInterface
        public void write(String s) {
            try {
                OutputStream o = out;
                if (o != null) {
                    o.write(s.getBytes(StandardCharsets.ISO_8859_1));
                    o.flush();
                }
            } catch (IOException e) {
                reading = false;
                js("AndroidOBD_onEvent", "closed", e.getMessage());
            }
        }

        @JavascriptInterface
        public void disconnect() {
            closeSocket();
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
