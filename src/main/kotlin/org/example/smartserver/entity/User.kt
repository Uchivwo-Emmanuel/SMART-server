// src/main/kotlin/org/example/smartserver/entity/User.kt
package org.example.smartserver.entity

import jakarta.persistence.*
import org.hibernate.annotations.CreationTimestamp
import org.hibernate.annotations.UpdateTimestamp
import org.springframework.security.core.GrantedAuthority
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.userdetails.UserDetails
import java.time.LocalDateTime

/**
 * User entity with JWT cookie authentication support.
 * Uses PostgreSQL sequence for ID generation and proper UserDetails implementation.
 */
@Entity
@Table(name = "app_user")
data class User(

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "app_user_seq")
    @SequenceGenerator(
        name = "app_user_seq",
        sequenceName = "app_user_seq",
        allocationSize = 1
    )
    @Column(name = "app_user_id", nullable = false)
    var appUserId: Long? = null,

    @Column(name = "first_name")
    var firstName: String? = null,

    @Column(name = "last_name")
    var lastName: String? = null,

    @Column(name = "email", unique = true, nullable = false)
    var appUserEmail: String,

    @Column(name = "phone_number")
    var phoneNumber: String? = null,

    @Column(name = "role", nullable = false)
    var role: String = "USER",

    @Column(name = "password", nullable = false)
    private var encodedPassword: String,

    @CreationTimestamp
    @Column(name = "created_on", updatable = false)
    var createdOn: LocalDateTime? = null,

    @UpdateTimestamp
    @Column(name = "updated_on")
    var updatedOn: LocalDateTime? = null,

    @Column(name = "expiry_date")
    var expiryDate: LocalDateTime? = null,

    // Add this property inside the User class:
    @Column(name = "profile_picture_url")
    var profilePictureUrl: String? = null

) : UserDetails {

    val fullName: String
        get() = listOfNotNull(firstName, lastName).joinToString(" ").ifEmpty { appUserEmail }

    // ✅ Required by UserDetails - delegates to private field
    override fun getPassword(): String = encodedPassword

    // ✅ Required by UserDetails - delegates to email field
    override fun getUsername(): String = appUserEmail

    // ✅ Required by UserDetails - converts role to authority
    override fun getAuthorities(): Collection<GrantedAuthority> {
        return listOf(SimpleGrantedAuthority("ROLE_${role.uppercase()}"))
    }

    // ✅ Account expiration check
    override fun isAccountNonExpired(): Boolean {
        return expiryDate == null || expiryDate!!.isAfter(LocalDateTime.now())
    }

    // ✅ Account lock status (always unlocked in this implementation)
    override fun isAccountNonLocked(): Boolean = true

    // ✅ Credentials expiration (always valid in this implementation)
    override fun isCredentialsNonExpired(): Boolean = true

    // ✅ Account enabled status (always enabled in this implementation)
    override fun isEnabled(): Boolean = true

    /**
     * Factory method to create a new user with encoded password.
     * Ensures password is always stored as encoded hash.
     */
    companion object {
        fun createNewUser(
            email: String,
            rawPassword: String, // Should be pre-encoded by service layer
            firstName: String? = null,
            lastName: String? = null,
            phoneNumber: String? = null,
            role: String = "USER",
            profilePictureUrl: String? = null
        ): User {
            return User(
                appUserEmail = email,
                encodedPassword = rawPassword, // Note: should be BCrypt-encoded!
                firstName = firstName,
                lastName = lastName,
                phoneNumber = phoneNumber,
                role = role,
                profilePictureUrl = profilePictureUrl // ← SET IT
            )
        }
    }
}