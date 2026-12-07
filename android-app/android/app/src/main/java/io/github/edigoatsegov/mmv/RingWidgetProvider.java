package io.github.edigoatsegov.mmv;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.widget.RemoteViews;

/** Widget de la pantalla de inicio: los dos aros del anillo (ejercicio afuera, comida adentro) y el porcentaje. */
public class RingWidgetProvider extends AppWidgetProvider {
  static final String PREFS = "ring_widget";
  static final int BG = Color.parseColor("#0f151b"), LINE = Color.parseColor("#243140"),
    ACC = Color.parseColor("#7fa7cc"), POS = Color.parseColor("#86b89b"),
    NEG = Color.parseColor("#d08a8a"), INK = Color.parseColor("#e3e9ef"), MUTE = Color.parseColor("#8796a5");

  @Override
  public void onUpdate(Context ctx, AppWidgetManager mgr, int[] ids) {
    for (int id : ids) mgr.updateAppWidget(id, build(ctx));
  }

  static void updateAll(Context ctx) {
    AppWidgetManager mgr = AppWidgetManager.getInstance(ctx);
    int[] ids = mgr.getAppWidgetIds(new ComponentName(ctx, RingWidgetProvider.class));
    for (int id : ids) mgr.updateAppWidget(id, build(ctx));
  }

  static RemoteViews build(Context ctx) {
    SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    boolean has = p.contains("ts");
    float fuerza = p.getFloat("fuerza", 0f), nut = p.getFloat("nut", 0f), fit = p.getFloat("fit", 0f);
    String phase = has ? p.getString("phase", "") : "Abrí la app para cargar";
    String label = p.getString("label", "");

    RemoteViews v = new RemoteViews(ctx.getPackageName(), R.layout.ring_widget);
    v.setImageViewBitmap(R.id.ring, draw(fuerza, nut, fit, has));
    v.setTextViewText(R.id.phase, phase);
    v.setTextViewText(R.id.label, label);
    Intent open = new Intent(ctx, MainActivity.class);
    open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
    v.setOnClickPendingIntent(R.id.root, PendingIntent.getActivity(ctx, 0, open,
      PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
    return v;
  }

  static Bitmap draw(float fuerza, float nut, float fit, boolean has) {
    int s = 300;
    Bitmap b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
    Canvas c = new Canvas(b);
    Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
    st.setStyle(Paint.Style.STROKE);
    st.setStrokeCap(Paint.Cap.ROUND);
    st.setStrokeWidth(22);
    RectF outer = new RectF(20, 20, s - 20, s - 20), inner = new RectF(56, 56, s - 56, s - 56);
    st.setColor(LINE);
    c.drawArc(outer, 0, 360, false, st);
    c.drawArc(inner, 0, 360, false, st);
    if (has) {
      arc(c, st, outer, fuerza, ACC);
      arc(c, st, inner, nut, POS);
    }
    Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
    t.setTextAlign(Paint.Align.CENTER);
    t.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
    t.setTextSize(64);
    int pct = Math.round(fit * 100);
    t.setColor(pct < 0 ? NEG : INK);
    String txt = has ? (pct < 0 ? "−" + (-pct) : String.valueOf(pct)) + "%" : "–";
    c.drawText(txt, s / 2f, s / 2f + 22, t);
    return b;
  }

  static void arc(Canvas c, Paint st, RectF r, float v, int color) {
    float a = Math.max(-1f, Math.min(1f, v));
    if (Math.abs(a) < 0.005f) return;
    st.setColor(a < 0 ? NEG : color);
    c.drawArc(r, -90, 360 * Math.abs(a), false, st);
  }
}
