package com.example.ui.fragments;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.R;
import com.example.utils.CsvExportHelper;
import com.example.viewmodel.PosViewModel;

public class SettingsFragment extends Fragment {

    private PosViewModel viewModel;

    private EditText etStoreName, etStorePhone, etStoreAddress;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_settings, container, false);

        viewModel = new ViewModelProvider(requireActivity()).get(PosViewModel.class);

        etStoreName = view.findViewById(R.id.et_store_name);
        etStorePhone = view.findViewById(R.id.et_store_phone);
        etStoreAddress = view.findViewById(R.id.et_store_address);

        viewModel.getStoreName().observe(getViewLifecycleOwner(), name -> {
            if (etStoreName.getText().toString().isEmpty()) etStoreName.setText(name);
        });

        viewModel.getStorePhone().observe(getViewLifecycleOwner(), phone -> {
            if (etStorePhone.getText().toString().isEmpty()) etStorePhone.setText(phone);
        });

        viewModel.getStoreAddress().observe(getViewLifecycleOwner(), address -> {
            if (etStoreAddress.getText().toString().isEmpty()) etStoreAddress.setText(address);
        });

        view.findViewById(R.id.btn_save_store_info).setOnClickListener(v -> {
            String name = etStoreName.getText().toString().trim();
            String phone = etStorePhone.getText().toString().trim();
            String address = etStoreAddress.getText().toString().trim();

            if (name.isEmpty()) name = "MK POS";
            viewModel.setStoreInfo(name, phone, address);
            Toast.makeText(getContext(), "ဆိုင်အချက်အလက် သိမ်းဆည်းပြီးပါပြီ", Toast.LENGTH_SHORT).show();
        });

        view.findViewById(R.id.btn_export_csv).setOnClickListener(v -> {
            CsvExportHelper.exportAndShareCsv(
                    requireContext(),
                    viewModel.getProducts().getValue(),
                    viewModel.getSales().getValue()
            );
        });

        view.findViewById(R.id.btn_reset_sample_data).setOnClickListener(v -> {
            new AlertDialog.Builder(requireContext())
                    .setTitle("ဒေတာ ပြန်လည်ပြင်ဆင်ရန်")
                    .setMessage("နမူနာ ပစ္စည်းများနှင့် ဖောက်သည် စာရင်းများကို ပြန်လည် ထည့်သွင်းမလား?")
                    .setPositiveButton("ထည့်မည်", (dialog, which) -> {
                        viewModel.resetAllData();
                        Toast.makeText(getContext(), "နမူနာ ဒေတာများ ပြန်လည် ထည့်ပြီးပါပြီ", Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("မလုပ်တော့ပါ", null)
                    .show();
        });

        return view;
    }
}
