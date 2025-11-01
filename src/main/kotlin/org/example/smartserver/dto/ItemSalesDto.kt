// src/main/kotlin/org/example/smartserver/dto/ItemSalesDto.kt
package org.example.smartserver.dto

import java.math.BigDecimal

data class ItemSalesDto(
    val itemId: Long,
    val itemName: String,
    val totalQuantitySold: Long,
    val totalRevenue: BigDecimal
)