// src/main/kotlin/org/example/smartserver/repository/StockAndChartRepository.kt
package org.example.smartserver.repository

import org.example.smartserver.entity.Stock
import org.example.smartserver.entity.User
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import java.math.BigDecimal
import java.time.LocalDateTime

@Repository
interface StockRepository : JpaRepository<Stock, Long> {

    fun findByItemIdAndIsActive(itemId: Long, isActive: Boolean): List<Stock>

    fun findByCreatedByAndIsActive(createdBy: User, isActive: Boolean): List<Stock>

    @Query("""
        SELECT DISTINCT s.pack.id FROM Stock s 
        WHERE s.pack.id IN :packIds AND s.isActive = true
    """)
    fun findPackIdsWithActiveStock(@Param("packIds") packIds: List<Long>): List<Long>

    @Query("SELECT s FROM Stock s WHERE s.item.id = :itemId ORDER BY s.createdOn DESC")
    fun findStockHistoryByItemId(itemId: Long): List<Stock>

    fun findAllByOrderByCreatedOnDesc(): List<Stock>

    /* ---------- SALES REPORTING (CORRECTED: USE transaction_item) ---------- */

    @Query(
        value = """
        SELECT
            ti.item_id AS itemId,
            ti.item_name AS itemName,
            COALESCE(SUM(ti.quantity_sold * ti.pack_item_quantity), 0) AS totalQuantitySold,
            COALESCE(SUM(ti.total_price), 0) AS totalRevenue
        FROM transaction_item ti
        JOIN transaction t ON ti.transaction_id = t.id
        WHERE t.created_on BETWEEN :start AND :end
          AND t.is_active = true
          AND t.status = 1  -- COMPLETED
        GROUP BY ti.item_id, ti.item_name
        HAVING SUM(ti.quantity_sold * ti.pack_item_quantity) > 0
        ORDER BY SUM(ti.quantity_sold * ti.pack_item_quantity) DESC
        LIMIT :limit
    """,
        nativeQuery = true
    )
    fun findTopSellingItems(
        @Param("start") start: LocalDateTime,
        @Param("end") end: LocalDateTime,
        @Param("limit") limit: Int
    ): List<ItemSalesProjection>

    @Query(
        value = """
        SELECT
            ti.item_id AS itemId,
            ti.item_name AS itemName,
            COALESCE(SUM(ti.quantity_sold * ti.pack_item_quantity), 0) AS totalQuantitySold,
            COALESCE(SUM(ti.total_price), 0) AS totalRevenue
        FROM transaction_item ti
        JOIN transaction t ON ti.transaction_id = t.id
        WHERE t.created_on BETWEEN :start AND :end
          AND t.is_active = true
          AND t.status = 1  -- COMPLETED
        GROUP BY ti.item_id, ti.item_name
        HAVING SUM(ti.quantity_sold * ti.pack_item_quantity) > 0
        ORDER BY SUM(ti.quantity_sold * ti.pack_item_quantity) ASC
        LIMIT :limit
    """,
        nativeQuery = true
    )
    fun findLeastSellingItems(
        @Param("start") start: LocalDateTime,
        @Param("end") end: LocalDateTime,
        @Param("limit") limit: Int
    ): List<ItemSalesProjection>
}

interface ItemSalesProjection {
    val itemId: Long
    val itemName: String
    val totalQuantitySold: Long
    val totalRevenue: BigDecimal
}