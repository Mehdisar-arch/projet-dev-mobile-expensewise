package com.example.myapplication.database;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface TransactionDao {
    @Insert
    long insert(Transaction transaction);

    @Update
    void update(Transaction transaction);

    @Delete
    void delete(Transaction transaction);

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    Transaction getById(int id);

    @Query("SELECT * FROM transactions WHERE date LIKE :monthPrefix || '%' ORDER BY date DESC, id DESC")
    List<Transaction> getByMonth(String monthPrefix);

    @Query("SELECT * FROM transactions WHERE date LIKE :monthPrefix || '%' AND categoryId = :categoryId ORDER BY date DESC, id DESC")
    List<Transaction> getByMonthAndCategory(String monthPrefix, int categoryId);

    @Query("SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE type = :type AND date LIKE :monthPrefix || '%'")
    double getTotalByTypeAndMonth(String type, String monthPrefix);

    @Query("SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE type = 'EXPENSE' AND categoryId = :categoryId AND date LIKE :monthPrefix || '%'")
    double getExpenseByCategoryAndMonth(int categoryId, String monthPrefix);

    @Query("SELECT currency, SUM(amount) AS total FROM transactions " +
            "WHERE type = :type AND date LIKE :monthPrefix || '%' GROUP BY currency")
    List<CurrencyTotal> totalsByCurrency(String type, String monthPrefix);

    @Query("SELECT currency, SUM(amount) AS total FROM transactions " +
            "WHERE type = 'EXPENSE' AND categoryId = :categoryId AND date LIKE :monthPrefix || '%' " +
            "GROUP BY currency")
    List<CurrencyTotal> expensesByCurrencyForCategory(int categoryId, String monthPrefix);
}