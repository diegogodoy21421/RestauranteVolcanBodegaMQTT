package cl.santotomas.restaurantevolcan.ui.cloud;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;
import cl.santotomas.restaurantevolcan.R;
import cl.santotomas.restaurantevolcan.connectivity.InputRules;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.*;
import java.util.*;

/** Owns Firebase operations across rotation. Local stock is never changed by a request. */
public class CloudViewModel extends AndroidViewModel {
  public static class Record {
    public final String id, product;
    public final long quantity, createdAt;

    Record(DataSnapshot s) {
      id = s.getKey();
      product = string(s, "nombre");
      Object q = s.child("cantidad").getValue(), t = s.child("timestamp").getValue();
      quantity = q instanceof Number ? ((Number) q).longValue() : 0;
      createdAt = t instanceof Number ? ((Number) t).longValue() : 0;
    }

    private static String string(DataSnapshot s, String key) {
      Object v = s.child(key).getValue();
      return v instanceof String ? (String) v : "";
    }
  }

  public final MutableLiveData<Integer> changed = new MutableLiveData<>(0);
  public final List<Record> records = new ArrayList<>();
  public String status = "Conectando a la base compartida…";
  public String url = "", project = "";
  public boolean busy, connected, configured;
  public int saveGeneration;
  private FirebaseAuth auth;
  private FirebaseApp firebaseApp;
  private FirebaseDatabase database;
  private DatabaseReference connectionRef;
  private ValueEventListener connectionListener;
  private final Handler handler = new Handler(Looper.getMainLooper());
  private boolean cleared;
  private int epoch;
  private int operation;

  public CloudViewModel(@NonNull Application app) {
    super(app);
    FirebaseApp firebase = FirebaseApp.initializeApp(app);
    if (firebase == null) {
      status =
          "Falta google-services.json del proyecto del grupo. La bodega local sigue disponible.";
      return;
    }
    firebaseApp = firebase;
    configured = true;
    project = firebase.getOptions().getProjectId();
    auth = FirebaseAuth.getInstance(firebase);
    url = app.getSharedPreferences("cloud", 0).getString("url", "");
    if (url.isEmpty() && firebase.getOptions().getDatabaseUrl() != null)
      url = firebase.getOptions().getDatabaseUrl();
    if (url.isEmpty()) url = app.getString(R.string.volcan_database_url);
    if (!url.isEmpty()) {
      try {
        setupDatabase(url);
      } catch (IllegalArgumentException e) {
        status = e.getMessage();
      }
    }
  }

  public String session() {
    return auth != null && auth.getCurrentUser() != null
        ? "Proyecto: " + project + "\nSesión: " + auth.getCurrentUser().getEmail()
        : configured
            ? "Proyecto: " + project + "\nAcceso según las reglas del grupo"
            : "Sin configuración de Firebase";
  }

  public boolean signedIn() {
    return auth != null && auth.getCurrentUser() != null;
  }

  public boolean ready() {
    return database != null && connected && !busy;
  }

  private void notifyUi() {
    if (!cleared) changed.setValue(changed.getValue() + 1);
  }

  private void detach() {
    if (connectionRef != null && connectionListener != null)
      connectionRef.removeEventListener(connectionListener);
    connected = false;
    connectionRef = null;
    connectionListener = null;
  }

  private void setupDatabase(String input) {
    String valid = InputRules.databaseUrl(input);
    detach();
    url = valid;
    database = FirebaseDatabase.getInstance(firebaseApp, valid);
    // Keep default in-memory caching. No unlimited offline write queue is enabled.
    connectionRef = database.getReference(".info/connected");
    connectionListener =
        new ValueEventListener() {
          @Override
          public void onDataChange(@NonNull DataSnapshot s) {
            connected = Boolean.TRUE.equals(s.getValue(Boolean.class));
            if (!busy)
              status =
                  connected
                      ? "Conectado a Realtime Database. Puedes solicitar guardar o consultar; la"
                          + " base verificará los permisos."
                      : "Sin conexión con Firebase. Revisa Internet y la URL de la base.";
            notifyUi();
          }

          @Override
          public void onCancelled(@NonNull DatabaseError e) {
            status = error(e.toException());
            notifyUi();
          }
        };
    connectionRef.addValueEventListener(connectionListener);
    getApplication().getSharedPreferences("cloud", 0).edit().putString("url", valid).apply();
  }

  public void connect(String inputUrl) {
    if (!configured || busy) return;
    try {
      setupDatabase(inputUrl);
      status = "Conectando con la base del grupo…";
    } catch (IllegalArgumentException e) {
      status = e.getMessage();
    }
    notifyUi();
  }

