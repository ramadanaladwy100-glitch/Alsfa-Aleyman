package com.example.data.repository

import com.example.data.local.dao.StoreDao
import com.example.data.local.entities.*
import kotlinx.coroutines.flow.Flow

class StoreRepository(val dao: StoreDao) {

    // --- Products ---
    val allProducts: Flow<List<ProductEntity>> = dao.getAllProducts()
    val lowStockProducts: Flow<List<ProductEntity>> = dao.getLowStockProducts()

    suspend fun getProductById(id: Long) = dao.getProductById(id)
    suspend fun getProductByBarcode(barcode: String) = dao.getProductByBarcode(barcode)
    fun searchProducts(query: String) = dao.searchProducts(query)
    suspend fun insertProduct(product: ProductEntity) = dao.insertProduct(product)
    suspend fun updateProduct(product: ProductEntity) = dao.updateProduct(product)
    suspend fun deleteProduct(product: ProductEntity) = dao.deleteProduct(product)
    suspend fun adjustProductStock(productId: Long, diff: Double) = dao.adjustProductStock(productId, diff)

    // --- Customers ---
    val allCustomers: Flow<List<CustomerEntity>> = dao.getAllCustomers()
    val debtorCustomers: Flow<List<CustomerEntity>> = dao.getDebtorCustomers()

    suspend fun getCustomerById(id: Long) = dao.getCustomerById(id)
    fun searchCustomers(query: String) = dao.searchCustomers(query)
    suspend fun insertCustomer(customer: CustomerEntity) = dao.insertCustomer(customer)
    suspend fun updateCustomer(customer: CustomerEntity) = dao.updateCustomer(customer)
    suspend fun deleteCustomer(customer: CustomerEntity) = dao.deleteCustomer(customer)

    suspend fun recordCustomerPayment(customerId: Long, customerName: String, amount: Double, notes: String): Long {
        dao.recordCustomerPayment(customerId, amount)
        return dao.insertCustomerPayment(
            CustomerPaymentEntity(
                customerId = customerId,
                customerName = customerName,
                amount = amount,
                date = System.currentTimeMillis(),
                notes = notes
            )
        )
    }

    // --- Suppliers ---
    val allSuppliers: Flow<List<SupplierEntity>> = dao.getAllSuppliers()
    val debtorSuppliers: Flow<List<SupplierEntity>> = dao.getDebtorSuppliers()

    suspend fun getSupplierById(id: Long) = dao.getSupplierById(id)
    fun searchSuppliers(query: String) = dao.searchSuppliers(query)
    suspend fun insertSupplier(supplier: SupplierEntity) = dao.insertSupplier(supplier)
    suspend fun updateSupplier(supplier: SupplierEntity) = dao.updateSupplier(supplier)
    suspend fun deleteSupplier(supplier: SupplierEntity) = dao.deleteSupplier(supplier)

    suspend fun recordSupplierPayment(supplierId: Long, supplierName: String, amount: Double, notes: String): Long {
        dao.recordSupplierPayment(supplierId, amount)
        return dao.insertSupplierPayment(
            SupplierPaymentEntity(
                supplierId = supplierId,
                supplierName = supplierName,
                amount = amount,
                date = System.currentTimeMillis(),
                notes = notes
            )
        )
    }

    // --- Invoices ---
    val allInvoices: Flow<List<InvoiceEntity>> = dao.getAllInvoices()
    val allInvoiceItems: Flow<List<InvoiceItemEntity>> = dao.getAllInvoiceItems()

    suspend fun getInvoiceById(id: Long) = dao.getInvoiceById(id)
    fun getInvoicesForCustomer(customerId: Long) = dao.getInvoicesForCustomer(customerId)
    suspend fun getLatestInvoiceForCustomer(customerId: Long) = dao.getLatestInvoiceForCustomer(customerId)
    suspend fun getLatestInvoiceForCustomerName(customerName: String) = dao.getLatestInvoiceForCustomerName(customerName)
    fun searchInvoices(query: String) = dao.searchInvoices(query)
    fun getInvoicesBetween(start: Long, end: Long) = dao.getInvoicesBetween(start, end)
    fun getItemsForInvoice(invoiceId: Long) = dao.getItemsForInvoice(invoiceId)
    suspend fun getItemsForInvoiceSync(invoiceId: Long) = dao.getItemsForInvoiceSync(invoiceId)

