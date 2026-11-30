package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.*
import com.example.utils.FormatUtils
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

@Composable
fun StoreCalculatorDialog(
    initialValue: Double = 0.0,
    initialBillAmount: Double? = null,
    title: String = "الآلة الحاسبة الذكية",
    currency: String = "ج.م",
    onDismiss: () -> Unit,
    onUseResult: ((Double) -> Unit)? = null
) {
    val context = LocalContext.current
    var selectedMode by remember { mutableStateOf(if (initialBillAmount != null && initialBillAmount > 0) 1 else 0) }

    // --- Calculator Engine State ---
    var display by remember { mutableStateOf(if (initialValue > 0) formatNumber(initialValue) else "0") }
    var expression by remember { mutableStateOf("") }
    var previousValue by remember { mutableStateOf<Double?>(null) }
    var pendingOperator by remember { mutableStateOf<String?>(null) }
    var isNewEntry by remember { mutableStateOf(true) }
    var historyList by remember { mutableStateOf<List<String>>(emptyList()) }

    // --- Change Calculator State ---
    var billAmountStr by remember { mutableStateOf(if (initialBillAmount != null && initialBillAmount > 0) formatNumber(initialBillAmount) else "") }
    var customerCashStr by remember { mutableStateOf("") }

    val billVal = billAmountStr.toDoubleOrNull() ?: 0.0
    val cashVal = customerCashStr.toDoubleOrNull() ?: 0.0
    val changeVal = cashVal - billVal

    // Helper functions for calculator
    fun calculate(a: Double, b: Double, op: String): Double {
        return when (op) {
            "+" -> a + b
            "-" -> a - b
            "×" -> a * b
            "÷" -> if (b != 0.0) a / b else 0.0
            else -> b
        }
    }

    fun onDigit(digit: String) {
        if (isNewEntry || display == "0") {
            display = digit
            isNewEntry = false
        } else {
            if (display.length < 12) {
                display += digit
            }
        }
    }

    fun onDecimal() {
        if (isNewEntry) {
            display = "0."
            isNewEntry = false
        } else if (!display.contains(".")) {
            display += "."
        }
    }

    fun onOperator(op: String) {
        val current = display.toDoubleOrNull() ?: 0.0
        if (previousValue == null) {
            previousValue = current
            expression = "${formatNumber(current)} $op"
        } else if (pendingOperator != null && !isNewEntry) {
            val res = calculate(previousValue!!, current, pendingOperator!!)
            previousValue = res
            display = formatNumber(res)
            expression = "${formatNumber(res)} $op"
        } else {
            expression = "${formatNumber(previousValue!!)} $op"
        }
        pendingOperator = op
        isNewEntry = true
    }

    fun onEquals() {
        val current = display.toDoubleOrNull() ?: 0.0
        if (previousValue != null && pendingOperator != null) {
            val res = calculate(previousValue!!, current, pendingOperator!!)
            val record = "${formatNumber(previousValue!!)} $pendingOperator ${formatNumber(current)} = ${formatNumber(res)}"
            historyList = (listOf(record) + historyList).take(5)
            expression = record
            display = formatNumber(res)
            previousValue = null
            pendingOperator = null
            isNewEntry = true
        }
    }

    fun onClear() {
        display = "0"
        expression = ""
        previousValue = null
        pendingOperator = null
        isNewEntry = true
    }

    fun onBackspace() {
        if (!isNewEntry && display.length > 1) {
            display = display.dropLast(1)
            if (display.endsWith(".")) display = display.dropLast(1)
        } else {
            display = "0"
            isNewEntry = true
        }
    }

    fun onPercentage() {
        val current = display.toDoubleOrNull() ?: 0.0
        val res = if (previousValue != null) {
            (previousValue!! * current) / 100.0
        } else {
            current / 100.0
        }
        display = formatNumber(res)
        isNewEntry = true
    }

    fun onToggleSign() {
        val current = display.toDoubleOrNull() ?: 0.0
        display = formatNumber(-current)
    }

    fun onQuickAddPercent(percent: Double) {
        val current = display.toDoubleOrNull() ?: 0.0
        val added = current * (1.0 + (percent / 100.0))
        expression = "${formatNumber(current)} + $percent% ="
        display = formatNumber(added)
        isNewEntry = true
    }

    fun onQuickSubtractPercent(percent: Double) {
        val current = display.toDoubleOrNull() ?: 0.0
        val subtracted = current * (1.0 - (percent / 100.0))
        expression = "${formatNumber(current)} - $percent% ="
        display = formatNumber(subtracted)
        isNewEntry = true
    }

    fun copyToClipboard(text: String, label: String = "النتيجة") {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(label, text)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(context, "تم نسخ $text إلى الحافظة", Toast.LENGTH_SHORT).show()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .wrapContentHeight()
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 1. Header Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(EmeraldPrimary, BlueSecondary))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Calculate,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "حساب سريع ودقيق لعمليات المحل",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "إغلاق",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 2. Mode Selector (حاسبة عامة vs حاسبة الباقي للزبون)
                TabRow(
                    selectedTabIndex = selectedMode,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp)),
                    indicator = {},
                    divider = {}
                ) {
                    Tab(
                        selected = selectedMode == 0,
                        onClick = { selectedMode = 0 },
                        text = {
                            Text(
                                "الآلة الحاسبة",
                                fontWeight = if (selectedMode == 0) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 13.sp
                            )
                        },
                        icon = { Icon(Icons.Default.Calculate, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier
                            .padding(4.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selectedMode == 0) MaterialTheme.colorScheme.surface else Color.Transparent)
                    )
                    Tab(
                        selected = selectedMode == 1,
                        onClick = { selectedMode = 1 },
                        text = {
                            Text(
                                "حاسبة الباقي (الكاش)",
                                fontWeight = if (selectedMode == 1) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 13.sp
                            )
                        },
                        icon = { Icon(Icons.Default.PriceChange, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier
                            .padding(4.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selectedMode == 1) MaterialTheme.colorScheme.surface else Color.Transparent)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // MODE 0: Standard Calculator
                if (selectedMode == 0) {
                    // Display Box
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { copyToClipboard(display) }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = expression.ifBlank { " " },
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = "نسخ",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = display,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Quick Percentage / Discount Pills
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item {
                            FilterChip(
                                selected = false,
                                onClick = { onQuickAddPercent(14.0) },
                                label = { Text("+14% ضريبة", fontSize = 11.sp) },
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                        item {
                            FilterChip(
                                selected = false,
                                onClick = { onQuickAddPercent(10.0) },
                                label = { Text("+10% هامش", fontSize = 11.sp) },
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                        item {
                            FilterChip(
                                selected = false,
                                onClick = { onQuickSubtractPercent(5.0) },
                                label = { Text("-5% خصم", fontSize = 11.sp) },
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                        item {
                            FilterChip(
                                selected = false,
                                onClick = { onQuickSubtractPercent(10.0) },
                                label = { Text("-10% خصم", fontSize = 11.sp) },
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Calculator Keypad
                    val currentVal = display.toDoubleOrNull() ?: 0.0

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Row 1: C, ⌫, %, ÷
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CalcButton(text = "C", color = RedContainer, textColor = RedDanger, modifier = Modifier.weight(1f)) { onClear() }
                            CalcButton(text = "⌫", color = AmberContainer, textColor = AmberTertiary, modifier = Modifier.weight(1f)) { onBackspace() }
                            CalcButton(text = "%", color = BlueContainer, textColor = BlueSecondary, modifier = Modifier.weight(1f)) { onPercentage() }
                            CalcButton(text = "÷", color = EmeraldContainer, textColor = EmeraldPrimary, isBold = true, modifier = Modifier.weight(1f)) { onOperator("÷") }
                        }

                        // Row 2: 7, 8, 9, ×
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CalcButton(text = "7", modifier = Modifier.weight(1f)) { onDigit("7") }
                            CalcButton(text = "8", modifier = Modifier.weight(1f)) { onDigit("8") }
                            CalcButton(text = "9", modifier = Modifier.weight(1f)) { onDigit("9") }
                            CalcButton(text = "×", color = EmeraldContainer, textColor = EmeraldPrimary, isBold = true, modifier = Modifier.weight(1f)) { onOperator("×") }
                        }

                        // Row 3: 4, 5, 6, -
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CalcButton(text = "4", modifier = Modifier.weight(1f)) { onDigit("4") }
                            CalcButton(text = "5", modifier = Modifier.weight(1f)) { onDigit("5") }
                            CalcButton(text = "6", modifier = Modifier.weight(1f)) { onDigit("6") }
                            CalcButton(text = "-", color = EmeraldContainer, textColor = EmeraldPrimary, isBold = true, modifier = Modifier.weight(1f)) { onOperator("-") }
                        }

                        // Row 4: 1, 2, 3, +
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CalcButton(text = "1", modifier = Modifier.weight(1f)) { onDigit("1") }
                            CalcButton(text = "2", modifier = Modifier.weight(1f)) { onDigit("2") }
                            CalcButton(text = "3", modifier = Modifier.weight(1f)) { onDigit("3") }
                            CalcButton(text = "+", color = EmeraldContainer, textColor = EmeraldPrimary, isBold = true, modifier = Modifier.weight(1f)) { onOperator("+") }
                        }

                        // Row 5: ±, 0, ., =
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CalcButton(text = "±", modifier = Modifier.weight(1f)) { onToggleSign() }
                            CalcButton(text = "0", modifier = Modifier.weight(1f)) { onDigit("0") }
                            CalcButton(text = ".", modifier = Modifier.weight(1f)) { onDecimal() }
                            CalcButton(text = "=", color = EmeraldPrimary, textColor = Color.White, isBold = true, modifier = Modifier.weight(1f)) { onEquals() }
                        }
                    }

                    // Action Buttons (Use Result / Copy)
                    if (onUseResult != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                onUseResult(currentVal)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "استخدام الناتج ($display $currency)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                } else {
                    // MODE 1: Change Calculator (حاسبة الباقي للعميل)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Bill Amount Field
                        OutlinedTextField(
                            value = billAmountStr,
                            onValueChange = { billAmountStr = it },
                            label = { Text("المبلغ الإجمالي للفاتورة ($currency)") },
                            placeholder = { Text("مثال: 185") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Customer Cash Given Field
                        OutlinedTextField(
                            value = customerCashStr,
                            onValueChange = { customerCashStr = it },
                            label = { Text("المبلغ المستلم من العميل ($currency)") },
                            placeholder = { Text("مثال: 200") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Quick Cash Denominations (أزرار نقدية سريعة)
                        Text(
                            text = "فئات نقدية سريعة:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(20.0, 50.0, 100.0, 200.0).forEach { denom ->
                                AssistChip(
                                    onClick = { customerCashStr = formatNumber(denom) },
                                    label = { Text("${denom.toInt()} $currency", fontSize = 11.sp) },
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Exact button (بالضبط)
                        if (billVal > 0) {
                            OutlinedButton(
                                onClick = { customerCashStr = formatNumber(billVal) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("العميل دفع المبلغ بالضبط (${formatNumber(billVal)} $currency)", fontSize = 12.sp)
                            }
                        }

                        // Result Card (الباقي للعميل)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = when {
                                customerCashStr.isBlank() -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                changeVal >= 0 -> Color(0xFFF0FDF4)
                                else -> Color(0xFFFEF2F2)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = when {
                                        customerCashStr.isBlank() -> "أدخل المبلغ المستلم لحساب الباقي"
                                        changeVal > 0 -> "الباقي الذي يُعاد للعميل:"
                                        changeVal == 0.0 -> "المبلغ مدفوع بالتمام ولا يوجد باقي"
                                        else -> "المبلغ المدفوع غير كافٍ (متبقي على العميل):"
                                    },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = when {
                                        customerCashStr.isBlank() -> MaterialTheme.colorScheme.onSurfaceVariant
                                        changeVal >= 0 -> EmeraldPrimary
                                        else -> RedDanger
                                    }
                                )

                                if (customerCashStr.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${formatNumber(kotlin.math.abs(changeVal))} $currency",
                                        fontSize = 26.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (changeVal >= 0) EmeraldPrimary else RedDanger
                                    )
                                }
                            }
                        }

                        if (onUseResult != null && cashVal > 0) {
                            Button(
                                onClick = {
                                    onUseResult(cashVal)
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BlueSecondary),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("تطبيق المبلغ المدفوع (${formatNumber(cashVal)} $currency)", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalcButton(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    isBold: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = color,
        modifier = modifier.height(48.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Text(
                text = text,
                fontSize = 18.sp,
                fontWeight = if (isBold) FontWeight.Black else FontWeight.SemiBold,
                color = textColor,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun formatNumber(num: Double): String {
    return if (num % 1.0 == 0.0) {
        num.toLong().toString()
    } else {
        val df = DecimalFormat("#.##", DecimalFormatSymbols(Locale.US))
        df.format(num)
    }
}
