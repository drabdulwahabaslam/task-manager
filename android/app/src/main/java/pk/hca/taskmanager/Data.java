package pk.hca.taskmanager;

import android.content.Context;
import android.content.SharedPreferences;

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
import java.util.Collections;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

/**
 * Widget data. Reads field "wg" of the owner-only doc tm/{uid}; writes widget entries/ticks as
 * separate fields "op_<id>" which the web app applies once (inside its sync transaction) and then removes.
 * Until applied, ops are kept here as "pending" so the widget shows the change immediately.
 */
final class Data {
    static final String PREFS = "tmw";
    static final String WEB = "https://drabdulwahabaslam.github.io/task-manager/index.html";
    static final String API_KEY = "AIzaSyAiJ9XHSGlk4iUPF8zk46hPL6DgEFpK3X8";
    static final String PROJECT = "task-manager-e6d5e";
    static final String[] LISTS = {"today", "overdue", "open", "mb", "cl", "hb"};
    static final String[] NAMES = {"Today Tasks", "Overdue Tasks", "All Open Tasks", "MB Points", "Daily Checklist", "Habits"};

    static final class Row {
        String type, id, title, meta, sk = ""; int metaColor = 0xFFC9CDB8; boolean on, overdue;
    }

    static SharedPreferences p(Context c) { return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE); }
    static boolean linked(Context c) { return p(c).getString("rt", null) != null; }
    static String listOf(Context c, int wid) { return p(c).getString("list_" + wid, "today"); }
    static String nameOf(String key) { for (int i = 0; i < LISTS.length; i++) if (LISTS[i].equals(key)) return NAMES[i]; return NAMES[0]; }
    static String today() { return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()); }
    static String url(String q) { return WEB + "?src=apk&av=" + BuildConfig.VERSION_CODE + (q == null ? "" : "&" + q); }
    static String newId() { return Long.toString(System.currentTimeMillis(), 36) + Long.toString((long) (Math.random() * 1e8), 36); }

    static JSONObject feed(Context c) {
        try { return new JSONObject(p(c).getString("wg", "{}")); } catch (Exception e) { return new JSONObject(); }
    }
    static JSONObject pend(Context c) {
        try { return new JSONObject(p(c).getString("pend", "{}")); } catch (Exception e) { return new JSONObject(); }
    }
    static synchronized void savePend(Context c, JSONObject o) { p(c).edit().putString("pend", o.toString()).apply(); }

    /* ---------- add an op (tick / new entry) ---------- */
    static synchronized void addOp(Context c, JSONObject op) {
        try {
            String id = newId();
            op.put("oid", id).put("at", System.currentTimeMillis()).put("d", today());
            JSONObject pd = pend(c);
            // a newer toggle on the same entry replaces the older one
            Iterator<String> it = pd.keys(); List<String> drop = new ArrayList<>();
            while (it.hasNext()) { String k = it.next(); JSONObject o = pd.getJSONObject(k);
                if (!o.optBoolean("sent") && !"add".equals(o.optString("t")) && o.optString("t").equals(op.optString("t")) && o.optString("id").equals(op.optString("id"))) drop.add(k); }
            for (String k : drop) pd.remove(k);
            pd.put(id, op);
            savePend(c, pd);
        } catch (Exception ignored) { }
    }

    /* ---------- network: send pending ops, then fetch feed ---------- */
    static void sync(Context c) throws Exception {
        SharedPreferences p = p(c);
        String uid = p.getString("uid", null);
        if (uid == null) return;
        String idt = token(c);
        String doc = "https://firestore.googleapis.com/v1/projects/" + PROJECT + "/databases/(default)/documents/tm/" + uid;
        JSONObject pd = pend(c);
        Iterator<String> it = pd.keys(); List<String> keys = new ArrayList<>();
        while (it.hasNext()) keys.add(it.next());
        for (String k : keys) {
            JSONObject o = pd.getJSONObject(k);
            if (o.optBoolean("sent")) continue;
            JSONObject body = new JSONObject().put("fields", new JSONObject().put("op_" + k, new JSONObject().put("stringValue", o.toString())));
            http(doc + "?updateMask.fieldPaths=op_" + k + "&mask.fieldPaths=op_" + k, idt, "PATCH", body.toString());
            o.put("sent", true);
            savePend(c, pd);
        }
        StringBuilder q = new StringBuilder("?mask.fieldPaths=wg");
        for (String k : keys) q.append("&mask.fieldPaths=op_").append(k);
        JSONObject d = new JSONObject(http(doc + q, idt, "GET", null));
        JSONObject f = d.optJSONObject("fields");
        if (f == null) f = new JSONObject();
        SharedPreferences.Editor e = p.edit().remove("err").putLong("at", System.currentTimeMillis());
        if (f.has("wg")) e.putString("wg", f.getJSONObject("wg").optString("stringValue", "{}"));
        e.apply();
        // ops no longer in the doc were applied by the app -> drop them (the feed now shows the result)
        JSONObject now = pend(c);
        for (String k : keys) if (now.has(k) && now.getJSONObject(k).optBoolean("sent") && !f.has("op_" + k) && f.has("wg")) now.remove(k);
        savePend(c, now);
    }

    static String token(Context c) throws Exception {
        SharedPreferences p = p(c);
        String rt = p.getString("rt", null), idt = p.getString("idt", null);
        if (rt == null) throw new Exception("not linked");
        if (idt != null && System.currentTimeMillis() < p.getLong("idtExp", 0)) return idt;
        JSONObject t = new JSONObject(http("https://securetoken.googleapis.com/v1/token?key=" + API_KEY, null, "FORM",
                "grant_type=refresh_token&refresh_token=" + URLEncoder.encode(rt, "UTF-8")));
        idt = t.getString("id_token");
        long exp = System.currentTimeMillis() + (Long.parseLong(t.optString("expires_in", "3600")) - 120) * 1000L;
        p.edit().putString("idt", idt).putLong("idtExp", exp).putString("rt", t.optString("refresh_token", rt)).apply();
        return idt;
    }

    static String http(String url, String bearer, String method, String body) throws Exception {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        h.setConnectTimeout(12000); h.setReadTimeout(15000);
        if (bearer != null) h.setRequestProperty("Authorization", "Bearer " + bearer);
        if (body != null) {
            h.setRequestMethod("POST"); h.setDoOutput(true);
            if ("PATCH".equals(method)) h.setRequestProperty("X-HTTP-Method-Override", "PATCH");
            h.setRequestProperty("Content-Type", "FORM".equals(method) ? "application/x-www-form-urlencoded" : "application/json");
            try (OutputStream o = h.getOutputStream()) { o.write(body.getBytes("UTF-8")); }
        }
        int code = h.getResponseCode();
        InputStream in = code < 400 ? h.getInputStream() : h.getErrorStream();
        ByteArrayOutputStream b = new ByteArrayOutputStream(); byte[] buf = new byte[8192]; int n;
        while (in != null && (n = in.read(buf)) > 0) b.write(buf, 0, n);
        if (code >= 400) throw new Exception("HTTP " + code);
        return b.toString("UTF-8");
    }

    /* ---------- build the rows of one list (feed + pending ops) ---------- */
    static List<Row> rows(Context c, String list) {
        List<Row> out = new ArrayList<>();
        JSONObject w = feed(c), pd = pend(c);
        String t0 = today(), hhmm = new SimpleDateFormat("HHmm", Locale.US).format(new Date());
        boolean sameDay = t0.equals(w.optString("day"));
        try {
            if (list.equals("today") || list.equals("overdue") || list.equals("open")) {
                List<JSONObject> tasks = new ArrayList<>();
                JSONArray a = w.optJSONArray("tasks");
                for (int i = 0; a != null && i < a.length(); i++) tasks.add(a.getJSONObject(i));
                Iterator<String> it = pd.keys();
                List<String> doneIds = new ArrayList<>();
                while (it.hasNext()) { JSONObject o = pd.getJSONObject(it.next());
                    if ("done".equals(o.optString("t"))) doneIds.add(o.optString("id"));
                    if ("add".equals(o.optString("t")) && "task".equals(o.optString("k")) && !hasId(a, o.optString("id")))
                        tasks.add(new JSONObject().put("id", o.optString("id")).put("t", o.optString("x")).put("p", o.optString("pri", "P3"))
                                .put("d", o.optString("due")).put("tm", o.optString("time").replace(":", "")).put("by", o.optString("by")).put("pend", true)); }
                List<Row> od = new ArrayList<>(), dt = new ArrayList<>(), rest = new ArrayList<>();
                for (JSONObject x : tasks) {
                    if (doneIds.contains(x.optString("id"))) continue;
                    String d = x.optString("d", ""), tm = x.optString("tm", "").replace(":", "");
                    boolean isOd = !d.isEmpty() && (d.compareTo(t0) < 0 || (d.equals(t0) && !tm.isEmpty() && tm.compareTo(hhmm) < 0));
                    boolean isToday = d.equals(t0) && !isOd;
                    Row r = new Row(); r.type = "task"; r.id = x.optString("id"); r.title = x.optString("t"); r.overdue = isOd;
                    String pri = x.optString("p", "P3"), by = x.optString("by", "");
                    String when = isOd ? (d.equals(t0) ? "Late Today" : "Overdue · " + fmtD(d)) : isToday ? (tm.isEmpty() ? "Today" : tm + " Hrs") : d.isEmpty() ? "No Date" : fmtD(d) + (tm.isEmpty() ? "" : " " + tm + " Hrs");
                    r.meta = pri + "  ·  " + when + (by.isEmpty() || by.equals("Self") ? "" : "  ·  " + by) + (x.optBoolean("pend") ? "  ·  ⏳" : "");
                    r.metaColor = isOd ? 0xFFFF8A80 : pri.equals("P1") ? 0xFFFFAB91 : pri.equals("P2") ? 0xFFFFD27A : pri.equals("P3") ? 0xFF9FC9F0 : 0xFFC9CDB8;
                    (isOd ? od : isToday ? dt : rest).add(tagSort(r, pri, d, tm));
                }
                Collections.sort(od, Data::cmp); Collections.sort(dt, Data::cmp); Collections.sort(rest, Data::cmp);
                if (list.equals("today")) out.addAll(dt);
                else if (list.equals("overdue")) out.addAll(od);
                else { out.addAll(od); out.addAll(dt); out.addAll(rest); }
            } else {
                String key = list.equals("mb") ? "pts" : list;
                String tog = list.equals("mb") ? "mbt" : list;
                JSONArray a = w.optJSONArray(key);
                List<JSONObject> items = new ArrayList<>();
                for (int i = 0; a != null && i < a.length(); i++) items.add(a.getJSONObject(i));
                Iterator<String> it = pd.keys();
                List<JSONObject> ops = new ArrayList<>();
                while (it.hasNext()) ops.add(pd.getJSONObject(it.next()));
                Collections.sort(ops, (x, y) -> Long.compare(x.optLong("at"), y.optLong("at")));
                for (JSONObject o : ops) if ("add".equals(o.optString("t")) && list.equals(o.optString("k")) && !hasId(a, o.optString("id")))
                    items.add(new JSONObject().put("id", o.optString("id")).put("x", o.optString("x")).put("on", false).put("pend", true));
                for (JSONObject x : items) {
                    Row r = new Row(); r.type = list; r.id = x.optString("id"); r.title = x.optString("x");
                    r.on = (list.equals("mb") || sameDay) && x.optBoolean("on");
                    for (JSONObject o : ops) if (tog.equals(o.optString("t")) && r.id.equals(o.optString("id")) && t0.equals(o.optString("d"))) r.on = o.optBoolean("on");
                    r.meta = x.optBoolean("pend") ? "⏳ Syncing" : (r.on ? "Done" : "");
                    r.metaColor = r.on ? 0xFF9CD38A : 0xFFC9CDB8;
                    out.add(r);
                }
            }
        } catch (Exception ignored) { }
        return out;
    }

    static Row tagSort(Row r, String pri, String d, String tm) { r.sk = pri + "|" + (d.isEmpty() ? "9999" : d) + "|" + (tm.isEmpty() ? "9999" : tm); return r; }
    static int cmp(Row a, Row b) { return a.sk.compareTo(b.sk); }

    static boolean hasId(JSONArray a, String id) {
        for (int i = 0; a != null && i < a.length(); i++) if (id.equals(a.optJSONObject(i).optString("id"))) return true;
        return false;
    }

    static String fmtD(String ymd) {
        try { return new SimpleDateFormat("dd MMM", Locale.US).format(new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(ymd)); }
        catch (Exception e) { return ymd; }
    }

    static String counts(Context c, String list) {
        List<Row> r = rows(c, list);
        if (list.equals("today") || list.equals("overdue") || list.equals("open")) {
            int od = rows(c, "overdue").size(), dt = rows(c, "today").size();
            return list.equals("open") ? r.size() + " Open  ·  " + od + " Overdue" : dt + " Due Today  ·  " + od + " Overdue";
        }
        int on = 0; for (Row x : r) if (x.on) on++;
        return on + " / " + r.size() + " Done";
    }
}
