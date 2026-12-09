package cl.santotomas.restaurantevolcan.ui.mqtt;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;
import cl.santotomas.restaurantevolcan.connectivity.InputRules;
import java.nio.charset.StandardCharsets;
import java.text.DateFormat;
import java.util.*;
import java.util.concurrent.*;
import org.eclipse.paho.client.mqttv3.*;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;

/**
 * An individual foreground MQTT session: survives rotation, closes when this screen is finished.
 */
public class MqttViewModel extends AndroidViewModel {
  public static class Event {
    public final String kind, topic, text, time;

    Event(String kind, String topic, String text) {
      this.kind = kind;
      this.topic = topic;
      this.text = text;
      time = DateFormat.getTimeInstance(DateFormat.MEDIUM).format(new Date());
    }
  }

  public final MutableLiveData<Integer> changed = new MutableLiveData<>(0);
  public final List<Event> events = new ArrayList<>();
  public String status = "Desconectado", activeTopic = "", activeBroker = "", lastSent = "";
  public boolean connecting, online, publishing;
  public int sentGeneration;
  private final Handler main = new Handler(Looper.getMainLooper());
  private final ExecutorService worker = Executors.newSingleThreadExecutor();
  private MqttAsyncClient client;
  private volatile boolean cleared;
  private volatile int generation;

  public MqttViewModel(@NonNull Application app) {
    super(app);
  }

  private void notifyUi() {
    if (!cleared) changed.setValue(changed.getValue() + 1);
  }

  private void post(int g, Runnable work) {
    main.post(
        () -> {
          if (!cleared && g == generation) {
            work.run();
            notifyUi();
          }
        });
  }

  private void add(String kind, String topic, String value) {
    events.add(0, new Event(kind, topic, value));
    if (events.size() > 100) events.remove(events.size() - 1);
  }

  public void clearEvents() {
    events.clear();
    notifyUi();
  }

  public void connect(String broker, String topic) {
    if (connecting || online) return;
    try {
      activeBroker = InputRules.broker(broker);
      activeTopic = InputRules.topic(topic);
    } catch (IllegalArgumentException e) {
      status = e.getMessage();
      notifyUi();
      return;
    }
    MqttAsyncClient previous;
    synchronized (this) {
      previous = client;
      client = null;
    }
    worker.execute(() -> close(previous));
    connecting = true;
    status = "Conectando al broker…";
    notifyUi();
    int g = ++generation;
    String channel = activeTopic, server = activeBroker;
    worker.execute(
        () -> {
          try {
            MqttAsyncClient created =
                new MqttAsyncClient(
                    server,
                    "volcan-" + UUID.randomUUID().toString().substring(0, 16),
                    new MemoryPersistence());
            synchronized (this) {
              if (cleared || generation != g) {
                close(created);
                return;
              }
              client = created;
            }
            created.setCallback(
                new MqttCallbackExtended() {
                  @Override
                  public void connectComplete(boolean reconnect, String uri) {
                    post(
                        g,
                        () -> {
                          connecting = true;
                          online = false;
                          status = "Conectado. Suscribiendo al tema…";
                        });
                    try {
                      created.subscribe(
                          channel,
                          1,
                          null,
                          action(
                              g,
                              () -> {
                                connecting = false;
                                online = true;
                                status = "Conectado y suscrito · QoS 1";
                                add(
                                    "CANAL",
                                    channel,
                                    reconnect
                                        ? "Suscripción restaurada tras reconectar."
                                        : "Suscripción confirmada por el broker.");
                              },
                              error -> {
                                online = false;
                                connecting = false;
                                status =
                                    "El broker rechazó la suscripción. Revisa el tema y vuelve a"
                                        + " conectar.";
                                worker.execute(() -> close(created));
                              }));
                    } catch (MqttException e) {
                      post(
                          g,
                          () -> {
                            connecting = false;
                            online = false;
                            status = "No se pudo suscribir. Revisa el tema y vuelve a conectar.";
                            worker.execute(() -> close(created));
                          });
                    }
                  }

                  @Override
                  public void connectionLost(Throwable cause) {
                    post(
                        g,
                        () -> {
                          online = false;
                          publishing = false;
                          connecting = true;
                          status = "Conexión interrumpida. Intentando reconectar…";
                          add("RED", channel, "Conexión perdida.");
                        });
                  }

                  @Override
                  public void messageArrived(String topicName, MqttMessage msg) {
                    byte[] bytes = msg.getPayload();
                    String text =
                        bytes.length > 8192
                            ? "Mensaje omitido: supera 8 KB."
                            : new String(bytes, StandardCharsets.UTF_8);
                    post(
                        g,
                        () ->
                            add(
                                msg.isRetained() ? "RECIBIDO · RETENIDO" : "RECIBIDO",
                                topicName,
                                text));
                  }

                  @Override
                  public void deliveryComplete(IMqttDeliveryToken token) {
                    /* publish callback confirms PUBACK */
                  }
                });
            MqttConnectOptions options = new MqttConnectOptions();
            options.setMqttVersion(MqttConnectOptions.MQTT_VERSION_3_1_1);
            options.setCleanSession(true);
            options.setAutomaticReconnect(true);
            options.setConnectionTimeout(12);
            options.setKeepAliveInterval(30);
            options.setHttpsHostnameVerificationEnabled(true);
            created.connect(
                options,
                null,
                action(
                    g,
                    () -> {},
                    error -> {
                      connecting = false;
                      online = false;
                      status = "No se pudo conectar. Revisa Internet, el broker TLS y el puerto.";
                      add(
                          "ERROR",
                          channel,
                          "Conexión rechazada o agotada. Puedes volver a intentar.");
                      worker.execute(() -> close(created));
                    }));
          } catch (Exception e) {
            post(
                g,
                () -> {
                  connecting = false;
                  online = false;
                  status = "No se pudo iniciar MQTT. Revisa la dirección del broker.";
                });
          }
        });
  }

