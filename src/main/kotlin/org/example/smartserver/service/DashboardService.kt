// src/main/kotlin/org/example/smartserver/service/DashboardService.kt
package org.example.smartserver.service

import org.example.smartserver.dto.ItemSalesDto
import org.example.smartserver.repository.ItemSalesProjection
import org.example.smartserver.repository.StockRepository
import org.springframework.stereotype.Service
import java.time.LocalDateTime

@Service
class DashboardService(
    private val stockRepository: StockRepository
) {

    fun getTopSellingItems(start: LocalDateTime, end: LocalDateTime, limit: Int = 5): List<ItemSalesDto> {
        return stockRepository.findTopSellingItems(start, end, limit)
            .map { toDto(it) }
    }

    fun getLeastSellingItems(start: LocalDateTime, end: LocalDateTime, limit: Int = 5): List<ItemSalesDto> {
        return stockRepository.findLeastSellingItems(start, end, limit)
            .map { toDto(it) }
    }

    private fun toDto(projection: ItemSalesProjection): ItemSalesDto {
        return ItemSalesDto(
            itemId = projection.itemId,
            itemName = projection.itemName,
            totalQuantitySold = projection.totalQuantitySold,
            totalRevenue = projection.totalRevenue
        )
    }
}