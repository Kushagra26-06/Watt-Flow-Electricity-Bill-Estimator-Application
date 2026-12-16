package com.kush.ecosphere.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.slider.Slider;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.kush.ecosphere.R;
import com.kush.ecosphere.data.BillPreferences;
import com.kush.ecosphere.logic.BillCalculator;
import com.kush.ecosphere.model.MonthlyBillRecord;
import com.kush.ecosphere.util.BudgetNotificationHelper;

import java.util.Calendar;
import java.util.Locale;
import java.util.UUID;

/**
 * Bill Calculator screen: calculates Estimated Bill = Units (kWh) * Rate (₹/unit),
 * shows the energy-charge-only disclaimer, checks against the monthly budget,
 * and allows saving an estimate into Monthly Comparison.
 */
public class CalculatorFragment extends Fragment {

    private BillPreferences prefs;
    private TextView tvEstimatedBill;
    private TextView tvFormulaBreakdown;
    private MaterialCardView cardBudgetBanner;
    private TextView tvBudgetBannerTitle;
    private TextView tvBudgetBannerSubtitle;
    private TextInputLayout tilUnits;
    private TextInputLayout tilRate;
    private TextInputEditText etUnits;
    private TextInputEditText etRate;
    private TextView tvWhatIfHeadline;
    private TextView tvPersonalizedTip;
    private Slider sliderWhatIf;

    private double lastValidUnits = 250.0;
    private double lastValidRate = 6.0;
    private double lastCalculatedBill = 1500.0;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_calculator, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        prefs = new BillPreferences(requireContext());

        tvEstimatedBill = view.findViewById(R.id.tvEstimatedBill);
        tvFormulaBreakdown = view.findViewById(R.id.tvFormulaBreakdown);
        cardBudgetBanner = view.findViewById(R.id.cardBudgetBanner);
        tvBudgetBannerTitle = view.findViewById(R.id.tvBudgetBannerTitle);
        tvBudgetBannerSubtitle = view.findViewById(R.id.tvBudgetBannerSubtitle);
        tilUnits = view.findViewById(R.id.tilUnits);
        tilRate = view.findViewById(R.id.tilRate);
        etUnits = view.findViewById(R.id.etUnits);
        etRate = view.findViewById(R.id.etRate);
        tvWhatIfHeadline = view.findViewById(R.id.tvWhatIfHeadline);
        tvPersonalizedTip = view.findViewById(R.id.tvPersonalizedTip);
        sliderWhatIf = view.findViewById(R.id.sliderWhatIf);

        sliderWhatIf.addOnChangeListener((slider, value, fromUser) -> updateWhatIfSimulator());

        lastValidUnits = prefs.getLatestUnits();
        lastValidRate = prefs.getDefaultRate();
        etUnits.setText(BillCalculator.formatUnits(lastValidUnits).replace(",", ""));
        etRate.setText(formatPlainNumber(lastValidRate));

        setupQuickChips(view);
        setupInputWatchers();

        MaterialButton btnCalculate = view.findViewById(R.id.btnCalculate);
        btnCalculate.setOnClickListener(v -> {
            recalculate(true);
            if (prefs.isNotificationsEnabled()) {
                BillCalculator.BudgetEvaluation eval = BillCalculator.evaluateBudget(
                        lastCalculatedBill,
                        prefs.getMonthlyBudget(),
                        prefs.getAlertThresholdPercent()
                );
                BudgetNotificationHelper.sendBudgetAlertIfPermitted(
                        requireContext(),
                        lastCalculatedBill,
                        prefs.getMonthlyBudget(),
                        eval.level
                );
            }
        });

        MaterialButton btnSaveToMonth = view.findViewById(R.id.btnSaveToMonth);
        btnSaveToMonth.setOnClickListener(v -> showSaveMonthDialog());

