// src/main/kotlin/org/example/smartserver/security/JwtUtil.kt
package org.example.smartserver.security

import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.util.*
import javax.crypto.SecretKey

@Component
class JwtUtil(
    @Value("\${JWT_SECRET:MySuperSecureDefaultSecretThatIsAtLeast32BytesLong!}")
    private val secret: String,

    @Value("\${JWT_EXPIRY:86400}") // 86400 seconds = 24 hours
    private val jwtExpirationSeconds: Long
) {

    init {
        // Ensure secret is long enough for HS256 (min 32 bytes)
        require(secret.toByteArray().size >= 32) {
            "JWT_SECRET must be at least 32 bytes long"
        }
    }

    private val key: SecretKey by lazy { Keys.hmacShaKeyFor(secret.toByteArray()) }

    fun generate(email: String): String =
        Jwts.builder()
            .subject(email)
            .issuedAt(Date())
            .expiration(Date(System.currentTimeMillis() + jwtExpirationSeconds * 1000))
            .signWith(key)
            .compact()

    fun validate(token: String): Boolean =
        try {
            Jwts.parser().verifyWith(key).build().parseSignedClaims(token)
            true
        } catch (e: Exception) {
            false
        }

    fun extractEmail(token: String): String =
        Jwts.parser().verifyWith(key).build()
            .parseSignedClaims(token).payload.subject

    val expirationSeconds: Long get() = jwtExpirationSeconds
}