package pk.hca.taskmanager;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;
import android.widget.RemoteViews;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Home-screen widget: scrollable list (Today / Overdue / All Open / MB Points / Checklist / Habits) with tick boxes. */
public class TodayWidget extends AppWidgetProvider {
    static final String PREFS = Data.PREFS;
    static final String ACT_REFRESH = "pk.hca.taskmanager.REFRESH";
    static final String ACT_REDRAW = "pk.hca.taskmanager.REDRAW";

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        drawAll(c, false);
        syncAsync(c, goAsync());
    }

    @Override public void onDeleted(Context c, int[] ids) {
        android.content.SharedPreferences.Editor e = Data.p(c).edit();
        for (int id : ids) e.remove("list_" + id);
        e.apply();
    }

    @Override public void onReceive(Context c, Intent i) {
        if (ACT_REFRESH.equals(i.getAction())) { drawAll(c, true); syncAsync(c, goAsync()); }
        else if (ACT_REDRAW.equals(i.getAction())) { drawAll(c, false); if (i.getBooleanExtra("sync", false)) syncAsync(c, goAsync()); }
        else super.onReceive(c, i);
    }

    static void scheduleRefresh(Context c, long delayMs) {
        Intent i = new Intent(c, TodayWidget.class).setAction(ACT_REFRESH);
        if (delayMs <= 0) { c.sendBroadcast(i); return; }
        PendingIntent pi = PendingIntent.getBroadcast(c, 100 + (int) (delayMs / 1000), i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am != null) am.set(AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + delayMs, pi);
    }

    /** Redraw now (after a tick / new entry) and push it to the cloud in the background. */
    static void changed(Context c) {
        c.sendBroadcast(new Intent(c, TodayWidget.class).setAction(ACT_REDRAW).putExtra("sync", true));
    }

    static void syncAsync(final Context c, final PendingResult pr) {
        new Thread(() -> {
            try { Data.sync(c); }
            catch (Exception e) { if (Data.linked(c)) Data.p(c).edit().putString("err", "Offline – Will Sync Later").apply(); }
            finally { drawAll(c, false); if (pr != null) pr.finish(); }
        }).start();
    }

    static PendingIntent openApp(Context c, String q, int req) {
        Intent i = new Intent(c, Launcher.class).setAction(Intent.ACTION_VIEW).setData(Uri.parse(Data.url(q))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(c, req, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    static void drawAll(Context c, boolean loading) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int[] ids = m.getAppWidgetIds(new ComponentName(c, TodayWidget.class));
        for (int id : ids) m.updateAppWidget(id, build(c, id, loading));
        m.notifyAppWidgetViewDataChanged(ids, R.id.list);
    }

    @SuppressWarnings("deprecation")
    static RemoteViews build(Context c, int wid, boolean loading) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_today);
        String list = Data.listOf(c, wid);
        v.setTextViewText(R.id.title, Data.nameOf(list) + "  ▾");
        v.setOnClickPendingIntent(R.id.hdr, PendingIntent.getActivity(c, 1000 + wid,
                new Intent(c, ListPickActivity.class).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, wid).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        v.setOnClickPendingIntent(R.id.add, PendingIntent.getActivity(c, 2000 + wid,
                new Intent(c, AddActivity.class).putExtra("list", list).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        v.setOnClickPendingIntent(R.id.refresh, PendingIntent.getBroadcast(c, 3,
                new Intent(c, TodayWidget.class).setAction(ACT_REFRESH), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));

        Intent svc = new Intent(c, WidgetService.class).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, wid).putExtra("list", list);
        svc.setData(Uri.parse(svc.toUri(Intent.URI_INTENT_SCHEME)));
        v.setRemoteAdapter(R.id.list, svc);
        v.setEmptyView(R.id.list, R.id.empty);
        int fl = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0);
        v.setPendingIntentTemplate(R.id.list, PendingIntent.getActivity(c, 4000 + wid,
                new Intent(c, ItemActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), fl));

        if (!Data.linked(c)) {
            v.setTextViewText(R.id.counts, "Not Linked Yet");
            v.setTextViewText(R.id.empty, "Open App › Settings › Cloud Sync ›\nLink Home-Screen Widget");
            v.setTextColor(R.id.empty, 0xFFF0D27A);
            v.setOnClickPendingIntent(R.id.empty, openApp(c, "go=settings", 5));
            v.setTextViewText(R.id.foot, "");
            return v;
        }
        v.setTextViewText(R.id.counts, Data.counts(c, list));
        boolean tasks = Data.isTaskList(list);
        v.setTextViewText(R.id.empty, list.equals("star") ? "Tap ☆ On Any Task To Star It" : list.equals("overdue") ? "✓ Nil Overdue" : list.equals("today") ? "✓ Nil Due Today" : tasks ? "✓ Nil Open Tasks" : "Nil Entries – Tap ＋ To Add");
        v.setTextColor(R.id.empty, 0xFF9CD38A);
        long at = Data.p(c).getLong("at", 0);
        String err = Data.p(c).getString("err", null);
        v.setTextViewText(R.id.foot, loading ? "Updating…" : err != null ? err : at > 0 ? "Updated " + new SimpleDateFormat("dd MMM HHmm", Locale.US).format(new Date(at)) + " Hrs" : "");
        v.setViewVisibility(R.id.foot, View.VISIBLE);
        return v;
    }
}
