package com.example.ui;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.example.data.SaleTransaction;
import com.example.ui.adapters.TransactionAdapter;
import com.example.utils.ThermalReceiptPrinter;
import com.example.viewmodel.CartItem;
import com.example.viewmodel.PosViewModel;

import java.util.List;

public class TransactionHistoryActivity extends AppCompatActivity {

    private PosViewModel viewModel;
    private TransactionAdapter adapter;
    private TextView tvTotalCount;
    private TextView tvTotalAmount;
    private TextView tvEmptyState;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transaction_history);

        viewModel = new ViewModelProvider(this).get(PosViewModel.class);

        findViewById(R.id.btn_back_history).setOnClickListener(v -> finish());

        tvTotalCount = findViewById(R.id.tv_total_sales_count);
        tvTotalAmount = findViewById(R.id.tv_total_sales_amount);
        tvEmptyState = findViewById(R.id.tv_empty_transactions);

        RecyclerView rvHistory = findViewById(R.id.rv_transaction_history);
        rvHistory.setLayoutManager(new LinearLayoutManager(this));

        adapter = new TransactionAdapter(this::showTransactionDetailsDialog);
        rvHistory.setAdapter(adapter);

        viewModel.getSales().observe(this, sales -> {
            if (sales != null && !sales.isEmpty()) {
                adapter.setTransactions(sales);
                tvEmptyState.setVisibility(View.GONE);
                rvHistory.setVisibility(View.VISIBLE);

                tvTotalCount.setText(sales.size() + " ကြိမ်");
                double sumAmount = 0;
                for (SaleTransaction s : sales) {
                    sumAmount += s.getTotalAmount();
                }
                tvTotalAmount.setText(PosViewModel.formatMoney(sumAmount));
            } else {
                adapter.setTransactions(null);
                tvEmptyState.setVisibility(View.VISIBLE);
                rvHistory.setVisibility(View.GONE);
                tvTotalCount.setText("0 ကြိမ်");
                tvTotalAmount.setText("0 ကျပ်");
            }
        });
    }

    private void showTransactionDetailsDialog(SaleTransaction transaction) {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_voucher, null);

        TextView tvStoreName = dialogView.findViewById(R.id.tv_voucher_store_name);
        TextView tvStorePhone = dialogView.findViewById(R.id.tv_voucher_store_phone);
        TextView tvDate = dialogView.findViewById(R.id.tv_voucher_date);
        TextView tvCustomer = dialogView.findViewById(R.id.tv_voucher_customer);
        LinearLayout layoutItems = dialogView.findViewById(R.id.layout_voucher_items);
        TextView tvTotal = dialogView.findViewById(R.id.tv_voucher_total);

        String storeNameStr = viewModel.getStoreName().getValue();
        String storePhoneStr = viewModel.getStorePhone().getValue();
        String storeAddressStr = viewModel.getStoreAddress().getValue();

        tvStoreName.setText(storeNameStr != null ? storeNameStr : "MK POS");
        tvStorePhone.setText(storePhoneStr != null && !storePhoneStr.isEmpty() ? "ဖုန်း: " + storePhoneStr : "");
        tvDate.setText("နေ့ရက်: " + PosViewModel.formatDate(transaction.getTimestamp()) + " | " + PosViewModel.formatTime(transaction.getTimestamp()));
        tvCustomer.setText("ဝယ်ယူသူ: " + (transaction.getCustomerName() != null ? transaction.getCustomerName() : "လက်လီ") + " (" + (transaction.isCredit() ? "အကြွေး" : "လက်ငင်း") + ")");

        List<CartItem> parsedItems = PosViewModel.parseCartItemsJson(transaction.getItemsJson());
        layoutItems.removeAllViews();
        if (parsedItems != null && !parsedItems.isEmpty()) {
            for (CartItem item : parsedItems) {
                TextView itemRow = new TextView(this);
                String name = item.getProduct() != null ? item.getProduct().getName() : "ပစ္စည်း";
                itemRow.setText(name + " x " + item.getQuantity() + " = " + PosViewModel.formatMoney(item.getTotalSellingPrice()));
                itemRow.setTextColor(getResources().getColor(R.color.black));
                itemRow.setTextSize(14);
                itemRow.setPadding(0, 4, 0, 4);
                layoutItems.addView(itemRow);
            }
        } else {
            TextView emptyRow = new TextView(this);
            emptyRow.setText("ပစ္စည်းအသေးစိတ် မရှိပါ");
            emptyRow.setTextColor(getResources().getColor(R.color.gray));
            layoutItems.addView(emptyRow);
        }

        tvTotal.setText(PosViewModel.formatMoney(transaction.getTotalAmount()));

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .create();

        dialogView.findViewById(R.id.btn_print_receipt).setOnClickListener(v -> {
            ThermalReceiptPrinter.printReceipt(
                    this,
                    storeNameStr,
                    storePhoneStr,
                    storeAddressStr,
                    transaction,
                    parsedItems
            );
        });

        dialogView.findViewById(R.id.btn_copy_text_receipt).setOnClickListener(v -> {
            String receiptText = PosViewModel.generateReceiptSummaryText(
                    transaction,
                    parsedItems,
                    storeNameStr,
                    storePhoneStr,
                    storeAddressStr
            );

            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard != null) {
                ClipData clip = ClipData.newPlainText("POS Receipt", receiptText);
                clipboard.setPrimaryClip(clip);
                Toast.makeText(this, "စာသားပြေစာကို ကူးယူပြီးပါပြီ", Toast.LENGTH_SHORT).show();
            }
        });

        dialogView.findViewById(R.id.btn_close_voucher).setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }
}
