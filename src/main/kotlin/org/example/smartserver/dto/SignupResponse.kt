package org.example.smartserver.dto

data class SignupResponse(
    val message: String,
    val fullName: String // ← CHANGED FROM email TO fullName
)