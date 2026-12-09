package cl.santotomas.restaurantevolcan.ui.common;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import cl.santotomas.restaurantevolcan.R;
import cl.santotomas.restaurantevolcan.ui.products.ProductItem;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/** Shared native components, with dp dimensions, sp typography and semantic colors. */
public final class Ui {
  private Ui() {}

  public static int dp(Context c, float n) {
    return Math.round(n * c.getResources().getDisplayMetrics().density);
  }

  public static LinearLayout column(Context c) {
    LinearLayout v = new LinearLayout(c);
    v.setOrientation(LinearLayout.VERTICAL);
    return v;
  }

  public static LinearLayout row(Context c) {
    LinearLayout v = new LinearLayout(c);
    v.setGravity(Gravity.CENTER_VERTICAL);
    return v;
  }

  public static LinearLayout.LayoutParams match() {
    return new LinearLayout.LayoutParams(-1, -2);
  }

  public static void gap(LinearLayout p, int n) {
    p.addView(new View(p.getContext()), new LinearLayout.LayoutParams(1, dp(p.getContext(), n)));
  }

  public static TextView text(Context c, String value, int size, int color, boolean bold) {
    TextView v = new TextView(c);
    v.setText(value);
    v.setTextSize(size);
    v.setTextColor(c.getColor(color));
    v.setFontFeatureSettings("tnum");
    v.setLineSpacing(dp(c, 2), 1);
    if (bold) v.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
    return v;
  }

  public static TextView title(LinearLayout p, String s) {
    TextView v = text(p.getContext(), s, 21, R.color.volcan_text_primary, true);
    p.addView(v);
    return v;
  }

  public static TextView caption(LinearLayout p, String s) {
    TextView v = text(p.getContext(), s, 14, R.color.volcan_text_secondary, false);
    p.addView(v);
    return v;
  }

  public static GradientDrawable background(Context c, int color, int radius, boolean border) {
    GradientDrawable b = new GradientDrawable();
    b.setColor(c.getColor(color));
    b.setCornerRadius(dp(c, radius));
    if (border) b.setStroke(dp(c, 1), c.getColor(R.color.volcan_border));
    return b;
  }

  public static LinearLayout card(LinearLayout parent) {
    Context c = parent.getContext();
    MaterialCardView card = new MaterialCardView(c);
    card.setRadius(dp(c, 20));
    card.setCardElevation(0);
    card.setStrokeWidth(dp(c, 1));
    card.setStrokeColor(c.getColor(R.color.volcan_border));
    card.setCardBackgroundColor(c.getColor(R.color.volcan_surface));
    LinearLayout p = column(c);
    p.setPadding(dp(c, 18), dp(c, 18), dp(c, 18), dp(c, 18));
    card.addView(p);
    LinearLayout.LayoutParams lp = match();
    lp.bottomMargin = dp(c, 12);
    parent.addView(card, lp);
    return p;
  }

  public static ImageView icon(Context c, int drawable, int color, int size) {
    ImageView v = new ImageView(c);
    v.setImageResource(drawable);
    v.setImageTintList(ColorStateList.valueOf(c.getColor(color)));
    v.setLayoutParams(new LinearLayout.LayoutParams(dp(c, size), dp(c, size)));
    v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    return v;
  }

  public static MaterialButton button(
      LinearLayout p, String title, int icon, boolean primary, View.OnClickListener click) {
    Context c = p.getContext();
    MaterialButton b = new MaterialButton(c);
    b.setText(title);
    b.setAllCaps(false);
    b.setLetterSpacing(0);
    b.setTextSize(15);
    b.setMinHeight(dp(c, 52));
    b.setMinimumHeight(dp(c, 52));
    b.setInsetTop(0);
    b.setInsetBottom(0);
    b.setCornerRadius(dp(c, 14));
    b.setElevation(0);
    int[][] enabled = {new int[] {android.R.attr.state_enabled}, new int[] {}};
    b.setTextColor(
        new ColorStateList(
            enabled,
            new int[] {
              c.getColor(primary ? R.color.volcan_on_primary : R.color.volcan_primary),
              c.getColor(R.color.volcan_text_secondary)
            }));
    b.setBackgroundTintList(
        new ColorStateList(
            enabled,
            new int[] {
              c.getColor(primary ? R.color.volcan_primary : R.color.volcan_soft),
              c.getColor(R.color.volcan_border)
            }));
    if (icon != 0) {
      b.setIconResource(icon);
      b.setIconTint(
          ColorStateList.valueOf(
              c.getColor(primary ? R.color.volcan_on_primary : R.color.volcan_primary)));
      b.setIconSize(dp(c, 20));
    }
    LinearLayout.LayoutParams lp = match();
    lp.topMargin = dp(c, 10);
    p.addView(b, lp);
    b.setOnClickListener(click);
    return b;
  }

