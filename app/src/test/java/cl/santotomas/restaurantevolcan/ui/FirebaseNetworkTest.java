package cl.santotomas.restaurantevolcan.ui;

import static org.junit.Assert.*;

import android.os.Looper;
import android.widget.EditText;
import androidx.lifecycle.ViewModelProvider;
import cl.santotomas.restaurantevolcan.R;
import cl.santotomas.restaurantevolcan.ui.cloud.*;
import com.google.android.gms.tasks.Task;
import com.google.firebase.*;
import com.google.firebase.auth.*;
import com.google.firebase.database.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.function.BooleanSupplier;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.*;

/** Opt-in: actual Android Firebase SDKs and UI against the local demo emulators only. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-port-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class FirebaseNetworkTest {
  @Test
  public void androidFormWritesReadsRotatesAndSignsOutAgainstEmulators() throws Exception {
    Assume.assumeTrue(Boolean.getBoolean("volcan.firebaseNetworkTests"));
    try (FirebaseTestFixture fixture = new FirebaseTestFixture(9000)) {
      FirebaseAuth auth = fixture.auth;
      Task<AuthResult> registration =
          auth.createUserWithEmailAndPassword(
              "android-test@example.test", "only-local-password-123");
      await(registration::isComplete, 20000);
      assertTrue(String.valueOf(registration.getException()), registration.isSuccessful());
      String uid = registration.getResult().getUser().getUid();
      HttpURLConnection seed =
          (HttpURLConnection)
              new URL(
                      "http://127.0.0.1:9000/volcan/members/"
                          + uid
                          + ".json?ns=demo-volcan-default-rtdb")
                  .openConnection(Proxy.NO_PROXY);
      seed.setRequestMethod("PUT");
      seed.setRequestProperty("Authorization", "Bearer owner");
      seed.setDoOutput(true);
      seed.setConnectTimeout(5000);
      seed.setReadTimeout(5000);
      seed.getOutputStream().write("true".getBytes(StandardCharsets.UTF_8));
      assertEquals(200, seed.getResponseCode());
      seed.disconnect();
      try (ActivityController<CloudActivity> c =
          Robolectric.buildActivity(CloudActivity.class).setup().visible()) {
        CloudActivity a = c.get();
        CloudViewModel model = new ViewModelProvider(a).get(CloudViewModel.class);
        assertEquals("https://demo-volcan-default-rtdb.firebaseio.com", model.url);
        await(model::ready, 15000);
        ((EditText) a.findViewById(R.id.requestProduct)).setText("Producto de prueba Android");
        ((EditText) a.findViewById(R.id.requestQuantity)).setText("4");
        a.findViewById(R.id.cloudSave).performClick();
        await(() -> !model.busy, 15000);
        assertEquals(model.status, 1, model.saveGeneration);
        assertEquals("", ((EditText) a.findViewById(R.id.requestProduct)).getText().toString());
        a.findViewById(R.id.cloudLoad).performClick();
        await(() -> !model.busy, 15000);
        assertTrue(
            model.status,
            model.records.stream()
                .anyMatch(
                    r ->
                        r.product.equals("Producto de prueba Android")
                            && r.quantity == 4
                            && r.createdAt > 0));
        c.recreate();
        assertSame(model, new ViewModelProvider(c.get()).get(CloudViewModel.class));
        assertTrue(model.ready());
        ConnectedScreensTest.screenshot(c.get(), "firebase-emulador-conectado");
        c.get().findViewById(R.id.cloudLogout).performClick();
        assertFalse(model.signedIn());
        assertTrue(model.records.isEmpty());
      }
    }
  }

  private static void await(BooleanSupplier condition, long timeout) throws Exception {
    long until = System.currentTimeMillis() + timeout;
    while (!condition.getAsBoolean() && System.currentTimeMillis() < until) {
      org.robolectric.Shadows.shadowOf(Looper.getMainLooper()).idle();
      Thread.sleep(25);
    }
    org.robolectric.Shadows.shadowOf(Looper.getMainLooper()).idle();
    assertTrue("Firebase condition timed out", condition.getAsBoolean());
  }
}
