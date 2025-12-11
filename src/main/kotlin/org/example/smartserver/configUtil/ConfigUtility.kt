package org.example.smartserver.configUtil

import org.springframework.stereotype.Component

@Component
class ConfigUtility {
    val secured: Boolean = true
    val sameSiteValue: String = "Lax"
}