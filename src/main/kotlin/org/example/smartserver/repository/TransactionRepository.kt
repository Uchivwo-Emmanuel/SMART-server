// src/main/kotlin/org/example/smartserver/repository/TransactionRepository.kt
package org.example.smartserver.repository

import org.example.smartserver.dto.PaymentMethodDto
import org.example.smartserver.dto.PaymentMethodIncome
import org.example.smartserver.entity.PaymentMethod
import org.example.smartserver.entity.Transaction
import org.example.smartserver.entity.User
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import java.time.LocalDateTime
@Repository
interface TransactionRepository : JpaRepository<Transaction, Long> {

    // In TransactionRepository.kt
    @Query(
        """
    SELECT t.paymentMethod, SUM(t.totalAmount)
    FROM Transaction t
    WHERE t.createdOn >= :start
      AND t.createdOn < :end
      AND t.status = org.example.smartserver.entity.TransactionStatus.COMPLETED
    GROUP BY t.paymentMethod
    """
    )
    fun sumIncomeByPaymentMethodRaw(
        @Param("start") start: LocalDateTime,
        @Param("end") end: LocalDateTime
    ): List<Array<Any>>
    fun findBySalesPersonAndIsActive(salesPerson: User, isActive: Boolean, pageable: Pageable): Page<Transaction>

    fun findByCustomerEmailAndIsActive(customerEmail: String, isActive: Boolean, pageable: Pageable): Page<Transaction>

    fun findByPaymentMethodAndIsActive(paymentMethod: PaymentMethodDto, isActive: Boolean, pageable: Pageable): Page<Transaction>

    @Query("SELECT t FROM Transaction t WHERE t.createdOn BETWEEN :startDate AND :endDate AND t.isActive = true ORDER BY t.createdOn DESC")
    fun findByDateRange(startDate: LocalDateTime, endDate: LocalDateTime, pageable: Pageable): Page<Transaction>

    fun findByTransactionReference(transactionReference: String): Transaction?

    /* ---------- content ---------- */
    @Query(
        value = """
            SELECT t.* 
            FROM transaction t
            JOIN app_user sp ON sp.app_user_id = t.sales_person_id
            WHERE (CAST(:sales_person_email AS text) IS NULL OR sp.email = :sales_person_email)
              AND (CAST(:customer_email    AS text) IS NULL OR t.customer_email = :customer_email)
              AND (CAST(:payment_method   AS int2)  IS NULL OR t.payment_method = :payment_method)
              AND (CAST(:start_date       AS timestamp) IS NULL OR t.created_on >= :start_date)
              AND (CAST(:end_date         AS timestamp) IS NULL OR t.created_on <  :end_date)
            ORDER BY t.created_on DESC
            LIMIT :limit OFFSET :offset
        """,
        nativeQuery = true
    )
    fun findNative(
        @Param("sales_person_email") salesPersonEmail: String?,
        @Param("customer_email")    customerEmail: String?,
        @Param("payment_method")    paymentMethod: Int?,          // ordinal
        @Param("start_date")        startDate: LocalDateTime?,
        @Param("end_date")          endDate: LocalDateTime?,
        @Param("limit")             limit: Int,
        @Param("offset")            offset: Int
    ): List<Transaction>

    /* ---------- count ---------- */
    @Query(
        value = """
            SELECT COUNT(*)
            FROM transaction t
            JOIN app_user sp ON sp.app_user_id = t.sales_person_id
            WHERE (CAST(:sales_person_email AS text) IS NULL OR sp.email = :sales_person_email)
              AND (CAST(:customer_email    AS text) IS NULL OR t.customer_email = :customer_email)
              AND (CAST(:payment_method   AS int2)  IS NULL OR t.payment_method = :payment_method)
              AND (CAST(:start_date       AS timestamp) IS NULL OR t.created_on >= :start_date)
              AND (CAST(:end_date         AS timestamp) IS NULL OR t.created_on <  :end_date)
        """,
        nativeQuery = true
    )
    fun countNative(
        @Param("sales_person_email") salesPersonEmail: String?,
        @Param("customer_email")    customerEmail: String?,
        @Param("payment_method")    paymentMethod: Int?,
        @Param("start_date")        startDate: LocalDateTime?,
        @Param("end_date")          endDate: LocalDateTime?
    ): Long
}

/* ---------- Kotlin extension ---------- */
fun TransactionRepository.findWithFilters(
    salesPersonEmail: String?,
    customerEmail: String?,
    paymentMethod: PaymentMethod?,
    startDate: LocalDateTime?,
    endDate: LocalDateTime?,
    pageable: Pageable
): Page<Transaction> {
    val content = findNative(
        salesPersonEmail = salesPersonEmail,
        customerEmail    = customerEmail,
        paymentMethod    = paymentMethod?.ordinal,
        startDate        = startDate,
        endDate          = endDate,
        limit            = pageable.pageSize,
        offset           = pageable.offset.toInt()
    )
    val total = countNative(
        salesPersonEmail = salesPersonEmail,
        customerEmail    = customerEmail,
        paymentMethod    = paymentMethod?.ordinal,
        startDate        = startDate,
        endDate          = endDate
    )
    return PageImpl(content, pageable, total)


}