package com.example.ui.fragments;

import android.Manifest;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.media.Image;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.OptIn;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ExperimentalGetImage;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.example.data.Customer;
import com.example.data.Product;
import com.example.data.SaleTransaction;
import com.example.ui.adapters.CartAdapter;
import com.example.utils.ThermalReceiptPrinter;
import com.example.viewmodel.CartItem;
import com.example.viewmodel.PosViewModel;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.barcode.BarcodeScanner;
import com.google.mlkit.vision.barcode.BarcodeScanning;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.common.InputImage;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SaleFragment extends Fragment {

    private PosViewModel viewModel;
    private CartAdapter cartAdapter;

    private TextView tvSelectedCustomer, tvCartTotal;
    private EditText etReceivedCash;
    private CheckBox cbIsCredit;

    private ExecutorService cameraExecutor;
    private boolean isScanningActive = false;

    private final ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    openBarcodeScannerDialog();
                } else {
                    Toast.makeText(getContext(), "ကင်မရာ အသုံးပြုခွင့် ငြင်းပယ်ထားပါသည်", Toast.LENGTH_SHORT).show();
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_sale, container, false);

        viewModel = new ViewModelProvider(requireActivity()).get(PosViewModel.class);

        tvSelectedCustomer = view.findViewById(R.id.tv_selected_customer);
        tvCartTotal = view.findViewById(R.id.tv_cart_total);
        etReceivedCash = view.findViewById(R.id.et_received_cash);
        cbIsCredit = view.findViewById(R.id.cb_is_credit);

        RecyclerView rvCart = view.findViewById(R.id.rv_cart_items);
        rvCart.setLayoutManager(new LinearLayoutManager(getContext()));
        cartAdapter = new CartAdapter((productId, delta) -> viewModel.updateCartQuantity(productId, delta));
        rvCart.setAdapter(cartAdapter);

        // Buttons
        view.findViewById(R.id.btn_scan_barcode).setOnClickListener(v -> {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                openBarcodeScannerDialog();
            } else {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
            }
        });

        view.findViewById(R.id.btn_add_product_to_cart).setOnClickListener(v -> showSelectProductDialog());
        view.findViewById(R.id.btn_choose_customer).setOnClickListener(v -> showSelectCustomerDialog());
        view.findViewById(R.id.btn_clear_cart).setOnClickListener(v -> viewModel.clearCart());
        view.findViewById(R.id.btn_complete_checkout).setOnClickListener(v -> {
            List<CartItem> cart = viewModel.getCart().getValue();
            if (cart == null || cart.isEmpty()) {
                Toast.makeText(getContext(), "ဝယ်ယူထားသော ပစ္စည်းမရှိသေးပါ", Toast.LENGTH_SHORT).show();
                return;
            }
            viewModel.completeSale();
        });

        // Cash / Credit Listeners
        etReceivedCash.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                viewModel.setReceivedCashText(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        cbIsCredit.setOnCheckedChangeListener((buttonView, isChecked) -> viewModel.setIsCreditSale(isChecked));

        // Observers
        viewModel.getCart().observe(getViewLifecycleOwner(), cartItems -> {
            cartAdapter.setCartItems(cartItems);
            double total = 0;
            if (cartItems != null) {
                for (CartItem item : cartItems) {
                    total += item.getTotalSellingPrice();
                }
            }
            tvCartTotal.setText(PosViewModel.formatMoney(total));
        });

        viewModel.getSelectedCustomer().observe(getViewLifecycleOwner(), customer -> {
            if (customer != null) {
                tvSelectedCustomer.setText("ဖောက်သည်: " + customer.getName() + " (" + customer.getPhone() + ")");
            } else {
                tvSelectedCustomer.setText("ဖောက်သည်: လက်လီ");
            }
        });

        viewModel.getShowVoucherDialog().observe(getViewLifecycleOwner(), show -> {
            if (Boolean.TRUE.equals(show)) {
                showVoucherDialog();
            }
        });

        return view;
    }

    private void showSelectProductDialog() {
        List<Product> products = viewModel.getProducts().getValue();
        if (products == null || products.isEmpty()) {
            Toast.makeText(getContext(), "ကုန်ပစ္စည်း မရှိသေးပါ", Toast.LENGTH_SHORT).show();
            return;
        }

        String[] productNames = new String[products.size()];
        for (int i = 0; i < products.size(); i++) {
            Product p = products.get(i);
            productNames[i] = p.getName() + " - " + PosViewModel.formatMoney(p.getSellingPrice()) + " (ကျန်: " + p.getStockQuantity() + ")";
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("ပစ္စည်း ရွေးချယ်ပါ")
                .setItems(productNames, (dialog, which) -> viewModel.addToCart(products.get(which)))
                .setNegativeButton("မလုပ်တော့ပါ", null)
                .show();
    }

    private void showSelectCustomerDialog() {
        List<Customer> customers = viewModel.getCustomers().getValue();
        if (customers == null || customers.isEmpty()) {
            Toast.makeText(getContext(), "ဖောက်သည် မရှိသေးပါ", Toast.LENGTH_SHORT).show();
            return;
        }

        String[] names = new String[customers.size() + 1];
        names[0] = "လက်လီ (Default)";
        for (int i = 0; i < customers.size(); i++) {
            Customer c = customers.get(i);
            names[i + 1] = c.getName() + " (" + c.getPhone() + ")";
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("ဖောက်သည် ရွေးချယ်ပါ")
                .setItems(names, (dialog, which) -> {
                    if (which == 0) {
                        viewModel.setSelectedCustomer(null);
                    } else {
                        viewModel.setSelectedCustomer(customers.get(which - 1));
                    }
                })
                .setNegativeButton("မလုပ်တော့ပါ", null)
                .show();
    }

    private void showVoucherDialog() {
        SaleTransaction sale = viewModel.getLastCompletedSale().getValue();
        List<CartItem> items = viewModel.getLastSaleItems().getValue();
        if (sale == null) return;

        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_voucher, null);
        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setView(dialogView)
                .setCancelable(false)
                .create();

        TextView tvStore = dialogView.findViewById(R.id.tv_voucher_store_name);
        TextView tvPhone = dialogView.findViewById(R.id.tv_voucher_store_phone);
        TextView tvDate = dialogView.findViewById(R.id.tv_voucher_date);
        TextView tvCust = dialogView.findViewById(R.id.tv_voucher_customer);
        TextView tvTotal = dialogView.findViewById(R.id.tv_voucher_total);
        LinearLayout layoutItems = dialogView.findViewById(R.id.layout_voucher_items);

        tvStore.setText(viewModel.getStoreName().getValue());
        tvPhone.setText("Ph: " + viewModel.getStorePhone().getValue());
        tvDate.setText(PosViewModel.formatDate(sale.getTimestamp()) + " | " + PosViewModel.formatTime(sale.getTimestamp()));
        tvCust.setText("ဝယ်ယူသူ: " + sale.getCustomerName());
        tvTotal.setText(PosViewModel.formatMoney(sale.getTotalAmount()));

        if (items != null) {
            for (CartItem item : items) {
                TextView tvItem = new TextView(requireContext());
                tvItem.setText("• " + item.getProduct().getName() + " x " + item.getQuantity() + " = " + PosViewModel.formatMoney(item.getTotalSellingPrice()));
                tvItem.setTextColor(getResources().getColor(R.color.black));
                tvItem.setTextSize(14f);
                tvItem.setPadding(0, 4, 0, 4);
                layoutItems.addView(tvItem);
            }
        }

        dialogView.findViewById(R.id.btn_print_receipt).setOnClickListener(v -> {
            ThermalReceiptPrinter.printReceipt(
                    requireContext(),
                    viewModel.getStoreName().getValue(),
                    viewModel.getStorePhone().getValue(),
                    viewModel.getStoreAddress().getValue(),
                    sale,
                    items
            );
        });

        dialogView.findViewById(R.id.btn_copy_text_receipt).setOnClickListener(v -> {
            String receiptText = viewModel.generateCurrentReceiptSummaryText();
            ClipboardManager clipboard = (ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard != null) {
                ClipData clip = ClipData.newPlainText("POS Receipt", receiptText);
                clipboard.setPrimaryClip(clip);
                Toast.makeText(getContext(), "စာသားပြေစာကို ကူးယူပြီးပါပြီ", Toast.LENGTH_SHORT).show();
            }

            // Also display text summary dialog for immediate preview
            new AlertDialog.Builder(requireContext())
                    .setTitle("စာသားပြေစာ အကျဉ်းချုပ်")
                    .setMessage(receiptText)
                    .setPositiveButton("သိပြီ", null)
                    .show();
        });

        dialogView.findViewById(R.id.btn_close_voucher).setOnClickListener(v -> {
            viewModel.dismissVoucherDialog();
            dialog.dismiss();
        });

        dialog.show();
    }

    private void openBarcodeScannerDialog() {
        if (!isAdded()) return;

        if (cameraExecutor == null || cameraExecutor.isShutdown()) {
            cameraExecutor = Executors.newSingleThreadExecutor();
        }

        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_barcode_scanner, null);
        Dialog dialog = new Dialog(requireContext(), android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        dialog.setContentView(dialogView);

        PreviewView previewView = dialogView.findViewById(R.id.preview_view);
        TextView tvStatus = dialogView.findViewById(R.id.tv_scanner_status);

        dialogView.findViewById(R.id.btn_close_scanner).setOnClickListener(v -> dialog.dismiss());

        BarcodeScanner scanner = BarcodeScanning.getClient();
        isScanningActive = true;

        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(requireContext());
        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();

                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                CameraSelector cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA;

                ImageAnalysis imageAnalysis = new ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build();

                imageAnalysis.setAnalyzer(cameraExecutor, imageProxy -> {
                    if (!isScanningActive) {
                        imageProxy.close();
                        return;
                    }
                    processImageProxy(imageProxy, scanner, dialog, tvStatus);
                });

                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle(getViewLifecycleOwner(), cameraSelector, preview, imageAnalysis);

            } catch (Exception e) {
                e.printStackTrace();
                Toast.makeText(getContext(), "ကင်မရာ ဖွင့်၍ မရပါ: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }, ContextCompat.getMainExecutor(requireContext()));

        dialog.setOnDismissListener(d -> {
            isScanningActive = false;
            scanner.close();
        });

        dialog.show();
    }

    @OptIn(markerClass = ExperimentalGetImage.class)
    private void processImageProxy(ImageProxy imageProxy, BarcodeScanner scanner, Dialog dialog, TextView tvStatus) {
        Image mediaImage = imageProxy.getImage();
        if (mediaImage != null) {
            InputImage image = InputImage.fromMediaImage(mediaImage, imageProxy.getImageInfo().getRotationDegrees());
            scanner.process(image)
                    .addOnSuccessListener(barcodes -> {
                        if (!isScanningActive || barcodes == null || barcodes.isEmpty()) return;
                        for (Barcode barcode : barcodes) {
                            String rawValue = barcode.getRawValue();
                            if (rawValue != null && !rawValue.trim().isEmpty()) {
                                handleScannedBarcode(rawValue.trim(), dialog, tvStatus);
                                break;
                            }
                        }
                    })
                    .addOnCompleteListener(task -> imageProxy.close());
        } else {
            imageProxy.close();
        }
    }

    private void handleScannedBarcode(String barcodeStr, Dialog dialog, TextView tvStatus) {
        List<Product> products = viewModel.getProducts().getValue();
        Product matchedProduct = null;

        if (products != null) {
            for (Product p : products) {
                if (p.getBarcode() != null && p.getBarcode().equalsIgnoreCase(barcodeStr)) {
                    matchedProduct = p;
                    break;
                } else if (String.valueOf(p.getId()).equals(barcodeStr)) {
                    matchedProduct = p;
                    break;
                }
            }
        }

        if (matchedProduct != null) {
            isScanningActive = false;
            Product p = matchedProduct;
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    viewModel.addToCart(p);
                    Toast.makeText(getContext(), "✅ " + p.getName() + " ကို ကတ်ထဲသို့ ထည့်ပြီးပါပြီ", Toast.LENGTH_SHORT).show();
                    if (tvStatus != null) {
                        tvStatus.setText("✅ " + p.getName() + " ကို ကတ်ထဲသို့ ထည့်ပြီးပါပြီ");
                    }
                    dialog.dismiss();
                });
            }
        } else {
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    if (tvStatus != null) {
                        tvStatus.setText("❌ ဘားကုဒ် (" + barcodeStr + ") နှင့် ကိုက်ညီသော ပစ္စည်း မရှိပါ");
                    }
                });
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (cameraExecutor != null && !cameraExecutor.isShutdown()) {
            cameraExecutor.shutdown();
        }
    }
}
