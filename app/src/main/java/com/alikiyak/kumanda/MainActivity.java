package com.alikiyak.kumanda;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.KeyEvent;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MainActivity extends Activity {
    public static volatile boolean visible;

    private LinearLayout root;
    private final Handler h = new Handler(Looper.getMainLooper());
    private AlertDialog learnDialog;
    private Runnable learnTimeout;
    private TextView keyTest;
    private KeyMapService.LearnListener activityLearn;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        ScrollView sv = new ScrollView(this);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = dp(32);
        root.setPadding(p, dp(24), p, dp(24));
        sv.addView(root);
        setContentView(sv);
    }

    @Override
    protected void onResume() {
        super.onResume();
        visible = true;
        KeeperService.start(this);
        build();
    }

    @Override
    protected void onPause() {
        super.onPause();
        visible = false;
    }

    private void build() {
        root.removeAllViews();

        TextView title = text("Kumanda Eşleme", 30, Color.WHITE);
        root.addView(title);

        TextView sub = text("Nebula kumandasının tuşlarına istediğin görevi ata.", 16, 0xFFB0B0B0);
        sub.setPadding(0, 0, 0, dp(16));
        root.addView(sub);

        boolean enabled = Watchdog.isEnabled(this);
        boolean bound = KeyMapService.running;
        String stTxt; int stCol;
        if (bound) { stTxt = "● Servis AÇIK ve bağlı — tuşlar çalışıyor"; stCol = 0xFF4CD964; }
        else if (enabled) { stTxt = "● Servis ayarlarda açık ama BAĞLANMADI — \"Servisi yeniden başlat\"a bas"; stCol = 0xFFFFB020; }
        else { stTxt = "● Servis KAPALI — Erişilebilirlik'te \"Kumanda Eşleme\"yi aç"; stCol = 0xFFFF5A5A; }
        TextView st = text(stTxt, 18, stCol);
        st.setPadding(0, 0, 0, dp(6));
        root.addView(st);
        boolean on = bound;

        TextView diag = text("Android " + android.os.Build.VERSION.RELEASE + " (API " + android.os.Build.VERSION.SDK_INT + ")"
                + "  •  tuş filtresi: " + (KeyMapService.filterFlagOk ? "evet" : "hayır")
                + "  •  yetki: " + (KeyMapService.capOk ? "evet" : "hayır")
                + "  •  " + android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL, 13, 0xFF909090);
        root.addView(diag);

        keyTest = text("Tuş testi: kumandada bir tuşa bas…", 16, 0xFF80C8FF);
        keyTest.setPadding(0, 0, 0, dp(6));
        root.addView(keyTest);

        boolean perm = Watchdog.hasPermission(this);
        TextView ar = text(perm ? "● Otomatik yeniden açma: AKTİF (servis kapanırsa 5 sn içinde geri açılır)"
                        : "● Otomatik yeniden açma: İZİN YOK — servis kapanıyorsa aşağıdaki ADB komutunu bir kez çalıştır",
                15, perm ? 0xFF4CD964 : 0xFFFFB020);
        ar.setPadding(0, 0, 0, dp(10));
        root.addView(ar);

        if (perm && !on) {
            Button now = button("Servisi yeniden başlat");
            now.setOnClickListener(v -> {
                new Thread(() -> {
                    if (Watchdog.isEnabled(this)) Watchdog.forceRestart(this);
                    else Watchdog.ensureEnabled(this);
                    h.postDelayed(this::build, 2000);
                }).start();
            });
            root.addView(now);
        }

        Button acc = button("Erişilebilirlik ayarlarını aç");
        acc.setOnClickListener(v -> {
            try { startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); }
            catch (Exception e) { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
        });
        root.addView(acc);

        Button ref = button("Durumu yenile");
        ref.setOnClickListener(v -> build());
        root.addView(ref);

        if (!perm) {
            TextView adb = text("Bilgisayardan (ADB) bir kez:\nadb shell pm grant com.alikiyak.kumanda android.permission.WRITE_SECURE_SETTINGS",
                    14, 0xFFB0B0B0);
            adb.setTextIsSelectable(true);
            adb.setPadding(0, dp(6), 0, dp(6));
            root.addView(adb);
        }

        final String crash = getSharedPreferences("diag", MODE_PRIVATE).getString("crash", null);
        if (crash != null) {
            TextView ct = text("Son hata (bunun fotoğrafını Claude'a gönder):\n" + crash, 12, 0xFFFF8080);
            ct.setPadding(0, dp(8), 0, 0);
            root.addView(ct);
            Button cc = button("Hata kaydını temizle");
            cc.setOnClickListener(v -> {
                getSharedPreferences("diag", MODE_PRIVATE).edit().remove("crash").apply();
                build();
            });
            root.addView(cc);
        }

        Button add = button("＋  Yeni tuş ata");
        add.setOnClickListener(v -> startLearn());
        root.addView(add);
        add.requestFocus();

        TextView hdr = text("Atanmış tuşlar", 20, Color.WHITE);
        hdr.setPadding(0, dp(20), 0, dp(6));
        root.addView(hdr);

        List<Integer> codes = Store.codes(this);
        if (codes.isEmpty()) {
            root.addView(text("Henüz tuş atanmadı.", 16, 0xFFB0B0B0));
        }
        for (int code : codes) {
            String s = Store.get(this, code, false);
            String l = Store.get(this, code, true);
            Button bt = button(keyName(code) + "\nKısa: " + Actions.label(this, s)
                    + "     Uzun: " + Actions.label(this, l));
            bt.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            bt.setAllCaps(false);
            bt.setOnClickListener(v -> editKey(code));
            root.addView(bt);
        }

        if (!codes.isEmpty()) {
            Button clr = button("Tümünü sil");
            clr.setOnClickListener(v -> new AlertDialog.Builder(this)
                    .setTitle("Tüm atamalar silinsin mi?")
                    .setPositiveButton("Sil", (d, w) -> { Store.clear(this); build(); })
                    .setNegativeButton("Vazgeç", null).show());
            root.addView(clr);
        }

        TextView tip = text("İpucu: Bir tuşa hem kısa hem uzun basış görevi verebilirsin. "
                + "Bu ekran açıkken uygulama açma gibi görevler duraklatılır, böylece uygulama kilitlenmez.",
                14, 0xFF909090);
        tip.setPadding(0, dp(20), 0, 0);
        root.addView(tip);

        TextView credit = text("Yönetici: Ali Kıyak", 14, 0xFF909090);
        credit.setGravity(Gravity.END);
        credit.setPadding(0, dp(16), 0, 0);
        root.addView(credit);
    }

    // ---------- Tuş öğrenme ----------
    private void startLearn() {
        if (false) {
            new AlertDialog.Builder(this)
                    .setTitle("Önce servisi aç")
                    .setMessage("Ayarlar › Erişilebilirlik › Kumanda Eşleme'yi açman gerekiyor. "
                            + "Bu açık olmadan tuşlar yakalanamaz.")
                    .setPositiveButton("Ayarları aç", (d, w) -> {
                        try { startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); }
                        catch (Exception e) { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
                    })
                    .setNegativeButton("Kapat", null).show();
            return;
        }
        learnDialog = new AlertDialog.Builder(this)
                .setTitle("Tuşa bas")
                .setMessage("Nebula kumandasında atamak istediğin tuşa şimdi bas.\n(10 saniye içinde)")
                .setCancelable(false)
                .create();
        learnDialog.show();
        learnSawDown = false;
        learnTimeout = () -> {
            activityLearn = null;
            KeyMapService.learnListener = null;
            if (learnDialog != null) learnDialog.dismiss();
        };
        h.postDelayed(learnTimeout, 10000);
        KeyMapService.LearnListener onLearn = code -> {
            if (activityLearn == null) return;
            activityLearn = null;
            KeyMapService.learnListener = null;
            h.removeCallbacks(learnTimeout);
            if (learnDialog != null) learnDialog.dismiss();
            if (Store.get(this, code, false) != null || Store.get(this, code, true) != null) {
                editKey(code);
            } else {
                choosePressType(code);
            }
        };
        activityLearn = onLearn;
        KeyMapService.startLearning(onLearn);
    }

    private boolean learnSawDown;

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        int code = e.getKeyCode();
        if (activityLearn != null) {
            if (e.getAction() == KeyEvent.ACTION_DOWN) learnSawDown = true;
            else if (e.getAction() == KeyEvent.ACTION_UP && learnSawDown) {
                learnSawDown = false;
                activityLearn.onKey(code);
            }
            return true;
        }
        if (e.getAction() == KeyEvent.ACTION_DOWN && keyTest != null) {
            boolean svc = KeyMapService.lastKey == code
                    && System.currentTimeMillis() - KeyMapService.lastKeyTime < 1500;
            keyTest.setText("Tuş testi: " + KeyEvent.keyCodeToString(code).replace("KEYCODE_", "")
                    + " (" + code + ") — servis " + (svc ? "GÖRDÜ ✓" : "GÖRMEDİ ✗"));
        }
        return super.dispatchKeyEvent(e);
    }

    private void choosePressType(int code) {
        new AlertDialog.Builder(this)
                .setTitle(keyName(code) + " — hangi basış?")
                .setItems(new String[]{"Kısa basış", "Uzun basış (basılı tut)"},
                        (d, w) -> chooseAction(code, w == 1))
                .setNegativeButton("Vazgeç", null).show();
    }

    private void editKey(int code) {
        String[] items = {"Kısa basış görevini değiştir", "Uzun basış görevini değiştir",
                "Kısa basış görevini kaldır", "Uzun basış görevini kaldır", "Bu tuşu tamamen sil"};
        new AlertDialog.Builder(this)
                .setTitle(keyName(code))
                .setItems(items, (d, w) -> {
                    switch (w) {
                        case 0: chooseAction(code, false); break;
                        case 1: chooseAction(code, true); break;
                        case 2: Store.set(this, code, false, null); build(); break;
                        case 3: Store.set(this, code, true, null); build(); break;
                        case 4: Store.removeKey(this, code); build(); break;
                    }
                })
                .setNegativeButton("Kapat", null).show();
    }

    private void chooseAction(int code, boolean isLong) {
        String[] labels = new String[Actions.LIST.length];
        for (int i = 0; i < labels.length; i++) labels[i] = Actions.LIST[i][1];
        new AlertDialog.Builder(this)
                .setTitle((isLong ? "Uzun basış" : "Kısa basış") + " görevi")
                .setItems(labels, (d, w) -> {
                    String id = Actions.LIST[w][0];
                    if (id.equals("APP")) chooseApp(code, isLong);
                    else { Store.set(this, code, isLong, id); build(); }
                })
                .setNegativeButton("Vazgeç", null).show();
    }

    private void chooseApp(int code, boolean isLong) {
        PackageManager pm = getPackageManager();
        List<ResolveInfo> all = new ArrayList<>();
        Intent i1 = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        Intent i2 = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        all.addAll(pm.queryIntentActivities(i1, 0));
        all.addAll(pm.queryIntentActivities(i2, 0));
        List<String[]> apps = new ArrayList<>();
        List<String> seen = new ArrayList<>();
        for (ResolveInfo r : all) {
            String pkg = r.activityInfo.packageName;
            if (seen.contains(pkg)) continue;
            seen.add(pkg);
            apps.add(new String[]{r.loadLabel(pm).toString(), pkg});
        }
        Collections.sort(apps, (a, b) -> a[0].compareToIgnoreCase(b[0]));
        String[] names = new String[apps.size()];
        for (int i = 0; i < names.length; i++) names[i] = apps.get(i)[0];
        new AlertDialog.Builder(this)
                .setTitle("Hangi uygulama açılsın?")
                .setItems(names, (d, w) -> {
                    Store.set(this, code, isLong, "APP:" + apps.get(w)[1]);
                    build();
                })
                .setNegativeButton("Vazgeç", null).show();
    }

    // ---------- Yardımcılar ----------
    private String keyName(int code) {
        String n = KeyEvent.keyCodeToString(code).replace("KEYCODE_", "");
        return "Tuş: " + n + " (" + code + ")";
    }

    private TextView text(String s, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        return t;
    }

    private Button button(String s) {
        Button b = new Button(this);
        b.setText(s);
        b.setTextSize(18);
        b.setAllCaps(false);
        b.setFocusable(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(6);
        b.setLayoutParams(lp);
        return b;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
