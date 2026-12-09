package cl.santotomas.restaurantevolcan.ui.products;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.text.*;
import android.view.*;
import android.widget.*;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.*;
import cl.santotomas.restaurantevolcan.R;
import cl.santotomas.restaurantevolcan.ui.common.*;
import cl.santotomas.restaurantevolcan.ui.dashboard.DashboardActivity;
import cl.santotomas.restaurantevolcan.ui.movements.MovementsActivity;
import com.google.android.material.chip.*;
import com.journeyapps.barcodescanner.*;
import java.util.*;

public class ProductsActivity extends Screen {
  private ProductRepository repository;
  private ProductAdapter adapter;
  private final List<ProductItem> displayList = new ArrayList<>();
  private EditText search;
  private Spinner category;
  private LinearLayout empty;
  private TextView count;
  private int activityFilter = 0;
  private final ActivityResultLauncher<ScanOptions> scanner =
      registerForActivityResult(
          new ScanContract(),
          r -> {
            if (r.getContents() != null) showBarcode(r.getContents());
          });
  private final ActivityResultLauncher<String> cameraPermission =
      registerForActivityResult(
          new ActivityResultContracts.RequestPermission(),
          granted -> {
            if (granted) scan();
            else
              new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                  .setTitle("Cámara sin autorización")
                  .setMessage(
                      "Puedes identificar el producto ingresando el código de barras manualmente.")
                  .setPositiveButton("Ingresar código", (d, w) -> manualBarcode())
                  .setNegativeButton("Cerrar", null)
                  .show();
          });

