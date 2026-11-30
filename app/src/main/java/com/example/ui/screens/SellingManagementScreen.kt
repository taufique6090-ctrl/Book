package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.Customer
import com.example.domain.model.SaleEntry
import com.example.ui.components.KeyValueRow
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.NavyTopBar
import com.example.ui.theme.BlueAccent
import com.example.ui.theme.BlueTint
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldLightTint
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GreenAccent
import com.example.ui.theme.GreenTint
import com.example.ui.theme.NavyHeader
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.PurpleTint
import com.example.ui.theme.RedAccent
import com.example.ui.theme.RedTint
import com.example.ui.viewmodel.MainUiState
import com.example.util.formatInr
import com.example.util.formatNumber

@Composable
fun SellingManagementScreen(
    uiState: MainUiState,
    onToggleLanguage: () -> Unit,
    onAddSale: (
        productName: String,
        companyName: String,
        customerName: String,
        date: String,
        quantity: Int,
        saleRate: Double
    ) -> Boolean,
    onUpdateSale: (
        saleId: String,
        productName: String,
        companyName: String,
        customerName: String,
        date: String,
        quantity: Int,
        saleRate: Double
    ) -> Boolean,
    onDeleteSale: (saleId: String) -> Unit,
    onAddMortality: (quantity: Int, reason: String) -> Unit
) {
    val snapshot = uiState.snapshot
    val summary = snapshot.stockSummary
    val todaysSales = remember(snapshot.sales, snapshot.currentDate) {
        snapshot.sales.filter { it.date == snapshot.currentDate }
    }
    val otherDateSales = remember(snapshot.sales, snapshot.currentDate) {
        snapshot.sales.filter { it.date != snapshot.currentDate }
    }

    var showAddSaleDialog by remember { mutableStateOf(false) }
    var editingSale by remember { mutableStateOf<SaleEntry?>(null) }
    var deletingSale by remember { mutableStateOf<SaleEntry?>(null) }
    var showMortalityDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        NavyTopBar(
            title = "Selling Management",
            language = uiState.language,
            onToggleLanguage = onToggleLanguage
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 2x2 Summary Metric Cards
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiMetricCard(
                            title = "Total Sale",
                            primaryValue = "${formatNumber(snapshot.todaySalesQty)} Birds",
                            icon = Icons.Rounded.ShoppingCart,
                            iconBgColor = GreenTint,
                            iconTint = GreenAccent,
                            modifier = Modifier.weight(1f)
                        )
                        KpiMetricCard(
                            title = "Total Amount",
                            primaryValue = formatInr(snapshot.todaySalesAmount),
                            icon = Icons.Rounded.MonetizationOn,
                            iconBgColor = BlueTint,
                            iconTint = BlueAccent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiMetricCard(
                            title = "Purchase Cost",
                            primaryValue = formatInr(snapshot.todayPurchaseCost),
                            icon = Icons.Rounded.Storefront,
                            iconBgColor = PurpleTint,
                            iconTint = PurpleAccent,
                            modifier = Modifier.weight(1f)
                        )
                        KpiMetricCard(
                            title = "Today's Profit",
                            primaryValue = formatInr(snapshot.todayProfit),
                            icon = Icons.AutoMirrored.Rounded.TrendingUp,
                            iconBgColor = GreenTint,
                            iconTint = EmeraldPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Prominent "+ Add Sale" Button
            item {
                Button(
                    onClick = { showAddSaleDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("add_sale_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add Sale"
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "+ Add Sale",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Today's Summary + Mortality Action
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(BlueTint)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Today's Summary",
                                style = MaterialTheme.typography.titleMedium,
                                color = NavyHeader,
                                fontWeight = FontWeight.Bold
                            )
                            OutlinedButton(
                                onClick = { showMortalityDialog = true },
                                border = BorderStroke(1.dp, RedAccent),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .height(32.dp)
                                    .testTag("record_mortality_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ReportProblem,
                                    contentDescription = "Record Mortality",
                                    tint = RedAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Record Mortality",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RedAccent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Column(modifier = Modifier.padding(14.dp)) {
                            val avgSaleRateToday = if (snapshot.todaySalesQty > 0) {
                                snapshot.todaySalesAmount / snapshot.todaySalesQty
                            } else 0.0
                            KeyValueRow(
                                label = "Sold Quantity",
                                value = "${formatNumber(snapshot.todaySalesQty)} Birds"
                            )
                            KeyValueRow(
                                label = "Today's Sale Rate",
                                value = formatInr(avgSaleRateToday, includeDecimals = true)
                            )
                            KeyValueRow(
                                label = "Total Sale Amount",
                                value = formatInr(snapshot.todaySalesAmount)
                            )
                            KeyValueRow(
                                label = "Total Purchase Cost",
                                value = formatInr(snapshot.todayPurchaseCost)
                            )
                            KeyValueRow(
                                label = "Today's Profit",
                                value = formatInr(snapshot.todayProfit),
                                valueColor = EmeraldPrimary
                            )
                            KeyValueRow(
                                label = "Today's Dead / Mortality",
                                value = "${formatNumber(snapshot.todayMortalityQty)} Birds",
                                valueColor = RedAccent
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                            KeyValueRow(
                                label = "Remaining Stock",
                                value = "${formatNumber(summary.remainingStock)} Birds",
                                valueColor = NavyHeader
                            )
                        }
                    }
                }
            }

            // Today's Selling List Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Today's Selling List",
                        style = MaterialTheme.typography.titleMedium,
                        color = NavyHeader,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${todaysSales.size} Entries",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (todaysSales.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No sales recorded for today. Tap \"+ Add Sale\" to add one.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(todaysSales, key = { it.id }) { sale ->
                    SaleEntryCard(
                        sale = sale,
                        onEditClick = { editingSale = sale },
                        onDeleteClick = { deletingSale = sale }
                    )
                }
            }

            if (otherDateSales.isNotEmpty()) {
                item {
                    Text(
                        text = "Other Dates Sales",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                items(otherDateSales, key = { it.id }) { sale ->
                    SaleEntryCard(
                        sale = sale,
                        onEditClick = { editingSale = sale },
                        onDeleteClick = { deletingSale = sale }
                    )
                }
            }
        }
    }

    // 1. Add New Sale Dialog
    if (showAddSaleDialog) {
        SaleFormDialog(
            title = "Add New Sale",
            confirmButtonLabel = "Save Sale",
            initialProductName = "Broiler Poultry",
            initialCompanyName = snapshot.profile.name,
            initialCustomerName = "Walk-in Cash Sale",
            initialDate = snapshot.currentDate,
            initialQuantity = "",
            initialRate = "72",
            customers = snapshot.customers,
            remainingStock = summary.remainingStock,
            onDismiss = { showAddSaleDialog = false },
            onSave = { product, company, customer, date, qty, rate ->
                val ok = onAddSale(product, company, customer, date, qty, rate)
                if (ok) showAddSaleDialog = false
            }
        )
    }

    // 2. Edit Sale Dialog
    editingSale?.let { sale ->
        SaleFormDialog(
            title = "Edit Sale",
            confirmButtonLabel = "Save Changes",
            initialProductName = sale.productName,
            initialCompanyName = sale.companyName,
            initialCustomerName = sale.customerName,
            initialDate = sale.date,
            initialQuantity = sale.quantity.toString(),
            initialRate = if (sale.saleRate % 1.0 == 0.0) {
                sale.saleRate.toInt().toString()
            } else {
                String.format("%.2f", sale.saleRate)
            },
            customers = snapshot.customers,
            remainingStock = summary.remainingStock + sale.quantity,
            onDismiss = { editingSale = null },
            onSave = { product, company, customer, date, qty, rate ->
                val ok = onUpdateSale(sale.id, product, company, customer, date, qty, rate)
                if (ok) editingSale = null
            }
        )
    }

    // 3. Delete Sale Confirmation Dialog
    deletingSale?.let { sale ->
        AlertDialog(
            onDismissRequest = { deletingSale = null },
            title = {
                Text(
                    text = "Delete Sale",
                    style = MaterialTheme.typography.titleLarge,
                    color = RedAccent
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Are you sure you want to delete this sale?",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${sale.productName} • ${sale.customerName} • ${formatNumber(sale.quantity)} Birds (${formatInr(sale.totalAmount)})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSale(sale.id)
                        deletingSale = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedAccent),
                    modifier = Modifier.testTag("confirm_delete_sale_btn")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { deletingSale = null },
                    modifier = Modifier.testTag("cancel_delete_sale_btn")
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    // Mortality Dialog
    if (showMortalityDialog) {
        var deadQtyText by remember { mutableStateOf("") }
        var reasonText by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showMortalityDialog = false },
            title = {
                Text(
                    text = "Record Dead / Mortality Stock",
                    style = MaterialTheme.typography.titleLarge,
                    color = RedAccent
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = deadQtyText,
                        onValueChange = { deadQtyText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Enter quantity (birds)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mortality_qty_input")
                    )
                    OutlinedTextField(
                        value = reasonText,
                        onValueChange = { reasonText = it },
                        label = { Text("Reason / Note") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddMortality(deadQtyText.toIntOrNull() ?: 0, reasonText)
                        showMortalityDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedAccent),
                    modifier = Modifier.testTag("confirm_mortality_btn")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showMortalityDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SaleEntryCard(
    sale: SaleEntry,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sale_card_${sale.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = sale.productName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = NavyHeader,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Company: ${sale.companyName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Customer: ${sale.customerName}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Edit (Pencil) & Delete Icons
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEditClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("edit_sale_btn_${sale.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit Sale",
                            tint = BlueAccent
                        )
                    }
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("delete_sale_btn_${sale.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Delete Sale",
                            tint = RedAccent
                        )
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Quantity",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${formatNumber(sale.quantity)} Birds",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Selling Rate",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatInr(sale.saleRate, includeDecimals = sale.saleRate % 1.0 != 0.0),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Total Amount",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatInr(sale.totalAmount),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun SaleFormDialog(
    title: String,
    confirmButtonLabel: String,
    initialProductName: String,
    initialCompanyName: String,
    initialCustomerName: String,
    initialDate: String,
    initialQuantity: String,
    initialRate: String,
    customers: List<Customer>,
    remainingStock: Int,
    onDismiss: () -> Unit,
    onSave: (
        productName: String,
        companyName: String,
        customerName: String,
        date: String,
        quantity: Int,
        saleRate: Double
    ) -> Unit
) {
    var productName by remember { mutableStateOf(initialProductName) }
    var companyName by remember { mutableStateOf(initialCompanyName) }
    var customerName by remember { mutableStateOf(initialCustomerName) }
    var date by remember { mutableStateOf(initialDate) }
    var qtyText by remember { mutableStateOf(initialQuantity) }
    var rateText by remember { mutableStateOf(initialRate) }
    var localError by remember { mutableStateOf<String?>(null) }

    val parsedQty = qtyText.toIntOrNull() ?: 0
    val parsedRate = rateText.toDoubleOrNull() ?: 0.0
    val autoTotalAmount = parsedQty * parsedRate

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = NavyHeader
                )
                Text(
                    text = "Available Stock: ${formatNumber(remainingStock)} Birds",
                    style = MaterialTheme.typography.bodySmall,
                    color = EmeraldPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = productName,
                    onValueChange = { productName = it; localError = null },
                    label = { Text("Product Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sale_dialog_product_input")
                )
                OutlinedTextField(
                    value = companyName,
                    onValueChange = { companyName = it; localError = null },
                    label = { Text("Company Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sale_dialog_company_input")
                )

                // Quick Customer Chips + Editable Customer Name Field
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = customerName.equals("Walk-in Cash Sale", ignoreCase = true),
                        onClick = { customerName = "Walk-in Cash Sale"; localError = null },
                        label = { Text("Walk-in Cash Sale") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NavyHeader,
                            selectedLabelColor = Color.White
                        )
                    )
                    customers.forEach { customer ->
                        FilterChip(
                            selected = customerName.equals(customer.name, ignoreCase = true),
                            onClick = { customerName = customer.name; localError = null },
                            label = { Text(customer.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldPrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it; localError = null },
                    label = { Text("Customer Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sale_dialog_customer_input")
                )

                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it; localError = null },
                    label = { Text("Date") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sale_dialog_date_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it.filter { ch -> ch.isDigit() }; localError = null },
                        label = { Text("Quantity") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sale_dialog_qty_input")
                    )
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { rateText = it.filter { ch -> ch.isDigit() || ch == '.' }; localError = null },
                        label = { Text("Selling Rate") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sale_dialog_rate_input")
                    )
                }

                // Auto-Calculated Total Amount Field
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldLightTint,
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Total Amount",
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldDark,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = formatInr(autoTotalAmount),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldPrimary,
                            modifier = Modifier.testTag("sale_dialog_total_amount")
                        )
                    }
                }

                if (localError != null) {
                    Text(
                        text = localError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = RedAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        productName.isBlank() || companyName.isBlank() || customerName.isBlank() || date.isBlank() -> {
                            localError = "Please fill in all fields"
                        }
                        parsedQty <= 0 || parsedRate <= 0.0 -> {
                            localError = "Quantity and Selling Rate must be greater than zero"
                        }
                        parsedQty > remainingStock -> {
                            localError = "Quantity exceeds remaining stock ($remainingStock Birds)"
                        }
                        else -> {
                            onSave(productName, companyName, customerName, date, parsedQty, parsedRate)
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier.testTag("sale_dialog_confirm_btn")
            ) {
                Text(confirmButtonLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
