package io.github.edigoatsegov.mmv;

import android.os.Bundle;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
  @Override
  public void onCreate(Bundle savedInstanceState) {
    registerPlugin(RingWidgetPlugin.class);
    super.onCreate(savedInstanceState);
  }
}
