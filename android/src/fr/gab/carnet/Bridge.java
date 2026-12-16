package fr.gab.carnet;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.widget.Toast;

/** Ponts limités exposés à la page : minuteur de repos et suivi des calories du jour. */
public class Bridge {
    final Activity act;
    Bridge(Activity a) { act = a; }

    @JavascriptInterface public int version() { return 1; }

    @JavascriptInterface public void scheduleRest(int sec) {
        if (sec < 1 || sec > 1800) return;
        Notif.scheduleRest(act, sec);
        if (!Notif.exactOk(act) && Build.VERSION.SDK_INT >= 31 && !Notif.prefs(act).getBoolean("askedExact", false)) {
            Notif.prefs(act).edit().putBoolean("askedExact", true).apply();
            act.runOnUiThread(() -> {
                Toast.makeText(act, "Autorise « Alarmes et rappels » pour un minuteur précis écran éteint", Toast.LENGTH_LONG).show();
                try { act.startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + act.getPackageName()))); } catch (Exception e) { }
            });
        }
    }

    @JavascriptInterface public void cancelRest() { Notif.cancelRest(act); }

    @JavascriptInterface public void setDayKcal(String day, int kcal, int goal) {
        if (day == null || !day.matches("\\d{4}-\\d{2}-\\d{2}")) return;
        Notif.prefs(act).edit().putString("day", day).putInt("kcal", Math.max(0, Math.min(kcal, 20000))).putInt("goal", Math.max(0, Math.min(goal, 20000))).apply();
    }
}