  @Override
  protected void onCreate(Bundle state) {
    super.onCreate(state);
    screen("Productos", "", true, 2);
    fixedContent();
    repository = ProductRepository.getInstance(this);
    toolbar
        .getMenu()
        .add(0, 101, 0, "Escanear")
        .setIcon(R.drawable.ic_scan)
        .setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM);
    toolbar
        .getMenu()
        .add(0, 102, 1, "Nuevo")
        .setIcon(R.drawable.ic_add)
        .setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM);
    toolbar.getMenu().add(0, 103, 2, "Ingresar código manualmente");
    toolbar.setOnMenuItemClickListener(
        item -> {
          if (item.getItemId() == 101) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) scan();
            else cameraPermission.launch(Manifest.permission.CAMERA);
          } else if (item.getItemId() == 102) editProduct(null);
          else manualBarcode();
          return true;
        });
    search =
        Ui.input(body, "Buscar nombre, SKU o código de barras", "", InputType.TYPE_CLASS_TEXT)
            .getEditText();
    search.setId(R.id.searchProducts);
    category =
        Ui.spinner(
            body,
            "Categoría",
            Arrays.asList(getResources().getStringArray(R.array.product_categories)));
    ChipGroup chips = new ChipGroup(this);
    chips.setSingleSelection(true);
    chips.setSelectionRequired(true);
    chips.setSingleLine(true);
    String[] labels = {"Todos", "Activos", "Inactivos"};
    for (int i = 0; i < labels.length; i++) {
      final int selected = i;
      Chip chip = new Chip(this);
      chip.setId(View.generateViewId());
      chip.setText(labels[i]);
      chip.setCheckable(true);
      chip.setSaveEnabled(false);
      chips.addView(chip);
      if (i == 0) chip.setChecked(true);
      chip.setOnCheckedChangeListener(
          (v, on) -> {
            if (on) {
              activityFilter = selected;
              loadProducts();
            }
          });
    }
    body.addView(chips);
    count = Ui.caption(body, "");
    Ui.gap(body, 8);
    adapter = new ProductAdapter(displayList, this::showProductOptionsDialog);
    RecyclerView list = new RecyclerView(this);
    list.setLayoutManager(new LinearLayoutManager(this));
    list.setAdapter(adapter);
    list.setClipToPadding(false);
    body.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
    empty = Ui.column(this);
    body.addView(empty);
    category.setOnItemSelectedListener(
        new AdapterView.OnItemSelectedListener() {
          public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
            loadProducts();
          }

          public void onNothingSelected(AdapterView<?> p) {}
        });
    search.addTextChangedListener(
        new TextWatcher() {
          public void beforeTextChanged(CharSequence s, int st, int c, int a) {}

          public void onTextChanged(CharSequence s, int st, int b, int c) {
            loadProducts();
          }

          public void afterTextChanged(Editable e) {}
        });
    if (state != null) {
      search.setText(state.getString("query", ""));
      category.setSelection(state.getInt("category"));
      int selected = Math.min(2, state.getInt("active"));
      ((Chip) chips.getChildAt(selected)).setChecked(true);
    }
    loadProducts();
  }

  @Override
  protected void onResume() {
    super.onResume();
    if (repository != null) loadProducts();
  }

  @Override
  protected void onSaveInstanceState(Bundle state) {
    super.onSaveInstanceState(state);
    state.putString("query", search.getText().toString());
    state.putInt("category", category.getSelectedItemPosition());
    state.putInt("active", activityFilter);
  }

  private void loadProducts() {
    if (adapter == null) return;
    String cat = category.getSelectedItem().toString(),
        query = search.getText().toString().trim().toLowerCase(Locale.ROOT);
    displayList.clear();
    for (ProductItem p : repository.getProducts()) {
      if (category.getSelectedItemPosition() != 0 && !cat.equals(p.getCategory())) continue;
      if (activityFilter == 1 && !p.isAvailable() || activityFilter == 2 && p.isAvailable())
        continue;
      if (!(p.getName().toLowerCase(Locale.ROOT).contains(query)
          || p.getCode().toLowerCase(Locale.ROOT).contains(query)
          || p.getBarcode().contains(query))) continue;
      displayList.add(p);
    }
    count.setText(displayList.size() + " productos encontrados");
    adapter.notifyDataSetChanged();
    empty.removeAllViews();
    if (displayList.isEmpty()) {
      Ui.empty(
          empty,
          R.drawable.ic_search,
          "Sin coincidencias",
          "Prueba otro nombre o cambia los filtros.");
      Ui.button(
          empty,
          "Limpiar búsqueda",
          0,
          false,
          v -> {
            search.setText("");
            category.setSelection(0);
          });
    }
  }

  private void scan() {
    ScanOptions options = new ScanOptions();
    options.setDesiredBarcodeFormats(ScanOptions.ONE_D_CODE_TYPES);
    options.setPrompt("Enfoca el código de barras");
    options.setBeepEnabled(false);
    options.setOrientationLocked(false);
    scanner.launch(options);
  }

  private void manualBarcode() {
    LinearLayout manualForm = Ui.column(this);
    manualForm.setPadding(Ui.dp(this, 20), 0, Ui.dp(this, 20), Ui.dp(this, 12));
    EditText input =
        Ui.input(manualForm, "Código de barras", "", InputType.TYPE_CLASS_TEXT).getEditText();
    new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
        .setTitle("Buscar código de barras")
        .setView(manualForm)
        .setPositiveButton("Buscar", (d, w) -> showBarcode(input.getText().toString().trim()))
        .setNegativeButton("Cancelar", null)
        .show();
  }

  private void showBarcode(String value) {
    if (value.isEmpty()) {
      message("Ingresa un código de barras.");
      return;
    }
    ProductItem p = repository.findByBarcode(value);
    if (p == null) {
      new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
          .setTitle("Código leído, producto no registrado")
          .setMessage(
              "El código "
                  + value
                  + " no está asociado a un producto. Regístralo en el campo Código de barras del"
                  + " catálogo.")
          .setPositiveButton("Entendido", null)
          .show();
      return;
    }
    AlertDialog.Builder dialog =
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle(p.getName())
            .setMessage(
                "SKU: "
                    + p.getCode()
                    + "\nCategoría: "
                    + p.getCategory()
                    + "\nStock actual: "
                    + p.getStock()
                    + " "
                    + p.getUnit()
                    + "\nStock mínimo: "
                    + p.getMinimumStock()
                    + "\nEstado: "
                    + p.getStockStatus()
                    + "\nUbicación física: "
                    + (p.getLocation().isEmpty() ? "Sin registrar" : p.getLocation())
                    + (p.isAvailable() ? "" : "\nPRODUCTO DESHABILITADO"))
            .setNegativeButton("Cerrar", null);
    if (p.isAvailable() && getIntent().getStringExtra(DashboardActivity.EXTRA_USERNAME) != null) {
      dialog.setPositiveButton("Registrar entrada", (d, w) -> movement(p, false));
      dialog.setNeutralButton("Registrar salida", (d, w) -> movement(p, true));
    }
    dialog.show();
  }

  private void movement(ProductItem p, boolean exit) {
    Intent intent = new Intent(this, MovementsActivity.class);
    intent.putExtra(
        DashboardActivity.EXTRA_USERNAME,
        getIntent().getStringExtra(DashboardActivity.EXTRA_USERNAME));
    intent.putExtra("product_code", p.getCode());
    intent.putExtra("exit", exit);
    startActivity(intent);
  }

  private void showProductOptionsDialog(ProductItem p) {
    new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
        .setTitle(p.getName() + " (" + p.getCode() + ")")
        .setItems(
            new String[] {
              "Editar producto",
              "Registrar entrada",
              "Registrar salida",
              p.isAvailable() ? "Deshabilitar" : "Habilitar"
            },
            (d, w) -> {
              if (w == 0) editProduct(p);
              else if (w == 1 || w == 2) {
                if (!p.isAvailable()) message("El producto está deshabilitado.");
                else movement(p, w == 2);
              } else
                new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                    .setMessage("¿Confirmas el cambio de estado?")
                    .setPositiveButton(
                        "Confirmar",
                        (a, b) -> {
                          repository.setAvailable(p.getCode(), !p.isAvailable());
                          loadProducts();
                        })
                    .setNegativeButton("Cancelar", null)
                    .show();
            })
        .show();
  }

  private EditText field(LinearLayout form, String label, String value, boolean number) {
    return Ui.input(
            form, label, value, number ? InputType.TYPE_CLASS_NUMBER : InputType.TYPE_CLASS_TEXT)
        .getEditText();
  }

  private void editProduct(ProductItem item) {
    LinearLayout form = new LinearLayout(this);
    form.setOrientation(LinearLayout.VERTICAL);
    form.setPadding(Ui.dp(this, 20), Ui.dp(this, 8), Ui.dp(this, 20), Ui.dp(this, 16));
    ScrollView scroll = new ScrollView(this);
    scroll.addView(form);
    EditText code = field(form, "SKU *", item == null ? "" : item.getCode(), false);
    code.setEnabled(item == null);
    EditText name = field(form, "Nombre *", item == null ? "" : item.getName(), false);
    EditText desc = field(form, "Descripción", item == null ? "" : item.getDescription(), false);

    List<String> cats =
        new ArrayList<>(Arrays.asList(getResources().getStringArray(R.array.product_categories)));
    cats.remove(0);
    if (item != null && !cats.contains(item.getCategory())) cats.add(item.getCategory());
    Spinner category = Ui.spinner(form, "Categoría", cats);
    if (item != null) category.setSelection(cats.indexOf(item.getCategory()));
    EditText unit = field(form, "Unidad de medida *", item == null ? "" : item.getUnit(), false);
    EditText stock =
        field(
            form,
            item == null ? "Stock inicial *" : "Stock actual",
            item == null ? "0" : "" + item.getStock(),
            true);
    stock.setEnabled(item == null);
    if (item != null) Ui.caption(form, "Para cambiar el stock, registra una entrada o salida.");
    EditText minimum =
        field(form, "Stock mínimo *", item == null ? "5" : "" + item.getMinimumStock(), true);
    EditText barcode =
        field(
            form,
            "Código de barras (opcional, único)",
            item == null ? "" : item.getBarcode(),
            false);
    EditText location =
        field(form, "Ubicación física (opcional)", item == null ? "" : item.getLocation(), false);
    AlertDialog dialog =
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle(item == null ? "Nuevo producto" : "Editar producto")
            .setView(scroll)
            .setPositiveButton("Guardar", null)
            .setNegativeButton("Cancelar", null)
            .create();
    dialog.setOnShowListener(
        d ->
            dialog
                .getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(
                    v -> {
                      if (code.getText().toString().trim().isEmpty()
                          || name.getText().toString().trim().isEmpty()
                          || unit.getText().toString().trim().isEmpty()) {
                        message("Completa SKU, nombre y unidad.");
                        return;
                      }
                      try {
                        int count =
                            item == null
                                ? Integer.parseInt(stock.getText().toString())
                                : item.getStock();
                        int min = Integer.parseInt(minimum.getText().toString());
                        if (count < 0 || min < 0) throw new NumberFormatException();
                        ProductItem p =
                            new ProductItem(
                                code.getText().toString().trim(),
                                name.getText().toString().trim(),
                                desc.getText().toString().trim(),
                                category.getSelectedItem().toString(),
                                unit.getText().toString().trim(),
                                count,
                                item == null || item.isAvailable());
                        p.setMinimumStock(min);
                        p.setBarcode(barcode.getText().toString());
                        p.setLocation(location.getText().toString());
                        repository.saveProduct(p, item == null);
                        dialog.dismiss();
                        loadProducts();
                        message("Producto guardado.");
                      } catch (NumberFormatException e) {
                        message("Stock y mínimo deben ser enteros entre 0 y 2147483647.");
                      } catch (SQLiteException e) {
                        message(
                            "No se pudo guardar: verifica que SKU y código de barras sean únicos.");
                      }
                    }));
    dialog.show();
  }
}
