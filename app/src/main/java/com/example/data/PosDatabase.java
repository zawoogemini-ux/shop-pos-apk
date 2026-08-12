package com.example.data;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.TypeConverters;

@Database(entities = {Product.class, Customer.class, SaleTransaction.class, Expense.class}, version = 3, exportSchema = false)
@TypeConverters(Converters.class)
public abstract class PosDatabase extends RoomDatabase {
    public abstract PosDao posDao();

    private static volatile PosDatabase INSTANCE;

    public static PosDatabase getDatabase(final Context context) {
        if (INSTANCE == null) {
            synchronized (PosDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                            PosDatabase.class, "mk_pos_db")
                            .fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}
