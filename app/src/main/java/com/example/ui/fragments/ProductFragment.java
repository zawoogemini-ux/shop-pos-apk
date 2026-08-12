package com.example.ui.fragments;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.example.data.Product;
import com.example.ui.adapters.ProductAdapter;
import com.example.viewmodel.PosViewModel;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class ProductFragment extends Fragment {

    private PosViewModel viewModel;
    private ProductAdapter adapter;

    private TextView tvLowStockBannerCount;
    private MaterialButton btnToggleLowStockFilter;
    private boolean filterLowStockOnly = false;
    private String currentQuery = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_product, container, false);

        viewModel = new ViewModelProvider(requireActivity()).get(PosViewModel.class);

        tvLowStockBannerCount = view.findViewById(R.id.tv_low_stock_banner_count);
        btnToggleLowStockFilter = view.findViewById(R.id.btn_toggle_low_stock_filter);

        RecyclerView rvProducts = view.findViewById(R.id.rv_products);
        rvProducts.setLayoutManager(new LinearLayoutManager(getContext()));

        adapter = new ProductAdapter(new ProductAdapter.OnProductClickListener() {
            @Override
            public void onAddToCart(Product product) {
                viewModel.addToCart(product);
                Toast.makeText(getContext(), product.getName() + " ကို အရောင်းထဲ ထည့်ပြီးပါပြီ", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onDelete(Product product) {
                new AlertDialog.Builder(requireContext())
                        .setTitle("ပစ္စည်း ဖျက်မည်")
                        .setMessage(product.getName() + " ကို ဖျက်ရန် သေချာပါသလား?")
                        .setPositiveButton("ဖျက်မည်", (dialog, which) -> viewModel.deleteProduct(product))
                        .setNegativeButton("မလုပ်တော့ပါ", null)
                        .show();
            }
        });
        rvProducts.setAdapter(adapter);

        // Toggle low stock filter
        btnToggleLowStockFilter.setOnClickListener(v -> {
            filterLowStockOnly = !filterLowStockOnly;
            if (filterLowStockOnly) {
                btnToggleLowStockFilter.setText("ပစ္စည်းအားလုံး ပြမည်");
            } else {
                btnToggleLowStockFilter.setText("လက်ကျန်နည်း သာပြမည်");
            }
            performRoomSearch(currentQuery);
        });

        // Add Product Button
        view.findViewById(R.id.btn_add_new_product).setOnClickListener(v -> showAddProductDialog());

        // Search Input
        EditText etSearch = view.findViewById(R.id.et_search_product);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentQuery = s.toString();
                performRoomSearch(currentQuery);
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        performRoomSearch(etSearch.getText().toString());

        return view;
    }

    private androidx.lifecycle.LiveData<List<Product>> activeSearchLiveData;

    private void performRoomSearch(String query) {
        if (activeSearchLiveData != null) {
            activeSearchLiveData.removeObservers(getViewLifecycleOwner());
        }
        String q = query != null ? query.trim() : "";
        currentQuery = q;

        if (q.isEmpty()) {
            activeSearchLiveData = viewModel.getProducts();
        } else {
            activeSearchLiveData = viewModel.searchProducts(q);
        }

        activeSearchLiveData.observe(getViewLifecycleOwner(), products -> {
            List<Product> allProducts = products != null ? products : new ArrayList<>();
            
            // Calculate total low stock count
            int lowStockCount = 0;
            for (Product p : allProducts) {
                if (p.getStockQuantity() <= p.getMinStockLevel()) {
                    lowStockCount++;
                }
            }

            if (tvLowStockBannerCount != null) {
                tvLowStockBannerCount.setText("သတ်မှတ်ချက်အောက် ရောက်နေသော ပစ္စည်း " + lowStockCount + " မျိုး ရှိပါသည်");
            }

            // Apply low stock filter if active
            List<Product> displayList = new ArrayList<>();
            if (filterLowStockOnly) {
                for (Product p : allProducts) {
                    if (p.getStockQuantity() <= p.getMinStockLevel()) {
                        displayList.add(p);
                    }
                }
            } else {
                displayList = allProducts;
            }

            adapter.setProducts(displayList);
        });
    }

    private void showAddProductDialog() {
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_product, null);
        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setView(dialogView)
                .create();

        EditText etName = dialogView.findViewById(R.id.et_product_name);
        EditText etCat = dialogView.findViewById(R.id.et_product_category);
        EditText etCost = dialogView.findViewById(R.id.et_product_cost);
        EditText etSelling = dialogView.findViewById(R.id.et_product_selling);
        EditText etStock = dialogView.findViewById(R.id.et_product_stock);
        EditText etLocation = dialogView.findViewById(R.id.et_product_location);
        EditText etBarcode = dialogView.findViewById(R.id.et_product_barcode);
        EditText etMinStock = dialogView.findViewById(R.id.et_product_min_stock);
        EditText etImagePath = dialogView.findViewById(R.id.et_product_image_path);

        dialogView.findViewById(R.id.btn_cancel_product).setOnClickListener(v -> dialog.dismiss());
        dialogView.findViewById(R.id.btn_save_product).setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            if (name.isEmpty()) {
                etName.setError("အမည် ထည့်ပါ");
                return;
            }
            String cat = etCat.getText().toString().trim();
            if (cat.isEmpty()) cat = "အထွေထွေ";

            double cost = 0;
            try { cost = Double.parseDouble(etCost.getText().toString()); } catch (Exception ignored) {}

            double selling = 0;
            try { selling = Double.parseDouble(etSelling.getText().toString()); } catch (Exception ignored) {}

            int stock = 0;
            try { stock = Integer.parseInt(etStock.getText().toString()); } catch (Exception ignored) {}

            String loc = etLocation.getText().toString().trim();
            String barcode = etBarcode.getText().toString().trim();
            int minStock = 5;
            try { minStock = Integer.parseInt(etMinStock.getText().toString()); } catch (Exception ignored) {}

            String imagePath = etImagePath != null ? etImagePath.getText().toString().trim() : null;

            viewModel.saveProduct(name, cat, cost, selling, stock, loc, barcode, minStock, imagePath, null);
            dialog.dismiss();
            Toast.makeText(getContext(), "ကုန်ပစ္စည်းသစ် သိမ်းဆည်းပြီးပါပြီ", Toast.LENGTH_SHORT).show();
        });

        dialog.show();
    }
}
