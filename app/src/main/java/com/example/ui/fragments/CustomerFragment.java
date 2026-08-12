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
import com.example.data.Customer;
import com.example.ui.adapters.CustomerAdapter;
import com.example.viewmodel.PosViewModel;

import java.util.ArrayList;
import java.util.List;

public class CustomerFragment extends Fragment {

    private PosViewModel viewModel;
    private CustomerAdapter adapter;
    private List<Customer> allCustomerList = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_customer, container, false);

        viewModel = new ViewModelProvider(requireActivity()).get(PosViewModel.class);

        RecyclerView rvCustomers = view.findViewById(R.id.rv_customers);
        rvCustomers.setLayoutManager(new LinearLayoutManager(getContext()));

        adapter = new CustomerAdapter(customer -> showRepayDebtDialog(customer));
        rvCustomers.setAdapter(adapter);

        view.findViewById(R.id.btn_add_customer).setOnClickListener(v -> showAddCustomerDialog());

        EditText etSearch = view.findViewById(R.id.et_search_customer);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterCustomers(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        viewModel.getCustomers().observe(getViewLifecycleOwner(), customers -> {
            allCustomerList = customers != null ? customers : new ArrayList<>();
            filterCustomers(etSearch.getText().toString());
        });

        return view;
    }

    private void filterCustomers(String query) {
        if (query == null || query.trim().isEmpty()) {
            adapter.setCustomers(allCustomerList);
            return;
        }
        List<Customer> filtered = new ArrayList<>();
        String q = query.toLowerCase().trim();
        for (Customer c : allCustomerList) {
            if (c.getName().toLowerCase().contains(q) || c.getPhone().contains(q)) {
                filtered.add(c);
            }
        }
        adapter.setCustomers(filtered);
    }

    private void showAddCustomerDialog() {
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_customer, null);
        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setView(dialogView)
                .create();

        EditText etName = dialogView.findViewById(R.id.et_cust_name);
        EditText etPhone = dialogView.findViewById(R.id.et_cust_phone);
        EditText etDebt = dialogView.findViewById(R.id.et_cust_debt);

        dialogView.findViewById(R.id.btn_cancel_cust).setOnClickListener(v -> dialog.dismiss());
        dialogView.findViewById(R.id.btn_save_cust).setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            if (name.isEmpty()) {
                etName.setError("အမည် ထည့်ပါ");
                return;
            }
            String phone = etPhone.getText().toString().trim();
            double debt = 0;
            try { debt = Double.parseDouble(etDebt.getText().toString()); } catch (Exception ignored) {}

            viewModel.saveCustomer(name, phone, debt, "");
            dialog.dismiss();
            Toast.makeText(getContext(), "ဖောက်သည်သစ် ထည့်ပြီးပါပြီ", Toast.LENGTH_SHORT).show();
        });

        dialog.show();
    }

    private void showRepayDebtDialog(Customer customer) {
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_repay_debt, null);
        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setView(dialogView)
                .create();

        TextView tvTitle = dialogView.findViewById(R.id.tv_repay_customer_title);
        TextView tvCurrentDebt = dialogView.findViewById(R.id.tv_repay_current_debt);
        EditText etAmount = dialogView.findViewById(R.id.et_repay_amount);

        tvTitle.setText(customer.getName() + " - အကြွေးဆပ်ရန်");
        tvCurrentDebt.setText("လက်ရှိ အကြွေးကျန်: " + PosViewModel.formatMoney(customer.getCurrentDebt()));

        dialogView.findViewById(R.id.btn_cancel_repay).setOnClickListener(v -> dialog.dismiss());
        dialogView.findViewById(R.id.btn_confirm_repay).setOnClickListener(v -> {
            double repayAmount = 0;
            try {
                repayAmount = Double.parseDouble(etAmount.getText().toString());
            } catch (Exception ignored) {}

            if (repayAmount <= 0) {
                etAmount.setError("ပမာဏ မှန်ကန်စွာ ထည့်ပါ");
                return;
            }

            viewModel.processDebtRepayment(customer, repayAmount, "အကြွေးဆပ်ငွေ");
            dialog.dismiss();
            Toast.makeText(getContext(), "အကြွေးဆပ် စာရင်း မှတ်ပြီးပါပြီ", Toast.LENGTH_SHORT).show();
        });

        dialog.show();
    }
}
