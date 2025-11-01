package org.example.smartserver.repository

import org.example.smartserver.entity.User
import org.springframework.data.jpa.repository.JpaRepository

// UserRepository.kt
interface UserRepository : JpaRepository<User, Long> {
    fun findByAppUserEmail(email: String): User?  // ← "AppUserEmail" matches property name
}