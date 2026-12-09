package cl.santotomas.restaurantevolcan.ui.common;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.text.InputType;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import cl.santotomas.restaurantevolcan.R;
import cl.santotomas.restaurantevolcan.ui.dashboard.DashboardActivity;
import cl.santotomas.restaurantevolcan.ui.movements.MovementsActivity;
import cl.santotomas.restaurantevolcan.ui.products.ProductsActivity;
import cl.santotomas.restaurantevolcan.ui.reports.ReportsActivity;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.snackbar.Snackbar;

/** Shared chrome and navigation that preserves the current user's intent extras. */
public abstract class Screen extends AppCompatActivity {
  protected LinearLayout body, root;
  protected MaterialToolbar toolbar;
  protected BottomNavigationView navigation;
  protected ScrollView scroll;

  protected void screen(String title) {
    screen(title, "", true, 0);
  }

  protected void screen(String title, String subtitle, boolean back, int tab) {
    root = Ui.column(this);
    root.setBackgroundColor(getColor(R.color.volcan_background));
    toolbar = new MaterialToolbar(this);
    toolbar.setTitle(title);
    toolbar.setTitleTextColor(getColor(R.color.volcan_text_primary));
    toolbar.setBackgroundColor(getColor(R.color.volcan_surface));
    if (back) {
      toolbar.setNavigationIcon(R.drawable.ic_back);
      toolbar.setNavigationContentDescription("Volver");
      toolbar.setNavigationOnClickListener(v -> finish());
    }
    root.addView(toolbar, new LinearLayout.LayoutParams(-1, Ui.dp(this, 64)));
    scroll = new ScrollView(this);
    scroll.setFillViewport(true);
    scroll.setClipToPadding(false);
    body = Ui.column(this);
    int pad = Ui.dp(this, 20);
    body.setPadding(pad, pad, pad, pad);
    scroll.addView(body);
    root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
    if (!subtitle.isEmpty()) {
      Ui.caption(body, subtitle);
      Ui.gap(body, 18);
    }
    if (tab > 0) {
      navigation = new BottomNavigationView(this);
      navigation.setBackgroundColor(getColor(R.color.volcan_surface));
      navigation.setElevation(Ui.dp(this, 4));
      navigation.getMenu().add(0, R.id.navHome, 0, "Inicio").setIcon(R.drawable.ic_home);
      navigation
          .getMenu()
          .add(0, R.id.navProducts, 1, "Productos")
          .setIcon(R.drawable.ic_inventory);
      navigation
          .getMenu()
          .add(0, R.id.navMovements, 2, "Movimientos")
          .setIcon(R.drawable.ic_movement);
      navigation.getMenu().add(0, R.id.navReports, 3, "Informes").setIcon(R.drawable.ic_report);
      navigation.setLabelVisibilityMode(
          com.google.android.material.navigation.NavigationBarView.LABEL_VISIBILITY_LABELED);
      ColorStateList colors =
          new ColorStateList(
              new int[][] {new int[] {android.R.attr.state_checked}, new int[] {}},
              new int[] {
                getColor(R.color.volcan_primary), getColor(R.color.volcan_text_secondary)
              });
      navigation.setItemIconTintList(colors);
      navigation.setItemTextColor(colors);
      navigation.setItemActiveIndicatorColor(ColorStateList.valueOf(getColor(R.color.volcan_soft)));
      navigation.setSelectedItemId(navigation.getMenu().getItem(tab - 1).getItemId());
      navigation.setOnItemSelectedListener(
          item -> {
            if (item.getItemId() == navigation.getMenu().getItem(tab - 1).getItemId()) return true;
            Class<?> dest =
                item.getItemId() == R.id.navHome
                    ? DashboardActivity.class
                    : item.getItemId() == R.id.navProducts
                        ? ProductsActivity.class
                        : item.getItemId() == R.id.navMovements
                            ? MovementsActivity.class
                            : ReportsActivity.class;
            navigate(dest);
            return false;
          });
      root.addView(navigation);
    }
    setContentView(root);
    getWindow().setStatusBarColor(getColor(R.color.volcan_surface));
    getWindow().setNavigationBarColor(getColor(R.color.volcan_surface));
    boolean dark =
        (getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
            == android.content.res.Configuration.UI_MODE_NIGHT_YES;
    androidx.core.view.WindowInsetsControllerCompat insets =
        new androidx.core.view.WindowInsetsControllerCompat(getWindow(), root);
    insets.setAppearanceLightStatusBars(!dark);
    insets.setAppearanceLightNavigationBars(!dark);
  }

  @Override
  protected void onResume() {
    super.onResume();
    if (toolbar != null) {
      int color = getColor(R.color.volcan_text_primary);
      toolbar.setNavigationIconTint(color);
      if (toolbar.getOverflowIcon() != null)
        androidx.core.graphics.drawable.DrawableCompat.setTint(
            toolbar.getOverflowIcon().mutate(), color);
      for (int i = 0; i < toolbar.getMenu().size(); i++)
        if (toolbar.getMenu().getItem(i).getIcon() != null)
          androidx.core.graphics.drawable.DrawableCompat.setTint(
              toolbar.getMenu().getItem(i).getIcon().mutate(), color);
    }
  }

  protected void fixedContent() {
    scroll.removeView(body);
    int position = root.indexOfChild(scroll);
    root.removeView(scroll);
    root.addView(body, position, new LinearLayout.LayoutParams(-1, 0, 1));
  }

  protected void navigate(Class<?> screen) {
    Intent i = new Intent(this, screen);
    if (getIntent().getExtras() != null) i.putExtras(getIntent().getExtras());
    i.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
    startActivity(i);
  }

  protected TextView text(String value) {
    TextView v = Ui.caption(body, value);
    Ui.gap(body, 8);
    return v;
  }

  protected EditText field(String hint, boolean number) {
    return Ui.input(
            body, hint, "", number ? InputType.TYPE_CLASS_NUMBER : InputType.TYPE_CLASS_TEXT)
        .getEditText();
  }

  protected Spinner spinner(String label, java.util.List<String> values) {
    return Ui.spinner(body, label, values);
  }

  protected Button button(String label, android.view.View.OnClickListener action) {
    return Ui.button(body, label, 0, true, action);
  }

  protected void message(String value) {
    Snackbar.make(root, value, Snackbar.LENGTH_LONG).show();
  }
}
