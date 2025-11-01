// src/main/kotlin/org/example/smartserver/repository/StockRepository.kt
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

    @Query("SELECT DISTINCT s.pack.id FROM Stock s WHERE s.pack.id IN :packIds AND s.isActive = true")
    fun findPackIdsWithActiveStock(@Param("packIds") packIds: List<Long>): List<Long>


    @Query("SELECT s FROM Stock s WHERE s.item.id = :itemId ORDER BY s.createdOn DESC")
    fun findStockHistoryByItemId(itemId: Long): List<Stock>

    fun findAllByOrderByCreatedOnDesc(): List<Stock>

    /* ---------- SALES REPORTING (NATIVE QUERIES) ---------- */

    @Query(
        value = """
            SELECT 
                i.id AS itemId,
                i.name AS itemName,
                COALESCE(SUM(s.total_items_added), 0) AS totalQuantitySold,
                COALESCE(SUM(s.total_items_added * s.cost_price_at_time), 0) AS totalRevenue
            FROM stock s
            JOIN item i ON s.item_id = i.id
            WHERE s.created_on BETWEEN :start AND :end
              AND s.is_active = true
            GROUP BY i.id, i.name
            HAVING SUM(s.total_items_added) > 0
            ORDER BY SUM(s.total_items_added) DESC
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
                i.id AS itemId,
                i.name AS itemName,
                COALESCE(SUM(s.total_items_added), 0) AS totalQuantitySold,
                COALESCE(SUM(s.total_items_added * s.cost_price_at_time), 0) AS totalRevenue
            FROM stock s
            JOIN item i ON s.item_id = i.id
            WHERE s.created_on BETWEEN :start AND :end
              AND s.is_active = true
            GROUP BY i.id, i.name
            HAVING SUM(s.total_items_added) > 0
            ORDER BY SUM(s.total_items_added) ASC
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