package pk.hca.taskmanager;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.SystemClock;
import android.view.View;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Home-screen widget: today's due + overdue tasks.
 * Data: the "wg" field the web app writes into the user's own Firestore doc tm/{uid} on every sync.
 * Read with the user's own sign-in (Firebase refresh token handed over once by the web app), so the
 * Firestore rules stay "owner only".
 */
public class TodayWidget extends AppWidgetProvider {
    static final String PREFS = "tmw";
    static final String ACT_REFRESH = "pk.hca.taskmanager.REFRESH";
    static final String WEB = "https://drabdulwahabaslam.github.io/task-manager/index.html";
    static final String API_KEY = "AIzaSyAiJ9XHSGlk4iUPF8zk46hPL6DgEFpK3X8";
    static final String PROJECT = "task-manager-e6d5e";
    static final int[] ROW = {R.id.row1, R.id.row2, R.id.row3, R.id.row4, R.id.row5};
    static final int[] PV = {R.id.p1, R.id.p2, R.id.p3, R.id.p4, R.id.p5};
    static final int[] TV = {R.id.t1, R.id.t2, R.id.t3, R.id.t4, R.id.t5};
    static final int[] WV = {R.id.w1, R.id.w2, R.id.w3, R.id.w4, R.id.w5};

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        drawAll(c, false);
        fetchAsync(c, goAsync());
    }

    @Override public void onReceive(Context c, Intent i) {
        if (ACT_REFRESH.equals(i.getAction())) {
            drawAll(c, true);
            fetchAsync(c, goAsync());
        } else super.onReceive(c, i);
    }

    static void scheduleRefresh(Context c, long delayMs) {
        Intent i = new Intent(c, TodayWidget.class).setAction(ACT_REFRESH);
        if (delayMs <= 0) { c.sendBroadcast(i); return; }
        PendingIntent pi = PendingIntent.getBroadcast(c, (int) (delayMs / 1000), i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am != null) am.set(AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + delayMs, pi);
    }

    static void fetchAsync(final Context c, final PendingResult pr) {
        new Thread(() -> {
            try { fetch(c); } catch (Exception e) {
                c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("err", "Offline – Showing Last Data").apply();
            } finally {
                drawAll(c, false);
                if (pr != null) pr.finish();
            }
        }).start();
    }

    static void fetch(Context c) throws Exception {
        SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String rt = p.getString("rt", null), uid = p.getString("uid", null);
        if (rt == null || uid == null) return;
        String idt = p.getString("idt", null);
        if (idt == null || System.currentTimeMillis() > p.getLong("idtExp", 0)) {
            JSONObject t = new JSONObject(http("https://securetoken.googleapis.com/v1/token?key=" + API_KEY, null,
                    "grant_type=refresh_token&refresh_token=" + URLEncoder.encode(rt, "UTF-8")));
            idt = t.getString("id_token");
            long exp = System.currentTimeMillis() + (Long.parseLong(t.optString("expires_in", "3600")) - 120) * 1000L;
            p.edit().putString("idt", idt).putLong("idtExp", exp).putString("rt", t.optString("refresh_token", rt)).apply();
        }
        JSONObject doc = new JSONObject(http("https://firestore.googleapis.com/v1/projects/" + PROJECT
                + "/databases/(default)/documents/tm/" + uid + "?mask.fieldPaths=wg", idt, null));
        JSONObject f = doc.optJSONObject("fields");
        String wg = f != null && f.has("wg") ? f.getJSONObject("wg").optString("stringValue", null) : null;
        SharedPreferences.Editor e = p.edit().remove("err").putLong("at", System.currentTimeMillis());
        if (wg != null) e.putString("wg", wg);
        e.apply();
    }

    static String http(String url, String bearer, String form) throws Exception {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        h.setConnectTimeout(12000); h.setReadTimeout(12000);
        if (bearer != null) h.setRequestProperty("Authorization", "Bearer " + bearer);
        if (form != null) {
            h.setRequestMethod("POST"); h.setDoOutput(true);
            h.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
            try (OutputStream o = h.getOutputStream()) { o.write(form.getBytes("UTF-8")); }
        }
        int code = h.getResponseCode();
        InputStream in = code < 400 ? h.getInputStream() : h.getErrorStream();
        ByteArrayOutputStream b = new ByteArrayOutputStream(); byte[] buf = new byte[8192]; int n;
        while (in != null && (n = in.read(buf)) > 0) b.write(buf, 0, n);
        if (code >= 400) throw new Exception("HTTP " + code);
        return b.toString("UTF-8");
    }

    static PendingIntent open(Context c, String url, int req) {
        Intent i = new Intent(c, Launcher.class).setAction(Intent.ACTION_VIEW).setData(Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(c, req, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    static void drawAll(Context c, boolean loading) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int[] ids = m.getAppWidgetIds(new ComponentName(c, TodayWidget.class));
        if (ids.length == 0) return;
        m.updateAppWidget(ids, build(c, loading));
    }

    static RemoteViews build(Context c, boolean loading) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_today);
        SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        Date now = new Date();
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now);
        String hhmm = new SimpleDateFormat("HHmm", Locale.US).format(now);
        v.setTextViewText(R.id.date, new SimpleDateFormat("EEE dd MMM yy", Locale.US).format(now));
        v.setOnClickPendingIntent(R.id.root, open(c, WEB + "?src=apk&go=today", 1));
        v.setOnClickPendingIntent(R.id.add, open(c, WEB + "?src=apk&a=add", 2));
        v.setOnClickPendingIntent(R.id.refresh, PendingIntent.getBroadcast(c, 3,
                new Intent(c, TodayWidget.class).setAction(ACT_REFRESH), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        for (int r : ROW) v.setViewVisibility(r, View.GONE);
        v.setTextViewText(R.id.nil, "");

        String wg = p.getString("wg", null);
        if (p.getString("rt", null) == null) {
            v.setTextViewText(R.id.counts, "Not Linked Yet");
            v.setTextViewText(R.id.nil, "Open App › Settings › Cloud Sync › Link Home-Screen Widget");
            v.setTextColor(R.id.nil, Color.parseColor("#E8C85A"));
            v.setTextViewText(R.id.foot, "");
            return v;
        }
        List<JSONObject> od = new ArrayList<>(), due = new ArrayList<>();
        String mb = "";
        try {
            JSONObject w = wg == null ? new JSONObject() : new JSONObject(wg);
            JSONArray it = w.optJSONArray("items");
            for (int i = 0; it != null && i < it.length(); i++) {
                JSONObject x = it.getJSONObject(i);
                String d = x.optString("d", ""), tm = x.optString("tm", "").replace(":", "");
                if (d.isEmpty() || d.compareTo(today) > 0) continue;
                if (d.compareTo(today) < 0 || (!tm.isEmpty() && tm.compareTo(hhmm) < 0)) od.add(x); else due.add(x);
            }
            JSONObject m = w.optJSONObject("mb");
            if (m != null && !m.optString("d").isEmpty() && m.optString("d").compareTo(today) >= 0)
                mb = "Next MB " + fmtD(m.optString("d")) + (m.optString("tm").isEmpty() ? "" : " " + m.optString("tm").replace(":", "") + " Hrs") + " · " + m.optInt("n") + " Pts";
        } catch (Exception ignored) { }
        Collections.sort(od, TodayWidget::cmp); Collections.sort(due, TodayWidget::cmp);
        List<JSONObject> all = new ArrayList<>(od); all.addAll(due);
        v.setTextViewText(R.id.counts, due.size() + " Due Today  ·  " + od.size() + " Overdue");
        for (int i = 0; i < ROW.length && i < all.size(); i++) {
            JSONObject x = all.get(i);
            String pri = x.optString("p", "P3");
            v.setViewVisibility(ROW[i], View.VISIBLE);
            v.setTextViewText(PV[i], pri);
            v.setTextColor(PV[i], Color.parseColor(pri.equals("P1") ? "#FF8A80" : pri.equals("P2") ? "#FFD27A" : pri.equals("P3") ? "#9FC9F0" : "#C8CCBC"));
            v.setTextViewText(TV[i], x.optString("t"));
            boolean isOd = i < od.size();
            String tm = x.optString("tm", "").replace(":", "");
            v.setTextViewText(WV[i], isOd ? (x.optString("d").equals(today) ? "Late" : "Overdue") : (tm.isEmpty() ? "Today" : tm + " Hrs"));
            v.setTextColor(WV[i], Color.parseColor(isOd ? "#FF8A80" : "#B9C0A4"));
        }
        if (all.size() > ROW.length) v.setTextViewText(R.id.nil, "+ " + (all.size() - ROW.length) + " More");
        else if (all.isEmpty()) v.setTextViewText(R.id.nil, wg == null ? "Waiting For First Sync…" : "✓ Nil Due Today");
        v.setTextColor(R.id.nil, Color.parseColor(all.isEmpty() ? "#9CD38A" : "#E8C85A"));
        long at = p.getLong("at", 0);
        String st = loading ? "Updating…" : p.getString("err", null) != null ? p.getString("err", "") :
                at > 0 ? "Updated " + new SimpleDateFormat("HHmm", Locale.US).format(new Date(at)) + " Hrs" : "";
        v.setTextViewText(R.id.foot, (mb.isEmpty() ? "" : mb + "   ") + st);
        return v;
    }

    static int cmp(JSONObject a, JSONObject b) {
        int c = a.optString("p", "P3").compareTo(b.optString("p", "P3"));
        if (c != 0) return c;
        c = a.optString("d").compareTo(b.optString("d"));
        if (c != 0) return c;
        return a.optString("tm").compareTo(b.optString("tm"));
    }

    static String fmtD(String ymd) {
        try {
            Date d = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(ymd);
            return new SimpleDateFormat("dd MMM", Locale.US).format(d);
        } catch (Exception e) { return ymd; }
    }
}
