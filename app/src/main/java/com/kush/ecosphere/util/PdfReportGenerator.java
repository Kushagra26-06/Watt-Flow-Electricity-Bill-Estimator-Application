package com.kush.ecosphere.util;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;

import androidx.core.content.FileProvider;

import com.kush.ecosphere.logic.BillCalculator;
import com.kush.ecosphere.model.ApplianceItem;
import com.kush.ecosphere.model.MonthlyBillRecord;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Generates a formatted A4 PDF report containing monthly electricity bill comparisons,
 * summary statistics, and appliance-wise consumption breakdown.
 */
public final class PdfReportGenerator {

    private static final int PAGE_WIDTH = 595;
    private static final int PAGE_HEIGHT = 842;
    private static final int MARGIN = 36;

    private PdfReportGenerator() {
    }

    public static Uri generateMonthlyReportPdf(
            Context context,
            List<MonthlyBillRecord> records,
            List<ApplianceItem> appliances,
            double defaultRate,
            double monthlyBudget
    ) throws IOException {
        PdfDocument document = new PdfDocument();
        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create();
        PdfDocument.Page page = document.startPage(pageInfo);
        Canvas canvas = page.getCanvas();

        Paint headerBg = new Paint(Paint.ANTI_ALIAS_FLAG);
        headerBg.setColor(Color.parseColor("#0D7A5F"));

        Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        titlePaint.setColor(Color.WHITE);
        titlePaint.setTextSize(18f);
        titlePaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

        Paint subtitlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        subtitlePaint.setColor(Color.parseColor("#D1FAE5"));
        subtitlePaint.setTextSize(10f);

        Paint sectionPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        sectionPaint.setColor(Color.parseColor("#0D7A5F"));
        sectionPaint.setTextSize(13f);
        sectionPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

        Paint bodyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        bodyPaint.setColor(Color.parseColor("#111C18"));
        bodyPaint.setTextSize(10f);

        Paint bodyBoldPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        bodyBoldPaint.setColor(Color.parseColor("#111C18"));
        bodyBoldPaint.setTextSize(10f);
        bodyBoldPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

        Paint mutedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mutedPaint.setColor(Color.parseColor("#4A5D55"));
        mutedPaint.setTextSize(9f);

        Paint rowBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        rowBgPaint.setColor(Color.parseColor("#F0F7F4"));

        Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        linePaint.setColor(Color.parseColor("#C5D5CE"));
        linePaint.setStrokeWidth(1f);

        // Header banner
        canvas.drawRoundRect(new RectF(MARGIN, MARGIN, PAGE_WIDTH - MARGIN, MARGIN + 68), 12f, 12f, headerBg);
        canvas.drawText("Electricity Bill Estimator — Monthly Report", MARGIN + 16, MARGIN + 28, titlePaint);
        String dateStr = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(new Date());
        canvas.drawText(
                "Generated on " + dateStr + "  •  Budget: " + BillCalculator.formatRupees(monthlyBudget)
                        + "  •  Rate: " + BillCalculator.formatRupees(defaultRate) + "/unit",
                MARGIN + 16,
                MARGIN + 48,
                subtitlePaint
        );

        float y = MARGIN + 92;

        // Summary stats
        double totalBill = 0;
        double totalUnits = 0;
        for (MonthlyBillRecord r : records) {
            totalBill += r.getTotalAmount();
            totalUnits += r.getUnitsKwh();
        }
        double avgBill = records.isEmpty() ? 0 : totalBill / records.size();
        double avgUnits = records.isEmpty() ? 0 : totalUnits / records.size();

        canvas.drawRoundRect(new RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 46), 8f, 8f, rowBgPaint);
        canvas.drawText("Months Recorded: " + records.size(), MARGIN + 14, y + 20, bodyBoldPaint);
        canvas.drawText("Avg Bill: " + BillCalculator.formatRupees(avgBill), MARGIN + 190, y + 20, bodyBoldPaint);
        canvas.drawText("Avg Units: " + BillCalculator.formatUnits(avgUnits) + " kWh", MARGIN + 350, y + 20, bodyBoldPaint);
        canvas.drawText("Total Recorded Spend: " + BillCalculator.formatRupees(totalBill), MARGIN + 14, y + 37, mutedPaint);

        y += 68;

        // Monthly Comparison Section
        canvas.drawText("Monthly Bill Comparison", MARGIN, y, sectionPaint);
        y += 16;

