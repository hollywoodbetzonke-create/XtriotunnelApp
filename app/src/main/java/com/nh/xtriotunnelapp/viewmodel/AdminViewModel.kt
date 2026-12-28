package com.nh.xtriotunnelapp.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nh.xtriotunnelapp.BackendConfig
import com.nh.xtriotunnelapp.BuildConfig
import com.nh.xtriotunnelapp.data.backend.AdminCacheRepository
import com.nh.xtriotunnelapp.data.backend.AdminDashboardStats
import com.nh.xtriotunnelapp.data.backend.AdminSeedData
import com.nh.xtriotunnelapp.data.backend.BackendJsonCodec
import com.nh.xtriotunnelapp.data.backend.FirebaseRtdbClient
import com.nh.xtriotunnelapp.data.backend.HomeBanner
import com.nh.xtriotunnelapp.data.backend.OrderStatus
import com.nh.xtriotunnelapp.data.backend.RemoteAppConfig
import com.nh.xtriotunnelapp.data.backend.ShopCategory
import com.nh.xtriotunnelapp.data.backend.ShopOrder
import com.nh.xtriotunnelapp.data.backend.ShopProduct
import com.nh.xtriotunnelapp.data.backend.SyncState
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class AdminUiState(
    val isAdminUnlocked: Boolean = false,
    val products: List<ShopProduct> = emptyList(),
    val categories: List<ShopCategory> = emptyList(),
    val orders: List<ShopOrder> = emptyList(),
    val banners: List<HomeBanner> = emptyList(),
    val appConfig: RemoteAppConfig = RemoteAppConfig(),
    val syncState: SyncState = SyncState.LOCAL,
    val isSyncing: Boolean = false,
    val lastSyncMillis: Long = 0L,
    val lastError: String? = null,
    val statusMessage: String? = null,
    val updateDialogDismissedThisSession: Boolean = false
) {
    val stats: AdminDashboardStats
        get() {
            val activeProducts = products.count { it.active }
            val lowStock = products.count { it.stock <= 5 }
            val pending = orders.count { it.status == OrderStatus.PENDING }
            val delivered = orders.count { it.status == OrderStatus.DELIVERED }
            val revenue = orders
                .filter { it.status != OrderStatus.CANCELLED }
                .sumOf { it.totalAmount }
            return AdminDashboardStats(
                totalItems = products.size,
                activeItems = activeProducts,
                lowStockItems = lowStock,
                totalCategories = categories.size,
                totalOrders = orders.size,
                pendingOrders = pending,
                deliveredOrders = delivered,
                totalRevenue = revenue,
                activeBanners = banners.count { it.active }
            )
        }

    val activeBanners: List<HomeBanner>
        get() = banners.filter { it.active }.sortedBy { it.priority }

    val shouldShowForceUpdate: Boolean
        get() = appConfig.forceUpdateEnabled &&
            !isAdminUnlocked &&
            BuildConfig.VERSION_CODE <= appConfig.minVersionCode &&
            !updateDialogDismissedThisSession

    val shouldShowMaintenance: Boolean
        get() = appConfig.maintenanceMode && !isAdminUnlocked
}

class AdminViewModel(application: Application) : AndroidViewModel(application) {

    private val cache = AdminCacheRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(AdminUiState())
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    init {
        val products = cache.loadProducts()
        val categories = cache.loadCategories()
        val orders = cache.loadOrders()
        val banners = cache.loadBanners()
        val config = cache.loadAppConfig()
        val lastSync = cache.loadLastSyncMillis()

        _uiState.value = AdminUiState(
            products = products,
            categories = categories,
            orders = orders,
            banners = banners,
            appConfig = config,
            syncState = if (BackendConfig.isPlaceholderUrl) SyncState.LOCAL else SyncState.LOCAL,
            lastSyncMillis = lastSync
        )

        if (!BackendConfig.isPlaceholderUrl) {
            refreshAllFromRemote(silent = true)
        }
    }

