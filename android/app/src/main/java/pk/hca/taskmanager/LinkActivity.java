package pk.hca.taskmanager;

import android.app.Activity;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

/** Receives tmhca://link?uid=..&rt=.. from the web app (Settings > Link Home-Screen Widget). */
public class LinkActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Uri u = getIntent().getData();
        if (u != null && u.getQueryParameter("rt") != null && u.getQueryParameter("uid") != null) {
            getSharedPreferences(TodayWidget.PREFS, MODE_PRIVATE).edit()
                .putString("rt", u.getQueryParameter("rt")).putString("uid", u.getQueryParameter("uid"))
                .remove("idt").putLong("idtExp", 0).apply();
            Toast.makeText(this, "Widget Linked ✓", Toast.LENGTH_SHORT).show();
            TodayWidget.scheduleRefresh(this, 0);
        } else if (u != null && "1".equals(u.getQueryParameter("off"))) {
            getSharedPreferences(TodayWidget.PREFS, MODE_PRIVATE).edit().clear().apply();
            TodayWidget.scheduleRefresh(this, 0);
        }
        finish();
    }
}
