package com.example.data;

import android.app.Application;

import androidx.lifecycle.LiveData;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PosRepository {
    private final PosDao posDao;
    private final LiveData<List<Product>> allProducts;
    private final LiveData<List<Customer>> allCustomers;
    private final LiveData<List<SaleTransaction>> allSales;
    private final LiveData<List<Expense>> allExpenses;

    private final ExecutorService executorService = Executors.newFixedThreadPool(4);

    public PosRepository(Application application) {
        PosDatabase db = PosDatabase.getDatabase(application);
        posDao = db.posDao();
        allProducts = posDao.getAllProducts();
        allCustomers = posDao.getAllCustomers();
        allSales = posDao.getAllSales();
        allExpenses = posDao.getAllExpenses();
    }

    public LiveData<List<Product>> getAllProducts() { return allProducts; }
    public LiveData<List<Product>> getLowStockProducts() { return posDao.getLowStockProducts(); }
    public LiveData<List<Product>> searchProducts(String query) { return posDao.searchProducts(query); }
    public LiveData<List<Customer>> getAllCustomers() { return allCustomers; }
    public LiveData<List<SaleTransaction>> getAllSales() { return allSales; }
    public LiveData<List<Expense>> getAllExpenses() { return allExpenses; }

    public void insertProduct(Product product) {
        executorService.execute(() -> posDao.insertProduct(product));
    }

    public void updateProduct(Product product) {
        executorService.execute(() -> posDao.updateProduct(product));
    }

    public void deleteProduct(Product product) {
        executorService.execute(() -> posDao.deleteProduct(product));
    }

    public void insertCustomer(Customer customer) {
        executorService.execute(() -> posDao.insertCustomer(customer));
    }

    public void updateCustomer(Customer customer) {
        executorService.execute(() -> posDao.updateCustomer(customer));
    }

    public void deleteCustomer(Customer customer) {
        executorService.execute(() -> posDao.deleteCustomer(customer));
    }

    public void insertSale(SaleTransaction sale) {
        executorService.execute(() -> posDao.insertSale(sale));
    }

    public void insertExpense(Expense expense) {
        executorService.execute(() -> posDao.insertExpense(expense));
    }

    public void deleteExpense(Expense expense) {
        executorService.execute(() -> posDao.deleteExpense(expense));
    }

    public void resetAllData() {
        executorService.execute(() -> {
            posDao.deleteAllProducts();
            posDao.deleteAllCustomers();
            posDao.deleteAllSales();
            posDao.deleteAllExpenses();
            seedDefaultData();
        });
    }

    public void seedDefaultData() {
        executorService.execute(() -> {
            // Seed products
            posDao.insertProduct(new Product("စာအုပ် 100 မျက်နှာ", "စာရေးကိရိယာ", 1200, 1500, 45, "စင် A1", "88500100201", 10));
            posDao.insertProduct(new Product("ဘောပင် (အပြာ)", "စာရေးကိရိယာ", 300, 500, 120, "စင် A2", "88500100202", 20));
            posDao.insertProduct(new Product("မုန့် 100g", "အထွေထွေ", 800, 1000, 4, "စင် B1", "88500100203", 5));
            posDao.insertProduct(new Product("အအေး ဘူး", "အအေး", 1100, 1400, 25, "ရေခဲသေတ္တာ", "88500100204", 10));

            // Seed customers
            posDao.insertCustomer(new Customer("ကိုမင်းအောင်", "0912345678", 1400, "ပုံမှန် ဝယ်ယူသူ"));
            posDao.insertCustomer(new Customer("မအေးအေး", "0987654321", 0, ""));
            posDao.insertCustomer(new Customer("ဦးလှဖုန်း", "0945678912", 3500, ""));

            // Seed initial today sale
            long now = System.currentTimeMillis();
            posDao.insertSale(new SaleTransaction(now - 3600000, 15000, 3000, null, "လက်လီ", 15000, false, "[]"));
            posDao.insertSale(new SaleTransaction(now - 1800000, 8000, 2000, null, "လက်လီ", 10000, false, "[]"));

            // Seed initial today expense
            posDao.insertExpense(new Expense("မီးဖိုး", 5000, "အထွေထွေ", now, "ဆိုင်သုံး"));
        });
    }
}
