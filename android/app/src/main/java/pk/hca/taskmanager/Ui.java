package pk.hca.taskmanager;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Small helpers for the olive & gold pop-ups (built in code, no XML). */
final class Ui {
    static final int OLIVE = 0xFF26301B, OLIVE2 = 0xFF36452A, GOLD = 0xFFE8C85A, CREAM = 0xFFF5F1E3, MUTED = 0xFFC9CDB8;

    static int dp(Activity a, float v) { return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, a.getResources().getDisplayMetrics()); }

    static GradientDrawable bg(int color, float radiusDp, int stroke, Activity a) {
        GradientDrawable g = new GradientDrawable(); g.setColor(color); g.setCornerRadius(dp(a, radiusDp));
        if (stroke != 0) g.setStroke(dp(a, 1.5f), stroke);
        return g;
    }

    static LinearLayout panel(Activity a) {
        LinearLayout p = new LinearLayout(a); p.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(a, 18); p.setPadding(pad, pad, pad, pad);
        p.setBackground(bg(OLIVE, 22, 0xFFB8963A, a));
        return p;
    }

    static TextView title(Activity a, String s) {
        TextView t = new TextView(a); t.setText(s); t.setTextColor(GOLD); t.setTextSize(21); t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0, 0, 0, dp(a, 12)); return t;
    }

    static TextView label(Activity a, String s) {
        TextView t = new TextView(a); t.setText(s); t.setTextColor(MUTED); t.setTextSize(13); t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(dp(a, 2), dp(a, 12), 0, dp(a, 6)); return t;
    }

    /** big full-width menu button with an icon */
    static Button big(Activity a, String icon, String text, View.OnClickListener l) {
        Button b = new Button(a); b.setAllCaps(false); b.setText(icon + "   " + text); b.setTextSize(18); b.setTextColor(CREAM);
        b.setTypeface(Typeface.DEFAULT_BOLD); b.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        b.setPadding(dp(a, 18), 0, dp(a, 12), 0); b.setBackground(bg(OLIVE2, 16, 0x66E8C85A, a));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(a, 62)); lp.bottomMargin = dp(a, 10);
        b.setLayoutParams(lp); b.setOnClickListener(l); b.setStateListAnimator(null); return b;
    }

    static Button gold(Activity a, String text, View.OnClickListener l) {
        Button b = new Button(a); b.setAllCaps(false); b.setText(text); b.setTextSize(18); b.setTextColor(0xFF1E2612); b.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xFFF3D774, 0xFFC9A43A}); g.setCornerRadius(dp(a, 16));
        b.setBackground(g); b.setStateListAnimator(null);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(a, 56)); lp.topMargin = dp(a, 18);
        b.setLayoutParams(lp); b.setOnClickListener(l); return b;
    }

    /** chip that can be selected */
    static TextView chip(Activity a, String text) {
        TextView t = new TextView(a); t.setText(text); t.setTextSize(15); t.setTypeface(Typeface.DEFAULT_BOLD); t.setGravity(Gravity.CENTER);
        t.setPadding(dp(a, 14), dp(a, 9), dp(a, 14), dp(a, 9));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = dp(a, 8); lp.bottomMargin = dp(a, 8); t.setLayoutParams(lp); sel(a, t, false); return t;
    }

    static void sel(Activity a, TextView t, boolean on) {
        t.setBackground(bg(on ? GOLD : OLIVE2, 14, on ? 0 : 0x66E8C85A, a));
        t.setTextColor(on ? 0xFF1E2612 : CREAM);
    }

    static void window(Activity a) {
        a.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        a.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }
}
