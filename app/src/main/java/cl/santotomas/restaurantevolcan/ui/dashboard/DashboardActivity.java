package cl.santotomas.restaurantevolcan.ui.dashboard;

import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import cl.santotomas.restaurantevolcan.R;
import cl.santotomas.restaurantevolcan.ui.common.*;
import cl.santotomas.restaurantevolcan.ui.location.LocationActivity;
import cl.santotomas.restaurantevolcan.ui.login.LoginActivity;
import cl.santotomas.restaurantevolcan.ui.movements.MovementsActivity;
import cl.santotomas.restaurantevolcan.ui.products.*;
import cl.santotomas.restaurantevolcan.ui.reports.*;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class DashboardActivity extends Screen {
  public static final String EXTRA_USERNAME = "extra_username",
      EXTRA_FULL_NAME = "extra_full_name",
      EXTRA_ROLE_NAME = "extra_role_name";

  @Override
  protected void onCreate(Bundle state) {
    super.onCreate(state);
    screen("Volcán Bodega", "", false, 1);
    toolbar
        .getMenu()
        .add("Cerrar sesión")
        .setIcon(R.drawable.ic_logout)
        .setShowAsAction(android.view.MenuItem.SHOW_AS_ACTION_ALWAYS);
    toolbar.setOnMenuItemClickListener(
        item -> {
          new MaterialAlertDialogBuilder(this)
              .setTitle("¿Cerrar sesión?")
              .setMessage("Tus productos y movimientos seguirán guardados en este dispositivo.")
              .setNegativeButton("Continuar", null)
              .setPositiveButton(
                  "Cerrar sesión",
                  (d, w) -> {
                    Intent i = new Intent(this, LoginActivity.class);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(i);
                  })
              .show();
          return true;
        });
  }

  @Override
  protected void onResume() {
    super.onResume();
    if (body != null) render();
  }

  private void render() {
    body.removeAllViews();
    ProductRepository repo = ProductRepository.getInstance(this);
    int active = 0, low = 0;
    for (ProductItem p : repo.getProducts())
      if (p.isAvailable()) {
        active++;
        if (p.getStock() <= p.getMinimumStock()) low++;
      }
    Ui.caption(body, "VOLCÁN WAFFLES & CAFÉ");
    Ui.gap(body, 8);
    body.addView(Ui.text(this, "Tu bodega, al día", 29, R.color.volcan_text_primary, true));
    Ui.gap(body, 8);
    Ui.caption(body, "Una vista rápida para decidir por dónde empezar.");
    Ui.gap(body, 22);
    LinearLayout summary = Ui.card(body);
    LinearLayout row = Ui.row(this);
    summary.addView(row);
    metric(row, "" + active, "Productos activos");
    metric(row, "" + low, "Por reponer");
    Ui.gap(summary, 12);
    Ui.caption(
        summary,
        low == 0
            ? "Los productos activos superan su stock mínimo."
            : "Hay insumos en el mínimo o sin existencias. Revisa el informe para planificar la"
                + " reposición.");
    Ui.button(
        summary,
        "Revisar inventario",
        R.drawable.ic_report,
        false,
        v -> navigate(ReportsActivity.class));
    Ui.gap(body, 8);
    Ui.title(body, "¿Qué necesitas hacer?");
    Ui.gap(body, 14);
    Ui.module(
        body,
        R.drawable.ic_inventory,
        "Productos e insumos",
        "Buscar, escanear y organizar el catálogo",
        v -> navigate(ProductsActivity.class));
    Ui.module(
        body,
        R.drawable.ic_movement,
        "Registrar movimiento",
        "Ingresar o retirar productos de bodega",
        v -> navigate(MovementsActivity.class));
    Ui.module(
        body,
        R.drawable.ic_report,
        "Informe de stock",
        "Filtrar existencias y guardar un PDF",
        v -> navigate(ReportsActivity.class));
    Ui.module(
        body,
        R.drawable.ic_history,
        "Historial",
        "Revisar operaciones por producto y usuario",
        v -> navigate(HistoryActivity.class));
    Ui.module(
        body,
        R.drawable.ic_pin,
        "Ubicación del local",
        "Ver Volcán y consultar cómo llegar",
        v -> navigate(LocationActivity.class));
    Ui.gap(body, 14);
    Ui.title(body, "Equipo conectado");
    Ui.gap(body, 10);
    Ui.module(
        body,
        R.drawable.ic_cloud,
        "Inventario compartido",
        "Guardar y consultar los registros del grupo",
        v -> navigate(cl.santotomas.restaurantevolcan.ui.cloud.CloudActivity.class));
    Ui.module(
        body,
        R.drawable.ic_signal,
        "Mensajería MQTT",
        "Enviar avisos y recibir mensajes del equipo",
        v -> navigate(cl.santotomas.restaurantevolcan.ui.mqtt.MqttActivity.class));
  }

  private void metric(LinearLayout row, String value, String label) {
    LinearLayout col = Ui.column(this);
    row.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
    col.addView(Ui.text(this, value, 34, R.color.volcan_primary, true));
    Ui.caption(col, label);
  }
}
