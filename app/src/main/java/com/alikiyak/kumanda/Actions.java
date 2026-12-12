package com.alikiyak.kumanda;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.media.AudioManager;
import android.os.Build;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Toast;
import java.util.ArrayDeque;

public class Actions {
    public static final String[][] LIST = {
            {"BACK", "Geri"},
            {"HOME", "Ana ekran"},
            {"RECENTS", "Son uygulamalar"},
            {"UP", "Yukarı"},
            {"DOWN", "Aşağı"},
            {"LEFT", "Sol"},
            {"RIGHT", "Sağ"},
            {"OK", "Tamam (seç)"},
            {"VOL_UP", "Ses +"},
            {"VOL_DOWN", "Ses −"},
            {"MUTE", "Sessiz aç/kapat"},
            {"PLAY", "Oynat / Duraklat"},
            {"NEXT", "Sonraki"},
            {"PREV", "Önceki"},
            {"POWER", "Güç menüsü"},
            {"SLEEP", "Ekranı kapat / uyku"},
            {"NOTIF", "Bildirimler"},
            {"QS", "Hızlı ayarlar"},
            {"SETTINGS", "Ayarlar"},
            {"WIFI", "Wi-Fi ayarları"},
            {"BT", "Bluetooth ayarları"},
            {"DISPLAY", "Görüntü ayarları"},
            {"SOUND", "Ses ayarları"},
            {"SELF", "Kumanda Eşleme'yi aç"},
            {"APP", "Uygulama aç…"},
            {"NONE", "Hiçbir şey (tuşu engelle)"},
    };

    /** Kumanda Eşleme açıkken de çalışmasına izin verilen (uygulamayı kilitlemeyen) görevler. */
    public static boolean isSafe(String a) {
        switch (a) {
            case "BACK": case "HOME": case "UP": case "DOWN": case "LEFT": case "RIGHT":
            case "OK": case "VOL_UP": case "VOL_DOWN": case "MUTE":
                return true;
        }
        return false;
    }

    public static String label(Context c, String a) {
        if (a == null) return "—";
        if (a.startsWith("APP:")) {
            String pkg = a.substring(4);
            try {
                PackageManager pm = c.getPackageManager();
                ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
                return "Uygulama: " + pm.getApplicationLabel(ai);
            } catch (Exception e) {
                return "Uygulama: " + pkg;
            }
        }
        for (String[] r : LIST) if (r[0].equals(a)) return r[1];
        return a;
    }

    public static void run(AccessibilityService s, String a) {
        try {
            if (a.startsWith("APP:")) { launch(s, a.substring(4)); return; }
            AudioManager am = (AudioManager) s.getSystemService(Context.AUDIO_SERVICE);
            switch (a) {
                case "BACK": s.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK); break;
                case "HOME": s.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME); break;
                case "RECENTS": s.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS); break;
                case "NOTIF": s.performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS); break;
                case "QS": s.performGlobalAction(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS); break;
                case "POWER": s.performGlobalAction(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG); break;
                case "SLEEP":
                    if (Build.VERSION.SDK_INT >= 28)
                        s.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN);
                    else
                        s.performGlobalAction(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG);
                    break;
                case "VOL_UP":
                    am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI);
                    break;
                case "VOL_DOWN":
                    am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI);
                    break;
                case "MUTE":
                    if (Build.VERSION.SDK_INT >= 23)
                        am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_TOGGLE_MUTE, AudioManager.FLAG_SHOW_UI);
                    else
                        am.setStreamMute(AudioManager.STREAM_MUSIC, true);
                    break;
                case "PLAY": media(am, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE); break;
                case "NEXT": media(am, KeyEvent.KEYCODE_MEDIA_NEXT); break;
                case "PREV": media(am, KeyEvent.KEYCODE_MEDIA_PREVIOUS); break;
                case "UP": nav(s, View.FOCUS_UP, 16); break;
                case "DOWN": nav(s, View.FOCUS_DOWN, 17); break;
                case "LEFT": nav(s, View.FOCUS_LEFT, 18); break;
                case "RIGHT": nav(s, View.FOCUS_RIGHT, 19); break;
                case "OK": ok(s); break;
                case "SETTINGS": settings(s, Settings.ACTION_SETTINGS); break;
                case "WIFI": settings(s, Settings.ACTION_WIFI_SETTINGS); break;
                case "BT": settings(s, Settings.ACTION_BLUETOOTH_SETTINGS); break;
                case "DISPLAY": settings(s, Settings.ACTION_DISPLAY_SETTINGS); break;
                case "SOUND": settings(s, Settings.ACTION_SOUND_SETTINGS); break;
                case "SELF": launch(s, s.getPackageName()); break;
                case "NONE": default: break;
            }
        } catch (Exception e) {
            Toast.makeText(s, "Görev çalışmadı: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private static void media(AudioManager am, int code) {
        am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, code));
        am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, code));
    }

    private static void settings(Context c, String action) {
        Intent i = new Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try { c.startActivity(i); }
        catch (Exception e) {
            c.startActivity(new Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        }
    }

    public static void launch(Context c, String pkg) {
        PackageManager pm = c.getPackageManager();
        Intent i = null;
        if (Build.VERSION.SDK_INT >= 21) i = pm.getLeanbackLaunchIntentForPackage(pkg);
        if (i == null) i = pm.getLaunchIntentForPackage(pkg);
        if (i == null) {
            Toast.makeText(c, "Uygulama bulunamadı", Toast.LENGTH_SHORT).show();
            return;
        }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        c.startActivity(i);
    }

    /** Yön tuşu: Android 13+ sistem yön komutu, eskilerde odak arama ile. */
    private static void nav(AccessibilityService s, int dir, int globalDpad) {
        if (Build.VERSION.SDK_INT >= 33 && s.performGlobalAction(globalDpad)) return;
        AccessibilityNodeInfo f = s.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
        if (f == null) { focusFirst(s); return; }
        AccessibilityNodeInfo n = f.focusSearch(dir);
        if (n != null) n.performAction(AccessibilityNodeInfo.ACTION_FOCUS);
    }

    private static void ok(AccessibilityService s) {
        if (Build.VERSION.SDK_INT >= 33 && s.performGlobalAction(20)) return;
        AccessibilityNodeInfo n = s.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
        if (n == null) { focusFirst(s); return; }
        while (n != null && !n.isClickable()) n = n.getParent();
        if (n != null) n.performAction(AccessibilityNodeInfo.ACTION_CLICK);
    }

    private static void focusFirst(AccessibilityService s) {
        AccessibilityNodeInfo root = s.getRootInActiveWindow();
        if (root == null) return;
        ArrayDeque<AccessibilityNodeInfo> q = new ArrayDeque<>();
        q.add(root);
        while (!q.isEmpty()) {
            AccessibilityNodeInfo n = q.poll();
            if (n == null) continue;
            if (n.isFocusable() && n.isVisibleToUser()) {
                n.performAction(AccessibilityNodeInfo.ACTION_FOCUS);
                return;
            }
            for (int i = 0; i < n.getChildCount(); i++) q.add(n.getChild(i));
        }
    }
}
