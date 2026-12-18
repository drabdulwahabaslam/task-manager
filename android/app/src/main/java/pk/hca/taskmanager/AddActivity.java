package pk.hca.taskmanager;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/** "＋" on the widget: pick entry type, then a short form. Saved entries sync to the app. */
public class AddActivity extends Activity {
    FrameLayout host;
    String by = "Self", pri = "P3", due = "", time = "";
    boolean star = false;
    final List<String> subs = new ArrayList<>();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        host = new FrameLayout(this); int m = Ui.dp(this, 14); host.setPadding(m, m, m, m);
        setContentView(host); Ui.window(this);
        if (!Data.linked(this)) { Toast.makeText(this, "Link The Widget First: App › Settings › Cloud Sync", Toast.LENGTH_LONG).show(); finish(); return; }
        menu();
    }

    void show(View v) {
        host.removeAllViews();
        ScrollView s = new ScrollView(this); s.addView(v); host.addView(s);
    }

    void menu() {
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN);
        LinearLayout p = Ui.panel(this);
        p.addView(Ui.title(this, "Add New Entry"));
        p.addView(Ui.big(this, "📝", "Task", v -> taskForm()));
        p.addView(Ui.big(this, "🎖", "MB Point", v -> textForm("mb", "New MB Point", "Point For Next Morning Brief")));
        p.addView(Ui.big(this, "☑️", "Daily Checklist Item", v -> textForm("cl", "New Checklist Item", "Checklist Item")));
        p.addView(Ui.big(this, "🔥", "Habit", v -> textForm("hb", "New Habit", "Habit Name")));
        show(p);
    }

    EditText input(String hint) {
        EditText e = new EditText(this); e.setHint(hint); e.setTextSize(18); e.setTextColor(Ui.CREAM); e.setHintTextColor(0xFF8E957C);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        int pd = Ui.dp(this, 14); e.setPadding(pd, pd, pd, pd); e.setBackground(Ui.bg(0xFF1B2213, 14, 0x66E8C85A, this));
        e.setMinHeight(Ui.dp(this, 56));
        return e;
    }

    void focus(EditText e) {
        e.requestFocus();
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    }

    TextView back() {
        TextView t = new TextView(this); t.setText("‹  Back"); t.setTextColor(Ui.MUTED); t.setTextSize(15);
        t.setPadding(0, Ui.dp(this, 14), 0, 0); t.setOnClickListener(v -> menu()); return t;
    }

    void textForm(String kind, String title, String hint) {
        LinearLayout p = Ui.panel(this);
        p.addView(Ui.title(this, title));
        EditText e = input(hint); p.addView(e);
        p.addView(Ui.gold(this, "Save", v -> save(kind, e.getText().toString(), null)));
        p.addView(back());
        show(p); focus(e);
    }

    void taskForm() {
        LinearLayout p = Ui.panel(this);
        p.addView(Ui.title(this, "New Task"));
        EditText e = input("What Needs To Be Done?"); p.addView(e);
        subs.clear(); star = false;

        // Sub-Tasks: hidden until the button is pressed
        final LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setVisibility(View.GONE);
        final LinearLayout list = new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL);
        final TextView sbtn = Ui.chip(this, "Sub-Tasks  ▾");
        ((LinearLayout.LayoutParams) sbtn.getLayoutParams()).topMargin = Ui.dp(this, 10);
        final Runnable[] drawSubs = new Runnable[1];
        drawSubs[0] = () -> {
            list.removeAllViews();
            for (int k = 0; k < subs.size(); k++) {
                final int idx = k;
                TextView row = new TextView(this); row.setText("○   " + subs.get(k)); row.setTextColor(Ui.CREAM); row.setTextSize(15);
                int pd = Ui.dp(this, 11); row.setPadding(pd, pd, pd, pd); row.setBackground(Ui.bg(0xFF1B2213, 12, 0x44E8C85A, this));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.bottomMargin = Ui.dp(this, 6); row.setLayoutParams(lp);
                row.setOnLongClickListener(v -> { subs.remove(idx); drawSubs[0].run(); Toast.makeText(this, "Sub-Task Removed", Toast.LENGTH_SHORT).show(); return true; });
                list.addView(row);
            }
            if (!subs.isEmpty()) { TextView h = new TextView(this); h.setText("Hold A Sub-Task To Remove"); h.setTextColor(0xFF8E957C); h.setTextSize(12); h.setPadding(Ui.dp(this, 4), 0, 0, Ui.dp(this, 6)); list.addView(h); }
            boolean open = box.getVisibility() == View.VISIBLE;
            sbtn.setText("Sub-Tasks" + (subs.isEmpty() ? "" : " (" + subs.size() + ")") + (open ? "  ▴" : "  ▾"));
            Ui.sel(this, sbtn, open || !subs.isEmpty());
        };
        final EditText sIn = input("Add Sub-Task"); sIn.setMinHeight(Ui.dp(this, 48)); sIn.setTextSize(16);
        sIn.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        TextView sAdd = Ui.chip(this, "＋ Add"); Ui.sel(this, sAdd, true);
        Runnable addSub = () -> { String t = sIn.getText().toString().trim(); if (t.isEmpty()) return; subs.add(t); sIn.setText(""); drawSubs[0].run(); };
        sAdd.setOnClickListener(v -> addSub.run());
        sIn.setOnEditorActionListener((tv, a, ev) -> { addSub.run(); return true; });
        LinearLayout addRow = new LinearLayout(this); addRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
        sIn.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f)); addRow.addView(sIn);
        ((LinearLayout.LayoutParams) sAdd.getLayoutParams()).leftMargin = Ui.dp(this, 8); addRow.addView(sAdd);
        box.addView(list); box.addView(addRow);
        sbtn.setOnClickListener(v -> { box.setVisibility(box.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE); drawSubs[0].run(); if (box.getVisibility() == View.VISIBLE) sIn.requestFocus(); });
        LinearLayout sRow = new LinearLayout(this); sRow.addView(sbtn); p.addView(sRow); p.addView(box);
        drawSubs[0].run();

        JSONArray tk = Data.feed(this).optJSONArray("tk");
        List<String> names = new ArrayList<>(); List<String> pris = new ArrayList<>();
        for (int i = 0; tk != null && i < tk.length(); i++) { names.add(tk.optJSONObject(i).optString("n")); pris.add(tk.optJSONObject(i).optString("p", "P3")); }
        if (names.isEmpty()) { names.add("Self"); pris.add("P3"); }
        by = names.contains("Self") ? "Self" : names.get(0); pri = pris.get(names.indexOf(by));

        final List<TextView> priChips = new ArrayList<>();
        p.addView(Ui.label(this, "Tasked By"));
        LinearLayout byRow = new LinearLayout(this); final List<TextView> byChips = new ArrayList<>();
        for (int i = 0; i < names.size(); i++) {
            final String n = names.get(i), np = pris.get(i);
            TextView c = Ui.chip(this, n); byChips.add(c); Ui.sel(this, c, n.equals(by));
            c.setOnClickListener(v -> { by = n; pri = np; for (TextView x : byChips) Ui.sel(this, x, x == c); for (TextView x : priChips) Ui.sel(this, x, x.getText().toString().equals(pri)); });
            byRow.addView(c);
        }
        HorizontalScrollView hs = new HorizontalScrollView(this); hs.setHorizontalScrollBarEnabled(false); hs.addView(byRow); p.addView(hs);

        p.addView(Ui.label(this, "Priority"));
        LinearLayout pr = new LinearLayout(this);
        for (String x : new String[]{"P1", "P2", "P3", "P4"}) {
            TextView c = Ui.chip(this, "  " + x + "  "); c.setText(x); priChips.add(c); Ui.sel(this, c, x.equals(pri));
            c.setOnClickListener(v -> { pri = x; for (TextView y : priChips) Ui.sel(this, y, y == c); });
            pr.addView(c);
        }
        p.addView(pr);

        p.addView(Ui.label(this, "Due Date"));
        LinearLayout dr = new LinearLayout(this); final List<TextView> dChips = new ArrayList<>();
        final SimpleDateFormat F = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        due = Data.today();
        String[] dl = {"Today", "Tomorrow", "Pick Date", "No Date"};
        for (String x : dl) {
            TextView c = Ui.chip(this, x); dChips.add(c); Ui.sel(this, c, x.equals("Today"));
            c.setOnClickListener(v -> {
                Calendar cal = Calendar.getInstance();
                if (x.equals("Today")) due = F.format(cal.getTime());
                else if (x.equals("Tomorrow")) { cal.add(Calendar.DATE, 1); due = F.format(cal.getTime()); }
                else if (x.equals("No Date")) due = "";
                else {
                    new DatePickerDialog(this, (dp, y, mo, d) -> {
                        Calendar k = Calendar.getInstance(); k.set(y, mo, d); due = F.format(k.getTime());
                        c.setText("📅 " + Data.fmtD(due));
                    }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
                }
                for (TextView y : dChips) Ui.sel(this, y, y == c);
            });
            dr.addView(c);
        }
        HorizontalScrollView hs2 = new HorizontalScrollView(this); hs2.setHorizontalScrollBarEnabled(false); hs2.addView(dr); p.addView(hs2);

        p.addView(Ui.label(this, "Time (Optional)"));
        TextView tc = Ui.chip(this, "🕒  Add Time");
        tc.setOnClickListener(v -> new TimePickerDialog(this, (tp, h, mi) -> {
            time = String.format(Locale.US, "%02d:%02d", h, mi); tc.setText("🕒  " + time.replace(":", "") + " Hrs"); Ui.sel(this, tc, true);
        }, 9, 0, true).show());
        p.addView(tc);

        TextView stc = Ui.chip(this, "☆  Star This Task");
        ((LinearLayout.LayoutParams) stc.getLayoutParams()).topMargin = Ui.dp(this, 14);
        stc.setOnClickListener(v -> { star = !star; stc.setText(star ? "★  Starred" : "☆  Star This Task"); Ui.sel(this, stc, star); });
        p.addView(stc);

        p.addView(Ui.gold(this, "Save Task", v -> {
            try {
                String pendingSub = sIn.getText().toString().trim(); if (!pendingSub.isEmpty()) subs.add(pendingSub);
                JSONArray sa = new JSONArray(); for (String x : subs) sa.put(x);
                save("task", e.getText().toString(), new JSONObject().put("by", by).put("pri", pri).put("due", due).put("time", time).put("star", star).put("subs", sa));
            }
            catch (Exception ignored) { }
        }));
        p.addView(back());
        show(p); focus(e);
    }

    void save(String kind, String text, JSONObject extra) {
        text = text.trim();
        if (text.isEmpty()) { Toast.makeText(this, "Please Write Something First", Toast.LENGTH_SHORT).show(); return; }
        try {
            JSONObject op = extra == null ? new JSONObject() : extra;
            op.put("t", "add").put("k", kind).put("id", Data.newId()).put("x", text);
            Data.addOp(this, op);
            // show the list it went into on this widget's next draw
            TodayWidget.changed(this);
            Toast.makeText(this, "✔ Saved", Toast.LENGTH_SHORT).show();
        } catch (Exception ignored) { }
        finish();
    }
}
