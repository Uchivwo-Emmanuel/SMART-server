package org.example.smartserver.dto

import com.fasterxml.jackson.annotation.JsonProperty
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Positive
import java.math.BigDecimal

// Request DTOs
data class ItemCreateRequest(
    @field:NotBlank
    val name: String,

    val imageUrl: String? = null, // Optional: could be set after upload

    val packs: List<ItemPackCreateRequest> = emptyList()
)

data class ItemPackCreateRequest(
    @field:NotBlank
    val type: String,

    @field:NotNull @field:Positive
    val itemQuantityInPack: Int,

    @field:NotNull
    val costPrice: BigDecimal,

    @field:NotNull
    val sellingPrice: BigDecimal
)

data class UpdateItemRequest(
    @field:NotBlank
    val name: String,

    val imageUrl: String? = null,

    val active: Boolean = true,

    val packs: List<UpdateItemPackRequest> = emptyList()
)

data class UpdateItemPackRequest(
    @field:NotNull val id: Long,
    @field:NotBlank val type: String,
    @field:NotNull @field:Positive val itemQuantityInPack: Int,
    @field:NotNull val costPrice: BigDecimal,
    @field:NotNull val sellingPrice: BigDecimal,
    val deleted: Boolean = false
)

data class AddQuantityRequest(
    @field:NotBlank
    val packType: String,
    @field:NotNull @field:Positive
    val quantityToAdd: Long
)

// Response DTOs
data class ItemResponse(
    val id: Long,
    val name: String,
    val totalQuantity: Long,
    val active: Boolean,
    val imageUrl: String?,
    val createdBy: String?,   // email or name
    val updatedBy: String?,   // email or name
    val packs: List<ItemPackResponse>
)

data class ItemPackResponse(
    val id: Long,
    val type: String,
    val itemQuantityInPack: Int,
    val costPrice: BigDecimal,
    val sellingPrice: BigDecimal
)