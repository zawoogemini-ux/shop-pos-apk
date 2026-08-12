package com.example.ui.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.example.data.SaleTransaction;
import com.example.viewmodel.PosViewModel;

import java.util.ArrayList;
import java.util.List;

public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.TransactionViewHolder> {

    public interface OnTransactionClickListener {
        void onTransactionClick(SaleTransaction transaction);
    }

    private List<SaleTransaction> transactions = new ArrayList<>();
    private final OnTransactionClickListener listener;

    public TransactionAdapter(OnTransactionClickListener listener) {
        this.listener = listener;
    }

    public void setTransactions(List<SaleTransaction> newTransactions) {
        this.transactions = newTransactions != null ? newTransactions : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public TransactionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_transaction, parent, false);
        return new TransactionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TransactionViewHolder holder, int position) {
        SaleTransaction sale = transactions.get(position);
        holder.bind(sale, listener);
    }

    @Override
    public int getItemCount() {
        return transactions.size();
    }

    static class TransactionViewHolder extends RecyclerView.ViewHolder {

        private final TextView tvId;
        private final TextView tvType;
        private final TextView tvCustomer;
        private final TextView tvDate;
        private final TextView tvItems;
        private final TextView tvTotal;
        private final View btnViewReceipt;

        public TransactionViewHolder(@NonNull View itemView) {
            super(itemView);
            tvId = itemView.findViewById(R.id.tv_transaction_id);
            tvType = itemView.findViewById(R.id.tv_transaction_type);
            tvCustomer = itemView.findViewById(R.id.tv_transaction_customer);
            tvDate = itemView.findViewById(R.id.tv_transaction_date);
            tvItems = itemView.findViewById(R.id.tv_transaction_items);
            tvTotal = itemView.findViewById(R.id.tv_transaction_total);
            btnViewReceipt = itemView.findViewById(R.id.btn_view_receipt);
        }

        public void bind(SaleTransaction sale, OnTransactionClickListener listener) {
            tvId.setText("ပြေစာ #" + sale.getId());

            if (sale.isCredit()) {
                tvType.setText("အကြွေး");
                tvType.setBackgroundResource(R.color.bg_light);
                tvType.setTextColor(itemView.getContext().getResources().getColor(R.color.red));
            } else {
                tvType.setText("လက်ငင်း");
                tvType.setBackgroundResource(R.color.pos_green_container);
                tvType.setTextColor(itemView.getContext().getResources().getColor(R.color.pos_green_dark));
            }

            String customerName = sale.getCustomerName() != null ? sale.getCustomerName() : "လက်လီ";
            tvCustomer.setText("ဝယ်ယူသူ: " + customerName);

            String formattedDate = PosViewModel.formatDate(sale.getTimestamp()) + " | " + PosViewModel.formatTime(sale.getTimestamp());
            tvDate.setText(formattedDate);

            String itemsSummary = PosViewModel.formatItemsSummaryFromTransaction(sale);
            tvItems.setText("ပစ္စည်းများ: " + itemsSummary);

            tvTotal.setText("စုစုပေါင်း: " + PosViewModel.formatMoney(sale.getTotalAmount()));

            View.OnClickListener clickListener = v -> {
                if (listener != null) {
                    listener.onTransactionClick(sale);
                }
            };

            itemView.setOnClickListener(clickListener);
            btnViewReceipt.setOnClickListener(clickListener);
        }
    }
}
