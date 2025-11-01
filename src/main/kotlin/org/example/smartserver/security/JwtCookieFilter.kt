// src/main/kotlin/org/example/smartserver/security/JwtCookieFilter.kt
package org.example.smartserver.security

import jakarta.servlet.FilterChain
import jakarta.servlet.http.Cookie
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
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
    private val jwtUtil: JwtUtil
) : OncePerRequestFilter() {

    companion object {
        const val JWT_COOKIE_NAME = "jwt"
        private val SKIP_PATHS = setOf(
            "/api/auth/login",
            "/api/auth/signup",
            "/api/auth/logout"
        )
    }

    override fun shouldNotFilter(request: HttpServletRequest): Boolean =
        request.servletPath in SKIP_PATHS

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        val jwtCookie = request.cookies?.find { it.name == JWT_COOKIE_NAME }
        val token = jwtCookie?.value

        when {
            token.isNullOrBlank() -> {
                // anonymous – continue
                filterChain.doFilter(request, response)
            }
            jwtUtil.validate(token) -> {
                // valid – build authentication
                val email = jwtUtil.extractEmail(token)
                val authorities = listOf(SimpleGrantedAuthority("ROLE_USER"))
                val authentication = UsernamePasswordAuthenticationToken(
                    email, null, authorities
                )
                SecurityContextHolder.getContext().authentication = authentication
                filterChain.doFilter(request, response)
            }
            else -> {
                // invalid – clear cookie & send 401
                clearJwtCookie(response)
                response.sendError(
                    HttpStatus.UNAUTHORIZED.value(),
                    "Invalid or expired session"
                )
                // do NOT call filterChain after sendError
            }
        }
    }

    private fun clearJwtCookie(response: HttpServletResponse) {
        val cookie = Cookie(JWT_COOKIE_NAME, null).apply {
            path = "/"
            maxAge = 0
            isHttpOnly = true
            secure = false // ← true in production with HTTPS
            setAttribute("SameSite", "Strict")
        }
        response.addCookie(cookie)
    }
}