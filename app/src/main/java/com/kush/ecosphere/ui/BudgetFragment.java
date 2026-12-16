package com.kush.ecosphere.ui;

import android.Manifest;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.slider.Slider;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.kush.ecosphere.R;
import com.kush.ecosphere.data.BillPreferences;
import com.kush.ecosphere.logic.BillCalculator;
import com.kush.ecosphere.util.BudgetNotificationHelper;

import java.util.Locale;

/**
 * Budget Alerts screen: configure monthly budget, warning threshold %,
 * default tariff rate, and local notification alerts.
 */
public class BudgetFragment extends Fragment {

    private BillPreferences prefs;
    private MaterialCardView cardBudgetStatus;
    private TextView tvBudgetStatusTitle;
    private TextView tvBudgetStatusAmount;
    private TextView tvBudgetStatusSubtitle;
    private LinearProgressIndicator progressBudget;

    private TextInputLayout tilMonthlyBudget;
    private TextInputLayout tilDefaultRate;
    private TextInputEditText etMonthlyBudget;
    private TextInputEditText etDefaultRate;
    private TextView tvThresholdLabel;
    private Slider sliderThreshold;
    private MaterialSwitch switchNotifications;

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    Toast.makeText(requireContext(), "Budget notification alerts enabled", Toast.LENGTH_SHORT).show();
                } else {
                    switchNotifications.setChecked(false);
                    prefs.setNotificationsEnabled(false);
                    Toast.makeText(requireContext(), "Notification permission denied", Toast.LENGTH_SHORT).show();
                }
            });

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_budget, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        prefs = new BillPreferences(requireContext());

        cardBudgetStatus = view.findViewById(R.id.cardBudgetStatus);
        tvBudgetStatusTitle = view.findViewById(R.id.tvBudgetStatusTitle);
        tvBudgetStatusAmount = view.findViewById(R.id.tvBudgetStatusAmount);
        tvBudgetStatusSubtitle = view.findViewById(R.id.tvBudgetStatusSubtitle);
        progressBudget = view.findViewById(R.id.progressBudget);

        tilMonthlyBudget = view.findViewById(R.id.tilMonthlyBudget);
        tilDefaultRate = view.findViewById(R.id.tilDefaultRate);
        etMonthlyBudget = view.findViewById(R.id.etMonthlyBudget);
        etDefaultRate = view.findViewById(R.id.etDefaultRate);
        tvThresholdLabel = view.findViewById(R.id.tvThresholdLabel);
        sliderThreshold = view.findViewById(R.id.sliderThreshold);
        switchNotifications = view.findViewById(R.id.switchNotifications);

        etMonthlyBudget.setText(formatPlainNumber(prefs.getMonthlyBudget()));
        etDefaultRate.setText(formatPlainNumber(prefs.getDefaultRate()));

        int threshold = prefs.getAlertThresholdPercent();
        sliderThreshold.setValue(Math.max(50f, Math.min(95f, threshold)));
        tvThresholdLabel.setText(String.format(Locale.getDefault(), "Warn me at %d%% of budget", threshold));

        sliderThreshold.addOnChangeListener((slider, value, fromUser) ->
                tvThresholdLabel.setText(String.format(Locale.getDefault(), "Warn me at %d%% of budget", (int) value))
        );

        switchNotifications.setChecked(prefs.isNotificationsEnabled());
        switchNotifications.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.setNotificationsEnabled(isChecked);
            if (isChecked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    && !BudgetNotificationHelper.hasNotificationPermission(requireContext())) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        });

        MaterialButton btnSaveBudget = view.findViewById(R.id.btnSaveBudget);
        btnSaveBudget.setOnClickListener(v -> saveSettings());

        MaterialButton btnTestAlert = view.findViewById(R.id.btnTestAlert);
        btnTestAlert.setOnClickListener(v -> triggerTestAlert());

        updateStatusCard();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (prefs != null) {
            updateStatusCard();
        }
    }

    private void saveSettings() {
        String budgetStr = etMonthlyBudget.getText() != null ? etMonthlyBudget.getText().toString().trim() : "";
        String rateStr = etDefaultRate.getText() != null ? etDefaultRate.getText().toString().trim() : "";

        Double budget = parsePositive(budgetStr);
        Double rate = parsePositive(rateStr);

        if (budget == null) {
            tilMonthlyBudget.setError("Enter a valid budget > 0");
            return;
        }
        tilMonthlyBudget.setError(null);

        if (rate == null) {
            tilDefaultRate.setError("Enter a valid rate > 0");
            return;
        }
        tilDefaultRate.setError(null);

        prefs.setMonthlyBudget(budget);
        prefs.setDefaultRate(rate);
        prefs.setAlertThresholdPercent((int) sliderThreshold.getValue());
        updateStatusCard();
        Toast.makeText(requireContext(), "Budget settings saved", Toast.LENGTH_SHORT).show();
    }

    private void triggerTestAlert() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && !BudgetNotificationHelper.hasNotificationPermission(requireContext())) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            return;
        }
        double budget = prefs.getMonthlyBudget();
        double simulated = budget * 0.9;
        BudgetNotificationHelper.sendBudgetAlertIfPermitted(
                requireContext(),
                simulated,
                budget,
                BillCalculator.BudgetAlertLevel.APPROACHING
        );
        Toast.makeText(requireContext(), "Test budget alert sent", Toast.LENGTH_SHORT).show();
    }

    private void updateStatusCard() {
        double latestEstimate = prefs.getLatestEstimate();
        double latestUnits = prefs.getLatestUnits();
        double budget = prefs.getMonthlyBudget();
        int threshold = prefs.getAlertThresholdPercent();

        BillCalculator.BudgetEvaluation eval = BillCalculator.evaluateBudget(latestEstimate, budget, threshold);

        int bgColor;
        int textColor;
        String title;

        if (eval.level == BillCalculator.BudgetAlertLevel.EXCEEDED) {
            bgColor = ContextCompat.getColor(requireContext(), R.color.status_exceeded_bg);
            textColor = ContextCompat.getColor(requireContext(), R.color.status_exceeded_text);
            title = "Budget Exceeded";
        } else if (eval.level == BillCalculator.BudgetAlertLevel.APPROACHING) {
            bgColor = ContextCompat.getColor(requireContext(), R.color.status_warning_bg);
            textColor = ContextCompat.getColor(requireContext(), R.color.status_warning_text);
            title = "Approaching Budget Limit";
        } else {
            bgColor = ContextCompat.getColor(requireContext(), R.color.status_safe_bg);
            textColor = ContextCompat.getColor(requireContext(), R.color.status_safe_text);
            title = "Within Monthly Budget";
        }

        cardBudgetStatus.setCardBackgroundColor(bgColor);
        tvBudgetStatusTitle.setTextColor(textColor);
        tvBudgetStatusAmount.setTextColor(textColor);
        tvBudgetStatusSubtitle.setTextColor(textColor);
        progressBudget.setIndicatorColor(textColor);

        tvBudgetStatusTitle.setText(title);
        tvBudgetStatusAmount.setText(String.format(
                Locale.getDefault(),
                "%s / %s",
                BillCalculator.formatRupees(latestEstimate),
                BillCalculator.formatRupees(budget)
        ));
        progressBudget.setProgress((int) Math.min(100, Math.round(eval.percentUsed)));
        tvBudgetStatusSubtitle.setText(String.format(
                Locale.getDefault(),
                "Based on your latest estimate of %s (%s kWh) • %.0f%% used",
                BillCalculator.formatRupees(latestEstimate),
                BillCalculator.formatUnits(latestUnits),
                eval.percentUsed
        ));
    }

    @Nullable
    private static Double parsePositive(String text) {
        if (text.isEmpty()) return null;
        try {
            double val = Double.parseDouble(text);
            return val > 0 ? val : null;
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
