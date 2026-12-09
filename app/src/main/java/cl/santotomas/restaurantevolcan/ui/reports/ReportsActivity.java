package cl.santotomas.restaurantevolcan.ui.reports;

import android.graphics.*;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.*;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import cl.santotomas.restaurantevolcan.R;
import cl.santotomas.restaurantevolcan.ui.common.*;
import cl.santotomas.restaurantevolcan.ui.products.*;
import com.google.android.material.button.MaterialButton;
import java.io.*;
import java.text.DateFormat;
import java.util.*;

public class ReportsActivity extends Screen {
  private Spinner category, status;
  private EditText product;
  private LinearLayout results, filterPanel;
  private TextView summary;
  private MaterialButton filterButton;
  private final ArrayList<String> reportLines = new ArrayList<>();
  private ArrayList<String> exportLines;
  private final ActivityResultLauncher<String> export =
      registerForActivityResult(
          new ActivityResultContracts.CreateDocument("application/pdf"), this::writePdf);

  @Override
  public void onCreate(Bundle state) {
    super.onCreate(state);
    screen(
        "Informe de stock",
        "Existencias, mínimos y disponibilidad de los productos activos.",
        true,
        4);
    Ui.title(body, "Inventario de la bodega");
    summary = Ui.caption(body, "");
    LinearLayout actions = Ui.row(this);
    body.addView(actions);
    filterButton =
        Ui.button(
            actions,
            "Filtros",
            R.drawable.ic_filter,
            false,
            v ->
                filterPanel.setVisibility(
                    filterPanel.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE));
    LinearLayout.LayoutParams left = new LinearLayout.LayoutParams(0, -2, 1);
    left.setMarginEnd(Ui.dp(this, 8));
    filterButton.setLayoutParams(left);
    MaterialButton save =
        Ui.button(
            actions,
            "Guardar PDF",
            R.drawable.ic_report,
            true,
            v -> {
              generate();
              exportLines = new ArrayList<>(reportLines);
              export.launch("Volcan_stock_" + System.currentTimeMillis() + ".pdf");
            });
    save.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));
    Ui.gap(body, 18);
    filterPanel = Ui.card(body);
    Ui.title(filterPanel, "Filtrar inventario");
    List<String> categories = new ArrayList<>();
    categories.add("Todas las categorías");
    for (ProductItem p : ProductRepository.getInstance(this).getProducts())
      if (!categories.contains(p.getCategory())) categories.add(p.getCategory());
    category = Ui.spinner(filterPanel, "Categoría", categories);
    product = Ui.input(filterPanel, "Nombre o SKU", "", InputType.TYPE_CLASS_TEXT).getEditText();
    status =
        Ui.spinner(
            filterPanel,
            "Estado del stock",
            Arrays.asList("Todos", "Sin stock", "Crítico", "Disponible"));
    Ui.button(
        filterPanel,
        "Aplicar filtros",
        R.drawable.ic_check,
        true,
        v -> {
          generate();
          filterPanel.setVisibility(View.GONE);
        });
    Ui.button(
        filterPanel,
        "Restablecer",
        0,
        false,
        v -> {
          category.setSelection(0);
          status.setSelection(0);
          product.setText("");
          generate();
          filterPanel.setVisibility(View.GONE);
        });
    filterPanel.setVisibility(View.GONE);
    results = Ui.column(this);
    body.addView(results);
    if (state != null) {
      category.setSelection(Math.min(state.getInt("category"), categories.size() - 1));
      status.setSelection(state.getInt("status"));
      product.setText(state.getString("query", ""));
      exportLines = state.getStringArrayList("export");
      filterPanel.setVisibility(state.getBoolean("filters") ? View.VISIBLE : View.GONE);
    }
    generate();
  }

  @Override
  protected void onResume() {
    super.onResume();
    if (results != null) {
      String previous =
          category.getSelectedItemPosition() > 0 ? category.getSelectedItem().toString() : "";
      List<String> values = new ArrayList<>();
      values.add("Todas las categorías");
      for (ProductItem p : ProductRepository.getInstance(this).getProducts())
        if (!values.contains(p.getCategory())) values.add(p.getCategory());
      ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.item_spinner, values);
      adapter.setDropDownViewResource(R.layout.item_spinner_dropdown);
      category.setAdapter(adapter);
      if (values.contains(previous)) category.setSelection(values.indexOf(previous));
      generate();
    }
  }

  @Override
  protected void onSaveInstanceState(Bundle state) {
    super.onSaveInstanceState(state);
    state.putInt("category", category.getSelectedItemPosition());
    state.putInt("status", status.getSelectedItemPosition());
    state.putString("query", product.getText().toString());
    state.putStringArrayList("export", exportLines);
    state.putBoolean("filters", filterPanel.getVisibility() == View.VISIBLE);
  }

  private void generate() {
    String
        cat = category.getSelectedItemPosition() == 0 ? "" : category.getSelectedItem().toString(),
        stockState =
            status.getSelectedItemPosition() == 0 ? "" : status.getSelectedItem().toString();
    List<ProductItem> items =
        StockReport.filter(
            ProductRepository.getInstance(this).getProducts(),
            cat,
            product.getText().toString(),
            stockState);
    int filters =
        (cat.isEmpty() ? 0 : 1)
            + (stockState.isEmpty() ? 0 : 1)
            + (product.getText().toString().trim().isEmpty() ? 0 : 1);
    filterButton.setText(filters == 0 ? "Filtros" : "Filtros (" + filters + ")");
    String timestamp =
        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(new Date());
    summary.setText(items.size() + " productos · Actualizado " + timestamp);
    reportLines.clear();
    reportLines.add("Fecha: " + timestamp);
    reportLines.add("Categoría: " + (cat.isEmpty() ? "Todas" : cat));
    reportLines.add(
        "Producto: " + (product.getText().toString().isEmpty() ? "Todos" : product.getText()));
    reportLines.add("Estado: " + status.getSelectedItem());
    reportLines.add("Productos activos encontrados: " + items.size());
    reportLines.add(" ");
    results.removeAllViews();
    if (items.isEmpty()) {
      reportLines.add("No existen productos para los filtros seleccionados.");
      Ui.empty(
          results,
          R.drawable.ic_report,
          "Sin productos para estos filtros",
          "Prueba otra categoría, nombre o estado de stock.");
      return;
    }
    int critical = 0, zero = 0;
    for (ProductItem p : items)
      if (p.getStock() == 0) zero++;
      else if (p.getStock() <= p.getMinimumStock()) critical++;
    LinearLayout stats = Ui.card(results), row = Ui.row(this);
    stats.addView(row);
    metric(row, items.size() - critical - zero, "Disponibles", R.color.volcan_primary);
    metric(row, critical, "Críticos", R.color.volcan_warning);
    metric(row, zero, "Sin stock", R.color.volcan_danger);
    Ui.gap(results, 6);
    for (ProductItem p : items) {
      Ui.product(results, p, null);
      reportLines.add(p.getCode() + " — " + p.getName());
      reportLines.add("Categoría: " + p.getCategory());
      reportLines.add(
          "Actual: "
              + p.getStock()
              + " "
              + p.getUnit()
              + " | Mínimo: "
              + p.getMinimumStock()
              + " | "
              + p.getStockStatus());
      reportLines.add(" ");
    }
  }

  private void metric(LinearLayout row, int n, String label, int color) {
    LinearLayout p = Ui.column(this);
    row.addView(p, new LinearLayout.LayoutParams(0, -2, 1));
    p.addView(Ui.text(this, "" + n, 28, color, true));
    Ui.caption(p, label);
  }

  private void writePdf(Uri uri) {
    if (uri == null) return;
    if (exportLines == null) {
      message("Genera nuevamente el informe.");
      return;
    }
    PdfDocument document = new PdfDocument();
    try {
      Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
      paint.setColor(Color.BLACK);
      paint.setTextSize(11);
      List<String> wrapped = new ArrayList<>();
      for (String source : exportLines) {
        String rest = source;
        while (paint.measureText(rest) > 510) {
          int count = paint.breakText(rest, true, 510, null);
          int space = rest.lastIndexOf(' ', count);
          int cut = space > 0 ? space : Math.max(1, count);
          wrapped.add(rest.substring(0, cut));
          rest = rest.substring(cut).trim();
        }
        wrapped.add(rest);
      }
      int pageNumber = 0;
      for (int start = 0; start < wrapped.size(); start += 42) {
        PdfDocument.Page page =
            document.startPage(new PdfDocument.PageInfo.Builder(595, 842, ++pageNumber).create());
        Canvas canvas = page.getCanvas();
        paint.setColor(getColor(cl.santotomas.restaurantevolcan.R.color.volcan_primary_dark));
        canvas.drawRect(0, 0, 595, 86, paint);
        paint.setColor(Color.WHITE);
        paint.setTextSize(19);
        canvas.drawText("VOLCÁN · Informe de stock", 42, 39, paint);
        paint.setTextSize(10);
        canvas.drawText("Volcán Waffles & Café · Inventario registrado", 42, 62, paint);
        paint.setColor(Color.rgb(32, 55, 52));
        paint.setTextSize(11);
        int y = 117;
        for (int i = start; i < Math.min(start + 42, wrapped.size()); i++, y += 15)
          canvas.drawText(wrapped.get(i), 42, y, paint);
        canvas.drawText("Página " + pageNumber, 42, 810, paint);
        document.finishPage(page);
      }
      try (OutputStream stream = getContentResolver().openOutputStream(uri)) {
        if (stream == null) throw new IOException("Destino no disponible");
        document.writeTo(stream);
      }
      message("Informe PDF guardado.");
    } catch (IOException | RuntimeException e) {
      message("No se pudo guardar el PDF. Intenta en otra carpeta.");
    } finally {
      document.close();
    }
  }
}
