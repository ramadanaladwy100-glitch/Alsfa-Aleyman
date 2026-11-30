package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.DashboardMetricCard
import com.example.ui.components.StoreTopBar
import com.example.ui.theme.*
import com.example.ui.viewmodel.StoreViewModel
import com.example.utils.FormatUtils

@Composable
fun ReportsScreen(viewModel: StoreViewModel) {
    val products by viewModel.products.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val invoices by viewModel.invoices.collectAsStateWithLifecycle()
    val expenses by viewModel.expenses.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val currency = settings?.currency ?: "ج.م"

    val totalLifetimeSales = invoices.sumOf { it.totalAmount }
    val totalLifetimeGrossProfit = invoices.sumOf { it.totalProfit }
    val totalLifetimeExpenses = expenses.sumOf { it.amount }
    val totalLifetimeNetProfit = totalLifetimeGrossProfit - totalLifetimeExpenses

    val totalInventoryCost = products.sumOf { it.stockQuantity * it.buyPrice }
    val totalInventorySaleVal = products.sumOf { it.stockQuantity * it.sellPrice }
    val expectedInventoryProfit = totalInventorySaleVal - totalInventoryCost

    val topCustomers = remember(customers) {
        customers.sortedByDescending { it.totalPurchases }.take(5)
    }

    val lowStockCount = products.count { it.stockQuantity <= it.minStockAlert }

    Scaffold(
        topBar = {
            StoreTopBar(
                title = "التقارير والإحصائيات الشاملة",
                subtitle = "لوحة تحليل الأداء والنمو",
                showBackButton = true,
                onBackClick = { viewModel.navigateBack() }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = innerPadding.calculateTopPadding() + 12.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // 1. Lifetime Business Overview
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "ملخص الأعمال الشامل",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("إجمالي المبيعات الكلية:", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(FormatUtils.formatMoney(totalLifetimeSales, currency), fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("صافي الأرباح الكلية:", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                FormatUtils.formatMoney(totalLifetimeNetProfit, currency),
                                fontWeight = FontWeight.Bold,
                                color = EmeraldPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("إجمالي المصروفات الكلية:", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(FormatUtils.formatMoney(totalLifetimeExpenses, currency), fontWeight = FontWeight.Bold, color = RedDanger)
                        }
                    }
                }
            }

            // 2. Inventory Valuation Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "تقييم المخزن والبضاعة الحالية",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("قيمة البضاعة بسعر التكلفة:", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(FormatUtils.formatMoney(totalInventoryCost, currency), fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("قيمة البضاعة بسعر البيع (المتوقع):", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(FormatUtils.formatMoney(totalInventorySaleVal, currency), fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("الربح المتوقع عند بيع المخزن:", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                FormatUtils.formatMoney(expectedInventoryProfit, currency),
                                fontWeight = FontWeight.Bold,
                                color = AmberTertiary
                            )
                        }
                    }
                }
            }

            // 3. Top Customers
            item {
                Text(
                    text = "كبار العملاء (الأعلى مشتريات)",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (topCustomers.isEmpty()) {
                item {
                    Text(
                        text = "لا توجد بيانات عملاء كافية بعد",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp
                    )
                }
            } else {
                val maxPurchase = (topCustomers.firstOrNull()?.totalPurchases ?: 1.0).coerceAtLeast(1.0)
                items(topCustomers, key = { it.id }) { c ->
                    val ratio = (c.totalPurchases / maxPurchase).toFloat().coerceIn(0.05f, 1f)

                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = c.name, fontWeight = FontWeight.Bold)
                                Text(
                                    text = FormatUtils.formatMoney(c.totalPurchases, currency),
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            // Progress bar
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(ratio)
                                        .fillMaxHeight()
                                        .background(BlueSecondary)
                                )
                            }
                        }
                    }
                }
            }

            // 4. Low stock summary
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (lowStockCount > 0) RedContainer else EmeraldContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (lowStockCount > 0) "يوجد $lowStockCount أصناف وصلت لحد إعادة الطلب" else "حالة المخزون ممتازة ولا توجد نواقص حرجة",
                            fontWeight = FontWeight.Bold,
                            color = if (lowStockCount > 0) OnRedContainer else OnEmeraldContainer
                        )
                    }
                }
            }
        }
    }
}