    fun consumeStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun dismissUpdateDialogForSession() {
        _uiState.update { it.copy(updateDialogDismissedThisSession = true) }
    }

    fun unlockAdmin(pinInput: String): Boolean {
        val matches = pinInput.trim() == BackendConfig.ADMIN_PIN.trim()
        if (matches) {
            _uiState.update {
                it.copy(
                    isAdminUnlocked = true,
                    statusMessage = "Admin Panel unlocked"
                )
            }
        }
        return matches
    }

    fun lockAdmin() {
        _uiState.update {
            it.copy(
                isAdminUnlocked = false,
                updateDialogDismissedThisSession = false,
                statusMessage = "Admin Panel locked"
            )
        }
    }

    // ---- Remote Sync ----
    fun refreshAllFromRemote(silent: Boolean = false) {
        if (BackendConfig.isPlaceholderUrl) {
            _uiState.update {
                it.copy(
                    syncState = SyncState.LOCAL,
                    isSyncing = false,
                    lastError = "Using local cache. Set BASE_URL in BackendConfig.kt for live sync.",
                    statusMessage = if (silent) null else "Local mode: edit BASE_URL in BackendConfig.kt"
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true, syncState = SyncState.SYNCING, lastError = null) }

            val productsDeferred = async { FirebaseRtdbClient.get(BackendConfig.Paths.PRODUCTS) }
            val categoriesDeferred = async { FirebaseRtdbClient.get(BackendConfig.Paths.CATEGORIES) }
            val ordersDeferred = async { FirebaseRtdbClient.get(BackendConfig.Paths.ORDERS) }
            val bannersDeferred = async { FirebaseRtdbClient.get(BackendConfig.Paths.BANNERS) }
            val configDeferred = async { FirebaseRtdbClient.get(BackendConfig.Paths.APP_CONFIG) }

            val productsRes = productsDeferred.await()
            val categoriesRes = categoriesDeferred.await()
            val ordersRes = ordersDeferred.await()
            val bannersRes = bannersDeferred.await()
            val configRes = configDeferred.await()

            val anySuccess = productsRes.isSuccess || categoriesRes.isSuccess ||
                ordersRes.isSuccess || bannersRes.isSuccess || configRes.isSuccess

            val firstError = listOf(productsRes, categoriesRes, ordersRes, bannersRes, configRes)
                .firstOrNull { !it.isSuccess }
                ?.errorMessage

            _uiState.update { current ->
                val newProducts = if (productsRes.isSuccess) {
                    val decoded = BackendJsonCodec.decodeProducts(productsRes.body)
                    if (productsRes.body.trim() != "null") {
                        cache.saveProducts(decoded)
                        decoded
                    } else current.products
                } else current.products

                val newCategories = if (categoriesRes.isSuccess) {
                    val decoded = BackendJsonCodec.decodeCategories(categoriesRes.body)
                    if (categoriesRes.body.trim() != "null") {
                        cache.saveCategories(decoded)
                        decoded
                    } else current.categories
                } else current.categories

                val newOrders = if (ordersRes.isSuccess) {
                    val decoded = BackendJsonCodec.decodeOrders(ordersRes.body)
                    if (ordersRes.body.trim() != "null") {
                        cache.saveOrders(decoded)
                        decoded
                    } else current.orders
                } else current.orders

                val newBanners = if (bannersRes.isSuccess) {
                    val decoded = BackendJsonCodec.decodeBanners(bannersRes.body)
                    if (bannersRes.body.trim() != "null") {
                        cache.saveBanners(decoded)
                        decoded
                    } else current.banners
                } else current.banners

                val newConfig = if (configRes.isSuccess) {
                    BackendJsonCodec.decodeAppConfig(configRes.body)?.also {
                        cache.saveAppConfig(it)
                    } ?: current.appConfig
                } else current.appConfig

                val now = System.currentTimeMillis()
                if (anySuccess) {
                    cache.saveLastSyncMillis(now)
                }

                current.copy(
                    products = newProducts,
                    categories = newCategories,
                    orders = newOrders,
                    banners = newBanners,
                    appConfig = newConfig,
                    isSyncing = false,
                    syncState = when {
                        anySuccess && firstError == null -> SyncState.LIVE
                        anySuccess -> SyncState.LIVE
                        else -> SyncState.ERROR
                    },
                    lastSyncMillis = if (anySuccess) now else current.lastSyncMillis,
                    lastError = firstError,
                    statusMessage = when {
                        silent -> null
                        anySuccess && firstError == null -> "Synced live with Firebase RTDB"
                        anySuccess -> "Partial sync: $firstError"
                        else -> firstError ?: "Sync failed"
                    }
                )
            }
        }
    }

