package com.selcukyus.yansit;
import android.app.Activity;
import android.content.*;
import android.os.Bundle;
import android.widget.Toast;
/** Bazi TV'lerin uygulama listesi Perde TV'yi gostermiyor. Bu kucuk kutu listede gorunur ve Perde TV'yi acar. */
public class MainActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        try { startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(new ComponentName("com.selcukyus.perde", "com.selcukyus.perde.MainActivity")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
        catch (RuntimeException e) { Toast.makeText(this, "tr".equals(java.util.Locale.getDefault().getLanguage()) ? "Perde TV kurulu değil" : "Perde TV isn't installed", Toast.LENGTH_LONG).show(); }
        finish(); overridePendingTransition(0, 0);
    }
}
