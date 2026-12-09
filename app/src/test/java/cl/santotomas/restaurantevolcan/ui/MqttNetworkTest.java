package cl.santotomas.restaurantevolcan.ui;

import static org.junit.Assert.*;

import android.os.Looper;
import android.widget.EditText;
import androidx.lifecycle.ViewModelProvider;
import cl.santotomas.restaurantevolcan.R;
import cl.santotomas.restaurantevolcan.ui.mqtt.*;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.function.BooleanSupplier;
import org.eclipse.paho.client.mqttv3.*;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.*;

/** Opt-in integration with an actual local TLS broker and a separate MQTT client. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-port-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class MqttNetworkTest {
  @Test
  public void twoWayMessagingRotationAndDisconnectWithTlsBroker() throws Exception {
    Assume.assumeTrue(
        "Enable only with a running local TLS test broker",
        Boolean.getBoolean("volcan.networkTests"));
    String channel = "volcan/test/" + UUID.randomUUID();
    CountDownLatch externalReceived = new CountDownLatch(1);
    MqttAsyncClient external =
        new MqttAsyncClient(
            "ssl://localhost:8888",
            "external-" + UUID.randomUUID().toString().substring(0, 8),
            new MemoryPersistence());
    external.setCallback(
        new MqttCallback() {
          public void connectionLost(Throwable e) {}

          public void deliveryComplete(IMqttDeliveryToken t) {}

          public void messageArrived(String t, MqttMessage m) {
            if (new String(m.getPayload(), StandardCharsets.UTF_8).equals("Salida desde Android"))
              externalReceived.countDown();
          }
        });
    MqttConnectOptions options = new MqttConnectOptions();
    options.setHttpsHostnameVerificationEnabled(true);
    options.setConnectionTimeout(8);
    external.connect(options).waitForCompletion(10000);
    external.subscribe(channel, 1).waitForCompletion(10000);
    try (ActivityController<MqttActivity> c =
        Robolectric.buildActivity(MqttActivity.class).setup().visible()) {
      MqttActivity a = c.get();
      ((EditText) a.findViewById(R.id.mqttBroker)).setText("ssl://localhost:8888");
      ((EditText) a.findViewById(R.id.mqttTopic)).setText(channel);
      a.findViewById(R.id.mqttConnect).performClick();
      MqttViewModel model = new ViewModelProvider(a).get(MqttViewModel.class);
      await(() -> model.online, 15000);
      ((EditText) a.findViewById(R.id.mqttMessage)).setText("Salida desde Android");
      a.findViewById(R.id.mqttSend).performClick();
      await(() -> model.sentGeneration == 1, 10000);
      assertTrue(externalReceived.await(5, TimeUnit.SECONDS));
      external
          .publish(channel, "Entrada desde otro cliente".getBytes(StandardCharsets.UTF_8), 1, false)
          .waitForCompletion(10000);
      await(
          () ->
              model.events.stream()
                  .anyMatch(
                      e ->
                          e.kind.equals("RECIBIDO") && e.text.equals("Entrada desde otro cliente")),
          10000);
      c.recreate();
      MqttViewModel retained = new ViewModelProvider(c.get()).get(MqttViewModel.class);
      assertSame(model, retained);
      assertTrue(retained.online);
      ConnectedScreensTest.screenshot(c.get(), "mqtt-intercambio-tls-local");
      c.get().findViewById(R.id.mqttDisconnect).performClick();
      assertFalse(model.online);
    } finally {
      if (external.isConnected()) external.disconnect().waitForCompletion(3000);
      external.close();
    }
  }

  private static void await(BooleanSupplier condition, long timeout) throws Exception {
    long until = System.currentTimeMillis() + timeout;
    while (!condition.getAsBoolean() && System.currentTimeMillis() < until) {
      org.robolectric.Shadows.shadowOf(Looper.getMainLooper()).idle();
      Thread.sleep(25);
    }
    org.robolectric.Shadows.shadowOf(Looper.getMainLooper()).idle();
    assertTrue("Network condition timed out", condition.getAsBoolean());
  }
}
