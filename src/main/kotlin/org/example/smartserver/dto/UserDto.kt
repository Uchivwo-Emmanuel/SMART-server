package org.example.smartserver.dto

data class UserDto(
    val email: String,
    val firstName: String?,
    val lastName: String?,
    val phoneNumber: String?,
    val profilePictureUrl: String?,
    val fullName: String
)