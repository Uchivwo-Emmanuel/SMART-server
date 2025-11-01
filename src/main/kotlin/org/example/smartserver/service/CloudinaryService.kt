// src/main/kotlin/org/example/smartserver/service/CloudinaryService.kt
package org.example.smartserver.service

import com.cloudinary.Cloudinary
import com.cloudinary.utils.ObjectUtils
import org.springframework.stereotype.Service
import org.springframework.web.multipart.MultipartFile
import java.io.IOException
import java.util.*

@Service
class CloudinaryService(
    private val cloudinary: Cloudinary
) {

    @Throws(IOException::class)
    fun uploadProfileImage(file: MultipartFile): String {
        if (file.isEmpty) throw IllegalArgumentException("File is empty")

        val contentType = file.contentType ?: throw IllegalArgumentException("Content type missing")
        if (!contentType.startsWith("image/")) {
            throw IllegalArgumentException("Only image files are allowed")
        }

        // Generate public ID (optional)
        val publicId = "profile_pictures/user_${UUID.randomUUID()}"

        val uploadResult = cloudinary.uploader().upload(
            file.bytes,
            ObjectUtils.asMap(
                "public_id" to publicId,
                "folder" to "profile_pictures",
                "overwrite" to false,
                "resource_type" to "image"
            )
        )

        @Suppress("UNCHECKED_CAST")
        return uploadResult["secure_url"] as String
    }

    fun deleteImage(publicId: String) {
        cloudinary.uploader().destroy(publicId, ObjectUtils.emptyMap())
    }
}