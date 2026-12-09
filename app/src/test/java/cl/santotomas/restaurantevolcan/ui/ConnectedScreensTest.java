package cl.santotomas.restaurantevolcan.ui;

import static org.junit.Assert.*;

import android.app.Activity;
import android.graphics.*;
import android.widget.*;
import cl.santotomas.restaurantevolcan.R;
import cl.santotomas.restaurantevolcan.ui.cloud.CloudActivity;
import cl.santotomas.restaurantevolcan.ui.dashboard.DashboardActivity;
import cl.santotomas.restaurantevolcan.ui.mqtt.MqttActivity;
import java.io.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-port-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ConnectedScreensTest {
  @Test
  public void cloudDraftSurvivesRotationAndCannotSaveWithoutConnection() throws Exception {
    try (FirebaseTestFixture fixture = new FirebaseTestFixture(9001);
        ActivityController<CloudActivity> c =
            Robolectric.buildActivity(CloudActivity.class).setup().visible()) {
      CloudActivity a = c.get();
      assertEquals(
          "https://demo-volcan-default-rtdb.firebaseio.com",
          new androidx.lifecycle.ViewModelProvider(a)
              .get(cl.santotomas.restaurantevolcan.ui.cloud.CloudViewModel.class)
              .url);
      assertFalse(a.findViewById(R.id.cloudSave).isEnabled());
      assertFalse(a.findViewById(R.id.cloudLoad).isEnabled());
      ((EditText) a.findViewById(R.id.requestProduct)).setText("Producto de prueba");
      ((EditText) a.findViewById(R.id.cloudPassword)).setText("not-persisted");
      screenshot(a, "firebase-formulario");
      c.recreate();
      assertEquals(
          "Producto de prueba",
          ((EditText) c.get().findViewById(R.id.requestProduct)).getText().toString());
      assertEquals("", ((EditText) c.get().findViewById(R.id.cloudPassword)).getText().toString());
    }
  }

  @Test
  public void mqttFormRetainsDraftAndRejectsInvalidConnection() throws Exception {
    try (ActivityController<MqttActivity> c =
        Robolectric.buildActivity(MqttActivity.class).setup().visible()) {
      MqttActivity a = c.get();
      assertFalse(a.findViewById(R.id.mqttSend).isEnabled());
      ((EditText) a.findViewById(R.id.mqttMessage)).setText("Reposición de prueba");
      ((EditText) a.findViewById(R.id.mqttBroker)).setText("invalid broker");
      a.findViewById(R.id.mqttConnect).performClick();
      assertTrue(
          ((TextView) a.findViewById(R.id.mqttStatus)).getText().toString().contains("broker TLS"));
      c.recreate();
      assertEquals(
          "Reposición de prueba",
          ((EditText) c.get().findViewById(R.id.mqttMessage)).getText().toString());
      ((EditText) c.get().findViewById(R.id.mqttBroker)).setText("ssl://test.mosquitto.org:8886");
      screenshot(c.get(), "mqtt-formulario");
    }
  }

  @Test
  public void dashboardIncludesBothIndividualModules() {
    try (ActivityController<DashboardActivity> c =
        Robolectric.buildActivity(DashboardActivity.class).setup().visible()) {
      assertTrue(contains(c.get().getWindow().getDecorView(), "Inventario compartido"));
      assertTrue(contains(c.get().getWindow().getDecorView(), "Mensajería MQTT"));
    }
  }

  private boolean contains(android.view.View v, String text) {
    if (v instanceof TextView && ((TextView) v).getText().toString().equals(text)) return true;
    if (v instanceof android.view.ViewGroup) {
      android.view.ViewGroup g = (android.view.ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) if (contains(g.getChildAt(i), text)) return true;
    }
    return false;
  }

  static void screenshot(Activity a, String name) throws Exception {
    android.view.View view = a.getWindow().getDecorView();
    view.measure(
        android.view.View.MeasureSpec.makeMeasureSpec(822, 1073741824),
        android.view.View.MeasureSpec.makeMeasureSpec(1782, 1073741824));
    view.layout(0, 0, 822, 1782);
    Bitmap b = Bitmap.createBitmap(822, 1782, Bitmap.Config.ARGB_8888);
    view.draw(new Canvas(b));
    File dir = new File("build/u3-previews");
    dir.mkdirs();
    try (FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"))) {
      b.compress(Bitmap.CompressFormat.PNG, 100, out);
    }
  }
}
