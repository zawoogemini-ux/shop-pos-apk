package com.example.data;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "products")
public class Product {
    @PrimaryKey(autoGenerate = true)
    private long id;
    private String name;
    private String category;
    private double costPrice;
    private double sellingPrice;
    private int stockQuantity;
    private String location;
    private String barcode;
    private int minStockLevel;
    private String imagePath;

    public Product(String name, String category, double costPrice, double sellingPrice, int stockQuantity, String location, String barcode, int minStockLevel, String imagePath) {
        this.name = name;
        this.category = category;
        this.costPrice = costPrice;
        this.sellingPrice = sellingPrice;
        this.stockQuantity = stockQuantity;
        this.location = location;
        this.barcode = barcode;
        this.minStockLevel = minStockLevel;
        this.imagePath = imagePath;
    }

    @Ignore
    public Product(String name, String category, double costPrice, double sellingPrice, int stockQuantity, String location, String barcode, int minStockLevel) {
        this(name, category, costPrice, sellingPrice, stockQuantity, location, barcode, minStockLevel, null);
    }

    @Ignore
    public Product(String name, String category, double costPrice, double sellingPrice, int stockQuantity, String location) {
        this(name, category, costPrice, sellingPrice, stockQuantity, location, "", 5, null);
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public double getCostPrice() { return costPrice; }
    public void setCostPrice(double costPrice) { this.costPrice = costPrice; }

    public double getSellingPrice() { return sellingPrice; }
    public void setSellingPrice(double sellingPrice) { this.sellingPrice = sellingPrice; }

    public int getStockQuantity() { return stockQuantity; }
    public void setStockQuantity(int stockQuantity) { this.stockQuantity = stockQuantity; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getBarcode() { return barcode; }
    public void setBarcode(String barcode) { this.barcode = barcode; }

    public int getMinStockLevel() { return minStockLevel; }
    public void setMinStockLevel(int minStockLevel) { this.minStockLevel = minStockLevel; }

    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }
}

