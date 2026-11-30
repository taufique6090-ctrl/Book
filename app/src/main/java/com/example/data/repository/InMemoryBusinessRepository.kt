package com.example.data.repository

import com.example.data.local.PersistedBusinessData
import com.example.data.local.SnapshotStorage
import com.example.domain.model.BusinessProfile
import com.example.domain.model.BusinessSnapshot
import com.example.domain.model.Customer
import com.example.domain.model.CustomerTransaction
import com.example.domain.model.InvoiceRecord
import com.example.domain.model.MonthlySummaryRow
import com.example.domain.model.MortalityEntry
import com.example.domain.model.PaymentMethod
import com.example.domain.model.SaleEntry
import com.example.domain.model.StockBatch
import com.example.domain.model.StockSummary
import com.example.domain.model.TransactionType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID
import kotlin.math.abs

class InMemoryBusinessRepository(
    private val storage: SnapshotStorage? = null
) : BusinessRepository {

    private var invoiceCounter = 1043
    private val todayDate = "30-11-2026"

    private val _snapshot: MutableStateFlow<BusinessSnapshot>

    init {
        val loaded = storage?.load()
        if (loaded != null) {
            invoiceCounter = loaded.invoiceCounter
            _snapshot = MutableStateFlow(recalculateStock(loaded.snapshot))
        } else {
            val initial = createInitialSnapshot()
            _snapshot = MutableStateFlow(initial)
            persistState(initial)
        }
    }

    override val snapshot: StateFlow<BusinessSnapshot> = _snapshot.asStateFlow()

    private fun persistState(state: BusinessSnapshot) {
        storage?.save(PersistedBusinessData(invoiceCounter = invoiceCounter, snapshot = state))
    }

    private fun updateAndPersist(transform: (BusinessSnapshot) -> BusinessSnapshot) {
        _snapshot.update { current ->
            val updated = transform(current)
            persistState(updated)
            updated
        }
    }

    override fun addNewStock(quantity: Int, rate: Double, date: String): ActionResult<Unit> {
        if (quantity <= 0 || rate <= 0.0) return ActionResult.Error(ActionError.INVALID_INPUT)

        updateAndPersist { current ->
            val newBatch = StockBatch(
                id = UUID.randomUUID().toString(),
                date = date.ifBlank { current.currentDate },
                quantity = quantity,
                ratePerUnit = rate,
                isPreviousStock = false
            )
            val updatedBatches = current.stockBatches + newBatch
            recalculateStock(current.copy(stockBatches = updatedBatches))
        }
        return ActionResult.Success(Unit)
    }

    override fun updatePreviousStock(quantity: Int, rate: Double, date: String): ActionResult<Unit> {
        if (quantity < 0 || rate <= 0.0) return ActionResult.Error(ActionError.INVALID_INPUT)

        updateAndPersist { current ->
            val nonPrevious = current.stockBatches.filterNot { it.isPreviousStock }
            val updatedPrevious = StockBatch(
                id = "batch-prev",
                date = date.ifBlank { "01-11-2026" },
                quantity = quantity,
                ratePerUnit = rate,
                isPreviousStock = true
            )
            recalculateStock(current.copy(stockBatches = listOf(updatedPrevious) + nonPrevious))
        }
        return ActionResult.Success(Unit)
    }

    override fun addSaleEntry(
        productName: String,
        companyName: String,
        customerName: String,
        date: String,
        quantity: Int,
        saleRate: Double,
        customerId: String?,
        paymentReceived: Double,
        paymentMethod: PaymentMethod,
        note: String
    ): ActionResult<Unit> {
        val current = _snapshot.value
        val cleanProduct = productName.trim().ifBlank { "Broiler Poultry" }
        val cleanCompany = companyName.trim().ifBlank { current.profile.name }
        val cleanDate = date.trim().ifBlank { current.currentDate }

        val matchedCustomer = customerId?.let { id -> current.customers.find { it.id == id } }
            ?: current.customers.find { it.name.equals(customerName.trim(), ignoreCase = true) }

        val cleanCustomerName = matchedCustomer?.name
            ?: customerName.trim().ifBlank { "Walk-in Cash Sale" }

        if (quantity <= 0 || saleRate <= 0.0 || paymentReceived < 0.0) {
            return ActionResult.Error(ActionError.INVALID_INPUT)
        }
        if (quantity > current.stockSummary.remainingStock) {
            return ActionResult.Error(ActionError.INSUFFICIENT_STOCK)
        }
        if (isDuplicateSale(
                sales = current.sales,
                excludeSaleId = null,
                productName = cleanProduct,
                companyName = cleanCompany,
                customerName = cleanCustomerName,
                date = cleanDate,
                quantity = quantity,
                saleRate = saleRate
            )
        ) {
            return ActionResult.Error(ActionError.DUPLICATE_SALE)
        }

        val totalAmount = quantity * saleRate
        val purchaseCost = quantity * current.stockSummary.averagePurchaseRate
        val profit = totalAmount - purchaseCost
        val txId = if (matchedCustomer != null) UUID.randomUUID().toString() else null
        val cashIncrement = if (matchedCustomer == null) totalAmount else paymentReceived

        val newSale = SaleEntry(
            id = UUID.randomUUID().toString(),
            productName = cleanProduct,
            companyName = cleanCompany,
            date = cleanDate,
            timeLabel = "Just now",
            quantity = quantity,
            saleRate = saleRate,
            totalAmount = totalAmount,
            purchaseCost = purchaseCost,
            profit = profit,
            customerId = matchedCustomer?.id,
            customerName = cleanCustomerName,
            cashReceivedAmount = cashIncrement,
            linkedTransactionId = txId
        )

        updateAndPersist { state ->
            val updatedCustomers = if (matchedCustomer != null && txId != null) {
                val txPurchase = CustomerTransaction(
                    id = txId,
                    customerId = matchedCustomer.id,
                    date = cleanDate,
                    type = TransactionType.PURCHASE,
                    quantity = quantity,
                    rate = saleRate,
                    amount = totalAmount,
                    note = note.ifBlank { "$cleanProduct ($quantity @ ₹${saleRate.toInt()})" }
                )
                val newTxs = buildList {
                    add(txPurchase)
                    if (paymentReceived > 0) {
                        add(
                            CustomerTransaction(
                                id = UUID.randomUUID().toString(),
                                customerId = matchedCustomer.id,
                                date = cleanDate,
                                type = TransactionType.PAYMENT,
                                amount = paymentReceived,
                                paymentMethod = paymentMethod,
                                note = note.ifBlank { "Payment via ${paymentMethod.name}" }
                            )
                        )
                    }
                    addAll(matchedCustomer.transactions)
                }
                val newPending = (matchedCustomer.pendingBalance + totalAmount - paymentReceived).coerceAtLeast(0.0)
                state.customers.map {
                    if (it.id == matchedCustomer.id) {
                        it.copy(
                            todayPurchasedQty = if (cleanDate == state.currentDate) it.todayPurchasedQty + quantity else it.todayPurchasedQty,
                            todayRate = saleRate,
                            todayTotalAmount = if (cleanDate == state.currentDate) it.todayTotalAmount + totalAmount else it.todayTotalAmount,
                            todayPayment = if (cleanDate == state.currentDate) it.todayPayment + paymentReceived else it.todayPayment,
                            pendingBalance = newPending,
                            transactions = newTxs
                        )
                    } else it
                }
            } else {
                state.customers
            }

            val withSale = state.copy(
                sales = listOf(newSale) + state.sales,
                customers = updatedCustomers,
                historicalCashReceivedToday = if (cleanDate == state.currentDate) {
                    state.historicalCashReceivedToday + cashIncrement
                } else {
                    state.historicalCashReceivedToday
                }
            )
            recalculateStock(withSale)
        }
        return ActionResult.Success(Unit)
    }

    override fun updateSaleEntry(
        saleId: String,
        productName: String,
        companyName: String,
        customerName: String,
        date: String,
        quantity: Int,
        saleRate: Double
    ): ActionResult<Unit> {
        val current = _snapshot.value
        val oldSale = current.sales.find { it.id == saleId }
            ?: return ActionResult.Error(ActionError.SALE_NOT_FOUND)

        val cleanProduct = productName.trim()
        val cleanCompany = companyName.trim()
        val cleanDate = date.trim()
        if (cleanProduct.isBlank() || cleanCompany.isBlank() || cleanDate.isBlank() || quantity <= 0 || saleRate <= 0.0) {
            return ActionResult.Error(ActionError.INVALID_INPUT)
        }

        val restoredAvailableStock = current.stockSummary.remainingStock + oldSale.quantity
        if (quantity > restoredAvailableStock) {
            return ActionResult.Error(ActionError.INSUFFICIENT_STOCK)
        }

        val matchedCustomer = current.customers.find {
            it.name.equals(customerName.trim(), ignoreCase = true)
        }
        val cleanCustomerName = matchedCustomer?.name
            ?: customerName.trim().ifBlank { "Walk-in Cash Sale" }

        if (isDuplicateSale(
                sales = current.sales,
                excludeSaleId = saleId,
                productName = cleanProduct,
                companyName = cleanCompany,
                customerName = cleanCustomerName,
                date = cleanDate,
                quantity = quantity,
                saleRate = saleRate
            )
        ) {
            return ActionResult.Error(ActionError.DUPLICATE_SALE)
        }

        updateAndPersist { state ->
            val oldCustomer = oldSale.customerId?.let { cid -> state.customers.find { it.id == cid } }
            val oldLinkedInvoiceNumber = oldSale.linkedTransactionId?.let { txId ->
                oldCustomer?.transactions?.find { it.id == txId }?.invoiceNumber
            }

            // Step 1: Reverse old sale from customer & cash (preserving all payment transactions!)
            val reversedState = reverseSaleImpact(state, oldSale, clampZero = false)

            // Step 2: Recompute financial amounts using unit purchase cost
            val unitCost = if (oldSale.quantity > 0) {
                oldSale.purchaseCost / oldSale.quantity
            } else {
                reversedState.stockSummary.averagePurchaseRate
            }
            val newTotalAmount = quantity * saleRate
            val newPurchaseCost = quantity * unitCost
            val newProfit = newTotalAmount - newPurchaseCost

            val newCashAmount = if (matchedCustomer == null) newTotalAmount else 0.0
            val newLinkedTxId = if (matchedCustomer != null) {
                oldSale.linkedTransactionId ?: UUID.randomUUID().toString()
            } else null

            val updatedSale = oldSale.copy(
                productName = cleanProduct,
                companyName = cleanCompany,
                date = cleanDate,
                quantity = quantity,
                saleRate = saleRate,
                totalAmount = newTotalAmount,
                purchaseCost = newPurchaseCost,
                profit = newProfit,
                customerId = matchedCustomer?.id,
                customerName = cleanCustomerName,
                cashReceivedAmount = newCashAmount,
                linkedTransactionId = newLinkedTxId
            )

            // Step 3: Apply new sale to matched customer (if credit customer account)
            val updatedCustomers = if (matchedCustomer != null && newLinkedTxId != null) {
                reversedState.customers.map { c ->
                    if (c.id == matchedCustomer.id) {
                        val purchaseTx = CustomerTransaction(
                            id = newLinkedTxId,
                            customerId = c.id,
                            date = cleanDate,
                            type = if (oldLinkedInvoiceNumber != null) TransactionType.INVOICE else TransactionType.PURCHASE,
                            quantity = quantity,
                            rate = saleRate,
                            amount = newTotalAmount,
                            invoiceNumber = oldLinkedInvoiceNumber,
                            note = if (oldLinkedInvoiceNumber != null) {
                                "Invoice #$oldLinkedInvoiceNumber ($quantity Birds @ ₹${saleRate.toInt()})"
                            } else {
                                "$cleanProduct ($quantity @ ₹${saleRate.toInt()})"
                            }
                        )
                        c.copy(
                            todayPurchasedQty = if (cleanDate == reversedState.currentDate) c.todayPurchasedQty + quantity else c.todayPurchasedQty,
                            todayRate = saleRate,
                            todayTotalAmount = if (cleanDate == reversedState.currentDate) c.todayTotalAmount + newTotalAmount else c.todayTotalAmount,
                            pendingBalance = (c.pendingBalance + newTotalAmount).coerceAtLeast(0.0),
                            transactions = listOf(purchaseTx) + c.transactions
                        )
                    } else {
                        c.copy(pendingBalance = c.pendingBalance.coerceAtLeast(0.0))
                    }
                }
            } else {
                reversedState.customers.map { it.copy(pendingBalance = it.pendingBalance.coerceAtLeast(0.0)) }
            }

            val updatedInvoices = if (oldLinkedInvoiceNumber != null) {
                reversedState.invoices.map { inv ->
                    if (inv.invoiceNumber == oldLinkedInvoiceNumber) {
                        inv.copy(
                            date = cleanDate,
                            quantity = quantity,
                            rate = saleRate,
                            totalAmount = newTotalAmount,
                            remainingBalance = (inv.previousBalance + newTotalAmount - inv.paymentReceived).coerceAtLeast(0.0)
                        )
                    } else inv
                }
            } else reversedState.invoices

            val updatedSales = reversedState.sales.map { if (it.id == saleId) updatedSale else it }
            val cashAdjusted = if (cleanDate == reversedState.currentDate) {
                reversedState.historicalCashReceivedToday + newCashAmount
            } else {
                reversedState.historicalCashReceivedToday
            }

            recalculateStock(
                reversedState.copy(
                    sales = updatedSales,
                    customers = updatedCustomers,
                    invoices = updatedInvoices,
                    historicalCashReceivedToday = cashAdjusted
                )
            )
        }
        return ActionResult.Success(Unit)
    }

    override fun deleteSaleEntry(saleId: String): ActionResult<Unit> {
        val current = _snapshot.value
        val targetSale = current.sales.find { it.id == saleId }
            ?: return ActionResult.Error(ActionError.SALE_NOT_FOUND)

        updateAndPersist { state ->
            val reversedState = reverseSaleImpact(state, targetSale)
            val remainingSales = reversedState.sales.filterNot { it.id == saleId }
            recalculateStock(reversedState.copy(sales = remainingSales))
        }
        return ActionResult.Success(Unit)
    }

    /**
     * Reverses ONLY the stock/cash/purchase-debit impact of [sale],
     * strictly preserving all customer PAYMENT records.
     */
    private fun reverseSaleImpact(
        state: BusinessSnapshot,
        sale: SaleEntry,
        clampZero: Boolean = true
    ): BusinessSnapshot {
        val updatedCustomers = if (sale.customerId != null) {
            state.customers.map { c ->
                if (c.id == sale.customerId) {
                    val filteredTxs = if (sale.linkedTransactionId != null) {
                        c.transactions.filterNot {
                            it.id == sale.linkedTransactionId && it.type != TransactionType.PAYMENT
                        }
                    } else {
                        c.transactions
                    }
                    val wasToday = sale.date == state.currentDate
                    val rawPending = c.pendingBalance - sale.totalAmount
                    c.copy(
                        todayPurchasedQty = if (wasToday) (c.todayPurchasedQty - sale.quantity).coerceAtLeast(0) else c.todayPurchasedQty,
                        todayTotalAmount = if (wasToday) (c.todayTotalAmount - sale.totalAmount).coerceAtLeast(0.0) else c.todayTotalAmount,
                        pendingBalance = if (clampZero) rawPending.coerceAtLeast(0.0) else rawPending,
                        transactions = filteredTxs
                    )
                } else c
            }
        } else {
            state.customers
        }

        val updatedCash = if (sale.date == state.currentDate) {
            (state.historicalCashReceivedToday - sale.cashReceivedAmount).coerceAtLeast(0.0)
        } else {
            state.historicalCashReceivedToday
        }

        return state.copy(
            customers = updatedCustomers,
            historicalCashReceivedToday = updatedCash
        )
    }

    private fun isDuplicateSale(
        sales: List<SaleEntry>,
        excludeSaleId: String?,
        productName: String,
        companyName: String,
        customerName: String,
        date: String,
        quantity: Int,
        saleRate: Double
    ): Boolean {
        return sales.any { existing ->
            existing.id != excludeSaleId &&
                existing.productName.equals(productName, ignoreCase = true) &&
                existing.companyName.equals(companyName, ignoreCase = true) &&
                existing.customerName.equals(customerName, ignoreCase = true) &&
                existing.date == date &&
                existing.quantity == quantity &&
                abs(existing.saleRate - saleRate) < 0.01
        }
    }

    override fun addMortality(quantity: Int, reason: String): ActionResult<Unit> {
        val current = _snapshot.value
        if (quantity <= 0) return ActionResult.Error(ActionError.INVALID_INPUT)
        if (quantity > current.stockSummary.remainingStock) {
            return ActionResult.Error(ActionError.INSUFFICIENT_STOCK)
        }

        val entry = MortalityEntry(
            id = UUID.randomUUID().toString(),
            date = current.currentDate,
            quantity = quantity,
            reason = reason.ifBlank { "Natural / Heat Stress" },
            estimatedLoss = quantity * current.stockSummary.averagePurchaseRate
        )

        updateAndPersist { state ->
            recalculateStock(state.copy(mortalityEntries = listOf(entry) + state.mortalityEntries))
        }
        return ActionResult.Success(Unit)
    }

    override fun addCustomer(
        name: String,
        phone: String,
        address: String,
        previousBalance: Double
    ): ActionResult<Customer> {
        if (name.isBlank() || phone.isBlank() || previousBalance < 0.0) {
            return ActionResult.Error(ActionError.INVALID_INPUT)
        }
        val customer = Customer(
            id = "cust-${UUID.randomUUID().toString().take(8)}",
            name = name.trim(),
            phone = phone.trim(),
            address = address.trim().ifBlank { "Local Market" },
            previousBalance = previousBalance,
            todayPurchasedQty = 0,
            todayRate = 72.0,
            todayTotalAmount = 0.0,
            todayPayment = 0.0,
            pendingBalance = previousBalance,
            transactions = emptyList()
        )
        updateAndPersist { it.copy(customers = listOf(customer) + it.customers) }
        return ActionResult.Success(customer)
    }

    override fun billCustomerAndCreateInvoice(
        customerId: String,
        quantity: Int,
        rate: Double,
        paymentReceived: Double,
        paymentMethod: PaymentMethod,
        note: String
    ): ActionResult<InvoiceRecord> {
        val current = _snapshot.value
        val customer = current.customers.find { it.id == customerId }
            ?: return ActionResult.Error(ActionError.CUSTOMER_NOT_FOUND)

        if (quantity <= 0 || rate <= 0.0 || paymentReceived < 0.0) {
            return ActionResult.Error(ActionError.INVALID_INPUT)
        }
        if (quantity > current.stockSummary.remainingStock) {
            return ActionResult.Error(ActionError.INSUFFICIENT_STOCK)
        }

        val invNum = "INV-2026-${invoiceCounter++}"
        val billAmount = quantity * rate
        val prevBalanceBeforeBill = customer.pendingBalance
        val remainingAfterBill = (prevBalanceBeforeBill + billAmount - paymentReceived).coerceAtLeast(0.0)
        val purchaseCost = quantity * current.stockSummary.averagePurchaseRate
        val profit = billAmount - purchaseCost
        val txInvoiceId = UUID.randomUUID().toString()

        val invoice = InvoiceRecord(
            invoiceNumber = invNum,
            date = current.currentDate,
            customerId = customer.id,
            customerName = customer.name,
            customerPhone = customer.phone,
            customerAddress = customer.address,
            quantity = quantity,
            rate = rate,
            totalAmount = billAmount,
            previousBalance = prevBalanceBeforeBill,
            paymentReceived = paymentReceived,
            remainingBalance = remainingAfterBill,
            paymentMethod = paymentMethod
        )

        val sale = SaleEntry(
            id = UUID.randomUUID().toString(),
            productName = "Broiler Poultry",
            companyName = current.profile.name,
            date = current.currentDate,
            timeLabel = "Billed ($invNum)",
            quantity = quantity,
            saleRate = rate,
            totalAmount = billAmount,
            purchaseCost = purchaseCost,
            profit = profit,
            customerId = customer.id,
            customerName = customer.name,
            cashReceivedAmount = 0.0,
            linkedTransactionId = txInvoiceId
        )

        updateAndPersist { state ->
            val txList = buildList {
                add(
                    CustomerTransaction(
                        id = txInvoiceId,
                        customerId = customer.id,
                        date = state.currentDate,
                        type = TransactionType.INVOICE,
                        quantity = quantity,
                        rate = rate,
                        amount = billAmount,
                        invoiceNumber = invNum,
                        note = "Invoice #$invNum ($quantity Birds @ ₹${rate.toInt()})"
                    )
                )
                if (paymentReceived > 0) {
                    add(
                        CustomerTransaction(
                            id = UUID.randomUUID().toString(),
                            customerId = customer.id,
                            date = state.currentDate,
                            type = TransactionType.PAYMENT,
                            amount = paymentReceived,
                            paymentMethod = paymentMethod,
                            note = note.ifBlank { "Payment against #$invNum" }
                        )
                    )
                }
                addAll(customer.transactions)
            }

            val updatedCustomers = state.customers.map { c ->
                if (c.id == customer.id) {
                    c.copy(
                        todayPurchasedQty = c.todayPurchasedQty + quantity,
                        todayRate = rate,
                        todayTotalAmount = c.todayTotalAmount + billAmount,
                        todayPayment = c.todayPayment + paymentReceived,
                        pendingBalance = remainingAfterBill,
                        transactions = txList
                    )
                } else c
            }

            val updated = state.copy(
                sales = listOf(sale) + state.sales,
                customers = updatedCustomers,
                invoices = listOf(invoice) + state.invoices,
                historicalCashReceivedToday = state.historicalCashReceivedToday + paymentReceived
            )
            recalculateStock(updated)
        }
        return ActionResult.Success(invoice)
    }

    override fun recordCustomerPayment(
        customerId: String,
        amount: Double,
        date: String,
        method: PaymentMethod,
        note: String
    ): ActionResult<Unit> {
        if (amount <= 0.0) return ActionResult.Error(ActionError.INVALID_INPUT)
        val current = _snapshot.value
        val customer = current.customers.find { it.id == customerId }
            ?: return ActionResult.Error(ActionError.CUSTOMER_NOT_FOUND)

        val paymentTx = CustomerTransaction(
            id = UUID.randomUUID().toString(),
            customerId = customer.id,
            date = date.ifBlank { current.currentDate },
            type = TransactionType.PAYMENT,
            amount = amount,
            paymentMethod = method,
            note = note.ifBlank { "Udhaari Payment (${method.name})" }
        )

        updateAndPersist { state ->
            val updatedCustomers = state.customers.map { c ->
                if (c.id == customer.id) {
                    c.copy(
                        todayPayment = c.todayPayment + amount,
                        pendingBalance = (c.pendingBalance - amount).coerceAtLeast(0.0),
                        transactions = listOf(paymentTx) + c.transactions
                    )
                } else c
            }
            state.copy(
                customers = updatedCustomers,
                historicalCashReceivedToday = state.historicalCashReceivedToday + amount
            )
        }
        return ActionResult.Success(Unit)
    }

    override fun attachInvoicePdfPath(invoiceNumber: String, pdfPath: String) {
        updateAndPersist { state ->
            state.copy(
                invoices = state.invoices.map { inv ->
                    if (inv.invoiceNumber == invoiceNumber) inv.copy(pdfPath = pdfPath) else inv
                }
            )
        }
    }

    private fun recalculateStock(state: BusinessSnapshot): BusinessSnapshot {
        val prevBatches = state.stockBatches.filter { it.isPreviousStock }
        val newBatches = state.stockBatches.filterNot { it.isPreviousStock }

        val prevQty = prevBatches.sumOf { it.quantity }
        val prevAmount = prevBatches.sumOf { it.totalAmount }
        val prevRate = if (prevQty > 0) prevAmount / prevQty else 0.0
        val prevDate = prevBatches.firstOrNull()?.date ?: "01-11-2026"

        val newQty = newBatches.sumOf { it.quantity }
        val newAmount = newBatches.sumOf { it.totalAmount }
        val newRate = newBatches.lastOrNull()?.ratePerUnit ?: 0.0
        val newDate = newBatches.lastOrNull()?.date ?: state.currentDate

        val totalQty = prevQty + newQty
        val totalAmount = prevAmount + newAmount
        val avgRate = if (totalQty > 0) totalAmount / totalQty else 0.0

        val soldQty = state.sales.sumOf { it.quantity }
        val deadQty = state.mortalityEntries.sumOf { it.quantity }
        val remaining = (totalQty - soldQty - deadQty).coerceAtLeast(0)

        return state.copy(
            stockSummary = StockSummary(
                previousStockQty = prevQty,
                previousStockRate = prevRate,
                previousStockAmount = prevAmount,
                previousStockDate = prevDate,
                newStockQty = newQty,
                newStockRate = newRate,
                newStockAmount = newAmount,
                newStockDate = newDate,
                totalQuantity = totalQty,
                totalStockAmount = totalAmount,
                averagePurchaseRate = avgRate,
                soldQuantity = soldQty,
                deadQuantity = deadQty,
                remainingStock = remaining,
                capacityTarget = 4000
            )
        )
    }

    private fun createInitialSnapshot(): BusinessSnapshot {
        val batches = listOf(
            StockBatch(
                id = "batch-prev",
                date = "01-11-2026",
                quantity = 1500,
                ratePerUnit = 60.0,
                isPreviousStock = true
            ),
            StockBatch(
                id = "batch-today",
                date = todayDate,
                quantity = 1000,
                ratePerUnit = 72.0,
                isPreviousStock = false
            )
        )

        val initialSales = listOf(
            SaleEntry(
                id = "sale-1",
                productName = "Live Broiler Birds",
                companyName = "Venky's Poultry Farm",
                date = todayDate,
                timeLabel = "09:30 AM",
                quantity = 500,
                saleRate = 70.0,
                totalAmount = 35000.0,
                purchaseCost = 30000.0,
                profit = 5000.0,
                customerId = "cust-rahul",
                customerName = "Rahul Kumar",
                cashReceivedAmount = 0.0,
                linkedTransactionId = "tx-r1"
            ),
            SaleEntry(
                id = "sale-2",
                productName = "Cobb 400 Broiler",
                companyName = "Suguna Agro",
                date = todayDate,
                timeLabel = "11:15 AM",
                quantity = 300,
                saleRate = 75.3333,
                totalAmount = 22600.0,
                purchaseCost = 18000.0,
                profit = 4600.0,
                customerId = null,
                customerName = "Walk-in Wholesale",
                cashReceivedAmount = 22600.0,
                linkedTransactionId = null
            )
        )

        val initialMortality = listOf(
            MortalityEntry(
                id = "mort-1",
                date = todayDate,
                quantity = 50,
                reason = "Transport & Weather Stress",
                estimatedLoss = 3240.0
            )
        )

        val rahul = Customer(
            id = "cust-rahul",
            name = "Rahul Kumar",
            phone = "+91 98765 43210",
            address = "Hardoi, UP",
            previousBalance = 5000.0,
            todayPurchasedQty = 500,
            todayRate = 70.0,
            todayTotalAmount = 35000.0,
            todayPayment = 20000.0,
            pendingBalance = 20000.0,
            transactions = listOf(
                CustomerTransaction(
                    id = "tx-r1",
                    customerId = "cust-rahul",
                    date = "30-11-2026",
                    type = TransactionType.INVOICE,
                    quantity = 500,
                    rate = 70.0,
                    amount = 35000.0,
                    invoiceNumber = "INV-2026-1042",
                    note = "Purchase: 500 Birds @ ₹70"
                ),
                CustomerTransaction(
                    id = "tx-r2",
                    customerId = "cust-rahul",
                    date = "30-11-2026",
                    type = TransactionType.PAYMENT,
                    amount = 20000.0,
                    paymentMethod = PaymentMethod.UPI,
                    note = "Part payment received via UPI"
                ),
                CustomerTransaction(
                    id = "tx-r3",
                    customerId = "cust-rahul",
                    date = "15-11-2026",
                    type = TransactionType.PAYMENT,
                    amount = 10000.0,
                    paymentMethod = PaymentMethod.CASH,
                    note = "Cash payment settled"
                ),
                CustomerTransaction(
                    id = "tx-r4",
                    customerId = "cust-rahul",
                    date = "01-11-2026",
                    type = TransactionType.PURCHASE,
                    quantity = 300,
                    rate = 70.0,
                    amount = 21000.0,
                    note = "Purchase: 300 Birds @ ₹70"
                )
            )
        )

        val imran = Customer(
            id = "cust-imran",
            name = "Imran Traders",
            phone = "+91 94150 22310",
            address = "Sitapur, UP",
            previousBalance = 9500.0,
            todayPurchasedQty = 0,
            todayRate = 72.0,
            todayTotalAmount = 0.0,
            todayPayment = 0.0,
            pendingBalance = 9500.0,
            transactions = listOf(
                CustomerTransaction(
                    id = "tx-i1",
                    customerId = "cust-imran",
                    date = "25-11-2026",
                    type = TransactionType.PURCHASE,
                    quantity = 250,
                    rate = 70.0,
                    amount = 17500.0,
                    note = "Purchase: 250 Birds @ ₹70"
                ),
                CustomerTransaction(
                    id = "tx-i2",
                    customerId = "cust-imran",
                    date = "27-11-2026",
                    type = TransactionType.PAYMENT,
                    amount = 8000.0,
                    paymentMethod = PaymentMethod.BANK,
                    note = "NEFT Bank Transfer"
                )
            )
        )

        val suresh = Customer(
            id = "cust-suresh",
            name = "Suresh Poultry Mart",
            phone = "+91 97932 11890",
            address = "Shahabad, Hardoi",
            previousBalance = 5500.0,
            todayPurchasedQty = 0,
            todayRate = 72.0,
            todayTotalAmount = 0.0,
            todayPayment = 0.0,
            pendingBalance = 5500.0,
            transactions = listOf(
                CustomerTransaction(
                    id = "tx-s1",
                    customerId = "cust-suresh",
                    date = "22-11-2026",
                    type = TransactionType.PURCHASE,
                    quantity = 200,
                    rate = 68.0,
                    amount = 13600.0,
                    note = "Purchase: 200 Birds @ ₹68"
                ),
                CustomerTransaction(
                    id = "tx-s2",
                    customerId = "cust-suresh",
                    date = "24-11-2026",
                    type = TransactionType.PAYMENT,
                    amount = 8100.0,
                    paymentMethod = PaymentMethod.CASH,
                    note = "Cash payment"
                )
            )
        )

        val initialInvoices = listOf(
            InvoiceRecord(
                invoiceNumber = "INV-2026-1042",
                date = "30-11-2026",
                customerId = "cust-rahul",
                customerName = "Rahul Kumar",
                customerPhone = "+91 98765 43210",
                customerAddress = "Hardoi, UP",
                quantity = 500,
                rate = 70.0,
                totalAmount = 35000.0,
                previousBalance = 5000.0,
                paymentReceived = 20000.0,
                remainingBalance = 20000.0,
                paymentMethod = PaymentMethod.UPI
            )
        )

        val monthlySummaries = listOf(
            MonthlySummaryRow(
                monthLabel = "November 2026",
                totalSalesAmount = 225000.0,
                totalPurchaseAmount = 180000.0,
                totalProfit = 45000.0,
                birdsSold = 3150
            ),
            MonthlySummaryRow(
                monthLabel = "October 2026",
                totalSalesAmount = 198400.0,
                totalPurchaseAmount = 161200.0,
                totalProfit = 37200.0,
                birdsSold = 2840
            )
        )

        val base = BusinessSnapshot(
            profile = BusinessProfile(),
            currentDate = todayDate,
            stockBatches = batches,
            stockSummary = StockSummary(
                previousStockQty = 1500,
                previousStockRate = 60.0,
                previousStockAmount = 90000.0,
                previousStockDate = "01-11-2026",
                newStockQty = 1000,
                newStockRate = 72.0,
                newStockAmount = 72000.0,
                newStockDate = todayDate,
                totalQuantity = 2500,
                totalStockAmount = 162000.0,
                averagePurchaseRate = 64.80,
                soldQuantity = 800,
                deadQuantity = 50,
                remainingStock = 1650
            ),
            sales = initialSales,
            mortalityEntries = initialMortality,
            customers = listOf(rahul, imran, suresh),
            invoices = initialInvoices,
            historicalCashReceivedToday = 50000.0,
            historicalProfitBeforeToday = 6000.0,
            monthlySummaries = monthlySummaries
        )
        return recalculateStock(base)
    }
}
