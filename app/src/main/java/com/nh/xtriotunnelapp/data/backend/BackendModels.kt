package com.nh.xtriotunnelapp.data.backend

import com.nh.xtriotunnelapp.BuildConfig

enum class OrderStatus(val label: String) {
    PENDING("Pending"),
    CONFIRMED("Confirmed"),
    DELIVERED("Delivered"),
    CANCELLED("Cancelled");

    fun nextActionLabel(): String = when (this) {
        PENDING -> "Confirm"
        CONFIRMED -> "Mark Delivered"
        DELIVERED -> "Delivered"
        CANCELLED -> "Reopen"
    }

    fun nextStatus(): OrderStatus = when (this) {
        PENDING -> CONFIRMED
        CONFIRMED -> DELIVERED
        DELIVERED -> DELIVERED
        CANCELLED -> PENDING
    }

    companion object {
        fun fromRaw(raw: String): OrderStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class SyncState(val label: String) {
    LOCAL("Local Cache"),
    SYNCING("Syncing..."),
    LIVE("Live RTDB"),
    ERROR("Offline / Error")
}

data class ShopProduct(
    val id: String,
    val title: String,
    val description: String = "",
    val price: Double = 0.0,
    val unit: String = "1 pc",
    val categoryId: String = "general",
    val imageUrl: String = "",
    val stock: Int = 0,
    val active: Boolean = true,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class ShopCategory(
    val id: String,
    val name: String,
    val iconTag: String = "Store",
    val active: Boolean = true,
    val sortOrder: Int = 0
)

data class ShopOrder(
    val id: String,
    val customerName: String,
    val customerPhone: String = "",
    val itemsSummary: String = "",
    val itemCount: Int = 1,
    val totalAmount: Double = 0.0,
    val status: OrderStatus = OrderStatus.PENDING,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class HomeBanner(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val imageUrl: String = "",
    val badgeText: String = "FEATURED",
    val ctaText: String = "Explore",
    val active: Boolean = true,
    val priority: Int = 0
)

data class RemoteAppConfig(
    val announcementEnabled: Boolean = false,
    val announcementTitle: String = "Store Notice",
    val announcementText: String = "",
    val maintenanceMode: Boolean = false,
    val maintenanceTitle: String = "Scheduled Maintenance",
    val maintenanceMessage: String = "We are upgrading our service. Please check back shortly.",
    val forceUpdateEnabled: Boolean = false,
    val minVersionCode: Int = BuildConfig.VERSION_CODE,
    val latestVersionName: String = BuildConfig.VERSION_NAME,
    val updateMessage: String = "A newer version is available with improvements and fixes.",
    val updateUrl: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class AdminDashboardStats(
    val totalItems: Int = 0,
    val activeItems: Int = 0,
    val lowStockItems: Int = 0,
    val totalCategories: Int = 0,
    val totalOrders: Int = 0,
    val pendingOrders: Int = 0,
    val deliveredOrders: Int = 0,
    val totalRevenue: Double = 0.0,
    val activeBanners: Int = 0
)

object AdminSeedData {
    fun defaultCategories(): List<ShopCategory> = listOf(
        ShopCategory(id = "cat-staples", name = "Atta & Staples", iconTag = "Grain", sortOrder = 1),
        ShopCategory(id = "cat-dairy", name = "Dairy & Fresh", iconTag = "Dairy", sortOrder = 2),
        ShopCategory(id = "cat-beverages", name = "Tea & Beverages", iconTag = "Coffee", sortOrder = 3),
        ShopCategory(id = "cat-snacks", name = "Snacks & Bakery", iconTag = "Cookie", sortOrder = 4)
    )

    fun defaultProducts(): List<ShopProduct> = listOf(
        ShopProduct(
            id = "prod-atta-5kg",
            title = "Whole Wheat Atta",
            description = "Stone-ground farm wheat flour for soft rotis.",
            price = 265.0,
            unit = "5 kg",
            categoryId = "cat-staples",
            imageUrl = "",
            stock = 24,
            active = true
        ),
        ShopProduct(
            id = "prod-basmati-1kg",
            title = "Royal Basmati Rice",
            description = "Aged long-grain aromatic basmati rice.",
            price = 148.0,
            unit = "1 kg",
            categoryId = "cat-staples",
            imageUrl = "",
            stock = 40,
            active = true
        ),
        ShopProduct(
            id = "prod-milk-1l",
            title = "Fresh Toned Milk",
            description = "Daily pasteurized dairy milk pouch.",
            price = 56.0,
            unit = "1 L",
            categoryId = "cat-dairy",
            imageUrl = "",
            stock = 4,
            active = true
        ),
        ShopProduct(
            id = "prod-tea-250g",
            title = "Assam Gold Tea",
            description = "Rich strong CTC leaf blend for morning chai.",
            price = 135.0,
            unit = "250 g",
            categoryId = "cat-beverages",
            imageUrl = "",
            stock = 18,
            active = true
        ),
        ShopProduct(
            id = "prod-biscuits",
            title = "Butter Marie Biscuits",
            description = "Crisp tea-time bakery biscuits family pack.",
            price = 45.0,
            unit = "300 g",
            categoryId = "cat-snacks",
            imageUrl = "",
            stock = 32,
            active = true
        )
    )

    fun defaultOrders(): List<ShopOrder> {
        val now = System.currentTimeMillis()
        return listOf(
            ShopOrder(
                id = "ord-1001",
                customerName = "Aarav Sharma",
                customerPhone = "9876543210",
                itemsSummary = "Whole Wheat Atta (5 kg), Fresh Milk (1 L)",
                itemCount = 2,
                totalAmount = 321.0,
                status = OrderStatus.PENDING,
                createdAtMillis = now - 1_800_000L
            ),
            ShopOrder(
                id = "ord-1002",
                customerName = "Priya Verma",
                customerPhone = "9811223344",
                itemsSummary = "Royal Basmati Rice (1 kg) x2, Assam Tea",
                itemCount = 3,
                totalAmount = 431.0,
                status = OrderStatus.CONFIRMED,
                createdAtMillis = now - 7_200_000L
            ),
            ShopOrder(
                id = "ord-1003",
                customerName = "Rohan Patel",
                customerPhone = "9900112233",
                itemsSummary = "Butter Marie Biscuits x3, Milk x2",
                itemCount = 5,
                totalAmount = 247.0,
                status = OrderStatus.DELIVERED,
                createdAtMillis = now - 86_400_000L
            )
        )
    }

    fun defaultBanners(): List<HomeBanner> = listOf(
        HomeBanner(
            id = "ban-welcome",
            title = "Fresh Essentials Live Now",
            subtitle = "Instant inventory, remote banners, and config synced via Firebase RTDB REST.",
            badgeText = "LIVE NOTICE",
            ctaText = "Manage",
            active = true,
            priority = 1
        ),
        HomeBanner(
            id = "ban-offer",
            title = "Weekend Kirana Express Deal",
            subtitle = "Save 10% on staples and morning dairy orders above ₹499.",
            badgeText = "OFFER",
            ctaText = "View Items",
            active = false,
            priority = 2
        )
    )

    fun defaultAppConfig(): RemoteAppConfig = RemoteAppConfig(
        announcementEnabled = true,
        announcementTitle = "Store Announcement",
        announcementText = "Admin Panel is ready. Edit BackendConfig.kt with your Firebase RTDB URL to sync live across devices.",
        maintenanceMode = false,
        forceUpdateEnabled = false,
        minVersionCode = BuildConfig.VERSION_CODE,
        latestVersionName = BuildConfig.VERSION_NAME
    )
}
