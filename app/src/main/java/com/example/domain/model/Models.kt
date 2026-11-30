package com.example.domain.model

enum class StockAlertLevel {
    HEALTHY,
    LOW,
    CRITICAL
}

enum class PaymentMethod {
    CASH,
    UPI,
    BANK
}

enum class TransactionType {
    PURCHASE,
    PAYMENT,
    INVOICE
}

enum class ReportCategory {
    DAILY_SALES,
    DAILY_PURCHASE,
    MONTHLY_SALES,
    MONTHLY_PROFIT,
    CUSTOMER_OUTSTANDING,
    STOCK_REPORT,
    MORTALITY_REPORT,
    PAYMENT_COLLECTION
}

enum class DateFilterOption {
    ALL,
    TODAY,
    LAST_7_DAYS,
    THIS_MONTH
}

data class BusinessProfile(
    val name: String = "Poultry Business",
    val subtitle: String = "Stock & Billing Manager",
    val phone: String = "+91 98390 11223",
    val address: String = "Mandi Road, Hardoi, UP"
)

data class StockBatch(
    val id: String,
    val date: String,
    val quantity: Int,
    val ratePerUnit: Double,
    val isPreviousStock: Boolean
) {
    val totalAmount: Double get() = quantity * ratePerUnit
}

data class StockSummary(
    val previousStockQty: Int,
    val previousStockRate: Double,
    val previousStockAmount: Double,
    val previousStockDate: String,
    val newStockQty: Int,
    val newStockRate: Double,
    val newStockAmount: Double,
    val newStockDate: String,
    val totalQuantity: Int,
    val totalStockAmount: Double,
    val averagePurchaseRate: Double,
    val soldQuantity: Int,
    val deadQuantity: Int,
    val remainingStock: Int,
    val capacityTarget: Int = 4000
) {
    val remainingStockValue: Double
        get() = remainingStock * averagePurchaseRate

    val progressFraction: Float
        get() = if (capacityTarget <= 0) 0f else (remainingStock.toFloat() / capacityTarget.toFloat()).coerceIn(0f, 1f)

    val progressPercent: Int
        get() = (progressFraction * 100).toInt()

    val alertLevel: StockAlertLevel
        get() = when {
            progressFraction < 0.25f -> StockAlertLevel.CRITICAL
            progressFraction <= 0.50f -> StockAlertLevel.LOW
            else -> StockAlertLevel.HEALTHY
        }
}

data class SaleEntry(
    val id: String,
    val productName: String = "Broiler Poultry",
    val companyName: String = "Poultry Business",
    val date: String,
    val timeLabel: String,
    val quantity: Int,
    val saleRate: Double,
    val totalAmount: Double,
    val purchaseCost: Double,
    val profit: Double,
    val customerId: String?,
    val customerName: String,
    val cashReceivedAmount: Double = 0.0,
    val linkedTransactionId: String? = null
)

data class MortalityEntry(
    val id: String,
    val date: String,
    val quantity: Int,
    val reason: String,
    val estimatedLoss: Double
)

data class CustomerTransaction(
    val id: String,
    val customerId: String,
    val date: String,
    val type: TransactionType,
    val quantity: Int = 0,
    val rate: Double = 0.0,
    val amount: Double,
    val paymentMethod: PaymentMethod? = null,
    val note: String = "",
    val invoiceNumber: String? = null
)

data class InvoiceRecord(
    val invoiceNumber: String,
    val date: String,
    val customerId: String,
    val customerName: String,
    val customerPhone: String,
    val customerAddress: String,
    val quantity: Int,
    val rate: Double,
    val totalAmount: Double,
    val previousBalance: Double,
    val paymentReceived: Double,
    val remainingBalance: Double,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val pdfPath: String? = null
)

data class Customer(
    val id: String,
    val name: String,
    val phone: String,
    val address: String,
    val previousBalance: Double,
    val todayPurchasedQty: Int,
    val todayRate: Double,
    val todayTotalAmount: Double,
    val todayPayment: Double,
    val pendingBalance: Double,
    val transactions: List<CustomerTransaction>
) {
    val totalWithToday: Double get() = previousBalance + todayTotalAmount
    val finalBalance: Double get() = pendingBalance
}

data class TrendPoint(
    val label: String,
    val value: Float
)

data class MonthlySummaryRow(
    val monthLabel: String,
    val totalSalesAmount: Double,
    val totalPurchaseAmount: Double,
    val totalProfit: Double,
    val birdsSold: Int
)

data class BusinessSnapshot(
    val profile: BusinessProfile,
    val currentDate: String,
    val stockBatches: List<StockBatch>,
    val stockSummary: StockSummary,
    val sales: List<SaleEntry>,
    val mortalityEntries: List<MortalityEntry>,
    val customers: List<Customer>,
    val invoices: List<InvoiceRecord>,
    val historicalCashReceivedToday: Double,
    val historicalProfitBeforeToday: Double,
    val monthlySummaries: List<MonthlySummaryRow>
) {
    val todaySalesQty: Int
        get() = sales.filter { it.date == currentDate }.sumOf { it.quantity }

    val todaySalesAmount: Double
        get() = sales.filter { it.date == currentDate }.sumOf { it.totalAmount }

    val todayPurchaseCost: Double
        get() = sales.filter { it.date == currentDate }.sumOf { it.purchaseCost }

    val todayProfit: Double
        get() = sales.filter { it.date == currentDate }.sumOf { it.profit }

    val todayMortalityQty: Int
        get() = mortalityEntries.filter { it.date == currentDate }.sumOf { it.quantity }

    val totalCashReceivedToday: Double
        get() = historicalCashReceivedToday

    val totalUdhaari: Double
        get() = customers.sumOf { it.pendingBalance }

    val totalProfit: Double
        get() = historicalProfitBeforeToday + todayProfit
}
