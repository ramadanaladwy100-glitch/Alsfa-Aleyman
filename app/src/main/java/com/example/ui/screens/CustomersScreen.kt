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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entities.CustomerEntity
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.StoreTopBar
import com.example.ui.theme.*
import com.example.ui.viewmodel.StoreViewModel
import com.example.utils.FormatUtils

@Composable
fun CustomersScreen(viewModel: StoreViewModel) {
    val context = LocalContext.current
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val lastPurchasesMap by viewModel.customerLastPurchasesMap.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val currency = settings?.currency ?: "ج.م"

    var searchQuery by remember { mutableStateOf("") }
    var customerToEdit by remember { mutableStateOf<CustomerEntity?>(null) }
    var showAddEditDialog by remember { mutableStateOf(false) }
    var customerToDelete by remember { mutableStateOf<CustomerEntity?>(null) }

    // Payment Dialog
    var customerForPayment by remember { mutableStateOf<CustomerEntity?>(null) }
    var paymentAmount by remember { mutableStateOf("") }
    var paymentNotes by remember { mutableStateOf("") }

    val filteredCustomers = remember(customers, searchQuery) {
        customers.filter { c ->
            searchQuery.isBlank() ||
                    c.name.contains(searchQuery, ignoreCase = true) ||
                    c.phone.contains(searchQuery) ||
                    c.address.contains(searchQuery, ignoreCase = true)
        }
    }

    Scaffold(
        topBar = {
            StoreTopBar(
                title = "سجل العملاء",
                subtitle = "إجمالي ${customers.size} عميل مسجل",
                showBackButton = true,
                onBackClick = { viewModel.navigateBack() }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    customerToEdit = null
                    showAddEditDialog = true
                },
                containerColor = BlueSecondary,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.PersonAdd, contentDescription = "إضافة عميل")
                Spacer(modifier = Modifier.width(6.dp))
                Text("إضافة عميل جديد", fontWeight = FontWeight.Bold)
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

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("بحث عن عميل بالاسم أو الهاتف أو العنوان...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = null)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (filteredCustomers.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.PeopleOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "لا يوجد عملاء مطابقون للبحث",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 90.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredCustomers, key = { it.id }) { customer ->
                        val hasDebt = customer.totalDebt > 0
                        val lastPurchase = lastPurchasesMap[customer.id]

                        Card(
                            shape = RoundedCornerShape(16.dp),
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
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = customer.name,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 17.sp
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (hasDebt) RedDanger.copy(alpha = 0.12f) else EmeraldPrimary.copy(alpha = 0.12f)
                                            ) {
                                                Text(
                                                    text = if (hasDebt) "عليه: ${FormatUtils.formatMoney(customer.totalDebt, currency)}" else "خالص الحساب",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                    color = if (hasDebt) RedDanger else EmeraldPrimary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        if (customer.phone.isNotBlank()) {
                                            Text(
                                                text = "📞 ${customer.phone}",
                                                fontSize = 13.sp,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                        if (customer.address.isNotBlank()) {
                                            Text(
                                                text = "📍 ${customer.address}",
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Row {
                                        if (customer.phone.isNotBlank()) {
                                            IconButton(onClick = {
                                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${customer.phone}"))
                                                context.startActivity(intent)
                                            }) {
                                                Icon(Icons.Default.Phone, contentDescription = "اتصال", tint = EmeraldPrimary)
                                            }
                                        }

                                        IconButton(onClick = {
                                            customerToEdit = customer
                                            showAddEditDialog = true
                                        }) {
                                            Icon(Icons.Default.Edit, contentDescription = "تعديل", tint = BlueSecondary)
                                        }

                                        IconButton(onClick = { customerToDelete = customer }) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "حذف", tint = RedDanger)
                                        }
                                    }
                                }

                                // Last Invoice Preview Section (واخد إيه آخر مرة في فاتورة لوحده)
                                if (lastPurchase != null) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = AmberContainer.copy(alpha = 0.35f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ShoppingBag,
                                                    contentDescription = null,
                                                    tint = AmberTertiary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "آخر فاتورة (${lastPurchase.invoice.invoiceNumber}): ${lastPurchase.itemsSummary}",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1
                                                )
                                            }
                                            Text(
                                                text = FormatUtils.formatMoney(lastPurchase.invoice.totalAmount, currency),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = AmberTertiary
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )

                                // Financial Status
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "إجمالي المشتريات: ${FormatUtils.formatMoney(customer.totalPurchases, currency)}",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "المسدد: ${FormatUtils.formatMoney(customer.totalPaid, currency)}",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "المديونية المتبقية:",
                                            fontSize = 12.sp,
                                            color = if (hasDebt) RedDanger else MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = FormatUtils.formatMoney(customer.totalDebt, currency),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp,
                                            color = if (hasDebt) RedDanger else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Action Buttons: Statement + Payment
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { viewModel.selectCustomerForStatement(customer) },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Article, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("كشف الحساب", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }

                                    if (hasDebt) {
                                        Button(
                                            onClick = {
                                                customerForPayment = customer
                                                paymentAmount = ""
                                                paymentNotes = "سداد دفعة نقدية"
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("تسجيل سداد", fontWeight = FontWeight.Bold, fontSize = 12.sp)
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

    // Add / Edit Customer Dialog
    if (showAddEditDialog) {
        val isEditing = customerToEdit != null
        var name by remember { mutableStateOf(customerToEdit?.name ?: "") }
        var phone by remember { mutableStateOf(customerToEdit?.phone ?: "") }
        var address by remember { mutableStateOf(customerToEdit?.address ?: "") }
        var initialDebt by remember { mutableStateOf(customerToEdit?.totalDebt?.toString() ?: "0") }
        var notes by remember { mutableStateOf(customerToEdit?.notes ?: "") }

        AlertDialog(
            onDismissRequest = { showAddEditDialog = false },
            title = {
                Text(
                    text = if (isEditing) "تعديل بيانات عميل" else "إضافة عميل جديد",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("اسم العميل أو المحل *") },
                        placeholder = { Text("مثال: سوبر ماركت الأمانة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("رقم الهاتف") },
                        placeholder = { Text("010xxxxxxxx") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("العنوان / المنطقة") },
                        placeholder = { Text("مثال: شارع التحرير - المحطة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (!isEditing) {
                        OutlinedTextField(
                            value = initialDebt,
                            onValueChange = { initialDebt = it },
                            label = { Text("رصيد مديونية سابقة (إن وجد)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("ملاحظات") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isBlank()) {
                            Toast.makeText(context, "يرجى إدخال اسم العميل", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val debt = initialDebt.toDoubleOrNull() ?: 0.0

                        val cust = CustomerEntity(
                            id = customerToEdit?.id ?: 0L,
                            name = name.trim(),
                            phone = phone.trim(),
                            address = address.trim(),
                            totalPurchases = customerToEdit?.totalPurchases ?: debt,
                            totalPaid = customerToEdit?.totalPaid ?: 0.0,
                            totalDebt = if (isEditing) customerToEdit!!.totalDebt else debt,
                            notes = notes.trim()
                        )

                        viewModel.saveCustomer(cust) {
                            Toast.makeText(context, if (isEditing) "تم تحديث بيانات العميل" else "تمت إضافة العميل بنجاح", Toast.LENGTH_SHORT).show()
                            showAddEditDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BlueSecondary)
                ) {
                    Text("حفظ العميل", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showAddEditDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    // Payment Recording Dialog
    if (customerForPayment != null) {
        val targetCustomer = customerForPayment!!
        AlertDialog(
            onDismissRequest = { customerForPayment = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.AccountBalanceWallet,
                    contentDescription = null,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = "سداد دفعة من العميل",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "العميل: ${targetCustomer.name}",
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "إجمالي المديونية الحالية: ${FormatUtils.formatMoney(targetCustomer.totalDebt, currency)}",
                        color = RedDanger,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = paymentAmount,
                        onValueChange = { paymentAmount = it },
                        label = { Text("المبلغ المسدد ($currency) *") },
                        placeholder = { Text("أدخل المبلغ") },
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
                        if (amount <= 0) {
                            Toast.makeText(context, "يرجى كتابة مبلغ سداد صحيح", Toast.LENGTH_SHORT).show()
                            return@Button
                        }

                        viewModel.recordCustomerPayment(
                            customerId = targetCustomer.id,
                            customerName = targetCustomer.name,
                            amount = amount,
                            notes = paymentNotes
                        ) {
                            Toast.makeText(context, "تم تسجيل سداد مبلغ ${FormatUtils.formatMoney(amount, currency)} بنجاح", Toast.LENGTH_SHORT).show()
                            customerForPayment = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("تأكيد استلام المبلغ", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { customerForPayment = null }) {
                    Text("إلغاء")
                }
            }
        )
    }

    // Delete confirmation
    if (customerToDelete != null) {
        ConfirmDeleteDialog(
            title = "حذف العميل",
            message = "هل أنت متأكد من حذف العميل «${customerToDelete!!.name}» من السجل؟",
            onConfirm = {
                viewModel.deleteCustomer(customerToDelete!!) {
                    Toast.makeText(context, "تم حذف العميل", Toast.LENGTH_SHORT).show()
                    customerToDelete = null
                }
            },
            onDismiss = { customerToDelete = null }
        )
    }
}
