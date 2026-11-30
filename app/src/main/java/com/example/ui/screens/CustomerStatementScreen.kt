package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entities.*
import com.example.ui.components.StatusBadge
import com.example.ui.components.StoreCalculatorDialog
import com.example.ui.components.StoreTopBar
import com.example.ui.theme.*
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.StoreViewModel
import com.example.utils.FormatUtils
import com.example.utils.InvoiceUtils

// Model to represent combined chronological transactions for ledger
sealed class LedgerEntry(val timestamp: Long) {
    data class InvoiceTransaction(val invoice: InvoiceEntity) : LedgerEntry(invoice.date)
    data class PaymentTransaction(val payment: CustomerPaymentEntity) : LedgerEntry(payment.date)
    data class ReturnTransaction(val productReturn: ProductReturnEntity) : LedgerEntry(productReturn.date)
}

@Composable
fun CustomerStatementScreen(viewModel: StoreViewModel) {
    val context = LocalContext.current
    val customer by viewModel.selectedCustomerForStatement.collectAsStateWithLifecycle()
    val invoices by viewModel.selectedCustomerInvoices.collectAsStateWithLifecycle()
    val payments by viewModel.selectedCustomerPayments.collectAsStateWithLifecycle()
    val returns by viewModel.selectedCustomerReturns.collectAsStateWithLifecycle()
    val latestInvoice by viewModel.selectedCustomerLatestInvoice.collectAsStateWithLifecycle()
    val latestInvoiceItems by viewModel.selectedCustomerLatestInvoiceItems.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val currency = settings?.currency ?: "ج.م"

    var selectedTab by remember { mutableStateOf(0) }
    var showPaymentDialog by remember { mutableStateOf(false) }
    var showCalculatorDialog by remember { mutableStateOf(false) }
    var calculatorTargetField by remember { mutableStateOf<String?>(null) } // "PAYMENT" or "GENERAL"
    var paymentAmount by remember { mutableStateOf("") }
    var paymentNotes by remember { mutableStateOf("سداد دفعة نقدية") }

    if (customer == null) {
        Scaffold(
            topBar = {
                StoreTopBar(
                    title = "كشف حساب العميل",
                    showBackButton = true,
                    onBackClick = { viewModel.navigateBack() }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "لم يتم اختيار عميل",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    val cust = customer!!
    val hasDebt = cust.totalDebt > 0

    // Combine all ledger transactions sorted newest to oldest
    val ledgerEntries = remember(invoices, payments, returns) {
        val list = mutableListOf<LedgerEntry>()
        invoices.forEach { list.add(LedgerEntry.InvoiceTransaction(it)) }
        payments.forEach { list.add(LedgerEntry.PaymentTransaction(it)) }
        returns.forEach { list.add(LedgerEntry.ReturnTransaction(it)) }
        list.sortedByDescending { it.timestamp }
    }

    Scaffold(
        topBar = {
            StoreTopBar(
                title = "كشف حساب: ${cust.name}",
                subtitle = if (cust.phone.isNotBlank()) "هاتف: ${cust.phone}" else "كشف حركة مالي تفصيلي",
                showBackButton = true,
                onBackClick = { viewModel.navigateBack() },
                actions = {
                    // Calculator
                    IconButton(onClick = {
                        calculatorTargetField = "GENERAL"
                        showCalculatorDialog = true
                    }) {
                        Icon(
                            imageVector = Icons.Default.Calculate,
                            contentDescription = "الآلة الحاسبة الذكية",
                            tint = EmeraldPrimary
                        )
                    }

                    // WhatsApp / Share Statement
                    IconButton(onClick = {
                        val text = InvoiceUtils.generateCustomerStatementText(
                            customer = cust,
                            invoices = invoices,
                            payments = payments,
                            returns = returns,
                            latestInvoice = latestInvoice,
                            latestInvoiceItems = latestInvoiceItems,
                            settings = settings ?: StoreSettingsEntity()
                        )
                        InvoiceUtils.shareCustomerStatement(context, text, cust.phone.ifBlank { null })
                    }) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "مشاركة كشف الحساب",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Call Customer
                    if (cust.phone.isNotBlank()) {
                        IconButton(onClick = {
                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${cust.phone}"))
                            context.startActivity(intent)
                        }) {
                            Icon(
                                imageVector = Icons.Default.Phone,
                                contentDescription = "اتصال بالعميل",
                                tint = EmeraldPrimary
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (hasDebt) {
                        Button(
                            onClick = {
                                paymentAmount = ""
                                paymentNotes = "سداد دفعة نقدية"
                                showPaymentDialog = true
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تسجيل سداد", fontWeight = FontWeight.Bold)
                        }
                    }

                    Button(
                        onClick = {
                            viewModel.selectCustomer(cust)
                            viewModel.navigateTo(AppScreen.NEW_SALE)
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BlueSecondary),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("فاتورة جديدة", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(top = 10.dp, bottom = 20.dp)
        ) {
            // 1. Hero Debt / Financial Balance Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (hasDebt) Color(0xFFFEF2F2) else Color(0xFFF0FDF4)
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "المبلغ المستحق (المديونية الحالية):",
                                    fontSize = 13.sp,
                                    color = if (hasDebt) RedDanger else EmeraldPrimary,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = FormatUtils.formatMoney(cust.totalDebt, currency),
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (hasDebt) RedDanger else EmeraldPrimary
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (hasDebt) RedDanger.copy(alpha = 0.15f) else EmeraldPrimary.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = if (hasDebt) "عليه ديون" else "الحساب خالص",
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (hasDebt) RedDanger else EmeraldPrimary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = if (hasDebt) RedDanger.copy(alpha = 0.2f) else EmeraldPrimary.copy(alpha = 0.2f))
                        Spacer(modifier = Modifier.height(12.dp))

                        // 3 Financial Metric Pills
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("إجمالي المشتريات", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    FormatUtils.formatMoney(cust.totalPurchases, currency),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Column {
                                Text("إجمالي المسدد", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    FormatUtils.formatMoney(cust.totalPaid, currency),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldPrimary
                                )
                            }
                            Column {
                                Text("عدد الفواتير", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    "${invoices.size} فاتورة",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BlueSecondary
                                )
                            }
                        }
                    }
                }
            }

            // 2. Dedicated Spotlight Section: "آخر فاتورة للعميل" (واخد إيه آخر مرة في فاتورة لوحده)
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        // Section Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(AmberContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ShoppingBag,
                                        contentDescription = null,
                                        tint = AmberTertiary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "آخر فاتورة أخذها العميل",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (latestInvoice != null) "فاتورة ${latestInvoice!!.invoiceNumber} • ${FormatUtils.formatDate(latestInvoice!!.date)}" else "تفاصيل آخر مشتريات",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (latestInvoice != null) {
                                TextButton(onClick = {
                                    viewModel.selectInvoice(latestInvoice!!.id)
                                    viewModel.navigateTo(AppScreen.INVOICE_DETAIL)
                                }) {
                                    Text("عرض الفاتورة", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Icon(Icons.Default.ChevronLeft, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (latestInvoice == null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "لا توجد أي فواتير مسجلة لهذا العميل حتى الآن",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            val inv = latestInvoice!!

                            // Items Breakdown Table
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    // Table Header Row
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("الصنف المأخوذ", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(2f))
                                        Text("الكمية", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1.2f), textAlign = TextAlign.Center)
                                        Text("السعر", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                                        Text("الإجمالي", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1.2f), textAlign = TextAlign.End)
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                    if (latestInvoiceItems.isEmpty()) {
                                        Text(
                                            text = "جاري تحميل تفاصيل الأصناف...",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(vertical = 8.dp)
                                        )
                                    } else {
                                        latestInvoiceItems.forEachIndexed { index, item ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 6.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(2f)) {
                                                    Text(
                                                        text = "${index + 1}. ${item.productName}",
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 13.sp,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                                Text(
                                                    text = FormatUtils.formatQuantity(item.quantity, item.unit),
                                                    fontSize = 12.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.weight(1.2f),
                                                    textAlign = TextAlign.Center
                                                )
                                                Text(
                                                    text = FormatUtils.formatMoney(item.sellPrice, ""),
                                                    fontSize = 12.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.weight(1f),
                                                    textAlign = TextAlign.Center
                                                )
                                                Text(
                                                    text = FormatUtils.formatMoney(item.totalSell, currency),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.weight(1.2f),
                                                    textAlign = TextAlign.End
                                                )
                                            }
                                            if (index < latestInvoiceItems.size - 1) {
                                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Latest Invoice Financial Summary
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(AmberContainer.copy(alpha = 0.35f))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "إجمالي الفاتورة: ${FormatUtils.formatMoney(inv.totalAmount, currency)}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "المدفوع منها: ${FormatUtils.formatMoney(inv.paidAmount, currency)}",
                                        fontSize = 11.sp,
                                        color = EmeraldPrimary
                                    )
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    if (inv.remainingAmount > 0) {
                                        Text(
                                            text = "المتبقي منها: ${FormatUtils.formatMoney(inv.remainingAmount, currency)}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = RedDanger
                                        )
                                    } else {
                                        Text(
                                            text = "مدفوعة بالكامل",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = EmeraldPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Tab Row for Detailed Statement History
            item {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp))
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("كشف الحركة", fontWeight = FontWeight.Bold, fontSize = 13.sp) },
                        icon = { Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("الفواتير (${invoices.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp) },
                        icon = { Icon(Icons.Default.Receipt, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("الدفعات (${payments.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp) },
                        icon = { Icon(Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                    Tab(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        text = { Text("المرتجعات (${returns.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp) },
                        icon = { Icon(Icons.Default.AssignmentReturn, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                }
            }

            // 4. Tab Contents
            when (selectedTab) {
                0 -> {
                    // Chronological Ledger
                    if (ledgerEntries.isEmpty()) {
                        item {
                            EmptyStateCard(message = "لا توجد حركات مالية مسجلة بعد")
                        }
                    } else {
                        items(ledgerEntries) { entry ->
                            when (entry) {
                                is LedgerEntry.InvoiceTransaction -> {
                                    val inv = entry.invoice
                                    Card(
                                        shape = RoundedCornerShape(14.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                viewModel.selectInvoice(inv.id)
                                                viewModel.navigateTo(AppScreen.INVOICE_DETAIL)
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .clip(CircleShape)
                                                        .background(if (inv.remainingAmount > 0) RedContainer else EmeraldContainer),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Receipt,
                                                        contentDescription = null,
                                                        tint = if (inv.remainingAmount > 0) RedDanger else EmeraldPrimary,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column {
                                                    Text(
                                                        text = "فاتورة بيع ${inv.invoiceNumber}",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.sp
                                                    )
                                                    Text(
                                                        text = FormatUtils.formatDate(inv.date),
                                                        fontSize = 11.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }

                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    text = "+ ${FormatUtils.formatMoney(inv.totalAmount, currency)}",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.sp,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                if (inv.remainingAmount > 0) {
                                                    Text(
                                                        text = "متبقي: ${FormatUtils.formatMoney(inv.remainingAmount, currency)}",
                                                        fontSize = 11.sp,
                                                        color = RedDanger,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                } else {
                                                    Text(
                                                        text = "مدفوعة كاملة",
                                                        fontSize = 11.sp,
                                                        color = EmeraldPrimary,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                is LedgerEntry.PaymentTransaction -> {
                                    val pay = entry.payment
                                    Card(
                                        shape = RoundedCornerShape(14.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .clip(CircleShape)
                                                        .background(EmeraldContainer),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Payments,
                                                        contentDescription = null,
                                                        tint = EmeraldPrimary,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column {
                                                    Text(
                                                        text = "سداد دفعة نقدية",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.sp,
                                                        color = EmeraldPrimary
                                                    )
                                                    Text(
                                                        text = "${FormatUtils.formatDate(pay.date)}${if (pay.notes.isNotBlank()) " • ${pay.notes}" else ""}",
                                                        fontSize = 11.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }

                                            Text(
                                                text = "- ${FormatUtils.formatMoney(pay.amount, currency)}",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp,
                                                color = EmeraldPrimary
                                            )
                                        }
                                    }
                                }

                                is LedgerEntry.ReturnTransaction -> {
                                    val ret = entry.productReturn
                                    Card(
                                        shape = RoundedCornerShape(14.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .clip(CircleShape)
                                                        .background(AmberContainer),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.AssignmentReturn,
                                                        contentDescription = null,
                                                        tint = AmberTertiary,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column {
                                                    Text(
                                                        text = "مرتجع: ${ret.productName}",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.sp
                                                    )
                                                    Text(
                                                        text = "${FormatUtils.formatDate(ret.date)} • كمية: ${FormatUtils.formatQuantity(ret.quantity, "")}",
                                                        fontSize = 11.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }

                                            Text(
                                                text = "- ${FormatUtils.formatMoney(ret.totalAmount, currency)}",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = AmberTertiary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // Invoices List
                    if (invoices.isEmpty()) {
                        item { EmptyStateCard(message = "لا توجد فواتير مسجلة لهذا العميل") }
                    } else {
                        items(invoices) { inv ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.selectInvoice(inv.id)
                                        viewModel.navigateTo(AppScreen.INVOICE_DETAIL)
                                    }
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "فاتورة ${inv.invoiceNumber}",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp
                                            )
                                            Text(
                                                text = FormatUtils.formatDate(inv.date),
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        StatusBadge(status = inv.paymentType)
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                                    Spacer(modifier = Modifier.height(8.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "المبلغ: ${FormatUtils.formatMoney(inv.totalAmount, currency)}",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "المدفوع: ${FormatUtils.formatMoney(inv.paidAmount, currency)}",
                                            fontSize = 13.sp,
                                            color = EmeraldPrimary
                                        )
                                        if (inv.remainingAmount > 0) {
                                            Text(
                                                text = "المتبقي: ${FormatUtils.formatMoney(inv.remainingAmount, currency)}",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = RedDanger
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // Payments List
                    if (payments.isEmpty()) {
                        item { EmptyStateCard(message = "لا توجد دفعات سداد مسجلة") }
                    } else {
                        items(payments) { pay ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "سداد مبلغ نقدي",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = EmeraldPrimary
                                        )
                                        Text(
                                            text = FormatUtils.formatDate(pay.date),
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (pay.notes.isNotBlank()) {
                                            Text(
                                                text = pay.notes,
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Text(
                                        text = FormatUtils.formatMoney(pay.amount, currency),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp,
                                        color = EmeraldPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                3 -> {
                    // Returns List
                    if (returns.isEmpty()) {
                        item { EmptyStateCard(message = "لا توجد مرتجعات مسجلة لهذا العميل") }
                    } else {
                        items(returns) { ret ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = ret.productName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                        Text(
                                            text = "الكمية: ${FormatUtils.formatQuantity(ret.quantity, "")} • ${FormatUtils.formatDate(ret.date)}",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (ret.reason.isNotBlank()) {
                                            Text(
                                                text = "السبب: ${ret.reason}",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Text(
                                        text = FormatUtils.formatMoney(ret.totalAmount, currency),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = AmberTertiary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Payment Dialog
    if (showPaymentDialog) {
        AlertDialog(
            onDismissRequest = { showPaymentDialog = false },
            title = { Text("تسجيل سداد للعميل: ${cust.name}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "المديونية الحالية: ${FormatUtils.formatMoney(cust.totalDebt, currency)}",
                        color = RedDanger,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = paymentAmount,
                        onValueChange = { paymentAmount = it },
                        label = { Text("المبلغ المسدد ($currency)") },
                        trailingIcon = {
                            IconButton(onClick = {
                                calculatorTargetField = "PAYMENT"
                                showCalculatorDialog = true
                            }) {
                                Icon(Icons.Default.Calculate, contentDescription = "حاسبة", tint = EmeraldPrimary, modifier = Modifier.size(20.dp))
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = paymentNotes,
                        onValueChange = { paymentNotes = it },
                        label = { Text("ملاحظات السداد") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amount = paymentAmount.toDoubleOrNull() ?: 0.0
                        if (amount > 0) {
                            viewModel.recordCustomerPayment(
                                customerId = cust.id,
                                customerName = cust.name,
                                amount = amount,
                                notes = paymentNotes
                            ) {
                                showPaymentDialog = false
                                Toast.makeText(context, "تم تسجيل السداد بنجاح", Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            Toast.makeText(context, "يرجى إدخال مبلغ صحيح", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("تأكيد السداد")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPaymentDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    if (showCalculatorDialog) {
        StoreCalculatorDialog(
            initialValue = if (calculatorTargetField == "PAYMENT") (paymentAmount.toDoubleOrNull() ?: 0.0) else 0.0,
            initialBillAmount = cust.totalDebt,
            title = if (calculatorTargetField == "PAYMENT") "حاسبة سداد الدفعة" else "الآلة الحاسبة الذكية",
            currency = currency,
            onDismiss = {
                showCalculatorDialog = false
                calculatorTargetField = null
            },
            onUseResult = { result ->
                if (calculatorTargetField == "PAYMENT") {
                    val formatted = if (result % 1.0 == 0.0) result.toLong().toString() else result.toString()
                    paymentAmount = formatted
                }
            }
        )
    }
}

@Composable
private fun EmptyStateCard(message: String) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = message,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp
            )
        }
    }
}
