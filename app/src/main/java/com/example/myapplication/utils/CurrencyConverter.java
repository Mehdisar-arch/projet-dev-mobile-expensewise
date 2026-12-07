
package com.example.myapplication.utils;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.myapplication.database.CurrencyTotal;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CurrencyConverter {

    /** Valeur d'une unité de chaque devise en MAD. */
    private final Map<String, Double> ratesInMad = new HashMap<>();

    private CurrencyConverter() {
        // Taux de secours utilisés si aucun taux n'est en cache (hors-ligne)
        ratesInMad.put("MAD", 1.0);
        ratesInMad.put("EUR", 10.8);
        ratesInMad.put("USD", 9.9);
    }

    public static CurrencyConverter withFallback() {
        return new CurrencyConverter();
    }

    /** Charge les taux enregistrés en cache par CurrencyActivity, avec repli sur les taux de secours. */
    public static CurrencyConverter fromCache(Context context) {
        CurrencyConverter c = new CurrencyConverter();
        SharedPreferences prefs = context.getSharedPreferences("currency_rates_cache", Context.MODE_PRIVATE);
        float eurToMad = prefs.getFloat("EUR_MAD", -1f);
        float madToEur = prefs.getFloat("MAD_EUR", -1f);
        if (eurToMad > 0) {
            c.ratesInMad.put("EUR", (double) eurToMad);
        } else if (madToEur > 0) {
            c.ratesInMad.put("EUR", 1.0 / madToEur);
        }

        float usdToMad = prefs.getFloat("USD_MAD", -1f);
        float madToUsd = prefs.getFloat("MAD_USD", -1f);
        if (usdToMad > 0) {
            c.ratesInMad.put("USD", (double) usdToMad);
        } else if (madToUsd > 0) {
            c.ratesInMad.put("USD", 1.0 / madToUsd);
        }
        return c;
    }

    public static CurrencyConverter fromMadBaseRates(Map<String, Double> ratesFromMad) {
        CurrencyConverter c = new CurrencyConverter();
        for (Map.Entry<String, Double> e : ratesFromMad.entrySet()) {
            if (e.getValue() != null && e.getValue() > 0) {
                c.ratesInMad.put(e.getKey(), 1.0 / e.getValue());
            }
        }
        c.ratesInMad.put("MAD", 1.0);
        return c;
    }

    public double convert(double amount, String from, String to) {
        Double rateFrom = ratesInMad.get(from);
        Double rateTo = ratesInMad.get(to);
        if (rateFrom == null || rateTo == null) {
            throw new IllegalArgumentException("Devise inconnue : " + from + " -> " + to);
        }
        return amount * rateFrom / rateTo;
    }

    /** Convertit chaque total (par devise) vers la devise cible, puis les additionne. */
    public double totalIn(List<CurrencyTotal> totals, String targetCurrency) {
        double sum = 0;
        for (CurrencyTotal t : totals) {
            sum += convert(t.total, t.currency, targetCurrency);
        }
        return sum;
    }
}