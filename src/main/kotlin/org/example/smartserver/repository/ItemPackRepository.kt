package org.example.smartserver.repository

import org.example.smartserver.entity.ItemPack
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query

interface ItemPackRepository : JpaRepository<ItemPack, Long> {
    @Modifying
    @Query("delete from ItemPack p where p.item.id = :itemId")
    fun deleteAllPacksByItemId(itemId: Long)

    fun findAllByItemIdAndActive(itemId: Long, active: Boolean): List<ItemPack>
}