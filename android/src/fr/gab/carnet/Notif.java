package fr.gab.carnet;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.os.Build;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** Notifications locales : fin du repos et rappel repas du soir. */
public class Notif {
    static final String CH_REST = "repos";
    static final String CH_MEAL = "rappels";
    static final String A_REST = "fr.gab.carnet.REST";
    static final String A_MEAL = "fr.gab.carnet.MEAL";
    static final int MEAL_H = 20, MEAL_M = 30;

    static void channels(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        NotificationChannel r = new NotificationChannel(CH_REST, "Fin du repos", NotificationManager.IMPORTANCE_HIGH);
        r.setDescription("Sonne et vibre à la fin du minuteur de repos");
        r.enableVibration(true);
        r.setVibrationPattern(new long[]{0, 300, 150, 300, 150, 500});
        r.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
            new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).build());
        nm.createNotificationChannel(r);
        NotificationChannel m = new NotificationChannel(CH_MEAL, "Rappel repas", NotificationManager.IMPORTANCE_DEFAULT);
        m.setDescription("Le soir, si tu as peu noté dans la journée");
        nm.createNotificationChannel(m);
    }

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("glift", Context.MODE_PRIVATE); }

    static PendingIntent alarmPi(Context c, String action, int code) {
        Intent i = new Intent(c, AlarmReceiver.class).setAction(action);
        return PendingIntent.getBroadcast(c, code, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    static PendingIntent openApp(Context c) {
        Intent i = new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(c, 0, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    static boolean exactOk(Context c) {
        if (Build.VERSION.SDK_INT < 31) return true;
        return c.getSystemService(AlarmManager.class).canScheduleExactAlarms();
    }

    static void scheduleRest(Context c, int sec) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        long at = System.currentTimeMillis() + sec * 1000L;
        PendingIntent pi = alarmPi(c, A_REST, 1);
        am.cancel(pi);
        if (exactOk(c)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
    }

    static void cancelRest(Context c) {
        ((AlarmManager) c.getSystemService(Context.ALARM_SERVICE)).cancel(alarmPi(c, A_REST, 1));
        ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).cancel(1);
    }

    static void scheduleMeal(Context c) {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, MEAL_H); cal.set(Calendar.MINUTE, MEAL_M); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0);
        if (cal.getTimeInMillis() <= System.currentTimeMillis() + 60000) cal.add(Calendar.DAY_OF_YEAR, 1);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), alarmPi(c, A_MEAL, 2));
    }

    static String today() { return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()); }

    static void show(Context c, int id, String ch, String title, String text) {
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, ch) : new Notification.Builder(c);
        b.setSmallIcon(R.drawable.ic_notif).setContentTitle(title).setContentText(text)
            .setStyle(new Notification.BigTextStyle().bigText(text))
            .setAutoCancel(true).setContentIntent(openApp(c)).setColor(0xFFFF2D95);
        if (Build.VERSION.SDK_INT < 26) {
            b.setPriority(ch.equals(CH_REST) ? Notification.PRIORITY_HIGH : Notification.PRIORITY_DEFAULT);
            if (ch.equals(CH_REST)) b.setDefaults(Notification.DEFAULT_ALL);
        }
        try { ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).notify(id, b.build()); } catch (SecurityException e) { }
    }

    static void mealCheck(Context c) {
        SharedPreferences p = prefs(c);
        String d = p.getString("day", "");
        int kcal = p.getInt("kcal", 0), goal = p.getInt("goal", 0);
        boolean sameDay = today().equals(d);
        if (!sameDay || kcal == 0) {
            show(c, 2, CH_MEAL, "Pense à noter tes repas", "Aucun repas noté aujourd'hui dans G-Lift.");
        } else if (goal > 0 && kcal < goal * 0.6) {
            show(c, 2, CH_MEAL, "Repas à compléter", "Tu as noté " + kcal + " kcal sur " + goal + " aujourd'hui. Pense à ajouter ton dîner.");
        }
    }
}
