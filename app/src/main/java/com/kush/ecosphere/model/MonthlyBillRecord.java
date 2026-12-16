package com.kush.ecosphere.model;

/**
 * Represents an electricity bill or estimate for a specific month and year.
 */
public class MonthlyBillRecord {
    private final String id;
    private final String monthLabel; // e.g., "Oct 2026"
    private final int year;
    private final int monthIndex; // 1-12
    private final double unitsKwh;
    private final double ratePerUnit;
    private final double totalAmount;
    private final boolean isEstimate;

    public MonthlyBillRecord(
            String id,
            String monthLabel,
            int year,
            int monthIndex,
            double unitsKwh,
            double ratePerUnit,
            double totalAmount,
            boolean isEstimate
    ) {
        this.id = id;
        this.monthLabel = monthLabel;
        this.year = year;
        this.monthIndex = monthIndex;
        this.unitsKwh = unitsKwh;
        this.ratePerUnit = ratePerUnit;
        this.totalAmount = totalAmount;
        this.isEstimate = isEstimate;
    }

    public String getId() {
        return id;
    }

    public String getMonthLabel() {
        return monthLabel;
    }

    public int getYear() {
        return year;
    }

    public int getMonthIndex() {
        return monthIndex;
    }

    public double getUnitsKwh() {
        return unitsKwh;
    }

    public double getRatePerUnit() {
        return ratePerUnit;
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    public boolean isEstimate() {
        return isEstimate;
    }

    public int getSortKey() {
        return year * 100 + monthIndex;
    }
}
