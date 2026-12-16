package com.kush.ecosphere.util;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.kush.ecosphere.R;
import com.kush.ecosphere.logic.BillCalculator;

/**
 * Helper to post local budget alert notifications when an estimated or projected
 * electricity bill approaches or exceeds the user's monthly budget.
 */
public final class BudgetNotificationHelper {

    public static final String CHANNEL_ID = "budget_alerts_channel";
    private static final int NOTIFICATION_ID = 1001;

    private BudgetNotificationHelper() {
    }

    public static void ensureChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Budget Alerts",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            channel.setDescription("Alerts when your estimated electricity bill approaches or exceeds your monthly budget.");
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    public static boolean hasNotificationPermission(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    public static void sendBudgetAlertIfPermitted(
            Context context,
            double estimatedAmount,
            double budgetLimit,
            BillCalculator.BudgetAlertLevel level
    ) {
        if (level == BillCalculator.BudgetAlertLevel.SAFE || !hasNotificationPermission(context)) {
            return;
        }
        ensureChannel(context);

        String title = level == BillCalculator.BudgetAlertLevel.EXCEEDED
                ? "Electricity Budget Exceeded"
                : "Approaching Electricity Budget";
        String body = String.format(
                "Estimated bill %s vs. monthly budget %s.",
                BillCalculator.formatRupees(estimatedAmount),
                BillCalculator.formatRupees(budgetLimit)
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_bolt)
                .setContentTitle(title)
                .setContentText(body)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true);

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build());
        } catch (SecurityException ignored) {
        }
    }
}
