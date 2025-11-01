// src/main/kotlin/org/example/smartserver/repository/ItemRepository.kt
package org.example.smartserver.repository

import org.example.smartserver.entity.Item
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import java.util.*

@Repository
interface ItemRepository : JpaRepository<Item, Long> {

    /**
     * Find item by name (case-sensitive)
     */
    fun findByName(name: String): Item?

    /**
     * Find all items by active status
     */
    fun findByActive(active: Boolean): List<Item>

    /**
     * Find item by ID and active status
     */
    fun findByIdAndActive(id: Long, active: Boolean): Optional<Item>

    /**
     * Find item by name ignoring case (for more flexible searches)
     */
    fun findByNameIgnoreCase(name: String): Item?

    /**
     * Find all active items (convenience method)
     */
    fun findByActiveTrue(): List<Item>

    /**
     * Update total quantity by adding specified amount
     * Uses COALESCE to handle null totalQuantity values
     */
    @Modifying
    @Query("UPDATE Item i SET i.totalQuantity = COALESCE(i.totalQuantity, 0) + :quantity WHERE i.id = :id")
    fun addToTotalQuantity(id: Long, quantity: Long)

    /**
     * Update item name by ID
     */
    @Modifying
    @Query("UPDATE Item i SET i.name = :name WHERE i.id = :id")
    fun updateName(id: Long, name: String)

    /**
     * Soft delete item by setting active = false
     */
    @Modifying
    @Query("UPDATE Item i SET i.active = false WHERE i.id = :id")
    fun softDelete(id: Long)
}