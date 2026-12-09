package cl.santotomas.restaurantevolcan.ui.products;

import android.view.ViewGroup;
import android.widget.LinearLayout;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import cl.santotomas.restaurantevolcan.ui.common.Ui;
import java.util.List;

public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.Holder> {
  private final List<ProductItem> items;
  private final OnProductClickListener listener;

  public interface OnProductClickListener {
    void onProductClick(ProductItem item);
  }

  public ProductAdapter(List<ProductItem> items, OnProductClickListener listener) {
    this.items = items;
    this.listener = listener;
  }

  @NonNull
  @Override
  public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
    LinearLayout p = Ui.column(parent.getContext());
    p.setLayoutParams(new RecyclerView.LayoutParams(-1, -2));
    return new Holder(p);
  }

  @Override
  public void onBindViewHolder(@NonNull Holder h, int position) {
    ProductItem p = items.get(position);
    h.content.removeAllViews();
    Ui.product(h.content, p, v -> listener.onProductClick(p));
  }

  @Override
  public int getItemCount() {
    return items.size();
  }

  static class Holder extends RecyclerView.ViewHolder {
    final LinearLayout content;

    Holder(LinearLayout p) {
      super(p);
      content = p;
    }
  }
}
