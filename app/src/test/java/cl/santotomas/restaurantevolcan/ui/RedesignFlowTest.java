package cl.santotomas.restaurantevolcan.ui;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.*;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;
import cl.santotomas.restaurantevolcan.R;
import cl.santotomas.restaurantevolcan.ui.dashboard.DashboardActivity;
import cl.santotomas.restaurantevolcan.ui.location.LocationActivity;
import cl.santotomas.restaurantevolcan.ui.login.LoginActivity;
import cl.santotomas.restaurantevolcan.ui.movements.MovementsActivity;
import cl.santotomas.restaurantevolcan.ui.products.*;
import cl.santotomas.restaurantevolcan.ui.reports.*;
import cl.santotomas.restaurantevolcan.ui.welcome.WelcomeActivity;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.Chip;
import com.google.android.material.textfield.TextInputLayout;
import java.io.*;
import java.lang.reflect.Field;
import java.time.Duration;
import java.util.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.*;
import org.robolectric.shadows.ShadowDialog;

/** Exercises real Activities and SQLite using Android native rendering, without a device. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-port-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class RedesignFlowTest {
  private ProductRepository repo;
  private final List<ActivityController<?>> controllers = new ArrayList<>();

  @Before
  public void setUp() throws Exception {
    resetRepository();
    RuntimeEnvironment.getApplication().deleteDatabase("volcan_bodega.db");
    repo = ProductRepository.getInstance(RuntimeEnvironment.getApplication());
    repo.getWritableDatabase();
  }

  @After
  public void tearDown() throws Exception {
    for (ActivityController<?> c : controllers) c.pause().stop().destroy();
    controllers.clear();
    resetRepository();
  }

  private void resetRepository() throws Exception {
    Field f = ProductRepository.class.getDeclaredField("instance");
    f.setAccessible(true);
    ProductRepository old = (ProductRepository) f.get(null);
    if (old != null) old.close();
    f.set(null, null);
  }

  private <T extends Activity> T launch(Class<T> type) {
    Intent i = new Intent(RuntimeEnvironment.getApplication(), type);
    i.putExtra(DashboardActivity.EXTRA_USERNAME, "admin");
    ActivityController<T> c = Robolectric.buildActivity(type, i).setup().visible();
    controllers.add(c);
    return c.get();
  }

  private static <T extends View> T find(View root, Class<T> type, String text) {
    if (type.isInstance(root)
        && root instanceof TextView
        && ((TextView) root).getText().toString().equals(text)) return type.cast(root);
    if (root instanceof ViewGroup) {
      ViewGroup g = (ViewGroup) root;
      for (int i = 0; i < g.getChildCount(); i++) {
        T v = find(g.getChildAt(i), type, text);
        if (v != null) return v;
      }
    }
    return null;
  }

  private static <T extends View> T first(View root, Class<T> type) {
    if (type.isInstance(root)) return type.cast(root);
    if (root instanceof ViewGroup) {
      ViewGroup g = (ViewGroup) root;
      for (int i = 0; i < g.getChildCount(); i++) {
        T v = first(g.getChildAt(i), type);
        if (v != null) return v;
      }
    }
    return null;
  }

  private static TextInputLayout input(View root, String hint) {
    if (root instanceof TextInputLayout
        && hint.equals(String.valueOf(((TextInputLayout) root).getHint())))
      return (TextInputLayout) root;
    if (root instanceof ViewGroup) {
      ViewGroup p = (ViewGroup) root;
      for (int i = 0; i < p.getChildCount(); i++) {
        TextInputLayout t = input(p.getChildAt(i), hint);
        if (t != null) return t;
      }
    }
    return null;
  }

  private static View decor(Activity a) {
    return a.getWindow().getDecorView();
  }

  private static void click(Activity a, String label) {
    View v = find(decor(a), TextView.class, label);
    assertNotNull("Missing action: " + label, v);
    assertTrue(v.performClick());
  }

  private void capture(Activity a, String name) throws IOException {
    shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(500));
    View v = decor(a);
    int
        w =
            Math.round(
                a.getResources().getConfiguration().screenWidthDp
                    * a.getResources().getDisplayMetrics().density),
        h =
            Math.round(
                a.getResources().getConfiguration().screenHeightDp
                    * a.getResources().getDisplayMetrics().density);
    v.measure(
        View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
        View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
    v.layout(0, 0, w, h);
    Bitmap image = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
    v.draw(new Canvas(image));
    File dir = new File("build/redesign-previews");
    assertTrue(dir.isDirectory() || dir.mkdirs());
    try (FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"))) {
      assertTrue(image.compress(Bitmap.CompressFormat.PNG, 100, out));
    }
    image.recycle();
  }

  @Test
  public void allModulesLaunchAndRender() throws Exception {
    repo.registerEntry("P001", 2, "admin");
    repo.registerExit("P002", 1, "admin");
    capture(launch(WelcomeActivity.class), "01-bienvenida");
    capture(launch(LoginActivity.class), "02-acceso");
    capture(launch(DashboardActivity.class), "03-inicio");
    capture(launch(ProductsActivity.class), "04-productos");
    capture(launch(MovementsActivity.class), "05-movimientos");
    capture(launch(ReportsActivity.class), "06-informes");
    capture(launch(HistoryActivity.class), "07-historial");
    capture(launch(LocationActivity.class), "08-ubicacion");
  }

  @Test
  public void loginValidatesAndPassesUserToDashboard() {
    LoginActivity a = launch(LoginActivity.class);
    click(a, "Iniciar sesión");
    assertNotNull(input(decor(a), "Usuario").getError());
    ((EditText) a.findViewById(R.id.editUsername)).setText("admin");
    ((EditText) a.findViewById(R.id.editPassword)).setText("admin123");
    click(a, "Iniciar sesión");
    shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1));
    Intent i = shadowOf(a).getNextStartedActivity();
    assertNotNull(i);
    assertEquals(DashboardActivity.class.getName(), i.getComponent().getClassName());
    assertEquals("admin", i.getStringExtra(DashboardActivity.EXTRA_USERNAME));
  }

  @Test
  public void searchUpdatesImmediatelyAndSurvivesRecreation() {
    ProductsActivity a = launch(ProductsActivity.class);
    EditText search = a.findViewById(R.id.searchProducts);
    search.setText("inexistente");
    assertNotNull(find(decor(a), TextView.class, "0 productos encontrados"));
    search.setText("harina");
    assertNotNull(find(decor(a), TextView.class, "1 productos encontrados"));
    ActivityController<?> controller = controllers.get(0);
    controller.recreate();
    Activity restored = controller.get();
    assertEquals(
        "harina", ((EditText) restored.findViewById(R.id.searchProducts)).getText().toString());
  }

  @Test
  public void productFormCreatesBarcodeAndPreservesHistoryWhenDisabled() {
    ProductsActivity a = launch(ProductsActivity.class);
    first(decor(a), MaterialToolbar.class).getMenu().performIdentifierAction(102, 0);
    shadowOf(Looper.getMainLooper()).idle();
    AlertDialog d = (AlertDialog) ShadowDialog.getLatestDialog();
    assertNotNull(d);
    View v = d.getWindow().getDecorView();
    input(v, "SKU *").getEditText().setText("TEST");
    input(v, "Nombre *").getEditText().setText("Café de prueba");
    input(v, "Unidad de medida *").getEditText().setText("bolsas");
    input(v, "Código de barras (opcional, único)").getEditText().setText("7801234567890");
    d.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
    ProductItem p = repo.findByBarcode("7801234567890");
    assertNotNull(p);
    repo.registerEntry("TEST", 2, "admin");
    repo.setAvailable("TEST", false);
    assertEquals(1, repo.getMovements("TEST", "admin", false).size());
    assertFalse(repo.findByBarcode("7801234567890").isAvailable());
  }

  @Test
  public void movementUpdatesStockAndRejectsInsufficientExit() {
    MovementsActivity a = launch(MovementsActivity.class);
    ((Spinner) a.findViewById(R.id.movementProduct)).setSelection(0);
    EditText q = a.findViewById(R.id.editQuantity);
    q.setText("3");
    click(a, "Registrar entrada");
    assertEquals(21, repo.getProducts().get(0).getStock());
    assertEquals("admin", repo.getRecentMovements().get(0).username);
    Chip exit = find(decor(a), Chip.class, "Salida de bodega");
    exit.setChecked(true);
    q.setText("22");
    click(a, "Registrar salida");
    assertEquals(21, repo.getProducts().get(0).getStock());
    assertNotNull(input(decor(a), "Cantidad").getError());
    assertEquals(1, repo.getRecentMovements().size());
  }

  @Test
  public void reportFiltersAndRestores() {
    ReportsActivity a = launch(ReportsActivity.class);
    click(a, "Filtros");
    input(decor(a), "Nombre o SKU").getEditText().setText("P003");
    click(a, "Aplicar filtros");
    assertNotNull(find(decor(a), TextView.class, "Filtros (1)"));
    assertNotNull(find(decor(a), TextView.class, "Salsa de chocolate"));
    assertNull(find(decor(a), TextView.class, "Harina pastelera"));
    controllers.get(0).recreate();
    assertEquals(
        "P003",
        input(decor(controllers.get(0).get()), "Nombre o SKU").getEditText().getText().toString());
  }

  @Test
  public void mapsOpensConfiguredAddressWithoutLocationPermission() {
    LocationActivity a = launch(LocationActivity.class);
    click(a, "Ver local en Google Maps");
    Intent i = shadowOf(a).getNextStartedActivity();
    assertEquals(Intent.ACTION_VIEW, i.getAction());
    assertEquals(LocationActivity.COMPANY_ADDRESS, i.getData().getQueryParameter("query"));
    assertEquals("/maps/search/", i.getData().getPath());
  }

  @Test
  public void bottomNavigationPreservesCurrentUser() {
    DashboardActivity a = launch(DashboardActivity.class);
    com.google.android.material.bottomnavigation.BottomNavigationView n =
        first(decor(a), com.google.android.material.bottomnavigation.BottomNavigationView.class);
    n.setSelectedItemId(R.id.navMovements);
    Intent i = shadowOf(a).getNextStartedActivity();
    assertEquals(MovementsActivity.class.getName(), i.getComponent().getClassName());
    assertEquals("admin", i.getStringExtra(DashboardActivity.EXTRA_USERNAME));
  }

  @Test
  @Config(qualifiers = "w360dp-h800dp-port-night-xhdpi")
  public void darkThemeRendersAndProductNameRemainsReadable() throws Exception {
    ProductsActivity a = launch(ProductsActivity.class);
    assertNotEquals(a.getColor(R.color.volcan_surface), a.getColor(R.color.volcan_text_primary));
    capture(a, "09-productos-oscuro");
  }

  @Test
  public void returningToMovementsIncludesNewCatalogProducts() {
    MovementsActivity a = launch(MovementsActivity.class);
    Spinner picker = a.findViewById(R.id.movementProduct);
    int before = picker.getCount();
    repo.saveProduct(new ProductItem("NEW", "Nuevo insumo", "", "Frutas", "kg", 3, true), true);
    controllers.get(0).pause().resume();
    assertEquals(before + 1, picker.getCount());
  }

  @Test
  public void movementDraftSurvivesRotation() {
    MovementsActivity a = launch(MovementsActivity.class);
    find(decor(a), Chip.class, "Salida de bodega").setChecked(true);
    ((EditText) a.findViewById(R.id.editQuantity)).setText("2");
    controllers.get(0).recreate();
    Activity restored = controllers.get(0).get();
    assertEquals("2", ((EditText) restored.findViewById(R.id.editQuantity)).getText().toString());
    assertTrue(find(decor(restored), Chip.class, "Salida de bodega").isChecked());
  }

  @Test
  public void pdfPickerUsesFilteredSnapshotAndSurvivesRotation() throws Exception {
    ReportsActivity a = launch(ReportsActivity.class);
    click(a, "Filtros");
    input(decor(a), "Nombre o SKU").getEditText().setText("P003");
    click(a, "Aplicar filtros");
    click(a, "Guardar PDF");
    Intent picker = shadowOf(a).getNextStartedActivity();
    assertEquals(Intent.ACTION_CREATE_DOCUMENT, picker.getAction());
    assertEquals("application/pdf", picker.getType());
    Field pending = ReportsActivity.class.getDeclaredField("exportLines");
    pending.setAccessible(true);
    List<?> snapshot = (List<?>) pending.get(a);
    assertTrue(snapshot.toString().contains("Salsa de chocolate"));
    assertFalse(snapshot.toString().contains("Harina pastelera"));
    controllers.get(0).recreate();
    assertEquals(snapshot, pending.get(controllers.get(0).get()));
  }
}
