// src/main/kotlin/org/example/smartserver/service/ItemService.kt
package org.example.smartserver.service

import org.example.smartserver.dto.*
import org.example.smartserver.entity.Item
import org.example.smartserver.entity.ItemPack
import org.example.smartserver.entity.Stock
import org.example.smartserver.entity.User
import org.example.smartserver.repository.ItemPackRepository
import org.example.smartserver.repository.ItemRepository
import org.example.smartserver.repository.StockRepository
import org.example.smartserver.repository.UserRepository
import org.springframework.data.crossstore.ChangeSetPersister
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.multipart.MultipartFile
import java.time.LocalDateTime
import java.util.*

@Service
class ItemService(
    private val itemRepository: ItemRepository,
    private val userRepository: UserRepository,
    private val stockRepository: StockRepository,
    private val itemPackRepository: ItemPackRepository,
    private val cloudinaryService: CloudinaryService
) {

    private fun getCurrentUser(): User {
        val email = SecurityContextHolder.getContext().authentication?.name
            ?: throw IllegalStateException("User not authenticated")
        return userRepository.findByAppUserEmail(email)
            ?: throw IllegalStateException("User not found: $email")
    }

    @Transactional
    fun createItem(request: ItemCreateRequest): ItemResponse {
        if (itemRepository.findByName(request.name) != null) {
            throw IllegalArgumentException("Item with name '${request.name}' already exists")
        }

        val currentUser = getCurrentUser()

        val item = Item(
            name = request.name,
            totalQuantity = 0,
            active = true,
            createdBy = currentUser,
            updatedBy = currentUser,
            imageUrl = request.imageUrl,
            packs = mutableListOf()
        )

        val savedItem = itemRepository.save(item)

        val itemPacks = request.packs.map { packRequest ->
            ItemPack(
                type = packRequest.type,
                itemQuantityInPack = packRequest.itemQuantityInPack,
                costPrice = packRequest.costPrice,
                sellingPrice = packRequest.sellingPrice,
                item = savedItem
            )
        }.toMutableList()

        savedItem.packs.clear()
        savedItem.packs.addAll(itemPacks)
        val finalItem = itemRepository.save(savedItem)

        return toResponse(finalItem)
    }

    fun getAllActiveItems(): List<ItemResponse> {
        return itemRepository.findByActive(true).map { toResponse(it) }
    }

    @Transactional
    fun updateItem(id: Long, request: UpdateItemRequest): ItemResponse {
        val item = itemRepository.findByIdAndActive(id, true)
            .orElseThrow { IllegalArgumentException("Item not found") }

        item.name = request.name
        item.imageUrl = request.imageUrl
        item.updatedBy = getCurrentUser()

        if (request.packs.isNotEmpty()) {
            val existingPacksById = item.packs.associateBy { it.id!! }
            val packsToDelete = mutableListOf<Long>()
            val packsToCreate = mutableListOf<ItemPack>()

            for (packReq in request.packs) {
                when {
                    packReq.deleted -> {
                        if (packReq.id > 0 && existingPacksById.containsKey(packReq.id)) {
                            packsToDelete.add(packReq.id)
                        }
                    }
                    packReq.id <= 0 -> {
                        packsToCreate.add(
                            ItemPack(
                                item = item,
                                type = packReq.type,
                                itemQuantityInPack = packReq.itemQuantityInPack,
                                costPrice = packReq.costPrice,
                                sellingPrice = packReq.sellingPrice,
                                active = true
                            )
                        )
                    }
                    else -> {
                        val existing = existingPacksById[packReq.id]
                        if (existing == null) {
                            throw IllegalArgumentException("Pack ID ${packReq.id} not found on item $id")
                        }
                        existing.apply {
                            type = packReq.type
                            itemQuantityInPack = packReq.itemQuantityInPack
                            costPrice = packReq.costPrice
                            sellingPrice = packReq.sellingPrice
                        }
                    }
                }
            }

            if (packsToDelete.isNotEmpty()) {
                val referenced = stockRepository.findPackIdsWithActiveStock(packsToDelete)
                if (referenced.isNotEmpty()) {
                    throw IllegalStateException("Cannot delete packs ${referenced.joinToString()}: referenced by active stock.")
                }
                itemPackRepository.deleteAllById(packsToDelete)
                item.packs.removeIf { it.id in packsToDelete }
            }

            if (packsToCreate.isNotEmpty()) {
                val savedNewPacks = itemPackRepository.saveAll(packsToCreate)
                item.packs.addAll(savedNewPacks)
            }
        }

        return toResponse(itemRepository.save(item))
    }

    fun deleteItem(id: Long) {
        val item = itemRepository.findById(id).orElseThrow { IllegalArgumentException("Item $id not found") }
        item.active = false
        itemRepository.save(item)
    }

    fun getItemById(id: Long): ItemResponse {
        val item = itemRepository.findByIdAndActive(id, true)
            .orElseThrow { IllegalArgumentException("Item not found or inactive") }
        return toResponse(item)
    }

    @Transactional
    fun uploadItemImage(itemId: Long, file: MultipartFile): String {
        val item = itemRepository.findByIdAndActive(itemId, true)
            .orElseThrow { IllegalArgumentException("Item not found") }

        // Delete old image if needed (optional)
        // if (!item.imageUrl.isNullOrBlank()) {
        //     // Extract public ID from URL or store it separately
        // }

        val imageUrl = cloudinaryService.uploadProfileImage(file) // Reuse existing method
        item.imageUrl = imageUrl
        item.updatedBy = getCurrentUser()
        itemRepository.save(item)

        return imageUrl
    }

    private fun toResponse(item: Item): ItemResponse {
        return ItemResponse(
            id = item.id!!,
            name = item.name,
            totalQuantity = item.totalQuantity ?: 0,
            active = item.active,
            imageUrl = item.imageUrl,
            createdBy = item.createdBy?.fullName,
            updatedBy = item.updatedBy?.fullName,
            packs = item.packs.filter { it.active }.map { pack ->
                ItemPackResponse(
                    id = pack.id!!,
                    type = pack.type,
                    itemQuantityInPack = pack.itemQuantityInPack,
                    costPrice = pack.costPrice,
                    sellingPrice = pack.sellingPrice
                )
            }
        )
    }


    @Transactional
    fun addStockToItem(itemId: Long, request: AddStockRequest): MessageResponse {
        val item = itemRepository.findByIdAndActive(itemId, true)
            .orElseThrow { IllegalArgumentException("Item not found or inactive") }

        // Find pack by type
        val pack = item.packs
            .find { it.active && it.type.equals(request.packType, ignoreCase = true) }
            ?: throw IllegalArgumentException("Active pack type '${request.packType}' not found")

        // Calculate total items to add
        val totalItemsToAdd = request.packsToAdd * pack.itemQuantityInPack.toLong()

        // Get current user
        val currentUserEmail = SecurityContextHolder.getContext().authentication?.name
            ?: throw IllegalStateException("User not authenticated")

        val currentUser = userRepository.findByAppUserEmail(currentUserEmail)
            ?: throw IllegalStateException("User not found: $currentUserEmail")

        // Create stock record
        val stock = Stock(
            item = item,
            pack = pack,
            packType = pack.type,
            packsAdded = request.packsToAdd,
            totalItemsAdded = totalItemsToAdd,
            costPriceAtTime = pack.costPrice,
            sellingPriceAtTime = pack.sellingPrice,
            supplySource = request.supplySource,
            createdBy = currentUser,
            notes = request.notes
        )

        // Save stock record
        val savedStock = stockRepository.save(stock)

        // Update item's total quantity
        itemRepository.addToTotalQuantity(itemId, totalItemsToAdd)

        return MessageResponse(
            "Added ${request.packsToAdd} ${pack.type} pack(s) " +
                    "(${totalItemsToAdd} total items) to item '${item.name}'. " +
                    "Stock record ID: ${savedStock.id}"
        )
    }

    /*Ensure you remember to make update delete previous addition to code and let user be saved
    * to adding and updating of stocks*/
    @Transactional
    fun updateStockRecord(stockId: Long, request: UpdateStockRequest): MessageResponse {
        val stock = stockRepository.findById(stockId)
            .orElseThrow { IllegalArgumentException("Stock record not found") }

        if (!stock.isActive) {
            throw IllegalArgumentException("Cannot update inactive stock record")
        }

        // Get current user
        val currentUserEmail = SecurityContextHolder.getContext().authentication?.name
            ?: throw IllegalStateException("User not authenticated")

        val currentUser = userRepository.findByAppUserEmail(currentUserEmail)
            ?: throw IllegalStateException("User not found: $currentUserEmail")

        // Calculate difference
        val oldTotalItems = stock.totalItemsAdded
        val newTotalItems = request.packsToAdd * stock.pack.itemQuantityInPack.toLong()
        val difference = newTotalItems - oldTotalItems

        // Update stock record
        stock.packType = request.packType
        stock.packsAdded = request.packsToAdd
        stock.totalItemsAdded = newTotalItems
        stock.supplySource = request.supplySource
        stock.updatedBy = currentUser
        stock.updatedOn = LocalDateTime.now()
        stock.notes = request.notes

        stockRepository.save(stock)

        // Adjust item's total quantity
        itemRepository.addToTotalQuantity(stock.item.id!!, difference)

        return MessageResponse(
            "Updated stock record ID: $stockId. " +
                    "Adjusted item quantity by $difference items."
        )
    }

    fun getStockHistoryForItem(itemId: Long): StockHistoryResponse {
        val stockRecords = stockRepository.findStockHistoryByItemId(itemId)
        val stockResponses = stockRecords.map { toStockResponse(it) }

        val totalStockAdded = stockRecords.filter { it.isActive }
            .sumOf { it.totalItemsAdded }

        val lastUpdated = stockRecords.maxByOrNull { it.createdOn }?.createdOn

        return StockHistoryResponse(
            stockRecords = stockResponses,
            totalStockAdded = totalStockAdded,
            lastUpdated = lastUpdated
        )
    }

    fun getAllStockRecords(): List<StockResponse> =
        stockRepository.findAllByOrderByCreatedOnDesc().map { toStockResponse(it) }

    private fun toStockResponse(stock: Stock): StockResponse {
        return StockResponse(
            id = stock.id!!,
            itemId = stock.item.id!!,
            itemName = stock.item.name,
            packId = stock.pack.id!!,
            packType = stock.packType,
            packsAdded = stock.packsAdded,
            totalItemsAdded = stock.totalItemsAdded,
            costPriceAtTime = stock.costPriceAtTime,
            sellingPriceAtTime = stock.sellingPriceAtTime,
            supplySource = stock.supplySource,
            createdBy = stock.createdBy.fullName,
            createdOn = stock.createdOn,
            updatedBy = stock.updatedBy?.fullName,
            updatedOn = stock.updatedOn,
            notes = stock.notes,
            isActive = stock.isActive
        )
    }

}