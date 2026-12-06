package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entities.CustomerEntity
import com.example.data.local.entities.ProductEntity
import com.example.ui.components.StoreCalculatorDialog
import com.example.ui.components.StoreTopBar
import com.example.ui.theme.*
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.StoreViewModel
import com.example.utils.ArabicText
import com.example.utils.FormatUtils

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun NewSaleScreen(viewModel: StoreViewModel) {
    val context = LocalContext.current
    val products by viewModel.products.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val selectedCustomer by viewModel.selectedCustomer.collectAsStateWithLifecycle()
    val walkInName by viewModel.walkInCustomerName.collectAsStateWithLifecycle()
    val walkInPhone by viewModel.walkInCustomerPhone.collectAsStateWithLifecycle()
    val paymentType by viewModel.paymentType.collectAsStateWithLifecycle()
    val partialPaid by viewModel.partialPaidAmount.collectAsStateWithLifecycle()
    val saleNotes by viewModel.saleNotes.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val currency = settings?.currency ?: "ج.م"

    var productSearchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("الكل") }
    var showCustomerPicker by remember { mutableStateOf(false) }
    var showAddCustomerDialog by remember { mutableStateOf(false) }
    var showBarcodeDialog by remember { mutableStateOf(false) }
    var showCalculatorDialog by remember { mutableStateOf(false) }
    var calculatorTargetField by remember { mutableStateOf<String?>(null) } // "PARTIAL" or "GENERAL"

    val categories = listOf("الكل", "مواد غذائية", "مشروبات", "سناكس", "منظفات", "أخرى")

    val filteredProducts = remember(products, productSearchQuery, selectedCategory) {
        val query = productSearchQuery.trim()
        products.filter { p ->
            val matchQuery = query.isEmpty() || ArabicText.matches(query, p.name, p.barcode, p.category)
            val matchCategory = selectedCategory == "الكل" || p.category == selectedCategory
            matchQuery && matchCategory
        }
    }

    val totalAmount = cartItems.sumOf { it.totalSell }
    val paidAmount = when (paymentType) {
        "CASH" -> totalAmount
        "DEBT" -> 0.0
        "PARTIAL" -> partialPaid.toDoubleOrNull() ?: 0.0
        else -> totalAmount
    }
    val remainingDebt = (totalAmount - paidAmount).coerceAtLeast(0.0)

    Scaffold(
        topBar = {
            StoreTopBar(
                title = "فاتورة بيع جديدة",
                subtitle = "نقاط البيع السريعة",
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
                    if (cartItems.isNotEmpty()) {
                        IconButton(onClick = { viewModel.clearCart() }) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = "تفريغ السلة",
                                tint = RedDanger
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            // Checkout Summary Card
            if (cartItems.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .navigationBarsPadding()
                            .padding(16.dp)
                    ) {
                        // Totals Breakdown
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "إجمالي الفاتورة (${cartItems.size} أصناف):",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = FormatUtils.formatMoney(totalAmount, currency),
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 22.sp
                                    ),
                                    color = EmeraldPrimary
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Quick Change / Calculator button
                                FilledTonalButton(
                                    onClick = {
                                        calculatorTargetField = "GENERAL"
                                        showCalculatorDialog = true
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = BlueContainer.copy(alpha = 0.7f),
                                        contentColor = BlueSecondary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Calculate,
                                        contentDescription = "حاسبة الباقي",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("حاسبة الباقي", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }

                                if (remainingDebt > 0) {
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "المتبقي (آجل):",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = RedDanger
                                        )
                                        Text(
                                            text = FormatUtils.formatMoney(remainingDebt, currency),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = RedDanger
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = {
                                viewModel.completeSale(
                                    onSuccess = { invoiceId ->
                                        Toast.makeText(context, "تم حفظ الفاتورة بنجاح!", Toast.LENGTH_SHORT).show()
                                        viewModel.navigateTo(AppScreen.INVOICE_DETAIL)
                                    },
                                    onError = { error ->
                                        Toast.makeText(context, error, Toast.LENGTH_LONG).show()
                                    }
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "حفظ",
                                tint = Color.White
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "حفظ وإنشاء الفاتورة",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = innerPadding.calculateTopPadding() + 12.dp,
                bottom = innerPadding.calculateBottomPadding() + 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // 1. Customer Selection Card
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = "العميل",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "بيانات العميل",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }

                            Row {
                                TextButton(onClick = { showCustomerPicker = true }) {
                                    Icon(imageVector = Icons.Default.People, contentDescription = "اختر")
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("اختيار عميل")
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = if (selectedCustomer != null) selectedCustomer!!.name else walkInName,
                                onValueChange = {
                                    if (selectedCustomer != null) viewModel.selectCustomer(null)
                                    viewModel.setWalkInCustomerName(it)
                                },
                                label = { Text("اسم العميل") },
                                placeholder = { Text("عميل نقدي / اسم العميل") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )

                            OutlinedTextField(
                                value = if (selectedCustomer != null) selectedCustomer!!.phone else walkInPhone,
                                onValueChange = { viewModel.setWalkInCustomerPhone(it) },
                                label = { Text("الهاتف (اختياري)") },
                                placeholder = { Text("010xxxxxxx") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier.weight(0.9f)
                            )
                        }

                        if (selectedCustomer != null && selectedCustomer!!.totalDebt > 0) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "⚠️ مديونية العميل السابقة: ${FormatUtils.formatMoney(selectedCustomer!!.totalDebt, currency)}",
                                color = RedDanger,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            // 2. Payment Type Selection
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "طريقة الدفع",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = paymentType == "CASH",
                                onClick = { viewModel.setPaymentType("CASH") },
                                label = { Text("مدفوع بالكامل (كاش)", fontWeight = FontWeight.Bold) },
                                leadingIcon = {
                                    if (paymentType == "CASH") Icon(Icons.Default.Check, contentDescription = null)
                                },
                                modifier = Modifier.weight(1f)
                            )

                            FilterChip(
                                selected = paymentType == "DEBT",
                                onClick = { viewModel.setPaymentType("DEBT") },
                                label = { Text("آجل بالكامل", fontWeight = FontWeight.Bold) },
                                leadingIcon = {
                                    if (paymentType == "DEBT") Icon(Icons.Default.Check, contentDescription = null)
                                },
                                modifier = Modifier.weight(1f)
                            )

                            FilterChip(
                                selected = paymentType == "PARTIAL",
                                onClick = { viewModel.setPaymentType("PARTIAL") },
                                label = { Text("دفع جزء", fontWeight = FontWeight.Bold) },
                                leadingIcon = {
                                    if (paymentType == "PARTIAL") Icon(Icons.Default.Check, contentDescription = null)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (paymentType == "PARTIAL") {
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = partialPaid,
                                onValueChange = { viewModel.setPartialPaidAmount(it) },
                                label = { Text("المبلغ المدفوع الآن ($currency)") },
                                placeholder = { Text("أدخل المبلغ المسدد") },
                                trailingIcon = {
                                    IconButton(onClick = {
                                        calculatorTargetField = "PARTIAL"
                                        showCalculatorDialog = true
                                    }) {
                                        Icon(
                                            imageVector = Icons.Default.Calculate,
                                            contentDescription = "آلة حاسبة",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // 3. Cart Items Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "أصناف الفاتورة الحالية (${cartItems.size})",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            if (cartItems.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddShoppingCart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "لم تقم بإضافة أصناف للفاتورة بعد",
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "اختر الأصناف من القائمة أدناه أو ابحث بالاسم أو الباركود",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            } else {
                items(cartItems, key = { it.product.id }) { item ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(12.dp)
                                .fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.product.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "${FormatUtils.formatMoney(item.unitPrice, currency)} / ${item.unit}",
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "الإجمالي: ${FormatUtils.formatMoney(item.totalSell, currency)}",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            // Stepper
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IconButton(
                                    onClick = { viewModel.updateCartItemQuantity(item.product.id, item.quantity - 1) },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Icon(imageVector = Icons.Default.Remove, contentDescription = "تقليل", modifier = Modifier.size(18.dp))
                                }

                                Text(
                                    text = FormatUtils.formatQuantity(item.quantity, ""),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    modifier = Modifier.widthIn(min = 28.dp),
                                    textAlign = TextAlign.Center
                                )

                                IconButton(
                                    onClick = { viewModel.updateCartItemQuantity(item.product.id, item.quantity + 1) },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldContainer)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "زيادة",
                                        tint = OnEmeraldContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { viewModel.removeFromCart(item.product.id) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "حذف",
                                        tint = RedDanger,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Product Catalog / Quick Add Section
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (productSearchQuery.isBlank()) "قائمة الأصناف والمخزن"
                        else "نتائج البحث (${filteredProducts.size})",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )

                    IconButton(onClick = { showBarcodeDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.QrCodeScanner,
                            contentDescription = "مسح باركود",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Search Bar & Categories (مثبتة فوق القائمة عشان الكتابة ماتشيلش الشاشة)
            stickyHeader(key = "catalog-search") {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = productSearchQuery,
                            onValueChange = { productSearchQuery = it },
                            placeholder = { Text("بحث عن صنف بالاسم أو الباركود...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            trailingIcon = {
                                if (productSearchQuery.isNotEmpty()) {
                                    IconButton(onClick = { productSearchQuery = "" }) {
                                        Icon(Icons.Default.Clear, contentDescription = "مسح")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(categories) { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(cat) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                    }
                }
            }

            if (filteredProducts.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "مفيش صنف مطابق لـ «${productSearchQuery.trim()}»",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "جرّب كلمة أقل من الاسم أو امسح خانة البحث",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }

            // Product Cards in Catalog
            items(filteredProducts, key = { "cat_${it.id}" }) { product ->
                val isInCart = cartItems.any { it.product.id == product.id }
                val isLowStock = product.stockQuantity <= product.minStockAlert

                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isInCart) EmeraldContainer.copy(alpha = 0.3f)
                        else MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            viewModel.addToCart(product, 1.0)
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .padding(12.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = product.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = FormatUtils.formatMoney(product.sellPrice, currency),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "• ${product.unit}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (isLowStock) {
                                    Text(
                                        text = "⚠️ متبقي ${FormatUtils.formatQuantity(product.stockQuantity, "")}",
                                        fontSize = 12.sp,
                                        color = RedDanger,
                                        fontWeight = FontWeight.Bold
                                    )
                                } else {
                                    Text(
                                        text = "مخزون: ${FormatUtils.formatQuantity(product.stockQuantity, "")}",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = { viewModel.addToCart(product, 1.0) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isInCart) EmeraldPrimary else MaterialTheme.colorScheme.primary
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = "إضافة", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = if (isInCart) "+1" else "إضافة", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // Customer Picker Dialog
    if (showCustomerPicker) {
        AlertDialog(
            onDismissRequest = { showCustomerPicker = false },
            title = {
                Text(
                    text = "اختيار عميل مسجل",
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    var custQuery by remember { mutableStateOf("") }
                    OutlinedTextField(
                        value = custQuery,
                        onValueChange = { custQuery = it },
                        placeholder = { Text("بحث عن عميل...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    val filteredCusts = customers.filter {
                        custQuery.isBlank() || ArabicText.matches(custQuery, it.name, it.phone, it.address)
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filteredCusts) { c ->
                            Surface(
                                onClick = {
                                    viewModel.selectCustomer(c)
                                    showCustomerPicker = false
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .padding(10.dp)
                                        .fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(text = c.name, fontWeight = FontWeight.Bold)
                                        if (c.phone.isNotBlank()) {
                                            Text(text = c.phone, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    if (c.totalDebt > 0) {
                                        Text(
                                            text = "دين: ${FormatUtils.formatMoney(c.totalDebt, currency)}",
                                            color = RedDanger,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCustomerPicker = false }) {
                    Text("إغلاق")
                }
            }
        )
    }

    // Barcode Lookup / Add Dialog
    if (showBarcodeDialog) {
        var barcodeInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showBarcodeDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.QrCodeScanner,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(text = "مسح أو إدخال باركود", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            },
            text = {
                Column {
                    Text(
                        text = "أدخل رقم الباركود الخاص بالسلعة لإضافتها مباشرة إلى الفاتورة:",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = barcodeInput,
                        onValueChange = { barcodeInput = it },
                        placeholder = { Text("مثال: 6221001001") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val matched = products.find { it.barcode.trim() == barcodeInput.trim() }
                        if (matched != null) {
                            viewModel.addToCart(matched, 1.0)
                            Toast.makeText(context, "تمت إضافة ${matched.name} للسلة", Toast.LENGTH_SHORT).show()
                            showBarcodeDialog = false
                        } else {
                            Toast.makeText(context, "لم يتم العثور على صنف بهذا الباركود", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("إضافة للفاتورة")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showBarcodeDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    // Store Calculator Dialog
    if (showCalculatorDialog) {
        StoreCalculatorDialog(
            initialValue = if (calculatorTargetField == "PARTIAL") (partialPaid.toDoubleOrNull() ?: 0.0) else 0.0,
            initialBillAmount = totalAmount,
            title = if (calculatorTargetField == "PARTIAL") "حاسبة المبلغ المدفوع" else "آلة حاسبة / حاسبة الباقي",
            currency = currency,
            onDismiss = {
                showCalculatorDialog = false
                calculatorTargetField = null
            },
            onUseResult = { result ->
                if (calculatorTargetField == "PARTIAL") {
                    val formatted = if (result % 1.0 == 0.0) result.toLong().toString() else result.toString()
                    viewModel.setPartialPaidAmount(formatted)
                }
            }
        )
    }
}
