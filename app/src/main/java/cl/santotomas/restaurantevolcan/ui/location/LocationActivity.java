package cl.santotomas.restaurantevolcan.ui.location;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.LocationManager;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;
import cl.santotomas.restaurantevolcan.R;
import cl.santotomas.restaurantevolcan.ui.common.Screen;
import cl.santotomas.restaurantevolcan.ui.common.Ui;

/** Uses a fixed company address and a one-shot foreground location request. */
public class LocationActivity extends Screen {
  public static final String COMPANY_ADDRESS = "Arauco 126, 1400099 Ovalle, Coquimbo, Chile";
  private TextView current;
  private android.widget.ProgressBar locationProgress;
  private android.widget.Button locateAction, routeAction;
  private LocationManager manager;
  private CancellationSignal cancellation;
  private final Handler handler = new Handler(Looper.getMainLooper());
  private boolean routeRequested;
  private final Runnable timeout =
      () -> {
        cancelRequest();
        current.setText(
            "No se pudo obtener la ubicación. Comprueba el GPS e intenta al aire libre.");
      };
  private final ActivityResultLauncher<String[]> permissions =
      registerForActivityResult(
          new ActivityResultContracts.RequestMultiplePermissions(),
          result -> {
            if (hasLocationPermission()) locate();
            else {
              current.setText("Ubicación no autorizada. El mapa de la empresa sigue disponible.");
              new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                  .setMessage(
                      "Puedes autorizar ubicación en Ajustes de la aplicación o continuar viendo el"
                          + " local.")
                  .setPositiveButton(
                      "Ajustes",
                      (d, w) ->
                          startActivity(
                              new Intent(
                                  Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                  Uri.parse("package:" + getPackageName()))))
                  .setNegativeButton("Cerrar", null)
                  .show();
            }
          });

  @Override
  public void onCreate(Bundle state) {
    super.onCreate(state);
    screen("Ubicación del local", "Volcán Waffles & Café · Ovalle", true, 0);
    LinearLayout place = Ui.card(body);
    place.addView(Ui.icon(this, R.drawable.ic_pin, R.color.volcan_primary, 48));
    Ui.gap(place, 16);
    Ui.title(place, "Estamos en Arauco 126");
    Ui.gap(place, 8);
    Ui.caption(place, "Ovalle, Coquimbo, Chile");
    Ui.button(
        place,
        "Ver local en Google Maps",
        R.drawable.ic_pin,
        true,
        v ->
            open(
                new Uri.Builder()
                    .scheme("https")
                    .authority("www.google.com")
                    .path("/maps/search/")
                    .appendQueryParameter("api", "1")
                    .appendQueryParameter("query", COMPANY_ADDRESS)
                    .build()));
    Ui.gap(body, 12);
    LinearLayout location = Ui.card(body);
    Ui.title(location, "Tu punto de partida");
    Ui.gap(location, 8);
    current = Ui.caption(location, "Obtén tu posición para consultar cómo llegar al local.");
    locationProgress = new android.widget.ProgressBar(this);
    locationProgress.setVisibility(android.view.View.GONE);
    location.addView(locationProgress, new LinearLayout.LayoutParams(-1, Ui.dp(this, 40)));
    locateAction =
        Ui.button(
            location,
            "Obtener mi ubicación",
            R.drawable.ic_pin,
            false,
            v -> requestLocation(false));
    routeAction =
        Ui.button(
            location,
            "Cómo llegar a Volcán",
            R.drawable.ic_arrow,
            true,
            v -> requestLocation(true));
    Ui.gap(body, 8);
    Ui.caption(
        body,
        "La ubicación se solicita solo cuando la necesitas y no se guarda. El mapa y la ruta se"
            + " abren en Google Maps o en el navegador.");
    manager = (LocationManager) getSystemService(LOCATION_SERVICE);
    if (state != null) routeRequested = state.getBoolean("route");
  }

  @Override
  protected void onSaveInstanceState(Bundle state) {
    super.onSaveInstanceState(state);
    state.putBoolean("route", routeRequested);
  }

  private boolean hasLocationPermission() {
    return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            == PackageManager.PERMISSION_GRANTED
        || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
            == PackageManager.PERMISSION_GRANTED;
  }

  private void requestLocation(boolean route) {
    routeRequested = route;
    if (hasLocationPermission()) locate();
    else
      permissions.launch(
          new String[] {
            Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION
          });
  }

  private void locate() {
    cancelRequest();
    boolean precise =
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            == PackageManager.PERMISSION_GRANTED;
    String provider =
        precise && manager.isProviderEnabled(LocationManager.GPS_PROVIDER)
            ? LocationManager.GPS_PROVIDER
            : LocationManager.NETWORK_PROVIDER;
    if (!manager.isLocationEnabled() || !manager.isProviderEnabled(provider)) {
      current.setText("Activa los servicios de ubicación para obtener tu posición.");
      new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
          .setMessage("Activa la ubicación y vuelve a pulsar el botón.")
          .setPositiveButton(
              "Activar ubicación",
              (d, w) -> startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)))
          .setNegativeButton("Cerrar", null)
          .show();
      return;
    }
    current.setText("Obteniendo ubicación actual…");
    busy(true);
    CancellationSignal signal = new CancellationSignal();
    cancellation = signal;
    handler.postDelayed(timeout, 25000);
    try {
      manager.getCurrentLocation(
          provider,
          signal,
          getMainExecutor(),
          location -> {
            if (signal != cancellation || signal.isCanceled()) return;
            handler.removeCallbacks(timeout);
            cancellation = null;
            busy(false);
            if (location == null) {
              current.setText("Ubicación no disponible. Intenta nuevamente.");
              return;
            }
            String origin = location.getLatitude() + "," + location.getLongitude();
            current.setText(
                "Latitud: "
                    + location.getLatitude()
                    + "\nLongitud: "
                    + location.getLongitude()
                    + "\nPrecisión aproximada: "
                    + Math.round(location.getAccuracy())
                    + " m");
            if (routeRequested)
              open(
                  new Uri.Builder()
                      .scheme("https")
                      .authority("www.google.com")
                      .path("/maps/dir/")
                      .appendQueryParameter("api", "1")
                      .appendQueryParameter("origin", origin)
                      .appendQueryParameter("destination", COMPANY_ADDRESS)
                      .appendQueryParameter("travelmode", "driving")
                      .build());
          });
    } catch (SecurityException | IllegalArgumentException e) {
      cancelRequest();
      current.setText("No se pudo acceder a la ubicación. Revisa permisos y servicios.");
    }
  }

  private void open(Uri uri) {
    try {
      startActivity(new Intent(Intent.ACTION_VIEW, uri));
    } catch (ActivityNotFoundException e) {
      message("Instala Google Maps o un navegador para abrir el mapa.");
    }
  }

  private void busy(boolean value) {
    if (locationProgress != null) {
      locationProgress.setVisibility(value ? android.view.View.VISIBLE : android.view.View.GONE);
      locateAction.setEnabled(!value);
      routeAction.setEnabled(!value);
    }
  }

  private void cancelRequest() {
    busy(false);
    handler.removeCallbacks(timeout);
    if (cancellation != null) {
      cancellation.cancel();
      cancellation = null;
    }
  }

  @Override
  protected void onStop() {
    super.onStop();
    if (cancellation != null) {
      cancelRequest();
      current.setText("Consulta interrumpida. Pulsa nuevamente para obtener tu ubicación.");
    }
  }
}
