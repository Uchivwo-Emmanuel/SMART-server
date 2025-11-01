package org.example.smartserver.entity

import jakarta.persistence.*
import java.math.BigDecimal

@Entity
@Table(name = "item")
data class Item(
    @Id @GeneratedValue
    val id: Long? = null,

    var name: String,
    val totalQuantity: Long? = null,
    var active: Boolean = true,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    var createdBy: User? = null,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "updated_by")
    var updatedBy: User? = null,

    var imageUrl: String? = null,

    @OneToMany(mappedBy = "item", cascade = [CascadeType.ALL], fetch = FetchType.LAZY)
    var packs: MutableList<ItemPack> = mutableListOf()
)

@Entity
@Table(name = "item_pack")
data class ItemPack(
    @Id @GeneratedValue
    var id: Long? = null,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "item_id")
    var item: Item,
    var active: Boolean = true,
    var type: String,      // “INDIVIDUAL”, “CARTON”, “USER-DEFINED”, …
    var itemQuantityInPack: Int, // 1, 6, 24, 999, …
    var costPrice: BigDecimal,
    var sellingPrice: BigDecimal,
)