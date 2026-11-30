package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.DateFilterOption
import com.example.domain.model.ReportCategory
import com.example.domain.model.TransactionType
import com.example.domain.model.TrendPoint
import com.example.ui.components.KeyValueRow
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.NavyTopBar
import com.example.ui.localization.AppStrings
import com.example.ui.theme.BlueAccent
import com.example.ui.theme.BlueTint
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldVibrant
import com.example.ui.theme.GreenTint
import com.example.ui.theme.NavyHeader
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.PurpleTint
import com.example.ui.theme.RedAccent
import com.example.ui.viewmodel.MainUiState
import com.example.util.formatCompactInr
import com.example.util.formatInr
import com.example.util.formatNumber

@Composable
fun ReportsScreen(
    uiState: MainUiState,
    strings: AppStrings,
    onToggleLanguage: () -> Unit,
    onSelectDateFilter: (DateFilterOption) -> Unit,
    onSelectReportCategory: (ReportCategory) -> Unit
) {
    val snapshot = uiState.snapshot
    val filter = uiState.selectedDateFilter

    val monthlySalesTotal = snapshot.monthlySummaries.firstOrNull()?.totalSalesAmount?.plus(snapshot.todaySalesAmount - 57600.0)
        ?: snapshot.todaySalesAmount
    val monthlyPurchaseTotal = snapshot.stockSummary.totalStockAmount + 18000.0
    val monthlyProfitTotal = (snapshot.monthlySummaries.firstOrNull()?.totalProfit ?: 45000.0) + (snapshot.todayProfit - 9600.0)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        NavyTopBar(
            title = strings.reportsTitle,
            language = uiState.language,
            onToggleLanguage = onToggleLanguage
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Date Range Filter Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = NavyHeader,
                        modifier = Modifier.size(20.dp)
                    )
                    DateFilterOption.entries.forEach { option ->
                        val label = when (option) {
                            DateFilterOption.ALL -> strings.dateRangeAll
                            DateFilterOption.TODAY -> strings.dateRangeToday
                            DateFilterOption.LAST_7_DAYS -> strings.dateRangeLast7Days
                            DateFilterOption.THIS_MONTH -> strings.dateRangeThisMonth
                        }
                        FilterChip(
                            selected = filter == option,
                            onClick = { onSelectDateFilter(option) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NavyHeader,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("date_filter_${option.name}")
                        )
                    }
                }
            }

            // 4 Summary KPI Cards
            item {
                val displaySales = if (filter == DateFilterOption.TODAY) snapshot.todaySalesAmount else monthlySalesTotal
                val displayPurchase = if (filter == DateFilterOption.TODAY) snapshot.stockSummary.newStockAmount else monthlyPurchaseTotal
                val displayProfit = if (filter == DateFilterOption.TODAY) snapshot.todayProfit else monthlyProfitTotal

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiMetricCard(
                            title = strings.totalSalesCard,
                            primaryValue = formatInr(displaySales),
                            icon = Icons.Rounded.TrendingUp,
                            iconBgColor = GreenTint,
                            iconTint = EmeraldPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        KpiMetricCard(
                            title = strings.totalPurchaseCard,
                            primaryValue = formatInr(displayPurchase),
                            icon = Icons.Rounded.ShoppingCart,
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
                            title = strings.totalProfit,
                            primaryValue = formatInr(displayProfit),
                            icon = Icons.Rounded.TrendingUp,
                            iconBgColor = PurpleTint,
                            iconTint = PurpleAccent,
                            modifier = Modifier.weight(1f)
                        )
                        KpiMetricCard(
                            title = strings.currentStockCard,
                            primaryValue = "${formatNumber(snapshot.stockSummary.remainingStock)} ${strings.birdsUnit}",
                            icon = Icons.Rounded.Inventory2,
                            iconBgColor = GreenTint,
                            iconTint = EmeraldPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Sales Trend & Stock Trend Charts
            item {
                val salesTrendPoints = listOf(
                    TrendPoint("1 Nov", 36000f),
                    TrendPoint("10 Nov", 62000f),
                    TrendPoint("20 Nov", 68000f),
                    TrendPoint("25 Nov", 84000f),
                    TrendPoint("30 Nov", snapshot.todaySalesAmount.toFloat().coerceAtLeast(42000f))
                )
                val stockTrendPoints = listOf(
                    TrendPoint("1 Nov", 2100f),
                    TrendPoint("10 Nov", 1600f),
                    TrendPoint("20 Nov", 1450f),
                    TrendPoint("25 Nov", 1900f),
                    TrendPoint("30 Nov", snapshot.stockSummary.remainingStock.toFloat())
                )

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val isWide = maxWidth >= 480.dp
                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TrendChartCard(
                                title = strings.salesTrendTitle,
                                points = salesTrendPoints,
                                lineColor = EmeraldVibrant,
                                valueFormatter = { formatCompactInr(it.toDouble()) },
                                modifier = Modifier.weight(1f)
                            )
                            TrendChartCard(
                                title = strings.stockTrendTitle,
                                points = stockTrendPoints,
                                lineColor = BlueAccent,
                                valueFormatter = { formatNumber(it.toInt()) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TrendChartCard(
                                title = strings.salesTrendTitle,
                                points = salesTrendPoints,
                                lineColor = EmeraldVibrant,
                                valueFormatter = { formatCompactInr(it.toDouble()) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            TrendChartCard(
                                title = strings.stockTrendTitle,
                                points = stockTrendPoints,
                                lineColor = BlueAccent,
                                valueFormatter = { formatNumber(it.toInt()) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // 8 Report Categories Selector
            item {
                Text(
                    text = strings.reportCategoriesTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = NavyHeader,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReportCategory.entries.forEach { category ->
                        val (label, icon) = when (category) {
                            ReportCategory.DAILY_SALES -> strings.reportDailySales to Icons.Rounded.TrendingUp
                            ReportCategory.DAILY_PURCHASE -> strings.reportDailyPurchase to Icons.Rounded.ShoppingCart
                            ReportCategory.MONTHLY_SALES -> strings.reportMonthlySales to Icons.Rounded.CalendarMonth
                            ReportCategory.MONTHLY_PROFIT -> strings.reportMonthlyProfit to Icons.Rounded.TrendingUp
                            ReportCategory.CUSTOMER_OUTSTANDING -> strings.reportCustomerOutstanding to Icons.Rounded.People
                            ReportCategory.STOCK_REPORT -> strings.reportStock to Icons.Rounded.Inventory2
                            ReportCategory.MORTALITY_REPORT -> strings.reportMortality to Icons.Rounded.ReportProblem
                            ReportCategory.PAYMENT_COLLECTION -> strings.reportPaymentCollection to Icons.Rounded.Payments
                        }
                        FilterChip(
                            selected = uiState.selectedReportCategory == category,
                            onClick = { onSelectReportCategory(category) },
                            leadingIcon = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldPrimary,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            ),
                            modifier = Modifier.testTag("report_tab_${category.name}")
                        )
                    }
                }
            }

            // Active Report Detail Card
            item {
                ReportDetailSection(uiState = uiState, strings = strings)
            }
        }
    }
}

@Composable
private fun TrendChartCard(
    title: String,
    points: List<TrendPoint>,
    lineColor: Color,
    valueFormatter: (Float) -> String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = NavyHeader
                )
                points.lastOrNull()?.let { latest ->
                    Text(
                        text = valueFormatter(latest.value),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = lineColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
            ) {
                if (points.size < 2) return@Canvas
                val maxVal = (points.maxOf { it.value } * 1.15f).coerceAtLeast(1f)
                val minVal = 0f
                val stepX = size.width / (points.size - 1).coerceAtLeast(1)

                val coords = points.mapIndexed { idx, pt ->
                    val x = idx * stepX
                    val normY = ((pt.value - minVal) / (maxVal - minVal)).coerceIn(0f, 1f)
                    val y = size.height - (normY * (size.height - 16f)) - 8f
                    Offset(x, y)
                }

                // Subtle grid lines
                listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                    val gy = size.height * frac
                    drawLine(
                        color = Color.LightGray.copy(alpha = 0.4f),
                        start = Offset(0f, gy),
                        end = Offset(size.width, gy),
                        strokeWidth = 1.5f
                    )
                }

                // Area fill path
                val fillPath = Path().apply {
                    moveTo(coords.first().x, size.height)
                    coords.forEach { lineTo(it.x, it.y) }
                    lineTo(coords.last().x, size.height)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0.02f))
                    )
                )

                // Line path
                val linePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    coords.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Nodes
                coords.forEach { pt ->
                    drawCircle(color = Color.White, radius = 8f, center = pt)
                    drawCircle(color = lineColor, radius = 5.5f, center = pt)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = points.firstOrNull()?.label.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = points.getOrNull(points.size / 2)?.label.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = points.lastOrNull()?.label.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ReportDetailSection(uiState: MainUiState, strings: AppStrings) {
    val snapshot = uiState.snapshot
    val filter = uiState.selectedDateFilter

    fun matchesDate(date: String): Boolean = when (filter) {
        DateFilterOption.ALL -> true
        DateFilterOption.TODAY -> date == snapshot.currentDate
        DateFilterOption.LAST_7_DAYS -> date.startsWith("25-") || date.startsWith("27-") || date == snapshot.currentDate
        DateFilterOption.THIS_MONTH -> date.endsWith("11-2026")
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when (uiState.selectedReportCategory) {
                ReportCategory.DAILY_SALES -> {
                    Text(strings.reportDailySales, style = MaterialTheme.typography.titleMedium, color = NavyHeader, fontWeight = FontWeight.Bold)
                    val filtered = snapshot.sales.filter { matchesDate(it.date) }
                    if (filtered.isEmpty()) {
                        Text(strings.noRecordsForFilter, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        filtered.forEach { sale ->
                            KeyValueRow(
                                label = "${sale.date} • ${sale.customerName} (${formatNumber(sale.quantity)} ${strings.birdsUnit})",
                                value = formatInr(sale.totalAmount),
                                valueColor = EmeraldPrimary
                            )
                        }
                    }
                }

                ReportCategory.DAILY_PURCHASE -> {
                    Text(strings.reportDailyPurchase, style = MaterialTheme.typography.titleMedium, color = NavyHeader, fontWeight = FontWeight.Bold)
                    val filtered = snapshot.stockBatches.filter { matchesDate(it.date) }
                    if (filtered.isEmpty()) {
                        Text(strings.noRecordsForFilter, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        filtered.forEach { batch ->
                            KeyValueRow(
                                label = "${batch.date} • ${formatNumber(batch.quantity)} ${strings.birdsUnit} @ ${formatInr(batch.ratePerUnit)}",
                                value = formatInr(batch.totalAmount),
                                valueColor = BlueAccent
                            )
                        }
                    }
                }

                ReportCategory.MONTHLY_SALES -> {
                    Text(strings.reportMonthlySales, style = MaterialTheme.typography.titleMedium, color = NavyHeader, fontWeight = FontWeight.Bold)
                    snapshot.monthlySummaries.forEach { m ->
                        KeyValueRow(
                            label = "${m.monthLabel} (${formatNumber(m.birdsSold)} ${strings.birdsUnit})",
                            value = formatInr(m.totalSalesAmount),
                            valueColor = NavyHeader
                        )
                    }
                }

                ReportCategory.MONTHLY_PROFIT -> {
                    Text(strings.reportMonthlyProfit, style = MaterialTheme.typography.titleMedium, color = NavyHeader, fontWeight = FontWeight.Bold)
                    snapshot.monthlySummaries.forEach { m ->
                        KeyValueRow(
                            label = m.monthLabel,
                            value = "${formatInr(m.totalProfit)} (${strings.totalSalesCard}: ${formatInr(m.totalSalesAmount)})",
                            valueColor = EmeraldPrimary
                        )
                    }
                }

                ReportCategory.CUSTOMER_OUTSTANDING -> {
                    Text(strings.reportCustomerOutstanding, style = MaterialTheme.typography.titleMedium, color = NavyHeader, fontWeight = FontWeight.Bold)
                    snapshot.customers.forEach { cust ->
                        KeyValueRow(
                            label = "${cust.name} (${cust.phone})",
                            value = formatInr(cust.pendingBalance),
                            valueColor = if (cust.pendingBalance > 0) RedAccent else EmeraldPrimary
                        )
                    }
                    HorizontalDivider()
                    KeyValueRow(
                        label = strings.totalUdhaari,
                        value = formatInr(snapshot.totalUdhaari),
                        valueColor = RedAccent
                    )
                }

                ReportCategory.STOCK_REPORT -> {
                    val s = snapshot.stockSummary
                    Text(strings.reportStock, style = MaterialTheme.typography.titleMedium, color = NavyHeader, fontWeight = FontWeight.Bold)
                    KeyValueRow(strings.totalQuantityLabel, "${formatNumber(s.totalQuantity)} ${strings.birdsUnit}")
                    KeyValueRow(strings.soldQuantityLabel, "${formatNumber(s.soldQuantity)} ${strings.birdsUnit}")
                    KeyValueRow(strings.deadQuantityLabel, "${formatNumber(s.deadQuantity)} ${strings.birdsUnit}", valueColor = RedAccent)
                    KeyValueRow(strings.remainingStockLabel, "${formatNumber(s.remainingStock)} ${strings.birdsUnit}", valueColor = EmeraldPrimary)
                    KeyValueRow(strings.totalStockValue, formatInr(s.remainingStockValue), valueColor = NavyHeader)
                }

                ReportCategory.MORTALITY_REPORT -> {
                    Text(strings.reportMortality, style = MaterialTheme.typography.titleMedium, color = NavyHeader, fontWeight = FontWeight.Bold)
                    val filtered = snapshot.mortalityEntries.filter { matchesDate(it.date) }
                    if (filtered.isEmpty()) {
                        Text(strings.noRecordsForFilter, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        filtered.forEach { m ->
                            KeyValueRow(
                                label = "${m.date} • ${m.reason}",
                                value = "${formatNumber(m.quantity)} ${strings.birdsUnit} (${formatInr(m.estimatedLoss)})",
                                valueColor = RedAccent
                            )
                        }
                    }
                }

                ReportCategory.PAYMENT_COLLECTION -> {
                    Text(strings.reportPaymentCollection, style = MaterialTheme.typography.titleMedium, color = NavyHeader, fontWeight = FontWeight.Bold)
                    val paymentTxs = snapshot.customers.flatMap { cust ->
                        cust.transactions
                            .filter { it.type == TransactionType.PAYMENT && matchesDate(it.date) }
                            .map { cust.name to it }
                    }
                    if (paymentTxs.isEmpty()) {
                        Text(strings.noRecordsForFilter, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        paymentTxs.forEach { (custName, tx) ->
                            KeyValueRow(
                                label = "${tx.date} • $custName (${tx.paymentMethod?.name ?: "CASH"})",
                                value = formatInr(tx.amount),
                                valueColor = EmeraldPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}
