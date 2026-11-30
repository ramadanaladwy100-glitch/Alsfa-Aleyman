package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entities.CustomerEntity
import com.example.data.local.entities.SupplierEntity
import com.example.ui.components.DashboardMetricCard
import com.example.ui.components.StoreTopBar
import com.example.ui.theme.*
import com.example.ui.viewmodel.StoreViewModel
import com.example.utils.FormatUtils

@Composable
fun DebtsScreen(viewModel: StoreViewModel) {
    val context = LocalContext.current
    val debtorCustomers by viewModel.debtorCustomers.collectAsStateWithLifecycle()
    val debtorSuppliers by viewModel.debtorSuppliers.collectAsStateWithLifecycle()
    val lastPurchasesMap by viewModel.customerLastPurchasesMap.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val currency = settings?.currency ?: "ج.م"

    var selectedTab by remember { mutableStateOf(0) } // 0: Customers, 1: Suppliers

    val totalCustomerDebt = debtorCustomers.sumOf { it.totalDebt }
    val totalSupplierDebt = debtorSuppliers.sumOf { it.totalDebt }

    // Customer Payment Dialog
    var customerForPayment by remember { mutableStateOf<CustomerEntity?>(null) }
    var custPaymentAmount by remember { mutableStateOf("") }
    var custPaymentNotes by remember { mutableStateOf("") }

    // Supplier Payment Dialog
    var supplierForPayment by remember { mutableStateOf<SupplierEntity?>(null) }
    var suppPaymentAmount by remember { mutableStateOf("") }
    var suppPaymentNotes by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            StoreTopBar(
                title = "إدارة الديون والحسابات الآجلة",
                subtitle = "متابعة المديونيات والتحصيل",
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

            // Debt Summary Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DashboardMetricCard(
                    title = "ديون على العملاء",
                    value = FormatUtils.formatMoney(totalCustomerDebt, currency),
                    icon = Icons.Default.MoneyOff,
                    subtitle = "${debtorCustomers.size} عميل عليه ديون",
                    gradientColors = listOf(RedGradientStart, RedGradientEnd),
                    modifier = Modifier.weight(1f)
                )

                DashboardMetricCard(
                    title = "مستحقات للموردين",
                    value = FormatUtils.formatMoney(totalSupplierDebt, currency),
                    icon = Icons.Default.LocalShipping,
                    subtitle = "${debtorSuppliers.size} مورد له مستحقات",
                    gradientColors = listOf(AmberGradientStart, AmberGradientEnd),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Tab Selector
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.clip(RoundedCornerShape(12.dp)),
                divider = {}
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("مديونيات العملاء (${debtorCustomers.size})", fontWeight = FontWeight.Bold) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("مستحقات الموردين (${debtorSuppliers.size})", fontWeight = FontWeight.Bold) }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Tab Content
            if (selectedTab == 0) {
                if (debtorCustomers.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.CheckCircleOutline,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(54.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "ممتاز! لا توجد مديونيات متأخرة على العملاء",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(debtorCustomers, key = { it.id }) { customer ->
                            val lastPurchase = lastPurchasesMap[customer.id]

                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.selectCustomerForStatement(customer) }
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = customer.name,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 16.sp
                                            )
                                            if (customer.phone.isNotBlank()) {
                                                Text(
                                                    text = "📞 ${customer.phone}",
                                                    fontSize = 12.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = RedDanger.copy(alpha = 0.12f)
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.End,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = "المبلغ المستحق:",
                                                    fontSize = 10.sp,
                                                    color = RedDanger
                                                )
                                                Text(
                                                    text = FormatUtils.formatMoney(customer.totalDebt, currency),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 15.sp,
                                                    color = RedDanger
                                                )
                                            }
                                        }
                                    }

                                    // Last purchase breakdown
                                    if (lastPurchase != null) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = AmberContainer.copy(alpha = 0.35f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "آخر فاتورة: ${lastPurchase.itemsSummary}",
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    text = FormatUtils.formatMoney(lastPurchase.invoice.totalAmount, currency),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = AmberTertiary
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { viewModel.selectCustomerForStatement(customer) },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.Article, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text("الكشف", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }

                                        if (customer.phone.isNotBlank()) {
                                            OutlinedButton(
                                                onClick = {
                                                    val msg = "مرحبًا بك من محل «${settings?.storeName ?: "الصفا والإيمان"}»، نود تذكيركم بأن إجمالي الرصيد الآجل المتبقي طرفكم هو ${FormatUtils.formatMoney(customer.totalDebt, currency)}."
                                                    val uri = Uri.parse("https://api.whatsapp.com/send?phone=+2${customer.phone}&text=${Uri.encode(msg)}")
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Default.Send, contentDescription = "تذكير", modifier = Modifier.size(15.dp))
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text("واتساب", fontSize = 11.sp)
                                            }
                                        }

                                        Button(
                                            onClick = {
                                                customerForPayment = customer
                                                custPaymentAmount = ""
                                                custPaymentNotes = "سداد دفعة من الحساب الآجل"
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                            modifier = Modifier.weight(1.1f)
                                        ) {
                                            Icon(Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text("سداد", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Suppliers Debts Tab
                if (debtorSuppliers.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.CheckCircleOutline,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(54.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "لا توجد مستحقات آجلة للموردين",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(debtorSuppliers, key = { it.id }) { supplier ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = supplier.name,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 16.sp
                                            )
                                            if (supplier.company.isNotBlank()) {
                                                Text(
                                                    text = "🏢 شركة: ${supplier.company}",
                                                    fontSize = 12.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "المستحق للمورد:",
                                                fontSize = 11.sp,
                                                color = AmberTertiary
                                            )
                                            Text(
                                                text = FormatUtils.formatMoney(supplier.totalDebt, currency),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 16.sp,
                                                color = AmberTertiary
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    Button(
                                        onClick = {
                                            supplierForPayment = supplier
                                            suppPaymentAmount = ""
                                            suppPaymentNotes = "سداد دفعة للمورد"
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = BlueSecondary),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("تسجيل سداد دفعة للمورد", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Customer Payment Dialog
    if (customerForPayment != null) {
        val target = customerForPayment!!
        AlertDialog(
            onDismissRequest = { customerForPayment = null },
            title = { Text("سداد دفعة من العميل: ${target.name}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "المديونية الحالية: ${FormatUtils.formatMoney(target.totalDebt, currency)}",
                        color = RedDanger,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = custPaymentAmount,
                        onValueChange = { custPaymentAmount = it },
                        label = { Text("المبلغ المسدد ($currency) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = custPaymentNotes,
                        onValueChange = { custPaymentNotes = it },
                        label = { Text("ملاحظات") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amount = custPaymentAmount.toDoubleOrNull() ?: 0.0
                        if (amount <= 0) {
                            Toast.makeText(context, "أدخل مبلغًا صحيحًا", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        viewModel.recordCustomerPayment(
                            customerId = target.id,
                            customerName = target.name,
                            amount = amount,
                            notes = custPaymentNotes
                        ) {
                            Toast.makeText(context, "تم تسجيل السداد بنجاح", Toast.LENGTH_SHORT).show()
                            customerForPayment = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("تأكيد السداد")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { customerForPayment = null }) {
                    Text("إلغاء")
                }
            }
        )
    }

    // Supplier Payment Dialog
    if (supplierForPayment != null) {
        val target = supplierForPayment!!
        AlertDialog(
            onDismissRequest = { supplierForPayment = null },
            title = { Text("سداد دفعة للمورد: ${target.name}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "المستحق الحالي: ${FormatUtils.formatMoney(target.totalDebt, currency)}",
                        color = AmberTertiary,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = suppPaymentAmount,
                        onValueChange = { suppPaymentAmount = it },
                        label = { Text("المبلغ المدفوع للمورد ($currency) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = suppPaymentNotes,
                        onValueChange = { suppPaymentNotes = it },
                        label = { Text("ملاحظات") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amount = suppPaymentAmount.toDoubleOrNull() ?: 0.0
                        if (amount <= 0) {
                            Toast.makeText(context, "أدخل مبلغًا صحيحًا", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        viewModel.recordSupplierPayment(
                            supplierId = target.id,
                            supplierName = target.name,
                            amount = amount,
                            notes = suppPaymentNotes
                        ) {
                            Toast.makeText(context, "تم تسجيل سداد المورد بنجاح", Toast.LENGTH_SHORT).show()
                            supplierForPayment = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BlueSecondary)
                ) {
                    Text("تأكيد السداد")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { supplierForPayment = null }) {
                    Text("إلغاء")
                }
            }
        )
    }
}
