package com.kush.ecosphere.logic;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * Pure calculation and formatting utilities for electricity bill estimation,
 * future month-end prediction, and budget evaluation.
 */
public final class BillCalculator {

    private BillCalculator() {
        // Utility class
    }

    public enum BudgetAlertLevel {
        SAFE,
        APPROACHING,
        EXCEEDED
    }

    public static final class PredictionResult {
        public final double dailyAverageUnits;
        public final double dailyAverageCost;
        public final double projectedTotalUnits;
        public final double projectedTotalBill;

        public PredictionResult(
                double dailyAverageUnits,
                double dailyAverageCost,
                double projectedTotalUnits,
                double projectedTotalBill
        ) {
            this.dailyAverageUnits = dailyAverageUnits;
            this.dailyAverageCost = dailyAverageCost;
            this.projectedTotalUnits = projectedTotalUnits;
            this.projectedTotalBill = projectedTotalBill;
        }
    }

    public static final class BudgetEvaluation {
        public final BudgetAlertLevel level;
        public final double percentUsed;
        public final double remainingAmount;

        public BudgetEvaluation(BudgetAlertLevel level, double percentUsed, double remainingAmount) {
            this.level = level;
            this.percentUsed = percentUsed;
            this.remainingAmount = remainingAmount;
        }
    }

    /**
     * Calculates the estimated energy charge: units (kWh) * rate per unit.
     */
    public static double calculateEnergyCharge(double unitsKwh, double ratePerUnit) {
        if (unitsKwh < 0 || ratePerUnit < 0) {
            throw new IllegalArgumentException("Units and rate must be non-negative.");
        }
        return unitsKwh * ratePerUnit;
    }

    /**
     * Predicts month-end electricity consumption and bill based on consumption recorded so far.
     */
    public static PredictionResult predictMonthEnd(
            double unitsSoFar,
            int daysElapsed,
            int totalDaysInMonth,
            double ratePerUnit
    ) {
        if (unitsSoFar < 0 || ratePerUnit < 0) {
            throw new IllegalArgumentException("Units and rate must be non-negative.");
        }
        if (daysElapsed <= 0 || totalDaysInMonth <= 0) {
            throw new IllegalArgumentException("Days must be greater than zero.");
        }
        if (daysElapsed > totalDaysInMonth) {
            throw new IllegalArgumentException("Days elapsed cannot exceed total days in month.");
        }

        double dailyAvgUnits = unitsSoFar / daysElapsed;
        double projectedUnits = dailyAvgUnits * totalDaysInMonth;
        double projectedBill = calculateEnergyCharge(projectedUnits, ratePerUnit);
        double dailyAvgCost = dailyAvgUnits * ratePerUnit;

        return new PredictionResult(dailyAvgUnits, dailyAvgCost, projectedUnits, projectedBill);
    }

    /**
     * Evaluates an estimated or projected bill against a monthly budget and warning threshold.
     */
    public static BudgetEvaluation evaluateBudget(
            double estimatedAmount,
            double budgetLimit,
            int warningThresholdPercent
    ) {
        if (budgetLimit <= 0) {
            return new BudgetEvaluation(BudgetAlertLevel.SAFE, 0.0, 0.0);
        }
        double percentUsed = (estimatedAmount / budgetLimit) * 100.0;
        double remaining = budgetLimit - estimatedAmount;

        BudgetAlertLevel level;
        if (estimatedAmount >= budgetLimit) {
            level = BudgetAlertLevel.EXCEEDED;
        } else if (percentUsed >= warningThresholdPercent) {
            level = BudgetAlertLevel.APPROACHING;
        } else {
            level = BudgetAlertLevel.SAFE;
        }
        return new BudgetEvaluation(level, percentUsed, remaining);
    }

    public static final class SavingsSimulation {
        public final double monthlyKwhSaved;
        public final double monthlyCostSaved;
        public final double yearlyCostSaved;

        public SavingsSimulation(double monthlyKwhSaved, double monthlyCostSaved, double yearlyCostSaved) {
            this.monthlyKwhSaved = monthlyKwhSaved;
            this.monthlyCostSaved = monthlyCostSaved;
            this.yearlyCostSaved = yearlyCostSaved;
        }
    }

    /**
     * Calculates monthly kWh for an appliance: (wattage * quantity * hoursPerDay * 30) / 1000.
     */
    public static double calculateApplianceMonthlyKwh(double wattage, int quantity, double hoursPerDay) {
        if (wattage < 0 || quantity < 0 || hoursPerDay < 0) {
            throw new IllegalArgumentException("Appliance parameters must be non-negative.");
        }
        return (wattage * quantity * hoursPerDay * 30.0) / 1000.0;
    }

    /**
     * Simulates monthly and yearly savings from reducing daily electricity usage.
     */
    public static SavingsSimulation simulateDailySavings(double dailyKwhReduction, double ratePerUnit) {
        if (dailyKwhReduction < 0 || ratePerUnit < 0) {
            throw new IllegalArgumentException("Reduction and rate must be non-negative.");
        }
        double monthlyKwh = dailyKwhReduction * 30.0;
        double monthlyCost = monthlyKwh * ratePerUnit;
        double yearlyCost = monthlyCost * 12.0;
        return new SavingsSimulation(monthlyKwh, monthlyCost, yearlyCost);
    }

    /**
     * Formats an amount with the Rupee symbol using Indian numbering format (e.g. ₹1,500).
     */
    public static String formatRupees(double amount) {
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("en-IN"));
        double rounded = Math.round(amount * 100.0) / 100.0;
        if (Math.abs(rounded - Math.rint(rounded)) < 0.005) {
            nf.setMaximumFractionDigits(0);
            nf.setMinimumFractionDigits(0);
        } else {
            nf.setMaximumFractionDigits(2);
            nf.setMinimumFractionDigits(2);
        }
        return "₹" + nf.format(rounded);
    }

    /**
     * Formats units in kWh cleanly (e.g. "250" or "250.5").
     */
    public static String formatUnits(double units) {
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("en-IN"));
        double rounded = Math.round(units * 10.0) / 10.0;
        if (Math.abs(rounded - Math.rint(rounded)) < 0.05) {
            nf.setMaximumFractionDigits(0);
            nf.setMinimumFractionDigits(0);
        } else {
            nf.setMaximumFractionDigits(1);
            nf.setMinimumFractionDigits(1);
        }
        return nf.format(rounded);
    }
}
