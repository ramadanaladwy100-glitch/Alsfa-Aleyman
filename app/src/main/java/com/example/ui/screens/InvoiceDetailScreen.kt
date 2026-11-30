package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.StatusBadge
import com.example.ui.components.StoreTopBar
import com.example.ui.theme.*
import com.example.ui.viewmodel.StoreViewModel
import com.example.utils.FormatUtils
import com.example.utils.InvoiceUtils

@Composable
fun InvoiceDetailScreen(viewModel: StoreViewModel) {
    val context = LocalContext.current
    val invoice by viewModel.selectedInvoice.collectAsStateWithLifecycle()
    val items by viewModel.selectedInvoiceItems.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val currency = settings?.currency ?: "ج.م"

    var isOwnerView by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (invoice == null) {
        Scaffold(
            topBar = {
                StoreTopBar(
                    title = "تفاصيل الفاتورة",
                    showBackButton = true,
                    onBackClick = { viewModel.navigateBack() }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("لم يتم تحديد فاتورة", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        return
    }

    val inv = invoice!!

    Scaffold(
        topBar = {
            StoreTopBar(
                title = "فاتورة ${inv.invoiceNumber}",
                subtitle = if (isOwnerView) "تقرير الأرباح الداخلي" else "فاتورة العميل الرسمية",
                showBackButton = true,
                onBackClick = { viewModel.navigateBack() },
                actions = {
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "حذف الفاتورة",
                            tint = RedDanger
                        )
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Action Buttons Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                settings?.let { s ->
                                    val text = InvoiceUtils.generateShareableText(inv, items, s)
                                    InvoiceUtils.shareTextInvoice(context, text, inv.customerPhone)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(imageVector = Icons.Default.Share, contentDescription = "مشاركة", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("مشاركة واتساب", fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                settings?.let { s ->
                                    InvoiceUtils.generateAndShareInvoiceImage(context, inv, items, s)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BlueSecondary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(imageVector = Icons.Default.Image, contentDescription = "صورة", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("حفظ كصورة", fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                settings?.let { s ->
                                    InvoiceUtils.generateAndShareInvoicePdf(context, inv, items, s)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(imageVector = Icons.Default.PictureAsPdf, contentDescription = "PDF", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("حفظ PDF", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                settings?.let { s ->
                                    InvoiceUtils.printInvoice(context, inv, items, s)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(imageVector = Icons.Default.Print, contentDescription = "طباعة", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("طباعة الفاتورة", fontWeight = FontWeight.Bold)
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
            // View Mode Toggle (Customer vs Owner Internal)
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isOwnerView) AmberContainer.copy(alpha = 0.5f) else EmeraldContainer.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isOwnerView) Icons.Default.Visibility else Icons.Default.Receipt,
                                contentDescription = null,
                                tint = if (isOwnerView) OnAmberContainer else OnEmeraldContainer
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isOwnerView) "فاتورة صاحب المحل (مع الأرباح)" else "فاتورة العميل (بدون أرباح)",
                                fontWeight = FontWeight.Bold,
                                color = if (isOwnerView) OnAmberContainer else OnEmeraldContainer
                            )
                        }

                        Switch(
                            checked = isOwnerView,
                            onCheckedChange = { isOwnerView = it }
                        )
                    }
                }
            }

            // Invoice Header Box
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = settings?.storeName ?: "الصفا والإيمان",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "صاحب المحل: ${settings?.ownerName ?: "فرج عباس قويدح"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!settings?.phone.isNullOrBlank()) {
                            Text(
                                text = "هاتف: ${settings?.phone}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 12.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )

                        // Meta details
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "رقم الفاتورة: ${inv.invoiceNumber}",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "العميل: ${inv.customerName}",
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (inv.customerPhone.isNotBlank()) {
                                    Text(
                                        text = "الهاتف: ${inv.customerPhone}",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = FormatUtils.formatDate(inv.date),
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                StatusBadge(status = inv.paymentType)
                            }
                        }
                    }
                }
            }

            // Items Table
            item {
                Text(
                    text = "بيان الأصناف والكميات",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            }

            items(items) { item ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.productName,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = FormatUtils.formatMoney(item.totalSell, currency),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 16.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "الكمية: ${FormatUtils.formatQuantity(item.quantity, item.unit)} × ${FormatUtils.formatMoney(item.sellPrice, currency)}",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (isOwnerView) {
                                Text(
                                    text = "الربح: ${FormatUtils.formatMoney(item.profit, currency)}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AmberTertiary
                                )
                            }
                        }

                        if (isOwnerView) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "سعر الشراء: ${FormatUtils.formatMoney(item.buyPrice, currency)} | إجمالي التكلفة: ${FormatUtils.formatMoney(item.totalCost, currency)}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }

            // Summary Totals Box
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isOwnerView) AmberContainer.copy(alpha = 0.4f) else EmeraldContainer.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "إجمالي قيمة البيع:", fontWeight = FontWeight.Bold)
                            Text(
                                text = FormatUtils.formatMoney(inv.totalAmount, currency),
                                fontWeight = FontWeight.Bold,
                                color = EmeraldPrimary,
                                fontSize = 16.sp
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "المبلغ المدفوع:")
                            Text(
                                text = FormatUtils.formatMoney(inv.paidAmount, currency),
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        if (inv.remainingAmount > 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = "المبلغ المتبقي (آجل):", color = RedDanger, fontWeight = FontWeight.Bold)
                                Text(
                                    text = FormatUtils.formatMoney(inv.remainingAmount, currency),
                                    fontWeight = FontWeight.Bold,
                                    color = RedDanger
                                )
                            }
                        }

                        if (isOwnerView) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = "إجمالي تكلفة البضاعة:", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = FormatUtils.formatMoney(inv.totalCost, currency),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "إجمالي الربح من الفاتورة:",
                                    fontWeight = FontWeight.Bold,
                                    color = AmberTertiary
                                )
                                Text(
                                    text = FormatUtils.formatMoney(inv.totalProfit, currency),
                                    fontWeight = FontWeight.Bold,
                                    color = AmberTertiary,
                                    fontSize = 17.sp
                                )
                            }
                        }
                    }
                }
            }

            // Footer note
            item {
                Text(
                    text = settings?.invoiceFooter ?: "شكرًا لتعاملكم معنا",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                )
            }
        }
    }

    if (showDeleteConfirm) {
        ConfirmDeleteDialog(
            title = "حذف الفاتورة ${inv.invoiceNumber}",
            message = "هل أنت متأكد من حذف هذه الفاتورة؟ سيتم إعادة الكميات المباعة إلى المخزن وإلغاء المديونية المسجلة على العميل.",
            onConfirm = {
                viewModel.deleteSelectedInvoice {
                    Toast.makeText(context, "تم حذف الفاتورة واسترجاع المخزون بنجاح", Toast.LENGTH_SHORT).show()
                    viewModel.navigateBack()
                }
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}
