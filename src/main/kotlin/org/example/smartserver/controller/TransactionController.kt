// src/main/kotlin/org/example/smartserver/controller/TransactionController.kt
package org.example.smartserver.controller

import jakarta.validation.Valid
import org.example.smartserver.dto.*
import org.example.smartserver.service.TransactionService
import org.springframework.web.bind.annotation.*
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.format.annotation.DateTimeFormat
import java.time.LocalDate
import java.time.LocalDateTime

@RestController
@RequestMapping("/api/transactions")
class TransactionController(
    private val transactionService: TransactionService
) {

    @PostMapping("/place-order")
    fun placeOrder(@Valid @RequestBody request: PlaceOrderRequest): TransactionResponse {
        return transactionService.placeOrder(request)
    }

    @GetMapping
    fun getTransactionHistory(
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
        @RequestParam(required = false) salesPersonEmail: String?,
        @RequestParam(required = false) customerEmail: String?,
        @RequestParam(required = false) paymentMethod: PaymentMethodDto?,
        @RequestParam(required = false) startDate: String?,
        @RequestParam(required = false) endDate: String?
    ): PaginatedTransactionResponse {
        return transactionService.getTransactionHistory(
            page, size, salesPersonEmail, customerEmail, paymentMethod, startDate, endDate
        )
    }

    @GetMapping("/{reference}")
    fun getTransactionByReference(@PathVariable reference: String): TransactionResponse {
        throw NotImplementedError("Implement get by reference")
    }

    @GetMapping("/income-by-payment-method")
    fun getIncomeByPaymentMethod(
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) start: LocalDate,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) end: LocalDate
    ): IncomeByPaymentMethodResponse =
        transactionService.getIncomeByPaymentMethod(start, end)
}