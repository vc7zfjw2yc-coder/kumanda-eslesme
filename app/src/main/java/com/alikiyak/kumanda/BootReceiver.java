package com.alikiyak.kumanda;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Projektör açılınca servisi geri açar ve bekçiyi başlatır. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        Watchdog.ensureEnabled(c);
        KeeperService.start(c);
    }
}
