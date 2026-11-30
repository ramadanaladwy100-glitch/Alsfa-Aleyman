package com.example.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.local.dao.StoreDao
import com.example.data.local.entities.*
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Locale

object BackupUtils {

    suspend fun exportBackupJson(context: Context, dao: StoreDao): File? {
        return try {
            val root = JSONObject()
            root.put("version", 1)
            root.put("exportTime", System.currentTimeMillis())
            root.put("storeName", "الصفا والإيمان")

            // Products
            val products = dao.getAllProducts().first()
            val prodArray = JSONArray()
            products.forEach { p ->
                val obj = JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("unit", p.unit)
                    put("buyPrice", p.buyPrice)
                    put("sellPrice", p.sellPrice)
                    put("stockQuantity", p.stockQuantity)
                    put("minStockAlert", p.minStockAlert)
                    put("supplierName", p.supplierName)
                    put("barcode", p.barcode)
                    put("category", p.category)
                    put("notes", p.notes)
                }
                prodArray.put(obj)
            }
            root.put("products", prodArray)

            // Customers
            val customers = dao.getAllCustomers().first()
            val custArray = JSONArray()
            customers.forEach { c ->
                val obj = JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("phone", c.phone)
                    put("address", c.address)
                    put("totalPurchases", c.totalPurchases)
                    put("totalPaid", c.totalPaid)
                    put("totalDebt", c.totalDebt)
                    put("notes", c.notes)
                }
                custArray.put(obj)
            }
            root.put("customers", custArray)

            // Suppliers
            val suppliers = dao.getAllSuppliers().first()
            val suppArray = JSONArray()
            suppliers.forEach { s ->
                val obj = JSONObject().apply {
                    put("id", s.id)
                    put("name", s.name)
                    put("phone", s.phone)
                    put("company", s.company)
                    put("totalPurchases", s.totalPurchases)
                    put("totalPaid", s.totalPaid)
                    put("totalDebt", s.totalDebt)
                    put("notes", s.notes)
                }
                suppArray.put(obj)
            }
            root.put("suppliers", suppArray)

            // Invoices
            val invoices = dao.getAllInvoices().first()
            val invArray = JSONArray()
            invoices.forEach { inv ->
                val obj = JSONObject().apply {
                    put("id", inv.id)
                    put("invoiceNumber", inv.invoiceNumber)
                    put("customerId", inv.customerId ?: JSONObject.NULL)
                    put("customerName", inv.customerName)
                    put("customerPhone", inv.customerPhone)
                    put("date", inv.date)
                    put("totalAmount", inv.totalAmount)
                    put("paidAmount", inv.paidAmount)
                    put("remainingAmount", inv.remainingAmount)
                    put("totalCost", inv.totalCost)
                    put("totalProfit", inv.totalProfit)
                    put("paymentType", inv.paymentType)
                    put("notes", inv.notes)
                }
                invArray.put(obj)
            }
            root.put("invoices", invArray)

            // Invoice Items
            val invoiceItems = dao.getAllInvoiceItems().first()
            val itemsArray = JSONArray()
            invoiceItems.forEach { item ->
                val obj = JSONObject().apply {
                    put("id", item.id)
                    put("invoiceId", item.invoiceId)
                    put("productId", item.productId)
                    put("productName", item.productName)
                    put("unit", item.unit)
                    put("buyPrice", item.buyPrice)
                    put("sellPrice", item.sellPrice)
                    put("quantity", item.quantity)
                    put("totalSell", item.totalSell)
                    put("totalCost", item.totalCost)
                    put("profit", item.profit)
                }
                itemsArray.put(obj)
            }
            root.put("invoiceItems", itemsArray)

            // Purchases
            val purchases = dao.getAllPurchases().first()
            val purchArray = JSONArray()
            purchases.forEach { pr ->
                val obj = JSONObject().apply {
                    put("id", pr.id)
                    put("supplierName", pr.supplierName)
                    put("productName", pr.productName)
                    put("quantity", pr.quantity)
                    put("buyPrice", pr.buyPrice)
                    put("totalAmount", pr.totalAmount)
                    put("paidAmount", pr.paidAmount)
                    put("remainingAmount", pr.remainingAmount)
                    put("date", pr.date)
                }
                purchArray.put(obj)
            }
            root.put("purchases", purchArray)

            // Expenses
            val expenses = dao.getAllExpenses().first()
            val expArray = JSONArray()
            expenses.forEach { exp ->
                val obj = JSONObject().apply {
                    put("id", exp.id)
                    put("title", exp.title)
                    put("category", exp.category)
                    put("amount", exp.amount)
                    put("date", exp.date)
                    put("notes", exp.notes)
                }
                expArray.put(obj)
            }
            root.put("expenses", expArray)

