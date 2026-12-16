package com.kush.ecosphere.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

import com.kush.ecosphere.model.ApplianceItem;
import com.kush.ecosphere.model.MonthlyBillRecord;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * SharedPreferences-backed persistence for default tariff rate, monthly budget,
 * alert threshold, latest estimate, and monthly bill history.
 */
public class BillPreferences {

    public static final int THEME_SYSTEM = 0;
    public static final int THEME_LIGHT = 1;
    public static final int THEME_DARK = 2;

    private static final String PREFS_NAME = "ecosphere_bill_prefs";
    private static final String KEY_THEME_MODE = "theme_mode";
    private static final String KEY_DEFAULT_RATE = "default_rate";
    private static final String KEY_MONTHLY_BUDGET = "monthly_budget";
    private static final String KEY_ALERT_THRESHOLD = "alert_threshold";
    private static final String KEY_NOTIFICATIONS_ENABLED = "notifications_enabled";
    private static final String KEY_LATEST_ESTIMATE = "latest_estimate";
    private static final String KEY_LATEST_UNITS = "latest_units";
    private static final String KEY_MONTHLY_RECORDS = "monthly_records_json";
    private static final String KEY_APPLIANCES = "appliances_json";

    private static final String[] MONTH_SHORT = {
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    };

    private final SharedPreferences prefs;

    public BillPreferences(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        seedInitialDataIfNeeded();
        seedInitialAppliancesIfNeeded();
    }

    private void seedInitialDataIfNeeded() {
        if (prefs.contains(KEY_MONTHLY_RECORDS)) {
            return;
        }
        List<MonthlyBillRecord> defaults = new ArrayList<>();
        defaults.add(new MonthlyBillRecord(UUID.randomUUID().toString(), "Jul 2026", 2026, 7, 310, 6.0, 1860.0, false));
        defaults.add(new MonthlyBillRecord(UUID.randomUUID().toString(), "Aug 2026", 2026, 8, 285, 6.0, 1710.0, false));
        defaults.add(new MonthlyBillRecord(UUID.randomUUID().toString(), "Sep 2026", 2026, 9, 240, 6.0, 1440.0, false));
        defaults.add(new MonthlyBillRecord(UUID.randomUUID().toString(), "Oct 2026", 2026, 10, 215, 6.0, 1290.0, false));
        defaults.add(new MonthlyBillRecord(UUID.randomUUID().toString(), "Nov 2026", 2026, 11, 230, 6.0, 1380.0, false));
        saveMonthlyRecords(defaults);
    }

    public int getThemeMode() {
        return prefs.getInt(KEY_THEME_MODE, THEME_SYSTEM);
    }

    public void setThemeMode(int mode) {
        prefs.edit().putInt(KEY_THEME_MODE, mode).apply();
        applyThemeMode(mode);
    }

    public static void applySavedTheme(Context context) {
        SharedPreferences p = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        applyThemeMode(p.getInt(KEY_THEME_MODE, THEME_SYSTEM));
    }

