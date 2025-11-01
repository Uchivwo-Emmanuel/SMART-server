// src/main/kotlin/org/example/smartserver/config/SecurityConfig.kt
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
            .cors { cors ->
                cors.configurationSource(corsConfigurationSource())
            }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED) }
            .csrf {
                it.csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                    .csrfTokenRequestHandler(csrfHandler)
                it.ignoringRequestMatchers(
                    "/api/auth/signup",
                    "/api/auth/login",
                    "/api/auth/logout",
                    "api/csrf"
                )
            }
            .addFilterBefore(jwtCookieFilter, UsernamePasswordAuthenticationFilter::class.java)
            .authorizeHttpRequests {
                // public endpoints
                it.requestMatchers(HttpMethod.POST,  "/api/auth/login").permitAll()
                it.requestMatchers(HttpMethod.POST,  "/api/auth/signup").permitAll()
                it.requestMatchers(HttpMethod.POST,  "/api/auth/logout").permitAll()
                it.requestMatchers(HttpMethod.GET,  "/api/csrf").permitAll()

                //Private User/Admin Endpoints
                it.requestMatchers(HttpMethod.GET,"/api/auth/me").authenticated()

                // Protected financial endpoints
                it.requestMatchers(HttpMethod.GET, "/api/items").authenticated()
                it.requestMatchers(HttpMethod.POST, "/api/items").authenticated()
                it.requestMatchers(HttpMethod.GET, "/api/items/**").authenticated()
                it.requestMatchers(HttpMethod.PUT, "/api/items/**").authenticated()
                it.requestMatchers(HttpMethod.PATCH, "/api/items/**").authenticated()
                it.requestMatchers(HttpMethod.DELETE, "/api/items/**").authenticated()
                // Add to SecurityConfig.kt authorizeHttpRequests block
                it.requestMatchers(HttpMethod.POST, "/api/stock/items/**").authenticated()
                it.requestMatchers(HttpMethod.PUT, "/api/stock/**").authenticated()
                it.requestMatchers(HttpMethod.GET, "/api/stock/items/**").authenticated()

                // In the authorizeHttpRequests block of SecurityConfig.kt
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
        val configuration = CorsConfiguration()
        configuration.allowedOrigins = listOf("http://localhost:5173") // React dev server
        configuration.allowedMethods = listOf("GET", "POST", "PUT", "DELETE", "OPTIONS")
        configuration.allowedHeaders = listOf("Content-Type", "X-XSRF-TOKEN")
        configuration.allowCredentials = true // Required for cookies
        configuration.exposedHeaders = listOf("X-XSRF-TOKEN") // Expose CSRF header to frontend

        val source = UrlBasedCorsConfigurationSource()
        source.registerCorsConfiguration("/**", configuration)
        return source
    }

    @Bean
    fun passwordEncoder(): PasswordEncoder = BCryptPasswordEncoder()
}