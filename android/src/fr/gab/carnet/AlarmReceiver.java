package fr.gab.carnet;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class AlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        String a = i.getAction() == null ? "" : i.getAction();
        Notif.channels(c);
        if (a.equals(Notif.A_REST)) {
            if (!MainActivity.visible) Notif.show(c, 1, Notif.CH_REST, "Repos terminé", "À toi : série suivante.");
        } else if (a.equals(Notif.A_MEAL)) {
            Notif.mealCheck(c);
            Notif.scheduleMeal(c);
        } else if (a.equals(Intent.ACTION_BOOT_COMPLETED) || a.equals("android.intent.action.MY_PACKAGE_REPLACED")) {
            Notif.scheduleMeal(c);
        }
    }
}