    public static void applyThemeMode(int mode) {
        if (mode == THEME_LIGHT) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        } else if (mode == THEME_DARK) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        }
    }

    public double getDefaultRate() {
        return Double.longBitsToDouble(prefs.getLong(KEY_DEFAULT_RATE, Double.doubleToRawLongBits(6.0)));
    }

    public void setDefaultRate(double rate) {
        prefs.edit().putLong(KEY_DEFAULT_RATE, Double.doubleToRawLongBits(rate)).apply();
    }

    public double getMonthlyBudget() {
        return Double.longBitsToDouble(prefs.getLong(KEY_MONTHLY_BUDGET, Double.doubleToRawLongBits(2000.0)));
    }

    public void setMonthlyBudget(double budget) {
        prefs.edit().putLong(KEY_MONTHLY_BUDGET, Double.doubleToRawLongBits(budget)).apply();
    }

    public int getAlertThresholdPercent() {
        return prefs.getInt(KEY_ALERT_THRESHOLD, 80);
    }

    public void setAlertThresholdPercent(int percent) {
        prefs.edit().putInt(KEY_ALERT_THRESHOLD, percent).apply();
    }

    public boolean isNotificationsEnabled() {
        return prefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, true);
    }

    public void setNotificationsEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_NOTIFICATIONS_ENABLED, enabled).apply();
    }

    public double getLatestEstimate() {
        return Double.longBitsToDouble(prefs.getLong(KEY_LATEST_ESTIMATE, Double.doubleToRawLongBits(1500.0)));
    }

    public double getLatestUnits() {
        return Double.longBitsToDouble(prefs.getLong(KEY_LATEST_UNITS, Double.doubleToRawLongBits(250.0)));
    }

    public void setLatestEstimate(double units, double amount) {
        prefs.edit()
                .putLong(KEY_LATEST_UNITS, Double.doubleToRawLongBits(units))
                .putLong(KEY_LATEST_ESTIMATE, Double.doubleToRawLongBits(amount))
                .apply();
    }

    public List<MonthlyBillRecord> getMonthlyRecords() {
        String raw = prefs.getString(KEY_MONTHLY_RECORDS, "[]");
        List<MonthlyBillRecord> list = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                list.add(new MonthlyBillRecord(
                        obj.getString("id"),
                        obj.getString("monthLabel"),
                        obj.getInt("year"),
                        obj.getInt("monthIndex"),
                        obj.getDouble("unitsKwh"),
                        obj.getDouble("ratePerUnit"),
                        obj.getDouble("totalAmount"),
                        obj.optBoolean("isEstimate", false)
                ));
            }
        } catch (JSONException ignored) {
            // Return whatever was parsed
        }
        Collections.sort(list, Comparator.comparingInt(MonthlyBillRecord::getSortKey));
        return list;
    }

    public void upsertMonthlyRecord(MonthlyBillRecord record) {
        List<MonthlyBillRecord> current = getMonthlyRecords();
        List<MonthlyBillRecord> updated = new ArrayList<>();
        boolean replaced = false;
        for (MonthlyBillRecord item : current) {
            if (item.getYear() == record.getYear() && item.getMonthIndex() == record.getMonthIndex()) {
                updated.add(record);
                replaced = true;
            } else {
                updated.add(item);
            }
        }
        if (!replaced) {
            updated.add(record);
        }
        saveMonthlyRecords(updated);
    }

    public void deleteMonthlyRecord(String id) {
        List<MonthlyBillRecord> current = getMonthlyRecords();
        List<MonthlyBillRecord> updated = new ArrayList<>();
        for (MonthlyBillRecord item : current) {
            if (!item.getId().equals(id)) {
                updated.add(item);
            }
        }
        saveMonthlyRecords(updated);
    }

    private void saveMonthlyRecords(List<MonthlyBillRecord> records) {
        JSONArray array = new JSONArray();
        for (MonthlyBillRecord r : records) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("id", r.getId());
                obj.put("monthLabel", r.getMonthLabel());
                obj.put("year", r.getYear());
                obj.put("monthIndex", r.getMonthIndex());
                obj.put("unitsKwh", r.getUnitsKwh());
                obj.put("ratePerUnit", r.getRatePerUnit());
                obj.put("totalAmount", r.getTotalAmount());
                obj.put("isEstimate", r.isEstimate());
                array.put(obj);
            } catch (JSONException ignored) {
            }
        }
        prefs.edit().putString(KEY_MONTHLY_RECORDS, array.toString()).apply();
    }

    public static String formatMonthLabel(int monthIndex1Based, int year) {
        int idx = Math.max(1, Math.min(12, monthIndex1Based)) - 1;
        return MONTH_SHORT[idx] + " " + year;
    }

    private void seedInitialAppliancesIfNeeded() {
        if (prefs.contains(KEY_APPLIANCES)) {
            return;
        }
        List<ApplianceItem> defaults = new ArrayList<>();
        defaults.add(new ApplianceItem(UUID.randomUUID().toString(), "Air Conditioner (1.5T)", 1500, 1, 4.0));
        defaults.add(new ApplianceItem(UUID.randomUUID().toString(), "Refrigerator", 180, 1, 12.0));
        defaults.add(new ApplianceItem(UUID.randomUUID().toString(), "Ceiling Fan", 75, 3, 8.0));
        defaults.add(new ApplianceItem(UUID.randomUUID().toString(), "LED TV", 100, 1, 4.0));
        defaults.add(new ApplianceItem(UUID.randomUUID().toString(), "Water Geyser", 2000, 1, 0.5));
        saveAppliances(defaults);
    }

    public List<ApplianceItem> getAppliances() {
        String raw = prefs.getString(KEY_APPLIANCES, "[]");
        List<ApplianceItem> list = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                list.add(new ApplianceItem(
                        obj.getString("id"),
                        obj.getString("name"),
                        obj.getDouble("wattage"),
                        obj.getInt("quantity"),
                        obj.getDouble("hoursPerDay")
                ));
            }
        } catch (JSONException ignored) {
        }
        list.sort((a, b) -> Double.compare(b.getMonthlyKwh(), a.getMonthlyKwh()));
        return list;
    }

    public void addAppliance(ApplianceItem item) {
        List<ApplianceItem> current = getAppliances();
        current.add(item);
        saveAppliances(current);
    }

    public void deleteAppliance(String id) {
        List<ApplianceItem> current = getAppliances();
        List<ApplianceItem> updated = new ArrayList<>();
        for (ApplianceItem item : current) {
            if (!item.getId().equals(id)) {
                updated.add(item);
            }
        }
        saveAppliances(updated);
    }

    private void saveAppliances(List<ApplianceItem> items) {
        JSONArray array = new JSONArray();
        for (ApplianceItem item : items) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("id", item.getId());
                obj.put("name", item.getName());
                obj.put("wattage", item.getWattage());
                obj.put("quantity", item.getQuantity());
                obj.put("hoursPerDay", item.getHoursPerDay());
                array.put(obj);
            } catch (JSONException ignored) {
            }
        }
        prefs.edit().putString(KEY_APPLIANCES, array.toString()).apply();
    }
}
