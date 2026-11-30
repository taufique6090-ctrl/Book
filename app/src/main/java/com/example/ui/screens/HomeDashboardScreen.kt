package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.StockAlertLevel
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.NavyTopBar
import com.example.ui.components.StockStatusProgressCard
import com.example.ui.localization.AppStrings
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberTint
import com.example.ui.theme.BlueAccent
import com.example.ui.theme.BlueTint
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldVibrant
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
fun HomeDashboardScreen(
    uiState: MainUiState,
    strings: AppStrings,
    onToggleLanguage: () -> Unit,
    onNavigateToStock: () -> Unit,
    onNavigateToSelling: () -> Unit,
    onNavigateToBilling: () -> Unit,
    onNavigateToReports: () -> Unit,
    onAlertClick: () -> Unit
) {
    val snapshot = uiState.snapshot
    val summary = snapshot.stockSummary
    val alertCount = if (summary.alertLevel != StockAlertLevel.HEALTHY) 1 else 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        NavyTopBar(
            title = strings.businessName,
            subtitle = strings.businessSubtitle,
            showLogo = true,
            language = uiState.language,
            onToggleLanguage = onToggleLanguage,
            alertCount = alertCount,
            onAlertClick = onAlertClick
        )

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 600.dp

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Hero Green Card: Total Stock Available + Stock Value
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onNavigateToStock)
                            .testTag("hero_stock_card"),
                        shape = RoundedCornerShape(20.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(EmeraldDark, EmeraldPrimary, Color(0xFF147D42))
                                    )
                                )
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.totalStockAvailable,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(verticalAlignment = Alignment.Bottom) {
                                        Text(
                                            text = formatNumber(summary.remainingStock),
                                            style = MaterialTheme.typography.displaySmall.copy(
                                                fontSize = 34.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            ),
                                            color = Color.White
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = strings.birdsUnit,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White.copy(alpha = 0.9f),
                                            modifier = Modifier.padding(bottom = 5.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    // Mini Progress Bar inside Hero
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(10.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color.White.copy(alpha = 0.25f))
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(summary.progressFraction.coerceAtLeast(0.05f))
                                                    .height(10.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Color(0xFF4ADE80))
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "${summary.progressPercent}%",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color.White.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = "${strings.totalStockValue}: ${formatInr(summary.remainingStockValue)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Image(
                                    painter = painterResource(id = R.drawable.img_hero_hen),
                                    contentDescription = strings.totalStockAvailable,
                                    modifier = Modifier
                                        .size(92.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .border(2.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(16.dp)),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                    }
                }

                // KPI Grid (2 columns on compact, 3 columns on wide)
                item {
                    val cards = listOf(
                        Triple(
                            strings.todayPurchase,
                            "${formatNumber(summary.newStockQty)} ${strings.birdsUnit}",
                            formatInr(summary.newStockAmount)
                        ) to Triple(Icons.Rounded.ShoppingCart, BlueTint to BlueAccent, onNavigateToStock),
                        Triple(
                            strings.todaySales,
                            "${formatNumber(snapshot.todaySalesQty)} ${strings.birdsUnit}",
                            formatInr(snapshot.todaySalesAmount)
                        ) to Triple(Icons.Rounded.PointOfSale, GreenTint to GreenAccent, onNavigateToSelling),
                        Triple(
                            strings.cashReceived,
                            formatInr(snapshot.totalCashReceivedToday),
                            strings.navBilling
                        ) to Triple(Icons.Rounded.AccountBalanceWallet, PurpleTint to PurpleAccent, onNavigateToBilling),
                        Triple(
                            strings.totalUdhaari,
                            formatInr(snapshot.totalUdhaari),
                            "${snapshot.customers.count { it.pendingBalance > 0 }} Accounts"
                        ) to Triple(Icons.Rounded.Handshake, AmberTint to AmberAccent, onNavigateToBilling),
                        Triple(
                            strings.totalProfit,
                            formatInr(snapshot.totalProfit),
                            "${strings.profitLabel}: ${formatInr(snapshot.todayProfit)}"
                        ) to Triple(Icons.Rounded.TrendingUp, GreenTint to EmeraldPrimary, onNavigateToReports),
                        Triple(
                            strings.deadMortalityStock,
                            "${formatNumber(summary.deadQuantity)} ${strings.birdsUnit}",
                            "${strings.todaysDeadLabel}: ${snapshot.todayMortalityQty}"
                        ) to Triple(Icons.Rounded.ReportProblem, RedTint to RedAccent, onNavigateToSelling)
                    )

                    val columns = if (isWide) 3 else 2
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        cards.chunked(columns).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowItems.forEach { (textTriple, styleTriple) ->
                                    KpiMetricCard(
                                        title = textTriple.first,
                                        primaryValue = textTriple.second,
                                        secondaryValue = textTriple.third,
                                        icon = styleTriple.first,
                                        iconBgColor = styleTriple.second.first,
                                        iconTint = styleTriple.second.second,
                                        modifier = Modifier.weight(1f),
                                        onClick = styleTriple.third
                                    )
                                }
                                if (rowItems.size < columns) {
                                    repeat(columns - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }

                // Stock Status Progress Bar & Threshold Warning
                item {
                    StockStatusProgressCard(
                        stockSummary = summary,
                        strings = strings
                    )
                }

                // Quick Actions Bar
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = strings.quickActions,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onNavigateToStock,
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("quick_add_stock_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AddShoppingCart,
                                        contentDescription = strings.addPurchaseAction,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = strings.addPurchaseAction,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Button(
                                    onClick = onNavigateToSelling,
                                    colors = ButtonDefaults.buttonColors(containerColor = NavyHeader),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("quick_new_sale_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PointOfSale,
                                        contentDescription = strings.recordSaleAction,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = strings.recordSaleAction,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                OutlinedButton(
                                    onClick = onNavigateToBilling,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, EmeraldPrimary),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("quick_collect_udhaari_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Payments,
                                        contentDescription = strings.collectUdhaariAction,
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = strings.collectUdhaariAction,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EmeraldPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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
