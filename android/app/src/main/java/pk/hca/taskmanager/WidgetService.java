package pk.hca.taskmanager;

import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;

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
        public int getViewTypeCount() { return 1; }
        public long getItemId(int pos) { return pos; }
        public boolean hasStableIds() { return false; }

        public RemoteViews getViewAt(int pos) {
            RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_row);
            if (pos >= rows.size()) return v;
            Data.Row r = rows.get(pos);
            v.setTextViewText(R.id.rt, r.title);
            v.setTextColor(R.id.rt, r.on ? 0xFF9AA28A : 0xFFF5F1E3);
            v.setTextViewText(R.id.rm, r.meta == null ? "" : r.meta);
            v.setViewVisibility(R.id.rm, r.meta == null || r.meta.isEmpty() ? android.view.View.GONE : android.view.View.VISIBLE);
            v.setTextColor(R.id.rm, r.metaColor);
            v.setInt(R.id.chk, "setBackgroundResource", r.on ? R.drawable.chk_on : R.drawable.chk_off);
            v.setTextViewText(R.id.chk, r.on ? "✓" : "");
            v.setOnClickFillInIntent(R.id.chkHit, new Intent().putExtra("act", "tick").putExtra("type", r.type).putExtra("id", r.id).putExtra("on", !r.on));
            v.setOnClickFillInIntent(R.id.body, new Intent().putExtra("act", "open").putExtra("type", r.type).putExtra("id", r.id));
            return v;
        }
    }
}
