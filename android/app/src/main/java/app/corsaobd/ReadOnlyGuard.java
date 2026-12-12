package app.corsaobd;

import java.security.SecureRandom;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Salt okunur izin listesi (S1 / A3): araca giden her satır yazılmadan önce burada denetlenir.
 * Kurallar web/index.html içindeki RO.check() ile aynıdır (docs/guvenlik/salt-okunur.md).
 * JS tarafındaki korumaya ek, ikinci katmandır: sayfa içinden doğrudan
 * window.AndroidOBD.write() çağrılsa bile izin listesi dışındaki satır araca gitmez.
 *
 * Mod 04 (arıza kodu silme): JS onay penceresinden sonra clearDtcToken() ile tek kullanımlık,
 * 15 sn geçerli belirteç alır; write('04\r') çağrısından hemen önce armClear(belirteç) çağırır.
 * Katı kontrol BuildConfig.RO_STRICT_CLEAR ile açılır (varsayılan kapalı: geriye uyumluluk).
 */
final class ReadOnlyGuard {

    /** Engelleme sonucu: satır (gösterim için) + Türkçe gerekçe. */
    static final class Block {
        final String line;
        final String reason;
        Block(String line, String reason) { this.line = line; this.reason = reason; }
    }

    static final long TOKEN_MS = 15000;

    /** Araçtan yalnızca OKUYAN servisler. */
    private static final Set<String> READ = new HashSet<>();
    static {
        String[] r = {"01", "02", "03", "06", "07", "09", "0A", "22"};
        for (String s : r) READ.add(s);
    }

    /** AT komutları adaptörü ayarlar; şunlar yine de engellenir (RO.AT_DENY ile aynı). */
    private static final Pattern[] AT_DENY = {
            Pattern.compile("^ATM[ARTP]"),
            Pattern.compile("^ATCSM0"),
            Pattern.compile("^ATWM"),
            Pattern.compile("^ATFC"),
            Pattern.compile("^ATPP(?!S$)"),
            Pattern.compile("^AT@3"),
            Pattern.compile("^ATSD"),
            Pattern.compile("^ATCV"),
            Pattern.compile("^ATBR[DT]"),
            Pattern.compile("^ATLP"),
            Pattern.compile("^AT(SP|TP)A?[ABC]$"),
            Pattern.compile("^ATJ|^ATDM1"),
    };
    private static final String[] AT_DENY_WHY = {
            "dinleme (monitor) modu",
            "sessiz olmayan CAN dinleme",
            "uyandırma mesajı içeriği",
            "akış kontrol çerçevesi içeriği/başlığı",
            "adaptör hafızasına kalıcı ayar",
            "adaptör hafızasına kalıcı yazma",
            "adaptör hafızasına yazma",
            "adaptör voltaj kalibrasyonu (kalıcı)",
            "seri hız değiştirme",
            "adaptör uyku modu",
            "J1939 protokolü",
            "J1939 komutu",
    };
    private static final Pattern HEX = Pattern.compile("^[0-9A-F]{2,}$");
    private static final Pattern CTRL = Pattern.compile("[\\x00-\\x1F\\x7F]");
    private static final Pattern ST_OK = Pattern.compile("^ST(I|DI|SN)$");
    private static final Pattern CAF_ON = Pattern.compile("^AT(CAF1|Z|D|WS)$");

    private final boolean strictClear;
    private final SecureRandom rnd = new SecureRandom();

    /** ATCAF0 açıkken hex istek denetlenemez → engellenir. Her yeni bağlantıda true. */
    private boolean caf = true;
    /** clearDtcToken() ile verilen, henüz armClear edilmemiş belirteç. */
    private String issued;
    private long issuedExp;
    /** armClear ile kurulmuş, bir sonraki "04" satırına izin. */
    private long armedExp;

    ReadOnlyGuard(boolean strictClear) { this.strictClear = strictClear; }

    /** Yeni bağlantı: biçimlendirme varsayılana döner, kurulmuş izin düşer. */
    synchronized void reset() {
        caf = true;
        armedExp = 0;
    }

