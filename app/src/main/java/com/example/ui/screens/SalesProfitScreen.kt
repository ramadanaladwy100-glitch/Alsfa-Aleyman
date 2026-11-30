package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.DashboardMetricCard
import com.example.ui.components.StoreTopBar
import com.example.ui.theme.*
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.StoreViewModel
import com.example.utils.FormatUtils
import java.util.Calendar

@Composable
fun SalesProfitScreen(viewModel: StoreViewModel) {
    val invoices by viewModel.invoices.collectAsStateWithLifecycle()
    val expenses by viewModel.expenses.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val currency = settings?.currency ?: "ج.م"

    var selectedPeriod by remember { mutableStateOf("اليوم") } // "اليوم", "أمس", "هذا الأسبوع", "هذا الشهر", "الكل"

    val (startTime, endTime) = remember(selectedPeriod) {
        val now = Calendar.getInstance()
        when (selectedPeriod) {
            "اليوم" -> Pair(FormatUtils.getStartOfDay(), FormatUtils.getEndOfDay())
            "أمس" -> {
                val cal = Calendar.getInstance()
                cal.add(Calendar.DAY_OF_YEAR, -1)
                val s = cal.apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
                val e = cal.apply { set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999) }.timeInMillis
                Pair(s, e)
            }
            "هذا الأسبوع" -> {
                val cal = Calendar.getInstance()
                cal.add(Calendar.DAY_OF_YEAR, -7)
                Pair(cal.timeInMillis, System.currentTimeMillis())
            }
            "هذا الشهر" -> {
                val cal = Calendar.getInstance().apply {
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                Pair(cal.timeInMillis, System.currentTimeMillis())
            }
            else -> Pair(0L, Long.MAX_VALUE)
        }
    }

    val periodInvoices = remember(invoices, startTime, endTime) {
        invoices.filter { it.date in startTime..endTime }
    }

    val periodExpenses = remember(expenses, startTime, endTime) {
        expenses.filter { it.date in startTime..endTime }
    }

    val totalSales = periodInvoices.sumOf { it.totalAmount }
    val totalCost = periodInvoices.sumOf { it.totalCost }
    val grossProfit = periodInvoices.sumOf { it.totalProfit }
    val totalExpenses = periodExpenses.sumOf { it.amount }
    val netProfit = grossProfit - totalExpenses
    val totalPaid = periodInvoices.sumOf { it.paidAmount }
    val totalDebt = periodInvoices.sumOf { it.remainingAmount }

    Scaffold(
        topBar = {
            StoreTopBar(
                title = "تحليل المبيعات والأرباح",
                subtitle = "تقرير مالي مفصل",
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
            // Period Filter Chips
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(listOf("اليوم", "أمس", "هذا الأسبوع", "هذا الشهر", "الكل")) { period ->
                        FilterChip(
                            selected = selectedPeriod == period,
                            onClick = { selectedPeriod = period },
                            label = { Text(period, fontWeight = FontWeight.Bold) }
                        )
                    }
                }
            }

            // High-level Financial Health Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "صافي الأرباح الحقيقية ($selectedPeriod)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Text(
                            text = FormatUtils.formatMoney(netProfit, currency),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 28.sp
                            ),
                            color = if (netProfit >= 0) EmeraldPrimary else RedDanger
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("إجمالي المبيعات:", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(FormatUtils.formatMoney(totalSales, currency), fontWeight = FontWeight.Bold)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("تكلفة البضاعة المباعة:", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(FormatUtils.formatMoney(totalCost, currency), fontWeight = FontWeight.Bold)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("الربح التجاري (قبل المصروفات):", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(FormatUtils.formatMoney(grossProfit, currency), fontWeight = FontWeight.Bold, color = AmberTertiary)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("إجمالي المصروفات والتشغيل:", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("- ${FormatUtils.formatMoney(totalExpenses, currency)}", fontWeight = FontWeight.Bold, color = RedDanger)
                        }
                    }
                }
            }

            // Visual Metric Breakdown Grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardMetricCard(
                        title = "المحصل كاش",
                        value = FormatUtils.formatMoney(totalPaid, currency),
                        icon = Icons.Default.AccountBalanceWallet,
                        gradientColors = listOf(GreenGradientStart, GreenGradientEnd),
                        modifier = Modifier.weight(1f)
                    )

                    DashboardMetricCard(
                        title = "المبيعات الآجلة",
                        value = FormatUtils.formatMoney(totalDebt, currency),
                        icon = Icons.Default.MoneyOff,
                        gradientColors = listOf(PurpleGradientStart, PurpleGradientEnd),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Invoices Count and List Section
            item {
                Text(
                    text = "فواتير الفترة المحددة (${periodInvoices.size} فاتورة)",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (periodInvoices.isEmpty()) {
                item {
                    Text(
                        text = "لا توجد فواتير بيع مسجلة خلال $selectedPeriod",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp
                    )
                }
            } else {
                items(periodInvoices, key = { it.id }) { inv ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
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
                                Text(
                                    text = "${inv.invoiceNumber} - ${inv.customerName}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "الربح: ${FormatUtils.formatMoney(inv.totalProfit, currency)}",
                                    fontSize = 12.sp,
                                    color = AmberTertiary,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = FormatUtils.formatMoney(inv.totalAmount, currency),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = FormatUtils.formatDate(inv.date),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
