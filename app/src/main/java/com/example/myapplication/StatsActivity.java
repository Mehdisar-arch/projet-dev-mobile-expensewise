/*
 * Projet : ExpenseWise
 * Fichier : StatsActivity.java
 * Description : Statistiques mensuelles consolidées par catégorie et partage par Intent implicite
 * Responsable(s) :
 * - Sarsar El Mehdi
 */
package com.example.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.database.AppDatabase;
import com.example.myapplication.database.Budget;
import com.example.myapplication.database.Category;
import com.example.myapplication.utils.CurrencyConverter;
import com.example.myapplication.utils.PreferenceManager;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class StatsActivity extends AppCompatActivity {

    private TextView tvStatsMonthTitle, tvStatsIncome, tvStatsExpense, tvStatsBalance, tvStatsBudgetComparison;
    private ProgressBar pbLoadingStats;
    private LinearLayout llStatsCategoriesContainer;

    private AppDatabase db;
    private String selectedMonth;
    private String shareSummaryText = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_stats);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Statistiques");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        db = AppDatabase.getInstance(this);
        tvStatsMonthTitle = findViewById(R.id.tvStatsMonthTitle);
        tvStatsIncome = findViewById(R.id.tvStatsIncome);
        tvStatsExpense = findViewById(R.id.tvStatsExpense);
        tvStatsBalance = findViewById(R.id.tvStatsBalance);
        tvStatsBudgetComparison = findViewById(R.id.tvStatsBudgetComparison);
        pbLoadingStats = findViewById(R.id.pbLoadingStats);
        llStatsCategoriesContainer = findViewById(R.id.llStatsCategoriesContainer);
        Button btnShareStats = findViewById(R.id.btnShareStats);

        selectedMonth = getIntent().getStringExtra("MONTH");
        if (TextUtils.isEmpty(selectedMonth)) {
            selectedMonth = new SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(new Date());
        }
        tvStatsMonthTitle.setText("Statistiques : " + selectedMonth);

        btnShareStats.setOnClickListener(v -> {
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("text/plain");
            share.putExtra(Intent.EXTRA_TEXT, shareSummaryText);
            startActivity(Intent.createChooser(share, "Partager le récapitulatif"));
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadStatistics();
    }

    private void loadStatistics() {
        pbLoadingStats.setVisibility(View.VISIBLE);
        String defaultCurrency = new PreferenceManager(this).getDefaultCurrency();
        CurrencyConverter converter = CurrencyConverter.fromCache(this);

        AppDatabase.databaseExecutor.execute(() -> {
            double totalIncome = converter.totalIn(
                    db.transactionDao().totalsByCurrency("INCOME", selectedMonth), defaultCurrency);
            double totalExpense = converter.totalIn(
                    db.transactionDao().totalsByCurrency("EXPENSE", selectedMonth), defaultCurrency);
            double balance = totalIncome - totalExpense;
            Budget globalBudget = db.budgetDao().getGlobalBudget(selectedMonth);
            List<Category> categories = db.categoryDao().getAll();

            class CategoryStat {
                Category category;
                double spent;
                Budget budget;
            }

            List<CategoryStat> statsList = new ArrayList<>();
            for (Category c : categories) {
                CategoryStat st = new CategoryStat();
                st.category = c;
                st.spent = converter.totalIn(
                        db.transactionDao().expensesByCurrencyForCategory(c.id, selectedMonth), defaultCurrency);
                st.budget = db.budgetDao().getCategoryBudget(selectedMonth, c.id);
                statsList.add(st);
            }

            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;

                pbLoadingStats.setVisibility(View.GONE);
                tvStatsIncome.setText(String.format(Locale.getDefault(), "Total Revenus : %.2f %s", totalIncome, defaultCurrency));
                tvStatsExpense.setText(String.format(Locale.getDefault(), "Total Dépenses : %.2f %s", totalExpense, defaultCurrency));
                tvStatsBalance.setText(String.format(Locale.getDefault(), "Solde du mois : %.2f %s", balance, defaultCurrency));

                shareSummaryText = String.format(Locale.getDefault(),
                        "ExpenseWise %s : Revenus %.2f %s | Dépenses %.2f %s | Solde %.2f %s",
                        selectedMonth, totalIncome, defaultCurrency, totalExpense, defaultCurrency, balance, defaultCurrency);

                if (globalBudget != null && globalBudget.limitAmount > 0) {
                    double diff = globalBudget.limitAmount - totalExpense;
                    tvStatsBudgetComparison.setText(String.format(Locale.getDefault(),
                            "Budget global : %.2f %s (Reste : %.2f %s)",
                            globalBudget.limitAmount, defaultCurrency, diff, defaultCurrency));
                } else {
                    tvStatsBudgetComparison.setText("Budget global : non défini pour ce mois");
                }

                llStatsCategoriesContainer.removeAllViews();
                for (CategoryStat st : statsList) {
                    LinearLayout row = new LinearLayout(this);
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    row.setPadding(0, 10, 0, 10);

                    TextView tvInfo = new TextView(this);
                    tvInfo.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                    String budgetStr = (st.budget != null)
                            ? String.format(Locale.getDefault(), " / Budget: %.2f", st.budget.limitAmount)
                            : "";
                    tvInfo.setText(String.format(Locale.getDefault(), "%s : %.2f %s%s",
                            st.category.name, st.spent, defaultCurrency, budgetStr));

                    Button btnSetBudget = new Button(this);
                    btnSetBudget.setText("Définir le budget");
                    btnSetBudget.setTextSize(12f);
                    btnSetBudget.setOnClickListener(v -> {
                        Intent intent = new Intent(StatsActivity.this, BudgetActivity.class);
                        intent.putExtra("MONTH", selectedMonth);
                        intent.putExtra("CATEGORY_ID", st.category.id);
                        startActivity(intent);
                    });

                    row.addView(tvInfo);
                    row.addView(btnSetBudget);
                    llStatsCategoriesContainer.addView(row);
                }
            });
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}