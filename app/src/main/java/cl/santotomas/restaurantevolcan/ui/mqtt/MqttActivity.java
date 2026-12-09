package cl.santotomas.restaurantevolcan.ui.mqtt;

import android.os.Bundle;
import android.widget.*;
import androidx.lifecycle.ViewModelProvider;
import cl.santotomas.restaurantevolcan.R;
import cl.santotomas.restaurantevolcan.ui.common.*;

/** XML form + Java event handlers. Network state belongs to the ViewModel. */
public class MqttActivity extends Screen {
  private MqttViewModel model;
  private EditText broker, topic, message;
  private Button connect, disconnect, send;
  private TextView status;
  private LinearLayout records;
  private int observedSent;

  @Override
  protected void onCreate(Bundle state) {
    super.onCreate(state);
    screen("Mensajería MQTT");
    getLayoutInflater().inflate(R.layout.activity_mqtt, body, true);
    model = new ViewModelProvider(this).get(MqttViewModel.class);
    broker = findViewById(R.id.mqttBroker);
    topic = findViewById(R.id.mqttTopic);
    message = findViewById(R.id.mqttMessage);
    status = findViewById(R.id.mqttStatus);
    connect = findViewById(R.id.mqttConnect);
    disconnect = findViewById(R.id.mqttDisconnect);
    send = findViewById(R.id.mqttSend);
    records = findViewById(R.id.mqttRecords);
    if (state == null) {
      broker.setText(getPreferences(0).getString("broker", getString(R.string.volcan_mqtt_broker)));
      topic.setText(getPreferences(0).getString("topic", getString(R.string.volcan_mqtt_topic)));
    }
    observedSent = state == null ? model.sentGeneration : state.getInt("sentGeneration", 0);
    connect.setOnClickListener(
        v -> {
          model.connect(broker.getText().toString(), topic.getText().toString());
          if (model.connecting)
            getPreferences(0)
                .edit()
                .putString("broker", model.activeBroker)
                .putString("topic", model.activeTopic)
                .apply();
        });
    disconnect.setOnClickListener(v -> model.disconnect());
    send.setOnClickListener(v -> model.send(message.getText().toString()));
    findViewById(R.id.mqttClear).setOnClickListener(v -> model.clearEvents());
    model.changed.observe(this, ignored -> render());
  }

  private void render() {
    status.setText(model.status);
    connect.setEnabled(!model.online && !model.connecting);
    disconnect.setEnabled(model.online || model.connecting || model.publishing);
    send.setEnabled(model.online && !model.publishing);
    broker.setEnabled(!model.online && !model.connecting);
    topic.setEnabled(!model.online && !model.connecting);
    if (observedSent != model.sentGeneration) {
      observedSent = model.sentGeneration;
      if (message.getText().toString().trim().equals(model.lastSent)) message.setText("");
    }
    records.removeAllViews();
    Ui.gap(records, 12);
    if (model.events.isEmpty())
      Ui.caption(records, "Sin actividad. Conecta el canal para recibir mensajes.");
    for (MqttViewModel.Event event : model.events) {
      LinearLayout card = Ui.card(records);
      Ui.caption(card, event.kind + " · " + event.time);
      Ui.title(card, event.text);
      Ui.caption(card, event.topic);
    }
  }

  @Override
  protected void onSaveInstanceState(Bundle out) {
    out.putInt("sentGeneration", observedSent);
    super.onSaveInstanceState(out);
  }
}
