package com.kush.ecosphere;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.kush.ecosphere.data.BillPreferences;
import com.kush.ecosphere.ui.AppliancesFragment;
import com.kush.ecosphere.ui.BudgetFragment;
import com.kush.ecosphere.ui.CalculatorFragment;
import com.kush.ecosphere.ui.ComparisonFragment;
import com.kush.ecosphere.ui.LoginActivity;
import com.kush.ecosphere.ui.PredictionFragment;

public class MainActivity extends AppCompatActivity {

    private MaterialToolbar topAppBar;
    private BillPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        BillPreferences.applySavedTheme(this);
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main);

        prefs = new BillPreferences(this);
        topAppBar = findViewById(R.id.topAppBar);
        BottomNavigationView bottomNav = findViewById(R.id.bottomNavigation);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            topAppBar.setPadding(systemBars.left, systemBars.top, systemBars.right, 0);
            bottomNav.setPadding(systemBars.left, 0, systemBars.right, systemBars.bottom);
            return insets;
        });

        topAppBar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_app_settings) {
                showAppSettingsDialog();
                return true;
            }
            return false;
        });

        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_calculator) {
                switchTab(new CalculatorFragment(), "Bill Calculator");
                return true;
            } else if (id == R.id.nav_appliances) {
                switchTab(new AppliancesFragment(), "Appliance Estimator");
                return true;
            } else if (id == R.id.nav_prediction) {
                switchTab(new PredictionFragment(), "Future Bill Prediction");
                return true;
            } else if (id == R.id.nav_comparison) {
                switchTab(new ComparisonFragment(), "Monthly Comparison");
                return true;
            } else if (id == R.id.nav_budget) {
                switchTab(new BudgetFragment(), "Budget Alerts");
                return true;
            }
            return false;
        });

        if (savedInstanceState == null) {
            bottomNav.setSelectedItemId(R.id.nav_calculator);
        }
    }

    private void showAppSettingsDialog() {
        String[] themeOptions = {"System Default", "Light Mode", "Dark Mode"};
        int currentMode = prefs.getThemeMode();

        new MaterialAlertDialogBuilder(this)
                .setTitle("App Settings — Theme")
                .setSingleChoiceItems(themeOptions, currentMode, (dialog, which) -> {
                    prefs.setThemeMode(which);
                    dialog.dismiss();
                })
                .setNeutralButton("Log Out", (dialog, which) -> {
                    startActivity(new Intent(MainActivity.this, LoginActivity.class));
                    finish();
                })
                .setNegativeButton("Close", null)
                .show();
    }

    private void switchTab(Fragment fragment, String subtitle) {
        topAppBar.setSubtitle(subtitle);
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }
}
