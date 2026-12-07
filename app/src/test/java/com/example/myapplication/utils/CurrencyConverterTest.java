/*
 * Projet : ExpenseWise
 * Fichier : CurrencyConverterTest.java
 * Description : Tests unitaires JUnit pour la conversion et la consolidation multi-devises
 * Responsable(s) :
 * - Sarsar El Mehdi - Mohib Walid -Khalil Benbouziane
 */
package com.example.myapplication.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import com.example.myapplication.database.CurrencyTotal;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CurrencyConverterTest {

    @Test
    public void testConvertSameCurrency() {
        CurrencyConverter converter = CurrencyConverter.withFallback();
        assertEquals(250.0, converter.convert(250.0, "MAD", "MAD"), 0.001);
    }

    @Test
    public void testConvertEurToMadWithFallback() {
        CurrencyConverter converter = CurrencyConverter.withFallback();
        // Taux de secours : 1 EUR = 10.8 MAD -> 400 EUR = 4320 MAD
        assertEquals(4320.0, converter.convert(400.0, "EUR", "MAD"), 0.001);
    }

    @Test
    public void testConvertWithApiMadBaseRates() {
        Map<String, Double> apiRates = new HashMap<>();
        apiRates.put("EUR", 0.091033); // 1 MAD = 0.091033 EUR -> 1 EUR ≈ 10.9850 MAD
        CurrencyConverter converter = CurrencyConverter.fromMadBaseRates(apiRates);

        assertEquals(1098.50, converter.convert(100.0, "EUR", "MAD"), 0.05);
    }

    @Test
    public void testTotalInConsolidatesMultipleCurrencies() {
        CurrencyConverter converter = CurrencyConverter.withFallback();
        CurrencyTotal eurTotal = new CurrencyTotal();
        eurTotal.currency = "EUR";
        eurTotal.total = 400.0; // 4320 MAD

        CurrencyTotal madTotal = new CurrencyTotal();
        madTotal.currency = "MAD";
        madTotal.total = 520.0; // 520 MAD

        List<CurrencyTotal> totals = Arrays.asList(eurTotal, madTotal);
        assertEquals(4840.0, converter.totalIn(totals, "MAD"), 0.001);
    }

    @Test
    public void testUnknownCurrencyThrowsException() {
        CurrencyConverter converter = CurrencyConverter.withFallback();
        assertThrows(IllegalArgumentException.class, () ->
                converter.convert(100.0, "GBP", "MAD"));
    }
}