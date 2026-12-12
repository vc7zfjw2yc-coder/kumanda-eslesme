package com.alikiyak.kumanda;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Tuş -> görev eşlemelerini saklar. Anahtar: "s_<kod>" kısa basış, "l_<kod>" uzun basış. */
public class Store {
    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences("map", Context.MODE_PRIVATE);
    }

    public static String get(Context c, int code, boolean isLong) {
        return p(c).getString((isLong ? "l_" : "s_") + code, null);
    }

    public static void set(Context c, int code, boolean isLong, String action) {
        String k = (isLong ? "l_" : "s_") + code;
        if (action == null) p(c).edit().remove(k).apply();
        else p(c).edit().putString(k, action).apply();
    }

    public static void removeKey(Context c, int code) {
        p(c).edit().remove("s_" + code).remove("l_" + code).apply();
    }

    public static void clear(Context c) {
        p(c).edit().clear().apply();
    }

    public static List<Integer> codes(Context c) {
        List<Integer> out = new ArrayList<>();
        for (String k : p(c).getAll().keySet()) {
            try {
                int code = Integer.parseInt(k.substring(2));
                if (!out.contains(code)) out.add(code);
            } catch (Exception ignored) { }
        }
        Collections.sort(out);
        return out;
    }
}
