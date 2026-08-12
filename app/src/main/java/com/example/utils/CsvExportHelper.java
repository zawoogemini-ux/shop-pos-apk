package com.example.utils;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import com.example.data.Product;
import com.example.data.SaleTransaction;
import com.example.viewmodel.PosViewModel;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class CsvExportHelper {

    private static String escapeCsvField(String field) {
        if (field == null) return "";
        String escaped = field.replaceAll("\"", "\"\"");
        if (field.contains(",") || field.contains("\n") || field.contains("\r") || field.contains("\"")) {
            return "\"" + escaped + "\"";
        }
        return field;
    }

    /**
     * Generates a CSV string representing current inventory products in Room DB.
     */
    public static String generateInventoryCsv(List<Product> products) {
        StringBuilder sb = new StringBuilder();
        // CSV Header
        sb.append("ID,Product Name,Category,Cost Price,Selling Price,Stock Quantity,Min Stock Level,Barcode,Location,Image Path\n");

        if (products != null) {
            for (Product p : products) {
                sb.append(p.getId()).append(",")
                  .append(escapeCsvField(p.getName())).append(",")
                  .append(escapeCsvField(p.getCategory())).append(",")
                  .append(p.getCostPrice()).append(",")
                  .append(p.getSellingPrice()).append(",")
                  .append(p.getStockQuantity()).append(",")
                  .append(p.getMinStockLevel()).append(",")
                  .append(escapeCsvField(p.getBarcode())).append(",")
                  .append(escapeCsvField(p.getLocation())).append(",")
                  .append(escapeCsvField(p.getImagePath())).append("\n");
            }
        }
        return sb.toString();
    }

    /**
     * Generates a CSV string representing all transaction records in Room DB.
     */
    public static String generateTransactionsCsv(List<SaleTransaction> sales) {
        StringBuilder sb = new StringBuilder();
        // CSV Header
        sb.append("Transaction ID,Date,Time,Customer Name,Payment Type,Total Amount,Gross Profit,Cash Received,Items Purchased\n");

        if (sales != null) {
            for (SaleTransaction s : sales) {
                String dateStr = PosViewModel.formatDate(s.getTimestamp());
                String timeStr = PosViewModel.formatTime(s.getTimestamp());
                String custName = s.getCustomerName() != null ? s.getCustomerName() : "လက်လီ";
                String typeStr = s.isCredit() ? "Credit" : "Cash";
                String itemsSummary = PosViewModel.formatItemsSummaryFromTransaction(s);

                sb.append(s.getId()).append(",")
                  .append(escapeCsvField(dateStr)).append(",")
                  .append(escapeCsvField(timeStr)).append(",")
                  .append(escapeCsvField(custName)).append(",")
                  .append(escapeCsvField(typeStr)).append(",")
                  .append(s.getTotalAmount()).append(",")
                  .append(s.getGrossProfit()).append(",")
                  .append(s.getReceivedCash()).append(",")
                  .append(escapeCsvField(itemsSummary)).append("\n");
            }
        }
        return sb.toString();
    }

    /**
     * Writes CSV files to app storage and opens native system share sheet.
     */
    public static void exportAndShareCsv(Context context, List<Product> products, List<SaleTransaction> sales) {
        try {
            File exportDir = new File(context.getCacheDir(), "exports");
            if (!exportDir.exists()) {
                exportDir.mkdirs();
            }

            File inventoryFile = new File(exportDir, "MK_POS_Inventory.csv");
            FileWriter writer1 = new FileWriter(inventoryFile);
            writer1.write(generateInventoryCsv(products));
            writer1.flush();
            writer1.close();

            File transactionsFile = new File(exportDir, "MK_POS_Transactions.csv");
            FileWriter writer2 = new FileWriter(transactionsFile);
            writer2.write(generateTransactionsCsv(sales));
            writer2.flush();
            writer2.close();

            String authority = context.getPackageName() + ".fileprovider";
            Uri invUri = FileProvider.getUriForFile(context, authority, inventoryFile);
            Uri txUri = FileProvider.getUriForFile(context, authority, transactionsFile);

            ArrayList<Uri> uriList = new ArrayList<>();
            uriList.add(invUri);
            uriList.add(txUri);

            Intent shareIntent = new Intent(Intent.ACTION_SEND_MULTIPLE);
            shareIntent.setType("text/csv");
            shareIntent.putParcelableArrayListExtra(Intent.EXTRA_STREAM, uriList);
            shareIntent.putExtra(Intent.EXTRA_SUBJECT, "MK POS Data Backup (CSV)");
            shareIntent.putExtra(Intent.EXTRA_TEXT, "MK POS မွ ထုတ်ယူထားသော ပစ္စည်းစာရင်းနှင့် အရောင်းမှတ်တမ်း CSV ဖိုင်များ");
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            context.startActivity(Intent.createChooser(shareIntent, "CSV ဖိုင် ထုတ်ယူ / မျှဝေမည်"));
            Toast.makeText(context, "CSV ဖိုင်များ အောင်မြင်စွာ ထုတ်ယူပြီးပါပြီ", Toast.LENGTH_SHORT).show();

        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(context, "CSV ဖိုင် ထုတ်ယူရာတွင် အမှားတစ်ခု ဖြစ်ပေါ်ခဲ့သည်: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
