package com.example.ui.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.MainActivity;
import com.example.R;
import com.example.data.Customer;
import com.example.data.Expense;
import com.example.data.SaleTransaction;
import com.example.viewmodel.PosViewModel;

import java.util.Calendar;
import java.util.List;

public class HomeFragment extends Fragment {

    private PosViewModel viewModel;

    private TextView tvTodayRevenue, tvTodayCount, tvProfit, tvNetProfit, tvExpenses, tvReceivable;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        viewModel = new ViewModelProvider(requireActivity()).get(PosViewModel.class);

        tvTodayRevenue = view.findViewById(R.id.tv_today_revenue);
        tvTodayCount = view.findViewById(R.id.tv_today_count);
        tvProfit = view.findViewById(R.id.tv_stat_profit);
        tvNetProfit = view.findViewById(R.id.tv_stat_net_profit);
        tvExpenses = view.findViewById(R.id.tv_stat_expenses);
        tvReceivable = view.findViewById(R.id.tv_stat_receivable);

        // Header Settings Button
        view.findViewById(R.id.btn_settings_header).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openSettings();
            }
        });

        // Quick Action Grid Buttons
        view.findViewById(R.id.btn_quick_products).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).navigateToTab(R.id.nav_products);
            }
        });

        view.findViewById(R.id.btn_quick_sale).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).navigateToTab(R.id.nav_sale);
            }
        });

        view.findViewById(R.id.btn_quick_debt).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).navigateToTab(R.id.nav_customers);
            }
        });

        view.findViewById(R.id.btn_quick_report).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).navigateToTab(R.id.nav_report);
            }
        });

        view.findViewById(R.id.btn_quick_voucher).setOnClickListener(v -> {
            startActivity(new android.content.Intent(getActivity(), com.example.ui.TransactionHistoryActivity.class));
        });

        view.findViewById(R.id.btn_quick_backup).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openSettings();
            }
        });

        view.findViewById(R.id.btn_sell_now).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).navigateToTab(R.id.nav_sale);
            }
        });

        // Observe Data for Dashboard
        viewModel.getSales().observe(getViewLifecycleOwner(), sales -> calculateAndDisplayStats());
        viewModel.getExpenses().observe(getViewLifecycleOwner(), expenses -> calculateAndDisplayStats());
        viewModel.getCustomers().observe(getViewLifecycleOwner(), customers -> calculateAndDisplayStats());

        return view;
    }

    private void calculateAndDisplayStats() {
        List<SaleTransaction> salesList = viewModel.getSales().getValue();
        List<Expense> expensesList = viewModel.getExpenses().getValue();
        List<Customer> customerList = viewModel.getCustomers().getValue();

        Calendar startOfDay = Calendar.getInstance();
        startOfDay.set(Calendar.HOUR_OF_DAY, 0);
        startOfDay.set(Calendar.MINUTE, 0);
        startOfDay.set(Calendar.SECOND, 0);
        startOfDay.set(Calendar.MILLISECOND, 0);
        long todayStartMs = startOfDay.getTimeInMillis();

        double todayRev = 0;
        double todayProfit = 0;
        int todayCount = 0;

        if (salesList != null) {
            for (SaleTransaction s : salesList) {
                if (s.getTimestamp() >= todayStartMs) {
                    todayRev += s.getTotalAmount();
                    todayProfit += s.getGrossProfit();
                    todayCount++;
                }
            }
        }

        double todayExp = 0;
        if (expensesList != null) {
            for (Expense e : expensesList) {
                if (e.getTimestamp() >= todayStartMs) {
                    todayExp += e.getAmount();
                }
            }
        }

        double totalDebt = 0;
        if (customerList != null) {
            for (Customer c : customerList) {
                totalDebt += c.getCurrentDebt();
            }
        }

        double netProfit = todayProfit - todayExp;

        tvTodayRevenue.setText(PosViewModel.formatMoney(todayRev));
        tvTodayCount.setText(todayCount + " ကြိမ် ရောင်းပြီး");
        tvProfit.setText(PosViewModel.formatMoney(todayProfit));
        tvNetProfit.setText(PosViewModel.formatMoney(netProfit));
        tvExpenses.setText(PosViewModel.formatMoney(todayExp));
        tvReceivable.setText(PosViewModel.formatMoney(totalDebt));
    }
}
