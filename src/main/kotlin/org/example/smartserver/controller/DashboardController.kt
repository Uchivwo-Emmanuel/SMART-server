// src/main/kotlin/org/example/smartserver/controller/DashboardController.kt
package org.example.smartserver.controller

import org.example.smartserver.dto.ItemSalesDto
import org.example.smartserver.service.DashboardService
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDateTime

@RestController
@RequestMapping("/api/dashboard")
class DashboardController(
    private val dashboardService: DashboardService
) {

    @GetMapping("/top-items")
    fun getTopItems(
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) start: LocalDateTime,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) end: LocalDateTime
    ): List<ItemSalesDto> {
        return dashboardService.getTopSellingItems(start, end)
    }

    @GetMapping("/bottom-items")
    fun getBottomItems(
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) start: LocalDateTime,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) end: LocalDateTime
    ): List<ItemSalesDto> {
        return dashboardService.getLeastSellingItems(start, end)
    }
}