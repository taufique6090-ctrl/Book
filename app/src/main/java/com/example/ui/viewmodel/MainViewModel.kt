package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SnapshotStorage
import com.example.data.repository.ActionError
import com.example.data.repository.ActionResult
import com.example.data.repository.BusinessRepository
import com.example.data.repository.InMemoryBusinessRepository
import com.example.domain.model.BusinessSnapshot
import com.example.domain.model.Customer
import com.example.domain.model.DateFilterOption
import com.example.domain.model.InvoiceRecord
import com.example.domain.model.PaymentMethod
import com.example.domain.model.ReportCategory
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.stringsFor
import com.example.util.PdfInvoiceGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class PdfPreviewState(
    val invoice: InvoiceRecord,
    val file: File,
    val pageBitmap: Bitmap?
)

data class MainUiState(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val snapshot: BusinessSnapshot,
    val selectedCustomerId: String = "cust-rahul",
    val selectedReportCategory: ReportCategory = ReportCategory.DAILY_SALES,
    val selectedDateFilter: DateFilterOption = DateFilterOption.THIS_MONTH,
    val pdfPreview: PdfPreviewState? = null,
    val snackbarMessage: String? = null
) {
    val selectedCustomer: Customer?
        get() = snapshot.customers.find { it.id == selectedCustomerId }
            ?: snapshot.customers.firstOrNull()
}

class MainViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val repository: BusinessRepository = InMemoryBusinessRepository(
        storage = SnapshotStorage(application.applicationContext)
    )

    private val _language = MutableStateFlow(AppLanguage.ENGLISH)
    private val _selectedCustomerId = MutableStateFlow("cust-rahul")
    private val _selectedReportCategory = MutableStateFlow(ReportCategory.DAILY_SALES)
    private val _selectedDateFilter = MutableStateFlow(DateFilterOption.THIS_MONTH)
    private val _pdfPreview = MutableStateFlow<PdfPreviewState?>(null)
    private val _snackbarMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<MainUiState> = combine(
        _language,
        repository.snapshot,
        _selectedCustomerId,
        _selectedReportCategory,
        _selectedDateFilter,
        _pdfPreview,
        _snackbarMessage
    ) { values ->
        val language = values[0] as AppLanguage
        val snapshot = values[1] as BusinessSnapshot
        val customerId = values[2] as String
        val reportCategory = values[3] as ReportCategory
        val dateFilter = values[4] as DateFilterOption
        val pdfPreview = values[5] as PdfPreviewState?
        val snackbar = values[6] as String?

        MainUiState(
            language = language,
            snapshot = snapshot,
            selectedCustomerId = customerId,
            selectedReportCategory = reportCategory,
            selectedDateFilter = dateFilter,
            pdfPreview = pdfPreview,
            snackbarMessage = snackbar
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState(snapshot = repository.snapshot.value)
    )

    fun toggleLanguage() {
        _language.value = if (_language.value == AppLanguage.ENGLISH) {
            AppLanguage.HINDI
        } else {
            AppLanguage.ENGLISH
        }
    }

    fun selectCustomer(customerId: String) {
        _selectedCustomerId.value = customerId
    }

    fun selectReportCategory(category: ReportCategory) {
        _selectedReportCategory.value = category
    }

    fun selectDateFilter(filter: DateFilterOption) {
        _selectedDateFilter.value = filter
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun closePdfPreview() {
        _pdfPreview.value = null
    }

    fun addNewStock(quantity: Int, rate: Double, date: String) {
        val strings = stringsFor(_language.value)
        when (val result = repository.addNewStock(quantity, rate, date)) {
            is ActionResult.Success -> _snackbarMessage.value = strings.stockAddedMsg
            is ActionResult.Error -> _snackbarMessage.value = mapError(result.reason)
        }
    }

    fun updatePreviousStock(quantity: Int, rate: Double, date: String) {
        val strings = stringsFor(_language.value)
        when (val result = repository.updatePreviousStock(quantity, rate, date)) {
            is ActionResult.Success -> _snackbarMessage.value = strings.stockUpdatedMsg
            is ActionResult.Error -> _snackbarMessage.value = mapError(result.reason)
        }
    }

    fun addSaleEntry(
        productName: String,
        companyName: String,
        customerName: String,
        date: String,
        quantity: Int,
        saleRate: Double
    ): Boolean {
        return when (
            val result = repository.addSaleEntry(
                productName = productName,
                companyName = companyName,
                customerName = customerName,
                date = date,
                quantity = quantity,
                saleRate = saleRate
            )
        ) {
            is ActionResult.Success -> {
                _snackbarMessage.value = "Sale recorded & stock updated"
                true
            }
            is ActionResult.Error -> {
                _snackbarMessage.value = mapError(result.reason, englishOnly = true)
                false
            }
        }
    }

    fun updateSaleEntry(
        saleId: String,
        productName: String,
        companyName: String,
        customerName: String,
        date: String,
        quantity: Int,
        saleRate: Double
    ): Boolean {
        return when (
            val result = repository.updateSaleEntry(
                saleId = saleId,
                productName = productName,
                companyName = companyName,
                customerName = customerName,
                date = date,
                quantity = quantity,
                saleRate = saleRate
            )
        ) {
            is ActionResult.Success -> {
                _snackbarMessage.value = "Sale updated & balances recalculated"
                true
            }
            is ActionResult.Error -> {
                _snackbarMessage.value = mapError(result.reason, englishOnly = true)
                false
            }
        }
    }

    fun deleteSaleEntry(saleId: String) {
        when (val result = repository.deleteSaleEntry(saleId)) {
            is ActionResult.Success -> {
                _snackbarMessage.value = "Sale deleted & stock restored"
            }
            is ActionResult.Error -> {
                _snackbarMessage.value = mapError(result.reason, englishOnly = true)
            }
        }
    }

    fun addMortality(quantity: Int, reason: String) {
        val strings = stringsFor(_language.value)
        when (val result = repository.addMortality(quantity, reason)) {
            is ActionResult.Success -> _snackbarMessage.value = strings.mortalitySavedMsg
            is ActionResult.Error -> _snackbarMessage.value = mapError(result.reason)
        }
    }

    fun addCustomer(name: String, phone: String, address: String, previousBalance: Double) {
        when (val result = repository.addCustomer(name, phone, address, previousBalance)) {
            is ActionResult.Success -> {
                _selectedCustomerId.value = result.data.id
                _snackbarMessage.value = "${result.data.name} added"
            }
            is ActionResult.Error -> _snackbarMessage.value = mapError(result.reason)
        }
    }

    fun generateBillAndPdf(
        context: Context,
        customerId: String,
        quantity: Int,
        rate: Double,
        paymentReceived: Double,
        paymentMethod: PaymentMethod,
        note: String
    ) {
        val strings = stringsFor(_language.value)
        when (
            val result = repository.billCustomerAndCreateInvoice(
                customerId = customerId,
                quantity = quantity,
                rate = rate,
                paymentReceived = paymentReceived,
                paymentMethod = paymentMethod,
                note = note
            )
        ) {
            is ActionResult.Success -> {
                val invoice = result.data
                _snackbarMessage.value = strings.billAndPdfSavedMsg
                openOrGeneratePdfPreview(context, invoice)
            }
            is ActionResult.Error -> _snackbarMessage.value = mapError(result.reason)
        }
    }

    fun recordPayment(
        customerId: String,
        amount: Double,
        date: String,
        method: PaymentMethod,
        note: String
    ) {
        val strings = stringsFor(_language.value)
        when (repository.recordCustomerPayment(customerId, amount, date, method, note)) {
            is ActionResult.Success -> _snackbarMessage.value = strings.paymentSavedMsg
            is ActionResult.Error -> _snackbarMessage.value = strings.invalidInputMsg
        }
    }

    fun openOrGeneratePdfPreview(context: Context, invoice: InvoiceRecord) {
        viewModelScope.launch {
            val business = uiState.value.snapshot.profile
            val (file, bitmap) = withContext(Dispatchers.IO) {
                val existing = invoice.pdfPath?.let { File(it) }?.takeIf { it.exists() }
                val pdfFile = existing ?: PdfInvoiceGenerator.generateInvoicePdf(context, business, invoice)
                if (invoice.pdfPath == null) {
                    repository.attachInvoicePdfPath(invoice.invoiceNumber, pdfFile.absolutePath)
                }
                val bmp = PdfInvoiceGenerator.renderPdfFirstPageBitmap(pdfFile)
                pdfFile to bmp
            }
            _pdfPreview.value = PdfPreviewState(
                invoice = invoice.copy(pdfPath = file.absolutePath),
                file = file,
                pageBitmap = bitmap
            )
        }
    }

    private fun mapError(error: ActionError, englishOnly: Boolean = false): String {
        val strings = stringsFor(if (englishOnly) AppLanguage.ENGLISH else _language.value)
        return when (error) {
            ActionError.INVALID_INPUT -> strings.invalidInputMsg
            ActionError.INSUFFICIENT_STOCK -> strings.insufficientStockMsg
            ActionError.CUSTOMER_NOT_FOUND -> "Customer not found"
            ActionError.DUPLICATE_SALE -> "Duplicate sale entry already exists"
            ActionError.SALE_NOT_FOUND -> "Sale entry not found"
        }
    }
}
