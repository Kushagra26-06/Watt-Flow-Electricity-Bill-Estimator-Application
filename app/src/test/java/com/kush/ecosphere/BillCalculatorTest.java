package com.kush.ecosphere;

import static org.junit.Assert.assertEquals;

import com.kush.ecosphere.logic.BillCalculator;

import org.junit.Test;

public class BillCalculatorTest {

    @Test
    public void calculateEnergyCharge_example250UnitsAt6Rupees_returns1500() {
        double result = BillCalculator.calculateEnergyCharge(250.0, 6.0);
        assertEquals(1500.0, result, 0.001);
        assertEquals("₹1,500", BillCalculator.formatRupees(result));
    }

    @Test
    public void predictMonthEnd_halfMonthUsage_projectsDouble() {
        BillCalculator.PredictionResult result =
                BillCalculator.predictMonthEnd(150.0, 15, 30, 6.0);
        assertEquals(10.0, result.dailyAverageUnits, 0.001);
        assertEquals(60.0, result.dailyAverageCost, 0.001);
        assertEquals(300.0, result.projectedTotalUnits, 0.001);
        assertEquals(1800.0, result.projectedTotalBill, 0.001);
    }

    @Test
    public void evaluateBudget_checksSafeApproachingAndExceeded() {
        BillCalculator.BudgetEvaluation safe = BillCalculator.evaluateBudget(1200.0, 2000.0, 80);
        assertEquals(BillCalculator.BudgetAlertLevel.SAFE, safe.level);
        assertEquals(60.0, safe.percentUsed, 0.001);
        assertEquals(800.0, safe.remainingAmount, 0.001);

        BillCalculator.BudgetEvaluation approaching = BillCalculator.evaluateBudget(1700.0, 2000.0, 80);
        assertEquals(BillCalculator.BudgetAlertLevel.APPROACHING, approaching.level);
        assertEquals(85.0, approaching.percentUsed, 0.001);

        BillCalculator.BudgetEvaluation exceeded = BillCalculator.evaluateBudget(2200.0, 2000.0, 80);
        assertEquals(BillCalculator.BudgetAlertLevel.EXCEEDED, exceeded.level);
        assertEquals(-200.0, exceeded.remainingAmount, 0.001);
    }

    @Test
    public void calculateApplianceMonthlyKwh_computesCorrectly() {
        // 1500W * 1 * 4 hours/day * 30 days / 1000 = 180 kWh
        double kwh = BillCalculator.calculateApplianceMonthlyKwh(1500.0, 1, 4.0);
        assertEquals(180.0, kwh, 0.001);
    }

    @Test
    public void simulateDailySavings_computesMonthlyAndYearlySavings() {
        // Cutting 1 kWh/day = 30 kWh/month * ₹6 = ₹180/month, ₹2,160/year
        BillCalculator.SavingsSimulation sim = BillCalculator.simulateDailySavings(1.0, 6.0);
        assertEquals(30.0, sim.monthlyKwhSaved, 0.001);
        assertEquals(180.0, sim.monthlyCostSaved, 0.001);
        assertEquals(2160.0, sim.yearlyCostSaved, 0.001);
    }
}
