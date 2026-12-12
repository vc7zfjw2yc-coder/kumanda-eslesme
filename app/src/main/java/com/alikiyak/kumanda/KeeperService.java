package com.alikiyak.kumanda;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

/** Uygulamayı arka planda canlı tutar (temizleyiciler öldürmesin) ve servisi 5 sn'de bir kontrol eder. */
public class KeeperService extends Service {
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Runnable loop = new Runnable() {
        @Override public void run() {
            Watchdog.ensureEnabled(KeeperService.this);
            Watchdog.fixStale(KeeperService.this);
            h.postDelayed(this, 5000);
        }
    };

    public static void start(Context c) {
        try {
            Intent i = new Intent(c, KeeperService.class);
            if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i);
            else c.startService(i);
        } catch (Exception ignored) { }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            nm.createNotificationChannel(new NotificationChannel("keeper", "Kumanda Eşleme",
                    NotificationManager.IMPORTANCE_MIN));
            b = new Notification.Builder(this, "keeper");
        } else {
            b = new Notification.Builder(this);
        }
        Notification n = b.setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("Kumanda Eşleme çalışıyor")
                .setOngoing(true).build();
        try { startForeground(1, n); } catch (Exception ignored) { }
        h.post(loop);
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) { return START_STICKY; }
    @Override public IBinder onBind(Intent intent) { return null; }

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        start(this); // son uygulamalardan silinse bile devam et
        super.onTaskRemoved(rootIntent);
    }
}
