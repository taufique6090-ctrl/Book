package com.example

import com.example.data.repository.ActionError
import com.example.data.repository.ActionResult
import com.example.data.repository.InMemoryBusinessRepository
import com.example.domain.model.PaymentMethod
import com.example.domain.model.StockAlertLevel
import com.example.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BusinessRepositoryTest {

    @Test
    fun initialSnapshot_matchesExpectedTotals() {
        val repo = InMemoryBusinessRepository()
        val snap = repo.snapshot.value

        assertEquals(1500, snap.stockSummary.previousStockQty)
        assertEquals(1000, snap.stockSummary.newStockQty)
        assertEquals(2500, snap.stockSummary.totalQuantity)
        assertEquals(162000.0, snap.stockSummary.totalStockAmount, 0.01)
        assertEquals(64.80, snap.stockSummary.averagePurchaseRate, 0.01)
        assertEquals(800, snap.stockSummary.soldQuantity)
        assertEquals(50, snap.stockSummary.deadQuantity)
        assertEquals(1650, snap.stockSummary.remainingStock)
        assertEquals(StockAlertLevel.LOW, snap.stockSummary.alertLevel)
        assertEquals(35000.0, snap.totalUdhaari, 0.01)
    }

    @Test
    fun addNewStock_increasesRemainingStock_andTurnsHealthy() {
        val repo = InMemoryBusinessRepository()
        val res = repo.addNewStock(quantity = 1000, rate = 70.0, date = "30-11-2026")
        assertTrue(res is ActionResult.Success)

        val summary = repo.snapshot.value.stockSummary
        assertEquals(2650, summary.remainingStock)
        assertEquals(StockAlertLevel.HEALTHY, summary.alertLevel)
    }

    @Test
    fun addSaleAndMortality_decreasesStock_andRejectsOverSelling() {
        val repo = InMemoryBusinessRepository()
        val saleRes = repo.addSaleEntry(
            productName = "Live Broiler",
            companyName = "Venky's",
            customerName = "Walk-in Cash Sale",
            date = "30-11-2026",
            quantity = 700,
            saleRate = 75.0
        )
        assertTrue(saleRes is ActionResult.Success)
        assertEquals(950, repo.snapshot.value.stockSummary.remainingStock)
        assertEquals(StockAlertLevel.CRITICAL, repo.snapshot.value.stockSummary.alertLevel)

        // Duplicate prevention
        val duplicateRes = repo.addSaleEntry(
            productName = "Live Broiler",
            companyName = "Venky's",
            customerName = "Walk-in Cash Sale",
            date = "30-11-2026",
            quantity = 700,
            saleRate = 75.0
        )
        assertEquals(ActionResult.Error(ActionError.DUPLICATE_SALE), duplicateRes)

        val mortRes = repo.addMortality(quantity = 50, reason = "Heat")
        assertTrue(mortRes is ActionResult.Success)
        assertEquals(900, repo.snapshot.value.stockSummary.remainingStock)

        val overSale = repo.addSaleEntry(
            quantity = 1000,
            saleRate = 75.0
        )
        assertEquals(ActionResult.Error(ActionError.INSUFFICIENT_STOCK), overSale)
    }

    @Test
    fun editSale_recalculatesStockProfitAndCustomerBalance_preservingPayments() {
        val repo = InMemoryBusinessRepository()
        // sale-1 is Rahul Kumar: 500 Birds @ 70 = 35,000. Rahul pending = 20,000 (prev 5k + 35k - 20k payment)
        val editRes = repo.updateSaleEntry(
            saleId = "sale-1",
            productName = "Cobb Broiler",
            companyName = "Suguna Farm",
            customerName = "Rahul Kumar",
            date = "30-11-2026",
            quantity = 400,
            saleRate = 75.0
        )
        assertTrue(editRes is ActionResult.Success)

        val snap = repo.snapshot.value
        // Stock restored by 100 (1650 + 500 - 400 = 1750)
        assertEquals(1750, snap.stockSummary.remainingStock)
        assertEquals(700, snap.todaySalesQty)
        // Rahul pending: 20,000 - 35,000 + 30,000 = 15,000
        val rahul = snap.customers.first { it.id == "cust-rahul" }
        assertEquals(15000.0, rahul.pendingBalance, 0.01)
        // Payment records untouched
        assertEquals(2, rahul.transactions.count { it.type == TransactionType.PAYMENT })
    }

    @Test
    fun deleteSale_restoresStockAndRecalculatesCustomerBalance_withoutDeletingPayments() {
        val repo = InMemoryBusinessRepository()
        val deleteRes = repo.deleteSaleEntry("sale-1")
        assertTrue(deleteRes is ActionResult.Success)

        val snap = repo.snapshot.value
        // Stock restored by 500 -> 1650 + 500 = 2150
        assertEquals(2150, snap.stockSummary.remainingStock)
        assertEquals(300, snap.todaySalesQty)
        assertEquals(22600.0, snap.todaySalesAmount, 0.01)
        // Payment records on Rahul remain intact
        val rahul = snap.customers.first { it.id == "cust-rahul" }
        assertEquals(2, rahul.transactions.count { it.type == TransactionType.PAYMENT })
    }

    @Test
    fun customerBillingAndPayment_updatesPendingBalanceAndUdhaari() {
        val repo = InMemoryBusinessRepository()
        val billRes = repo.billCustomerAndCreateInvoice(
            customerId = "cust-rahul",
            quantity = 100,
            rate = 70.0,
            paymentReceived = 2000.0,
            paymentMethod = PaymentMethod.UPI,
            note = "Part pay"
        )
        assertTrue(billRes is ActionResult.Success)
        val rahulAfterBill = repo.snapshot.value.customers.first { it.id == "cust-rahul" }
        assertEquals(25000.0, rahulAfterBill.pendingBalance, 0.01)

        val payRes = repo.recordCustomerPayment(
            customerId = "cust-rahul",
            amount = 5000.0,
            date = "30-11-2026",
            method = PaymentMethod.CASH,
            note = "Cash settled"
        )
        assertTrue(payRes is ActionResult.Success)
        val rahulAfterPay = repo.snapshot.value.customers.first { it.id == "cust-rahul" }
        assertEquals(20000.0, rahulAfterPay.pendingBalance, 0.01)
    }
}
