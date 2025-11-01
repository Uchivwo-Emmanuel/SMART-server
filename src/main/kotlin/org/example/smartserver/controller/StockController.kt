// src/main/kotlin/org/example/smartserver/controller/StockController.kt
package org.example.smartserver.controller

import jakarta.validation.Valid
import org.example.smartserver.dto.*
import org.example.smartserver.repository.StockRepository
import org.example.smartserver.service.ItemService
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/stock")
class StockController(
    private val itemService: ItemService,
    private val stockRepository: StockRepository
) {

    @PostMapping("/items/{itemId}")
    fun addStockToItem(
        @PathVariable itemId: Long,
        @Valid @RequestBody request: AddStockRequest
    ): MessageResponse {
        return itemService.addStockToItem(itemId, request)
    }

    @PutMapping("/{stockId}")
    fun updateStockRecord(
        @PathVariable stockId: Long,
        @Valid @RequestBody request: UpdateStockRequest
    ): MessageResponse {
        return itemService.updateStockRecord(stockId, request)
    }

    @GetMapping("/items/{itemId}/history")
    fun getStockHistoryForItem(@PathVariable itemId: Long): StockHistoryResponse {
        return itemService.getStockHistoryForItem(itemId)
    }

    @GetMapping
    fun getAllStockRecords(): List<StockResponse> = itemService.getAllStockRecords()
}