package com.example.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface PosDao {
    // Products
    @Query("SELECT * FROM products ORDER BY id DESC")
    LiveData<List<Product>> getAllProducts();

    @Query("SELECT * FROM products WHERE stockQuantity <= minStockLevel ORDER BY stockQuantity ASC")
    LiveData<List<Product>> getLowStockProducts();

    @Query("SELECT * FROM products WHERE name LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%' OR barcode LIKE '%' || :query || '%' ORDER BY name ASC")
    LiveData<List<Product>> searchProducts(String query);

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    Product getProductByIdSync(long id);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertProduct(Product product);

    @Update
    void updateProduct(Product product);

    @Delete
    void deleteProduct(Product product);

    // Customers
    @Query("SELECT * FROM customers ORDER BY name ASC")
    LiveData<List<Customer>> getAllCustomers();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertCustomer(Customer customer);

    @Update
    void updateCustomer(Customer customer);

    @Delete
    void deleteCustomer(Customer customer);

    @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
    Customer getCustomerByIdSync(long id);

    // Sales
    @Query("SELECT * FROM sales ORDER BY timestamp DESC")
    LiveData<List<SaleTransaction>> getAllSales();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertSale(SaleTransaction sale);

    // Expenses
    @Query("SELECT * FROM expenses ORDER BY timestamp DESC")
    LiveData<List<Expense>> getAllExpenses();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertExpense(Expense expense);

    @Delete
    void deleteExpense(Expense expense);

    // Clear all tables
    @Query("DELETE FROM products")
    void deleteAllProducts();

    @Query("DELETE FROM customers")
    void deleteAllCustomers();

    @Query("DELETE FROM sales")
    void deleteAllSales();

    @Query("DELETE FROM expenses")
    void deleteAllExpenses();
}
