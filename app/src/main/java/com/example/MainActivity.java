package com.example;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.ui.fragments.CustomerFragment;
import com.example.ui.fragments.HomeFragment;
import com.example.ui.fragments.ProductFragment;
import com.example.ui.fragments.ReportFragment;
import com.example.ui.fragments.SaleFragment;
import com.example.ui.fragments.SettingsFragment;
import com.example.viewmodel.PosViewModel;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    private PosViewModel viewModel;
    private BottomNavigationView bottomNav;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        viewModel = new ViewModelProvider(this).get(PosViewModel.class);

        bottomNav = findViewById(R.id.bottom_navigation);

        bottomNav.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            Fragment selectedFragment = null;

            if (itemId == R.id.nav_home) {
                selectedFragment = new HomeFragment();
            } else if (itemId == R.id.nav_sale) {
                selectedFragment = new SaleFragment();
            } else if (itemId == R.id.nav_products) {
                selectedFragment = new ProductFragment();
            } else if (itemId == R.id.nav_customers) {
                selectedFragment = new CustomerFragment();
            } else if (itemId == R.id.nav_report) {
                selectedFragment = new ReportFragment();
            }

            if (selectedFragment != null) {
                getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container, selectedFragment)
                        .commit();
                return true;
            }
            return false;
        });

        // Default screen
        if (savedInstanceState == null) {
            bottomNav.setSelectedItemId(R.id.nav_home);
        }
    }

    public void navigateToTab(int menuId) {
        bottomNav.setSelectedItemId(menuId);
    }

    public void openSettings() {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, new SettingsFragment())
                .commit();
    }
}
