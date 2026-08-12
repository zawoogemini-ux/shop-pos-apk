package com.example.ui.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.example.data.Product;
import com.example.viewmodel.PosViewModel;
import com.example.utils.LocalImageLoader;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.ProductViewHolder> {

    public interface OnProductClickListener {
        void onAddToCart(Product product);
        void onDelete(Product product);
    }

    private List<Product> products = new ArrayList<>();
    private final OnProductClickListener listener;

    public ProductAdapter(OnProductClickListener listener) {
        this.listener = listener;
    }

    public void setProducts(List<Product> products) {
        this.products = products != null ? products : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ProductViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_product, parent, false);
        return new ProductViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ProductViewHolder holder, int position) {
        Product product = products.get(position);
        LocalImageLoader.loadThumbnail(holder.ivThumbnail, product.getImagePath());

        holder.tvName.setText(product.getName());
        holder.tvCategory.setText(product.getCategory() + " • " + product.getLocation());
        holder.tvPrice.setText(PosViewModel.formatMoney(product.getSellingPrice()));

        boolean isLowStock = product.getStockQuantity() <= product.getMinStockLevel();
        if (isLowStock) {
            holder.tvStock.setText("လက်ကျန်: " + product.getStockQuantity() + " (သတိပေး!)");
            holder.tvStock.setTextColor(holder.itemView.getContext().getResources().getColor(R.color.red));
            holder.tvLowStockBadge.setVisibility(View.VISIBLE);
            holder.tvLowStockBadge.setText("⚠️ လက်ကျန် နည်းနေသည် (သတ်မှတ်ချက်: " + product.getMinStockLevel() + " သာ)");
            if (holder.cardItem != null) {
                holder.cardItem.setCardBackgroundColor(holder.itemView.getContext().getResources().getColor(R.color.warning_bg));
            }
        } else {
            holder.tvStock.setText("လက်ကျန်: " + product.getStockQuantity());
            holder.tvStock.setTextColor(holder.itemView.getContext().getResources().getColor(R.color.gray));
            holder.tvLowStockBadge.setVisibility(View.GONE);
            if (holder.cardItem != null) {
                holder.cardItem.setCardBackgroundColor(holder.itemView.getContext().getResources().getColor(R.color.white));
            }
        }

        holder.btnAddToCart.setOnClickListener(v -> {
            if (listener != null) listener.onAddToCart(product);
        });

        holder.btnDelete.setOnClickListener(v -> {
            if (listener != null) listener.onDelete(product);
        });
    }

    @Override
    public int getItemCount() {
        return products.size();
    }

    static class ProductViewHolder extends RecyclerView.ViewHolder {
        CardView cardItem;
        ImageView ivThumbnail;
        TextView tvName, tvCategory, tvPrice, tvStock, tvLowStockBadge;
        MaterialButton btnAddToCart;
        ImageView btnDelete;

        public ProductViewHolder(@NonNull View itemView) {
            super(itemView);
            cardItem = itemView.findViewById(R.id.card_product_item);
            ivThumbnail = itemView.findViewById(R.id.iv_product_thumbnail);
            tvName = itemView.findViewById(R.id.tv_product_name);
            tvCategory = itemView.findViewById(R.id.tv_product_category);
            tvPrice = itemView.findViewById(R.id.tv_product_price);
            tvStock = itemView.findViewById(R.id.tv_product_stock);
            tvLowStockBadge = itemView.findViewById(R.id.tv_low_stock_badge);
            btnAddToCart = itemView.findViewById(R.id.btn_product_add_cart);
            btnDelete = itemView.findViewById(R.id.btn_product_delete);
        }
    }
}
