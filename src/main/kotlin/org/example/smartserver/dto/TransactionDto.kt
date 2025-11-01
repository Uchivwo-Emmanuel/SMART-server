// src/main/kotlin/org/example/smartserver/dto/TransactionDto.kt
package org.example.smartserver.dto

import jakarta.persistence.Column
import jakarta.validation.constraints.*
import org.example.smartserver.entity.PaymentMethod
import java.math.BigDecimal
import java.time.LocalDateTime

// Request DTOs
data class PlaceOrderRequest(
    @field:NotBlank
    val customerName: String,

    val customerPhone: String? = null,
    val customerEmail: String? = null,
    val customerAddress: String? = null,

    @field:NotNull
    val paymentMethod: PaymentMethodDto,

    @field:NotEmpty
    val items: List<TransactionItemRequest>,

    // Optional discount percentage (0-100)
    val discountPercentage: BigDecimal? = null,

    val notes: String? = null
)

data class TransactionItemRequest(
    @field:NotNull
    val itemId: Long,

    @field:NotBlank
    val packType: String,

    @field:NotNull @field:Positive
    val quantity: Long
)

// Response DTOs
data class TransactionResponse(
    val id: Long,
    val transactionReference: String,
    val transactionType: TransactionTypeDto,
    val paymentMethod: PaymentMethodDto,
    val status: TransactionStatusDto,
    val customerName: String?,
    val customerPhone: String?,
    val customerEmail: String?,
    val customerAddress: String?,
    val salesPersonEmail: String,
    val items: List<TransactionItemResponse>,
    val subtotal: BigDecimal,
    val discountAmount: BigDecimal,
    val totalAmount: BigDecimal,
    val paymentReference: String?,
    val createdOn: String,
    val completedOn: String?,
    val notes: String?,
    val isActive: Boolean
)

data class TransactionItemResponse(
    val id: Long,
    val itemName: String,
    val packType: String,
    val quantity: Long,          // individual items
    val packQuantity: Long,      // how many packs
    val unitPrice: BigDecimal,
    val lineTotal: BigDecimal,
    val costPriceAtSale: BigDecimal
)

data class PaginatedTransactionResponse(
    val content: List<TransactionResponse>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
    val totalPages: Int,
    val first: Boolean,
    val last: Boolean
)

// DTO Enums (renamed to avoid conflicts)
enum class PaymentMethodDto {
    CASH, POS, BANK_TRANSFER, MOBILE_MONEY, CREDIT_ACCOUNT
}

enum class TransactionTypeDto {
    SALE, RETURN, CANCELLED
}

enum class TransactionStatusDto {
    PENDING, COMPLETED, CANCELLED, REFUNDED
}

data class PaymentMethodIncome(
    val paymentMethod: String, // Use String instead of enum for JPA compatibility
    val income: BigDecimal
){
    // Optional: Add convenience constructor for entity enum
    constructor(paymentMethod: org.example.smartserver.entity.PaymentMethod, income: BigDecimal) : this(
        paymentMethod.name,
        income
    )
}

data class IncomeByPaymentMethodResponse(
    val data: List<PaymentMethodIncome>,
    val grandTotal: BigDecimal,
    val currency: String
)