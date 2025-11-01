// src/main/kotlin/org/example/smartserver/controller/CsrfController.kt
package org.example.smartserver.controller

import org.springframework.http.ResponseEntity
import org.springframework.security.web.csrf.CsrfToken
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

@RestController
class CsrfController {

    // Kotlin controller
    @GetMapping("/api/csrf")
    fun csrfToken(csrf: CsrfToken): ResponseEntity<Map<String, String>> {
        // This forces Spring to set the XSRF-TOKEN cookie
        return ResponseEntity.ok(
            mapOf("token" to csrf.token, "headerName" to csrf.headerName)
        )
    }
}