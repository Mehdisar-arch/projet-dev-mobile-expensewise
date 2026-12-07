package com.example.myapplication.database;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "budgets",
        foreignKeys = @ForeignKey(
                entity = Category.class,
                parentColumns = "id",
                childColumns = "categoryId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {@Index(value = {"categoryId", "month"}, unique = true)}
)
public class Budget {
    @PrimaryKey(autoGenerate = true)
    public int id;

    @Nullable
    public Integer categoryId; // null = budget mensuel global

    @NonNull
    public String month; // Format "AAAA-MM"

    public double limitAmount;

    public Budget(@Nullable Integer categoryId, @NonNull String month, double limitAmount) {
        this.categoryId = categoryId;
        this.month = month;
        this.limitAmount = limitAmount;
    }
}