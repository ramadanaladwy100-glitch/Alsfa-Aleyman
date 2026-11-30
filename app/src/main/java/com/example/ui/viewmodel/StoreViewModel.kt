package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.entities.*
import com.example.data.repository.StoreRepository
import com.example.utils.FormatUtils
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class CartItem(
    val product: ProductEntity,
    var quantity: Double,
    var unitPrice: Double,
    var unit: String
) {
    val totalSell: Double get() = quantity * unitPrice
    val totalCost: Double get() = quantity * product.buyPrice
    val totalProfit: Double get() = totalSell - totalCost
}

data class CustomerLastPurchaseInfo(
    val invoice: InvoiceEntity,
    val items: List<InvoiceItemEntity>,
    val itemsSummary: String,
    val itemsCount: Int
)

enum class AppScreen {
    HOME,
    NEW_SALE,
    INVOICES,
    INVOICE_DETAIL,
    INVENTORY,
    CUSTOMERS,
    CUSTOMER_STATEMENT,
    DEBTS,
    PURCHASES,
    RETURNS,
    EXPENSES,
    SALES_PROFIT,
    REPORTS,
    SEARCH,
    SETTINGS
}

class StoreViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application, viewModelScope)
    val repository = StoreRepository(db.storeDao())

    // --- Navigation State ---
    private val _currentScreen = MutableStateFlow(AppScreen.HOME)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _screenHistory = mutableListOf<AppScreen>()

    fun navigateTo(screen: AppScreen) {
        if (_currentScreen.value != screen) {
            _screenHistory.add(_currentScreen.value)
            _currentScreen.value = screen
        }
    }

    fun navigateBack(): Boolean {
        if (_screenHistory.isNotEmpty()) {
            val previous = _screenHistory.removeAt(_screenHistory.size - 1)
            _currentScreen.value = previous
            return true
        }
        if (_currentScreen.value != AppScreen.HOME) {
            _currentScreen.value = AppScreen.HOME
            return true
        }
        return false
    }

    // --- PIN / Security State ---
    private val _isAppLocked = MutableStateFlow(false)
    val isAppLocked: StateFlow<Boolean> = _isAppLocked.asStateFlow()

    fun unlockApp() {
        _isAppLocked.value = false
    }

    fun lockApp() {
        _isAppLocked.value = true
    }

    // --- Base Flows ---
    val products = repository.allProducts.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val lowStockProducts = repository.lowStockProducts.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val customers = repository.allCustomers.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val debtorCustomers = repository.debtorCustomers.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val suppliers = repository.allSuppliers.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val debtorSuppliers = repository.debtorSuppliers.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val invoices = repository.allInvoices.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val invoiceItems = repository.allInvoiceItems.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val purchases = repository.allPurchases.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val expenses = repository.allExpenses.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val returns = repository.allReturns.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val settings = repository.settings.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        StoreSettingsEntity()
    )

    // Map of customer ID -> Last Purchase Info (Invoice + items + summary)
    val customerLastPurchasesMap = combine(invoices, invoiceItems) { invList, itemsList ->
        val map = mutableMapOf<Long, CustomerLastPurchaseInfo>()
        val groupedByCustomer = invList.filter { it.customerId != null }.groupBy { it.customerId!! }
        for ((custId, custList) in groupedByCustomer) {
            val latest = custList.maxByOrNull { it.date }
            if (latest != null) {
                val invItems = itemsList.filter { it.invoiceId == latest.id }
                val summary = if (invItems.isNotEmpty()) {
                    val names = invItems.take(3).joinToString("، ") { it.productName }
                    if (invItems.size > 3) "$names (+${invItems.size - 3})" else names
                } else {
                    "فاتورة رقم ${latest.invoiceNumber}"
                }
                map[custId] = CustomerLastPurchaseInfo(
                    invoice = latest,
                    items = invItems,
                    itemsSummary = summary,
                    itemsCount = invItems.size
                )
            }
        }
        map
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // Check PIN Lock on start
    init {
        viewModelScope.launch {
            settings.collect { s ->
                if (s != null && s.isPinEnabled && s.pinCode.isNotBlank()) {
                    // Lock only on initial startup if not already unlocked
                }
            }
        }
    }

    // --- Dashboard Metrics ---
    val dashboardMetrics = combine(invoices, products, customers, expenses) { invList, prodList, custList, expList ->
        val startOfToday = FormatUtils.getStartOfDay()
        val endOfToday = FormatUtils.getEndOfDay()

        val todayInvoices = invList.filter { it.date in startOfToday..endOfToday }
        val todayExpenses = expList.filter { it.date in startOfToday..endOfToday }

        val todaySales = todayInvoices.sumOf { it.totalAmount }
        val todayCost = todayInvoices.sumOf { it.totalCost }
        val todayGrossProfit = todayInvoices.sumOf { it.totalProfit }
        val todayExpensesTotal = todayExpenses.sumOf { it.amount }
        val todayNetProfit = todayGrossProfit - todayExpensesTotal
        val todayPaid = todayInvoices.sumOf { it.paidAmount }
        val todayDebtSales = todayInvoices.sumOf { it.remainingAmount }

        val totalCustomerDebt = custList.sumOf { it.totalDebt }
        val totalInventoryValue = prodList.sumOf { it.stockQuantity * it.buyPrice }
        val totalInventorySaleValue = prodList.sumOf { it.stockQuantity * it.sellPrice }

        DashboardMetrics(
            todaySales = todaySales,
            todayGrossProfit = todayGrossProfit,
            todayNetProfit = todayNetProfit,
            todayPaid = todayPaid,
            todayDebtSales = todayDebtSales,
            totalCustomerDebt = totalCustomerDebt,
            totalInventoryValue = totalInventoryValue,
            totalInventorySaleValue = totalInventorySaleValue,
            productCount = prodList.size,
            customerCount = custList.size,
            lowStockCount = prodList.count { it.stockQuantity <= it.minStockAlert }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardMetrics())

    // --- Cart & New Sale State ---
    private val _cartItems = MutableStateFlow<List<CartItem>>(emptyList())
    val cartItems: StateFlow<List<CartItem>> = _cartItems.asStateFlow()

    private val _selectedCustomer = MutableStateFlow<CustomerEntity?>(null)
    val selectedCustomer: StateFlow<CustomerEntity?> = _selectedCustomer.asStateFlow()

    private val _walkInCustomerName = MutableStateFlow("")
    val walkInCustomerName: StateFlow<String> = _walkInCustomerName.asStateFlow()

    private val _walkInCustomerPhone = MutableStateFlow("")
    val walkInCustomerPhone: StateFlow<String> = _walkInCustomerPhone.asStateFlow()

    private val _paymentType = MutableStateFlow("CASH") // "CASH", "DEBT", "PARTIAL"
    val paymentType: StateFlow<String> = _paymentType.asStateFlow()

    private val _partialPaidAmount = MutableStateFlow("")
    val partialPaidAmount: StateFlow<String> = _partialPaidAmount.asStateFlow()

    private val _saleNotes = MutableStateFlow("")
    val saleNotes: StateFlow<String> = _saleNotes.asStateFlow()

    fun addToCart(product: ProductEntity, quantity: Double = 1.0) {
        val current = _cartItems.value.toMutableList()
        val index = current.indexOfFirst { it.product.id == product.id }
        if (index >= 0) {
            val existing = current[index]
            current[index] = existing.copy(quantity = existing.quantity + quantity)
        } else {
            current.add(
                CartItem(
                    product = product,
                    quantity = quantity,
                    unitPrice = product.sellPrice,
                    unit = product.unit
                )
            )
        }
        _cartItems.value = current
    }

    fun updateCartItemQuantity(productId: Long, newQuantity: Double) {
        if (newQuantity <= 0) {
            removeFromCart(productId)
            return
        }
        val current = _cartItems.value.toMutableList()
        val index = current.indexOfFirst { it.product.id == productId }
        if (index >= 0) {
            current[index] = current[index].copy(quantity = newQuantity)
            _cartItems.value = current
        }
    }

    fun updateCartItemUnitPrice(productId: Long, newPrice: Double) {
        val current = _cartItems.value.toMutableList()
        val index = current.indexOfFirst { it.product.id == productId }
        if (index >= 0 && newPrice >= 0) {
            current[index] = current[index].copy(unitPrice = newPrice)
            _cartItems.value = current
        }
    }

    fun removeFromCart(productId: Long) {
        _cartItems.value = _cartItems.value.filterNot { it.product.id == productId }
    }

    fun clearCart() {
        _cartItems.value = emptyList()
        _selectedCustomer.value = null
        _walkInCustomerName.value = ""
        _walkInCustomerPhone.value = ""
        _paymentType.value = "CASH"
        _partialPaidAmount.value = ""
        _saleNotes.value = ""
    }

    fun selectCustomer(customer: CustomerEntity?) {
        _selectedCustomer.value = customer
        if (customer != null) {
            _walkInCustomerName.value = customer.name
            _walkInCustomerPhone.value = customer.phone
        }
    }

    fun setWalkInCustomerName(name: String) {
        _walkInCustomerName.value = name
    }

    fun setWalkInCustomerPhone(phone: String) {
        _walkInCustomerPhone.value = phone
    }

    fun setPaymentType(type: String) {
        _paymentType.value = type
    }

    fun setPartialPaidAmount(amount: String) {
        _partialPaidAmount.value = amount
    }

    fun setSaleNotes(notes: String) {
        _saleNotes.value = notes
    }

    // --- Complete Sale ---
    fun completeSale(onSuccess: (Long) -> Unit, onError: (String) -> Unit) {
        val items = _cartItems.value
        if (items.isEmpty()) {
            onError("سلة البيع فارغة! يرجى إضافة أصناف أولاً")
            return
        }

        val totalAmount = items.sumOf { it.totalSell }
        val totalCost = items.sumOf { it.totalCost }
        val totalProfit = totalAmount - totalCost

        val paid = when (_paymentType.value) {
            "CASH" -> totalAmount
            "DEBT" -> 0.0
            "PARTIAL" -> _partialPaidAmount.value.toDoubleOrNull() ?: 0.0
            else -> totalAmount
        }
        val remaining = (totalAmount - paid).coerceAtLeast(0.0)

        val custName = _selectedCustomer.value?.name ?: _walkInCustomerName.value.ifBlank { "عميل نقدي" }
        val custPhone = _selectedCustomer.value?.phone ?: _walkInCustomerPhone.value

        viewModelScope.launch {
            try {
                val invoiceNumber = repository.generateNextInvoiceNumber()
                val invoice = InvoiceEntity(
                    invoiceNumber = invoiceNumber,
                    customerId = _selectedCustomer.value?.id,
                    customerName = custName,
                    customerPhone = custPhone,
                    date = System.currentTimeMillis(),
                    totalAmount = totalAmount,
                    paidAmount = paid,
                    remainingAmount = remaining,
                    totalCost = totalCost,
                    totalProfit = totalProfit,
                    paymentType = _paymentType.value,
                    notes = _saleNotes.value
                )

                val invoiceItems = items.map {
                    InvoiceItemEntity(
                        invoiceId = 0,
                        productId = it.product.id,
                        productName = it.product.name,
                        unit = it.unit,
                        buyPrice = it.product.buyPrice,
                        sellPrice = it.unitPrice,
                        quantity = it.quantity,
                        totalSell = it.totalSell,
                        totalCost = it.totalCost,
                        profit = it.totalProfit
                    )
                }

                val invoiceId = repository.createInvoiceWithItems(invoice, invoiceItems)
                clearCart()
                selectInvoice(invoiceId)
                onSuccess(invoiceId)
            } catch (e: Exception) {
                onError("فشل إنشاء الفاتورة: ${e.message}")
            }
        }
    }

    // --- Invoice Detail State ---
    private val _selectedInvoiceId = MutableStateFlow<Long?>(null)
    val selectedInvoiceId: StateFlow<Long?> = _selectedInvoiceId.asStateFlow()

    private val _selectedInvoice = MutableStateFlow<InvoiceEntity?>(null)
    val selectedInvoice: StateFlow<InvoiceEntity?> = _selectedInvoice.asStateFlow()

    private val _selectedInvoiceItems = MutableStateFlow<List<InvoiceItemEntity>>(emptyList())
    val selectedInvoiceItems: StateFlow<List<InvoiceItemEntity>> = _selectedInvoiceItems.asStateFlow()

    fun selectInvoice(invoiceId: Long) {
        _selectedInvoiceId.value = invoiceId
        viewModelScope.launch {
            val inv = repository.getInvoiceById(invoiceId)
            _selectedInvoice.value = inv
            if (inv != null) {
                _selectedInvoiceItems.value = repository.getItemsForInvoiceSync(invoiceId)
            }
        }
    }

    fun deleteSelectedInvoice(onComplete: () -> Unit) {
        val inv = _selectedInvoice.value ?: return
        viewModelScope.launch {
            repository.deleteInvoice(inv)
            _selectedInvoice.value = null
            _selectedInvoiceItems.value = emptyList()
            onComplete()
        }
    }

    // --- Customer Statement (الكشوفات) State ---
    private val _selectedCustomerForStatement = MutableStateFlow<CustomerEntity?>(null)
    val selectedCustomerForStatement: StateFlow<CustomerEntity?> = _selectedCustomerForStatement.asStateFlow()

    private val _selectedCustomerInvoices = MutableStateFlow<List<InvoiceEntity>>(emptyList())
    val selectedCustomerInvoices: StateFlow<List<InvoiceEntity>> = _selectedCustomerInvoices.asStateFlow()

    private val _selectedCustomerPayments = MutableStateFlow<List<CustomerPaymentEntity>>(emptyList())
    val selectedCustomerPayments: StateFlow<List<CustomerPaymentEntity>> = _selectedCustomerPayments.asStateFlow()

    private val _selectedCustomerReturns = MutableStateFlow<List<ProductReturnEntity>>(emptyList())
    val selectedCustomerReturns: StateFlow<List<ProductReturnEntity>> = _selectedCustomerReturns.asStateFlow()

    private val _selectedCustomerLatestInvoice = MutableStateFlow<InvoiceEntity?>(null)
    val selectedCustomerLatestInvoice: StateFlow<InvoiceEntity?> = _selectedCustomerLatestInvoice.asStateFlow()

    private val _selectedCustomerLatestInvoiceItems = MutableStateFlow<List<InvoiceItemEntity>>(emptyList())
    val selectedCustomerLatestInvoiceItems: StateFlow<List<InvoiceItemEntity>> = _selectedCustomerLatestInvoiceItems.asStateFlow()

    fun selectCustomerForStatement(customer: CustomerEntity) {
        _selectedCustomerForStatement.value = customer
        fetchCustomerStatementData(customer.id, customer.name)
        navigateTo(AppScreen.CUSTOMER_STATEMENT)
    }

    fun selectCustomerForStatementById(customerId: Long) {
        viewModelScope.launch {
            val cust = repository.getCustomerById(customerId)
            if (cust != null) {
                _selectedCustomerForStatement.value = cust
                fetchCustomerStatementData(cust.id, cust.name)
                navigateTo(AppScreen.CUSTOMER_STATEMENT)
            }
        }
    }

    fun refreshCustomerStatementData() {
        val cust = _selectedCustomerForStatement.value ?: return
        viewModelScope.launch {
            val updatedCust = repository.getCustomerById(cust.id)
            if (updatedCust != null) {
                _selectedCustomerForStatement.value = updatedCust
                fetchCustomerStatementData(updatedCust.id, updatedCust.name)
            }
        }
    }

    private fun fetchCustomerStatementData(customerId: Long, customerName: String) {
        viewModelScope.launch {
            // 1. Invoices
            repository.getInvoicesForCustomer(customerId).collect { invList ->
                _selectedCustomerInvoices.value = invList
                // 2. Latest invoice & items
                val latest = invList.maxByOrNull { it.date }
                _selectedCustomerLatestInvoice.value = latest
                if (latest != null) {
                    _selectedCustomerLatestInvoiceItems.value = repository.getItemsForInvoiceSync(latest.id)
                } else {
                    _selectedCustomerLatestInvoiceItems.value = emptyList()
                }
            }
        }
        viewModelScope.launch {
            // 3. Payments
            repository.getPaymentsForCustomer(customerId).collect { payList ->
                _selectedCustomerPayments.value = payList
            }
        }
        viewModelScope.launch {
            // 4. Returns
            repository.getReturnsForCustomerName(customerName).collect { retList ->
                _selectedCustomerReturns.value = retList
            }
        }
    }

    // --- Customer Payment & Actions ---
    fun recordCustomerPayment(customerId: Long, customerName: String, amount: Double, notes: String, onComplete: () -> Unit) {
        if (amount <= 0) return
        viewModelScope.launch {
            repository.recordCustomerPayment(customerId, customerName, amount, notes)
            refreshCustomerStatementData()
            onComplete()
        }
    }

    fun saveCustomer(customer: CustomerEntity, onComplete: () -> Unit) {
        viewModelScope.launch {
            if (customer.id == 0L) {
                repository.insertCustomer(customer)
            } else {
                repository.updateCustomer(customer)
            }
            onComplete()
        }
    }

    fun deleteCustomer(customer: CustomerEntity, onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.deleteCustomer(customer)
            onComplete()
        }
    }

    // --- Supplier Payment & Actions ---
    fun recordSupplierPayment(supplierId: Long, supplierName: String, amount: Double, notes: String, onComplete: () -> Unit) {
        if (amount <= 0) return
        viewModelScope.launch {
            repository.recordSupplierPayment(supplierId, supplierName, amount, notes)
            onComplete()
        }
    }

    fun saveSupplier(supplier: SupplierEntity, onComplete: () -> Unit) {
        viewModelScope.launch {
            if (supplier.id == 0L) {
                repository.insertSupplier(supplier)
            } else {
                repository.updateSupplier(supplier)
            }
            onComplete()
        }
    }

    fun deleteSupplier(supplier: SupplierEntity, onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.deleteSupplier(supplier)
            onComplete()
        }
    }

    // --- Product Actions ---
    fun saveProduct(product: ProductEntity, onComplete: () -> Unit) {
        viewModelScope.launch {
            if (product.id == 0L) {
                repository.insertProduct(product)
            } else {
                repository.updateProduct(product)
            }
            onComplete()
        }
    }

    fun deleteProduct(product: ProductEntity, onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.deleteProduct(product)
            onComplete()
        }
    }

    fun adjustStock(productId: Long, diff: Double) {
        viewModelScope.launch {
            repository.adjustProductStock(productId, diff)
        }
    }

    // --- Purchases Actions ---
    fun recordPurchase(purchase: PurchaseEntity, onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.createPurchase(purchase)
            onComplete()
        }
    }

    fun deletePurchase(purchase: PurchaseEntity) {
        viewModelScope.launch {
            repository.deletePurchase(purchase)
        }
    }

    // --- Returns Actions ---
    fun recordReturn(productReturn: ProductReturnEntity, onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.createReturn(productReturn)
            onComplete()
        }
    }

    // --- Expenses Actions ---
    fun recordExpense(expense: ExpenseEntity, onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.insertExpense(expense)
            onComplete()
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.deleteExpense(expense)
        }
    }

    // --- Settings Actions ---
    fun updateSettings(newSettings: StoreSettingsEntity, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateSettings(newSettings)
            onComplete()
        }
    }
}

data class DashboardMetrics(
    val todaySales: Double = 0.0,
    val todayGrossProfit: Double = 0.0,
    val todayNetProfit: Double = 0.0,
    val todayPaid: Double = 0.0,
    val todayDebtSales: Double = 0.0,
    val totalCustomerDebt: Double = 0.0,
    val totalInventoryValue: Double = 0.0,
    val totalInventorySaleValue: Double = 0.0,
    val productCount: Int = 0,
    val customerCount: Int = 0,
    val lowStockCount: Int = 0
)
