package cl.santotomas.restaurantevolcan.ui.reports;

import android.os.Bundle;
import android.view.View;
import android.widget.*;
import cl.santotomas.restaurantevolcan.R;
import cl.santotomas.restaurantevolcan.ui.common.*;
import cl.santotomas.restaurantevolcan.ui.products.*;
import java.util.*;

public class HistoryActivity extends Screen {
  private Spinner product, user;
  private final List<String> codes = new ArrayList<>(), users = new ArrayList<>();
  private LinearLayout results, filters;
  private TextView count;

  @Override
  public void onCreate(Bundle state) {
    super.onCreate(state);
    screen(
        "Historial", "Cada entrada y salida conserva su producto, fecha y responsable.", true, 0);
    ProductRepository repo = ProductRepository.getInstance(this);
    Ui.title(body, "Movimientos registrados");
    count = Ui.caption(body, "");
    Ui.button(
        body,
        "Filtrar historial",
        R.drawable.ic_filter,
        false,
        v ->
            filters.setVisibility(
                filters.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE));
    Ui.gap(body, 16);
    filters = Ui.card(body);
    List<String> labels = new ArrayList<>();
    labels.add("Todos los productos");
    codes.add("");
    for (ProductItem p : repo.getProducts()) {
      labels.add(p.getName() + " · " + p.getCode() + (p.isAvailable() ? "" : " (inactivo)"));
      codes.add(p.getCode());
    }
    product = Ui.spinner(filters, "Producto", labels);
    users.add("Todos los usuarios");
    for (ProductRepository.StockMovement m : repo.getMovements("", "", false))
      if (!users.contains(m.username)) users.add(m.username);
    user = Ui.spinner(filters, "Usuario", users);
    Ui.button(
        filters,
        "Aplicar filtros",
        R.drawable.ic_check,
        true,
        v -> {
          load();
          filters.setVisibility(View.GONE);
        });
    Ui.button(
        filters,
        "Restablecer",
        0,
        false,
        v -> {
          product.setSelection(0);
          user.setSelection(0);
          load();
          filters.setVisibility(View.GONE);
        });
    filters.setVisibility(View.GONE);
    results = Ui.column(this);
    body.addView(results);
    if (state != null) {
      product.setSelection(Math.min(state.getInt("product"), labels.size() - 1));
      user.setSelection(Math.min(state.getInt("user"), users.size() - 1));
      filters.setVisibility(state.getBoolean("filters") ? View.VISIBLE : View.GONE);
    }
    load();
  }

  @Override
  protected void onResume() {
    super.onResume();
    if (results != null) {
      String
          code =
              product.getSelectedItemPosition() >= 0
                  ? codes.get(product.getSelectedItemPosition())
                  : "",
          username = user.getSelectedItemPosition() > 0 ? user.getSelectedItem().toString() : "";
      List<String> labels = new ArrayList<>();
      labels.add("Todos los productos");
      codes.clear();
      codes.add("");
      for (ProductItem p : ProductRepository.getInstance(this).getProducts()) {
        labels.add(p.getName() + " · " + p.getCode() + (p.isAvailable() ? "" : " (inactivo)"));
        codes.add(p.getCode());
      }
      ArrayAdapter<String> products = new ArrayAdapter<>(this, R.layout.item_spinner, labels);
      products.setDropDownViewResource(R.layout.item_spinner_dropdown);
      product.setAdapter(products);
      if (codes.contains(code)) product.setSelection(codes.indexOf(code));
      users.clear();
      users.add("Todos los usuarios");
      for (ProductRepository.StockMovement m :
          ProductRepository.getInstance(this).getMovements("", "", false))
        if (!users.contains(m.username)) users.add(m.username);
      ArrayAdapter<String> people = new ArrayAdapter<>(this, R.layout.item_spinner, users);
      people.setDropDownViewResource(R.layout.item_spinner_dropdown);
      user.setAdapter(people);
      if (users.contains(username)) user.setSelection(users.indexOf(username));
      load();
    }
  }

  @Override
  protected void onSaveInstanceState(Bundle state) {
    super.onSaveInstanceState(state);
    state.putInt("product", product.getSelectedItemPosition());
    state.putInt("user", user.getSelectedItemPosition());
    state.putBoolean("filters", filters.getVisibility() == View.VISIBLE);
  }

  private void load() {
    results.removeAllViews();
    List<ProductRepository.StockMovement> items =
        ProductRepository.getInstance(this)
            .getMovements(
                codes.get(product.getSelectedItemPosition()),
                user.getSelectedItemPosition() == 0 ? "" : user.getSelectedItem().toString(),
                false);
    count.setText(items.size() + " movimientos encontrados");
    if (items.isEmpty())
      Ui.empty(
          results,
          R.drawable.ic_history,
          "No hay movimientos",
          "Registra una entrada o salida, o cambia los filtros de consulta.");
    else for (ProductRepository.StockMovement m : items) Ui.movement(results, m);
  }
}
