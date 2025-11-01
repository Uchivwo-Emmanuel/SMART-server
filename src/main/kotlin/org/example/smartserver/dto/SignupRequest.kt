// src/main/kotlin/org/example/smartserver/dto/SignupRequest.kt
package org.example.smartserver.dto

import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class SignupRequest(
    @field:NotBlank
    @field:Email
    val email: String,

    @field:NotBlank
    @field:Size(min = 8, max = 100)
    val password: String,

    val firstName: String? = null,
    val lastName: String? = null,
    val phoneNumber: String? = null,
    val profilePictureUrl: String? = null // ← ADD THIS
)