package com.alikiyak.kumanda;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.util.SparseArray;
import android.util.SparseBooleanArray;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Toast;

/** Cihaz açıldığında Android bu servisi kendiliğinden başlatır (erişilebilirlikte açık olduğu sürece). */
public class KeyMapService extends AccessibilityService {
    public interface LearnListener { void onKey(int keyCode); }

    public static volatile LearnListener learnListener;
    public static volatile boolean running;
    public static volatile boolean filterFlagOk, capOk;
    public static volatile int lastKey = -1;
    public static volatile long lastKeyTime;
    private static boolean learnSawDown;

    private static final long LONG_MS = 600;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final SparseArray<Runnable> pending = new SparseArray<>();
    private final SparseBooleanArray longFired = new SparseBooleanArray();

    public static void startLearning(LearnListener l) {
        learnSawDown = false;
        learnListener = l;
    }

    @Override
    protected void onServiceConnected() {
        running = true;
        // Bazı cihazlar XML'deki ayarı yok sayıyor: tuş dinlemeyi çalışırken tekrar iste
        try {
            AccessibilityServiceInfo info = getServiceInfo();
            if (info == null) info = new AccessibilityServiceInfo();
            info.eventTypes = AccessibilityEvent.TYPES_ALL_MASK;
            info.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC;
            info.flags |= AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
                    | AccessibilityServiceInfo.DEFAULT
                    | AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS;
            info.notificationTimeout = 50;
            setServiceInfo(info);
            filterFlagOk = (getServiceInfo().flags & AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS) != 0;
            capOk = (getServiceInfo().getCapabilities() & AccessibilityServiceInfo.CAPABILITY_CAN_REQUEST_FILTER_KEY_EVENTS) != 0;
        } catch (Throwable ignored) { }
        try { Toast.makeText(this, "Kumanda Eşleme aktif", Toast.LENGTH_SHORT).show(); } catch (Throwable ignored) { }
        KeeperService.start(this);
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) { }
    @Override public void onInterrupt() { }

    @Override
    public boolean onUnbind(Intent intent) {
        running = false;
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        running = false;
        super.onDestroy();
    }

    @Override
    protected boolean onKeyEvent(KeyEvent e) {
        try {
            return handleKey(e);
        } catch (Throwable t) {
            return false; // hata olsa bile servis çökmesin
        }
    }

    private boolean handleKey(KeyEvent e) {
        final int code = e.getKeyCode();
        lastKey = code;
        lastKeyTime = System.currentTimeMillis();

        // Öğrenme modu: basılan tuşu yakala
        final LearnListener l = learnListener;
        if (l != null) {
            if (e.getAction() == KeyEvent.ACTION_DOWN) learnSawDown = true;
            else if (e.getAction() == KeyEvent.ACTION_UP && learnSawDown) {
                learnListener = null;
                h.post(() -> l.onKey(code));
            }
            return true;
        }

        final String shortA = Store.get(this, code, false);
        final String longA = Store.get(this, code, true);
        if (shortA == null && longA == null) return false; // atanmamış tuş: normal çalışsın

        // Kumanda Eşleme ekranı açıkken, uygulamayı kilitleyebilecek görevleri atla
        if (MainActivity.visible) {
            boolean ok = (shortA == null || Actions.isSafe(shortA)) && longA == null;
            if (!ok) return false;
        }

        if (e.getAction() == KeyEvent.ACTION_DOWN) {
            if (longA == null) {           // sadece kısa: basılı tutunca tekrar etsin (ses, yön)
                Actions.run(this, shortA);
                return true;
            }
            if (e.getRepeatCount() == 0) {
                longFired.put(code, false);
                Runnable r = () -> {
                    longFired.put(code, true);
                    pending.remove(code);
                    try { Actions.run(this, longA); } catch (Throwable ignored) { }
                };
                pending.put(code, r);
                h.postDelayed(r, LONG_MS);
            }
            return true;
        }
        if (e.getAction() == KeyEvent.ACTION_UP && longA != null) {
            Runnable r = pending.get(code);
            if (r != null) { h.removeCallbacks(r); pending.remove(code); }
            if (!longFired.get(code) && shortA != null) Actions.run(this, shortA);
        }
        return true;
    }
}
