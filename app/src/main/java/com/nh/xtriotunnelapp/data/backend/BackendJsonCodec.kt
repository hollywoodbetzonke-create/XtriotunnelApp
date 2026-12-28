package com.nh.xtriotunnelapp.data.backend

import com.nh.xtriotunnelapp.BuildConfig
import org.json.JSONArray
import org.json.JSONObject

/**
 * Strict JSON encoder/decoder using optString/optInt/optLong/optDouble/optBoolean only.
 * Supports both Firebase RTDB key-value maps ({ "id": { ... } }) and JSON arrays ([ ... ]).
 */
object BackendJsonCodec {

    private fun parseObjectsFromNode(raw: String): List<Pair<String, JSONObject>> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed == "null") return emptyList()
        val results = mutableListOf<Pair<String, JSONObject>>()
        runCatching {
            if (trimmed.startsWith("[")) {
                val array = JSONArray(trimmed)
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id", "item-$i").ifBlank { "item-$i" }
                    results.add(id to obj)
                }
            } else if (trimmed.startsWith("{")) {
                val root = JSONObject(trimmed)
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val obj = root.optJSONObject(key) ?: continue
                    val id = obj.optString("id", key).ifBlank { key }
                    results.add(id to obj)
                }
            }
        }
        return results
    }

    // ---- Products ----
    fun productToJson(p: ShopProduct): JSONObject = JSONObject().apply {
        put("id", p.id)
        put("title", p.title)
        put("description", p.description)
        put("price", p.price)
        put("unit", p.unit)
        put("categoryId", p.categoryId)
        put("imageUrl", p.imageUrl)
        put("stock", p.stock)
        put("active", p.active)
        put("updatedAtMillis", p.updatedAtMillis)
    }

    fun productFromJson(id: String, o: JSONObject): ShopProduct = ShopProduct(
        id = o.optString("id", id).ifBlank { id },
        title = o.optString("title", "Untitled Item"),
        description = o.optString("description", ""),
        price = o.optDouble("price", 0.0).coerceAtLeast(0.0),
        unit = o.optString("unit", "1 pc").ifBlank { "1 pc" },
        categoryId = o.optString("categoryId", "general").ifBlank { "general" },
        imageUrl = o.optString("imageUrl", ""),
        stock = o.optInt("stock", 0).coerceAtLeast(0),
        active = o.optBoolean("active", true),
        updatedAtMillis = o.optLong("updatedAtMillis", 0L)
    )

    fun decodeProducts(raw: String): List<ShopProduct> =
        parseObjectsFromNode(raw)
            .map { (id, obj) -> productFromJson(id, obj) }
            .sortedByDescending { it.updatedAtMillis }

    fun encodeProductsMap(items: List<ShopProduct>): String {
        val root = JSONObject()
        items.forEach { root.put(it.id, productToJson(it)) }
        return root.toString()
    }

    // ---- Categories ----
    fun categoryToJson(c: ShopCategory): JSONObject = JSONObject().apply {
        put("id", c.id)
        put("name", c.name)
        put("iconTag", c.iconTag)
        put("active", c.active)
        put("sortOrder", c.sortOrder)
    }

    fun categoryFromJson(id: String, o: JSONObject): ShopCategory = ShopCategory(
        id = o.optString("id", id).ifBlank { id },
        name = o.optString("name", "Category"),
        iconTag = o.optString("iconTag", "Store"),
        active = o.optBoolean("active", true),
        sortOrder = o.optInt("sortOrder", 0)
    )

    fun decodeCategories(raw: String): List<ShopCategory> =
        parseObjectsFromNode(raw)
            .map { (id, obj) -> categoryFromJson(id, obj) }
            .sortedBy { it.sortOrder }

    fun encodeCategoriesMap(items: List<ShopCategory>): String {
        val root = JSONObject()
        items.forEach { root.put(it.id, categoryToJson(it)) }
        return root.toString()
    }

    // ---- Orders ----
    fun orderToJson(order: ShopOrder): JSONObject = JSONObject().apply {
        put("id", order.id)
        put("customerName", order.customerName)
        put("customerPhone", order.customerPhone)
        put("itemsSummary", order.itemsSummary)
        put("itemCount", order.itemCount)
        put("totalAmount", order.totalAmount)
        put("status", order.status.name)
        put("createdAtMillis", order.createdAtMillis)
    }

    fun orderFromJson(id: String, o: JSONObject): ShopOrder = ShopOrder(
        id = o.optString("id", id).ifBlank { id },
        customerName = o.optString("customerName", "Customer"),
        customerPhone = o.optString("customerPhone", ""),
        itemsSummary = o.optString("itemsSummary", ""),
        itemCount = o.optInt("itemCount", 1).coerceAtLeast(1),
        totalAmount = o.optDouble("totalAmount", 0.0).coerceAtLeast(0.0),
        status = OrderStatus.fromRaw(o.optString("status", OrderStatus.PENDING.name)),
        createdAtMillis = o.optLong("createdAtMillis", 0L)
    )

    fun decodeOrders(raw: String): List<ShopOrder> =
        parseObjectsFromNode(raw)
            .map { (id, obj) -> orderFromJson(id, obj) }
            .sortedByDescending { it.createdAtMillis }

    fun encodeOrdersMap(items: List<ShopOrder>): String {
        val root = JSONObject()
        items.forEach { root.put(it.id, orderToJson(it)) }
        return root.toString()
    }

    // ---- Banners ----
    fun bannerToJson(b: HomeBanner): JSONObject = JSONObject().apply {
        put("id", b.id)
        put("title", b.title)
        put("subtitle", b.subtitle)
        put("imageUrl", b.imageUrl)
        put("badgeText", b.badgeText)
        put("ctaText", b.ctaText)
        put("active", b.active)
        put("priority", b.priority)
    }

    fun bannerFromJson(id: String, o: JSONObject): HomeBanner = HomeBanner(
        id = o.optString("id", id).ifBlank { id },
        title = o.optString("title", "Banner"),
        subtitle = o.optString("subtitle", ""),
        imageUrl = o.optString("imageUrl", ""),
        badgeText = o.optString("badgeText", "FEATURED"),
        ctaText = o.optString("ctaText", "Explore"),
        active = o.optBoolean("active", true),
        priority = o.optInt("priority", 0)
    )

    fun decodeBanners(raw: String): List<HomeBanner> =
        parseObjectsFromNode(raw)
            .map { (id, obj) -> bannerFromJson(id, obj) }
            .sortedBy { it.priority }

    fun encodeBannersMap(items: List<HomeBanner>): String {
        val root = JSONObject()
        items.forEach { root.put(it.id, bannerToJson(it)) }
        return root.toString()
    }

    // ---- App Config ----
    fun appConfigToJson(c: RemoteAppConfig): JSONObject = JSONObject().apply {
        put("announcementEnabled", c.announcementEnabled)
        put("announcementTitle", c.announcementTitle)
        put("announcementText", c.announcementText)
        put("maintenanceMode", c.maintenanceMode)
        put("maintenanceTitle", c.maintenanceTitle)
        put("maintenanceMessage", c.maintenanceMessage)
        put("forceUpdateEnabled", c.forceUpdateEnabled)
        put("minVersionCode", c.minVersionCode)
        put("latestVersionName", c.latestVersionName)
        put("updateMessage", c.updateMessage)
        put("updateUrl", c.updateUrl)
        put("updatedAtMillis", c.updatedAtMillis)
    }

    fun decodeAppConfig(raw: String): RemoteAppConfig? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed == "null" || !trimmed.startsWith("{")) return null
        return runCatching {
            val o = JSONObject(trimmed)
            RemoteAppConfig(
                announcementEnabled = o.optBoolean("announcementEnabled", false),
                announcementTitle = o.optString("announcementTitle", "Store Notice"),
                announcementText = o.optString("announcementText", ""),
                maintenanceMode = o.optBoolean("maintenanceMode", false),
                maintenanceTitle = o.optString("maintenanceTitle", "Scheduled Maintenance"),
                maintenanceMessage = o.optString(
                    "maintenanceMessage",
                    "We are upgrading our service. Please check back shortly."
                ),
                forceUpdateEnabled = o.optBoolean("forceUpdateEnabled", false),
                minVersionCode = o.optInt("minVersionCode", BuildConfig.VERSION_CODE),
                latestVersionName = o.optString("latestVersionName", BuildConfig.VERSION_NAME),
                updateMessage = o.optString(
                    "updateMessage",
                    "A newer version is available with improvements and fixes."
                ),
                updateUrl = o.optString("updateUrl", ""),
                updatedAtMillis = o.optLong("updatedAtMillis", 0L)
            )
        }.getOrNull()
    }
}
