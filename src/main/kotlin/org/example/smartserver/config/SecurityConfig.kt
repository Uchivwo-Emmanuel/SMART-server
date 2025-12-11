package org.example.smartserver.config

import org.example.smartserver.security.JwtCookieFilter
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter
import org.springframework.security.web.csrf.CookieCsrfTokenRepository
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler
import org.springframework.web.cors.CorsConfiguration
import org.springframework.web.cors.CorsConfigurationSource
import org.springframework.web.cors.UrlBasedCorsConfigurationSource

@Configuration
@EnableWebSecurity
class SecurityConfig(
    private val jwtCookieFilter: JwtCookieFilter
) {

    @Bean
    fun filterChain(http: HttpSecurity): SecurityFilterChain {
        val csrfHandler = CsrfTokenRequestAttributeHandler()
        csrfHandler.setCsrfRequestAttributeName("_csrf")

        return http
            .cors { it.configurationSource(corsConfigurationSource()) }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .csrf {
                val csrfCookieRepository = CookieCsrfTokenRepository.withHttpOnlyFalse()
                csrfCookieRepository.setCookieCustomizer { cookie ->
                    cookie
                        .sameSite("Lax")      // ✅ Changed to Lax (same-site)
                        .secure(true)          // still needed for HTTPS
                        .httpOnly(false)       // so JS can read it
                        .path("/")
                }
                it.csrfTokenRepository(csrfCookieRepository)
                    .csrfTokenRequestHandler(csrfHandler)
                it.ignoringRequestMatchers(
                    "/api/auth/signup",
                    "/api/auth/login",
                    "/api/auth/logout",
                    "/api/csrf"
                )
            }
            .addFilterBefore(jwtCookieFilter, UsernamePasswordAuthenticationFilter::class.java)
            .authorizeHttpRequests {
                it.requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                it.requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                it.requestMatchers(HttpMethod.POST, "/api/auth/signup").permitAll()
                it.requestMatchers(HttpMethod.POST, "/api/auth/logout").permitAll()
                it.requestMatchers(HttpMethod.GET, "/api/csrf").permitAll()

                // protected endpoints
                it.requestMatchers(HttpMethod.GET, "/api/auth/me").authenticated()
                it.requestMatchers(HttpMethod.GET, "/api/items").authenticated()
                it.requestMatchers(HttpMethod.POST, "/api/items").authenticated()
                it.requestMatchers(HttpMethod.GET, "/api/items/**").authenticated()
                it.requestMatchers(HttpMethod.PUT, "/api/items/**").authenticated()
                it.requestMatchers(HttpMethod.PATCH, "/api/items/**").authenticated()
                it.requestMatchers(HttpMethod.DELETE, "/api/items/**").authenticated()
                it.requestMatchers(HttpMethod.POST, "/api/stock/items/**").authenticated()
                it.requestMatchers(HttpMethod.PUT, "/api/stock/**").authenticated()
                it.requestMatchers(HttpMethod.GET, "/api/stock/items/**").authenticated()
                it.requestMatchers(HttpMethod.POST, "/api/transactions/place-order").authenticated()
                it.requestMatchers(HttpMethod.GET, "/api/transactions").authenticated()
                it.requestMatchers(HttpMethod.GET, "/api/transactions/**").authenticated()
                it.requestMatchers(HttpMethod.GET, "/api/dashboard/**").authenticated()

                it.anyRequest().authenticated()
            }
            .build()
    }

    @Bean
    fun corsConfigurationSource(): CorsConfigurationSource {
        val configuration = CorsConfiguration().apply {
            // Only allow same-origin + localhost dev
            allowedOrigins = listOf(
                "http://localhost:5173",
                "https://smart-salesapp.name.ng"  // ✅ NO TRAILING SPACES
                // Remove Vercel origin if you're not using it
            )
            allowedMethods = listOf("GET", "POST", "PUT", "DELETE", "OPTIONS")
            allowedHeaders = listOf("*")
            allowCredentials = true
            exposedHeaders = listOf("X-XSRF-TOKEN")
        }
        val source = UrlBasedCorsConfigurationSource()
        source.registerCorsConfiguration("/**", configuration)
        return source
    }

    @Bean
    fun passwordEncoder(): PasswordEncoder = BCryptPasswordEncoder()
}