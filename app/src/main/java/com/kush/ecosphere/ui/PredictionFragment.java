package com.kush.ecosphere.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.kush.ecosphere.R;
import com.kush.ecosphere.data.BillPreferences;
import com.kush.ecosphere.logic.BillCalculator;
import com.kush.ecosphere.util.BudgetNotificationHelper;

import java.util.Calendar;
import java.util.Locale;

/**
 * Future Bill Prediction screen: estimates month-end consumption and bill
 * using units consumed so far, days elapsed, total days in the billing month,
 * and the electricity tariff rate.
 */
public class PredictionFragment extends Fragment {

    private BillPreferences prefs;
    private TextView tvProjectedBill;
    private TextView tvProjectedUnits;
    private TextView tvDailyAverage;
    private MaterialCardView cardPredictionBudget;
    private TextView tvPredictionBudgetTitle;
    private TextView tvPredictionBudgetSubtitle;

    private TextInputLayout tilUnitsSoFar;
    private TextInputLayout tilDaysElapsed;
    private TextInputLayout tilTotalDays;
    private TextInputLayout tilPredictRate;

    private TextInputEditText etUnitsSoFar;
    private TextInputEditText etDaysElapsed;
    private TextInputEditText etTotalDays;
    private TextInputEditText etPredictRate;

    private double lastProjectedBill = 0.0;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_prediction, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        prefs = new BillPreferences(requireContext());

        tvProjectedBill = view.findViewById(R.id.tvProjectedBill);
        tvProjectedUnits = view.findViewById(R.id.tvProjectedUnits);
        tvDailyAverage = view.findViewById(R.id.tvDailyAverage);
        cardPredictionBudget = view.findViewById(R.id.cardPredictionBudget);
        tvPredictionBudgetTitle = view.findViewById(R.id.tvPredictionBudgetTitle);
        tvPredictionBudgetSubtitle = view.findViewById(R.id.tvPredictionBudgetSubtitle);

        tilUnitsSoFar = view.findViewById(R.id.tilUnitsSoFar);
        tilDaysElapsed = view.findViewById(R.id.tilDaysElapsed);
        tilTotalDays = view.findViewById(R.id.tilTotalDays);
        tilPredictRate = view.findViewById(R.id.tilPredictRate);

        etUnitsSoFar = view.findViewById(R.id.etUnitsSoFar);
        etDaysElapsed = view.findViewById(R.id.etDaysElapsed);
        etTotalDays = view.findViewById(R.id.etTotalDays);
        etPredictRate = view.findViewById(R.id.etPredictRate);

