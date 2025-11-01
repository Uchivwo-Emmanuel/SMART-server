package org.example.smartserver.service

import org.example.smartserver.dto.*
import org.example.smartserver.entity.*
import org.example.smartserver.repository.ItemRepository
import org.example.smartserver.repository.TransactionRepository
import org.example.smartserver.repository.UserRepository
import org.example.smartserver.repository.findWithFilters
import org.slf4j.LoggerFactory
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDateTime
import java.util.*
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Service
class TransactionService(
    private val transactionRepository: TransactionRepository,
    private val itemRepository: ItemRepository,
    private val userRepository: UserRepository
) {

    private val logger = LoggerFactory.getLogger(TransactionService::class.java)

    /* ----------------------------------------------------------
       1.  PLACE ORDER  (full transaction)
       ---------------------------------------------------------- */
    @Transactional
    fun placeOrder(request: PlaceOrderRequest): TransactionResponse {
        validateOrderRequest(request)

        val salesPersonEmail = SecurityContextHolder.getContext().authentication?.name
            ?: throw IllegalStateException("Sales person not authenticated")

        val salesPerson = userRepository.findByAppUserEmail(salesPersonEmail)
            ?: throw IllegalStateException("Sales person not found: $salesPersonEmail")

        val transactionItems = mutableListOf<TransactionItem>()
        var calculatedSubtotal = BigDecimal.ZERO

        // --- per-item processing ---
        for (itemRequest in request.items) {
            val item = itemRepository.findByIdAndActive(itemRequest.itemId, true)
                .orElseThrow { IllegalArgumentException("Item not found: ${itemRequest.itemId}") }

            val pack = item.packs.find { it.type.equals(itemRequest.packType, ignoreCase = true) }
                ?: throw IllegalArgumentException("Pack type '${itemRequest.packType}' not found for item ${item.name}")

            val availableStock = item.totalQuantity ?: 0L
            if (availableStock < itemRequest.quantity) {
                throw IllegalArgumentException(
                    "Insufficient stock for ${item.name} (${itemRequest.packType}). " +
                            "Available: $availableStock, Requested: ${itemRequest.quantity}"
                )
            }

            val unitPrice = pack.sellingPrice
            val itemSubtotal = unitPrice.multiply(BigDecimal.valueOf(itemRequest.quantity))

            val transactionItem = TransactionItem(
                itemId = item.id!!,
                itemName = item.name,
                packId = pack.id!!,
                packType = pack.type,
                quantitySold = itemRequest.quantity,
                unitPrice = unitPrice,
                totalPrice = itemSubtotal,
                costPriceAtSale = pack.costPrice
            )

            transactionItems.add(transactionItem)
            calculatedSubtotal = calculatedSubtotal.add(itemSubtotal)
        }

        if (transactionItems.isEmpty()) {
            throw IllegalArgumentException("At least one item is required")
        }

        // --- discount ---
        val discountPercentage = request.discountPercentage ?: BigDecimal.ZERO
        validateDiscountPercentage(discountPercentage)

        val discountAmount = if (discountPercentage > BigDecimal.ZERO) {
            calculatedSubtotal
                .multiply(discountPercentage)
                .divide(BigDecimal("100"), 2, RoundingMode.HALF_UP)
        } else BigDecimal.ZERO

        // --- final total ---
        val calculatedTotal = calculatedSubtotal
            .subtract(discountAmount)
            .setScale(2, RoundingMode.HALF_UP)

        if (calculatedTotal < BigDecimal.ZERO) {
            throw IllegalArgumentException("Total cannot be negative")
        }

        // --- stock & persist ---
        reduceStockForItems(transactionItems)
        val transactionReference = generateTransactionReference()

        val transaction = Transaction(
            transactionReference = transactionReference,
            transactionType = TransactionType.SALE,
            paymentMethod = convertPaymentMethodDto(request.paymentMethod),
            status = TransactionStatus.COMPLETED,
            customerName = request.customerName,
            customerPhone = request.customerPhone,
            customerEmail = request.customerEmail,
            customerAddress = request.customerAddress,
            salesPerson = salesPerson,
            items = transactionItems,
            subtotal = calculatedSubtotal,
            discountAmount = discountAmount,
            totalAmount = calculatedTotal,
            notes = request.notes,
            completedOn = LocalDateTime.now()
        )

        val saved = transactionRepository.save(transaction)
        logger.info("Order placed: $transactionReference | Subtotal: $calculatedSubtotal | Total: $calculatedTotal")
        return saved.toResponse()
    }

    /* ----------------------------------------------------------
       2.  TRANSACTION HISTORY  (paginated & filtered)
       ---------------------------------------------------------- */
    @Transactional(readOnly = true)
    fun getTransactionHistory(
        page: Int,
        size: Int,
        salesPersonEmail: String?,
        customerEmail: String?,
        paymentMethod: PaymentMethodDto?,
        startDate: String?,   // yyyy-MM-dd
        endDate: String?
    ): PaginatedTransactionResponse {

        val pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdOn"))

        val start = startDate?.let { LocalDate.parse(it, DateTimeFormatter.ISO_DATE) }
        val end   = endDate?.let   { LocalDate.parse(it, DateTimeFormatter.ISO_DATE) }

        val pageResult = transactionRepository.findWithFilters(
            salesPersonEmail = salesPersonEmail,
            customerEmail    = customerEmail,
            paymentMethod    = paymentMethod?.let { PaymentMethod.valueOf(it.name) },
            startDate        = start?.atStartOfDay(),
            endDate          = end?.plusDays(1)?.atStartOfDay(), // inclusive end
            pageable         = pageable
        )

        return PaginatedTransactionResponse(
            content       = pageResult.content.map { it.toResponse() },
            page          = pageResult.number,
            size          = pageResult.size,
            totalElements = pageResult.totalElements,
            totalPages    = pageResult.totalPages.toInt(),
            first         = pageResult.isFirst,
            last          = pageResult.isLast
        )
    }

    /* ----------------------------------------------------------
       3.  PRIVATE HELPERS
       ---------------------------------------------------------- */
    private fun validateOrderRequest(request: PlaceOrderRequest) {
        if (request.items.isEmpty()) throw IllegalArgumentException("At least one item is required")

        when (request.paymentMethod) {
            PaymentMethodDto.CREDIT_ACCOUNT,
            PaymentMethodDto.BANK_TRANSFER -> {
                if (request.customerEmail.isNullOrBlank()) {
                    throw IllegalArgumentException("Customer email required for ${request.paymentMethod}")
                }
            }
            else -> {}
        }
    }

    private fun validateDiscountPercentage(percentage: BigDecimal) {
        if (percentage < BigDecimal.ZERO || percentage > BigDecimal("100")) {
            throw IllegalArgumentException("Discount percentage must be between 0 and 100")
        }
    }

    private fun reduceStockForItems(items: List<TransactionItem>) {
        val itemQuantities = mutableMapOf<Long, Long>()

        for (item in items) {
            val originalItem = itemRepository.findById(item.itemId)
                .orElseThrow { IllegalArgumentException("Item not found during stock reduction: ${item.itemId}") }

            val pack = originalItem.packs.find { it.id == item.packId }
                ?: throw IllegalStateException("Pack ID ${item.packId} not found for item ${item.itemId}")

            val totalIndividualItems = item.quantitySold * pack.itemQuantityInPack.toLong()

            val currentStock = originalItem.totalQuantity ?: 0L
            if (currentStock < totalIndividualItems) {
                throw IllegalStateException(
                    "Insufficient stock for ${item.itemName} (${item.packType}). " +
                            "Available: $currentStock individual items, " +
                            "Required: $totalIndividualItems individual items " +
                            "(${item.quantitySold} ${item.packType} pack(s) × ${pack.itemQuantityInPack} items/pack)"
                )
            }
            val current = itemQuantities.getOrDefault(item.itemId, 0L)
            itemQuantities[item.itemId] = current + totalIndividualItems
        }

        for ((itemId, quantity) in itemQuantities) {
            itemRepository.addToTotalQuantity(itemId, -quantity)
        }
    }

    private fun generateTransactionReference(): String =
        "TXN${System.currentTimeMillis()}${UUID.randomUUID().toString().take(8).uppercase()}"

    /* ----------------------------------------------------------
       4.  MAPPERS
       ---------------------------------------------------------- */
    private fun Transaction.toResponse(): TransactionResponse =
        TransactionResponse(
            id = id!!,
            transactionReference = transactionReference,
            transactionType = TransactionTypeDto.valueOf(transactionType.name),
            paymentMethod = PaymentMethodDto.valueOf(paymentMethod.name),
            status = TransactionStatusDto.valueOf(status.name),
            customerName = customerName,
            customerPhone = customerPhone,
            customerEmail = customerEmail,
            customerAddress = customerAddress,
            salesPersonEmail = salesPerson.fullName,
            items = items.map { item ->
                // how many packs were sold?
                val packEntity = itemRepository.findById(item.itemId)
                    .orElse(null)
                    ?.packs
                    ?.find { it.id == item.packId }        // <- correct Pack entity

                val qtyPerPack = packEntity?.itemQuantityInPack?.toLong() ?: 1L
                val packsSold = item.quantitySold / qtyPerPack

                TransactionItemResponse(
                    id = item.packId,               // unique per line
                    itemName = item.itemName,
                    packType = item.packType,
                    quantity = item.quantitySold,   // individual items
                    packQuantity = packsSold,       // NEW
                    unitPrice = item.unitPrice,
                    lineTotal = item.totalPrice,
                    costPriceAtSale = item.costPriceAtSale
                )
            },
            subtotal = subtotal,
            discountAmount = discountAmount,
            totalAmount = totalAmount,
            paymentReference = paymentReference,
            notes = notes,
            createdOn = createdOn.toString(),
            completedOn = completedOn?.toString(),
            isActive = isActive
        )

    private fun convertTransactionType(type: TransactionType): TransactionTypeDto = when (type) {
        TransactionType.SALE -> TransactionTypeDto.SALE
        TransactionType.RETURN -> TransactionTypeDto.RETURN
        TransactionType.CANCELLED -> TransactionTypeDto.CANCELLED
    }

    private fun convertPaymentMethod(method: PaymentMethod): PaymentMethodDto = when (method) {
        PaymentMethod.CASH -> PaymentMethodDto.CASH
        PaymentMethod.POS -> PaymentMethodDto.POS
        PaymentMethod.BANK_TRANSFER -> PaymentMethodDto.BANK_TRANSFER
        PaymentMethod.MOBILE_MONEY -> PaymentMethodDto.MOBILE_MONEY
        PaymentMethod.CREDIT_ACCOUNT -> PaymentMethodDto.CREDIT_ACCOUNT
    }

    private fun convertTransactionStatus(status: TransactionStatus): TransactionStatusDto = when (status) {
        TransactionStatus.PENDING -> TransactionStatusDto.PENDING
        TransactionStatus.COMPLETED -> TransactionStatusDto.COMPLETED
        TransactionStatus.CANCELLED -> TransactionStatusDto.CANCELLED
        TransactionStatus.REFUNDED -> TransactionStatusDto.REFUNDED
    }

    private fun convertPaymentMethodDto(method: PaymentMethodDto): PaymentMethod = when (method) {
        PaymentMethodDto.CASH -> PaymentMethod.CASH
        PaymentMethodDto.POS -> PaymentMethod.POS
        PaymentMethodDto.BANK_TRANSFER -> PaymentMethod.BANK_TRANSFER
        PaymentMethodDto.MOBILE_MONEY -> PaymentMethod.MOBILE_MONEY
        PaymentMethodDto.CREDIT_ACCOUNT -> PaymentMethod.CREDIT_ACCOUNT
    }

    // In TransactionService.kt
    fun getIncomeByPaymentMethod(
        start: LocalDate,
        end: LocalDate
    ): IncomeByPaymentMethodResponse {
        val startDateTime = start.atStartOfDay()
        val endDateTime = end.plusDays(1).atStartOfDay()
        val rawData = transactionRepository.sumIncomeByPaymentMethodRaw(startDateTime, endDateTime)

        val incomeData = rawData.map { row ->
            val paymentMethod = row[0] as PaymentMethod
            val income = (row[1] as BigDecimal?) ?: BigDecimal.ZERO
            PaymentMethodIncome(
                paymentMethod = paymentMethod.name,
                income = income
            )
        }

        val grandTotal = incomeData.sumOf { it.income }

        return IncomeByPaymentMethodResponse(
            data = incomeData,
            grandTotal = grandTotal,
            currency = "NGN"
        )
    }
}