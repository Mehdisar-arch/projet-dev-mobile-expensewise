package com.example.myapplication;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.database.AppDatabase;
import com.example.myapplication.database.Category;
import com.example.myapplication.database.Transaction;

import java.io.File;
import java.util.Locale;

public class TransactionDetailActivity extends AppCompatActivity {

    private TextView tvDetailAmount, tvDetailType, tvDetailCategory, tvDetailDate, tvDetailNote, tvReceiptLabel;
    private ImageView ivDetailReceipt;

    private AppDatabase db;
    private int transactionId;
    private Transaction currentTransaction;

    private final ActivityResultLauncher<Intent> editLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) {
                    loadTransactionDetails();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transaction_detail);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Détail de la transaction");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        db = AppDatabase.getInstance(this);
        tvDetailAmount = findViewById(R.id.tvDetailAmount);
        tvDetailType = findViewById(R.id.tvDetailType);
        tvDetailCategory = findViewById(R.id.tvDetailCategory);
        tvDetailDate = findViewById(R.id.tvDetailDate);
        tvDetailNote = findViewById(R.id.tvDetailNote);
        tvReceiptLabel = findViewById(R.id.tvReceiptLabel);
        ivDetailReceipt = findViewById(R.id.ivDetailReceipt);

        Button btnEdit = findViewById(R.id.btnEditTransaction);
        Button btnDelete = findViewById(R.id.btnDeleteTransaction);

        transactionId = getIntent().getIntExtra("TRANSACTION_ID", -1);
        if (transactionId == -1) {
            finish();
            return;
        }

        btnEdit.setOnClickListener(v -> {
            Intent intent = new Intent(this, AddEditTransactionActivity.class);
            intent.putExtra("TRANSACTION_ID", transactionId);
            editLauncher.launch(intent);
        });

        btnDelete.setOnClickListener(v -> confirmDelete());

        loadTransactionDetails();
    }

    private void loadTransactionDetails() {
        AppDatabase.databaseExecutor.execute(() -> {
            currentTransaction = db.transactionDao().getById(transactionId);
            if (currentTransaction == null) {
                runOnUiThread(this::finish);
                return;
            }
            Category cat = db.categoryDao().getById(currentTransaction.categoryId);
            String catName = (cat != null) ? cat.name : "Inconnue";

            runOnUiThread(() -> {
                boolean isIncome = "INCOME".equals(currentTransaction.type);
                String sign = isIncome ? "+" : "-";
                tvDetailAmount.setText(String.format(Locale.getDefault(), "%s%.2f %s",
                        sign, currentTransaction.amount, currentTransaction.currency));
                tvDetailAmount.setTextColor(isIncome ? Color.parseColor("#2E7D32") : Color.parseColor("#C62828"));

                tvDetailType.setText("Type : " + (isIncome ? "Revenu" : "Dépense"));
                tvDetailCategory.setText("Catégorie : " + catName);
                tvDetailDate.setText("Date : " + currentTransaction.date);
                tvDetailNote.setText("Note : " + (TextUtils.isEmpty(currentTransaction.note) ? "Aucune" : currentTransaction.note));

                if (!TextUtils.isEmpty(currentTransaction.receiptImagePath)) {
                    File imgFile = new File(currentTransaction.receiptImagePath);
                    if (imgFile.exists()) {
                        tvReceiptLabel.setVisibility(View.VISIBLE);
                        ivDetailReceipt.setVisibility(View.VISIBLE);
                        ivDetailReceipt.setImageURI(Uri.fromFile(imgFile));
                    }
                }
            });
        });
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle("Supprimer la transaction")
                .setMessage("Voulez-vous vraiment supprimer cette transaction ?")
                .setPositiveButton("Supprimer", (dialog, which) -> AppDatabase.databaseExecutor.execute(() -> {
                    if (currentTransaction != null) {
                        db.transactionDao().delete(currentTransaction);
                    }
                    runOnUiThread(() -> {
                        Toast.makeText(this, "Transaction supprimée", Toast.LENGTH_SHORT).show();
                        finish();
                    });
                }))
                .setNegativeButton("Annuler", null)
                .show();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}