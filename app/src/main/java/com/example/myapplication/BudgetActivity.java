package com.example.myapplication;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.database.AppDatabase;
import com.example.myapplication.database.Budget;
import com.example.myapplication.database.Category;
import com.example.myapplication.utils.PreferenceManager;
import com.example.myapplication.utils.CurrencyConverter;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class BudgetActivity extends AppCompatActivity {

    private TextView tvBudgetMonthTitle, tvGlobalBudgetProgress;
    private EditText etGlobalBudgetLimit, etCategoryBudgetLimit;
    private ProgressBar pbGlobalBudgetDetail;
    private Spinner spBudgetCategory;
    private LinearLayout llCategoryBudgetsContainer;

    private AppDatabase db;
    private String currentMonth;
    private int preselectedCategoryId = -1;
    private List<Category> categories = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_budget);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Budgets");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        db = AppDatabase.getInstance(this);
        tvBudgetMonthTitle = findViewById(R.id.tvBudgetMonthTitle);
        tvGlobalBudgetProgress = findViewById(R.id.tvGlobalBudgetProgress);
        etGlobalBudgetLimit = findViewById(R.id.etGlobalBudgetLimit);
        etCategoryBudgetLimit = findViewById(R.id.etCategoryBudgetLimit);
        pbGlobalBudgetDetail = findViewById(R.id.pbGlobalBudgetDetail);
        spBudgetCategory = findViewById(R.id.spBudgetCategory);
        llCategoryBudgetsContainer = findViewById(R.id.llCategoryBudgetsContainer);

        Button btnSaveGlobal = findViewById(R.id.btnSaveGlobalBudget);
        Button btnSaveCategory = findViewById(R.id.btnSaveCategoryBudget);

        currentMonth = getIntent().getStringExtra("MONTH");
        if (TextUtils.isEmpty(currentMonth)) {
            currentMonth = new SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(new Date());
        }
        preselectedCategoryId = getIntent().getIntExtra("CATEGORY_ID", -1);
        tvBudgetMonthTitle.setText("Budgets du mois : " + currentMonth);

        btnSaveGlobal.setOnClickListener(v -> saveGlobalBudget());
        btnSaveCategory.setOnClickListener(v -> saveCategoryBudget());

        loadBudgetsData();
    }

    private void loadBudgetsData() {
        String defaultCurrency = new PreferenceManager(this).getDefaultCurrency();
        CurrencyConverter converter = CurrencyConverter.fromCache(this);

        AppDatabase.databaseExecutor.execute(() -> {
            categories = db.categoryDao().getAll();
            Map<Integer, String> catNames = new HashMap<>();
            for (Category c : categories) {
                catNames.put(c.id, c.name);
            }

            Budget globalBudget = db.budgetDao().getGlobalBudget(currentMonth);
            double totalExpense = converter.totalIn(
                    db.transactionDao().totalsByCurrency("EXPENSE", currentMonth), defaultCurrency);
            List<Budget> categoryBudgets = db.budgetDao().getCategoryBudgetsForMonth(currentMonth);

            Map<Integer, Double> catExpenses = new HashMap<>();
            for (Budget b : categoryBudgets) {
                if (b.categoryId != null) {
                    catExpenses.put(b.categoryId, converter.totalIn(
                            db.transactionDao().expensesByCurrencyForCategory(b.categoryId, currentMonth),
                            defaultCurrency));
                }
            }

            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;

                ArrayAdapter<Category> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, categories);
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spBudgetCategory.setAdapter(adapter);

                if (preselectedCategoryId != -1) {
                    for (int i = 0; i < categories.size(); i++) {
                        if (categories.get(i).id == preselectedCategoryId) {
                            spBudgetCategory.setSelection(i);
                            break;
                        }
                    }
                }

                if (globalBudget != null && globalBudget.limitAmount > 0) {
                    etGlobalBudgetLimit.setText(String.valueOf(globalBudget.limitAmount));
                    int pct = (int) Math.min(100, (totalExpense / globalBudget.limitAmount) * 100);
                    pbGlobalBudgetDetail.setProgress(pct);
                    tvGlobalBudgetProgress.setText(String.format(Locale.getDefault(),
                            "%.2f / %.2f %s (%d%%)", totalExpense, globalBudget.limitAmount, defaultCurrency, pct));
                } else {
                    pbGlobalBudgetDetail.setProgress(0);
                    tvGlobalBudgetProgress.setText(String.format(Locale.getDefault(),
                            "Dépenses : %.2f %s (Aucun plafond global défini)", totalExpense, defaultCurrency));
                }

                llCategoryBudgetsContainer.removeAllViews();
                for (Budget b : categoryBudgets) {
                    if (b.categoryId == null) continue;
                    String name = catNames.getOrDefault(b.categoryId, "Catégorie");
                    double spent = catExpenses.getOrDefault(b.categoryId, 0.0);
                    int pct = (b.limitAmount > 0) ? (int) Math.min(100, (spent / b.limitAmount) * 100) : 0;

                    TextView tv = new TextView(this);
                    tv.setText(String.format(Locale.getDefault(),
                            "%s : %.2f / %.2f %s (%d%%)", name, spent, b.limitAmount, defaultCurrency, pct));
                    tv.setPadding(0, 12, 0, 4);

                    ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
                    pb.setMax(100);
                    pb.setProgress(pct);

                    llCategoryBudgetsContainer.addView(tv);
                    llCategoryBudgetsContainer.addView(pb);
                }
            });
        });
    }

    private void saveGlobalBudget() {
        String val = etGlobalBudgetLimit.getText().toString().trim();
        if (TextUtils.isEmpty(val)) {
            etGlobalBudgetLimit.setError("Montant requis");
            return;
        }
        double limit = Double.parseDouble(val);
        if (limit <= 0) {
            etGlobalBudgetLimit.setError("Doit être > 0");
            return;
        }

        AppDatabase.databaseExecutor.execute(() -> {
            Budget existing = db.budgetDao().getGlobalBudget(currentMonth);
            if (existing != null) {
                existing.limitAmount = limit;
                db.budgetDao().update(existing);
            } else {
                db.budgetDao().insertOrReplace(new Budget(null, currentMonth, limit));
            }
            runOnUiThread(() -> {
                Toast.makeText(this, "Budget global enregistré", Toast.LENGTH_SHORT).show();
                loadBudgetsData();
            });
        });
    }

    private void saveCategoryBudget() {
        if (spBudgetCategory.getSelectedItem() == null) return;
        String val = etCategoryBudgetLimit.getText().toString().trim();
        if (TextUtils.isEmpty(val)) {
            etCategoryBudgetLimit.setError("Montant requis");
            return;
        }
        double limit = Double.parseDouble(val);
        if (limit <= 0) {
            etCategoryBudgetLimit.setError("Doit être > 0");
            return;
        }

        Category selectedCat = (Category) spBudgetCategory.getSelectedItem();

        AppDatabase.databaseExecutor.execute(() -> {
            Budget existing = db.budgetDao().getCategoryBudget(currentMonth, selectedCat.id);
            if (existing != null) {
                existing.limitAmount = limit;
                db.budgetDao().update(existing);
            } else {
                db.budgetDao().insertOrReplace(new Budget(selectedCat.id, currentMonth, limit));
            }
            runOnUiThread(() -> {
                etCategoryBudgetLimit.setText("");
                Toast.makeText(this, "Budget catégorie enregistré", Toast.LENGTH_SHORT).show();
                loadBudgetsData();
            });
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}