  public static TextInputLayout input(LinearLayout p, String label, String value, int type) {
    Context c = p.getContext();
    TextInputLayout box =
        new TextInputLayout(c, null, com.google.android.material.R.attr.textInputStyle);
    box.setHint(label);
    box.setBoxBackgroundMode(TextInputLayout.BOX_BACKGROUND_OUTLINE);
    box.setBoxBackgroundColor(c.getColor(R.color.volcan_surface));
    box.setBoxCornerRadii(dp(c, 12), dp(c, 12), dp(c, 12), dp(c, 12));
    TextInputEditText edit = new TextInputEditText(box.getContext());
    edit.setTextSize(16);
    edit.setTextColor(c.getColor(R.color.volcan_text_primary));
    edit.setInputType(type);
    edit.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
    edit.setBackground(null);
    edit.setSingleLine(true);
    edit.setText(value);
    edit.setMinHeight(dp(c, 56));
    edit.setPadding(dp(c, 16), dp(c, 16), dp(c, 16), dp(c, 16));
    box.addView(edit, new LinearLayout.LayoutParams(-1, -2));
    LinearLayout.LayoutParams lp = match();
    lp.topMargin = dp(c, 12);
    p.addView(box, lp);
    return box;
  }

  public static Spinner spinner(LinearLayout p, String label, java.util.List<String> values) {
    Context c = p.getContext();
    gap(p, 12);
    caption(p, label);
    gap(p, 6);
    Spinner v = new Spinner(c, Spinner.MODE_DROPDOWN);
    v.setBackground(background(c, R.color.volcan_surface, 12, true));
    v.setPadding(dp(c, 4), 0, dp(c, 8), 0);
    ArrayAdapter<String> a = new ArrayAdapter<>(c, R.layout.item_spinner, values);
    a.setDropDownViewResource(R.layout.item_spinner_dropdown);
    v.setAdapter(a);
    p.addView(v, new LinearLayout.LayoutParams(-1, -2));
    v.setMinimumHeight(dp(c, 56));
    return v;
  }

  public static TextView badge(Context c, String s, int color, int bg) {
    TextView v = text(c, s, 12, color, true);
    v.setPadding(dp(c, 10), dp(c, 6), dp(c, 10), dp(c, 6));
    v.setBackground(background(c, bg, 9, false));
    return v;
  }

  public static void empty(LinearLayout parent, int icon, String title, String message) {
    LinearLayout p = column(parent.getContext());
    p.setGravity(Gravity.CENTER);
    int pad = dp(p.getContext(), 24);
    p.setPadding(pad, pad, pad, pad);
    p.addView(icon(p.getContext(), icon, R.color.volcan_text_secondary, 36));
    gap(p, 12);
    TextView t = text(p.getContext(), title, 18, R.color.volcan_text_primary, true);
    t.setGravity(Gravity.CENTER);
    p.addView(t);
    gap(p, 8);
    TextView d = text(p.getContext(), message, 14, R.color.volcan_text_secondary, false);
    d.setGravity(Gravity.CENTER);
    p.addView(d);
    parent.addView(p, match());
  }