    suspend fun generateNextInvoiceNumber(): String {
        val count = dao.getInvoicesCount()
        return String.format("#%06d", count + 1)
    }

    suspend fun createInvoiceWithItems(
        invoice: InvoiceEntity,
        items: List<InvoiceItemEntity>
    ): Long {
        val invoiceId = dao.insertInvoice(invoice)
        val itemsWithId = items.map { it.copy(invoiceId = invoiceId) }
        dao.insertInvoiceItems(itemsWithId)

        // Deduct inventory for each product
        for (item in items) {
            dao.adjustProductStock(item.productId, -item.quantity)
        }

        // Update customer balance if customer exists
        invoice.customerId?.let { custId ->
            val remaining = invoice.remainingAmount
            dao.updateCustomerBalances(
                customerId = custId,
                debtDiff = remaining,
                purchasesDiff = invoice.totalAmount,
                paidDiff = invoice.paidAmount
            )
        }

        return invoiceId
    }

    suspend fun deleteInvoice(invoice: InvoiceEntity) {
        val items = dao.getItemsForInvoiceSync(invoice.id)
        // Restore stock
        for (item in items) {
            dao.adjustProductStock(item.productId, item.quantity)
        }
        // Rollback customer balance
        invoice.customerId?.let { custId ->
            dao.updateCustomerBalances(
                customerId = custId,
                debtDiff = -invoice.remainingAmount,
                purchasesDiff = -invoice.totalAmount,
                paidDiff = -invoice.paidAmount
            )
        }
        dao.deleteItemsForInvoice(invoice.id)
        dao.deleteInvoice(invoice)
    }

    // --- Purchases ---
    val allPurchases: Flow<List<PurchaseEntity>> = dao.getAllPurchases()

    suspend fun createPurchase(purchase: PurchaseEntity): Long {
        val id = dao.insertPurchase(purchase)
        // Add stock
        dao.adjustProductStock(purchase.productId, purchase.quantity)
        // Update supplier balance if supplierId is provided
        purchase.supplierId?.let { suppId ->
            dao.updateSupplierBalances(
                supplierId = suppId,
                debtDiff = purchase.remainingAmount,
                purchasesDiff = purchase.totalAmount,
                paidDiff = purchase.paidAmount
            )
        }
        return id
    }

    suspend fun deletePurchase(purchase: PurchaseEntity) {
        dao.adjustProductStock(purchase.productId, -purchase.quantity)
        purchase.supplierId?.let { suppId ->
            dao.updateSupplierBalances(
                supplierId = suppId,
                debtDiff = -purchase.remainingAmount,
                purchasesDiff = -purchase.totalAmount,
                paidDiff = -purchase.paidAmount
            )
        }
        dao.deletePurchase(purchase)
    }

    // --- Customer / Supplier Payments ---
    fun getPaymentsForCustomer(customerId: Long) = dao.getPaymentsForCustomer(customerId)
    fun getPaymentsForSupplier(supplierId: Long) = dao.getPaymentsForSupplier(supplierId)

    // --- Expenses ---
    val allExpenses: Flow<List<ExpenseEntity>> = dao.getAllExpenses()
    fun getExpensesBetween(start: Long, end: Long) = dao.getExpensesBetween(start, end)
    suspend fun insertExpense(expense: ExpenseEntity) = dao.insertExpense(expense)
    suspend fun deleteExpense(expense: ExpenseEntity) = dao.deleteExpense(expense)

    // --- Returns ---
    val allReturns: Flow<List<ProductReturnEntity>> = dao.getAllReturns()
    fun getReturnsForCustomerName(customerName: String) = dao.getReturnsForCustomerName(customerName)

    suspend fun createReturn(productReturn: ProductReturnEntity): Long {
        val id = dao.insertReturn(productReturn)
        if (productReturn.returnType == "CUSTOMER") {
            // Returned from customer: add back to stock
            dao.adjustProductStock(productReturn.productId, productReturn.quantity)
        } else {
            // Returned to supplier: remove from stock
            dao.adjustProductStock(productReturn.productId, -productReturn.quantity)
        }
        return id
    }

    // --- Settings ---
    val settings: Flow<StoreSettingsEntity?> = dao.getSettings()
    suspend fun getSettingsSync() = dao.getSettingsSync()
    suspend fun updateSettings(settings: StoreSettingsEntity) = dao.updateSettings(settings)
}
