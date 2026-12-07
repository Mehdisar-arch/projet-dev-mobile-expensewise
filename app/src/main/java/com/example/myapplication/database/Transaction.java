package com.example.myapplication.database;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "transactions",
        foreignKeys = @ForeignKey(
                entity = Category.class,
                parentColumns = "id",
                childColumns = "categoryId",
                onDelete = ForeignKey.RESTRICT
        ),
        indices = {@Index("categoryId"), @Index("date")}
)
public class Transaction {
    @PrimaryKey(autoGenerate = true)
    public int id;

    public double amount;

    @NonNull
    public String type; // "EXPENSE" ou "INCOME"

    public int categoryId;

    @NonNull
    public String currency; // "MAD", "EUR", "USD"

    @NonNull
    public String date; // Format "AAAA-MM-JJ"

    public String note;

    public String receiptImagePath; // Chemin absolu de la photo du ticket

    public Transaction(double amount, @NonNull String type, int categoryId,
                       @NonNull String currency, @NonNull String date,
                       String note, String receiptImagePath) {
        this.amount = amount;
        this.type = type;
        this.categoryId = categoryId;
        this.currency = currency;
        this.date = date;
        this.note = note;
        this.receiptImagePath = receiptImagePath;
    }
}