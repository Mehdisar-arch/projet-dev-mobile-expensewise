package com.example.myapplication;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.database.AppDatabase;
import com.example.myapplication.database.Category;

import java.util.ArrayList;
import java.util.List;

public class CategoryActivity extends AppCompatActivity {

    private EditText etCategoryName;
    private AppDatabase db;
    private final List<Category> categoryList = new ArrayList<>();
    private ArrayAdapter<Category> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_category);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Catégories");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        db = AppDatabase.getInstance(this);
        etCategoryName = findViewById(R.id.etCategoryName);
        Button btnAddCategory = findViewById(R.id.btnAddCategory);
        ListView lvCategories = findViewById(R.id.lvCategories);

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, categoryList);
        lvCategories.setAdapter(adapter);

        btnAddCategory.setOnClickListener(v -> addCategory());

        lvCategories.setOnItemClickListener((parent, view, position, id) -> {
            Category selected = categoryList.get(position);
            showEditOrDeleteDialog(selected);
        });

        loadCategories();
    }

    private void loadCategories() {
        AppDatabase.databaseExecutor.execute(() -> {
            List<Category> list = db.categoryDao().getAll();
            runOnUiThread(() -> {
                categoryList.clear();
                categoryList.addAll(list);
                adapter.notifyDataSetChanged();
            });
        });
    }

    private void addCategory() {
        String name = etCategoryName.getText().toString().trim();
        if (TextUtils.isEmpty(name)) {
            etCategoryName.setError("Le nom de la catégorie est obligatoire");
            return;
        }

        AppDatabase.databaseExecutor.execute(() -> {
            int exists = db.categoryDao().countByName(name, -1);
            if (exists > 0) {
                runOnUiThread(() -> {
                    etCategoryName.setError("Cette catégorie existe déjà");
                    etCategoryName.requestFocus();
                });
                return;
            }
            db.categoryDao().insert(new Category(name));
            runOnUiThread(() -> {
                etCategoryName.setError(null);
                etCategoryName.setText("");
                Toast.makeText(this, "Catégorie ajoutée", Toast.LENGTH_SHORT).show();
                loadCategories();
            });
        });
    }

    private void showEditOrDeleteDialog(Category category) {
        final EditText input = new EditText(this);
        input.setText(category.name);

        new AlertDialog.Builder(this)
                .setTitle("Modifier ou supprimer")
                .setView(input)
                .setPositiveButton("Enregistrer", (dialog, which) -> {
                    String newName = input.getText().toString().trim();
                    if (TextUtils.isEmpty(newName)) {
                        Toast.makeText(this, "Le nom ne peut pas être vide", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    AppDatabase.databaseExecutor.execute(() -> {
                        if (db.categoryDao().countByName(newName, category.id) > 0) {
                            runOnUiThread(() -> Toast.makeText(this, "Nom déjà utilisé", Toast.LENGTH_SHORT).show());
                            return;
                        }
                        category.name = newName;
                        db.categoryDao().update(category);
                        runOnUiThread(() -> {
                            Toast.makeText(this, "Catégorie modifiée", Toast.LENGTH_SHORT).show();
                            loadCategories();
                        });
                    });
                })
                .setNegativeButton("Supprimer", (dialog, which) -> confirmDeleteCategory(category))
                .setNeutralButton("Annuler", null)
                .show();
    }

    private void confirmDeleteCategory(Category category) {
        AppDatabase.databaseExecutor.execute(() -> {
            int txCount = db.categoryDao().countTransactionsForCategory(category.id);
            runOnUiThread(() -> {
                if (txCount > 0) {
                    Toast.makeText(this, "Impossible : catégorie utilisée par " + txCount + " transaction(s)", Toast.LENGTH_LONG).show();
                } else {
                    new AlertDialog.Builder(this)
                            .setTitle("Confirmer la suppression")
                            .setMessage("Supprimer la catégorie « " + category.name + " » ?")
                            .setPositiveButton("Oui", (d, w) -> AppDatabase.databaseExecutor.execute(() -> {
                                db.categoryDao().delete(category);
                                runOnUiThread(() -> {
                                    Toast.makeText(this, "Catégorie supprimée", Toast.LENGTH_SHORT).show();
                                    loadCategories();
                                });
                            }))
                            .setNegativeButton("Non", null)
                            .show();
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