  public void login(String inputUrl, String email, String password) {
    if (busy) return;
    if (!configured) {
      notifyUi();
      return;
    }
    try {
      InputRules.databaseUrl(inputUrl);
      InputRules.required(email, 150, "Correo");
      InputRules.required(password, 128, "Contraseña");
    } catch (IllegalArgumentException e) {
      status = e.getMessage();
      notifyUi();
      return;
    }
    busy = true;
    status = "Autenticando…";
    notifyUi();
    int current = ++epoch;
    auth.signInWithEmailAndPassword(email.trim(), password)
        .addOnCompleteListener(
            task -> {
              if (cleared || epoch != current) return;
              busy = false;
              if (task.isSuccessful()) {
                status = "Sesión iniciada. Conectando con la base…";
                setupDatabase(inputUrl);
              } else status = error(task.getException());
              notifyUi();
            });
  }

  public void logout() {
    if (busy || auth == null) return;
    epoch++;
    detach();
    database = null;
    auth.signOut();
    records.clear();
    setupDatabase(url);
    status = "Sesión cerrada. Se usará el acceso configurado por el grupo.";
    notifyUi();
  }

  private DatabaseReference requests() {
    return database.getReference(getApplication().getString(R.string.volcan_database_path));
  }

  public void save(String product, String amount) {
    if (!ready()) {
      status = "Necesitas una conexión activa con Firebase.";
      notifyUi();
      return;
    }
    Map<String, Object> values = new HashMap<>();
    try {
      values.put("nombre", InputRules.required(product, 100, "Producto"));
      values.put("cantidad", InputRules.quantity(amount));
    } catch (IllegalArgumentException e) {
      status = e.getMessage();
      notifyUi();
      return;
    }
    DatabaseReference record = requests().push();
    values.put("id", record.getKey());
    values.put("timestamp", ServerValue.TIMESTAMP);
    busy = true;
    status = "Guardando registro… Esperando confirmación del servidor.";
    notifyUi();
    int current = epoch;
    int savingOperation = ++operation;
    // push prevents students from overwriting each other's records. Never write to the root.
    record
        .setValue(values)
        .addOnCompleteListener(
            task -> {
              if (cleared || current != epoch) return;
              busy = false;
              if (task.isSuccessful()) {
                saveGeneration++;
                status = "Registro guardado y confirmado por Firebase. Pulsa Consultar para verlo.";
              } else status = error(task.getException());
              notifyUi();
            });
    handler.postDelayed(
        () -> {
          if (!cleared && current == epoch && savingOperation == operation && busy) {
            status =
                "Esperando respuesta. Si se cortó Internet, Firebase intentará completar el envío"
                    + " al reconectar. No vuelvas a enviarlo.";
            notifyUi();
          }
        },
        15000);
  }

  public void load() {
    if (!ready()) {
      status = "Necesitas una conexión activa con Firebase.";
      notifyUi();
      return;
    }
    operation++;
    busy = true;
    status = "Consultando inventario compartido…";
    notifyUi();
    int current = epoch;
    requests()
        .orderByKey()
        .limitToLast(50)
        .get()
        .addOnCompleteListener(
            task -> {
              if (cleared || current != epoch) return;
              busy = false;
              if (task.isSuccessful()) {
                records.clear();
                for (DataSnapshot s : task.getResult().getChildren()) records.add(new Record(s));
                Collections.reverse(records);
                status =
                    "Consulta completada: "
                        + records.size()
                        + " registros. Firebase puede usar caché si falla la red.";
              } else status = error(task.getException());
              notifyUi();
            });
  }

  private String error(Exception e) {
    String type = e == null ? "" : e.getClass().getSimpleName();
    if (e instanceof com.google.firebase.FirebaseNetworkException)
      return "No se pudo conectar. Revisa Internet y vuelve a intentarlo.";
    if (type.contains("InvalidCredentials") || type.contains("InvalidUser"))
      return "Correo o contraseña incorrectos, o cuenta no habilitada en Firebase Authentication.";
    if (e instanceof com.google.firebase.auth.FirebaseAuthException)
      return "Firebase Authentication rechazó el acceso. Revisa el proveedor Correo/Contraseña y la"
          + " cuenta de la app.";
    return "La base no completó la operación. Revisa Internet y las reglas de acceso del grupo. Si"
        + " las reglas exigen una cuenta, usa el acceso opcional.";
  }

  @Override
  protected void onCleared() {
    cleared = true;
    detach();
    handler.removeCallbacksAndMessages(null);
  }
}
