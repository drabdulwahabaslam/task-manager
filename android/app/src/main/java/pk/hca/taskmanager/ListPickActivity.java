package pk.hca.taskmanager;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.os.Bundle;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

/** "▾" on the widget: choose which list it shows. */
public class ListPickActivity extends Activity {
    static final String[] ICONS = {"⭐", "📅", "⚠️", "📋", "🎖", "☑️", "🔥"};

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        final int wid = getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 0);
        String cur = Data.listOf(this, wid);
        LinearLayout p = Ui.panel(this);
        p.addView(Ui.title(this, "Show On Widget"));
        for (int i = 0; i < Data.LISTS.length; i++) {
            final String key = Data.LISTS[i];
            p.addView(Ui.big(this, ICONS[i], Data.NAMES[i] + (key.equals(cur) ? "   ✓" : ""), v -> {
                Data.p(this).edit().putString("list_" + wid, key).apply();
                TodayWidget.changed(this);
                finish();
            }));
        }
        FrameLayout f = new FrameLayout(this); int m = Ui.dp(this, 14); f.setPadding(m, m, m, m); f.addView(p);
        setContentView(f); Ui.window(this);
    }
}
