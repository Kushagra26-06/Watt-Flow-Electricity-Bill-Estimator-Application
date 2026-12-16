package com.kush.ecosphere.model;

/**
 * Represents a household electrical appliance for appliance-wise consumption estimation.
 */
public class ApplianceItem {
    private final String id;
    private final String name;
    private final double wattage;
    private final int quantity;
    private final double hoursPerDay;

    public ApplianceItem(String id, String name, double wattage, int quantity, double hoursPerDay) {
        this.id = id;
        this.name = name;
        this.wattage = wattage;
        this.quantity = quantity;
        this.hoursPerDay = hoursPerDay;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public double getWattage() {
        return wattage;
    }

    public int getQuantity() {
        return quantity;
    }

    public double getHoursPerDay() {
        return hoursPerDay;
    }

    public double getDailyKwh() {
        return (wattage * quantity * hoursPerDay) / 1000.0;
    }

    public double getMonthlyKwh() {
        return getDailyKwh() * 30.0;
    }
}
