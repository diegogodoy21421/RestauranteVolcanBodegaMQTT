package cl.santotomas.restaurantevolcan.ui.movements;

import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.text.*;
import android.view.View;
import android.widget.*;
import cl.santotomas.restaurantevolcan.R;
import cl.santotomas.restaurantevolcan.ui.common.*;
import cl.santotomas.restaurantevolcan.ui.dashboard.DashboardActivity;
import cl.santotomas.restaurantevolcan.ui.products.*;
import cl.santotomas.restaurantevolcan.ui.reports.HistoryActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.*;
import com.google.android.material.textfield.TextInputLayout;
import java.util.*;

public class MovementsActivity extends Screen {
  private ProductRepository repo;
  private final List<ProductItem> products = new ArrayList<>();
  private Spinner selected;
  private TextInputLayout quantity;
  private TextView stock, preview;
  private MaterialButton save;
  private LinearLayout recent;
  private boolean exit;

  @Override
  protected void onCreate(Bundle state) {
    super.onCreate(state);
    screen("Movimientos", "Registra lo que entra y sale de tu bodega.", true, 3);
    repo = ProductRepository.getInstance(this);
    exit = state != null ? state.getBoolean("exit") : getIntent().getBooleanExtra("exit", false);
    LinearLayout form = Ui.card(body);
    Ui.title(form, "Nuevo movimiento");
    Ui.gap(form, 10);
    ChipGroup types = new ChipGroup(this);
    types.setSingleSelection(true);
    types.setSelectionRequired(true);
    String[] labels = {"Entrada a bodega", "Salida de bodega"};
    for (int i = 0; i < 2; i++) {
      final boolean out = i == 1;
      Chip c = new Chip(this);
      c.setId(View.generateViewId());
      c.setText(labels[i]);
      c.setCheckable(true);
      c.setSaveEnabled(false);
      c.setChipIconResource(out ? R.drawable.ic_exit : R.drawable.ic_entry);
      c.setChipIconVisible(true);
      types.addView(c);
      if (exit == out) c.setChecked(true);
      c.setOnCheckedChangeListener(
          (v, on) -> {
            if (on) {
              exit = out;
              refreshPreview();
            }
          });
    }
    form.addView(types);
    for (ProductItem p : repo.getProducts()) if (p.isAvailable()) products.add(p);
    List<String> labelsProduct = new ArrayList<>();
    for (ProductItem p : products) labelsProduct.add(p.getName() + " · " + p.getCode());
    selected = Ui.spinner(form, "Producto", labelsProduct);
    selected.setId(R.id.movementProduct);
    stock = Ui.caption(form, "");
    Ui.gap(form, 8);
    quantity = Ui.input(form, "Cantidad", "", InputType.TYPE_CLASS_NUMBER);
    quantity.getEditText().setId(R.id.editQuantity);
    quantity.setHelperText("Usa la unidad de medida registrada en el producto.");
    preview = Ui.caption(form, "");
    save = Ui.button(form, "Registrar entrada", R.drawable.ic_entry, true, v -> register());
    selected.setOnItemSelectedListener(
        new AdapterView.OnItemSelectedListener() {
          public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
            refreshPreview();
          }

          public void onNothingSelected(AdapterView<?> p) {
            refreshPreview();
          }
        });
    quantity
        .getEditText()
        .addTextChangedListener(
            new TextWatcher() {
              public void beforeTextChanged(CharSequence s, int st, int c, int a) {}

              public void onTextChanged(CharSequence s, int st, int b, int c) {
                quantity.setError(null);
                refreshPreview();
              }

              public void afterTextChanged(Editable e) {}
            });
    String code =
        state != null ? state.getString("code") : getIntent().getStringExtra("product_code");
    for (int i = 0; i < products.size(); i++)
      if (products.get(i).getCode().equals(code)) selected.setSelection(i);
    if (state != null) quantity.getEditText().setText(state.getString("quantity", ""));
    Ui.gap(body, 12);
    Ui.title(body, "Últimos movimientos");
    Ui.gap(body, 12);
    recent = Ui.column(this);
    body.addView(recent);
    Ui.button(
        body,
        "Ver historial completo",
        R.drawable.ic_history,
        false,
        v -> navigate(HistoryActivity.class));
    refreshPreview();
    renderRecent();
  }

  @Override
  protected void onResume() {
    super.onResume();
    if (repo == null) return;
    ProductItem before = current();
    String code = before == null ? "" : before.getCode();
    products.clear();
    List<String> labels = new ArrayList<>();
    for (ProductItem p : repo.getProducts())
      if (p.isAvailable()) {
        products.add(p);
        labels.add(p.getName() + " · " + p.getCode());
      }
    ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.item_spinner, labels);
    adapter.setDropDownViewResource(R.layout.item_spinner_dropdown);
    selected.setAdapter(adapter);
    for (int i = 0; i < products.size(); i++)
      if (products.get(i).getCode().equals(code)) selected.setSelection(i);
    refreshPreview();
    renderRecent();
  }

  @Override
  protected void onSaveInstanceState(Bundle out) {
    super.onSaveInstanceState(out);
    out.putBoolean("exit", exit);
    ProductItem p = current();
    out.putString("code", p == null ? "" : p.getCode());
    out.putString("quantity", quantity.getEditText().getText().toString());
  }

  private ProductItem current() {
    int i = selected == null ? -1 : selected.getSelectedItemPosition();
    return i >= 0 && i < products.size() ? products.get(i) : null;
  }

  private void refreshPreview() {
    if (save == null) return;
    ProductItem p = current();
    save.setText(exit ? "Registrar salida" : "Registrar entrada");
    save.setIconResource(exit ? R.drawable.ic_exit : R.drawable.ic_entry);
    save.setEnabled(p != null && p.isAvailable());
    if (p == null || !p.isAvailable()) {
      stock.setText("No hay un producto activo seleccionado.");
      preview.setText("Crea o habilita un producto desde el catálogo.");
      return;
    }
    stock.setText(
        "Disponible: " + p.getStock() + " " + p.getUnit() + " · Mínimo: " + p.getMinimumStock());
    preview.setText("");
    preview.setTextColor(getColor(R.color.volcan_text_secondary));
    try {
      int q = Integer.parseInt(quantity.getEditText().getText().toString().trim());
      if (q <= 0) return;
      long next = exit ? (long) p.getStock() - q : (long) p.getStock() + q;
      if (next < 0) {
        preview.setText("La cantidad supera las existencias disponibles.");
        preview.setTextColor(getColor(R.color.volcan_danger));
      } else if (next > Integer.MAX_VALUE) {
        preview.setText("La cantidad excede el máximo permitido.");
        preview.setTextColor(getColor(R.color.volcan_danger));
      } else preview.setText("Después del movimiento: " + next + " " + p.getUnit());
    } catch (NumberFormatException ignored) {
    }
  }

  private void register() {
    ProductItem p = current();
    if (p == null) {
      message("Selecciona un producto activo.");
      return;
    }
    String username = getIntent().getStringExtra(DashboardActivity.EXTRA_USERNAME);
    if (username == null || username.trim().isEmpty()) {
      message("Inicia sesión para registrar movimientos.");
      return;
    }
    int q;
    try {
      q = Integer.parseInt(quantity.getEditText().getText().toString().trim());
      if (q <= 0) throw new NumberFormatException();
    } catch (NumberFormatException e) {
      quantity.setError("Ingresa un entero mayor que cero.");
      quantity.getEditText().requestFocus();
      return;
    }
    save.setEnabled(false);
    try {
      int value =
          exit
              ? repo.registerExit(p.getCode(), q, username)
              : repo.registerEntry(p.getCode(), q, username);
      p.setStock(value);
      quantity.getEditText().setText("");
      quantity.setError(null);
      renderRecent();
      message((exit ? "Salida" : "Entrada") + " registrada. Stock: " + value + " " + p.getUnit());
    } catch (ArithmeticException e) {
      quantity.setError("La cantidad excede el máximo permitido.");
    } catch (IllegalArgumentException e) {
      quantity.setError(e.getMessage());
    } catch (IllegalStateException e) {
      p.setAvailable(false);
      message("El producto ya no está activo. Selecciona otro.");
    } catch (SQLiteException e) {
      message("No se pudo guardar el movimiento. Intenta nuevamente.");
    } finally {
      refreshPreview();
    }
  }

  private void renderRecent() {
    recent.removeAllViews();
    List<ProductRepository.StockMovement> items = repo.getRecentMovements();
    if (items.isEmpty())
      Ui.empty(
          recent,
          R.drawable.ic_history,
          "Todavía no hay movimientos",
          "Las entradas y salidas aparecerán aquí.");
    else for (int i = 0; i < Math.min(5, items.size()); i++) Ui.movement(recent, items.get(i));
  }
}
