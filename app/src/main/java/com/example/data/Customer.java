package com.example.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "customers")
public class Customer {
    @PrimaryKey(autoGenerate = true)
    private long id;
    private String name;
    private String phone;
    private double currentDebt;
    private String note;

    public Customer(String name, String phone, double currentDebt, String note) {
        this.name = name;
        this.phone = phone;
        this.currentDebt = currentDebt;
        this.note = note;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public double getCurrentDebt() { return currentDebt; }
    public void setCurrentDebt(double currentDebt) { this.currentDebt = currentDebt; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
}
