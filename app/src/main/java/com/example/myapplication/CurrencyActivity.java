package com.example.myapplication;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.database.AppDatabase;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;

public class CurrencyActivity extends AppCompatActivity {

    private EditText etConvertAmount;
    private Spinner spFromCurrency, spToCurrency;
    private ProgressBar pbCurrencyLoading;
    private TextView tvConversionResult, tvRateInfo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_currency);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Convertisseur de devises");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        etConvertAmount = findViewById(R.id.etConvertAmount);
        spFromCurrency = findViewById(R.id.spFromCurrency);
        spToCurrency = findViewById(R.id.spToCurrency);
        pbCurrencyLoading = findViewById(R.id.pbCurrencyLoading);
        tvConversionResult = findViewById(R.id.tvConversionResult);
        tvRateInfo = findViewById(R.id.tvRateInfo);
        Button btnConvert = findViewById(R.id.btnConvert);

        String[] currencies = {"MAD", "EUR", "USD"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, currencies);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spFromCurrency.setAdapter(adapter);
        spToCurrency.setAdapter(adapter);
        spToCurrency.setSelection(1); // EUR par défaut en destination

        double passedAmount = getIntent().getDoubleExtra("AMOUNT", -1);
        if (passedAmount > 0) {
            etConvertAmount.setText(String.valueOf(passedAmount));
        }

        btnConvert.setOnClickListener(v -> convertCurrency());
    }

    private void convertCurrency() {
        String amountStr = etConvertAmount.getText().toString().trim();
        if (TextUtils.isEmpty(amountStr)) {
            etConvertAmount.setError("Saisissez un montant");
            return;
        }
        double amount;
        try {
            amount = Double.parseDouble(amountStr);
        } catch (NumberFormatException e) {
            etConvertAmount.setError("Montant invalide");
            return;
        }

        String from = spFromCurrency.getSelectedItem().toString();
        String to = spToCurrency.getSelectedItem().toString();

        if (from.equals(to)) {
            tvConversionResult.setText(String.format(Locale.getDefault(), "Résultat : %.2f %s", amount, to));
            tvRateInfo.setText("Taux : 1.0000");
            return;
        }

        pbCurrencyLoading.setVisibility(View.VISIBLE);

        AppDatabase.databaseExecutor.execute(() -> {
            SharedPreferences ratePrefs = getSharedPreferences("currency_rates_cache", MODE_PRIVATE);
            String rateKey = from + "_" + to;

            try {
                // API REST publique gratuite sans clé API
                URL url = new URL("https://open.er-api.com/v6/latest/" + from);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(6000);
                conn.setReadTimeout(6000);

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
                reader.close();

                JSONObject json = new JSONObject(sb.toString());
                JSONObject rates = json.getJSONObject("rates");
                double rate = rates.getDouble(to);

                // Sauvegarder le dernier taux connu localement
                ratePrefs.edit().putFloat(rateKey, (float) rate).apply();

                double converted = amount * rate;
                runOnUiThread(() -> {
                    pbCurrencyLoading.setVisibility(View.GONE);
                    tvConversionResult.setText(String.format(Locale.getDefault(), "Résultat : %.2f %s", converted, to));
                    tvRateInfo.setText(String.format(Locale.getDefault(), "Taux en direct : 1 %s = %.4f %s", from, rate, to));
                });

            } catch (Exception e) {
                // Mode hors-ligne : récupération du dernier taux enregistré
                float cachedRate = ratePrefs.getFloat(rateKey, -1f);
                runOnUiThread(() -> {
                    pbCurrencyLoading.setVisibility(View.GONE);
                    if (cachedRate > 0) {
                        double converted = amount * cachedRate;
                        tvConversionResult.setText(String.format(Locale.getDefault(), "Résultat : %.2f %s", converted, to));
                        tvRateInfo.setText(String.format(Locale.getDefault(),
                                "Hors-ligne — dernier taux enregistré : 1 %s = %.4f %s", from, cachedRate, to));
                    } else {
                        Toast.makeText(this, "Erreur de connexion et aucun taux enregistré.", Toast.LENGTH_LONG).show();
                        tvRateInfo.setText("Impossible de récupérer les taux sans connexion Internet.");
                    }
                });
            }
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}