// src/main/kotlin/org/example/smartserver/entity/Stock.kt
package org.example.smartserver.entity

import jakarta.persistence.*
import java.math.BigDecimal
import java.time.LocalDateTime

@Entity
@Table(name = "stock")
data class Stock(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "item_id", nullable = false)
    val item: Item,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pack_id", nullable = false)
    val pack: ItemPack,

    @Column(name = "pack_type", nullable = false)
    var packType: String,

    @Column(name = "packs_added", nullable = false)
    var packsAdded: Long,

    @Column(name = "total_items_added", nullable = false)
    var totalItemsAdded: Long,

    @Column(name = "cost_price_at_time", nullable = false, precision = 19, scale = 2)
    val costPriceAtTime: BigDecimal,

    @Column(name = "selling_price_at_time", nullable = false, precision = 19, scale = 2)
    val sellingPriceAtTime: BigDecimal,

    @Column(name = "supply_source")
    var supplySource: String? = null, // "Supplier Name" or "Branch Name"

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by_user_id", nullable = false)
    val createdBy: User,

    @Column(name = "created_on", nullable = false)
    val createdOn: LocalDateTime = LocalDateTime.now(),

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "updated_by_user_id")
    var updatedBy: User? = null,

    @Column(name = "updated_on")
    var updatedOn: LocalDateTime? = null,

    @Column(name = "notes")
    var notes: String? = null,

    @Column(name = "is_active", nullable = false)
    var isActive: Boolean = true
)