            // Save JSON file
            val backupDir = File(context.cacheDir, "backups").apply { mkdirs() }
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US).format(java.util.Date())
            val file = File(backupDir, "alsafa_backup_$timestamp.json")
            val fos = FileOutputStream(file)
            fos.write(root.toString(2).toByteArray(Charsets.UTF_8))
            fos.flush()
            fos.close()

            // Share intent
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "نسخة احتياطية - الصفا والإيمان")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "مشاركة / حفظ ملف النسخة الاحتياطية")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)

            file
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "فشل إنشاء النسخة الاحتياطية: ${e.message}", Toast.LENGTH_SHORT).show()
            null
        }
    }

    suspend fun importBackupJson(context: Context, jsonString: String, dao: StoreDao): Boolean {
        return try {
            val root = JSONObject(jsonString)

            if (root.has("products")) {
                val prodArray = root.getJSONArray("products")
                for (i in 0 until prodArray.length()) {
                    val o = prodArray.getJSONObject(i)
                    val p = ProductEntity(
                        id = o.optLong("id", 0),
                        name = o.getString("name"),
                        unit = o.optString("unit", "قطعة"),
                        buyPrice = o.optDouble("buyPrice", 0.0),
                        sellPrice = o.optDouble("sellPrice", 0.0),
                        stockQuantity = o.optDouble("stockQuantity", 0.0),
                        minStockAlert = o.optDouble("minStockAlert", 5.0),
                        supplierName = o.optString("supplierName", ""),
                        barcode = o.optString("barcode", ""),
                        category = o.optString("category", "عام"),
                        notes = o.optString("notes", "")
                    )
                    dao.insertProduct(p)
                }
            }

            if (root.has("customers")) {
                val custArray = root.getJSONArray("customers")
                for (i in 0 until custArray.length()) {
                    val o = custArray.getJSONObject(i)
                    val c = CustomerEntity(
                        id = o.optLong("id", 0),
                        name = o.getString("name"),
                        phone = o.optString("phone", ""),
                        address = o.optString("address", ""),
                        totalPurchases = o.optDouble("totalPurchases", 0.0),
                        totalPaid = o.optDouble("totalPaid", 0.0),
                        totalDebt = o.optDouble("totalDebt", 0.0),
                        notes = o.optString("notes", "")
                    )
                    dao.insertCustomer(c)
                }
            }

            if (root.has("suppliers")) {
                val suppArray = root.getJSONArray("suppliers")
                for (i in 0 until suppArray.length()) {
                    val o = suppArray.getJSONObject(i)
                    val s = SupplierEntity(
                        id = o.optLong("id", 0),
                        name = o.getString("name"),
                        phone = o.optString("phone", ""),
                        company = o.optString("company", ""),
                        totalPurchases = o.optDouble("totalPurchases", 0.0),
                        totalPaid = o.optDouble("totalPaid", 0.0),
                        totalDebt = o.optDouble("totalDebt", 0.0),
                        notes = o.optString("notes", "")
                    )
                    dao.insertSupplier(s)
                }
            }

            if (root.has("invoices")) {
                val invArray = root.getJSONArray("invoices")
                for (i in 0 until invArray.length()) {
                    val o = invArray.getJSONObject(i)
                    val inv = InvoiceEntity(
                        id = o.optLong("id", 0),
                        invoiceNumber = o.getString("invoiceNumber"),
                        customerId = if (o.isNull("customerId")) null else o.optLong("customerId"),
                        customerName = o.getString("customerName"),
                        customerPhone = o.optString("customerPhone", ""),
                        date = o.optLong("date", System.currentTimeMillis()),
                        totalAmount = o.optDouble("totalAmount", 0.0),
                        paidAmount = o.optDouble("paidAmount", 0.0),
                        remainingAmount = o.optDouble("remainingAmount", 0.0),
                        totalCost = o.optDouble("totalCost", 0.0),
                        totalProfit = o.optDouble("totalProfit", 0.0),
                        paymentType = o.optString("paymentType", "CASH"),
                        notes = o.optString("notes", "")
                    )
                    dao.insertInvoice(inv)
                }
            }

            if (root.has("expenses")) {
                val expArray = root.getJSONArray("expenses")
                for (i in 0 until expArray.length()) {
                    val o = expArray.getJSONObject(i)
                    val exp = ExpenseEntity(
                        id = o.optLong("id", 0),
                        title = o.getString("title"),
                        category = o.optString("category", "أخرى"),
                        amount = o.optDouble("amount", 0.0),
                        date = o.optLong("date", System.currentTimeMillis()),
                        notes = o.optString("notes", "")
                    )
                    dao.insertExpense(exp)
                }
            }

            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