    /** Tek kullanımlık, 15 sn geçerli Mod 04 belirteci üretir (öncekini geçersiz kılar). */
    synchronized String newClearToken() {
        byte[] b = new byte[16];
        rnd.nextBytes(b);
        StringBuilder sb = new StringBuilder();
        for (byte x : b) sb.append(String.format(Locale.ROOT, "%02x", x));
        issued = sb.toString();
        issuedExp = System.currentTimeMillis() + TOKEN_MS;
        return issued;
    }

    /** Belirteç geçerliyse bir sonraki "04" satırına izin verir (belirteç tüketilir). */
    synchronized boolean arm(String token) {
        boolean ok = takeToken(token);
        armedExp = ok ? System.currentTimeMillis() + TOKEN_MS : 0;
        return ok;
    }

    /**
     * Belirteci doğrular ve tüketir ama izni henüz kurmaz (RO_NATIVE_CONFIRM: önce yerel onay penceresi).
     * Onaylanırsa {@link #armNow()} çağrılır.
     */
    synchronized boolean takeToken(String token) {
        long now = System.currentTimeMillis();
        boolean ok = issued != null && token != null && issued.equals(token) && now <= issuedExp;
        issued = null;
        issuedExp = 0;
        armedExp = 0;
        return ok;
    }

    /** Yerel onay penceresinde "Sil" seçildi: bir sonraki "04" satırına 15 sn izin. */
    synchronized void armNow() {
        armedExp = System.currentTimeMillis() + TOKEN_MS;
    }

    /**
     * Yazılacak veriyi denetler. null: izinli (ATCAF durumu güncellenir); aksi halde engel.
     * Veri tek satır olmalı: sondaki tek "\r" (ve varsa "\n") atılır, kalan her kontrol karakteri engellenir.
     */
    synchronized Block check(String data) {
        String raw = data == null ? "" : data;
        if (raw.endsWith("\r\n")) raw = raw.substring(0, raw.length() - 2);
        else if (raw.endsWith("\r") || raw.endsWith("\n")) raw = raw.substring(0, raw.length() - 1);
        if (CTRL.matcher(raw).find())
            return new Block(visible(raw), "satırda kontrol karakteri var (tek satırda birden fazla komut gönderilemez)");
        String c = raw.replace(" ", "").toUpperCase(Locale.ROOT);
        if (c.isEmpty()) return new Block("(boş satır)", "boş satır ELM327'de son komutu tekrarlatır");

        if (c.startsWith("AT")) {
            for (int i = 0; i < AT_DENY.length; i++)
                if (AT_DENY[i].matcher(c).find()) return new Block(c, AT_DENY_WHY[i]);
            if (c.startsWith("ATCAF0")) caf = false;
            else if (CAF_ON.matcher(c).matches()) caf = true;
            return null;
        }
        if (c.startsWith("ST")) {
            if (ST_OK.matcher(c).matches()) return null;
            return new Block(c, "STN çipine özel komut; yalnızca STI, STDI, STSN serbest");
        }
        if (!HEX.matcher(c).matches()) return new Block(c, "tanınmayan komut");
        if (!caf) return new Block(c, "biçimlendirme kapalı (ATCAF0): ham çerçevede servis denetlenemez");

        String sv = c.substring(0, 2);
        if ("04".equals(sv)) {
            boolean armed = armedExp != 0 && System.currentTimeMillis() <= armedExp;
            armedExp = 0;
            if (!"04".equals(c)) return new Block(c, "Mod 04 ek bayt almaz");
            if (strictClear && !armed)
                return new Block(c, "arıza kodu silme (Mod 04) yalnızca onaydan alınan tek kullanımlık belirteçle gönderilebilir");
            return null;
        }
        if (READ.contains(sv)) return null;
        return new Block(c, "izin listesinde olmayan servis " + sv + " — uygulama araca yazmaz");
    }

    private static String visible(String s) {
        StringBuilder sb = new StringBuilder();
        for (char ch : s.toCharArray()) {
            if (ch < 0x20 || ch == 0x7F) sb.append(String.format(Locale.ROOT, "\\x%02X", (int) ch));
            else sb.append(ch);
        }
        return sb.toString();
    }
}
