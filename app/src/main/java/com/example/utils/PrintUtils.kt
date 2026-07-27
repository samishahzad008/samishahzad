package com.example.utils

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.data.BillWithItems

object PrintUtils {

    fun printBill(
        context: Context,
        billWithItems: BillWithItems,
        currencySymbol: String,
        storeName: String,
        storePhone: String,
        storeAddress: String
    ) {
        val htmlContent = generateInvoiceHtml(
            billWithItems = billWithItems,
            currencySymbol = currencySymbol,
            storeName = storeName,
            storePhone = storePhone,
            storeAddress = storeAddress
        )

        val webView = WebView(context)
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                createWebPrintJob(context, view, billWithItems.bill.billNumber)
            }
        }

        webView.loadDataWithBaseURL(null, htmlContent, "text/html", "UTF-8", null)
    }

    private fun createWebPrintJob(context: Context, webView: WebView?, billNumber: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val printAdapter = webView?.createPrintDocumentAdapter("Invoice_$billNumber") ?: return
        val jobName = "Invoice_$billNumber"

        val builder = PrintAttributes.Builder()
        builder.setMediaSize(PrintAttributes.MediaSize.ISO_A4)

        printManager.print(jobName, printAdapter, builder.build())
    }

    private fun generateInvoiceHtml(
        billWithItems: BillWithItems,
        currencySymbol: String,
        storeName: String,
        storePhone: String,
        storeAddress: String
    ): String {
        val b = billWithItems.bill
        val dateFormatted = DateUtils.formatDate(b.dateTimestamp)

        val itemsHtml = StringBuilder()
        billWithItems.items.forEachIndexed { index, item ->
            itemsHtml.append("""
                <tr>
                    <td style="padding: 8px; border-bottom: 1px solid #e2e8f0;">${index + 1}</td>
                    <td style="padding: 8px; border-bottom: 1px solid #e2e8f0;"><strong>${item.productName}</strong></td>
                    <td style="padding: 8px; border-bottom: 1px solid #e2e8f0; text-align: center;">${item.quantity}</td>
                    <td style="padding: 8px; border-bottom: 1px solid #e2e8f0; text-align: right;">$currencySymbol${item.unitPrice}</td>
                    <td style="padding: 8px; border-bottom: 1px solid #e2e8f0; text-align: right;">$currencySymbol${item.totalPrice}</td>
                </tr>
            """.trimIndent())
        }

        return """
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="utf-8">
                <title>Invoice #${b.billNumber}</title>
                <style>
                    body { font-family: 'Helvetica', 'Arial', sans-serif; padding: 20px; color: #1e293b; max-width: 800px; margin: 0 auto; }
                    .header { text-align: center; margin-bottom: 20px; border-bottom: 2px solid #2563eb; padding-bottom: 15px; }
                    .store-title { font-size: 24px; font-weight: bold; color: #1e3a8a; margin: 0; }
                    .store-sub { font-size: 13px; color: #64748b; margin-top: 4px; }
                    .bill-info { display: flex; justify-content: space-between; margin-bottom: 20px; font-size: 14px; background: #f8fafc; padding: 12px; border-radius: 8px; border: 1px solid #e2e8f0; }
                    .table-container { width: 100%; border-collapse: collapse; margin-bottom: 20px; }
                    th { background-color: #f1f5f9; padding: 10px 8px; text-align: left; font-size: 13px; border-bottom: 2px solid #cbd5e1; color: #334155; }
                    .totals { width: 100%; margin-top: 15px; text-align: right; font-size: 14px; }
                    .totals-row { margin-bottom: 5px; }
                    .grand-total { font-size: 20px; font-weight: bold; color: #059669; border-top: 2px solid #059669; padding-top: 8px; margin-top: 8px; }
                    .paid-badge { text-align: center; font-weight: bold; color: #059669; border: 2px dashed #059669; padding: 10px; margin-top: 25px; border-radius: 8px; font-size: 16px; letter-spacing: 1px; background-color: #ecfdf5; }
                    .footer { text-align: center; margin-top: 30px; font-size: 12px; color: #94a3b8; }
                </style>
            </head>
            <body>
                <div class="header">
                    <div class="store-title">${storeName.ifBlank { "POS Store" }}</div>
                    <div class="store-sub">${storeAddress} • Ph: ${storePhone}</div>
                </div>

                <div class="bill-info">
                    <div>
                        <strong>Invoice No:</strong> #${b.billNumber}<br>
                        <strong>Customer:</strong> ${b.customerName.ifBlank { "Walk-in Customer" }}<br>
                        ${if (b.customerPhone.isNotBlank()) "<strong>Phone:</strong> ${b.customerPhone}<br>" else ""}
                    </div>
                    <div style="text-align: right;">
                        <strong>Date:</strong> $dateFormatted<br>
                        <strong>Payment Mode:</strong> ${b.paymentMode}
                    </div>
                </div>

                <table class="table-container">
                    <thead>
                        <tr>
                            <th style="width: 5%;">#</th>
                            <th style="width: 45%;">Item Description</th>
                            <th style="width: 15%; text-align: center;">Qty</th>
                            <th style="width: 17%; text-align: right;">Rate</th>
                            <th style="width: 18%; text-align: right;">Total</th>
                        </tr>
                    </thead>
                    <tbody>
                        $itemsHtml
                    </tbody>
                </table>

                <div class="totals">
                    <div class="totals-row">Subtotal: <strong>$currencySymbol ${String.format("%.2f", b.subtotal)}</strong></div>
                    ${if (b.taxAmount > 0) "<div class=\"totals-row\">Tax (${b.taxPercentage}%): $currencySymbol ${String.format("%.2f", b.taxAmount)}</div>" else ""}
                    ${if (b.discountAmount > 0) "<div class=\"totals-row\" style=\"color: #059669;\">Discount: -$currencySymbol ${String.format("%.2f", b.discountAmount)}</div>" else ""}
                    <div class="grand-total">Grand Total: $currencySymbol ${String.format("%.2f", b.grandTotal)}</div>
                </div>

                <div class="paid-badge">✓ PAID IN FULL - THANK YOU FOR YOUR BUSINESS!</div>

                <div class="footer">
                    Generated via Invoice & POS Management
                </div>
            </body>
            </html>
        """.trimIndent()
    }
}
