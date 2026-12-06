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
import com.example.data.local.entities.ProductReturnEntity
import com.example.ui.components.StoreTopBar
import com.example.ui.theme.*
import com.example.ui.viewmodel.StoreViewModel
import com.example.utils.ArabicText
import com.example.utils.FormatUtils

@Composable
fun ReturnsScreen(viewModel: StoreViewModel) {
    val context = LocalContext.current
    val returns by viewModel.returns.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val currency = settings?.currency ?: "ج.م"

    var showAddReturnDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            StoreTopBar(
                title = "إدارة المرتجعات",
                subtitle = "إجمالي ${returns.size} عملية إرجاع",
                showBackButton = true,
                onBackClick = { viewModel.navigateBack() }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddReturnDialog = true },
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.AssignmentReturn, contentDescription = "تسجيل مرتجع")
                Spacer(modifier = Modifier.width(6.dp))
                Text("تسجيل عملية إرجاع جديدة", fontWeight = FontWeight.Bold)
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

            if (returns.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.AssignmentReturn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "لا توجد عمليات إرجاع مسجلة",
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
                    items(returns, key = { it.id }) { item ->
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
                                            text = item.productName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp
                                        )
                                        Text(
                                            text = "العميل: ${item.partyName}",
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = FormatUtils.formatDate(item.date),
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = FormatUtils.formatMoney(item.totalAmount, currency),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp,
                                            color = RedDanger
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "الكمية المرتجعة: ${FormatUtils.formatQuantity(item.quantity, "")} × ${FormatUtils.formatMoney(item.unitPrice, currency)}",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    if (item.reason.isNotBlank()) {
                                        Text(
                                            text = "السبب: ${item.reason}",
                                            fontSize = 12.sp,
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
    }

    // Add Return Dialog
    if (showAddReturnDialog) {
        var customerName by remember { mutableStateOf("") }
        var productName by remember { mutableStateOf("") }
        var selectedProdId by remember { mutableStateOf(0L) }
        var quantityStr by remember { mutableStateOf("") }
        var unitPriceStr by remember { mutableStateOf("") }
        var reason by remember { mutableStateOf("") }

        val quantity = quantityStr.toDoubleOrNull() ?: 0.0
        val unitPrice = unitPriceStr.toDoubleOrNull() ?: 0.0
        val totalRefund = quantity * unitPrice

        AlertDialog(
            onDismissRequest = { showAddReturnDialog = false },
            title = {
                Text(
                    text = "تسجيل مرتجع من عميل",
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
                            value = customerName,
                            onValueChange = { customerName = it },
                            label = { Text("اسم العميل *") },
                            placeholder = { Text("مثال: عميل نقدي أو اسم العميل") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = productName,
                            onValueChange = { productName = it },
                            label = { Text("اسم الصنف المرتجع *") },
                            placeholder = { Text("أدخل اسم الصنف") },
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
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = unitPriceStr,
                                onValueChange = { unitPriceStr = it },
                                label = { Text("سعر الوحدة *") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = RedContainer.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "إجمالي قيمة المرتجع: ${FormatUtils.formatMoney(totalRefund, currency)}",
                                fontWeight = FontWeight.Bold,
                                color = OnRedContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = reason,
                            onValueChange = { reason = it },
                            label = { Text("سبب الإرجاع (اختياري)") },
                            placeholder = { Text("مثال: صنف تالف / زيادة بالطلب") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (customerName.isBlank() || productName.isBlank() || quantity <= 0 || unitPrice <= 0) {
                            Toast.makeText(context, "يرجى ملء كافة الحقول المطلوبة", Toast.LENGTH_SHORT).show()
                            return@Button
                        }

                        val matchedProd = products.find { ArabicText.matches(productName, it.name, it.barcode) }

                        val returnItem = ProductReturnEntity(
                            returnType = "CUSTOMER",
                            partyName = customerName.trim(),
                            productId = matchedProd?.id ?: 0L,
                            productName = productName.trim(),
                            unit = matchedProd?.unit ?: "قطعة",
                            quantity = quantity,
                            unitPrice = unitPrice,
                            totalAmount = totalRefund,
                            reason = reason.trim(),
                            date = System.currentTimeMillis()
                        )

                        viewModel.recordReturn(returnItem) {
                            Toast.makeText(context, "تم تسجيل المرتجع واستعادة الكمية للمخزن", Toast.LENGTH_SHORT).show()
                            showAddReturnDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Text("تأكيد وحفظ المرتجع", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showAddReturnDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }
}
