package com.nh.xtriotunnelapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SettingsApplications
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nh.xtriotunnelapp.BackendConfig
import com.nh.xtriotunnelapp.data.backend.HomeBanner
import com.nh.xtriotunnelapp.data.backend.OrderStatus
import com.nh.xtriotunnelapp.data.backend.RemoteAppConfig
import com.nh.xtriotunnelapp.data.backend.ShopCategory
import com.nh.xtriotunnelapp.data.backend.ShopOrder
import com.nh.xtriotunnelapp.data.backend.ShopProduct
import com.nh.xtriotunnelapp.data.backend.SyncState
import com.nh.xtriotunnelapp.ui.components.BannerEditorDialog
import com.nh.xtriotunnelapp.ui.components.CategoryEditorDialog
import com.nh.xtriotunnelapp.ui.components.EmptyStatePanel
import com.nh.xtriotunnelapp.ui.components.OrderEditorDialog
import com.nh.xtriotunnelapp.ui.components.PillTag
import com.nh.xtriotunnelapp.ui.components.ProductEditorDialog
import com.nh.xtriotunnelapp.ui.components.RemoteImageThumbnail
import com.nh.xtriotunnelapp.ui.components.SectionHeader
import com.nh.xtriotunnelapp.ui.components.SurfaceCard
import com.nh.xtriotunnelapp.ui.components.formatDateShort
import com.nh.xtriotunnelapp.viewmodel.AdminUiState
import java.util.Locale

private enum class AdminTab(val label: String, val icon: ImageVector) {
    DASHBOARD("Stats", Icons.Rounded.Dashboard),
    PRODUCTS("Items", Icons.Rounded.Inventory2),
    ORDERS("Orders", Icons.Rounded.ReceiptLong),
    BANNERS("Banners", Icons.Rounded.Campaign),
    CONFIG("Config", Icons.Rounded.SettingsApplications)
}