  private IMqttActionListener action(
      int g, Runnable success, java.util.function.Consumer<Throwable> failure) {
    return new IMqttActionListener() {
      @Override
      public void onSuccess(IMqttToken token) {
        post(g, success);
      }

      @Override
      public void onFailure(IMqttToken token, Throwable error) {
        post(g, () -> failure.accept(error));
      }
    };
  }

  public void send(String input) {
    if (!online || publishing || client == null) return;
    final String value;
    try {
      value = InputRules.message(input);
    } catch (IllegalArgumentException e) {
      status = e.getMessage();
      notifyUi();
      return;
    }
    publishing = true;
    status = "Publicando… Esperando confirmación del broker.";
    notifyUi();
    int g = generation;
    MqttAsyncClient target = client;
    String channel = activeTopic;
    worker.execute(
        () -> {
          try {
            target.publish(
                channel,
                value.getBytes(StandardCharsets.UTF_8),
                1,
                false,
                null,
                action(
                    g,
                    () -> {
                      publishing = false;
                      lastSent = value;
                      sentGeneration++;
                      status = "Entrega confirmada por el broker · QoS 1";
                      add("ENVIADO", channel, value);
                    },
                    error -> {
                      publishing = false;
                      status = "No se confirmó el envío. Revisa la conexión antes de reintentar.";
                    }));
          } catch (MqttException e) {
            post(
                g,
                () -> {
                  publishing = false;
                  status = "No se pudo enviar. Revisa la conexión.";
                });
          }
        });
  }

  public void disconnect() {
    generation++;
    connecting = false;
    online = false;
    publishing = false;
    MqttAsyncClient old;
    synchronized (this) {
      old = client;
      client = null;
    }
    worker.execute(() -> close(old));
    status = "Desconectado";
    notifyUi();
  }

  private static void close(MqttAsyncClient old) {
    if (old == null) return;
    try {
      if (old.isConnected()) old.disconnectForcibly(500, 500, false);
    } catch (Exception ignored) {
    }
    try {
      old.close(true);
    } catch (Exception ignored) {
    }
  }

  @Override
  protected void onCleared() {
    cleared = true;
    generation++;
    MqttAsyncClient old;
    synchronized (this) {
      old = client;
      client = null;
    }
    worker.execute(() -> close(old));
    worker.shutdown();
    main.removeCallbacksAndMessages(null);
  }
}
