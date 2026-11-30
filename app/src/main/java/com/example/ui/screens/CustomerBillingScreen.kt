package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.model.Customer
import com.example.domain.model.InvoiceRecord
import com.example.domain.model.PaymentMethod
import com.example.domain.model.TransactionType
import com.example.ui.components.KeyValueRow
import com.example.ui.components.NavyTopBar
import com.example.ui.localization.AppStrings
import com.example.ui.theme.BlueAccent
import com.example.ui.theme.BlueTint
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldLightTint
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GreenTint
import com.example.ui.theme.NavyHeader
import com.example.ui.theme.RedAccent
import com.example.ui.theme.RedTint
import com.example.ui.viewmodel.MainUiState
import com.example.ui.viewmodel.PdfPreviewState
import com.example.util.PdfInvoiceGenerator
import com.example.util.formatInr
import com.example.util.formatNumber

@Composable
fun CustomerBillingScreen(
    uiState: MainUiState,
    strings: AppStrings,
    onToggleLanguage: () -> Unit,
    onSelectCustomer: (String) -> Unit,
    onAddCustomer: (name: String, phone: String, address: String, previousBalance: Double) -> Unit,
    onGenerateBillAndPdf: (customerId: String, qty: Int, rate: Double, paymentReceived: Double, method: PaymentMethod, note: String) -> Unit,
    onRecordPayment: (customerId: String, amount: Double, date: String, method: PaymentMethod, note: String) -> Unit,
    onViewInvoicePdf: (InvoiceRecord) -> Unit,
    onClosePdfPreview: () -> Unit
) {
    val context = LocalContext.current
    val snapshot = uiState.snapshot
    val customer = uiState.selectedCustomer

    var showNewCustomerDialog by remember { mutableStateOf(false) }
    var showAddPaymentDialog by remember { mutableStateOf(false) }
    var pendingSaveFile by remember { mutableStateOf<java.io.File?>(null) }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val srcFile = pendingSaveFile
        if (uri != null && srcFile != null && srcFile.exists()) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    srcFile.inputStream().use { input -> input.copyTo(out) }
                }
            }.onSuccess {
                Toast.makeText(context, strings.pdfSavedToDeviceMsg, Toast.LENGTH_SHORT).show()
            }
        }
        pendingSaveFile = null
    }

    fun launchSavePdf(invoice: InvoiceRecord) {
        val file = PdfInvoiceGenerator.generateInvoicePdf(context, snapshot.profile, invoice)
        pendingSaveFile = file
        savePdfLauncher.launch("${invoice.invoiceNumber}.pdf")
    }

    // Billing Form state keyed by selected customer
    var billQtyText by remember(customer?.id) { mutableStateOf("200") }
    var billRateText by remember(customer?.id) { mutableStateOf("70") }
    var paymentInputText by remember(customer?.id) { mutableStateOf("10000") }
    var selectedMethod by remember(customer?.id) { mutableStateOf(PaymentMethod.CASH) }

    val parsedQty = billQtyText.toIntOrNull() ?: 0
    val parsedRate = billRateText.toDoubleOrNull() ?: 0.0
    val parsedPayment = paymentInputText.toDoubleOrNull() ?: 0.0
    val newBillAmount = parsedQty * parsedRate
    val existingPending = customer?.pendingBalance ?: 0.0
    val totalAfterBill = existingPending + newBillAmount
    val projectedFinalBalance = (totalAfterBill - parsedPayment).coerceAtLeast(0.0)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        NavyTopBar(
            title = strings.billingCustomerTitle,
            language = uiState.language,
            onToggleLanguage = onToggleLanguage
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Customer Selector Chips + Add Customer
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    snapshot.customers.forEach { item ->
                        val isSelected = item.id == customer?.id
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSelectCustomer(item.id) },
                            label = {
                                Text(
                                    text = "${item.name} (${formatInr(item.pendingBalance)})",
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NavyHeader,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("customer_chip_${item.id}")
                        )
                    }

                    OutlinedButton(
                        onClick = { showNewCustomerDialog = true },
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, EmeraldPrimary),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("add_customer_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = strings.addCustomerBtn,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = strings.addCustomerBtn,
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldPrimary
                        )
                    }
                }
            }

            if (customer != null) {
                // Customer Profile + Pending Balance Card
                item {
                    CustomerHeaderCard(customer = customer, strings = strings)
                }

                // Today's Account Summary + Interactive Billing Entry
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = strings.todaysPurchaseTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = NavyHeader,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            KeyValueRow(
                                label = strings.previousBalanceLabel,
                                value = formatInr(customer.previousBalance)
                            )
                            KeyValueRow(
                                label = strings.todaysPurchasedLabel(strings),
                                value = "${formatNumber(customer.todayPurchasedQty)} ${strings.birdsUnit}"
                            )
                            KeyValueRow(
                                label = strings.todaysRateLabel,
                                value = formatInr(customer.todayRate)
                            )
                            KeyValueRow(
                                label = strings.totalAmountLabel,
                                value = formatInr(customer.todayTotalAmount)
                            )
                            KeyValueRow(
                                label = strings.previousOutstandingLabel,
                                value = formatInr(customer.previousBalance)
                            )
                            KeyValueRow(
                                label = strings.paymentReceivedLabel,
                                value = formatInr(customer.todayPayment),
                                valueColor = EmeraldPrimary
                            )
                            KeyValueRow(
                                label = strings.totalPendingBalanceLabel,
                                value = formatInr(customer.totalWithToday)
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                            KeyValueRow(
                                label = strings.finalBalanceLabel,
                                value = formatInr(customer.finalBalance),
                                valueColor = if (customer.finalBalance > 0) RedAccent else EmeraldPrimary
                            )

                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider()
                            Spacer(modifier = Modifier.height(12.dp))

                            // New Bill Input Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = billQtyText,
                                    onValueChange = { billQtyText = it.filter { ch -> ch.isDigit() } },
                                    label = { Text(strings.quantityLabel) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("billing_qty_input")
                                )
                                OutlinedTextField(
                                    value = billRateText,
                                    onValueChange = { billRateText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                    label = { Text(strings.todaysRateLabel) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("billing_rate_input")
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = paymentInputText,
                                onValueChange = { paymentInputText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                label = { Text(strings.paymentReceivedLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("billing_payment_input")
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            // Quick Amount Chips (₹5k, ₹10k, ₹20k, Full)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    "₹5k" to "5000",
                                    "₹10k" to "10000",
                                    "₹20k" to "20000",
                                    "Full" to totalAfterBill.toInt().toString()
                                ).forEach { (label, amountVal) ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(
                                            1.dp,
                                            if (paymentInputText == amountVal) EmeraldPrimary else Color.Transparent
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { paymentInputText = amountVal }
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = NavyHeader
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Payment Method Chips
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PaymentMethod.entries.forEach { method ->
                                    val methodLabel = when (method) {
                                        PaymentMethod.CASH -> strings.cashLabel
                                        PaymentMethod.UPI -> strings.upiLabel
                                        PaymentMethod.BANK -> strings.bankLabel
                                    }
                                    FilterChip(
                                        selected = selectedMethod == method,
                                        onClick = { selectedMethod = method },
                                        label = { Text(methodLabel) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = EmeraldLightTint,
                                            selectedLabelColor = EmeraldDark
                                        )
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Projected Final Balance Banner
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (projectedFinalBalance > 0) RedTint else GreenTint,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${strings.totalPendingBalanceLabel}: ${formatInr(totalAfterBill)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = NavyHeader
                                    )
                                    Text(
                                        text = "${strings.finalBalanceLabel}: ${formatInr(projectedFinalBalance)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (projectedFinalBalance > 0) RedAccent else EmeraldPrimary
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Generate Bill (PDF) & Add Payment Buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        onGenerateBillAndPdf(
                                            customer.id,
                                            parsedQty,
                                            parsedRate,
                                            parsedPayment,
                                            selectedMethod,
                                            ""
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("generate_bill_pdf_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PictureAsPdf,
                                        contentDescription = strings.generateBillPdfBtn,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = strings.generateBillPdfBtn,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Button(
                                    onClick = { showAddPaymentDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = BlueAccent),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("add_payment_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountBalanceWallet,
                                        contentDescription = strings.addPaymentBtn,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = strings.addPaymentBtn,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Transaction History + Saved Invoices (2-column on wide screens, stacked on mobile)
                item {
                    val customerInvoices = snapshot.invoices.filter { it.customerId == customer.id }
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val isWide = maxWidth >= 600.dp
                        if (isWide) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                TransactionHistoryCard(
                                    customer = customer,
                                    strings = strings,
                                    modifier = Modifier.weight(1f)
                                )
                                SavedInvoicesCard(
                                    invoices = customerInvoices,
                                    strings = strings,
                                    onViewPdf = onViewInvoicePdf,
                                    onSavePdf = { inv -> launchSavePdf(inv) },
                                    onSharePdf = { inv ->
                                        val file = PdfInvoiceGenerator.generateInvoicePdf(
                                            context,
                                            snapshot.profile,
                                            inv
                                        )
                                        PdfInvoiceGenerator.sharePdf(context, file, inv.invoiceNumber)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                TransactionHistoryCard(customer = customer, strings = strings)
                                SavedInvoicesCard(
                                    invoices = customerInvoices,
                                    strings = strings,
                                    onViewPdf = onViewInvoicePdf,
                                    onSavePdf = { inv -> launchSavePdf(inv) },
                                    onSharePdf = { inv ->
                                        val file = PdfInvoiceGenerator.generateInvoicePdf(
                                            context,
                                            snapshot.profile,
                                            inv
                                        )
                                        PdfInvoiceGenerator.sharePdf(context, file, inv.invoiceNumber)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewCustomerDialog) {
        AddCustomerDialog(
            strings = strings,
            onDismiss = { showNewCustomerDialog = false },
            onSave = { name, phone, address, prevBal ->
                onAddCustomer(name, phone, address, prevBal)
                showNewCustomerDialog = false
            }
        )
    }

    if (showAddPaymentDialog && customer != null) {
        AddPaymentDialog(
            customerName = customer.name,
            pendingBalance = customer.pendingBalance,
            defaultDate = snapshot.currentDate,
            strings = strings,
            onDismiss = { showAddPaymentDialog = false },
            onSave = { amount, date, method, note ->
                onRecordPayment(customer.id, amount, date, method, note)
                showAddPaymentDialog = false
            }
        )
    }

    uiState.pdfPreview?.let { preview ->
        PdfPreviewDialog(
            preview = preview,
            strings = strings,
            onDismiss = onClosePdfPreview,
            onSave = { launchSavePdf(preview.invoice) },
            onShare = {
                PdfInvoiceGenerator.sharePdf(context, preview.file, preview.invoice.invoiceNumber)
            }
        )
    }
}

private fun AppStrings.todaysPurchasedLabel(strings: AppStrings): String {
    return if (strings.navBilling == "बिलिंग") "आज की खरीदी मात्रा" else "Today's Purchased Qty"
}

@Composable
private fun CustomerHeaderCard(customer: Customer, strings: AppStrings) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(BlueTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = customer.name,
                    tint = NavyHeader,
                    modifier = Modifier.size(30.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = customer.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = NavyHeader
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Phone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = customer.phone,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = customer.address,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = BlueTint
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = strings.previousBalanceLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatInr(customer.pendingBalance),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = NavyHeader
                    )
                }
            }
        }
    }
}

@Composable
private fun TransactionHistoryCard(
    customer: Customer,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = strings.transactionHistoryTitle,
                style = MaterialTheme.typography.titleMedium,
                color = NavyHeader,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (customer.transactions.isEmpty()) {
                Text(
                    text = strings.noTransactionsYet,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                customer.transactions.forEachIndexed { idx, tx ->
                    val (icon, tint, bg) = when (tx.type) {
                        TransactionType.PURCHASE -> Triple(Icons.Rounded.ShoppingBag, BlueAccent, BlueTint)
                        TransactionType.PAYMENT -> Triple(Icons.Rounded.Payments, EmeraldPrimary, GreenTint)
                        TransactionType.INVOICE -> Triple(Icons.Rounded.ReceiptLong, NavyHeader, BlueTint)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(bg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = tx.type.name,
                                tint = tint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tx.date,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = tx.note,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = if (tx.type == TransactionType.PAYMENT) "-${formatInr(tx.amount)}" else formatInr(tx.amount),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (tx.type == TransactionType.PAYMENT) EmeraldPrimary else NavyHeader
                        )
                    }
                    if (idx < customer.transactions.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedInvoicesCard(
    invoices: List<InvoiceRecord>,
    strings: AppStrings,
    onViewPdf: (InvoiceRecord) -> Unit,
    onSavePdf: (InvoiceRecord) -> Unit,
    onSharePdf: (InvoiceRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = strings.savedInvoicesTitle,
                style = MaterialTheme.typography.titleMedium,
                color = NavyHeader,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (invoices.isEmpty()) {
                Text(
                    text = strings.noInvoicesYet,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                invoices.forEach { invoice ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(RedTint),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Description,
                                        contentDescription = "PDF Invoice",
                                        tint = RedAccent
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = invoice.invoiceNumber,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = NavyHeader
                                    )
                                    Text(
                                        text = "${invoice.date} • ${formatInr(invoice.totalAmount)} • Bal: ${formatInr(invoice.remainingBalance)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onViewPdf(invoice) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("view_pdf_btn_${invoice.invoiceNumber}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Visibility,
                                        contentDescription = strings.viewPdfBtn,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.viewPdfBtn, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { onSavePdf(invoice) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("save_pdf_btn_${invoice.invoiceNumber}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PictureAsPdf,
                                        contentDescription = strings.savePdfBtn,
                                        tint = NavyHeader,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.savePdfBtn, style = MaterialTheme.typography.labelSmall, color = NavyHeader, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { onSharePdf(invoice) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = strings.sharePdfBtn,
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.sharePdfBtn, style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddCustomerDialog(
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Double) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var prevBalance by remember { mutableStateOf("0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.newCustomerTitle, color = NavyHeader) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.customerNameLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(strings.mobileNumberLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(strings.addressLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = prevBalance,
                    onValueChange = { prevBalance = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text(strings.previousBalanceLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, phone, address, prevBalance.toDoubleOrNull() ?: 0.0) },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) {
                Text(strings.saveStockBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelBtn) }
        }
    )
}

@Composable
private fun AddPaymentDialog(
    customerName: String,
    pendingBalance: Double,
    defaultDate: String,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (Double, String, PaymentMethod, String) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf(defaultDate) }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var noteText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(strings.addPaymentTitle, color = NavyHeader, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "$customerName • ${strings.finalBalanceLabel}: ${formatInr(pendingBalance)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text(strings.paymentAmountLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_payment_amount_input")
                )
                OutlinedTextField(
                    value = dateText,
                    onValueChange = { dateText = it },
                    label = { Text(strings.paymentDateLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = strings.paymentMethodLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaymentMethod.entries.forEach { pm ->
                        val label = when (pm) {
                            PaymentMethod.CASH -> strings.cashLabel
                            PaymentMethod.UPI -> strings.upiLabel
                            PaymentMethod.BANK -> strings.bankLabel
                        }
                        FilterChip(
                            selected = method == pm,
                            onClick = { method = pm },
                            label = { Text(label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text(strings.paymentNoteLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(amountText.toDoubleOrNull() ?: 0.0, dateText, method, noteText)
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier.testTag("save_payment_confirm_btn")
            ) {
                Text(strings.savePaymentBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelBtn) }
        }
    )
}

@Composable
private fun PdfPreviewDialog(
    preview: PdfPreviewState,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 680.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = strings.invoicePreviewTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = NavyHeader
                        )
                        Text(
                            text = "${strings.invoiceNumberLabel} ${preview.invoice.invoiceNumber}",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    TextButton(onClick = onDismiss) {
                        Text(strings.closeBtn)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFE2E8F0))
                        .verticalScroll(rememberScrollState())
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = preview.pageBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = preview.invoice.invoiceNumber,
                            modifier = Modifier.fillMaxWidth(),
                            contentScale = ContentScale.FillWidth
                        )
                    } else {
                        Text(
                            text = "PDF saved: ${preview.file.name}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onSave,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, NavyHeader),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("save_pdf_dialog_btn")
                    ) {
                        Icon(imageVector = Icons.Rounded.PictureAsPdf, contentDescription = strings.savePdfBtn, tint = NavyHeader)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.savePdfBtn, color = NavyHeader, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onShare,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("share_pdf_dialog_btn")
                    ) {
                        Icon(imageVector = Icons.Rounded.Share, contentDescription = strings.sharePdfBtn)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.sharePdfBtn, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
