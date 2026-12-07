package io.github.edigoatsegov.mmv;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import org.json.JSONArray;
import org.json.JSONObject;

/** Recordatorios: la app web arma la lista (qué y a qué hora) cada vez que se abre; acá se programan y se muestran. */
public class Reminders extends BroadcastReceiver {
  static final String PREFS = "reminders", CH = "recordatorios";
  static final String SHOW = "io.github.edigoatsegov.mmv.SHOW", SNOOZE = "io.github.edigoatsegov.mmv.SNOOZE";

  /** Reemplaza todos los recordatorios por los nuevos. items: [{id,at,title,body,ring,logo}] */
  static void setAll(Context ctx, JSONArray items) {
    SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    try {
      JSONArray old = new JSONArray(p.getString("items", "[]"));
      for (int i = 0; i < old.length(); i++) cancel(ctx, old.getJSONObject(i).getInt("id"));
    } catch (Exception ignored) {}
    p.edit().putString("items", items.toString()).apply();
    scheduleAll(ctx);
  }

  static void scheduleAll(Context ctx) {
    try {
      JSONArray a = new JSONArray(ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("items", "[]"));
      long now = System.currentTimeMillis();
      for (int i = 0; i < a.length(); i++) {
        JSONObject o = a.getJSONObject(i);
        if (o.getLong("at") > now) schedule(ctx, o, o.getLong("at"));
      }
    } catch (Exception ignored) {}
  }

  static PendingIntent pi(Context ctx, int id, JSONObject o, String action) {
    Intent it = new Intent(ctx, Reminders.class).setAction(action);
    if (o != null) it.putExtra("o", o.toString());
    return PendingIntent.getBroadcast(ctx, id * 2 + (SNOOZE.equals(action) ? 1 : 0), it,
      PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
  }

  static void schedule(Context ctx, JSONObject o, long at) throws Exception {
    AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
    PendingIntent p = pi(ctx, o.getInt("id"), o, SHOW);
    if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p);
    else am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p);
  }

  static void cancel(Context ctx, int id) {
    AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
    am.cancel(pi(ctx, id, null, SHOW));
  }

  @Override
  public void onReceive(Context ctx, Intent it) {
    String act = it.getAction();
    try {
      if (Intent.ACTION_BOOT_COMPLETED.equals(act) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(act)) { scheduleAll(ctx); return; }
      JSONObject o = new JSONObject(it.getStringExtra("o"));
      if (SNOOZE.equals(act)) {
        ((NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE)).cancel(o.getInt("id"));
        schedule(ctx, o, System.currentTimeMillis() + 3600_000L);
        return;
      }
      show(ctx, o);
    } catch (Exception ignored) {}
  }

  static void show(Context ctx, JSONObject o) throws Exception {
    NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
    if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(CH) == null) {
      NotificationChannel c = new NotificationChannel(CH, "Recordatorios", NotificationManager.IMPORTANCE_DEFAULT);
      c.setDescription("Plan del día, gym y metas de la semana");
      nm.createNotificationChannel(c);
    }
    int id = o.getInt("id");
    Intent open = new Intent(ctx, MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
    String body = o.optString("body", "");
    NotificationCompat.Builder b = new NotificationCompat.Builder(ctx, CH)
      .setSmallIcon(R.drawable.ic_stat_mv)
      .setColor(Color.parseColor("#7fa7cc"))
      .setContentTitle(o.optString("title", "Mi mejor versión"))
      .setContentText(body)
      .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
      .setAutoCancel(true)
      .setContentIntent(PendingIntent.getActivity(ctx, id, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE))
      .addAction(0, "Recordame en 1 h", pi(ctx, id, o, SNOOZE));
    if (o.optBoolean("ring")) {
      SharedPreferences p = ctx.getSharedPreferences(RingWidgetProvider.PREFS, Context.MODE_PRIVATE);
      if (p.contains("ts")) b.setLargeIcon(RingWidgetProvider.draw(p.getFloat("fuerza", 0), p.getFloat("nut", 0), p.getFloat("fit", 0), true));
    } else if (o.optBoolean("logo")) {
      Bitmap l = BitmapFactory.decodeResource(ctx.getResources(), R.mipmap.ic_launcher);
      if (l != null) b.setLargeIcon(l);
    }
    if (Build.VERSION.SDK_INT >= 33 && ctx.checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED) return;
    nm.notify(id, b.build());
  }
}
