package org.example.smartserver.dto

data class LoginRequest(
    val password: String,
    val email: String
)
