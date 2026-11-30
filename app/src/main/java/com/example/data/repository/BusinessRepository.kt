package com.example.data.repository

import com.example.domain.model.BusinessSnapshot
import com.example.domain.model.Customer
import com.example.domain.model.InvoiceRecord
import com.example.domain.model.PaymentMethod
import kotlinx.coroutines.flow.StateFlow

sealed interface ActionResult<out T> {
    data class Success<T>(val data: T) : ActionResult<T>
    data class Error(val reason: ActionError) : ActionResult<Nothing>
}

enum class ActionError {
    INVALID_INPUT,
    INSUFFICIENT_STOCK,
    CUSTOMER_NOT_FOUND,
    DUPLICATE_SALE,
    SALE_NOT_FOUND
}

interface BusinessRepository {
    val snapshot: StateFlow<BusinessSnapshot>

    fun addNewStock(quantity: Int, rate: Double, date: String): ActionResult<Unit>

    fun updatePreviousStock(quantity: Int, rate: Double, date: String): ActionResult<Unit>

    fun addSaleEntry(
        productName: String = "Broiler Poultry",
        companyName: String = "Poultry Business",
        customerName: String = "Walk-in Cash Sale",
        date: String = "",
        quantity: Int,
        saleRate: Double,
        customerId: String? = null,
        paymentReceived: Double = 0.0,
        paymentMethod: PaymentMethod = PaymentMethod.CASH,
        note: String = ""
    ): ActionResult<Unit>

    fun updateSaleEntry(
        saleId: String,
        productName: String,
        companyName: String,
        customerName: String,
        date: String,
        quantity: Int,
        saleRate: Double
    ): ActionResult<Unit>

    fun deleteSaleEntry(saleId: String): ActionResult<Unit>

    fun addMortality(quantity: Int, reason: String): ActionResult<Unit>

    fun addCustomer(
        name: String,
        phone: String,
        address: String,
        previousBalance: Double
    ): ActionResult<Customer>

    fun billCustomerAndCreateInvoice(
        customerId: String,
        quantity: Int,
        rate: Double,
        paymentReceived: Double,
        paymentMethod: PaymentMethod,
        note: String
    ): ActionResult<InvoiceRecord>

    fun recordCustomerPayment(
        customerId: String,
        amount: Double,
        date: String,
        method: PaymentMethod,
        note: String
    ): ActionResult<Unit>

    fun attachInvoicePdfPath(invoiceNumber: String, pdfPath: String)
}
