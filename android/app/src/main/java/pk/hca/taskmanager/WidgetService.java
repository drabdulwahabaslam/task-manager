package pk.hca.taskmanager;

import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

public class WidgetService extends RemoteViewsService {
    @Override public RemoteViewsFactory onGetViewFactory(Intent i) {
        return new F(getApplicationContext(), i.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 0));
    }

    static final class F implements RemoteViewsFactory {
        final Context c; final int wid; List<Data.Row> rows = new ArrayList<>();
        F(Context c, int wid) { this.c = c; this.wid = wid; }
        public void onCreate() { }
        public void onDataSetChanged() { rows = Data.linked(c) ? Data.rows(c, Data.listOf(c, wid)) : new ArrayList<>(); }
        public void onDestroy() { }
        public int getCount() { return rows.size(); }
        public RemoteViews getLoadingView() { return null; }
        public int getViewTypeCount() { return 2; }
        public long getItemId(int pos) { return pos; }
        public boolean hasStableIds() { return false; }

        public RemoteViews getViewAt(int pos) {
            if (pos >= rows.size()) return new RemoteViews(c.getPackageName(), R.layout.widget_row);
            Data.Row r = rows.get(pos);
            if ("sub".equals(r.type)) {
                RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_sub);
                v.setTextViewText(R.id.st, r.title);
                v.setTextColor(R.id.st, r.on ? 0xFF9AA28A : 0xFFE9E5D6);
                v.setInt(R.id.schk, "setBackgroundResource", r.on ? R.drawable.chk_sm_on : R.drawable.chk_sm_off);
                v.setTextViewText(R.id.schk, r.on ? "✓" : "");
                v.setOnClickFillInIntent(R.id.subRoot, new Intent().putExtra("act", "sub").putExtra("type", "sub").putExtra("id", r.parent).putExtra("sid", r.id).putExtra("on", !r.on));
                return v;
            }
            RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_row);
            boolean task = "task".equals(r.type);
            v.setTextViewText(R.id.rt, r.title);
            v.setTextColor(R.id.rt, r.on ? 0xFF9AA28A : 0xFFFBF7EA);
            v.setInt(R.id.chk, "setBackgroundResource", r.on ? R.drawable.chk_on : R.drawable.chk_off);
            v.setTextViewText(R.id.chk, r.on ? "✓" : "");
            v.setOnClickFillInIntent(R.id.chkHit, new Intent().putExtra("act", "tick").putExtra("type", r.type).putExtra("id", r.id).putExtra("on", !r.on));
            v.setOnClickFillInIntent(R.id.body, new Intent().putExtra("act", "open").putExtra("type", r.type).putExtra("id", r.id));
            int pc = r.pri.equals("P1") ? 0xFFFFAB91 : r.pri.equals("P2") ? 0xFFFFD27A : r.pri.equals("P3") ? 0xFF9FC9F0 : 0xFFC9CDB8;
            v.setInt(R.id.strip, "setBackgroundColor", task ? pc : 0x66E8C85A);
            if (task) {
                v.setViewVisibility(R.id.mrow, View.VISIBLE);
                v.setTextViewText(R.id.pb, r.pri);
                v.setInt(R.id.pb, "setBackgroundResource", r.pri.equals("P1") ? R.drawable.pb_p1 : r.pri.equals("P2") ? R.drawable.pb_p2 : r.pri.equals("P3") ? R.drawable.pb_p3 : R.drawable.pb_p4);
                v.setTextViewText(R.id.rm, r.when + (r.pend ? "  · Syncing" : ""));
                v.setTextColor(R.id.rm, r.overdue ? 0xFFFF8A80 : 0xFFD5D9C4);
                boolean hasBy = r.by != null && !r.by.isEmpty();
                boolean sameLine = hasBy && (r.when.length() + r.by.length() + (r.subTotal > 0 ? 7 : 0)) <= 22;
                v.setViewVisibility(R.id.by1, sameLine ? View.VISIBLE : View.GONE);
                v.setViewVisibility(R.id.by2, hasBy && !sameLine ? View.VISIBLE : View.GONE);
                if (hasBy) { v.setTextViewText(R.id.by1, r.by); v.setTextViewText(R.id.by2, r.by); }
                v.setViewVisibility(R.id.rx, View.GONE);
                v.setViewVisibility(R.id.star, View.VISIBLE);
                v.setTextViewText(R.id.star, r.star ? "★" : "☆");
                v.setOnClickFillInIntent(R.id.star, new Intent().putExtra("act", "star").putExtra("type", "task").putExtra("id", r.id).putExtra("on", !r.star));
                if (r.subTotal > 0) {
                    v.setViewVisibility(R.id.sbb, View.VISIBLE);
                    v.setTextViewText(R.id.sbb, "☑ " + r.subDone + "/" + r.subTotal + (r.expanded ? " ▴" : " ▾"));
                    v.setOnClickFillInIntent(R.id.sbb, new Intent().putExtra("act", "exp").putExtra("type", "task").putExtra("id", r.id));
                } else v.setViewVisibility(R.id.sbb, View.GONE);
            } else {
                v.setViewVisibility(R.id.mrow, View.GONE);
                v.setViewVisibility(R.id.by1, View.GONE);
                v.setViewVisibility(R.id.by2, View.GONE);
                v.setViewVisibility(R.id.star, View.GONE);
                v.setViewVisibility(R.id.sbb, View.GONE);
                v.setViewVisibility(R.id.rx, r.meta == null || r.meta.isEmpty() ? View.GONE : View.VISIBLE);
                v.setTextViewText(R.id.rx, r.meta == null ? "" : r.meta);
                v.setTextColor(R.id.rx, r.metaColor);
            }
            return v;
        }
    }
}
