/*
 * Projet : ExpenseWise
 * Fichier : TransactionAdapter.java
 * Description : Adaptateur personnalisé pour la liste des transactions avec PopupMenu
 * Responsable(s) :
 * - Sarsar El Mehdi - Mohib Walid -Khalil Benbouziane
 */
package com.example.myapplication;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import com.example.myapplication.database.AppDatabase;
import com.example.myapplication.database.Transaction;

import java.util.List;
import java.util.Locale;
import java.util.Map;

public class TransactionAdapter extends BaseAdapter {

    private final Context context;
    private final List<Transaction> transactions;
    private final Map<Integer, String> categoryNames;
    private final Runnable onDataChanged;

    public TransactionAdapter(Context context, List<Transaction> transactions,
                              Map<Integer, String> categoryNames, Runnable onDataChanged) {
        this.context = context;
        this.transactions = transactions;
        this.categoryNames = categoryNames;
        this.onDataChanged = onDataChanged;
    }

    @Override
    public int getCount() {
        return transactions.size();
    }

    @Override
    public Object getItem(int position) {
        return transactions.get(position);
    }

    @Override
    public long getItemId(int position) {
        return transactions.get(position).id;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.item_transaction, parent, false);
        }

        Transaction tx = transactions.get(position);
        TextView tvCategory = convertView.findViewById(R.id.tvItemCategory);
        TextView tvNoteDate = convertView.findViewById(R.id.tvItemNoteDate);
        TextView tvAmount = convertView.findViewById(R.id.tvItemAmount);
        TextView tvMore = convertView.findViewById(R.id.tvItemMore);

        String catName = categoryNames.getOrDefault(tx.categoryId, "Catégorie");
        tvCategory.setText(catName);

        String subText = tx.date;
        if (!TextUtils.isEmpty(tx.note)) {
            subText += " • " + tx.note;
        }
        tvNoteDate.setText(subText);

        boolean isIncome = "INCOME".equals(tx.type);
        String sign = isIncome ? "+" : "-";
        tvAmount.setText(String.format(Locale.getDefault(), "%s%.2f %s", sign, tx.amount, tx.currency));
        tvAmount.setTextColor(ContextCompat.getColor(context,
                isIncome ? R.color.income_green : R.color.expense_red));

        tvMore.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(v.getContext(), v);
            popup.getMenuInflater().inflate(R.menu.menu_row_popup, popup.getMenu());
            popup.setOnMenuItemClickListener(item -> {
                if (item.getItemId() == R.id.action_edit) {
                    Intent intent = new Intent(context, AddEditTransactionActivity.class);
                    intent.putExtra("TRANSACTION_ID", tx.id);
                    context.startActivity(intent);
                    return true;
                } else if (item.getItemId() == R.id.action_delete) {
                    new AlertDialog.Builder(context)
                            .setTitle("Supprimer la transaction")
                            .setMessage("Confirmer la suppression de cette transaction ?")
                            .setPositiveButton("Supprimer", (d, w) -> AppDatabase.databaseExecutor.execute(() -> {
                                AppDatabase.getInstance(context).transactionDao().delete(tx);
                                if (onDataChanged != null) {
                                    onDataChanged.run();
                                }
                            }))
                            .setNegativeButton("Annuler", null)
                            .show();
                    return true;
                }
                return false;
            });
            popup.show();
        });

        return convertView;
    }
}