  public static void module(
      LinearLayout p, int icon, String label, String detail, View.OnClickListener click) {
    Context c = p.getContext();
    LinearLayout content = card(p), r = row(c);
    content.addView(r);
    ImageView image = icon(c, icon, R.color.volcan_primary, 44);
    image.setPadding(dp(c, 10), dp(c, 10), dp(c, 10), dp(c, 10));
    image.setBackground(background(c, R.color.volcan_soft, 14, false));
    r.addView(image);
    LinearLayout labels = column(c);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
    lp.setMarginStart(dp(c, 14));
    r.addView(labels, lp);
    labels.addView(text(c, label, 16, R.color.volcan_text_primary, true));
    gap(labels, 3);
    caption(labels, detail);
    r.addView(icon(c, R.drawable.ic_chevron, R.color.volcan_text_secondary, 20));
    View target = (View) content.getParent();
    target.setClickable(true);
    target.setFocusable(true);
    target.setContentDescription(label + ". " + detail);
    target.setOnClickListener(click);
    android.util.TypedValue value = new android.util.TypedValue();
    c.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, value, true);
    target.setForeground(androidx.core.content.ContextCompat.getDrawable(c, value.resourceId));
  }

  public static int statusColor(ProductItem p) {
    return !p.isAvailable()
        ? R.color.volcan_text_secondary
        : p.getStock() == 0
            ? R.color.volcan_danger
            : p.getStock() <= p.getMinimumStock() ? R.color.volcan_warning : R.color.volcan_success;
  }

  public static int statusBackground(ProductItem p) {
    return !p.isAvailable()
        ? R.color.volcan_background
        : p.getStock() == 0
            ? R.color.volcan_danger_soft
            : p.getStock() <= p.getMinimumStock()
                ? R.color.volcan_warning_soft
                : R.color.volcan_soft;
  }

  public static LinearLayout product(
      LinearLayout parent, ProductItem item, View.OnClickListener click) {
    Context c = parent.getContext();
    LinearLayout p = card(parent), r = row(c);
    p.addView(r);
    LinearLayout labels = column(c);
    r.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
    labels.addView(text(c, item.getName(), 17, R.color.volcan_text_primary, true));
    gap(labels, 4);
    caption(labels, item.getCode() + " · " + item.getCategory());
    r.addView(
        badge(
            c,
            item.isAvailable() ? item.getStockStatus() : "Inactivo",
            statusColor(item),
            statusBackground(item)));
    gap(p, 15);
    LinearLayout stock = row(c);
    p.addView(stock);
    stock.addView(
        text(c, item.getStock() + " " + item.getUnit(), 24, R.color.volcan_text_primary, true));
    TextView min =
        text(c, "Mínimo " + item.getMinimumStock(), 13, R.color.volcan_text_secondary, false);
    min.setGravity(Gravity.END);
    stock.addView(min, new LinearLayout.LayoutParams(0, -2, 1));
    if (click != null) {
      View target = (View) p.getParent();
      target.setOnClickListener(click);
      target.setClickable(true);
      target.setFocusable(true);
      target.setContentDescription(
          item.getName()
              + ", "
              + item.getStock()
              + " "
              + item.getUnit()
              + ", "
              + (item.isAvailable() ? item.getStockStatus() : "inactivo")
              + ". Abrir opciones");
    }
    return p;
  }

  public static void movement(
      LinearLayout parent,
      cl.santotomas.restaurantevolcan.ui.products.ProductRepository.StockMovement m) {
    Context c = parent.getContext();
    boolean entry = "ENTRADA".equalsIgnoreCase(m.type);
    LinearLayout p = card(parent), r = row(c);
    p.addView(r);
    r.addView(
        icon(
            c,
            entry ? R.drawable.ic_entry : R.drawable.ic_exit,
            entry ? R.color.volcan_primary : R.color.volcan_secondary,
            28));
    TextView name = text(c, m.productName, 16, R.color.volcan_text_primary, true);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
    lp.setMarginStart(dp(c, 12));
    r.addView(name, lp);
    r.addView(
        badge(
            c,
            (entry ? "+" : "−") + m.quantity + " " + m.unit,
            entry ? R.color.volcan_primary : R.color.volcan_warning,
            entry ? R.color.volcan_soft : R.color.volcan_warning_soft));
    gap(p, 10);
    caption(p, (entry ? "Entrada" : "Salida") + " · " + m.username);
    caption(
        p,
        java.text.DateFormat.getDateTimeInstance(
                java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT)
            .format(new java.util.Date(m.registeredAt)));
  }
}
