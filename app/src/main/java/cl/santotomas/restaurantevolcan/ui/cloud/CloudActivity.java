package cl.santotomas.restaurantevolcan.ui.cloud;

import android.os.Bundle;
import android.view.View;
import android.widget.*;
import androidx.lifecycle.ViewModelProvider;
import cl.santotomas.restaurantevolcan.R;
import cl.santotomas.restaurantevolcan.ui.common.*;
import java.text.DateFormat;
import java.util.Date;

/** Firebase form is declared in activity_cloud.xml, as required by Unit III. */
public class CloudActivity extends Screen {
  private CloudViewModel model;
  private EditText url, email, password, product, quantity;
  private Button login, logout, save, load;
  private TextView status, session;
  private LinearLayout records;
  private View progress;
  private int observedSave;

  @Override
  protected void onCreate(Bundle state) {
    super.onCreate(state);
    screen("Inventario compartido");
    getLayoutInflater().inflate(R.layout.activity_cloud, body, true);
    model = new ViewModelProvider(this).get(CloudViewModel.class);
    url = findViewById(R.id.cloudUrl);
    email = findViewById(R.id.cloudEmail);
    password = findViewById(R.id.cloudPassword);
    product = findViewById(R.id.requestProduct);
    quantity = findViewById(R.id.requestQuantity);
    status = findViewById(R.id.cloudStatus);
    session = findViewById(R.id.cloudSession);
    records = findViewById(R.id.cloudRecords);
    progress = findViewById(R.id.cloudProgress);
    login = findViewById(R.id.cloudLogin);
    logout = findViewById(R.id.cloudLogout);
    save = findViewById(R.id.cloudSave);
    load = findViewById(R.id.cloudLoad);
    if (state == null) url.setText(model.url);
    observedSave = state == null ? model.saveGeneration : state.getInt("saveGeneration", 0);
    CheckBox useAccount = findViewById(R.id.cloudUseAccount);
    useAccount.setOnCheckedChangeListener(
        (button, checked) ->
            findViewById(R.id.cloudCredentials).setVisibility(checked ? View.VISIBLE : View.GONE));
    login.setOnClickListener(
        v -> {
          String secret = password.getText().toString();
          password.setText("");
          if (useAccount.isChecked()) model.login(value(url), value(email), secret);
          else model.connect(value(url));
        });
    logout.setOnClickListener(v -> model.logout());
    save.setOnClickListener(v -> model.save(value(product), value(quantity)));
    load.setOnClickListener(v -> model.load());
    model.changed.observe(this, ignored -> render());
  }

  private String value(EditText edit) {
    return edit.getText().toString().trim();
  }

  private void render() {
    status.setText(model.status);
    session.setText(model.session());
    findViewById(R.id.cloudCredentials)
        .setVisibility(
            ((CheckBox) findViewById(R.id.cloudUseAccount)).isChecked() ? View.VISIBLE : View.GONE);
    progress.setVisibility(model.busy ? View.VISIBLE : View.GONE);
    login.setEnabled(model.configured && !model.busy);
    logout.setVisibility(model.signedIn() ? View.VISIBLE : View.GONE);
    logout.setEnabled(!model.busy);
    save.setEnabled(model.ready());
    load.setEnabled(model.ready());
    url.setEnabled(!model.busy);
    email.setEnabled(!model.busy);
    password.setEnabled(!model.busy);
    if (model.saveGeneration != observedSave) {
      observedSave = model.saveGeneration;
      product.setText("");
      quantity.setText("");
    }
    records.removeAllViews();
    Ui.gap(records, 12);
    if (model.records.isEmpty())
      Ui.caption(records, "Pulsa Consultar para ver los registros del grupo.");
    for (CloudViewModel.Record r : model.records) {
      LinearLayout card = Ui.card(records);
      Ui.title(card, r.product + " · " + r.quantity);
      Ui.caption(card, "ID: " + r.id);
      Ui.caption(
          card,
          r.createdAt > 0
              ? DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                  .format(new Date(r.createdAt))
              : "Fecha pendiente");
    }
  }

  @Override
  protected void onSaveInstanceState(Bundle out) {
    out.putInt("saveGeneration", observedSave);
    super.onSaveInstanceState(out);
  }
}