        canvas.drawText("Month", MARGIN + 6, y, bodyBoldPaint);
        canvas.drawText("Units (kWh)", MARGIN + 150, y, bodyBoldPaint);
        canvas.drawText("Rate", MARGIN + 260, y, bodyBoldPaint);
        canvas.drawText("Bill Amount", MARGIN + 350, y, bodyBoldPaint);
        canvas.drawText("Type", MARGIN + 460, y, bodyBoldPaint);
        y += 6;
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint);
        y += 14;

        if (records.isEmpty()) {
            canvas.drawText("No monthly records available.", MARGIN + 6, y, mutedPaint);
            y += 20;
        } else {
            int maxRows = Math.min(records.size(), 12);
            for (int i = 0; i < maxRows; i++) {
                MonthlyBillRecord r = records.get(i);
                if (i % 2 == 1) {
                    canvas.drawRect(MARGIN, y - 11, PAGE_WIDTH - MARGIN, y + 5, rowBgPaint);
                }
                canvas.drawText(r.getMonthLabel(), MARGIN + 6, y, bodyPaint);
                canvas.drawText(BillCalculator.formatUnits(r.getUnitsKwh()) + " kWh", MARGIN + 150, y, bodyPaint);
                canvas.drawText(BillCalculator.formatRupees(r.getRatePerUnit()), MARGIN + 260, y, bodyPaint);
                canvas.drawText(BillCalculator.formatRupees(r.getTotalAmount()), MARGIN + 350, y, bodyBoldPaint);
                canvas.drawText(r.isEstimate() ? "Estimate" : "Actual", MARGIN + 460, y, mutedPaint);
                y += 18;
            }
        }

        // Appliance Breakdown Section (if space and appliances exist)
        if (!appliances.isEmpty() && y < PAGE_HEIGHT - 160) {
            y += 16;
            canvas.drawText("Appliance-Wise Consumption Breakdown", MARGIN, y, sectionPaint);
            y += 16;

            canvas.drawText("Appliance", MARGIN + 6, y, bodyBoldPaint);
            canvas.drawText("Power × Qty", MARGIN + 185, y, bodyBoldPaint);
            canvas.drawText("Hrs/Day", MARGIN + 290, y, bodyBoldPaint);
            canvas.drawText("Monthly kWh", MARGIN + 365, y, bodyBoldPaint);
            canvas.drawText("Est. Cost", MARGIN + 460, y, bodyBoldPaint);
            y += 6;
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint);
            y += 14;

            for (int i = 0; i < appliances.size() && y < PAGE_HEIGHT - 70; i++) {
                ApplianceItem item = appliances.get(i);
                if (i % 2 == 1) {
                    canvas.drawRect(MARGIN, y - 11, PAGE_WIDTH - MARGIN, y + 5, rowBgPaint);
                }
                String name = item.getName();
                if (name.length() > 26) {
                    name = name.substring(0, 24) + "…";
                }
                double mKwh = item.getMonthlyKwh();
                double mCost = BillCalculator.calculateEnergyCharge(mKwh, defaultRate);

                canvas.drawText(name, MARGIN + 6, y, bodyPaint);
                canvas.drawText(BillCalculator.formatUnits(item.getWattage()) + "W × " + item.getQuantity(), MARGIN + 185, y, bodyPaint);
                canvas.drawText(BillCalculator.formatUnits(item.getHoursPerDay()) + "h", MARGIN + 290, y, bodyPaint);
                canvas.drawText(BillCalculator.formatUnits(mKwh) + " kWh", MARGIN + 365, y, bodyPaint);
                canvas.drawText(BillCalculator.formatRupees(mCost), MARGIN + 460, y, bodyBoldPaint);
                y += 18;
            }
        }

        // Footer disclaimer
        canvas.drawLine(MARGIN, PAGE_HEIGHT - 46, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 46, linePaint);
        canvas.drawText(
                "Note: Estimated energy charge only. Actual bill may be higher due to fixed charges, taxes, and other fees.",
                MARGIN,
                PAGE_HEIGHT - 30,
                mutedPaint
        );

        document.finishPage(page);

        File reportsDir = new File(context.getCacheDir(), "reports");
        if (!reportsDir.exists() && !reportsDir.mkdirs()) {
            document.close();
            throw new IOException("Unable to create reports directory");
        }
        File pdfFile = new File(reportsDir, "Electricity_Bill_Report.pdf");
        try (FileOutputStream fos = new FileOutputStream(pdfFile)) {
            document.writeTo(fos);
        } finally {
            document.close();
        }

        return FileProvider.getUriForFile(
                context,
                context.getPackageName() + ".fileprovider",
                pdfFile
        );
    }
}
