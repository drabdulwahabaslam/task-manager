package pk.hca.taskmanager;

import android.os.Bundle;

/** Opens the live web app full-screen (Trusted Web Activity) and nudges the widget to refresh shortly after. */
public class Launcher extends com.google.androidbrowserhelper.trusted.LauncherActivity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        TodayWidget.scheduleRefresh(this, 90_000L);
        TodayWidget.scheduleRefresh(this, 6 * 60_000L);
    }
}
