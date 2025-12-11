// src/main/kotlin/org/example/smartserver/entity/Transaction.kt
package org.example.smartserver.entity

import jakarta.persistence.*
import java.math.BigDecimal
import java.time.LocalDateTime

@Entity
@Table(name = "transaction")
data class Transaction(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "transaction_reference", unique = true, nullable = false)
    val transactionReference: String,

    @Column(name = "transaction_type", nullable = false)
    val transactionType: TransactionType = TransactionType.SALE,

    @Column(name = "payment_method", nullable = false)
    val paymentMethod: PaymentMethod,

    @Column(name = "status", nullable = false)
    val status: TransactionStatus = TransactionStatus.COMPLETED,

    // Customer Information
    @Column(name = "customer_name")
    val customerName: String? = null,

    @Column(name = "customer_phone")
    val customerPhone: String? = null,

    @Column(name = "customer_email")
    val customerEmail: String? = null,

    @Column(name = "customer_address")
    val customerAddress: String? = null,

    // Sales Person
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sales_person_id", nullable = false)
    val salesPerson: User,

    // Items Sold
    @ElementCollection
    @CollectionTable(name = "transaction_item", joinColumns = [JoinColumn(name = "transaction_id")])
    val items: MutableList<TransactionItem> = mutableListOf(),

    // Financial Details (ALL calculated server-side)
    @Column(name = "subtotal", nullable = false, precision = 19, scale = 2)
    val subtotal: BigDecimal,

    @Column(name = "discount_amount", precision = 19, scale = 2)
    val discountAmount: BigDecimal = BigDecimal.ZERO,

    @Column(name = "total_amount", nullable = false, precision = 19, scale = 2)
    val totalAmount: BigDecimal,

    // Payment Details
    @Column(name = "payment_reference")
    val paymentReference: String? = null,

    @Column(name = "notes")
    val notes: String? = null,

    // Timestamps
    @Column(name = "created_on", nullable = false)
    val createdOn: LocalDateTime = LocalDateTime.now(),

    @Column(name = "completed_on")
    val completedOn: LocalDateTime? = null,

    // Audit Fields
    @Column(name = "is_active", nullable = false)
    var isActive: Boolean = true
)

@Embeddable
data class TransactionItem(
    @Column(name = "item_id", nullable = false)
    val itemId: Long,

    @Column(name = "item_name", nullable = false)
    val itemName: String,

    @Column(name = "pack_id", nullable = false)
    val packId: Long,

    @Column(name = "pack_type", nullable = false)
    val packType: String,

    @Column(name = "quantity_sold", nullable = false)
    val quantitySold: Long,

    @Column(name = "unit_price", nullable = false, precision = 19, scale = 2)
    val unitPrice: BigDecimal,

    @Column(name = "total_price", nullable = false, precision = 19, scale = 2)
    val totalPrice: BigDecimal,

    @Column(name = "cost_price_at_sale", precision = 19, scale = 2)
    val costPriceAtSale: BigDecimal,

    // ✅ NEW FIELD: store itemQuantityInPack to avoid N+1 queries during mapping
    @Column(name = "pack_item_quantity", nullable = false)
    val itemQuantityInPack: Int
)

enum class TransactionType {
    SALE,
    RETURN,
    CANCELLED
}

enum class PaymentMethod {
    CASH,
    POS,
    BANK_TRANSFER,
    MOBILE_MONEY,
    CREDIT_ACCOUNT
}

enum class TransactionStatus {
    PENDING,
    COMPLETED,
    CANCELLED,
    REFUNDED
}