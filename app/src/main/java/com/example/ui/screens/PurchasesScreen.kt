package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import com.example.data.local.entities.PurchaseEntity
import com.example.ui.components.StoreCalculatorDialog
import com.example.ui.components.StoreTopBar
import com.example.ui.theme.*
import com.example.ui.viewmodel.StoreViewModel
import com.example.utils.FormatUtils

@Composable
fun PurchasesScreen(viewModel: StoreViewModel) {
    val context = LocalContext.current
    val purchases by viewModel.purchases.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val suppliers by viewModel.suppliers.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val currency = settings?.currency ?: "ج.م"

    var showAddPurchaseDialog by remember { mutableStateOf(false) }
    var showCalculatorDialog by remember { mutableStateOf(false) }
    var calculatorTargetField by remember { mutableStateOf<String?>(null) } // "QUANTITY", "BUY_PRICE", "PAID", "GENERAL"
    var calcQuantityCallback by remember { mutableStateOf<(Double) -> Unit>({}) }
    var calcPriceCallback by remember { mutableStateOf<(Double) -> Unit>({}) }
    var calcPaidCallback by remember { mutableStateOf<(Double) -> Unit>({}) }

    Scaffold(
        topBar = {
            StoreTopBar(
                title = "سجل المشتريات والتوريدات",
                subtitle = "إجمالي ${purchases.size} عملية شراء",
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
                onClick = { showAddPurchaseDialog = true },
                containerColor = BlueSecondary,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.AddShoppingCart, contentDescription = "فاتورة شراء جديدة")
                Spacer(modifier = Modifier.width(6.dp))
                Text("تسجيل فاتورة شراء جديدة", fontWeight = FontWeight.Bold)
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

            if (purchases.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.LocalShipping,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "لا توجد عمليات شراء مسجلة بعد",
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
                    items(purchases, key = { it.id }) { purchase ->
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
                                            text = purchase.productName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp
                                        )
                                        Text(
                                            text = "المورد: ${purchase.supplierName}",
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = FormatUtils.formatDate(purchase.date),
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = FormatUtils.formatMoney(purchase.totalAmount, currency),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "الكمية المشتراة: ${FormatUtils.formatQuantity(purchase.quantity, "")} × ${FormatUtils.formatMoney(purchase.buyPrice, currency)}",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    if (purchase.remainingAmount > 0) {
                                        Text(
                                            text = "آجل للمورد: ${FormatUtils.formatMoney(purchase.remainingAmount, currency)}",
                                            fontSize = 12.sp,
                                            color = AmberTertiary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    } else {
                                        Text(
                                            text = "مدفوع بالكامل",
                                            fontSize = 12.sp,
                                            color = EmeraldPrimary,
                                            fontWeight = FontWeight.Bold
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

    // Add Purchase Dialog
    if (showAddPurchaseDialog) {
        var supplierName by remember { mutableStateOf("") }
        var productName by remember { mutableStateOf("") }
        var quantityStr by remember { mutableStateOf("") }
        var buyPriceStr by remember { mutableStateOf("") }
        var paidStr by remember { mutableStateOf("") }
        var isPaidInFull by remember { mutableStateOf(true) }

        val quantity = quantityStr.toDoubleOrNull() ?: 0.0
        val buyPrice = buyPriceStr.toDoubleOrNull() ?: 0.0
        val total = quantity * buyPrice
        val paid = if (isPaidInFull) total else (paidStr.toDoubleOrNull() ?: 0.0)
        val remaining = (total - paid).coerceAtLeast(0.0)

        AlertDialog(
            onDismissRequest = { showAddPurchaseDialog = false },
            title = {
                Text(
                    text = "تسجيل فاتورة شراء بضاعة",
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
                            value = supplierName,
                            onValueChange = { supplierName = it },
                            label = { Text("اسم المورد أو الشركة *") },
                            placeholder = { Text("مثال: شركة جهينة") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = productName,
                            onValueChange = { productName = it },
                            label = { Text("اسم الصنف المشتَرى *") },
                            placeholder = { Text("مثال: لبن جهينة 1 لتر") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = quantityStr,
                                onValueChange = { quantityStr = it },
                                label = { Text("الكمية *") },
                                trailingIcon = {
                                    IconButton(onClick = {
                                        calculatorTargetField = "QUANTITY"
                                        calcQuantityCallback = { result ->
                                            quantityStr = if (result % 1.0 == 0.0) result.toLong().toString() else result.toString()
                                        }
                                        showCalculatorDialog = true
                                    }) {
                                        Icon(Icons.Default.Calculate, contentDescription = "حاسبة", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                    }
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = buyPriceStr,
                                onValueChange = { buyPriceStr = it },
                                label = { Text("سعر الشراء للوحدة *") },
                                trailingIcon = {
                                    IconButton(onClick = {
                                        calculatorTargetField = "BUY_PRICE"
                                        calcPriceCallback = { result ->
                                            buyPriceStr = if (result % 1.0 == 0.0) result.toLong().toString() else result.toString()
                                        }
                                        showCalculatorDialog = true
                                    }) {
                                        Icon(Icons.Default.Calculate, contentDescription = "حاسبة", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                    }
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = BlueContainer.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "إجمالي الفاتورة: ${FormatUtils.formatMoney(total, currency)}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = OnBlueContainer
                                )
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isPaidInFull,
                                onCheckedChange = { isPaidInFull = it }
                            )
                            Text("تم الدفع للمورد بالكامل كاش", fontWeight = FontWeight.Medium)
                        }
                    }

                    if (!isPaidInFull) {
                        item {
                            OutlinedTextField(
                                value = paidStr,
                                onValueChange = { paidStr = it },
                                label = { Text("المبلغ المسدد الآن ($currency)") },
                                trailingIcon = {
                                    IconButton(onClick = {
                                        calculatorTargetField = "PAID"
                                        calcPaidCallback = { result ->
                                            paidStr = if (result % 1.0 == 0.0) result.toLong().toString() else result.toString()
                                        }
                                        showCalculatorDialog = true
                                    }) {
                                        Icon(Icons.Default.Calculate, contentDescription = "حاسبة", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                    }
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        item {
                            Text(
                                text = "المبلغ المتبقي دين للمورد: ${FormatUtils.formatMoney(remaining, currency)}",
                                color = AmberTertiary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (supplierName.isBlank() || productName.isBlank() || quantity <= 0 || buyPrice <= 0) {
                            Toast.makeText(context, "يرجى إكمال جميع الحقول المطلوبة", Toast.LENGTH_SHORT).show()
                            return@Button
                        }

                        val purchase = PurchaseEntity(
                            supplierName = supplierName.trim(),
                            productName = productName.trim(),
                            quantity = quantity,
                            buyPrice = buyPrice,
                            totalAmount = total,
                            paidAmount = paid,
                            remainingAmount = remaining,
                            date = System.currentTimeMillis()
                        )

                        viewModel.recordPurchase(purchase) {
                            Toast.makeText(context, "تم حفظ عملية الشراء وزيادة المخزون بنجاح", Toast.LENGTH_SHORT).show()
                            showAddPurchaseDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BlueSecondary)
                ) {
                    Text("حفظ وزيادة المخزن", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showAddPurchaseDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    if (showCalculatorDialog) {
        StoreCalculatorDialog(
            initialValue = 0.0,
            title = when (calculatorTargetField) {
                "QUANTITY" -> "حاسبة الكمية"
                "BUY_PRICE" -> "حاسبة سعر الشراء"
                "PAID" -> "حاسبة المبلغ المسدد"
                else -> "الآلة الحاسبة الذكية"
            },
            currency = currency,
            onDismiss = {
                showCalculatorDialog = false
                calculatorTargetField = null
            },
            onUseResult = { result ->
                when (calculatorTargetField) {
                    "QUANTITY" -> calcQuantityCallback(result)
                    "BUY_PRICE" -> calcPriceCallback(result)
                    "PAID" -> calcPaidCallback(result)
                }
            }
        )
    }
}