private fun formatCurrency(amount: Double): String {
    val formatted = if (amount % 1.0 == 0.0) {
        String.format(Locale.US, "%,.0f", amount)
    } else {
        String.format(Locale.US, "%,.2f", amount)
    }
    return "${BackendConfig.CURRENCY_SYMBOL}$formatted"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    state: AdminUiState,
    onNavigateBack: () -> Unit,
    onLockAdmin: () -> Unit,
    onRefreshRemote: () -> Unit,
    onPushAllRemote: () -> Unit,
    onSaveProduct: (ShopProduct) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onToggleProductActive: (ShopProduct) -> Unit,
    onSaveCategory: (ShopCategory) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onSaveOrder: (ShopOrder) -> Unit,
    onUpdateOrderStatus: (ShopOrder, OrderStatus) -> Unit,
    onDeleteOrder: (String) -> Unit,
    onSaveBanner: (HomeBanner) -> Unit,
    onToggleBannerActive: (HomeBanner) -> Unit,
    onDeleteBanner: (String) -> Unit,
    onUpdateAppConfig: ((RemoteAppConfig) -> RemoteAppConfig) -> Unit,
    onResetDemoData: () -> Unit
) {
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val selectedTab = AdminTab.entries[selectedTabIndex]

    var editingProduct by remember { mutableStateOf<ShopProduct?>(null) }
    var showProductDialog by remember { mutableStateOf(false) }

    var editingCategory by remember { mutableStateOf<ShopCategory?>(null) }
    var showCategoryDialog by remember { mutableStateOf(false) }

    var editingOrder by remember { mutableStateOf<ShopOrder?>(null) }
    var showOrderDialog by remember { mutableStateOf(false) }

    var editingBanner by remember { mutableStateOf<HomeBanner?>(null) }
    var showBannerDialog by remember { mutableStateOf(false) }

    var pendingDeleteLabel by remember { mutableStateOf<String?>(null) }
    var pendingDeleteAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    fun confirmDelete(label: String, action: () -> Unit) {
        pendingDeleteLabel = label
        pendingDeleteAction = action
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "Admin Panel",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = state.syncState.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = when (state.syncState) {
                                SyncState.LIVE -> MaterialTheme.colorScheme.tertiary
                                SyncState.SYNCING -> MaterialTheme.colorScheme.primary
                                SyncState.ERROR -> MaterialTheme.colorScheme.error
                                SyncState.LOCAL -> MaterialTheme.colorScheme.secondary
                            }
                        )
                    }
                },
                actions = {
                    if (state.isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(horizontal = 12.dp)
                                .size(20.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        IconButton(onClick = onRefreshRemote) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Sync from Firebase RTDB")
                        }
                    }
                    IconButton(onClick = onLockAdmin) {
                        Icon(
                            Icons.Rounded.Lock,
                            contentDescription = "Lock Admin Panel",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            when (selectedTab) {
                AdminTab.PRODUCTS -> FloatingActionButton(
                    onClick = {
                        editingProduct = null
                        showProductDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add Item")
                }
                AdminTab.ORDERS -> FloatingActionButton(
                    onClick = {
                        editingOrder = null
                        showOrderDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "New Order")
                }
                AdminTab.BANNERS -> FloatingActionButton(
                    onClick = {
                        editingBanner = null
                        showBannerDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add Banner")
                }
                else -> Unit
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            ScrollableTabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = MaterialTheme.colorScheme.surface,
                edgePadding = 12.dp
            ) {
                AdminTab.entries.forEachIndexed { index, tab ->
                    Tab(
                        selected = selectedTabIndex == index,
                        onClick = { selectedTabIndex = index },
                        text = { Text(tab.label, maxLines = 1) },
                        icon = { Icon(tab.icon, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                }
            }

            when (selectedTab) {
                AdminTab.DASHBOARD -> DashboardTabContent(
                    state = state,
                    onRefreshRemote = onRefreshRemote,
                    onPushAllRemote = onPushAllRemote,
                    onAddItem = {
                        editingProduct = null
                        showProductDialog = true
                    },
                    onAddBanner = {
                        editingBanner = null
                        showBannerDialog = true
                    },
                    onAddOrder = {
                        editingOrder = null
                        showOrderDialog = true
                    },
                    onOpenConfigTab = { selectedTabIndex = AdminTab.CONFIG.ordinal },
                    onOpenOrdersTab = { selectedTabIndex = AdminTab.ORDERS.ordinal },
                    onUpdateOrderStatus = onUpdateOrderStatus
                )

                AdminTab.PRODUCTS -> ProductsTabContent(
                    state = state,
                    onAddProduct = {
                        editingProduct = null
                        showProductDialog = true
                    },
                    onEditProduct = { product ->
                        editingProduct = product
                        showProductDialog = true
                    },
                    onDeleteProduct = { product ->
                        confirmDelete("item \"${product.title}\"") { onDeleteProduct(product.id) }
                    },
                    onToggleProductActive = onToggleProductActive,
                    onAddCategory = {
                        editingCategory = null
                        showCategoryDialog = true
                    },
                    onEditCategory = { cat ->
                        editingCategory = cat
                        showCategoryDialog = true
                    },
                    onDeleteCategory = { cat ->
                        confirmDelete("category \"${cat.name}\"") { onDeleteCategory(cat.id) }
                    }
                )

                AdminTab.ORDERS -> OrdersTabContent(
                    state = state,
                    onAddOrder = {
                        editingOrder = null
                        showOrderDialog = true
                    },
                    onEditOrder = { order ->
                        editingOrder = order
                        showOrderDialog = true
                    },
                    onUpdateOrderStatus = onUpdateOrderStatus,
                    onDeleteOrder = { order ->
                        confirmDelete("order #${order.id}") { onDeleteOrder(order.id) }
                    }
                )

                AdminTab.BANNERS -> BannersTabContent(
                    state = state,
                    onSaveAnnouncement = { enabled, title, text ->
                        onUpdateAppConfig {
                            it.copy(
                                announcementEnabled = enabled,
                                announcementTitle = title.trim(),
                                announcementText = text.trim()
                            )
                        }
                    },
                    onAddBanner = {
                        editingBanner = null
                        showBannerDialog = true
                    },
                    onEditBanner = { banner ->
                        editingBanner = banner
                        showBannerDialog = true
                    },
                    onToggleBannerActive = onToggleBannerActive,
                    onDeleteBanner = { banner ->
                        confirmDelete("banner \"${banner.title}\"") { onDeleteBanner(banner.id) }
                    }
                )

                AdminTab.CONFIG -> ConfigTabContent(
                    state = state,
                    onUpdateAppConfig = onUpdateAppConfig,
                    onRefreshRemote = onRefreshRemote,
                    onPushAllRemote = onPushAllRemote,
                    onResetDemoData = onResetDemoData,
                    onLockAdmin = onLockAdmin
                )
            }
        }
    }

    if (showProductDialog) {
        ProductEditorDialog(
            initial = editingProduct,
            categories = state.categories,
            onDismiss = { showProductDialog = false },
            onSave = { product ->
                onSaveProduct(product)
                showProductDialog = false
            }
        )
    }

    if (showCategoryDialog) {
        CategoryEditorDialog(
            initial = editingCategory,
            onDismiss = { showCategoryDialog = false },
            onSave = { cat ->
                onSaveCategory(cat)
                showCategoryDialog = false
            }
        )
    }

    if (showOrderDialog) {
        OrderEditorDialog(
            initial = editingOrder,
            onDismiss = { showOrderDialog = false },
            onSave = { order ->
                onSaveOrder(order)
                showOrderDialog = false
            }
        )
    }

    if (showBannerDialog) {
        BannerEditorDialog(
            initial = editingBanner,
            onDismiss = { showBannerDialog = false },
            onSave = { banner ->
                onSaveBanner(banner)
                showBannerDialog = false
            }
        )
    }

    if (pendingDeleteLabel != null && pendingDeleteAction != null) {
        AlertDialog(
            onDismissRequest = {
                pendingDeleteLabel = null
                pendingDeleteAction = null
            },
            title = { Text("Delete Confirmation") },
            text = { Text("Permanently remove ${pendingDeleteLabel.orEmpty()}?") },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingDeleteLabel = null
                        pendingDeleteAction = null
                    }
                ) { Text("Cancel") }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteAction?.invoke()
                        pendingDeleteLabel = null
                        pendingDeleteAction = null
                    }
                ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            }
        )
    }
}

// ---------------------------------------------------------------------------
// 1. Real-Time Admin Stats Dashboard Tab
// ---------------------------------------------------------------------------
@Composable
private fun DashboardTabContent(
    state: AdminUiState,
    onRefreshRemote: () -> Unit,
    onPushAllRemote: () -> Unit,
    onAddItem: () -> Unit,
    onAddBanner: () -> Unit,
    onAddOrder: () -> Unit,
    onOpenConfigTab: () -> Unit,
    onOpenOrdersTab: () -> Unit,
    onUpdateOrderStatus: (ShopOrder, OrderStatus) -> Unit
) {
    val stats = state.stats
    val lowStockProducts = remember(state.products) { state.products.filter { it.stock <= 5 } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 2x2 Real-Time Stats Grid
        item {
            SectionHeader(
                title = "Real-Time Overview",
                subtitle = "Live store totals synced across /products, /orders, /banners"
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatKpiCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.Inventory2,
                        accent = MaterialTheme.colorScheme.primary,
                        label = "Total Items",
                        value = stats.totalItems.toString(),
                        caption = "${stats.activeItems} active · ${stats.totalCategories} cats"
                    )
                    StatKpiCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.ReceiptLong,
                        accent = MaterialTheme.colorScheme.tertiary,
                        label = "Orders",
                        value = stats.totalOrders.toString(),
                        caption = "${stats.deliveredOrders} delivered"
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatKpiCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.HourglassTop,
                        accent = MaterialTheme.colorScheme.secondary,
                        label = "Pending",
                        value = stats.pendingOrders.toString(),
                        caption = if (stats.pendingOrders > 0) "Needs action" else "All clear"
                    )
                    StatKpiCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.Payments,
                        accent = MaterialTheme.colorScheme.tertiary,
                        label = "Revenue",
                        value = formatCurrency(stats.totalRevenue),
                        caption = "Excl. cancelled"
                    )
                }
            }
        }

        // Backend Sync Card
        item {
            val statusIcon = when (state.syncState) {
                SyncState.LIVE -> Icons.Rounded.CloudDone
                SyncState.SYNCING -> Icons.Rounded.CloudSync
                SyncState.ERROR -> Icons.Rounded.CloudOff
                SyncState.LOCAL -> Icons.Rounded.CloudUpload
            }
            val statusTint = when (state.syncState) {
                SyncState.LIVE -> MaterialTheme.colorScheme.tertiary
                SyncState.SYNCING -> MaterialTheme.colorScheme.primary
                SyncState.ERROR -> MaterialTheme.colorScheme.error
                SyncState.LOCAL -> MaterialTheme.colorScheme.secondary
            }
            SurfaceCard(borderColor = statusTint.copy(alpha = 0.35f)) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(statusTint.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(statusIcon, contentDescription = null, tint = statusTint)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Firebase RTDB REST · ${state.syncState.label}",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = BackendConfig.BASE_URL,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (BackendConfig.isPlaceholderUrl) {
                        Text(
                            text = "Running in instant local cache mode. Replace BASE_URL in BackendConfig.kt with your Firebase RTDB URL to enable live multi-device sync.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (state.lastError != null) {
                        Text(
                            text = state.lastError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else if (state.lastSyncMillis > 0L) {
                        Text(
                            text = "Last synced: ${formatDateShort(state.lastSyncMillis)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            modifier = Modifier.weight(1f),
                            onClick = onRefreshRemote,
                            enabled = !state.isSyncing
                        ) {
                            Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pull Live")
                        }
                        Button(
                            modifier = Modifier.weight(1f),
                            onClick = onPushAllRemote,
                            enabled = !state.isSyncing
                        ) {
                            Icon(Icons.Rounded.CloudUpload, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Push All")
                        }
                    }
                }
            }
        }

        // Quick Actions
        item {
            SectionHeader(title = "Quick Actions")
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(onClick = onAddItem) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Item")
                }
                FilledTonalButton(onClick = onAddBanner) {
                    Icon(Icons.Rounded.Campaign, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New Banner")
                }
                FilledTonalButton(onClick = onAddOrder) {
                    Icon(Icons.Rounded.ReceiptLong, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New Order")
                }
                OutlinedButton(onClick = onOpenConfigTab) {
                    Icon(Icons.Rounded.Build, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Maintenance")
                }
            }
        }

        // Low stock alert
        if (lowStockProducts.isNotEmpty()) {
            item {
                SurfaceCard(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${lowStockProducts.size} Low Stock Item(s)",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = lowStockProducts.take(3).joinToString(", ") { "${it.title} (${it.stock})" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Remote Flags Summary
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PillTag(
                    text = if (state.appConfig.maintenanceMode) "MAINTENANCE ON" else "SERVICE ONLINE",
                    containerColor = if (state.appConfig.maintenanceMode) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.tertiaryContainer
                    },
                    contentColor = if (state.appConfig.maintenanceMode) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    }
                )
                PillTag(
                    text = if (state.appConfig.forceUpdateEnabled) "FORCE UPDATE ON" else "UPDATE OFF",
                    containerColor = if (state.appConfig.forceUpdateEnabled) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    contentColor = if (state.appConfig.forceUpdateEnabled) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                PillTag(text = "${stats.activeBanners} Live Banners")
            }
        }

        // Recent Orders
        item {
            SectionHeader(
                title = "Recent Orders",
                trailing = {
                    TextButton(onClick = onOpenOrdersTab) { Text("View All") }
                }
            )
        }
        items(state.orders.take(3), key = { it.id }) { order ->
            SurfaceCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = order.customerName,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${order.itemCount} items · ${formatCurrency(order.totalAmount)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OrderStatusPill(order.status)
                        if (order.status != OrderStatus.DELIVERED && order.status != OrderStatus.CANCELLED) {
                            TextButton(
                                onClick = { onUpdateOrderStatus(order, order.status.nextStatus()) }
                            ) {
                                Text(order.status.nextActionLabel())
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatKpiCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    accent: Color,
    label: String,
    value: String,
    caption: String
) {
    SurfaceCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 2. Full CRUD Manager Tab (/products & /categories)
// ---------------------------------------------------------------------------
@Composable
private fun ProductsTabContent(
    state: AdminUiState,
    onAddProduct: () -> Unit,
    onEditProduct: (ShopProduct) -> Unit,
    onDeleteProduct: (ShopProduct) -> Unit,
    onToggleProductActive: (ShopProduct) -> Unit,
    onAddCategory: () -> Unit,
    onEditCategory: (ShopCategory) -> Unit,
    onDeleteCategory: (ShopCategory) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf("ALL") }

    val filtered = remember(state.products, query, selectedCategoryId) {
        state.products.filter { item ->
            val matchesCat = selectedCategoryId == "ALL" || item.categoryId == selectedCategoryId
            val q = query.trim().lowercase(Locale.US)
            val matchesQuery = q.isEmpty() ||
                item.title.lowercase(Locale.US).contains(q) ||
                item.description.lowercase(Locale.US).contains(q)
            matchesCat && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text("Search items...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCategoryId == "ALL",
                    onClick = { selectedCategoryId = "ALL" },
                    label = { Text("All (${state.products.size})") }
                )
                state.categories.forEach { cat ->
                    FilterChip(
                        selected = selectedCategoryId == cat.id,
                        onClick = { selectedCategoryId = cat.id },
                        label = { Text(cat.name) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.ShoppingBag,
                    title = "No items found",
                    description = "Add your first product with image URL, title, and price.",
                    action = {
                        Button(onClick = onAddProduct) { Text("Add Item") }
                    }
                )
            }
        } else {
            items(filtered, key = { it.id }) { product ->
                val catName = state.categories.firstOrNull { it.id == product.categoryId }?.name ?: "General"
                SurfaceCard {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            RemoteImageThumbnail(
                                imageUrl = product.imageUrl,
                                contentDescription = product.title,
                                modifier = Modifier.size(62.dp),
                                cornerRadius = 12.dp,
                                fallbackIcon = Icons.Rounded.ShoppingBag
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = product.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${formatCurrency(product.price)} / ${product.unit}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    PillTag(text = catName)
                                    PillTag(
                                        text = "Stock ${product.stock}",
                                        containerColor = if (product.stock <= 5) {
                                            MaterialTheme.colorScheme.errorContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        },
                                        contentColor = if (product.stock <= 5) {
                                            MaterialTheme.colorScheme.onErrorContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                            Switch(
                                checked = product.active,
                                onCheckedChange = { onToggleProductActive(product) }
                            )
                        }
                        if (product.description.isNotBlank()) {
                            Text(
                                text = product.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { onEditProduct(product) }) {
                                Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Edit")
                            }
                            TextButton(onClick = { onDeleteProduct(product) }) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Delete", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }

        // Categories CRUD Section
        item {
            Spacer(Modifier.height(6.dp))
            SectionHeader(
                title = "Categories (/categories)",
                subtitle = "${state.categories.size} categories configured",
                trailing = {
                    TextButton(onClick = onAddCategory) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            )
        }
        item {
            SurfaceCard {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    if (state.categories.isEmpty()) {
                        Text(
                            text = "No categories yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        state.categories.forEachIndexed { idx, cat ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.Category,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cat.name, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = "Order #${cat.sortOrder} · ${if (cat.active) "Active" else "Hidden"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onEditCategory(cat) }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit Category", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteCategory(cat) }) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "Delete Category",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (idx < state.categories.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 3. Orders Management Tab (/orders)
// ---------------------------------------------------------------------------
@Composable
private fun OrdersTabContent(
    state: AdminUiState,
    onAddOrder: () -> Unit,
    onEditOrder: (ShopOrder) -> Unit,
    onUpdateOrderStatus: (ShopOrder, OrderStatus) -> Unit,
    onDeleteOrder: (ShopOrder) -> Unit
) {
    var statusFilter by remember { mutableStateOf<OrderStatus?>(null) }
    val filtered = remember(state.orders, statusFilter) {
        if (statusFilter == null) state.orders
        else state.orders.filter { it.status == statusFilter }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = statusFilter == null,
                    onClick = { statusFilter = null },
                    label = { Text("All (${state.orders.size})") }
                )
                OrderStatus.entries.forEach { st ->
                    val count = state.orders.count { it.status == st }
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = st },
                        label = { Text("${st.label} ($count)") }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.ReceiptLong,
                    title = "No orders here",
                    description = "Orders synced from /orders or created manually will appear here.",
                    action = {
                        Button(onClick = onAddOrder) { Text("Create Order") }
                    }
                )
            }
        } else {
            items(filtered, key = { it.id }) { order ->
                SurfaceCard {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = order.customerName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "#${order.id} · ${formatDateShort(order.createdAtMillis)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OrderStatusPill(order.status)
                        }
                        if (order.itemsSummary.isNotBlank()) {
                            Text(
                                text = order.itemsSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${order.itemCount} item(s) · ${formatCurrency(order.totalAmount)}",
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (order.customerPhone.isNotBlank()) {
                                Text(
                                    text = order.customerPhone,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row {
                                TextButton(onClick = { onEditOrder(order) }) {
                                    Text("Edit")
                                }
                                TextButton(onClick = { onDeleteOrder(order) }) {
                                    Text("Delete", color = MaterialTheme.colorScheme.error)
                                }
                            }
                            if (order.status != OrderStatus.DELIVERED) {
                                FilledTonalButton(
                                    onClick = { onUpdateOrderStatus(order, order.status.nextStatus()) }
                                ) {
                                    Text(order.status.nextActionLabel())
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderStatusPill(status: OrderStatus) {
    val (bg, fg) = when (status) {
        OrderStatus.PENDING -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        OrderStatus.CONFIRMED -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        OrderStatus.DELIVERED -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        OrderStatus.CANCELLED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }
    PillTag(text = status.label.uppercase(Locale.US), containerColor = bg, contentColor = fg)
}

// ---------------------------------------------------------------------------
// 4. Live Home Banners & Announcement Notice Tab (/banners & /app_config)
// ---------------------------------------------------------------------------
@Composable
private fun BannersTabContent(
    state: AdminUiState,
    onSaveAnnouncement: (Boolean, String, String) -> Unit,
    onAddBanner: () -> Unit,
    onEditBanner: (HomeBanner) -> Unit,
    onToggleBannerActive: (HomeBanner) -> Unit,
    onDeleteBanner: (HomeBanner) -> Unit
) {
    var noticeEnabled by remember(state.appConfig.announcementEnabled) {
        mutableStateOf(state.appConfig.announcementEnabled)
    }
    var noticeTitle by remember(state.appConfig.announcementTitle) {
        mutableStateOf(state.appConfig.announcementTitle)
    }
    var noticeText by remember(state.appConfig.announcementText) {
        mutableStateOf(state.appConfig.announcementText)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SurfaceCard {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Home Announcement Notice", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Shown at the top of Home Screen",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = noticeEnabled, onCheckedChange = { noticeEnabled = it })
                    }
                    OutlinedTextField(
                        value = noticeTitle,
                        onValueChange = { noticeTitle = it },
                        label = { Text("Notice Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = noticeText,
                        onValueChange = { noticeText = it },
                        label = { Text("Announcement Message") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onSaveAnnouncement(noticeEnabled, noticeTitle, noticeText) },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Save Notice")
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Live Home Banners (/banners)",
                subtitle = "${state.stats.activeBanners} active of ${state.banners.size}",
                trailing = {
                    TextButton(onClick = onAddBanner) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Banner")
                    }
                }
            )
        }

        if (state.banners.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.Campaign,
                    title = "No banners yet",
                    description = "Publish live promo or notice banners to the Home screen.",
                    action = {
                        Button(onClick = onAddBanner) { Text("Create Banner") }
                    }
                )
            }
        } else {
            items(state.banners, key = { it.id }) { banner ->
                SurfaceCard {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            RemoteImageThumbnail(
                                imageUrl = banner.imageUrl,
                                contentDescription = banner.title,
                                modifier = Modifier.size(56.dp),
                                cornerRadius = 12.dp,
                                fallbackIcon = Icons.Rounded.Campaign
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    PillTag(
                                        text = banner.badgeText,
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    PillTag(text = "P${banner.priority}")
                                }
                                Text(
                                    text = banner.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (banner.subtitle.isNotBlank()) {
                                    Text(
                                        text = banner.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Switch(
                                checked = banner.active,
                                onCheckedChange = { onToggleBannerActive(banner) }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { onEditBanner(banner) }) {
                                Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Edit")
                            }
                            TextButton(onClick = { onDeleteBanner(banner) }) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Delete", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 5. Remote Maintenance, Force Update & Backend Config Tab (/app_config)
// ---------------------------------------------------------------------------
@Composable
private fun ConfigTabContent(
    state: AdminUiState,
    onUpdateAppConfig: ((RemoteAppConfig) -> RemoteAppConfig) -> Unit,
    onRefreshRemote: () -> Unit,
    onPushAllRemote: () -> Unit,
    onResetDemoData: () -> Unit,
    onLockAdmin: () -> Unit
) {
    val cfg = state.appConfig
    var maintenanceEnabled by remember(cfg.maintenanceMode) { mutableStateOf(cfg.maintenanceMode) }
    var maintenanceTitle by remember(cfg.maintenanceTitle) { mutableStateOf(cfg.maintenanceTitle) }
    var maintenanceMessage by remember(cfg.maintenanceMessage) { mutableStateOf(cfg.maintenanceMessage) }

    var forceUpdateEnabled by remember(cfg.forceUpdateEnabled) { mutableStateOf(cfg.forceUpdateEnabled) }
    var minVersionText by remember(cfg.minVersionCode) { mutableStateOf(cfg.minVersionCode.toString()) }
    var latestVersionName by remember(cfg.latestVersionName) { mutableStateOf(cfg.latestVersionName) }
    var updateMessage by remember(cfg.updateMessage) { mutableStateOf(cfg.updateMessage) }
    var updateUrl by remember(cfg.updateUrl) { mutableStateOf(cfg.updateUrl) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Remote Maintenance Mode
        item {
            SurfaceCard(
                borderColor = if (maintenanceEnabled) {
                    MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                }
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Build,
                                contentDescription = null,
                                tint = if (maintenanceEnabled) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text("Remote Maintenance Mode", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Blocks regular users when turned ON (Admins bypass)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(checked = maintenanceEnabled, onCheckedChange = { maintenanceEnabled = it })
                    }
                    OutlinedTextField(
                        value = maintenanceTitle,
                        onValueChange = { maintenanceTitle = it },
                        label = { Text("Dialog Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = maintenanceMessage,
                        onValueChange = { maintenanceMessage = it },
                        label = { Text("Message to Users") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onUpdateAppConfig {
                                it.copy(
                                    maintenanceMode = maintenanceEnabled,
                                    maintenanceTitle = maintenanceTitle.trim(),
                                    maintenanceMessage = maintenanceMessage.trim()
                                )
                            }
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Apply Maintenance")
                    }
                }
            }
        }

        // Force Update Dialog Control
        item {
            SurfaceCard(
                borderColor = if (forceUpdateEnabled) {
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                }
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Column {
                                Text("Force Update Dialog", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Prompts users on older version codes to upgrade",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(checked = forceUpdateEnabled, onCheckedChange = { forceUpdateEnabled = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = minVersionText,
                            onValueChange = { minVersionText = it },
                            label = { Text("Min VersionCode") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = latestVersionName,
                            onValueChange = { latestVersionName = it },
                            label = { Text("Latest Version") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = updateUrl,
                        onValueChange = { updateUrl = it },
                        label = { Text("Download / Store URL") },
                        placeholder = { Text("https://...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = updateMessage,
                        onValueChange = { updateMessage = it },
                        label = { Text("Update Notes") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val minCode = minVersionText.trim().toIntOrNull()?.coerceAtLeast(1) ?: 1
                            onUpdateAppConfig {
                                it.copy(
                                    forceUpdateEnabled = forceUpdateEnabled,
                                    minVersionCode = minCode,
                                    latestVersionName = latestVersionName.trim().ifBlank { "1.0.0" },
                                    updateUrl = updateUrl.trim(),
                                    updateMessage = updateMessage.trim()
                                )
                            }
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Apply Update Rule")
                    }
                }
            }
        }

        // Schema Pack & Sync Utilities
        item {
            SurfaceCard {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Synced Schema Pack (BackendConfig.kt)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = BackendConfig.BASE_URL,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PillTag(BackendConfig.Paths.PRODUCTS)
                        PillTag(BackendConfig.Paths.CATEGORIES)
                        PillTag(BackendConfig.Paths.ORDERS)
                        PillTag(BackendConfig.Paths.BANNERS)
                        PillTag(BackendConfig.Paths.APP_CONFIG)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            modifier = Modifier.weight(1f),
                            onClick = onRefreshRemote
                        ) {
                            Text("Pull Remote")
                        }
                        OutlinedButton(
                            modifier = Modifier.weight(1f),
                            onClick = onPushAllRemote
                        ) {
                            Text("Push Local")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            modifier = Modifier.weight(1f),
                            onClick = onResetDemoData
                        ) {
                            Icon(Icons.Rounded.Restore, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Reset Demo")
                        }
                        Button(
                            modifier = Modifier.weight(1f),
                            onClick = onLockAdmin
                        ) {
                            Icon(Icons.Rounded.Lock, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Lock Admin")
                        }
                    }
                }
            }
        }
    }
}
