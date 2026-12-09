package cl.santotomas.restaurantevolcan.ui;

import android.app.Application;
import com.google.firebase.*;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.FirebaseDatabase;
import org.robolectric.RuntimeEnvironment;

/** Replaces only the test JVM's Firebase instance; no requests to the group project. */
final class FirebaseTestFixture implements AutoCloseable {
  final FirebaseApp app;
  final FirebaseDatabase database;
  final FirebaseAuth auth;
  private final Application application = RuntimeEnvironment.getApplication();

  FirebaseTestFixture(int databasePort) {
    for (FirebaseApp old : FirebaseApp.getApps(application)) old.delete();
    String url = "https://demo-volcan-default-rtdb.firebaseio.com";
    FirebaseOptions options =
        new FirebaseOptions.Builder()
            .setProjectId("demo-volcan")
            .setApplicationId("1:1234567890:android:abcdef1234567890")
            .setApiKey("AIza" + java.util.UUID.randomUUID().toString().replace("-", "") + "xxx")
            .setDatabaseUrl(url)
            .build();
    app = FirebaseApp.initializeApp(application, options);
    database = FirebaseDatabase.getInstance(app);
    database.useEmulator("127.0.0.1", databasePort);
    auth = FirebaseAuth.getInstance(app);
    auth.useEmulator("127.0.0.1", 9099);
    application.getSharedPreferences("cloud", 0).edit().putString("url", url).commit();
  }

  @Override
  public void close() {
    database.goOffline();
    app.delete();
    application.getSharedPreferences("cloud", 0).edit().clear().commit();
  }
}
