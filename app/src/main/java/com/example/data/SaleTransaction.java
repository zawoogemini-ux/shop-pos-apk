package com.example.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "sales")
public class SaleTransaction {
    @PrimaryKey(autoGenerate = true)
    private long id;
    private long timestamp;
    private double totalAmount;
    private double grossProfit;
    private Long customerId;
    private String customerName;
    private double receivedCash;
    private boolean isCredit;
    private String itemsJson;

    public SaleTransaction(long timestamp, double totalAmount, double grossProfit, Long customerId, String customerName, double receivedCash, boolean isCredit, String itemsJson) {
        this.timestamp = timestamp;
        this.totalAmount = totalAmount;
        this.grossProfit = grossProfit;
        this.customerId = customerId;
        this.customerName = customerName;
        this.receivedCash = receivedCash;
        this.isCredit = isCredit;
        this.itemsJson = itemsJson;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public double getTotalAmount() { return totalAmount; }
    public void setTotalAmount(double totalAmount) { this.totalAmount = totalAmount; }

    public double getGrossProfit() { return grossProfit; }
    public void setGrossProfit(double grossProfit) { this.grossProfit = grossProfit; }

    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public double getReceivedCash() { return receivedCash; }
    public void setReceivedCash(double receivedCash) { this.receivedCash = receivedCash; }

    public boolean isCredit() { return isCredit; }
    public void setCredit(boolean credit) { isCredit = credit; }

    public String getItemsJson() { return itemsJson; }
    public void setItemsJson(String itemsJson) { this.itemsJson = itemsJson; }
}
