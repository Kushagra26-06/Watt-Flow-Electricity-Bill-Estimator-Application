package com.kush.ecosphere.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;
import com.kush.ecosphere.R;
import com.kush.ecosphere.data.BillPreferences;
import com.kush.ecosphere.logic.BillCalculator;
import com.kush.ecosphere.model.ApplianceItem;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Appliance-Wise Usage Estimator screen: shows each household appliance's
 * monthly kWh, cost, and percentage share of total consumption.
 */
public class AppliancesFragment extends Fragment {

    private BillPreferences prefs;
    private TextView tvTotalCost;
    private TextView tvTotalKwh;
    private TextView tvTopConsumer;
    private ApplianceAdapter adapter;
    private double currentTotalKwh = 0.0;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_appliances, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        prefs = new BillPreferences(requireContext());

        tvTotalCost = view.findViewById(R.id.tvTotalApplianceCost);
        tvTotalKwh = view.findViewById(R.id.tvTotalApplianceKwh);
        tvTopConsumer = view.findViewById(R.id.tvTopConsumer);

        RecyclerView rv = view.findViewById(R.id.rvAppliances);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new ApplianceAdapter(item -> {
            prefs.deleteAppliance(item.getId());
            refreshData();
        });
        rv.setAdapter(adapter);

        MaterialButton btnApply = view.findViewById(R.id.btnApplyToCalculator);
        btnApply.setOnClickListener(v -> {
            double rate = prefs.getDefaultRate();
            double cost = BillCalculator.calculateEnergyCharge(currentTotalKwh, rate);
            prefs.setLatestEstimate(currentTotalKwh, cost);
            BottomNavigationView nav = requireActivity().findViewById(R.id.bottomNavigation);
            if (nav != null) {
                nav.setSelectedItemId(R.id.nav_calculator);
            }
        });

        ExtendedFloatingActionButton fab = view.findViewById(R.id.fabAddAppliance);
        fab.setOnClickListener(v -> showAddApplianceDialog());

        refreshData();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (prefs != null) {
            refreshData();
        }
    }

    private void refreshData() {
        List<ApplianceItem> appliances = prefs.getAppliances();
        double rate = prefs.getDefaultRate();

        double totalKwh = 0;
        for (ApplianceItem item : appliances) {
            totalKwh += item.getMonthlyKwh();
        }
        currentTotalKwh = totalKwh;
        double totalCost = BillCalculator.calculateEnergyCharge(totalKwh, rate);

        tvTotalCost.setText(String.format(
                Locale.getDefault(),
                "%s / mo",
                BillCalculator.formatRupees(totalCost)
        ));
        tvTotalKwh.setText(String.format(
                Locale.getDefault(),
                "%s kWh / month • at %s/unit",
                BillCalculator.formatUnits(totalKwh),
                BillCalculator.formatRupees(rate)
        ));

        if (appliances.isEmpty()) {
            tvTopConsumer.setText("Add appliances to see breakdown");
        } else {
            ApplianceItem top = appliances.get(0);
            int topPct = totalKwh > 0 ? (int) Math.round((top.getMonthlyKwh() / totalKwh) * 100.0) : 0;
            tvTopConsumer.setText(String.format(
                    Locale.getDefault(),
                    "Top consumer: %s (%d%%)",
                    top.getName(),
                    topPct
            ));
        }

        adapter.submitList(appliances, totalKwh, rate);
    }

    private void showAddApplianceDialog() {
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_appliance, null);
        TextInputEditText etName = dialogView.findViewById(R.id.etApplianceName);
        TextInputEditText etWatts = dialogView.findViewById(R.id.etApplianceWatts);
        TextInputEditText etQty = dialogView.findViewById(R.id.etApplianceQty);
        TextInputEditText etHours = dialogView.findViewById(R.id.etApplianceHours);

        dialogView.findViewById(R.id.chipPresetAc).setOnClickListener(v -> {
            etName.setText("Air Conditioner (1.5T)");
            etWatts.setText("1500");
            etQty.setText("1");
            etHours.setText("6");
        });
        dialogView.findViewById(R.id.chipPresetFridge).setOnClickListener(v -> {
            etName.setText("Refrigerator");
            etWatts.setText("180");
            etQty.setText("1");
            etHours.setText("12");
        });
        dialogView.findViewById(R.id.chipPresetFan).setOnClickListener(v -> {
            etName.setText("Ceiling Fan");
            etWatts.setText("75");
            etQty.setText("2");
            etHours.setText("8");
        });
        dialogView.findViewById(R.id.chipPresetGeyser).setOnClickListener(v -> {
            etName.setText("Water Geyser");
            etWatts.setText("2000");
            etQty.setText("1");
            etHours.setText("0.5");
        });
        dialogView.findViewById(R.id.chipPresetWasher).setOnClickListener(v -> {
            etName.setText("Washing Machine");
            etWatts.setText("500");
            etQty.setText("1");
            etHours.setText("1");
        });

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Add Electrical Appliance")
                .setView(dialogView)
                .setPositiveButton("Add", (d, which) -> {
                    String name = etName.getText() != null ? etName.getText().toString().trim() : "";
                    String wattsStr = etWatts.getText() != null ? etWatts.getText().toString().trim() : "";
                    String qtyStr = etQty.getText() != null ? etQty.getText().toString().trim() : "";
                    String hoursStr = etHours.getText() != null ? etHours.getText().toString().trim() : "";

                    if (name.isEmpty() || wattsStr.isEmpty() || qtyStr.isEmpty() || hoursStr.isEmpty()) {
                        Toast.makeText(requireContext(), "Please fill all appliance fields", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    try {
                        double watts = Double.parseDouble(wattsStr);
                        int qty = Integer.parseInt(qtyStr);
                        double hours = Double.parseDouble(hoursStr);
                        if (watts <= 0 || qty <= 0 || hours <= 0 || hours > 24) {
                            Toast.makeText(requireContext(), "Enter valid positive values (hours <= 24)", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        prefs.addAppliance(new ApplianceItem(
                                UUID.randomUUID().toString(),
                                name,
                                watts,
                                qty,
                                hours
                        ));
                        refreshData();
                    } catch (NumberFormatException e) {
                        Toast.makeText(requireContext(), "Invalid number entered", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
