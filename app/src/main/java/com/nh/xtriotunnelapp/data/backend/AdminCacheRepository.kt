package com.nh.xtriotunnelapp.data.backend

import android.content.Context
import android.content.SharedPreferences

/**
 * Offline cache repository for Admin Panel & Remote Config so the app always opens
 * instantaneously and remains usable before live Firebase RTDB is configured.
 */
class AdminCacheRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadProducts(): List<ShopProduct> {
        val raw = prefs.getString(KEY_PRODUCTS, null)
        if (raw == null) {
            val seeded = AdminSeedData.defaultProducts()
            saveProducts(seeded)
            return seeded
        }
        return BackendJsonCodec.decodeProducts(raw)
    }

    fun saveProducts(items: List<ShopProduct>) {
        prefs.edit().putString(KEY_PRODUCTS, BackendJsonCodec.encodeProductsMap(items)).apply()
    }

    fun loadCategories(): List<ShopCategory> {
        val raw = prefs.getString(KEY_CATEGORIES, null)
        if (raw == null) {
            val seeded = AdminSeedData.defaultCategories()
            saveCategories(seeded)
            return seeded
        }
        return BackendJsonCodec.decodeCategories(raw)
    }

    fun saveCategories(items: List<ShopCategory>) {
        prefs.edit().putString(KEY_CATEGORIES, BackendJsonCodec.encodeCategoriesMap(items)).apply()
    }

    fun loadOrders(): List<ShopOrder> {
        val raw = prefs.getString(KEY_ORDERS, null)
        if (raw == null) {
            val seeded = AdminSeedData.defaultOrders()
            saveOrders(seeded)
            return seeded
        }
        return BackendJsonCodec.decodeOrders(raw)
    }

    fun saveOrders(items: List<ShopOrder>) {
        prefs.edit().putString(KEY_ORDERS, BackendJsonCodec.encodeOrdersMap(items)).apply()
    }

    fun loadBanners(): List<HomeBanner> {
        val raw = prefs.getString(KEY_BANNERS, null)
        if (raw == null) {
            val seeded = AdminSeedData.defaultBanners()
            saveBanners(seeded)
            return seeded
        }
        return BackendJsonCodec.decodeBanners(raw)
    }

    fun saveBanners(items: List<HomeBanner>) {
        prefs.edit().putString(KEY_BANNERS, BackendJsonCodec.encodeBannersMap(items)).apply()
    }

    fun loadAppConfig(): RemoteAppConfig {
        val raw = prefs.getString(KEY_APP_CONFIG, null)
        if (raw == null) {
            val seeded = AdminSeedData.defaultAppConfig()
            saveAppConfig(seeded)
            return seeded
        }
        return BackendJsonCodec.decodeAppConfig(raw) ?: AdminSeedData.defaultAppConfig()
    }

    fun saveAppConfig(config: RemoteAppConfig) {
        prefs.edit()
            .putString(KEY_APP_CONFIG, BackendJsonCodec.appConfigToJson(config).toString())
            .apply()
    }

    fun loadLastSyncMillis(): Long = prefs.getLong(KEY_LAST_SYNC, 0L)

    fun saveLastSyncMillis(millis: Long) {
        prefs.edit().putLong(KEY_LAST_SYNC, millis).apply()
    }

    companion object {
        private const val PREFS_NAME = "xtriotunnel_admin_backend_prefs"
        private const val KEY_PRODUCTS = "products_json"
        private const val KEY_CATEGORIES = "categories_json"
        private const val KEY_ORDERS = "orders_json"
        private const val KEY_BANNERS = "banners_json"
        private const val KEY_APP_CONFIG = "app_config_json"
        private const val KEY_LAST_SYNC = "last_sync_millis"
    }
}
