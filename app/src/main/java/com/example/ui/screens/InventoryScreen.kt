package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entities.ProductEntity
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.StoreCalculatorDialog
import com.example.ui.components.StoreTopBar
import com.example.ui.theme.*
import com.example.ui.viewmodel.StoreViewModel
import com.example.utils.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryScreen(viewModel: StoreViewModel) {
    val context = LocalContext.current
    val products by viewModel.products.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val currency = settings?.currency ?: "ج.م"

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("الكل") }
    var showOnlyLowStock by remember { mutableStateOf(false) }

    var productToEdit by remember { mutableStateOf<ProductEntity?>(null) }
    var showAddEditDialog by remember { mutableStateOf(false) }
    var productToDelete by remember { mutableStateOf<ProductEntity?>(null) }
    var showCalculatorDialog by remember { mutableStateOf(false) }
    var calculatorTargetField by remember { mutableStateOf<String?>(null) } // "BUY_PRICE", "SELL_PRICE", "STOCK", "GENERAL"
    var calcBuyPriceCallback by remember { mutableStateOf<(Double) -> Unit>({}) }
    var calcSellPriceCallback by remember { mutableStateOf<(Double) -> Unit>({}) }
    var calcStockCallback by remember { mutableStateOf<(Double) -> Unit>({}) }

    val categories = listOf("الكل", "مواد غذائية", "مشروبات", "سناكس", "منظفات", "أخرى")

    val filteredProducts = remember(products, searchQuery, selectedCategory, showOnlyLowStock) {
        products.filter { p ->
            val matchQuery = searchQuery.isBlank() ||
                    p.name.contains(searchQuery, ignoreCase = true) ||
                    p.barcode.contains(searchQuery, ignoreCase = true) ||
                    p.supplierName.contains(searchQuery, ignoreCase = true)
            val matchCat = selectedCategory == "الكل" || p.category == selectedCategory
            val matchLow = !showOnlyLowStock || (p.stockQuantity <= p.minStockAlert)
            matchQuery && matchCat && matchLow
        }
    }

    val lowStockCount = products.count { it.stockQuantity <= it.minStockAlert }

    Scaffold(
        topBar = {
            StoreTopBar(
                title = "إدارة الأصناف والمخزن",
                subtitle = "إجمالي ${products.size} صنف بالمخزن",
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
                onClick = {
                    productToEdit = null
                    showAddEditDialog = true
                },
                containerColor = EmeraldPrimary,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "إضافة صنف")
                Spacer(modifier = Modifier.width(6.dp))
                Text("إضافة صنف جديد", fontWeight = FontWeight.Bold)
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
                placeholder = { Text("بحث عن صنف بالاسم، الباركود، المورد...") },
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

            Spacer(modifier = Modifier.height(10.dp))

            // Categories Row & Low Stock Filter
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (lowStockCount > 0) {
                    item {
                        FilterChip(
                            selected = showOnlyLowStock,
                            onClick = { showOnlyLowStock = !showOnlyLowStock },
                            label = { Text("⚠️ النواقص ($lowStockCount)", color = if (showOnlyLowStock) Color.White else RedDanger) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RedDanger
                            )
                        )
                    }
                }

                items(categories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat && !showOnlyLowStock,
                        onClick = {
                            selectedCategory = cat
                            showOnlyLowStock = false
                        },
                        label = { Text(cat) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (filteredProducts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Inventory2,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "لا توجد أصناف مطابقة للبحث",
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
                    items(filteredProducts, key = { it.id }) { product ->
                        val isLowStock = product.stockQuantity <= product.minStockAlert

                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isLowStock) RedContainer.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surface
                            ),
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
                                            text = product.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (product.barcode.isNotBlank()) {
                                            Text(
                                                text = "باركود: ${product.barcode}",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Row {
                                        IconButton(onClick = {
                                            productToEdit = product
                                            showAddEditDialog = true
                                        }) {
                                            Icon(Icons.Default.Edit, contentDescription = "تعديل", tint = BlueSecondary)
                                        }
                                        IconButton(onClick = { productToDelete = product }) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "حذف", tint = RedDanger)
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "سعر البيع: ${FormatUtils.formatMoney(product.sellPrice, currency)} / ${product.unit}",
                                            fontWeight = FontWeight.Bold,
                                            color = EmeraldPrimary,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = "سعر الشراء: ${FormatUtils.formatMoney(product.buyPrice, currency)} | الربح: ${FormatUtils.formatMoney(product.sellPrice - product.buyPrice, currency)}",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    // Stock quantity badge
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isLowStock) RedContainer else EmeraldContainer
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = FormatUtils.formatQuantity(product.stockQuantity, product.unit),
                                                fontWeight = FontWeight.Bold,
                                                color = if (isLowStock) OnRedContainer else OnEmeraldContainer,
                                                fontSize = 13.sp
                                            )
                                            if (isLowStock) {
                                                Text(
                                                    text = "المخزون منخفض!",
                                                    color = RedDanger,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }

                                // Quick adjust row (+1, +5, -1)
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "تعديل سريع:",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    FilledTonalButton(
                                        onClick = { viewModel.adjustStock(product.id, -1.0) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.height(30.dp)
                                    ) {
                                        Text("-1")
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    FilledTonalButton(
                                        onClick = { viewModel.adjustStock(product.id, 1.0) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.height(30.dp)
                                    ) {
                                        Text("+1")
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    FilledTonalButton(
                                        onClick = { viewModel.adjustStock(product.id, 5.0) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.height(30.dp)
                                    ) {
                                        Text("+5")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Add / Edit Product Dialog
    if (showAddEditDialog) {
        val isEditing = productToEdit != null
        var name by remember { mutableStateOf(productToEdit?.name ?: "") }
        var unit by remember { mutableStateOf(productToEdit?.unit ?: "كرتونة") }
        var buyPrice by remember { mutableStateOf(productToEdit?.buyPrice?.toString() ?: "") }
        var sellPrice by remember { mutableStateOf(productToEdit?.sellPrice?.toString() ?: "") }
        var stock by remember { mutableStateOf(productToEdit?.stockQuantity?.toString() ?: "10") }
        var minStock by remember { mutableStateOf(productToEdit?.minStockAlert?.toString() ?: "5") }
        var supplier by remember { mutableStateOf(productToEdit?.supplierName ?: "") }
        var barcode by remember { mutableStateOf(productToEdit?.barcode ?: "") }
        var category by remember { mutableStateOf(productToEdit?.category ?: "مواد غذائية") }
        var notes by remember { mutableStateOf(productToEdit?.notes ?: "") }

        val unitOptions = listOf("كرتونة", "باكتة", "شيكارة", "علبة", "كيلو", "قطعة", "زجاجة", "كيس", "دستة")

        AlertDialog(
            onDismissRequest = { showAddEditDialog = false },
            title = {
                Text(
                    text = if (isEditing) "تعديل صنف" else "إضافة صنف جديد",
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
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("اسم الصنف *") },
                            placeholder = { Text("مثال: سكر أبيض معبأ 10 كجم") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        Text("الوحدة:", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(unitOptions) { u ->
                                FilterChip(
                                    selected = unit == u,
                                    onClick = { unit = u },
                                    label = { Text(u) }
                                )
                            }
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = buyPrice,
                                onValueChange = { buyPrice = it },
                                label = { Text("سعر الشراء *") },
                                trailingIcon = {
                                    IconButton(onClick = {
                                        calculatorTargetField = "BUY_PRICE"
                                        calcBuyPriceCallback = { result ->
                                            buyPrice = if (result % 1.0 == 0.0) result.toLong().toString() else result.toString()
                                        }
                                        showCalculatorDialog = true
                                    }) {
                                        Icon(Icons.Default.Calculate, contentDescription = "حاسبة", tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                                    }
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = sellPrice,
                                onValueChange = { sellPrice = it },
                                label = { Text("سعر البيع *") },
                                trailingIcon = {
                                    IconButton(onClick = {
                                        calculatorTargetField = "SELL_PRICE"
                                        calcSellPriceCallback = { result ->
                                            sellPrice = if (result % 1.0 == 0.0) result.toLong().toString() else result.toString()
                                        }
                                        showCalculatorDialog = true
                                    }) {
                                        Icon(Icons.Default.Calculate, contentDescription = "حاسبة", tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                                    }
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = stock,
                                onValueChange = { stock = it },
                                label = { Text("الكمية في المخزن *") },
                                trailingIcon = {
                                    IconButton(onClick = {
                                        calculatorTargetField = "STOCK"
                                        calcStockCallback = { result ->
                                            stock = if (result % 1.0 == 0.0) result.toLong().toString() else result.toString()
                                        }
                                        showCalculatorDialog = true
                                    }) {
                                        Icon(Icons.Default.Calculate, contentDescription = "حاسبة", tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                                    }
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = minStock,
                                onValueChange = { minStock = it },
                                label = { Text("الحد الأدنى للتنبيه") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = supplier,
                            onValueChange = { supplier = it },
                            label = { Text("اسم الشركة أو المورد (اختياري)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = barcode,
                            onValueChange = { barcode = it },
                            label = { Text("الباركود (اختياري)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        Text("الفئة / القسم:", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("مواد غذائية", "مشروبات", "سناكس", "منظفات", "عام")) { c ->
                                FilterChip(
                                    selected = category == c,
                                    onClick = { category = c },
                                    label = { Text(c) }
                                )
                            }
                        }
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
                        val buy = buyPrice.toDoubleOrNull() ?: 0.0
                        val sell = sellPrice.toDoubleOrNull() ?: 0.0
                        val qty = stock.toDoubleOrNull() ?: 0.0
                        val minQ = minStock.toDoubleOrNull() ?: 5.0

                        if (name.isBlank() || sell <= 0) {
                            Toast.makeText(context, "يرجى كتابة اسم الصنف وسعر البيع بشكل صحيح", Toast.LENGTH_SHORT).show()
                            return@Button
                        }

                        val product = ProductEntity(
                            id = productToEdit?.id ?: 0L,
                            name = name.trim(),
                            unit = unit,
                            buyPrice = buy,
                            sellPrice = sell,
                            stockQuantity = qty,
                            minStockAlert = minQ,
                            supplierName = supplier.trim(),
                            barcode = barcode.trim(),
                            category = category,
                            notes = notes.trim(),
                            updatedAt = System.currentTimeMillis()
                        )

                        viewModel.saveProduct(product) {
                            Toast.makeText(context, if (isEditing) "تم تحديث الصنف" else "تمت إضافة الصنف للمخزن", Toast.LENGTH_SHORT).show()
                            showAddEditDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("حفظ الصنف", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showAddEditDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    // Delete confirmation dialog
    if (productToDelete != null) {
        ConfirmDeleteDialog(
            title = "حذف صنف من المخزن",
            message = "هل أنت متأكد من حذف الصنف «${productToDelete!!.name}»؟",
            onConfirm = {
                viewModel.deleteProduct(productToDelete!!) {
                    Toast.makeText(context, "تم حذف الصنف", Toast.LENGTH_SHORT).show()
                    productToDelete = null
                }
            },
            onDismiss = { productToDelete = null }
        )
    }

    if (showCalculatorDialog) {
        StoreCalculatorDialog(
            initialValue = 0.0,
            title = when (calculatorTargetField) {
                "BUY_PRICE" -> "حاسبة سعر الشراء"
                "SELL_PRICE" -> "حاسبة سعر البيع"
                "STOCK" -> "حاسبة كمية المخزن"
                else -> "الآلة الحاسبة الذكية"
            },
            currency = currency,
            onDismiss = {
                showCalculatorDialog = false
                calculatorTargetField = null
            },
            onUseResult = { result ->
                when (calculatorTargetField) {
                    "BUY_PRICE" -> calcBuyPriceCallback(result)
                    "SELL_PRICE" -> calcSellPriceCallback(result)
                    "STOCK" -> calcStockCallback(result)
                }
            }
        )
    }
}
