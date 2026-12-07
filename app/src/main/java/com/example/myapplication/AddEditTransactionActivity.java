package com.example.myapplication;

import android.Manifest;
import android.app.DatePickerDialog;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.example.myapplication.database.AppDatabase;
import com.example.myapplication.database.Category;
import com.example.myapplication.database.Transaction;
import com.example.myapplication.utils.NotificationHelper;
import com.example.myapplication.utils.PreferenceManager;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AddEditTransactionActivity extends AppCompatActivity {

    private TextView tvFormTitle;
    private RadioButton rbExpense, rbIncome;
    private EditText etAmount, etDate, etNote;
    private Spinner spCurrency, spCategory;
    private ImageView ivReceiptPreview;

    private AppDatabase db;
    private List<Category> categories = new ArrayList<>();
    private int transactionId = -1;
    private Transaction existingTransaction = null;
    private String currentPhotoPath = null;

    private final ActivityResultLauncher<Uri> takePictureLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                if (success && currentPhotoPath != null) {
                    ivReceiptPreview.setVisibility(View.VISIBLE);
                    ivReceiptPreview.setImageURI(Uri.fromFile(new File(currentPhotoPath)));
                } else {
                    currentPhotoPath = (existingTransaction != null) ? existingTransaction.receiptImagePath : null;
                }
            });

    private final ActivityResultLauncher<String> requestCameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    launchCamera();
                } else {
                    Toast.makeText(this, "Permission caméra refusée", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_transaction);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        db = AppDatabase.getInstance(this);
        tvFormTitle = findViewById(R.id.tvFormTitle);
        rbExpense = findViewById(R.id.rbExpense);
        rbIncome = findViewById(R.id.rbIncome);
        etAmount = findViewById(R.id.etAmount);
        etDate = findViewById(R.id.etDate);
        etNote = findViewById(R.id.etNote);
        spCurrency = findViewById(R.id.spCurrency);
        spCategory = findViewById(R.id.spCategory);
        ivReceiptPreview = findViewById(R.id.ivReceiptPreview);

        Button btnTakePhoto = findViewById(R.id.btnTakePhoto);
        Button btnSave = findViewById(R.id.btnSaveTransaction);

        String[] currencies = {"MAD", "EUR", "USD"};
        ArrayAdapter<String> currencyAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, currencies);
        currencyAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spCurrency.setAdapter(currencyAdapter);

        String defaultCurrency = new PreferenceManager(this).getDefaultCurrency();
        for (int i = 0; i < currencies.length; i++) {
            if (currencies[i].equals(defaultCurrency)) {
                spCurrency.setSelection(i);
                break;
            }
        }

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        etDate.setText(sdf.format(new Date()));
        etDate.setOnClickListener(v -> showDatePicker());

        transactionId = getIntent().getIntExtra("TRANSACTION_ID", -1);

        loadCategoriesAndData(currencies);

        btnTakePhoto.setOnClickListener(v -> {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                launchCamera();
            } else {
                requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA);
            }
        });

        btnSave.setOnClickListener(v -> saveTransaction());
    }

    private void loadCategoriesAndData(String[] currencies) {
        AppDatabase.databaseExecutor.execute(() -> {
            categories = db.categoryDao().getAll();
            if (transactionId != -1) {
                existingTransaction = db.transactionDao().getById(transactionId);
            }

            runOnUiThread(() -> {
                ArrayAdapter<Category> catAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, categories);
                catAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spCategory.setAdapter(catAdapter);

                if (existingTransaction != null) {
                    tvFormTitle.setText("Modifier la transaction");
                    if ("INCOME".equals(existingTransaction.type)) {
                        rbIncome.setChecked(true);
                    } else {
                        rbExpense.setChecked(true);
                    }
                    etAmount.setText(String.valueOf(existingTransaction.amount));
                    etDate.setText(existingTransaction.date);
                    etNote.setText(existingTransaction.note);

                    for (int i = 0; i < currencies.length; i++) {
                        if (currencies[i].equals(existingTransaction.currency)) {
                            spCurrency.setSelection(i);
                            break;
                        }
                    }
                    for (int i = 0; i < categories.size(); i++) {
                        if (categories.get(i).id == existingTransaction.categoryId) {
                            spCategory.setSelection(i);
                            break;
                        }
                    }
                    if (!TextUtils.isEmpty(existingTransaction.receiptImagePath)) {
                        currentPhotoPath = existingTransaction.receiptImagePath;
                        File imgFile = new File(currentPhotoPath);
                        if (imgFile.exists()) {
                            ivReceiptPreview.setVisibility(View.VISIBLE);
                            ivReceiptPreview.setImageURI(Uri.fromFile(imgFile));
                        }
                    }
                }
            });
        });
    }

    private void showDatePicker() {
        Calendar cal = Calendar.getInstance();
        new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            String formatted = String.format(Locale.getDefault(), "%04d-%02d-%02d", year, month + 1, dayOfMonth);
            etDate.setText(formatted);
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void launchCamera() {
        try {
            String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
            File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
            File imageFile = File.createTempFile("TICKET_" + timeStamp + "_", ".jpg", storageDir);
            currentPhotoPath = imageFile.getAbsolutePath();
            Uri photoUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", imageFile);
            takePictureLauncher.launch(photoUri);
        } catch (IOException e) {
            Toast.makeText(this, "Erreur création fichier photo", Toast.LENGTH_SHORT).show();
        }
    }

    private void saveTransaction() {
        String amountStr = etAmount.getText().toString().trim();
        if (TextUtils.isEmpty(amountStr)) {
            etAmount.setError("Montant obligatoire");
            return;
        }
        double amount;
        try {
            amount = Double.parseDouble(amountStr);
        } catch (NumberFormatException e) {
            etAmount.setError("Montant invalide");
            return;
        }
        if (amount <= 0) {
            etAmount.setError("Le montant doit être strictement supérieur à 0");
            return;
        }
        if (spCategory.getSelectedItem() == null) {
            Toast.makeText(this, "Veuillez sélectionner une catégorie", Toast.LENGTH_SHORT).show();
            return;
        }

        String type = rbIncome.isChecked() ? "INCOME" : "EXPENSE";
        Category selectedCategory = (Category) spCategory.getSelectedItem();
        String currency = spCurrency.getSelectedItem().toString();
        String date = etDate.getText().toString().trim();
        String note = etNote.getText().toString().trim();
        String monthPrefix = date.substring(0, 7);

        AppDatabase.databaseExecutor.execute(() -> {
            if (existingTransaction != null) {
                existingTransaction.amount = amount;
                existingTransaction.type = type;
                existingTransaction.categoryId = selectedCategory.id;
                existingTransaction.currency = currency;
                existingTransaction.date = date;
                existingTransaction.note = note;
                existingTransaction.receiptImagePath = currentPhotoPath;
                db.transactionDao().update(existingTransaction);
            } else {
                Transaction tx = new Transaction(amount, type, selectedCategory.id, currency, date, note, currentPhotoPath);
                db.transactionDao().insert(tx);
            }

            if ("EXPENSE".equals(type)) {
                NotificationHelper.checkAndNotifyBudgets(this, db, monthPrefix, selectedCategory.id);
            }

            runOnUiThread(() -> {
                Toast.makeText(this, "Transaction enregistrée", Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
                finish();
            });
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}