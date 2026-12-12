package app.corsaobd;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;

/**
 * P0-10: araç bağlantısı / ön kontrol sürerken ön plan hizmeti.
 * Hizmet hiçbir iş yapmaz; yalnızca süreci "ön planda" tutar ki Android ekran kapanınca
 * ya da uygulama arka plana alınınca bağlantıyı (soket/okuma iş parçacığı) öldürmesin.
 * Bağlantının kendisi MainActivity'dedir. JS: fgStart(text) / fgStop(). Sözleşme: docs/ANDROID-KOPRU.md
 */
public class ObdService extends Service {

    static final String CHANNEL = "arac_baglantisi";
    static final int NOTIF_ID = 42;
    static final String EXTRA_TEXT = "text";

    /** Hizmet çalışıyor mu (yalnızca bu süreç içinde anlamlı). */
    static volatile boolean running;

    static String appName(Context c) {
        try {
            return String.valueOf(c.getApplicationInfo().loadLabel(c.getPackageManager()));
        } catch (Exception e) {
            return "Corsa OBD";
        }
    }

    static String defaultText(Context c) {
        return "Araç verisi okunuyor — " + appName(c);
    }

    static void ensureChannel(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null || nm.getNotificationChannel(CHANNEL) != null) return;
        NotificationChannel ch = new NotificationChannel(CHANNEL, "Araç bağlantısı", NotificationManager.IMPORTANCE_LOW);
        ch.setDescription("Adaptöre bağlıyken ve ön kontrol sürerken gösterilen kalıcı bildirim");
        ch.setShowBadge(false);
        nm.createNotificationChannel(ch);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String text = intent == null ? null : intent.getStringExtra(EXTRA_TEXT);
        if (text == null || text.trim().isEmpty()) text = defaultText(this);
        ensureChannel(this);

        Intent open = new Intent(this, MainActivity.class)
                .setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));

        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL)
                : legacyBuilder();
        b.setSmallIcon(R.drawable.ic_stat_obd)
                .setContentTitle(appName(this))
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setContentIntent(pi)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setCategory(Notification.CATEGORY_SERVICE);
        if (Build.VERSION.SDK_INT >= 31) {
            b.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
        }
        Notification n = b.build();
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE);
            } else {
                startForeground(NOTIF_ID, n);
            }
            running = true;
        } catch (Exception e) {
            // Android 12+ arka plandan başlatma yasağı / Android 14+ tür izni yok: sessizce dur.
            android.util.Log.w("obd-fg", "Ön plan hizmeti başlatılamadı: " + e);
            running = false;
            stopSelf();
        }
        // Süreç ölürse yeniden başlatma: bağlantı zaten gitmiş olur, boş bildirim kalmasın.
        return START_NOT_STICKY;
    }

    @SuppressWarnings("deprecation")
    private Notification.Builder legacyBuilder() {
        return new Notification.Builder(this).setPriority(Notification.PRIORITY_LOW);
    }

    @Override
    public void onDestroy() {
        running = false;
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
