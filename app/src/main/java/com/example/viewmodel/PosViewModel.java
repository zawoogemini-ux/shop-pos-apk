package com.example.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.data.Customer;
import com.example.data.Expense;
import com.example.data.PosRepository;
import com.example.data.Product;
import com.example.data.SaleTransaction;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class PosViewModel extends AndroidViewModel {
    private final PosRepository repository;

    private final LiveData<List<Product>> products;
    private final LiveData<List<Customer>> customers;
    private final LiveData<List<SaleTransaction>> sales;
    private final LiveData<List<Expense>> expenses;

    // Cart & Sale State
    private final MutableLiveData<List<CartItem>> cart = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Customer> selectedCustomer = new MutableLiveData<>(null);
    private final MutableLiveData<String> receivedCashText = new MutableLiveData<>("");
    private final MutableLiveData<Boolean> isCreditSale = new MutableLiveData<>(false);

    // Completed Sale Voucher State
    private final MutableLiveData<SaleTransaction> lastCompletedSale = new MutableLiveData<>(null);
    private final MutableLiveData<List<CartItem>> lastSaleItems = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Boolean> showVoucherDialog = new MutableLiveData<>(false);

    // Store Info State
    private final MutableLiveData<String> storeName = new MutableLiveData<>("MK POS");
    private final MutableLiveData<String> storePhone = new MutableLiveData<>("09790001122");
    private final MutableLiveData<String> storeAddress = new MutableLiveData<>("ရန်ကုန်မြို့");

    private final LiveData<List<Product>> lowStockProducts;

    public PosViewModel(@NonNull Application application) {
        super(application);
        repository = new PosRepository(application);

        products = repository.getAllProducts();
        lowStockProducts = repository.getLowStockProducts();
        customers = repository.getAllCustomers();
        sales = repository.getAllSales();
        expenses = repository.getAllExpenses();
    }

    public LiveData<List<Product>> getProducts() { return products; }
    public LiveData<List<Product>> searchProducts(String query) { return repository.searchProducts(query); }
    public LiveData<List<Product>> getLowStockProducts() { return lowStockProducts; }
    public LiveData<List<Customer>> getCustomers() { return customers; }
    public LiveData<List<SaleTransaction>> getSales() { return sales; }
    public LiveData<List<Expense>> getExpenses() { return expenses; }

    public LiveData<List<CartItem>> getCart() { return cart; }
    public LiveData<Customer> getSelectedCustomer() { return selectedCustomer; }
    public LiveData<String> getReceivedCashText() { return receivedCashText; }
    public LiveData<Boolean> getIsCreditSale() { return isCreditSale; }

    public LiveData<SaleTransaction> getLastCompletedSale() { return lastCompletedSale; }
    public LiveData<List<CartItem>> getLastSaleItems() { return lastSaleItems; }
    public LiveData<Boolean> getShowVoucherDialog() { return showVoucherDialog; }

    public LiveData<String> getStoreName() { return storeName; }
    public LiveData<String> getStorePhone() { return storePhone; }
    public LiveData<String> getStoreAddress() { return storeAddress; }

    public void setStoreInfo(String name, String phone, String address) {
        storeName.setValue(name);
        storePhone.setValue(phone);
        storeAddress.setValue(address);
    }

    public void setSelectedCustomer(Customer customer) {
        selectedCustomer.setValue(customer);
    }

    public void setReceivedCashText(String text) {
        receivedCashText.setValue(text);
    }

    public void setIsCreditSale(boolean isCredit) {
        isCreditSale.setValue(isCredit);
    }

    public void addToCart(Product product) {
        List<CartItem> current = cart.getValue() != null ? new ArrayList<>(cart.getValue()) : new ArrayList<>();
        boolean found = false;
        for (CartItem item : current) {
            if (item.getProduct().getId() == product.getId()) {
                item.setQuantity(item.getQuantity() + 1);
                found = true;
                break;
            }
        }
        if (!found) {
            current.add(new CartItem(product, 1));
        }
        cart.setValue(current);
    }

    public void updateCartQuantity(long productId, int delta) {
        List<CartItem> current = cart.getValue() != null ? new ArrayList<>(cart.getValue()) : new ArrayList<>();
        CartItem toRemove = null;
        for (CartItem item : current) {
            if (item.getProduct().getId() == productId) {
                int newQty = item.getQuantity() + delta;
                if (newQty <= 0) {
                    toRemove = item;
                } else {
                    item.setQuantity(newQty);
                }
                break;
            }
        }
        if (toRemove != null) {
            current.remove(toRemove);
        }
        cart.setValue(current);
    }

    public void clearCart() {
        cart.setValue(new ArrayList<>());
        selectedCustomer.setValue(null);
        receivedCashText.setValue("");
        isCreditSale.setValue(false);
    }

    public void completeSale() {
        List<CartItem> currentCart = cart.getValue();
        if (currentCart == null || currentCart.isEmpty()) return;

        double totalAmount = 0;
        double totalCost = 0;
        for (CartItem item : currentCart) {
            totalAmount += item.getTotalSellingPrice();
            totalCost += item.getTotalCostPrice();
        }
        double grossProfit = totalAmount - totalCost;

        double cashPaid = 0;
        try {
            cashPaid = Double.parseDouble(receivedCashText.getValue());
        } catch (Exception ignored) {}

        boolean credit = Boolean.TRUE.equals(isCreditSale.getValue());
        Customer cust = selectedCustomer.getValue();

        String itemsJson = serializeCartItems(currentCart);

        long now = System.currentTimeMillis();
        SaleTransaction sale = new SaleTransaction(
                now,
                totalAmount,
                grossProfit,
                cust != null ? cust.getId() : null,
                cust != null ? cust.getName() : "လက်လီ",
                cashPaid,
                credit,
                itemsJson
        );

        // Update stock for products
        for (CartItem item : currentCart) {
            Product p = item.getProduct();
            int updatedStock = Math.max(0, p.getStockQuantity() - item.getQuantity());
            p.setStockQuantity(updatedStock);
            repository.updateProduct(p);
        }

        // Update customer debt if credit sale
        if (credit && cust != null) {
            double remainingDebt = totalAmount - cashPaid;
            if (remainingDebt > 0) {
                cust.setCurrentDebt(cust.getCurrentDebt() + remainingDebt);
                repository.updateCustomer(cust);
            }
        }

        repository.insertSale(sale);

        // Show Voucher
        lastCompletedSale.setValue(sale);
        lastSaleItems.setValue(new ArrayList<>(currentCart));
        showVoucherDialog.setValue(true);

        clearCart();
    }

    public void dismissVoucherDialog() {
        showVoucherDialog.setValue(false);
    }

    public void saveProduct(String name, String category, double cost, double selling, int stock, String location, String barcode, int minStock, String imagePath, Product existing) {
        if (existing != null) {
            existing.setName(name);
            existing.setCategory(category);
            existing.setCostPrice(cost);
            existing.setSellingPrice(selling);
            existing.setStockQuantity(stock);
            existing.setLocation(location);
            existing.setBarcode(barcode);
            existing.setMinStockLevel(minStock);
            existing.setImagePath(imagePath);
            repository.updateProduct(existing);
        } else {
            Product newProduct = new Product(name, category, cost, selling, stock, location, barcode, minStock, imagePath);
            repository.insertProduct(newProduct);
        }
    }

    public void saveProduct(String name, String category, double cost, double selling, int stock, String location, String barcode, int minStock, Product existing) {
        saveProduct(name, category, cost, selling, stock, location, barcode, minStock, null, existing);
    }

    public void saveProduct(String name, String category, double cost, double selling, int stock, String location, Product existing) {
        saveProduct(name, category, cost, selling, stock, location, "", 5, existing);
    }

    public void deleteProduct(Product product) {
        repository.deleteProduct(product);
    }

    public void saveCustomer(String name, String phone, double debt, String note) {
        Customer customer = new Customer(name, phone, debt, note);
        repository.insertCustomer(customer);
    }

    public void deleteCustomer(Customer customer) {
        repository.deleteCustomer(customer);
    }

    public void processDebtRepayment(Customer customer, double amount, String note) {
        if (customer != null && amount > 0) {
            double newDebt = Math.max(0, customer.getCurrentDebt() - amount);
            customer.setCurrentDebt(newDebt);
            repository.updateCustomer(customer);

            Expense repaymentRecord = new Expense(
                    customer.getName() + " အကြွေးဆပ်ငွေ",
                    amount,
                    "အကြွေးဆပ်",
                    System.currentTimeMillis(),
                    note
            );
            repository.insertExpense(repaymentRecord);
        }
    }

    public void saveExpense(String title, double amount, String category, String note) {
        Expense expense = new Expense(title, amount, category, System.currentTimeMillis(), note);
        repository.insertExpense(expense);
    }

    public void deleteExpense(Expense expense) {
        repository.deleteExpense(expense);
    }

    public void resetAllData() {
        repository.resetAllData();
    }

    public static String formatMoney(double amount) {
        DecimalFormat formatter = new DecimalFormat("#,###");
        return formatter.format(amount) + " ကျပ်";
    }

    public static String formatDate(long timestamp) {
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        return sdf.format(new Date(timestamp));
    }

    public static String formatTime(long timestamp) {
        SimpleDateFormat sdf = new SimpleDateFormat("hh:mm a", Locale.getDefault());
        return sdf.format(new Date(timestamp));
    }

    /**
     * Generates a simple text-based receipt summary for completed transactions
     * with item breakdown, quantities, prices, totals, and store info in Myanmar language.
     */
    public static String generateReceiptSummaryText(
            SaleTransaction sale,
            List<CartItem> items,
            String storeName,
            String storePhone,
            String storeAddress) {
        StringBuilder sb = new StringBuilder();
        sb.append("========================================\n");
        sb.append("             ").append(storeName != null ? storeName : "MK POS").append("\n");
        if (storePhone != null && !storePhone.isEmpty()) {
            sb.append("       ဖုန်းနံပါတ်: ").append(storePhone).append("\n");
        }
        if (storeAddress != null && !storeAddress.isEmpty()) {
            sb.append("       လိပ်စာ: ").append(storeAddress).append("\n");
        }
        sb.append("========================================\n");

        if (sale != null) {
            sb.append("နေ့ရက်: ").append(formatDate(sale.getTimestamp()))
              .append(" | ").append(formatTime(sale.getTimestamp())).append("\n");
            sb.append("ဝယ်ယူသူ: ").append(sale.getCustomerName()).append("\n");
            sb.append("အမျိုးအစား: ").append(sale.isCredit() ? "အကြွေးရောင်း" : "လက်ငင်းရောင်း").append("\n");
        }
        sb.append("----------------------------------------\n");
        sb.append(String.format(Locale.getDefault(), "%-18s %-8s %s\n", "အမည်", "အရေအတွက်", "ကျသင့်ငွေ"));
        sb.append("----------------------------------------\n");

        if (items != null && !items.isEmpty()) {
            int index = 1;
            for (CartItem item : items) {
                String name = item.getProduct() != null ? item.getProduct().getName() : "ပစ္စည်း";
                sb.append(index).append(". ").append(name).append("\n");
                sb.append("   ").append(item.getQuantity()).append(" x ")
                  .append(formatMoney(item.getProduct() != null ? item.getProduct().getSellingPrice() : 0))
                  .append(" = ").append(formatMoney(item.getTotalSellingPrice())).append("\n");
                index++;
            }
        } else {
            sb.append("   ဝယ်ယူထားသော ပစ္စည်းမရှိပါ။\n");
        }

        sb.append("----------------------------------------\n");
        if (sale != null) {
            sb.append("စုစုပေါင်းကျသင့်ငွေ: ").append(formatMoney(sale.getTotalAmount())).append("\n");
            if (sale.isCredit()) {
                sb.append("ပေးချေငွေ: ").append(formatMoney(sale.getReceivedCash())).append("\n");
                double remaining = Math.max(0, sale.getTotalAmount() - sale.getReceivedCash());
                sb.append("ကျန်အကြွေးငွေ: ").append(formatMoney(remaining)).append("\n");
            } else {
                if (sale.getReceivedCash() > 0) {
                    sb.append("ပေးငွေ: ").append(formatMoney(sale.getReceivedCash())).append("\n");
                    double change = Math.max(0, sale.getReceivedCash() - sale.getTotalAmount());
                    sb.append("ပြန်အမ်းငွေ: ").append(formatMoney(change)).append("\n");
                }
            }
        }
        sb.append("========================================\n");
        sb.append("   ဝယ်ယူအားပေးမှုကို အထူးကျေးဇူးတင်ပါသည်!\n");
        sb.append("========================================\n");

        return sb.toString();
    }

    public String generateCurrentReceiptSummaryText() {
        return generateReceiptSummaryText(
                lastCompletedSale.getValue(),
                lastSaleItems.getValue(),
                storeName.getValue(),
                storePhone.getValue(),
                storeAddress.getValue()
        );
    }

    public static String serializeCartItems(List<CartItem> items) {
        if (items == null || items.isEmpty()) return "[]";
        JSONArray jsonArray = new JSONArray();
        for (CartItem item : items) {
            try {
                JSONObject obj = new JSONObject();
                if (item.getProduct() != null) {
                    obj.put("name", item.getProduct().getName());
                    obj.put("price", item.getProduct().getSellingPrice());
                    obj.put("cost", item.getProduct().getCostPrice());
                }
                obj.put("qty", item.getQuantity());
                jsonArray.put(obj);
            } catch (Exception ignored) {}
        }
        return jsonArray.toString();
    }

    public static List<CartItem> parseCartItemsJson(String json) {
        List<CartItem> list = new ArrayList<>();
        if (json == null || json.trim().isEmpty()) return list;
        try {
            JSONArray jsonArray = new JSONArray(json);
            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject obj = jsonArray.getJSONObject(i);
                String name = obj.optString("name", "ပစ္စည်း");
                double price = obj.optDouble("price", 0);
                double cost = obj.optDouble("cost", 0);
                int qty = obj.optInt("qty", 1);
                Product p = new Product(name, "အထွေထွေ", cost, price, 0, "", "", 0);
                list.add(new CartItem(p, qty));
            }
        } catch (Exception ignored) {}
        return list;
    }

    public static String formatItemsSummaryFromTransaction(SaleTransaction sale) {
        if (sale == null || sale.getItemsJson() == null || sale.getItemsJson().trim().isEmpty()) {
            return "ပစ္စည်းအသေးစိတ် မရှိပါ";
        }
        List<CartItem> items = parseCartItemsJson(sale.getItemsJson());
        if (items.isEmpty()) return "ပစ္စည်းအသေးစိတ် မရှိပါ";

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            CartItem item = items.get(i);
            String name = item.getProduct() != null ? item.getProduct().getName() : "ပစ္စည်း";
            sb.append(name).append(" x ").append(item.getQuantity());
            if (i < items.size() - 1) {
                sb.append("၊ ");
            }
        }
        return sb.toString();
    }
}
