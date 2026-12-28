package com.nh.xtriotunnelapp

/**
 * Beginner-safe single-file backend & admin configuration.
 *
 * Edit ONLY the three constants below to connect your live Firebase Realtime Database
 * and customize your secret admin PIN. Zero google-services.json required.
 */
object BackendConfig {
    // 1. Your Firebase Realtime Database REST base URL (no trailing slash)
    const val BASE_URL: String = "https://your-project-default-rtdb.firebaseio.com"

    // 2. Secret PIN that unlocks the in-app Admin Panel (Single APK: User + Admin)
    const val ADMIN_PIN: String = "1234"

    // 3. Optional Firebase Database Secret / Auth token (leave empty if rules allow public/test)
    const val API_KEY: String = ""

    // Currency symbol displayed in Admin Stats & Product prices
    const val CURRENCY_SYMBOL: String = "₹"

    // Synced Database Schema Pack (Shop / Kirana Store)
    object Paths {
        const val PRODUCTS = "/products"
        const val CATEGORIES = "/categories"
        const val ORDERS = "/orders"
        const val BANNERS = "/banners"
        const val APP_CONFIG = "/app_config"
    }

    // Network timeouts (milliseconds)
    const val CONNECT_TIMEOUT_MS: Int = 8_000
    const val READ_TIMEOUT_MS: Int = 10_000

    /** True while BASE_URL still points to the starter placeholder host. */
    val isPlaceholderUrl: Boolean
        get() = BASE_URL.isBlank() || BASE_URL.contains("your-project-default-rtdb.firebaseio.com")

    /** Builds a full Firebase RTDB REST URL for the given path (e.g. "/products" or "/products/p1"). */
    fun buildUrl(path: String): String {
        val cleanBase = BASE_URL.trim().trimEnd('/')
        val cleanPath = if (path.startsWith("/")) path.trimEnd('/') else "/${path.trimEnd('/')}"
        val endpoint = if (cleanPath.endsWith(".json")) "$cleanBase$cleanPath" else "$cleanBase$cleanPath.json"
        return if (API_KEY.isNotBlank()) {
            "$endpoint?auth=${API_KEY.trim()}"
        } else {
            endpoint
        }
    }
}