    fun pushAllToRemote() {
        if (BackendConfig.isPlaceholderUrl) {
            _uiState.update {
                it.copy(statusMessage = "Local mode: edit BASE_URL in BackendConfig.kt to push live")
            }
            return
        }

        val snapshot = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true, syncState = SyncState.SYNCING, lastError = null) }

            val pRes = FirebaseRtdbClient.put(
                BackendConfig.Paths.PRODUCTS,
                BackendJsonCodec.encodeProductsMap(snapshot.products)
            )
            val cRes = FirebaseRtdbClient.put(
                BackendConfig.Paths.CATEGORIES,
                BackendJsonCodec.encodeCategoriesMap(snapshot.categories)
            )
            val oRes = FirebaseRtdbClient.put(
                BackendConfig.Paths.ORDERS,
                BackendJsonCodec.encodeOrdersMap(snapshot.orders)
            )
            val bRes = FirebaseRtdbClient.put(
                BackendConfig.Paths.BANNERS,
                BackendJsonCodec.encodeBannersMap(snapshot.banners)
            )
            val cfgRes = FirebaseRtdbClient.put(
                BackendConfig.Paths.APP_CONFIG,
                BackendJsonCodec.appConfigToJson(snapshot.appConfig).toString()
            )

            val allOk = pRes.isSuccess && cRes.isSuccess && oRes.isSuccess && bRes.isSuccess && cfgRes.isSuccess
            val err = listOf(pRes, cRes, oRes, bRes, cfgRes).firstOrNull { !it.isSuccess }?.errorMessage
            val now = System.currentTimeMillis()
            if (allOk) cache.saveLastSyncMillis(now)

            _uiState.update {
                it.copy(
                    isSyncing = false,
                    syncState = if (allOk) SyncState.LIVE else SyncState.ERROR,
                    lastSyncMillis = if (allOk) now else it.lastSyncMillis,
                    lastError = err,
                    statusMessage = if (allOk) "All data pushed to Firebase RTDB" else (err ?: "Push failed")
                )
            }
        }
    }

    // ---- Products CRUD (/products) ----
    fun saveProduct(product: ShopProduct) {
        val cleanId = product.id.ifBlank { "prod-${UUID.randomUUID().toString().take(8)}" }
        val normalized = product.copy(
            id = cleanId,
            title = product.title.trim(),
            description = product.description.trim(),
            unit = product.unit.trim().ifBlank { "1 pc" },
            imageUrl = product.imageUrl.trim(),
            updatedAtMillis = System.currentTimeMillis()
        )
        _uiState.update { state ->
            val exists = state.products.any { it.id == normalized.id }
            val updated = if (exists) {
                state.products.map { if (it.id == normalized.id) normalized else it }
            } else {
                listOf(normalized) + state.products
            }.sortedByDescending { it.updatedAtMillis }
            cache.saveProducts(updated)
            state.copy(
                products = updated,
                statusMessage = if (exists) "Item updated" else "Item added"
            )
        }
        syncPut("${BackendConfig.Paths.PRODUCTS}/${normalized.id}", BackendJsonCodec.productToJson(normalized).toString())
    }

    fun deleteProduct(productId: String) {
        _uiState.update { state ->
            val updated = state.products.filterNot { it.id == productId }
            cache.saveProducts(updated)
            state.copy(products = updated, statusMessage = "Item deleted")
        }
        syncDelete("${BackendConfig.Paths.PRODUCTS}/$productId")
    }

    fun toggleProductActive(product: ShopProduct) {
        saveProduct(product.copy(active = !product.active))
    }

    // ---- Categories CRUD (/categories) ----
    fun saveCategory(category: ShopCategory) {
        val cleanId = category.id.ifBlank { "cat-${UUID.randomUUID().toString().take(6)}" }
        val normalized = category.copy(
            id = cleanId,
            name = category.name.trim(),
            iconTag = category.iconTag.trim().ifBlank { "Store" }
        )
        _uiState.update { state ->
            val exists = state.categories.any { it.id == normalized.id }
            val updated = if (exists) {
                state.categories.map { if (it.id == normalized.id) normalized else it }
            } else {
                state.categories + normalized.copy(sortOrder = state.categories.size + 1)
            }.sortedBy { it.sortOrder }
            cache.saveCategories(updated)
            state.copy(
                categories = updated,
                statusMessage = if (exists) "Category updated" else "Category added"
            )
        }
        syncPut("${BackendConfig.Paths.CATEGORIES}/${normalized.id}", BackendJsonCodec.categoryToJson(normalized).toString())
    }

    fun deleteCategory(categoryId: String) {
        _uiState.update { state ->
            val updated = state.categories.filterNot { it.id == categoryId }
            cache.saveCategories(updated)
            state.copy(categories = updated, statusMessage = "Category deleted")
        }
        syncDelete("${BackendConfig.Paths.CATEGORIES}/$categoryId")
    }

    // ---- Orders CRUD (/orders) ----
    fun saveOrder(order: ShopOrder) {
        val cleanId = order.id.ifBlank { "ord-${(1000..9999).random()}" }
        val normalized = order.copy(
            id = cleanId,
            customerName = order.customerName.trim().ifBlank { "Walk-in Customer" },
            customerPhone = order.customerPhone.trim(),
            itemsSummary = order.itemsSummary.trim(),
            createdAtMillis = if (order.createdAtMillis > 0L) order.createdAtMillis else System.currentTimeMillis()
        )
        _uiState.update { state ->
            val exists = state.orders.any { it.id == normalized.id }
            val updated = if (exists) {
                state.orders.map { if (it.id == normalized.id) normalized else it }
            } else {
                listOf(normalized) + state.orders
            }.sortedByDescending { it.createdAtMillis }
            cache.saveOrders(updated)
            state.copy(
                orders = updated,
                statusMessage = if (exists) "Order ${normalized.status.label}" else "Order created"
            )
        }
        syncPut("${BackendConfig.Paths.ORDERS}/${normalized.id}", BackendJsonCodec.orderToJson(normalized).toString())
    }

    fun updateOrderStatus(order: ShopOrder, newStatus: OrderStatus) {
        saveOrder(order.copy(status = newStatus))
    }

    fun deleteOrder(orderId: String) {
        _uiState.update { state ->
            val updated = state.orders.filterNot { it.id == orderId }
            cache.saveOrders(updated)
            state.copy(orders = updated, statusMessage = "Order deleted")
        }
        syncDelete("${BackendConfig.Paths.ORDERS}/$orderId")
    }

    // ---- Banners CRUD (/banners) ----
    fun saveBanner(banner: HomeBanner) {
        val cleanId = banner.id.ifBlank { "ban-${UUID.randomUUID().toString().take(6)}" }
        val normalized = banner.copy(
            id = cleanId,
            title = banner.title.trim(),
            subtitle = banner.subtitle.trim(),
            imageUrl = banner.imageUrl.trim(),
            badgeText = banner.badgeText.trim().ifBlank { "NOTICE" },
            ctaText = banner.ctaText.trim().ifBlank { "Explore" }
        )
        _uiState.update { state ->
            val exists = state.banners.any { it.id == normalized.id }
            val updated = if (exists) {
                state.banners.map { if (it.id == normalized.id) normalized else it }
            } else {
                state.banners + normalized.copy(priority = state.banners.size + 1)
            }.sortedBy { it.priority }
            cache.saveBanners(updated)
            state.copy(
                banners = updated,
                statusMessage = if (exists) "Banner updated" else "Banner added"
            )
        }
        syncPut("${BackendConfig.Paths.BANNERS}/${normalized.id}", BackendJsonCodec.bannerToJson(normalized).toString())
    }

    fun toggleBannerActive(banner: HomeBanner) {
        saveBanner(banner.copy(active = !banner.active))
    }

    fun deleteBanner(bannerId: String) {
        _uiState.update { state ->
            val updated = state.banners.filterNot { it.id == bannerId }
            cache.saveBanners(updated)
            state.copy(banners = updated, statusMessage = "Banner deleted")
        }
        syncDelete("${BackendConfig.Paths.BANNERS}/$bannerId")
    }

    // ---- App Config (/app_config) ----
    fun updateAppConfig(transform: (RemoteAppConfig) -> RemoteAppConfig) {
        var nextConfig = _uiState.value.appConfig
        _uiState.update { state ->
            nextConfig = transform(state.appConfig).copy(updatedAtMillis = System.currentTimeMillis())
            cache.saveAppConfig(nextConfig)
            state.copy(
                appConfig = nextConfig,
                updateDialogDismissedThisSession = false,
                statusMessage = "Remote config saved"
            )
        }
        syncPut(BackendConfig.Paths.APP_CONFIG, BackendJsonCodec.appConfigToJson(nextConfig).toString())
    }

    fun resetSeedData() {
        val products = AdminSeedData.defaultProducts()
        val categories = AdminSeedData.defaultCategories()
        val orders = AdminSeedData.defaultOrders()
        val banners = AdminSeedData.defaultBanners()
        val config = AdminSeedData.defaultAppConfig()

        cache.saveProducts(products)
        cache.saveCategories(categories)
        cache.saveOrders(orders)
        cache.saveBanners(banners)
        cache.saveAppConfig(config)

        _uiState.update {
            it.copy(
                products = products,
                categories = categories,
                orders = orders,
                banners = banners,
                appConfig = config,
                statusMessage = "Demo shop data restored locally"
            )
        }
    }

    private fun syncPut(path: String, jsonBody: String) {
        if (BackendConfig.isPlaceholderUrl) return
        viewModelScope.launch {
            val res = FirebaseRtdbClient.put(path, jsonBody)
            if (res.isSuccess) {
                val now = System.currentTimeMillis()
                cache.saveLastSyncMillis(now)
                _uiState.update {
                    it.copy(syncState = SyncState.LIVE, lastSyncMillis = now, lastError = null)
                }
            } else {
                _uiState.update {
                    it.copy(
                        syncState = SyncState.ERROR,
                        lastError = res.errorMessage,
                        statusMessage = "Saved locally · Remote error: ${res.errorMessage}"
                    )
                }
            }
        }
    }

    private fun syncDelete(path: String) {
        if (BackendConfig.isPlaceholderUrl) return
        viewModelScope.launch {
            val res = FirebaseRtdbClient.delete(path)
            if (res.isSuccess) {
                val now = System.currentTimeMillis()
                cache.saveLastSyncMillis(now)
                _uiState.update {
                    it.copy(syncState = SyncState.LIVE, lastSyncMillis = now, lastError = null)
                }
            } else {
                _uiState.update {
                    it.copy(
                        syncState = SyncState.ERROR,
                        lastError = res.errorMessage,
                        statusMessage = "Deleted locally · Remote error: ${res.errorMessage}"
                    )
                }
            }
        }
    }
}
