package com.selcukyus.perde;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Ayarlardan acildiysa TV acilinca Perde TV'yi baslatir. */
public final class Boot extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        if (!c.getSharedPreferences("perde", 0).getBoolean("boot", false)) return;
        try { c.startActivity(new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (RuntimeException e) { /* TV izin vermedi */ }
    }
}
