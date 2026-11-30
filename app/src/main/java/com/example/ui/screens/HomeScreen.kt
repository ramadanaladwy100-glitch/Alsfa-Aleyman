package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.DashboardMetricCard
import com.example.ui.components.QuickActionTile
import com.example.ui.components.StoreCalculatorDialog
import com.example.ui.components.StoreTopBar
import com.example.ui.theme.*
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.StoreViewModel
import com.example.utils.FormatUtils

@Composable
fun HomeScreen(viewModel: StoreViewModel) {
    val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val currency = settings?.currency ?: "ج.م"
    val lowStockList by viewModel.lowStockProducts.collectAsStateWithLifecycle()

    var showCalculator by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            StoreTopBar(
                title = settings?.storeName ?: "الصفا والإيمان",
                subtitle = "صاحب المحل: ${settings?.ownerName ?: "فرج عباس قويدح"}",
                showBackButton = false,
                actions = {
                    IconButton(onClick = { showCalculator = true }) {
                        Icon(
                            imageVector = Icons.Default.Calculate,
                            contentDescription = "الآلة الحاسبة الذكية",
                            tint = EmeraldPrimary
                        )
                    }
                    IconButton(onClick = { viewModel.navigateTo(AppScreen.SEARCH) }) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "بحث سريع",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = { viewModel.navigateTo(AppScreen.SETTINGS) }) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "الإعدادات",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = innerPadding.calculateTopPadding() + 12.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // 1. Low Stock Alert Banner
            if (metrics.lowStockCount > 0) {
                item(span = { GridItemSpan(2) }) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = RedContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.navigateTo(AppScreen.INVENTORY) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(RedDanger),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = "تنبيه المخزون",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "تنبيه: أصناف أوشكت على النفاد!",
                                        fontWeight = FontWeight.Bold,
                                        color = OnRedContainer,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = "يوجد ${metrics.lowStockCount} أصناف وصلت للحد الأدنى في المخزن",
                                        color = OnRedContainer.copy(alpha = 0.8f),
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Default.ChevronLeft,
                                contentDescription = "عرض",
                                tint = OnRedContainer
                            )
                        }
                    }
                }
            }

            // 2. Primary Big "بيع جديد" POS Action
            item(span = { GridItemSpan(2) }) {
                Button(
                    onClick = { viewModel.navigateTo(AppScreen.NEW_SALE) },
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShoppingCartCheckout,
                            contentDescription = "بيع جديد",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "إنشاء فاتورة / بيع جديد",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            ),
                            color = Color.White
                        )
                    }
                }
            }

            // 3. Section Title - Dashboard Metrics
            item(span = { GridItemSpan(2) }) {
                Text(
                    text = "لوحة المتابعة اليومية",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            // Metric Cards
            item {
                DashboardMetricCard(
                    title = "مبيعات اليوم",
                    value = FormatUtils.formatMoney(metrics.todaySales, currency),
                    icon = Icons.Default.PointOfSale,
                    gradientColors = listOf(GreenGradientStart, GreenGradientEnd),
                    onClick = { viewModel.navigateTo(AppScreen.SALES_PROFIT) }
                )
            }

            item {
                DashboardMetricCard(
                    title = "أرباح اليوم (الصافي)",
                    value = FormatUtils.formatMoney(metrics.todayNetProfit, currency),
                    icon = Icons.Default.TrendingUp,
                    subtitle = "إجمالي: ${FormatUtils.formatMoney(metrics.todayGrossProfit, currency)}",
                    gradientColors = listOf(AmberGradientStart, AmberGradientEnd),
                    onClick = { viewModel.navigateTo(AppScreen.SALES_PROFIT) }
                )
            }

            item {
                DashboardMetricCard(
                    title = "المبالغ المدفوعة",
                    value = FormatUtils.formatMoney(metrics.todayPaid, currency),
                    icon = Icons.Default.AccountBalanceWallet,
                    gradientColors = listOf(BlueGradientStart, BlueGradientEnd),
                    onClick = { viewModel.navigateTo(AppScreen.INVOICES) }
                )
            }

            item {
                DashboardMetricCard(
                    title = "مبيعات آجلة اليوم",
                    value = FormatUtils.formatMoney(metrics.todayDebtSales, currency),
                    icon = Icons.Default.ReceiptLong,
                    gradientColors = listOf(PurpleGradientStart, PurpleGradientEnd),
                    onClick = { viewModel.navigateTo(AppScreen.DEBTS) }
                )
            }

            item {
                DashboardMetricCard(
                    title = "إجمالي المديونيات",
                    value = FormatUtils.formatMoney(metrics.totalCustomerDebt, currency),
                    icon = Icons.Default.MoneyOff,
                    subtitle = "على العملاء",
                    gradientColors = listOf(RedGradientStart, RedGradientEnd),
                    onClick = { viewModel.navigateTo(AppScreen.DEBTS) }
                )
            }

            item {
                DashboardMetricCard(
                    title = "قيمة المخزن (تكلفة)",
                    value = FormatUtils.formatMoney(metrics.totalInventoryValue, currency),
                    icon = Icons.Default.Inventory2,
                    subtitle = "${metrics.productCount} صنف مسجل",
                    gradientColors = listOf(Color(0xFF334155), Color(0xFF475569)),
                    onClick = { viewModel.navigateTo(AppScreen.INVENTORY) }
                )
            }

            // 4. Section Title - Main Sections
            item(span = { GridItemSpan(2) }) {
                Text(
                    text = "الأقسام والخدمات",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }

            // Quick Actions
            item {
                QuickActionTile(
                    title = "الأصناف والمخزن",
                    icon = Icons.Default.Inventory,
                    badgeText = if (metrics.lowStockCount > 0) "${metrics.lowStockCount} ناقص" else null,
                    backgroundColor = EmeraldContainer.copy(alpha = 0.6f),
                    iconColor = EmeraldPrimary,
                    onClick = { viewModel.navigateTo(AppScreen.INVENTORY) }
                )
            }

            item {
                QuickActionTile(
                    title = "العملاء والكشوفات",
                    icon = Icons.Default.PeopleAlt,
                    badgeText = "${metrics.customerCount}",
                    backgroundColor = BlueContainer.copy(alpha = 0.6f),
                    iconColor = BlueSecondary,
                    onClick = { viewModel.navigateTo(AppScreen.CUSTOMERS) }
                )
            }

            item {
                QuickActionTile(
                    title = "المديونيات",
                    icon = Icons.Default.AccountBalance,
                    badgeText = if (metrics.totalCustomerDebt > 0) FormatUtils.formatMoney(metrics.totalCustomerDebt, "") else null,
                    backgroundColor = RedContainer.copy(alpha = 0.6f),
                    iconColor = RedDanger,
                    onClick = { viewModel.navigateTo(AppScreen.DEBTS) }
                )
            }

            item {
                QuickActionTile(
                    title = "سجل الفواتير",
                    icon = Icons.Default.Receipt,
                    backgroundColor = AmberContainer.copy(alpha = 0.6f),
                    iconColor = AmberTertiary,
                    onClick = { viewModel.navigateTo(AppScreen.INVOICES) }
                )
            }

            item {
                QuickActionTile(
                    title = "المبيعات والأرباح",
                    icon = Icons.Default.QueryStats,
                    backgroundColor = EmeraldContainer.copy(alpha = 0.6f),
                    iconColor = EmeraldPrimary,
                    onClick = { viewModel.navigateTo(AppScreen.SALES_PROFIT) }
                )
            }

            item {
                QuickActionTile(
                    title = "المشتريات والموردين",
                    icon = Icons.Default.LocalShipping,
                    backgroundColor = BlueContainer.copy(alpha = 0.6f),
                    iconColor = BlueSecondary,
                    onClick = { viewModel.navigateTo(AppScreen.PURCHASES) }
                )
            }

            item {
                QuickActionTile(
                    title = "المصروفات اليومية",
                    icon = Icons.Default.Payments,
                    backgroundColor = AmberContainer.copy(alpha = 0.6f),
                    iconColor = AmberTertiary,
                    onClick = { viewModel.navigateTo(AppScreen.EXPENSES) }
                )
            }

            item {
                QuickActionTile(
                    title = "المرتجعات",
                    icon = Icons.Default.AssignmentReturn,
                    backgroundColor = Color(0xFFF1F5F9),
                    iconColor = Color(0xFF64748B),
                    onClick = { viewModel.navigateTo(AppScreen.RETURNS) }
                )
            }

            item {
                QuickActionTile(
                    title = "التقارير والإحصائيات",
                    icon = Icons.Default.BarChart,
                    backgroundColor = BlueContainer.copy(alpha = 0.6f),
                    iconColor = BlueSecondary,
                    onClick = { viewModel.navigateTo(AppScreen.REPORTS) }
                )
            }

            item {
                QuickActionTile(
                    title = "الآلة الحاسبة الذكية",
                    icon = Icons.Default.Calculate,
                    backgroundColor = EmeraldContainer.copy(alpha = 0.6f),
                    iconColor = EmeraldPrimary,
                    onClick = { showCalculator = true }
                )
            }

            item {
                QuickActionTile(
                    title = "الإعدادات والأمان",
                    icon = Icons.Default.Tune,
                    backgroundColor = Color(0xFFF1F5F9),
                    iconColor = Color(0xFF475569),
                    onClick = { viewModel.navigateTo(AppScreen.SETTINGS) }
                )
            }
        }
    }

    if (showCalculator) {
        StoreCalculatorDialog(
            currency = currency,
            onDismiss = { showCalculator = false }
        )
    }
}