        Calendar cal = Calendar.getInstance();
        int dayOfMonth = Math.max(1, cal.get(Calendar.DAY_OF_MONTH));
        int maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH);

        etDaysElapsed.setText(String.valueOf(dayOfMonth));
        etTotalDays.setText(String.valueOf(maxDays));
        etPredictRate.setText(formatPlainNumber(prefs.getDefaultRate()));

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
        etUnitsSoFar.addTextChangedListener(watcher);
        etDaysElapsed.addTextChangedListener(watcher);
        etTotalDays.addTextChangedListener(watcher);
        etPredictRate.addTextChangedListener(watcher);

        MaterialButton btnPredict = view.findViewById(R.id.btnPredict);
        btnPredict.setOnClickListener(v -> {
            recalculate(true);
            if (prefs.isNotificationsEnabled() && lastProjectedBill > 0) {
                BillCalculator.BudgetEvaluation eval = BillCalculator.evaluateBudget(
                        lastProjectedBill,
                        prefs.getMonthlyBudget(),
                        prefs.getAlertThresholdPercent()
                );
                BudgetNotificationHelper.sendBudgetAlertIfPermitted(
                        requireContext(),
                        lastProjectedBill,
                        prefs.getMonthlyBudget(),
                        eval.level
                );
            }
        });

        recalculate(false);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (prefs != null) {
            etPredictRate.setText(formatPlainNumber(prefs.getDefaultRate()));
            recalculate(false);
        }
    }

    private void recalculate(boolean showErrors) {
        Double units = parseDouble(etUnitsSoFar);
        Integer daysElapsed = parseInt(etDaysElapsed);
        Integer totalDays = parseInt(etTotalDays);
        Double rate = parseDouble(etPredictRate);

        if (units == null || units < 0) {
            if (showErrors) tilUnitsSoFar.setError("Enter valid units");
            return;
        }
        tilUnitsSoFar.setError(null);

        if (daysElapsed == null || daysElapsed <= 0) {
            if (showErrors) tilDaysElapsed.setError("Must be > 0");
            return;
        }
        tilDaysElapsed.setError(null);

        if (totalDays == null || totalDays <= 0 || daysElapsed > totalDays) {
            if (showErrors) tilTotalDays.setError("Must be >= days elapsed");
            return;
        }
        tilTotalDays.setError(null);

        if (rate == null || rate < 0) {
            if (showErrors) tilPredictRate.setError("Enter valid rate");
            return;
        }
        tilPredictRate.setError(null);

        BillCalculator.PredictionResult result = BillCalculator.predictMonthEnd(
                units,
                daysElapsed,
                totalDays,
                rate
        );
        lastProjectedBill = result.projectedTotalBill;

        tvProjectedBill.setText(BillCalculator.formatRupees(result.projectedTotalBill));
        tvProjectedUnits.setText(String.format(
                Locale.getDefault(),
                "Projected consumption: %s kWh",
                BillCalculator.formatUnits(result.projectedTotalUnits)
        ));
        tvDailyAverage.setText(String.format(
                Locale.getDefault(),
                "Daily average: %s kWh/day (%s/day)",
                BillCalculator.formatUnits(result.dailyAverageUnits),
                BillCalculator.formatRupees(result.dailyAverageCost)
        ));

        updateBudgetCard(result.projectedTotalBill);
    }

    private void updateBudgetCard(double projectedBill) {
        double budget = prefs.getMonthlyBudget();
        int threshold = prefs.getAlertThresholdPercent();
        BillCalculator.BudgetEvaluation eval = BillCalculator.evaluateBudget(projectedBill, budget, threshold);

        int bgColor;
        int textColor;
        String title;
        String subtitle;

        if (eval.level == BillCalculator.BudgetAlertLevel.EXCEEDED) {
            bgColor = ContextCompat.getColor(requireContext(), R.color.status_exceeded_bg);
            textColor = ContextCompat.getColor(requireContext(), R.color.status_exceeded_text);
            title = "Projected to Exceed Budget";
            subtitle = String.format(
                    Locale.getDefault(),
                    "Month-end bill is %.0f%% of %s budget (over by %s)",
                    eval.percentUsed,
                    BillCalculator.formatRupees(budget),
                    BillCalculator.formatRupees(Math.abs(eval.remainingAmount))
            );
        } else if (eval.level == BillCalculator.BudgetAlertLevel.APPROACHING) {
            bgColor = ContextCompat.getColor(requireContext(), R.color.status_warning_bg);
            textColor = ContextCompat.getColor(requireContext(), R.color.status_warning_text);
            title = "Projected to Approach Budget";
            subtitle = String.format(
                    Locale.getDefault(),
                    "Month-end bill is %.0f%% of %s budget (%s headroom)",
                    eval.percentUsed,
                    BillCalculator.formatRupees(budget),
                    BillCalculator.formatRupees(eval.remainingAmount)
            );
        } else {
            bgColor = ContextCompat.getColor(requireContext(), R.color.status_safe_bg);
            textColor = ContextCompat.getColor(requireContext(), R.color.status_safe_text);
            title = "On Track Within Budget";
            subtitle = String.format(
                    Locale.getDefault(),
                    "Projected to use %.0f%% of %s monthly budget",
                    eval.percentUsed,
                    BillCalculator.formatRupees(budget)
            );
        }

        cardPredictionBudget.setCardBackgroundColor(bgColor);
        tvPredictionBudgetTitle.setTextColor(textColor);
        tvPredictionBudgetSubtitle.setTextColor(textColor);
        tvPredictionBudgetTitle.setText(title);
        tvPredictionBudgetSubtitle.setText(subtitle);
    }

    @Nullable
    private static Double parseDouble(TextInputEditText et) {
        if (et.getText() == null) return null;
        String s = et.getText().toString().trim();
        if (s.isEmpty()) return null;
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Nullable
    private static Integer parseInt(TextInputEditText et) {
        if (et.getText() == null) return null;
        String s = et.getText().toString().trim();
        if (s.isEmpty()) return null;
        try {
            return Integer.parseInt(s);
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
