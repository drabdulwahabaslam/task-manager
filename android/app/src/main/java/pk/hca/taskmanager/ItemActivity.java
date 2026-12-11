package pk.hca.taskmanager;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

import org.json.JSONObject;

/** Invisible: handles a tap on a widget row (tick box or text). */
public class ItemActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Intent i = getIntent();
        String act = i.getStringExtra("act"), type = i.getStringExtra("type"), id = i.getStringExtra("id");
        if (act != null && type != null && id != null) {
            if (act.equals("tick")) {
                try {
                    boolean on = i.getBooleanExtra("on", true);
                    JSONObject op = new JSONObject().put("id", id);
                    if (type.equals("task")) op.put("t", "done");
                    else op.put("t", type.equals("mb") ? "mbt" : type).put("on", on);
                    Data.addOp(this, op);
                    TodayWidget.changed(this);
                    if (type.equals("task")) Toast.makeText(this, "✔ Done", Toast.LENGTH_SHORT).show();
                } catch (Exception ignored) { }
            } else {
                String q = type.equals("task") ? "task=" + Uri.encode(id) : type.equals("mb") ? "go=mb" : type.equals("cl") ? "go=checklist" : "go=habits";
                startActivity(new Intent(this, Launcher.class).setAction(Intent.ACTION_VIEW).setData(Uri.parse(Data.url(q))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            }
        }
        finish();
        overridePendingTransition(0, 0);
    }
}
