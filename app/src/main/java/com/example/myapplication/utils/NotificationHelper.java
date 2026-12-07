package com.example.myapplication.utils;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.example.myapplication.BudgetActivity;
import com.example.myapplication.database.AppDatabase;
import com.example.myapplication.database.Budget;
import com.example.myapplication.database.Category;

public class NotificationHelper {
    public static final String CHANNEL_ID = "expensewise_alerts";

    public static void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Alertes et Rappels ExpenseWise",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            channel.setDescription("Notifications de dépassement de budget et rappels quotidiens");
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    public static void checkAndNotifyBudgets(Context context, AppDatabase db, String month, int categoryId) {
        PreferenceManager prefManager = new PreferenceManager(context);
        if (!prefManager.areNotificationsEnabled()) return;

        CurrencyConverter converter = CurrencyConverter.fromCache(context);
        String targetCurrency = prefManager.getDefaultCurrency();

        // 1. Vérification du budget global du mois (converti vers la devise par défaut)
        Budget globalBudget = db.budgetDao().getGlobalBudget(month);
        if (globalBudget != null && globalBudget.limitAmount > 0) {
            double totalExpense = converter.totalIn(
                    db.transactionDao().totalsByCurrency("EXPENSE", month), targetCurrency);
            double ratio = (totalExpense / globalBudget.limitAmount) * 100.0;
            if (ratio >= 100.0) {
                sendBudgetNotification(context, 1001, "Budget mensuel dépassé (100%)",
                        String.format("Vos dépenses (%s) ont atteint %.0f%% du budget global.", month, ratio),
                        month, -1);
            } else if (ratio >= 80.0) {
                sendBudgetNotification(context, 1002, "Alerte budget mensuel (80%)",
                        String.format("Attention : vous avez consommé %.0f%% de votre budget global (%s).", ratio, month),
                        month, -1);
            }
        }

        // 2. Vérification du budget de la catégorie concernée (converti vers la devise par défaut)
        Budget catBudget = db.budgetDao().getCategoryBudget(month, categoryId);
        if (catBudget != null && catBudget.limitAmount > 0) {
            double catExpense = converter.totalIn(
                    db.transactionDao().expensesByCurrencyForCategory(categoryId, month), targetCurrency);
            double ratio = (catExpense / catBudget.limitAmount) * 100.0;
            Category cat = db.categoryDao().getById(categoryId);
            String catName = (cat != null) ? cat.name : "Catégorie";

            if (ratio >= 100.0) {
                sendBudgetNotification(context, 2000 + categoryId, "Budget " + catName + " atteint (100%)",
                        String.format("Le budget %s a atteint %.0f%% pour %s.", catName, ratio, month),
                        month, categoryId);
            } else if (ratio >= 80.0) {
                sendBudgetNotification(context, 3000 + categoryId, "Alerte budget " + catName + " (80%)",
                        String.format("Vous avez utilisé %.0f%% du budget %s (%s).", ratio, catName, month),
                        month, categoryId);
            }
        }
    }


    public static void sendBudgetNotification(Context context, int notificationId, String title,
                                              String message, String month, int categoryId) {
        createNotificationChannel(context);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        // Navigation F5 depuis notification : ouvre BudgetActivity avec mois et categoryId
        Intent intent = new Intent(context, BudgetActivity.class);
        intent.putExtra("MONTH", month);
        intent.putExtra("CATEGORY_ID", categoryId);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, notificationId, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        NotificationManagerCompat.from(context).notify(notificationId, builder.build());
    }
}