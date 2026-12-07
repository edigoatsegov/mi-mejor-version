package io.github.edigoatsegov.mmv;

import android.content.Context;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

/** La app web llama RingWidget.update({fuerza,nut,fit,phase}) cada vez que dibuja el anillo. */
@CapacitorPlugin(name = "RingWidget")
public class RingWidgetPlugin extends Plugin {
  /** Reemplaza los recordatorios programados: {items:[{id,at,title,body,ring,logo}]} */
  @PluginMethod
  public void reminders(PluginCall call) {
    try {
      Reminders.setAll(getContext(), call.getArray("items", new com.getcapacitor.JSArray()));
      call.resolve(new JSObject());
    } catch (Exception e) { call.reject(e.getMessage()); }
  }

  @PluginMethod
  public void update(PluginCall call) {
    Context ctx = getContext();
    ctx.getSharedPreferences(RingWidgetProvider.PREFS, Context.MODE_PRIVATE).edit()
      .putFloat("fuerza", call.getFloat("fuerza", 0f))
      .putFloat("nut", call.getFloat("nut", 0f))
      .putFloat("fit", call.getFloat("fit", 0f))
      .putString("phase", call.getString("phase", ""))
      .putString("label", call.getString("label", ""))
      .putLong("ts", System.currentTimeMillis())
      .apply();
    RingWidgetProvider.updateAll(ctx);
    call.resolve(new JSObject());
  }
}
