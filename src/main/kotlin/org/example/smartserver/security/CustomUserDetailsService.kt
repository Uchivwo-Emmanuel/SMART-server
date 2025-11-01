// src/main/kotlin/org/example/smartserver/security/CustomUserDetailsService.kt
package org.example.smartserver.security

import org.example.smartserver.repository.UserRepository
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class CustomUserDetailsService(
    private val userRepository: UserRepository
) : UserDetailsService {

    @Transactional(readOnly = true) // ← ADD THIS
    override fun loadUserByUsername(email: String): UserDetails {
        return userRepository.findByAppUserEmail(email)
            ?: throw UsernameNotFoundException("User not found: $email")
    }
}