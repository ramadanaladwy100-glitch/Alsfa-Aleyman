package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entities.ExpenseEntity
import com.example.ui.components.DashboardMetricCard
import com.example.ui.components.StoreCalculatorDialog
import com.example.ui.components.StoreTopBar
import com.example.ui.theme.*
import com.example.ui.viewmodel.StoreViewModel
import com.example.utils.FormatUtils

@Composable
fun ExpensesScreen(viewModel: StoreViewModel) {
    val context = LocalContext.current
    val expenses by viewModel.expenses.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val currency = settings?.currency ?: "ج.م"

    var showAddExpenseDialog by remember { mutableStateOf(false) }
    var showCalculatorDialog by remember { mutableStateOf(false) }
    var calculatorTargetField by remember { mutableStateOf<String?>(null) } // "AMOUNT" or "GENERAL"
    var calcAmountCallback by remember { mutableStateOf<(Double) -> Unit>({}) }

    val todayStart = FormatUtils.getStartOfDay()
    val todayEnd = FormatUtils.getEndOfDay()
    val todayExpensesTotal = expenses.filter { it.date in todayStart..todayEnd }.sumOf { it.amount }
    val allExpensesTotal = expenses.sumOf { it.amount }

    Scaffold(
        topBar = {
            StoreTopBar(
                title = "المصروفات والعهد اليومية",
                subtitle = "تسجيل مصاريف المحل والتشغيل",
                showBackButton = true,
                onBackClick = { viewModel.navigateBack() },
                actions = {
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
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddExpenseDialog = true },
                containerColor = AmberTertiary,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.AddCircle, contentDescription = "إضافة مصروف")
                Spacer(modifier = Modifier.width(6.dp))
                Text("تسجيل مصروف جديد", fontWeight = FontWeight.Bold)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // Expense Summary Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DashboardMetricCard(
                    title = "مصروفات اليوم",
                    value = FormatUtils.formatMoney(todayExpensesTotal, currency),
                    icon = Icons.Default.Payments,
                    gradientColors = listOf(AmberGradientStart, AmberGradientEnd),
                    modifier = Modifier.weight(1f)
                )

                DashboardMetricCard(
                    title = "إجمالي المصروفات",
                    value = FormatUtils.formatMoney(allExpensesTotal, currency),
                    icon = Icons.Default.ReceiptLong,
                    subtitle = "${expenses.size} معاملة",
                    gradientColors = listOf(Color(0xFF475569), Color(0xFF64748B)),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (expenses.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Paid,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "لا توجد مصروفات مسجلة",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 90.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(expenses, key = { it.id }) { expense ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(14.dp)
                                    .fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = expense.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = AmberContainer
                                        ) {
                                            Text(
                                                text = expense.category,
                                                color = OnAmberContainer,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = FormatUtils.formatDate(expense.date),
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (expense.notes.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = expense.notes,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = FormatUtils.formatMoney(expense.amount, currency),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = AmberTertiary
                                    )
                                    IconButton(onClick = { viewModel.deleteExpense(expense) }) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "حذف",
                                            tint = RedDanger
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

    // Add Expense Dialog
    if (showAddExpenseDialog) {
        var title by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("كهرباء وفواتير") }
        var amountStr by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }

        val categories = listOf("كهرباء وفواتير", "إيجار المحل", "مرتبات عمالة", "صيانة", "نقل وشحن", "بوفيه ونظافة", "أخرى")

        AlertDialog(
            onDismissRequest = { showAddExpenseDialog = false },
            title = {
                Text(
                    text = "تسجيل مصروف جديد",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("بيان المصروف *") },
                            placeholder = { Text("مثال: فاتورة الكهرباء لشهر أغسطس") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        Text("التصنيف:", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(categories) { cat ->
                                FilterChip(
                                    selected = category == cat,
                                    onClick = { category = cat },
                                    label = { Text(cat) }
                                )
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = amountStr,
                            onValueChange = { amountStr = it },
                            label = { Text("المبلغ ($currency) *") },
                            placeholder = { Text("أدخل المبلغ") },
                            trailingIcon = {
                                IconButton(onClick = {
                                    calculatorTargetField = "AMOUNT"
                                    calcAmountCallback = { result ->
                                        amountStr = if (result % 1.0 == 0.0) result.toLong().toString() else result.toString()
                                    }
                                    showCalculatorDialog = true
                                }) {
                                    Icon(Icons.Default.Calculate, contentDescription = "حاسبة", tint = AmberTertiary, modifier = Modifier.size(20.dp))
                                }
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("ملاحظات إضافية") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amount = amountStr.toDoubleOrNull() ?: 0.0
                        if (title.isBlank() || amount <= 0) {
                            Toast.makeText(context, "يرجى كتابة بيان المصروف والمبلغ بشكل صحيح", Toast.LENGTH_SHORT).show()
                            return@Button
                        }

                        val expense = ExpenseEntity(
                            title = title.trim(),
                            category = category,
                            amount = amount,
                            date = System.currentTimeMillis(),
                            notes = notes.trim()
                        )

                        viewModel.recordExpense(expense) {
                            Toast.makeText(context, "تم تسجيل المصروف بنجاح", Toast.LENGTH_SHORT).show()
                            showAddExpenseDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AmberTertiary)
                ) {
                    Text("حفظ المصروف", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showAddExpenseDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    if (showCalculatorDialog) {
        StoreCalculatorDialog(
            initialValue = 0.0,
            title = if (calculatorTargetField == "AMOUNT") "حاسبة قيمة المصروف" else "الآلة الحاسبة الذكية",
            currency = currency,
            onDismiss = {
                showCalculatorDialog = false
                calculatorTargetField = null
            },
            onUseResult = { result ->
                if (calculatorTargetField == "AMOUNT") {
                    calcAmountCallback(result)
                }
            }
        )
    }
}
