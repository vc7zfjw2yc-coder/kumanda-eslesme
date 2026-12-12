package com.alikiyak.kumanda;

import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.pm.PackageManager;
import android.provider.Settings;

/** Erişilebilirlik servisi kapanırsa (izin verildiyse) kendiliğinden geri açar. */
public class Watchdog {
    public static boolean hasPermission(Context c) {
        return c.checkCallingOrSelfPermission(android.Manifest.permission.WRITE_SECURE_SETTINGS)
                == PackageManager.PERMISSION_GRANTED;
    }

    public static boolean isEnabled(Context c) {
        try {
            ContentResolver cr = c.getContentResolver();
            String cur = Settings.Secure.getString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            return contains(c, cur) && Settings.Secure.getInt(cr, Settings.Secure.ACCESSIBILITY_ENABLED, 0) == 1;
        } catch (Exception e) {
            return KeyMapService.running;
        }
    }

    private static boolean contains(Context c, String cur) {
        if (cur == null) return false;
        ComponentName cn = new ComponentName(c, KeyMapService.class);
        for (String part : cur.split(":")) {
            ComponentName p = ComponentName.unflattenFromString(part);
            if (cn.equals(p)) return true;
        }
        return false;
    }

    private static int staleCount = 0;

    /** Ayarlarda açık görünüp bağlanmamış servisi kapatıp yeniden açar. */
    public static void fixStale(Context c) {
        if (!hasPermission(c)) return;
        if (KeyMapService.running || !isEnabled(c)) { staleCount = 0; return; }
        if (++staleCount < 2) return; // ~10 sn bekle
        staleCount = 0;
        forceRestart(c);
    }

    public static void forceRestart(Context c) {
        if (!hasPermission(c)) return;
        try {
            ContentResolver cr = c.getContentResolver();
            String cur = Settings.Secure.getString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            ComponentName cn = new ComponentName(c, KeyMapService.class);
            StringBuilder sb = new StringBuilder();
            if (cur != null) for (String part : cur.split(":")) {
                if (part.isEmpty() || cn.equals(ComponentName.unflattenFromString(part))) continue;
                if (sb.length() > 0) sb.append(':');
                sb.append(part);
            }
            Settings.Secure.putString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, sb.toString());
            Thread.sleep(700);
            String me = cn.flattenToString();
            String nv = sb.length() == 0 ? me : sb + ":" + me;
            Settings.Secure.putString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, nv);
            Settings.Secure.putInt(cr, Settings.Secure.ACCESSIBILITY_ENABLED, 1);
        } catch (Exception ignored) { }
    }

    /** true dönerse servis açık (veya yeni açıldı). */
    public static boolean ensureEnabled(Context c) {
        if (isEnabled(c)) return true;
        if (!hasPermission(c)) return false;
        try {
            ContentResolver cr = c.getContentResolver();
            String cur = Settings.Secure.getString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            String me = new ComponentName(c, KeyMapService.class).flattenToString();
            String nv;
            if (contains(c, cur)) nv = cur;
            else nv = (cur == null || cur.isEmpty()) ? me : cur + ":" + me;
            Settings.Secure.putString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, nv);
            Settings.Secure.putInt(cr, Settings.Secure.ACCESSIBILITY_ENABLED, 1);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
