// src/main/kotlin/org/example/smartserver/controller/CsrfController.kt
package org.example.smartserver.controller

import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.ResponseEntity
import org.springframework.security.web.csrf.CsrfToken
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

@RestController
class CsrfController {

    // Kotlin controller
    @GetMapping("/api/csrf")
    fun csrfToken(csrf: CsrfToken, response: HttpServletResponse): ResponseEntity<Void> {
        // Ensure cookie is set (via Spring's repo)
        // AND send token in header for JS access
        response.setHeader(csrf.headerName, csrf.token)
        return ResponseEntity.ok().build()
    }
}