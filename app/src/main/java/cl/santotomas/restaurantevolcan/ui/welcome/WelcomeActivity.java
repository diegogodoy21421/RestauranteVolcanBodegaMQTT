package cl.santotomas.restaurantevolcan.ui.welcome;

import android.os.Bundle;
import cl.santotomas.restaurantevolcan.R;
import cl.santotomas.restaurantevolcan.ui.common.*;
import cl.santotomas.restaurantevolcan.ui.login.LoginActivity;

public class WelcomeActivity extends Screen {
  @Override
  protected void onCreate(Bundle state) {
    super.onCreate(state);
    screen("Volcán Bodega", "", false, 0);
    Ui.gap(body, 28);
    android.widget.ImageView logo =
        Ui.icon(this, R.drawable.ic_volcano, R.color.volcan_primary, 80);
    body.addView(logo);
    Ui.gap(body, 24);
    body.addView(Ui.text(this, "Tu bodega,\nen orden.", 38, R.color.volcan_text_primary, true));
    Ui.gap(body, 14);
    body.addView(
        Ui.text(
            this,
            "Los insumos de Volcán Waffles & Café, organizados desde tu teléfono.",
            18,
            R.color.volcan_text_secondary,
            false));
    Ui.gap(body, 32);
    android.widget.LinearLayout p = Ui.card(body);
    p.addView(Ui.icon(this, R.drawable.ic_inventory, R.color.volcan_primary, 28));
    Ui.gap(p, 12);
    Ui.title(p, "Lo que tienes, a la vista");
    Ui.gap(p, 6);
    Ui.caption(p, "Consulta productos, existencias y stock mínimo en un solo lugar.");
    p = Ui.card(body);
    p.addView(Ui.icon(this, R.drawable.ic_movement, R.color.volcan_primary, 28));
    Ui.gap(p, 12);
    Ui.title(p, "Cada movimiento cuenta");
    Ui.gap(p, 6);
    Ui.caption(p, "Registra entradas y salidas conservando su fecha y responsable.");
    Ui.button(
        body, "Entrar a mi bodega", R.drawable.ic_arrow, true, v -> navigate(LoginActivity.class));
    Ui.gap(body, 16);
    Ui.caption(body, "Volcán Waffles & Café · Ovalle");
  }
}
