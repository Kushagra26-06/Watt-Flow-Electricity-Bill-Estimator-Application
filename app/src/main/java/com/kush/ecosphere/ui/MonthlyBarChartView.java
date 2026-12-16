package com.kush.ecosphere.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.kush.ecosphere.R;
import com.kush.ecosphere.logic.BillCalculator;
import com.kush.ecosphere.model.MonthlyBillRecord;

import java.util.ArrayList;
import java.util.List;

/**
 * Lightweight custom bar chart displaying monthly electricity bills (₹) or consumption (kWh).
 */
public class MonthlyBarChartView extends View {

    private final List<MonthlyBillRecord> records = new ArrayList<>();
    private boolean showUnits = false;

    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint highlightBarPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF barRect = new RectF();

    public MonthlyBarChartView(Context context) {
        super(context);
        init(context);
    }

    public MonthlyBarChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public MonthlyBarChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        float density = getResources().getDisplayMetrics().density;

        barPaint.setColor(ContextCompat.getColor(context, R.color.eco_primary));
        barPaint.setStyle(Paint.Style.FILL);

        highlightBarPaint.setColor(ContextCompat.getColor(context, R.color.eco_secondary));
        highlightBarPaint.setStyle(Paint.Style.FILL);

        labelPaint.setColor(ContextCompat.getColor(context, R.color.eco_on_surface_variant));
        labelPaint.setTextSize(11f * density);
        labelPaint.setTextAlign(Paint.Align.CENTER);

        valuePaint.setColor(ContextCompat.getColor(context, R.color.eco_on_surface));
        valuePaint.setTextSize(10f * density);
        valuePaint.setTextAlign(Paint.Align.CENTER);

        gridPaint.setColor(ContextCompat.getColor(context, R.color.eco_outline));
        gridPaint.setStrokeWidth(1f * density);
    }

    public void setData(List<MonthlyBillRecord> newRecords, boolean showUnitsMode) {
        records.clear();
        int start = Math.max(0, newRecords.size() - 6);
        for (int i = start; i < newRecords.size(); i++) {
            records.add(newRecords.get(i));
        }
        this.showUnits = showUnitsMode;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (records.isEmpty()) {
            canvas.drawText("No monthly records yet", getWidth() / 2f, getHeight() / 2f, labelPaint);
            return;
        }

        float density = getResources().getDisplayMetrics().density;
        float topPadding = 24f * density;
        float bottomPadding = 28f * density;
        float sidePadding = 12f * density;

        float chartHeight = Math.max(1f, getHeight() - topPadding - bottomPadding);
        float baselineY = topPadding + chartHeight;

        canvas.drawLine(sidePadding, baselineY, getWidth() - sidePadding, baselineY, gridPaint);

        double maxValue = 1.0;
        for (MonthlyBillRecord r : records) {
            double v = showUnits ? r.getUnitsKwh() : r.getTotalAmount();
            if (v > maxValue) {
                maxValue = v;
            }
        }

        int count = records.size();
        float availableWidth = getWidth() - (2 * sidePadding);
        float slotWidth = availableWidth / count;
        float barWidth = Math.min(36f * density, slotWidth * 0.52f);
        float cornerRadius = 8f * density;

        for (int i = 0; i < count; i++) {
            MonthlyBillRecord r = records.get(i);
            double value = showUnits ? r.getUnitsKwh() : r.getTotalAmount();
            float ratio = (float) (value / maxValue);
            float barHeight = Math.max(4f * density, ratio * chartHeight);

            float centerX = sidePadding + slotWidth * i + slotWidth / 2f;
            float left = centerX - barWidth / 2f;
            float right = centerX + barWidth / 2f;
            float top = baselineY - barHeight;

            barRect.set(left, top, right, baselineY);
            Paint paint = (i == count - 1) ? highlightBarPaint : barPaint;
            canvas.drawRoundRect(barRect, cornerRadius, cornerRadius, paint);

            String valueLabel = showUnits
                    ? BillCalculator.formatUnits(value)
                    : BillCalculator.formatRupees(value);
            canvas.drawText(valueLabel, centerX, top - 6f * density, valuePaint);

            String shortMonth = r.getMonthLabel();
            if (shortMonth.length() > 3) {
                shortMonth = shortMonth.substring(0, 3);
            }
            canvas.drawText(shortMonth, centerX, baselineY + 18f * density, labelPaint);
        }
    }
}
