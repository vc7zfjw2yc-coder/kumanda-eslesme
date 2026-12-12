package com.alikiyak.kumanda;

import android.app.Application;
import java.io.PrintWriter;
import java.io.StringWriter;

/** Çökme olursa hatayı kaydeder, uygulamada gösterilir. */
public class App extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        final Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            try {
                StringWriter sw = new StringWriter();
                e.printStackTrace(new PrintWriter(sw));
                String s = sw.toString();
                if (s.length() > 1500) s = s.substring(0, 1500);
                getSharedPreferences("diag", MODE_PRIVATE).edit().putString("crash", s).commit();
            } catch (Throwable ignored) { }
            if (prev != null) prev.uncaughtException(t, e);
        });
        KeeperService.start(this);
    }
}
