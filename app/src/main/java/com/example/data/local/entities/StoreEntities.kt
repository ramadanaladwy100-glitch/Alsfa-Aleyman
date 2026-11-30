package com.example.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val unit: String = "قطعة", // كيلو، كرتونة، علبة، قطعة، زجاجة، كيس، دستة، شيكارة
    val buyPrice: Double,
    val sellPrice: Double,
    val stockQuantity: Double,
    val minStockAlert: Double = 5.0,
    val supplierName: String = "",
    val barcode: String = "",
    val category: String = "عام", // مواد غذائية، مشروبات، سناكس، منظفات
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val phone: String = "",
    val address: String = "",
    val totalPurchases: Double = 0.0,
    val totalPaid: Double = 0.0,
    val totalDebt: Double = 0.0,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "suppliers")
data class SupplierEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val phone: String = "",
    val company: String = "",
    val totalPurchases: Double = 0.0,
    val totalPaid: Double = 0.0,
    val totalDebt: Double = 0.0,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "invoices")
data class InvoiceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val invoiceNumber: String, // e.g. #000001
    val customerId: Long? = null,
    val customerName: String,
    val customerPhone: String = "",
    val date: Long = System.currentTimeMillis(),
    val totalAmount: Double,
    val paidAmount: Double,
    val remainingAmount: Double,
    val totalCost: Double,
    val totalProfit: Double,
    val paymentType: String, // "CASH" (مدفوع بالكامل), "DEBT" (آجل), "PARTIAL" (مدفوع جزئيًا)
    val status: String = "COMPLETED", // "COMPLETED", "RETURNED"
    val notes: String = "",
    val isReturned: Boolean = false
)

@Entity(tableName = "invoice_items")
data class InvoiceItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val invoiceId: Long,
    val productId: Long,
    val productName: String,
    val unit: String,
    val buyPrice: Double,
    val sellPrice: Double,
    val quantity: Double,
    val totalSell: Double,
    val totalCost: Double,
    val profit: Double
)

@Entity(tableName = "purchases")
data class PurchaseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val invoiceNumber: String = "",
    val supplierId: Long? = null,
    val supplierName: String = "",
    val productId: Long = 0,
    val productName: String = "",
    val unit: String = "قطعة",
    val quantity: Double = 0.0,
    val buyPrice: Double = 0.0,
    val totalAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val remainingAmount: Double = 0.0,
    val date: Long = System.currentTimeMillis(),
    val notes: String = ""
)

@Entity(tableName = "customer_payments")
data class CustomerPaymentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val customerId: Long = 0,
    val customerName: String = "",
    val amount: Double = 0.0,
    val date: Long = System.currentTimeMillis(),
    val notes: String = ""
)

@Entity(tableName = "supplier_payments")
data class SupplierPaymentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val supplierId: Long = 0,
    val supplierName: String = "",
    val amount: Double = 0.0,
    val date: Long = System.currentTimeMillis(),
    val notes: String = ""
)

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String = "",
    val category: String = "أخرى", // نقل، كهرباء، أكياس، صيانة، إيجار، مواصلات، أخرى
    val amount: Double = 0.0,
    val date: Long = System.currentTimeMillis(),
    val notes: String = ""
)

@Entity(tableName = "product_returns")
data class ProductReturnEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val returnType: String = "CUSTOMER", // "CUSTOMER" or "SUPPLIER"
    val referenceInvoiceId: Long? = null,
    val partyName: String = "", // اسم العميل أو المورد
    val productId: Long = 0,
    val productName: String = "",
    val unit: String = "قطعة",
    val quantity: Double = 0.0,
    val unitPrice: Double = 0.0,
    val totalAmount: Double = 0.0,
    val date: Long = System.currentTimeMillis(),
    val reason: String = ""
)

@Entity(tableName = "store_settings")
data class StoreSettingsEntity(
    @PrimaryKey
    val id: Int = 1,
    val storeName: String = "الصفا والإيمان",
    val ownerName: String = "فرج عباس قويدح",
    val phone: String = "01000000000",
    val address: String = "محل جملة مواد غذائية ومشروبات وسناكس",
    val currency: String = "ج.م",
    val invoiceFooter: String = "شكرًا لتعاملكم معنا - نسعد بخدمتكم دائمًا",
    val pinCode: String = "",
    val isPinEnabled: Boolean = false,
    val isDarkTheme: Boolean = false
)
