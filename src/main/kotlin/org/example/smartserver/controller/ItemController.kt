package org.example.smartserver.controller

import com.fasterxml.jackson.databind.ObjectMapper
import jakarta.validation.Valid
import org.example.smartserver.dto.*
import org.example.smartserver.service.ItemService
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.web.bind.annotation.*
import org.springframework.web.multipart.MultipartFile

@RestController
@RequestMapping("/api/items")
class ItemController(
    private val itemService: ItemService,
    private val objectMapper: ObjectMapper
) {

    @PostMapping(consumes = [MediaType.MULTIPART_FORM_DATA_VALUE])
    @ResponseStatus(HttpStatus.CREATED)
    fun createItemWithOptionalImage(
        @RequestParam("itemData") itemData: String,
        @RequestParam("image") image: MultipartFile? = null
    ): ItemResponse {
        val request = objectMapper.readValue(itemData, ItemCreateRequest::class.java)
        val item = itemService.createItem(request)

        // If image is provided, upload and update
        if (image != null && !image.isEmpty) {
            val imageUrl = itemService.uploadItemImage(item.id!!, image)
            // Re-fetch or update response
            return itemService.getItemById(item.id!!)
        }

        return item
    }

    // Keep the original JSON-only create for backward compatibility (optional)
    @PostMapping(consumes = [MediaType.APPLICATION_JSON_VALUE])
    @ResponseStatus(HttpStatus.CREATED)
    fun createItemJsonOnly(@Valid @RequestBody request: ItemCreateRequest): ItemResponse {
        return itemService.createItem(request)
    }

    @GetMapping
    fun getAllActiveItems(): List<ItemResponse> {
        return itemService.getAllActiveItems()
    }

    @GetMapping("/{id}")
    fun getItemById(@PathVariable id: Long): ItemResponse {
        return itemService.getItemById(id)
    }

    @PutMapping("/{id}")
    fun updateItem(
        @PathVariable id: Long,
        @Valid @RequestBody request: UpdateItemRequest
    ): ItemResponse {
        return itemService.updateItem(id, request)
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteItem(@PathVariable id: Long) = itemService.deleteItem(id)

    // New: Upload image for item
    @PostMapping("/{id}/image")
    fun uploadItemImage(
        @PathVariable id: Long,
        @RequestParam("image") file: MultipartFile
    ): Map<String, String> {
        val imageUrl = itemService.uploadItemImage(id, file)
        return mapOf("imageUrl" to imageUrl)
    }
}