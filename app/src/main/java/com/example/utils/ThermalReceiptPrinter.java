package com.example.utils;

import android.content.Context;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintManager;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import com.example.data.SaleTransaction;
import com.example.viewmodel.CartItem;
import com.example.viewmodel.PosViewModel;

import java.util.List;

public class ThermalReceiptPrinter {

    public static void printReceipt(Context context, String storeName, String storePhone, String storeAddress, SaleTransaction transaction, List<CartItem> items) {
        if (context == null || transaction == null) return;

        PrintManager printManager = (PrintManager) context.getSystemService(Context.PRINT_SERVICE);
        if (printManager == null) {
            Toast.makeText(context, "ပရင်တာ စနစ် (PrintManager) မရရှိပါ", Toast.LENGTH_SHORT).show();
            return;
        }

        WebView webView = new WebView(context);
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                PrintDocumentAdapter printAdapter = webView.createPrintDocumentAdapter("Receipt_" + transaction.getId());
                String jobName = "POS_Receipt_" + transaction.getId();

                PrintAttributes printAttributes = new PrintAttributes.Builder()
                        .setMediaSize(PrintAttributes.MediaSize.UNKNOWN_PORTRAIT)
                        .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                        .build();

                try {
                    printManager.print(jobName, printAdapter, printAttributes);
                } catch (Exception e) {
                    Toast.makeText(context, "ပရင့်ထုတ်ရာတွင် အမှားဖြစ်ပွားပါသည်: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        });

        String htmlContent = buildHtmlReceipt(storeName, storePhone, storeAddress, transaction, items);
        webView.loadDataWithBaseURL(null, htmlContent, "text/html", "utf-8", null);
    }

    private static String buildHtmlReceipt(String storeName, String storePhone, String storeAddress, SaleTransaction transaction, List<CartItem> items) {
        if (storeName == null || storeName.trim().isEmpty()) storeName = "MK POS";

        StringBuilder sb = new StringBuilder();
        sb.append("<!DOCTYPE html><html><head><meta charset='utf-8'>")
          .append("<style>")
          .append("body { font-family: monospace, sans-serif; width: 100%; margin: 0; padding: 10px; font-size: 13px; color: #000; }")
          .append(".center { text-align: center; }")
          .append(".bold { font-weight: bold; }")
          .append(".title { font-size: 18px; font-weight: bold; margin-bottom: 2px; }")
          .append(".divider { border-top: 1px dashed #000; margin: 8px 0; }")
          .append("table { width: 100%; border-collapse: collapse; margin: 6px 0; }")
          .append("th, td { text-align: left; padding: 3px 0; font-size: 12px; }")
          .append(".right { text-align: right; }")
          .append("</style></head><body>");

        // Header
        sb.append("<div class='center title'>").append(escapeHtml(storeName)).append("</div>");
        if (storeAddress != null && !storeAddress.trim().isEmpty()) {
            sb.append("<div class='center'>").append(escapeHtml(storeAddress)).append("</div>");
        }
        if (storePhone != null && !storePhone.trim().isEmpty()) {
            sb.append("<div class='center'>Ph: ").append(escapeHtml(storePhone)).append("</div>");
        }

        sb.append("<div class='divider'></div>");

        // Transaction Info
        sb.append("<div><b>ပြေစာ #:</b> ").append(transaction.getId()).append("</div>");
        sb.append("<div><b>နေ့ရက်:</b> ").append(PosViewModel.formatDate(transaction.getTimestamp())).append(" ").append(PosViewModel.formatTime(transaction.getTimestamp())).append("</div>");
        sb.append("<div><b>ဝယ်ယူသူ:</b> ").append(escapeHtml(transaction.getCustomerName())).append("</div>");
        sb.append("<div><b>အမျိုးအစား:</b> ").append(transaction.isCredit() ? "အကြွေး (Credit)" : "လက်ငင်း (Cash)").append("</div>");

        sb.append("<div class='divider'></div>");

        // Items Table
        sb.append("<table>");
        sb.append("<tr><th>ပစ္စည်း</th><th class='center'>ခုရေ</th><th class='right'>သင့်ငွေ</th></tr>");
        if (items != null) {
            for (CartItem item : items) {
                String name = item.getProduct() != null ? item.getProduct().getName() : "ပစ္စည်း";
                sb.append("<tr>")
                  .append("<td>").append(escapeHtml(name)).append("</td>")
                  .append("<td class='center'>x").append(item.getQuantity()).append("</td>")
                  .append("<td class='right'>").append(PosViewModel.formatMoney(item.getTotalSellingPrice())).append("</td>")
                  .append("</tr>");
            }
        }
        sb.append("</table>");

        sb.append("<div class='divider'></div>");

        // Payment Summary
        sb.append("<table>");
        sb.append("<tr class='bold'><td>စုစုပေါင်း:</td><td class='right'>").append(PosViewModel.formatMoney(transaction.getTotalAmount())).append("</td></tr>");
        if (transaction.getReceivedCash() > 0) {
            sb.append("<tr><td>ပေးချေငွေ:</td><td class='right'>").append(PosViewModel.formatMoney(transaction.getReceivedCash())).append("</td></tr>");
            double change = transaction.getReceivedCash() - transaction.getTotalAmount();
            if (change > 0) {
                sb.append("<tr><td>ပြန်အမ်းငွေ:</td><td class='right'>").append(PosViewModel.formatMoney(change)).append("</td></tr>");
            }
        }
        sb.append("</table>");

        sb.append("<div class='divider'></div>");
        sb.append("<div class='center bold' style='margin-top: 10px;'>ဝယ်ယူအားပေးမှုကို ကျေးဇူးတင်ပါသည်!</div>");
        sb.append("</body></html>");

        return sb.toString();
    }

    private static String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
