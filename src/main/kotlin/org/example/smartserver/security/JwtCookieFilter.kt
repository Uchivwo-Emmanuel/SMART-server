// src/main/kotlin/org/example/smartserver/security/JwtCookieFilter.kt
package org.example.smartserver.security

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.example.smartserver.configUtil.ConfigUtility
import org.springframework.http.HttpStatus
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter

/**
 * Authenticate via JWT cookie.
 * Returns 401 (not 403) when the token is invalid or expired.
 */
@Component
class JwtCookieFilter(
    private val jwtUtil: JwtUtil,
    private val config: ConfigUtility
) : OncePerRequestFilter() {

    companion object {
        const val JWT_COOKIE_NAME = "jwt"
        private val SKIP_PATHS = setOf(
            "/api/auth/login",
            "/api/auth/signup",
            "/api/auth/logout",
            "/api/csrf"
        )
    }

    override fun shouldNotFilter(request: HttpServletRequest): Boolean {
        return request.method == "OPTIONS" || request.servletPath in SKIP_PATHS
    }

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        val jwtCookie = request.cookies?.find { it.name == JWT_COOKIE_NAME }
        val token = jwtCookie?.value

        when {
            token.isNullOrBlank() -> {
                filterChain.doFilter(request, response)
            }
            jwtUtil.validate(token) -> {
                val email = jwtUtil.extractEmail(token)
                val authorities = listOf(SimpleGrantedAuthority("ROLE_USER"))
                val authentication = UsernamePasswordAuthenticationToken(
                    email, null, authorities
                )
                SecurityContextHolder.getContext().authentication = authentication
                filterChain.doFilter(request, response)
            }
            else -> {
                clearJwtCookie(response)
                response.sendError(
                    HttpStatus.UNAUTHORIZED.value(),
                    "Invalid or expired session"
                )
            }
        }
    }

    private fun clearJwtCookie(response: HttpServletResponse) {
        // ✅ Use raw Set-Cookie header for full control
        val cookieHeader = buildString {
            append("$JWT_COOKIE_NAME=")
            append("") // empty value
            append("; Path=/")
            append("; HttpOnly")
            if (config.secured) {
                append("; Secure")
            }
            // ✅ Explicitly set SameSite (config.sameSiteValue should be "None" in prod)
            append("; SameSite=${config.sameSiteValue}")
            append("; Max-Age=0")
        }
        response.setHeader("Set-Cookie", cookieHeader)
    }
}