        recalculate(false);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (prefs != null) {
            double savedUnits = prefs.getLatestUnits();
            if (Math.abs(savedUnits - lastValidUnits) > 0.05) {
                lastValidUnits = savedUnits;
                etUnits.setText(BillCalculator.formatUnits(savedUnits).replace(",", ""));
            }
            updateBudgetBanner(lastCalculatedBill);
            updateWhatIfSimulator();
        }
    }

    private void setupQuickChips(View root) {
        Chip chip100 = root.findViewById(R.id.chip100);
        Chip chip250 = root.findViewById(R.id.chip250);
        Chip chip400 = root.findViewById(R.id.chip400);
        Chip chip600 = root.findViewById(R.id.chip600);

        chip100.setOnClickListener(v -> etUnits.setText("100"));
        chip250.setOnClickListener(v -> etUnits.setText("250"));
        chip400.setOnClickListener(v -> etUnits.setText("400"));
        chip600.setOnClickListener(v -> etUnits.setText("600"));
    }

    private void setupInputWatchers() {
        TextWatcher watcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                recalculate(false);
            }
        };
        etUnits.addTextChangedListener(watcher);
        etRate.addTextChangedListener(watcher);
    }

    private void recalculate(boolean showErrors) {
        String unitsStr = etUnits.getText() != null ? etUnits.getText().toString().trim() : "";
        String rateStr = etRate.getText() != null ? etRate.getText().toString().trim() : "";

        Double units = parsePositiveOrZero(unitsStr);
        Double rate = parsePositiveOrZero(rateStr);

        if (units == null) {
            if (showErrors) {
                tilUnits.setError("Enter valid units (kWh)");
            }
            return;
        } else {
            tilUnits.setError(null);
        }

        if (rate == null) {
            if (showErrors) {
                tilRate.setError("Enter valid rate");
            }
            return;
        } else {
            tilRate.setError(null);
        }

        lastValidUnits = units;
        lastValidRate = rate;
        lastCalculatedBill = BillCalculator.calculateEnergyCharge(units, rate);

        prefs.setLatestEstimate(units, lastCalculatedBill);
        prefs.setDefaultRate(rate);

        tvEstimatedBill.setText(BillCalculator.formatRupees(lastCalculatedBill));
        tvFormulaBreakdown.setText(String.format(
                Locale.getDefault(),
                "%s units × %s/unit",
                BillCalculator.formatUnits(units),
                BillCalculator.formatRupees(rate)
        ));

        updateBudgetBanner(lastCalculatedBill);
        updateWhatIfSimulator();
    }

    private void updateWhatIfSimulator() {
        if (sliderWhatIf == null || tvWhatIfHeadline == null || tvPersonalizedTip == null) {
            return;
        }
        double dailyCut = sliderWhatIf.getValue();
        BillCalculator.SavingsSimulation sim = BillCalculator.simulateDailySavings(dailyCut, lastValidRate);

        tvWhatIfHeadline.setText(String.format(
                Locale.getDefault(),
                "Cut %.1f kWh/day → Save %s/mo (%s/yr)",
                dailyCut,
                BillCalculator.formatRupees(sim.monthlyCostSaved),
                BillCalculator.formatRupees(sim.yearlyCostSaved)
        ));

        String tip;
        if (lastValidUnits >= 400) {
            tip = String.format(
                    Locale.getDefault(),
                    "High usage tip: Reducing %s kWh/month saves %s/month. Setting AC to 24°C and limiting geyser standby time can cut 1–2 kWh/day.",
                    BillCalculator.formatUnits(sim.monthlyKwhSaved),
                    BillCalculator.formatRupees(sim.monthlyCostSaved)
            );
        } else if (lastValidUnits >= 200) {
            tip = String.format(
                    Locale.getDefault(),
                    "Tip: Reducing %s kWh/month saves %s/month. Unplugging idle chargers, TVs, and switching to LED bulbs helps reach this easily.",
                    BillCalculator.formatUnits(sim.monthlyKwhSaved),
                    BillCalculator.formatRupees(sim.monthlyCostSaved)
            );
        } else {
            tip = String.format(
                    Locale.getDefault(),
                    "Great efficiency! Cutting %s kWh/month still saves an extra %s/month (%s/year).",
                    BillCalculator.formatUnits(sim.monthlyKwhSaved),
                    BillCalculator.formatRupees(sim.monthlyCostSaved),
                    BillCalculator.formatRupees(sim.yearlyCostSaved)
            );
        }
        tvPersonalizedTip.setText(tip);
    }

    private void updateBudgetBanner(double estimatedBill) {
        double budget = prefs.getMonthlyBudget();
        int threshold = prefs.getAlertThresholdPercent();
        BillCalculator.BudgetEvaluation eval = BillCalculator.evaluateBudget(estimatedBill, budget, threshold);

        int bgColor;
        int textColor;
        String title;
        String subtitle;

        if (eval.level == BillCalculator.BudgetAlertLevel.EXCEEDED) {
            bgColor = ContextCompat.getColor(requireContext(), R.color.status_exceeded_bg);
            textColor = ContextCompat.getColor(requireContext(), R.color.status_exceeded_text);
            title = "Budget Alert: Monthly Budget Exceeded";
            subtitle = String.format(
                    Locale.getDefault(),
                    "%.0f%% of %s budget used (over by %s)",
                    eval.percentUsed,
                    BillCalculator.formatRupees(budget),
                    BillCalculator.formatRupees(Math.abs(eval.remainingAmount))
            );
        } else if (eval.level == BillCalculator.BudgetAlertLevel.APPROACHING) {
            bgColor = ContextCompat.getColor(requireContext(), R.color.status_warning_bg);
            textColor = ContextCompat.getColor(requireContext(), R.color.status_warning_text);
            title = "Budget Alert: Approaching Limit";
            subtitle = String.format(
                    Locale.getDefault(),
                    "%.0f%% of %s budget used (%s remaining)",
                    eval.percentUsed,
                    BillCalculator.formatRupees(budget),
                    BillCalculator.formatRupees(eval.remainingAmount)
            );
        } else {
            bgColor = ContextCompat.getColor(requireContext(), R.color.status_safe_bg);
            textColor = ContextCompat.getColor(requireContext(), R.color.status_safe_text);
            title = "Within Monthly Budget";
            subtitle = String.format(
                    Locale.getDefault(),
                    "%.0f%% of %s budget used (%s remaining)",
                    eval.percentUsed,
                    BillCalculator.formatRupees(budget),
                    BillCalculator.formatRupees(eval.remainingAmount)
            );
        }

        cardBudgetBanner.setCardBackgroundColor(bgColor);
        tvBudgetBannerTitle.setTextColor(textColor);
        tvBudgetBannerSubtitle.setTextColor(textColor);
        tvBudgetBannerTitle.setText(title);
        tvBudgetBannerSubtitle.setText(subtitle);
    }

    private void showSaveMonthDialog() {
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_save_month, null);
        Spinner spMonth = dialogView.findViewById(R.id.spMonth);
        TextInputEditText etYear = dialogView.findViewById(R.id.etYear);

        String[] months = {
                "January", "February", "March", "April", "May", "June",
                "July", "August", "September", "October", "November", "December"
        };
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_dropdown_item,
                months
        );
        spMonth.setAdapter(adapter);

        Calendar cal = Calendar.getInstance();
        spMonth.setSelection(cal.get(Calendar.MONTH));
        etYear.setText(String.valueOf(cal.get(Calendar.YEAR)));

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Save Estimate to Month")
                .setMessage("Save " + BillCalculator.formatRupees(lastCalculatedBill)
                        + " (" + BillCalculator.formatUnits(lastValidUnits) + " kWh) for comparison.")
                .setView(dialogView)
                .setPositiveButton("Save", (d, which) -> {
                    int month1Based = spMonth.getSelectedItemPosition() + 1;
                    int year = cal.get(Calendar.YEAR);
                    try {
                        String yrText = etYear.getText() != null ? etYear.getText().toString().trim() : "";
                        if (!yrText.isEmpty()) {
                            year = Integer.parseInt(yrText);
                        }
                    } catch (NumberFormatException ignored) {
                    }
                    String label = BillPreferences.formatMonthLabel(month1Based, year);
                    MonthlyBillRecord record = new MonthlyBillRecord(
                            UUID.randomUUID().toString(),
                            label,
                            year,
                            month1Based,
                            lastValidUnits,
                            lastValidRate,
                            lastCalculatedBill,
                            true
                    );
                    prefs.upsertMonthlyRecord(record);
                    Toast.makeText(requireContext(), "Saved " + label + " estimate", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Nullable
    private static Double parsePositiveOrZero(String text) {
        if (text.isEmpty()) {
            return null;
        }
        try {
            double val = Double.parseDouble(text);
            return val >= 0 ? val : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String formatPlainNumber(double value) {
        if (Math.abs(value - Math.rint(value)) < 0.005) {
            return String.valueOf((long) Math.rint(value));
        }
        return String.format(Locale.US, "%.2f", value);
    }
}
