package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.KeyValueRow
import com.example.ui.components.NavyTopBar
import com.example.ui.components.StockStatusProgressCard
import com.example.ui.localization.AppStrings
import com.example.ui.theme.BlueTint
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GreenTint
import com.example.ui.theme.NavyHeader
import com.example.ui.theme.RedAccent
import com.example.ui.viewmodel.MainUiState
import com.example.util.formatInr
import com.example.util.formatNumber

@Composable
fun StockManagementScreen(
    uiState: MainUiState,
    strings: AppStrings,
    onToggleLanguage: () -> Unit,
    onAddNewStock: (quantity: Int, rate: Double, date: String) -> Unit,
    onUpdatePreviousStock: (quantity: Int, rate: Double, date: String) -> Unit
) {
    val summary = uiState.snapshot.stockSummary
    var showAddStockDialog by remember { mutableStateOf(false) }
    var showEditPreviousDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        NavyTopBar(
            title = strings.stockManagementTitle,
            language = uiState.language,
            onToggleLanguage = onToggleLanguage
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // A. Previous Stock Card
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
                                text = strings.previousStockTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = NavyHeader,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = { showEditPreviousDialog = true },
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("edit_previous_stock_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = strings.editPreviousStockBtn,
                                    tint = NavyHeader,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_broiler_hens),
                                contentDescription = strings.previousStockTitle,
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                KeyValueRow(
                                    label = strings.quantityLabel,
                                    value = formatNumber(summary.previousStockQty)
                                )
                                KeyValueRow(
                                    label = strings.purchaseRateLabel,
                                    value = formatInr(summary.previousStockRate)
                                )
                                KeyValueRow(
                                    label = strings.totalAmountLabel,
                                    value = formatInr(summary.previousStockAmount),
                                    valueColor = NavyHeader
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = strings.previousStockDateLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.CalendarToday,
                                            contentDescription = null,
                                            tint = EmeraldPrimary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = summary.previousStockDate,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // B. Today's New Stock Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(GreenTint)
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = strings.todaysNewStockTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = EmeraldDark,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_baby_chick),
                                contentDescription = strings.todaysNewStockTitle,
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                KeyValueRow(
                                    label = strings.quantityLabel,
                                    value = formatNumber(summary.newStockQty)
                                )
                                KeyValueRow(
                                    label = strings.purchaseRateLabel,
                                    value = formatInr(summary.newStockRate)
                                )
                                KeyValueRow(
                                    label = strings.totalAmountLabel,
                                    value = formatInr(summary.newStockAmount),
                                    valueColor = EmeraldPrimary
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = strings.purchaseDateLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.CalendarToday,
                                            contentDescription = null,
                                            tint = EmeraldPrimary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = summary.newStockDate,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // C. Total Stock Summary Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(NavyHeader)
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = strings.totalStockSummaryTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = BlueTint,
                                modifier = Modifier.size(84.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.BarChart,
                                        contentDescription = strings.totalStockSummaryTitle,
                                        tint = NavyHeader,
                                        modifier = Modifier.size(44.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                KeyValueRow(
                                    label = strings.previousPlusNewLabel,
                                    value = "${formatNumber(summary.previousStockQty)} + ${formatNumber(summary.newStockQty)}"
                                )
                                KeyValueRow(
                                    label = strings.totalQuantityLabel,
                                    value = formatNumber(summary.totalQuantity)
                                )
                                KeyValueRow(
                                    label = strings.totalStockAmountLabel,
                                    value = formatInr(summary.totalStockAmount)
                                )
                                KeyValueRow(
                                    label = strings.averagePurchaseRateLabel,
                                    value = formatInr(summary.averagePurchaseRate, includeDecimals = true)
                                )
                                KeyValueRow(
                                    label = strings.soldQuantityLabel,
                                    value = formatNumber(summary.soldQuantity)
                                )
                                KeyValueRow(
                                    label = strings.deadQuantityLabel,
                                    value = formatNumber(summary.deadQuantity),
                                    valueColor = RedAccent
                                )
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                KeyValueRow(
                                    label = strings.remainingStockLabel,
                                    value = "${formatNumber(summary.remainingStock)} ${strings.birdsUnit}",
                                    valueColor = EmeraldPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Progress Bar Preview
            item {
                StockStatusProgressCard(stockSummary = summary, strings = strings)
            }

            // Update / Add New Stock CTA
            item {
                Button(
                    onClick = { showAddStockDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("add_new_stock_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddCircleOutline,
                        contentDescription = strings.addNewStockBtn
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.addNewStockBtn,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Immutable Purchase Batch History
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = strings.stockBatchHistoryTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = NavyHeader,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        uiState.snapshot.stockBatches.reversed().forEach { batch ->
                            KeyValueRow(
                                label = "${batch.date} • ${formatNumber(batch.quantity)} ${strings.birdsUnit} @ ${formatInr(batch.ratePerUnit)}",
                                value = formatInr(batch.totalAmount),
                                valueColor = if (batch.isPreviousStock) NavyHeader else EmeraldPrimary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddStockDialog) {
        StockInputDialog(
            title = strings.updateStockTitle,
            initialQty = "",
            initialRate = summary.newStockRate.toInt().toString(),
            initialDate = uiState.snapshot.currentDate,
            strings = strings,
            onDismiss = { showAddStockDialog = false },
            onConfirm = { qty, rate, date ->
                onAddNewStock(qty, rate, date)
                showAddStockDialog = false
            }
        )
    }

    if (showEditPreviousDialog) {
        StockInputDialog(
            title = strings.editPreviousStockBtn,
            initialQty = summary.previousStockQty.toString(),
            initialRate = summary.previousStockRate.toInt().toString(),
            initialDate = summary.previousStockDate,
            strings = strings,
            onDismiss = { showEditPreviousDialog = false },
            onConfirm = { qty, rate, date ->
                onUpdatePreviousStock(qty, rate, date)
                showEditPreviousDialog = false
            }
        )
    }
}

@Composable
private fun StockInputDialog(
    title: String,
    initialQty: String,
    initialRate: String,
    initialDate: String,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onConfirm: (Int, Double, String) -> Unit
) {
    var qtyText by remember { mutableStateOf(initialQty) }
    var rateText by remember { mutableStateOf(initialRate) }
    var dateText by remember { mutableStateOf(initialDate) }

    val parsedQty = qtyText.toIntOrNull() ?: 0
    val parsedRate = rateText.toDoubleOrNull() ?: 0.0
    val previewTotal = parsedQty * parsedRate

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = NavyHeader
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter { ch -> ch.isDigit() } },
                    label = { Text(strings.enterQuantityHint) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stock_qty_input")
                )
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text(strings.enterRateHint) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stock_rate_input")
                )
                OutlinedTextField(
                    value = dateText,
                    onValueChange = { dateText = it },
                    label = { Text(strings.purchaseDateLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = GreenTint,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.totalAmountLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldDark
                        )
                        Text(
                            text = formatInr(previewTotal),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldPrimary
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(parsedQty, parsedRate, dateText) },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier.testTag("save_stock_confirm_btn")
            ) {
                Text(strings.saveStockBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelBtn)
            }
        }
    )
}
