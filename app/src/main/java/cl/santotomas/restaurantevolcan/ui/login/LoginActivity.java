package cl.santotomas.restaurantevolcan.ui.login;

import android.content.Intent;
import android.os.*;
import android.text.InputType;
import android.view.View;
import android.view.inputmethod.*;
import android.widget.*;
import cl.santotomas.restaurantevolcan.R;
import cl.santotomas.restaurantevolcan.ui.common.*;
import cl.santotomas.restaurantevolcan.ui.dashboard.DashboardActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.textfield.TextInputLayout;

public class LoginActivity extends Screen {
  private TextInputLayout user, password;
  private MaterialButton login;
  private ProgressBar progress;
  private final Handler handler = new Handler(Looper.getMainLooper());

  @Override
  protected void onCreate(Bundle state) {
    super.onCreate(state);
    screen("Acceso a la bodega", "", true, 0);
    Ui.gap(body, 28);
    body.addView(Ui.icon(this, R.drawable.ic_volcano, R.color.volcan_primary, 60));
    Ui.gap(body, 20);
    body.addView(Ui.text(this, "Qué bueno verte.", 30, R.color.volcan_text_primary, true));
    Ui.gap(body, 8);
    Ui.caption(body, "Ingresa para continuar con el control de tus insumos.");
    Ui.gap(body, 20);
    LinearLayout form = Ui.card(body);
    user = Ui.input(form, "Usuario", "", InputType.TYPE_CLASS_TEXT);
    user.getEditText().setId(R.id.editUsername);
    user.getEditText().setImeOptions(EditorInfo.IME_ACTION_NEXT);
    password =
        Ui.input(
            form,
            "Contraseña",
            "",
            InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
    password.getEditText().setId(R.id.editPassword);
    password.setEndIconMode(TextInputLayout.END_ICON_PASSWORD_TOGGLE);
    password.getEditText().setImeOptions(EditorInfo.IME_ACTION_DONE);
    MaterialCheckBox demo = new MaterialCheckBox(this);
    demo.setText("Completar acceso de demostración");
    form.addView(demo);
    demo.setOnCheckedChangeListener(
        (v, checked) -> {
          user.getEditText().setText(checked ? "admin" : "");
          password.getEditText().setText(checked ? "admin123" : "");
        });
    login = Ui.button(form, "Iniciar sesión", R.drawable.ic_arrow, true, v -> validate());
    progress = new ProgressBar(this);
    progress.setVisibility(View.GONE);
    form.addView(progress, new LinearLayout.LayoutParams(-1, Ui.dp(this, 36)));
    Ui.gap(form, 12);
    Ui.caption(form, "Acceso de demostración: admin / admin123");
    password
        .getEditText()
        .setOnEditorActionListener(
            (v, a, e) -> {
              if (a == EditorInfo.IME_ACTION_DONE) {
                validate();
                return true;
              }
              return false;
            });
  }

  private void validate() {
    if (!login.isEnabled()) return;
    user.setError(null);
    password.setError(null);
    String u = user.getEditText().getText().toString().trim(),
        p = password.getEditText().getText().toString();
    if (u.isEmpty()) {
      user.setError("Ingresa tu usuario");
      user.getEditText().requestFocus();
      return;
    }
    if (p.isEmpty()) {
      password.setError("Ingresa tu contraseña");
      password.getEditText().requestFocus();
      return;
    }
    ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE))
        .hideSoftInputFromWindow(root.getWindowToken(), 0);
    login.setEnabled(false);
    progress.setVisibility(View.VISIBLE);
    handler.postDelayed(
        () -> {
          login.setEnabled(true);
          progress.setVisibility(View.GONE);
          if ("admin".equals(u) && "admin123".equals(p)) {
            Intent i = new Intent(this, DashboardActivity.class);
            i.putExtra(DashboardActivity.EXTRA_USERNAME, u);
            i.putExtra(DashboardActivity.EXTRA_FULL_NAME, "Administrador de Bodega");
            i.putExtra(DashboardActivity.EXTRA_ROLE_NAME, "Administrador");
            startActivity(i);
            finish();
          } else {
            password.setError("Revisa el usuario y la contraseña");
            password.getEditText().requestFocus();
          }
        },
        300);
  }

  @Override
  protected void onDestroy() {
    handler.removeCallbacksAndMessages(null);
    super.onDestroy();
  }
}
