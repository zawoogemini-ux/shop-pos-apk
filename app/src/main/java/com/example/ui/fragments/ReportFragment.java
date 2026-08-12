package com.example.ui.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.example.data.Expense;
import com.example.data.SaleTransaction;
import com.example.ui.TransactionHistoryActivity;
import com.example.ui.adapters.ExpenseAdapter;
import com.example.viewmodel.PosViewModel;

import java.util.Calendar;
import java.util.List;

public class ReportFragment extends Fragment {

    private PosViewModel viewModel;
    private ExpenseAdapter expenseAdapter;

    private EditText etTitle, etAmount;
    private TextView tvReportDate, tvDailyTotalRevenue, tvDailyTxCount;
    private TextView tvDailyCashSales, tvDailyCreditSales;
    private TextView tvDailyGrossProfit, tvDailyExpenses, tvDailyNetProfit;
    private ProgressBar pbCashCreditRatio;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_report, container, false);

        viewModel = new ViewModelProvider(requireActivity()).get(PosViewModel.class);

        // Daily Summary Card Views
        tvReportDate = view.findViewById(R.id.tv_report_date);
        tvDailyTotalRevenue = view.findViewById(R.id.tv_daily_total_revenue);
        tvDailyTxCount = view.findViewById(R.id.tv_daily_tx_count);
        tvDailyCashSales = view.findViewById(R.id.tv_daily_cash_sales);
        tvDailyCreditSales = view.findViewById(R.id.tv_daily_credit_sales);
        tvDailyGrossProfit = view.findViewById(R.id.tv_daily_gross_profit);
        tvDailyExpenses = view.findViewById(R.id.tv_daily_expenses);
        tvDailyNetProfit = view.findViewById(R.id.tv_daily_net_profit);
        pbCashCreditRatio = view.findViewById(R.id.pb_cash_credit_ratio);

        view.findViewById(R.id.btn_view_all_transactions).setOnClickListener(v -> {
            startActivity(new Intent(getActivity(), TransactionHistoryActivity.class));
        });

        // Expense Input Views
        etTitle = view.findViewById(R.id.et_expense_title);
        etAmount = view.findViewById(R.id.et_expense_amount);

        RecyclerView rvExpenses = view.findViewById(R.id.rv_expenses);
        rvExpenses.setLayoutManager(new LinearLayoutManager(getContext()));
        expenseAdapter = new ExpenseAdapter();
        rvExpenses.setAdapter(expenseAdapter);

        view.findViewById(R.id.btn_save_expense).setOnClickListener(v -> {
            String title = etTitle.getText().toString().trim();
            if (title.isEmpty()) {
                etTitle.setError("ခေါင်းစဉ် ထည့်ပါ");
                return;
            }
            double amount = 0;
            try {
                amount = Double.parseDouble(etAmount.getText().toString());
            } catch (Exception ignored) {}

            if (amount <= 0) {
                etAmount.setError("ပမာဏ ထည့်ပါ");
                return;
            }

            viewModel.saveExpense(title, amount, "အထွေထွေ", "");
            etTitle.setText("");
            etAmount.setText("");
            Toast.makeText(getContext(), "အသုံးစရိတ် မှတ်တမ်း တင်ပြီးပါပြီ", Toast.LENGTH_SHORT).show();
        });

        viewModel.getSales().observe(getViewLifecycleOwner(), sales -> calculateDailySummary());
        viewModel.getExpenses().observe(getViewLifecycleOwner(), expenses -> {
            expenseAdapter.setExpenses(expenses);
            calculateDailySummary();
        });

        return view;
    }

    private void calculateDailySummary() {
        Calendar startOfDay = Calendar.getInstance();
        long now = startOfDay.getTimeInMillis();
        tvReportDate.setText(PosViewModel.formatDate(now));

        startOfDay.set(Calendar.HOUR_OF_DAY, 0);
        startOfDay.set(Calendar.MINUTE, 0);
        startOfDay.set(Calendar.SECOND, 0);
        startOfDay.set(Calendar.MILLISECOND, 0);
        long todayStartMs = startOfDay.getTimeInMillis();

        double todayTotalRevenue = 0;
        double todayCashSales = 0;
        double todayCreditSales = 0;
        double todayGrossProfit = 0;
        int todayTxCount = 0;

        List<SaleTransaction> salesList = viewModel.getSales().getValue();
        if (salesList != null) {
            for (SaleTransaction s : salesList) {
                if (s.getTimestamp() >= todayStartMs) {
                    todayTotalRevenue += s.getTotalAmount();
                    todayGrossProfit += s.getGrossProfit();
                    todayTxCount++;

                    if (s.isCredit()) {
                        todayCreditSales += s.getTotalAmount();
                    } else {
                        todayCashSales += s.getTotalAmount();
                    }
                }
            }
        }

        double todayExpenses = 0;
        List<Expense> expensesList = viewModel.getExpenses().getValue();
        if (expensesList != null) {
            for (Expense e : expensesList) {
                if (e.getTimestamp() >= todayStartMs) {
                    todayExpenses += e.getAmount();
                }
            }
        }

        double todayNetProfit = todayGrossProfit - todayExpenses;

        tvDailyTotalRevenue.setText(PosViewModel.formatMoney(todayTotalRevenue));
        tvDailyTxCount.setText("အရောင်း အရေအတွက်: " + todayTxCount + " ကြိမ်");
        tvDailyCashSales.setText(PosViewModel.formatMoney(todayCashSales));
        tvDailyCreditSales.setText(PosViewModel.formatMoney(todayCreditSales));
        tvDailyGrossProfit.setText(PosViewModel.formatMoney(todayGrossProfit));
        tvDailyExpenses.setText(PosViewModel.formatMoney(todayExpenses));
        tvDailyNetProfit.setText(PosViewModel.formatMoney(todayNetProfit));

        // Update progress ratio bar
        if (todayTotalRevenue > 0) {
            int cashPercent = (int) Math.round((todayCashSales / todayTotalRevenue) * 100);
            pbCashCreditRatio.setProgress(cashPercent);
        } else {
            pbCashCreditRatio.setProgress(0);
        }
    }
}

