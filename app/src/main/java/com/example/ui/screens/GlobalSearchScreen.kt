package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.StoreTopBar
import com.example.ui.theme.*
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.StoreViewModel
import com.example.utils.ArabicText
import com.example.utils.FormatUtils

@Composable
fun GlobalSearchScreen(viewModel: StoreViewModel) {
    val products by viewModel.products.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val invoices by viewModel.invoices.collectAsStateWithLifecycle()
    val suppliers by viewModel.suppliers.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val currency = settings?.currency ?: "ج.م"

    var query by remember { mutableStateOf("") }

    val searchQuery = query.trim()

    val matchedProducts = remember(products, searchQuery) {
        if (searchQuery.isEmpty()) emptyList() else products.filter {
            ArabicText.matches(searchQuery, it.name, it.barcode, it.supplierName, it.category)
        }
    }

    val matchedCustomers = remember(customers, searchQuery) {
        if (searchQuery.isEmpty()) emptyList() else customers.filter {
            ArabicText.matches(searchQuery, it.name, it.phone, it.address)
        }
    }

    val matchedInvoices = remember(invoices, searchQuery) {
        if (searchQuery.isEmpty()) emptyList() else invoices.filter {
            ArabicText.matches(searchQuery, it.invoiceNumber, it.customerName, it.customerPhone)
        }
    }

    val matchedSuppliers = remember(suppliers, searchQuery) {
        if (searchQuery.isEmpty()) emptyList() else suppliers.filter {
            ArabicText.matches(searchQuery, it.name, it.company, it.phone)
        }
    }

    val hasResults = matchedProducts.isNotEmpty() || matchedCustomers.isNotEmpty() || matchedInvoices.isNotEmpty() || matchedSuppliers.isNotEmpty()

    Scaffold(
        topBar = {
            StoreTopBar(
                title = "البحث السريع الشامل",
                subtitle = "ابحث في كل بيانات المحل",
                showBackButton = true,
                onBackClick = { viewModel.navigateBack() }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("اكتب اسم صنف، باركود، اسم عميل، هاتف، رقم فاتورة...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = null)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (query.isBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.ManageSearch,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "اكتب كلمة البحث للبدء في تصفح كافة السجلات",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else if (!hasResults) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "لا توجد أي نتائج مطابقة لـ «$query»",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Products Section
                    if (matchedProducts.isNotEmpty()) {
                        item {
                            Text(
                                text = "الأصناف والمخزن (${matchedProducts.size})",
                                fontWeight = FontWeight.Bold,
                                color = EmeraldPrimary
                            )
                        }
                        items(matchedProducts) { p ->
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.navigateTo(AppScreen.INVENTORY) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .padding(12.dp)
                                        .fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(text = p.name, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "سعر البيع: ${FormatUtils.formatMoney(p.sellPrice, currency)} / ${p.unit}",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "مخزون: ${FormatUtils.formatQuantity(p.stockQuantity, p.unit)}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = EmeraldPrimary
                                    )
                                }
                            }
                        }
                    }

                    // Customers Section
                    if (matchedCustomers.isNotEmpty()) {
                        item {
                            Text(
                                text = "العملاء (${matchedCustomers.size})",
                                fontWeight = FontWeight.Bold,
                                color = BlueSecondary
                            )
                        }
                        items(matchedCustomers) { c ->
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.navigateTo(AppScreen.CUSTOMERS) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .padding(12.dp)
                                        .fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(text = c.name, fontWeight = FontWeight.Bold)
                                        if (c.phone.isNotBlank()) {
                                            Text(text = "هاتف: ${c.phone}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    if (c.totalDebt > 0) {
                                        Text(
                                            text = "دين: ${FormatUtils.formatMoney(c.totalDebt, currency)}",
                                            fontWeight = FontWeight.Bold,
                                            color = RedDanger,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Invoices Section
                    if (matchedInvoices.isNotEmpty()) {
                        item {
                            Text(
                                text = "الفواتير (${matchedInvoices.size})",
                                fontWeight = FontWeight.Bold,
                                color = AmberTertiary
                            )
                        }
                        items(matchedInvoices) { inv ->
                            Card(
                                shape = RoundedCornerShape(12.dp),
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
                                        .padding(12.dp)
                                        .fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(text = "${inv.invoiceNumber} - ${inv.customerName}", fontWeight = FontWeight.Bold)
                                        Text(text = FormatUtils.formatDate(inv.date), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        text = FormatUtils.formatMoney(inv.totalAmount, currency),
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldPrimary,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }
                    }

                    // Suppliers Section
                    if (matchedSuppliers.isNotEmpty()) {
                        item {
                            Text(
                                text = "الموردين (${matchedSuppliers.size})",
                                fontWeight = FontWeight.Bold,
                                color = BlueSecondary
                            )
                        }
                        items(matchedSuppliers) { s ->
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.navigateTo(AppScreen.PURCHASES) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .padding(12.dp)
                                        .fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(text = s.name, fontWeight = FontWeight.Bold)
                                        if (s.company.isNotBlank()) {
                                            Text(
                                                text = s.company,
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (s.phone.isNotBlank()) {
                                            Text(
                                                text = "هاتف: ${s.phone}",
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (s.totalDebt > 0) {
                                        Text(
                                            text = "مستحق: ${FormatUtils.formatMoney(s.totalDebt, currency)}",
                                            fontWeight = FontWeight.Bold,
                                            color = RedDanger,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
