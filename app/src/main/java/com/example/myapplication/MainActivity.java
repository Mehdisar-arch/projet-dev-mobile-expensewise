/*
 * Projet : ExpenseWise
 * Fichier : MainActivity.java
 * Description : Tableau de bord principal, solde consolidé, budget global et liste des transactions
 * Responsable(s) :
 * - Sarsar El Mehdi - Mohib Walid -Khalil Benbouziane
 */
package com.example.myapplication;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.myapplication.database.AppDatabase;
import com.example.myapplication.database.Budget;
import com.example.myapplication.database.Category;
import com.example.myapplication.database.Transaction;
import com.example.myapplication.utils.CurrencyConverter;
import com.example.myapplication.utils.NotificationHelper;
import com.example.myapplication.utils.PreferenceManager;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private static final String TAG_CYCLE = "ExpenseWise.Cycle";

    private TextView tvMonthlyBalance, tvBudgetStatus, tvEmptyTransactions;
    private ProgressBar pbGlobalBudget, pbLoadingTransactions;
    private Spinner spFilterMonth, spFilterCategory;
    private ListView lvTransactions;

    private AppDatabase db;
    private final List<Transaction> transactionList = new ArrayList<>();
    private final Map<Integer, String> categoryMap = new HashMap<>();
    private final List<Category> filterCategories = new ArrayList<>();
    private final List<String> monthsList = new ArrayList<>();
    private TransactionAdapter adapter;

    private String selectedMonth;
    private int selectedCategoryId = -1; // -1 = Toutes les catégories

    private final ActivityResultLauncher<Intent> addEditLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) {
                    loadDashboardData();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG_CYCLE, "onCreate");
        setContentView(R.layout.activity_main);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("ExpenseWise");
        }

        NotificationHelper.createNotificationChannel(this);
        requestNotificationPermissionIfNeeded();

        db = AppDatabase.getInstance(this);
        tvMonthlyBalance = findViewById(R.id.tvMonthlyBalance);
        tvBudgetStatus = findViewById(R.id.tvBudgetStatus);
        tvEmptyTransactions = findViewById(R.id.tvEmptyTransactions);
        pbGlobalBudget = findViewById(R.id.pbGlobalBudget);
        pbLoadingTransactions = findViewById(R.id.pbLoadingTransactions);
        spFilterMonth = findViewById(R.id.spFilterMonth);
        spFilterCategory = findViewById(R.id.spFilterCategory);
        lvTransactions = findViewById(R.id.lvTransactions);
        FloatingActionButton fabAdd = findViewById(R.id.fabAddTransaction);

        adapter = new TransactionAdapter(
                this,
                transactionList,
                categoryMap,
                () -> runOnUiThread(this::loadDashboardData)
        );
        lvTransactions.setAdapter(adapter);

        setupMonthSpinner();

        fabAdd.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AddEditTransactionActivity.class);
            addEditLauncher.launch(intent);
        });

        lvTransactions.setOnItemClickListener((parent, view, position, id) -> {
            Transaction clicked = transactionList.get(position);
            Intent intent = new Intent(MainActivity.this, TransactionDetailActivity.class);
            intent.putExtra("TRANSACTION_ID", clicked.id);
            startActivity(intent);
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        Log.d(TAG_CYCLE, "onStart");
    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.d(TAG_CYCLE, "onResume");
        loadCategoriesAndDashboard();
    }

    @Override
    protected void onPause() {
        super.onPause();
        Log.d(TAG_CYCLE, "onPause");
    }

    @Override
    protected void onStop() {
        super.onStop();
        Log.d(TAG_CYCLE, "onStop");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Log.d(TAG_CYCLE, "onDestroy");
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {})
                    .launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    private void setupMonthSpinner() {
        monthsList.clear();
        Calendar cal = Calendar.getInstance();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM", Locale.getDefault());
        for (int i = 0; i < 12; i++) {
            monthsList.add(sdf.format(cal.getTime()));
            cal.add(Calendar.MONTH, -1);
        }
        selectedMonth = monthsList.get(0);

        ArrayAdapter<String> monthAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, monthsList);
        monthAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spFilterMonth.setAdapter(monthAdapter);

        spFilterMonth.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedMonth = monthsList.get(position);
                loadDashboardData();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void loadCategoriesAndDashboard() {
        AppDatabase.databaseExecutor.execute(() -> {
            List<Category> cats = db.categoryDao().getAll();
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;

                categoryMap.clear();
                filterCategories.clear();

                Category allOption = new Category("Toutes");
                allOption.id = -1;
                filterCategories.add(allOption);

                for (Category c : cats) {
                    categoryMap.put(c.id, c.name);
                    filterCategories.add(c);
                }

                ArrayAdapter<Category> catAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, filterCategories);
                catAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spFilterCategory.setAdapter(catAdapter);

                // Restaurer la sélection précédente du filtre catégorie si possible
                for (int i = 0; i < filterCategories.size(); i++) {
                    if (filterCategories.get(i).id == selectedCategoryId) {
                        spFilterCategory.setSelection(i);
                        break;
                    }
                }

                spFilterCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                        selectedCategoryId = filterCategories.get(position).id;
                        loadDashboardData();
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {}
                });

                loadDashboardData();
            });
        });
    }

    private void loadDashboardData() {
        pbLoadingTransactions.setVisibility(View.VISIBLE);
        String defaultCurrency = new PreferenceManager(this).getDefaultCurrency();
        CurrencyConverter converter = CurrencyConverter.fromCache(this);

        AppDatabase.databaseExecutor.execute(() -> {
            List<Transaction> list = (selectedCategoryId == -1)
                    ? db.transactionDao().getByMonth(selectedMonth)
                    : db.transactionDao().getByMonthAndCategory(selectedMonth, selectedCategoryId);

            double totalIncome = converter.totalIn(
                    db.transactionDao().totalsByCurrency("INCOME", selectedMonth), defaultCurrency);
            double totalExpense = converter.totalIn(
                    db.transactionDao().totalsByCurrency("EXPENSE", selectedMonth), defaultCurrency);
            double balance = totalIncome - totalExpense;
            Budget globalBudget = db.budgetDao().getGlobalBudget(selectedMonth);

            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;

                pbLoadingTransactions.setVisibility(View.GONE);
                transactionList.clear();
                transactionList.addAll(list);
                adapter.notifyDataSetChanged();

                tvEmptyTransactions.setVisibility(transactionList.isEmpty() ? View.VISIBLE : View.GONE);
                tvMonthlyBalance.setText(String.format(Locale.getDefault(), "%.2f %s", balance, defaultCurrency));

                if (globalBudget != null && globalBudget.limitAmount > 0) {
                    int pct = (int) Math.min(100, (totalExpense / globalBudget.limitAmount) * 100);
                    pbGlobalBudget.setProgress(pct);
                    tvBudgetStatus.setText(String.format(Locale.getDefault(),
                            "Dépenses : %.2f / %.2f %s (%d%%)",
                            totalExpense, globalBudget.limitAmount, defaultCurrency, pct));
                } else {
                    pbGlobalBudget.setProgress(0);
                    tvBudgetStatus.setText(String.format(Locale.getDefault(),
                            "Dépenses du mois : %.2f %s (Budget non défini)", totalExpense, defaultCurrency));
                }
            });
        });
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.menu_categories) {
            startActivity(new Intent(this, CategoryActivity.class));
            return true;
        } else if (id == R.id.menu_budgets) {
            Intent intent = new Intent(this, BudgetActivity.class);
            intent.putExtra("MONTH", selectedMonth);
            startActivity(intent);
            return true;
        } else if (id == R.id.menu_stats) {
            Intent intent = new Intent(this, StatsActivity.class);
            intent.putExtra("MONTH", selectedMonth);
            startActivity(intent);
            return true;
        } else if (id == R.id.menu_currency) {
            startActivity(new Intent(this, CurrencyActivity.class));
            return true;
        } else if (id == R.id.menu_settings) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}