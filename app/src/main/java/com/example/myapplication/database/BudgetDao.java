package com.example.myapplication.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface BudgetDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertOrReplace(Budget budget);

    @Update
    void update(Budget budget);

    @Query("SELECT * FROM budgets WHERE month = :month AND categoryId IS NULL LIMIT 1")
    Budget getGlobalBudget(String month);

    @Query("SELECT * FROM budgets WHERE month = :month AND categoryId = :categoryId LIMIT 1")
    Budget getCategoryBudget(String month, int categoryId);

    @Query("SELECT * FROM budgets WHERE month = :month AND categoryId IS NOT NULL")
    List<Budget> getCategoryBudgetsForMonth(String month);
}