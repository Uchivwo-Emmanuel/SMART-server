// src/main/kotlin/org/example/smartserver/dto/StockDto.kt
package org.example.smartserver.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Positive
import java.math.BigDecimal
import java.time.LocalDateTime

// Request DTOs
data class AddStockRequest(
    @field:NotBlank
    val packType: String,

    @field:NotNull @field:Positive
    val packsToAdd: Long,

    val supplySource: String? = null, // New field

    val notes: String? = null
)

data class UpdateStockRequest(
    @field:NotBlank
    val packType: String,

    @field:NotNull @field:Positive
    val packsToAdd: Long,

    val supplySource: String? = null, // New field

    val notes: String? = null
)

// Response DTOs
data class StockResponse(
    val id: Long,
    val itemId: Long,
    val itemName: String,
    val packId: Long,
    val packType: String,
    val packsAdded: Long,
    val totalItemsAdded: Long,
    val costPriceAtTime: BigDecimal,
    val sellingPriceAtTime: BigDecimal,
    val supplySource: String?,
    val createdBy: String, // email of user
    val createdOn: LocalDateTime,
    val updatedBy: String?, // email of user
    val updatedOn: LocalDateTime?,
    val notes: String?,
    val isActive: Boolean
)

data class StockHistoryResponse(
    val stockRecords: List<StockResponse>,
    val totalStockAdded: Long,
    val lastUpdated: LocalDateTime?
)