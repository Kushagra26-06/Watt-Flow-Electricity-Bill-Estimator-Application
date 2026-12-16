package com.kush.ecosphere.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;
import com.kush.ecosphere.R;
import com.kush.ecosphere.data.BillPreferences;
import com.kush.ecosphere.logic.BillCalculator;
import com.kush.ecosphere.model.MonthlyBillRecord;
import com.kush.ecosphere.util.PdfReportGenerator;

import java.io.IOException;

import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Monthly Comparison screen: compares electricity bills and consumption (kWh)
 * across different months with summary statistics, a bar chart, and editable history.
 */
public class ComparisonFragment extends Fragment {

    private BillPreferences prefs;
    private TextView tvAvgBill;
    private TextView tvAvgUnits;
    private TextView tvMomChange;
    private TextView tvMomSubtitle;
    private MonthlyBarChartView barChartView;
    private MonthlyBillAdapter adapter;
    private boolean showUnitsInChart = false;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_comparison, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        prefs = new BillPreferences(requireContext());

        tvAvgBill = view.findViewById(R.id.tvAvgBill);
        tvAvgUnits = view.findViewById(R.id.tvAvgUnits);
        tvMomChange = view.findViewById(R.id.tvMomChange);
        tvMomSubtitle = view.findViewById(R.id.tvMomSubtitle);
        barChartView = view.findViewById(R.id.barChartView);

        RecyclerView rv = view.findViewById(R.id.rvMonthlyBills);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new MonthlyBillAdapter(record -> {
            prefs.deleteMonthlyRecord(record.getId());
            refreshData();
        });
        rv.setAdapter(adapter);

        MaterialButtonToggleGroup toggleGroup = view.findViewById(R.id.toggleChartMode);
        toggleGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                showUnitsInChart = (checkedId == R.id.btnChartUnits);
                barChartView.setData(prefs.getMonthlyRecords(), showUnitsInChart);
            }
        });

        ExtendedFloatingActionButton fab = view.findViewById(R.id.fabAddMonth);
        fab.setOnClickListener(v -> showAddMonthDialog());

        MaterialButton btnExportPdf = view.findViewById(R.id.btnExportPdf);
        btnExportPdf.setOnClickListener(v -> exportPdfReport());

        refreshData();
    }

    private void exportPdfReport() {
        try {
            Uri pdfUri = PdfReportGenerator.generateMonthlyReportPdf(
                    requireContext(),
                    prefs.getMonthlyRecords(),
                    prefs.getAppliances(),
                    prefs.getDefaultRate(),
                    prefs.getMonthlyBudget()
            );
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("application/pdf");
            shareIntent.putExtra(Intent.EXTRA_STREAM, pdfUri);
            shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Electricity Bill Monthly Report");
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(shareIntent, "Share or Save PDF Report"));
        } catch (IOException e) {
            Toast.makeText(requireContext(), "Failed to generate PDF report", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (prefs != null) {
            refreshData();
        }
    }

    private void refreshData() {
        List<MonthlyBillRecord> records = prefs.getMonthlyRecords();
        adapter.submitList(records);
        barChartView.setData(records, showUnitsInChart);

        if (records.isEmpty()) {
            tvAvgBill.setText("₹0");
            tvAvgUnits.setText("0 kWh / month");
            tvMomChange.setText("--");
            tvMomSubtitle.setText("Add months to compare");
            return;
        }

        double totalBill = 0;
        double totalUnits = 0;
        for (MonthlyBillRecord r : records) {
            totalBill += r.getTotalAmount();
            totalUnits += r.getUnitsKwh();
        }
        double avgBill = totalBill / records.size();
        double avgUnits = totalUnits / records.size();

        tvAvgBill.setText(BillCalculator.formatRupees(avgBill));
        tvAvgUnits.setText(String.format(
                Locale.getDefault(),
                "%s kWh / month",
                BillCalculator.formatUnits(avgUnits)
        ));

        if (records.size() >= 2) {
            MonthlyBillRecord latest = records.get(records.size() - 1);
            MonthlyBillRecord prev = records.get(records.size() - 2);
            if (prev.getTotalAmount() > 0) {
                double pct = ((latest.getTotalAmount() - prev.getTotalAmount()) / prev.getTotalAmount()) * 100.0;
                String sign = pct >= 0 ? "+" : "";
                tvMomChange.setText(String.format(Locale.getDefault(), "%s%.1f%%", sign, pct));
                tvMomSubtitle.setText(latest.getMonthLabel() + " vs " + prev.getMonthLabel());
            } else {
                tvMomChange.setText("--");
                tvMomSubtitle.setText("vs previous month");
            }
        } else {
            tvMomChange.setText("--");
            tvMomSubtitle.setText("Need 2+ months");
        }
    }

    private void showAddMonthDialog() {
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_month_bill, null);
        Spinner spMonth = dialogView.findViewById(R.id.spAddMonth);
        TextInputEditText etYear = dialogView.findViewById(R.id.etAddYear);
        TextInputEditText etUnits = dialogView.findViewById(R.id.etAddUnits);
        TextInputEditText etRate = dialogView.findViewById(R.id.etAddRate);

        String[] months = {
                "January", "February", "March", "April", "May", "June",
                "July", "August", "September", "October", "November", "December"
        };
        spMonth.setAdapter(new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_dropdown_item,
                months
        ));

        Calendar cal = Calendar.getInstance();
        spMonth.setSelection(cal.get(Calendar.MONTH));
        etYear.setText(String.valueOf(cal.get(Calendar.YEAR)));
        etRate.setText(String.valueOf((long) Math.rint(prefs.getDefaultRate())));

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Add Monthly Record")
                .setView(dialogView)
                .setPositiveButton("Save", (d, which) -> {
                    String unitsStr = etUnits.getText() != null ? etUnits.getText().toString().trim() : "";
                    String rateStr = etRate.getText() != null ? etRate.getText().toString().trim() : "";
                    String yearStr = etYear.getText() != null ? etYear.getText().toString().trim() : "";

                    if (unitsStr.isEmpty() || rateStr.isEmpty()) {
                        Toast.makeText(requireContext(), "Please enter units and rate", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    try {
                        double units = Double.parseDouble(unitsStr);
                        double rate = Double.parseDouble(rateStr);
                        int year = yearStr.isEmpty() ? cal.get(Calendar.YEAR) : Integer.parseInt(yearStr);
                        int month1Based = spMonth.getSelectedItemPosition() + 1;
                        double total = BillCalculator.calculateEnergyCharge(units, rate);

                        MonthlyBillRecord record = new MonthlyBillRecord(
                                UUID.randomUUID().toString(),
                                BillPreferences.formatMonthLabel(month1Based, year),
                                year,
                                month1Based,
                                units,
                                rate,
                                total,
                                false
                        );
                        prefs.upsertMonthlyRecord(record);
                        refreshData();
                    } catch (NumberFormatException e) {
                        Toast.makeText(requireContext(), "Invalid number entered", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
