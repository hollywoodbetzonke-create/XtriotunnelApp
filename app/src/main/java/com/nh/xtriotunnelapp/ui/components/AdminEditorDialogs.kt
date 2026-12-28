package com.nh.xtriotunnelapp.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nh.xtriotunnelapp.BackendConfig
import com.nh.xtriotunnelapp.data.backend.HomeBanner
import com.nh.xtriotunnelapp.data.backend.OrderStatus
import com.nh.xtriotunnelapp.data.backend.ShopCategory
import com.nh.xtriotunnelapp.data.backend.ShopOrder
import com.nh.xtriotunnelapp.data.backend.ShopProduct

@Composable
fun ProductEditorDialog(
    initial: ShopProduct?,
    categories: List<ShopCategory>,
    onDismiss: () -> Unit,
    onSave: (ShopProduct) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var priceText by remember {
        mutableStateOf(if (initial != null && initial.price > 0.0) initial.price.toString() else "")
    }
    var unit by remember { mutableStateOf(initial?.unit ?: "1 pc") }
    var stockText by remember { mutableStateOf((initial?.stock ?: 10).toString()) }
    var imageUrl by remember { mutableStateOf(initial?.imageUrl.orEmpty()) }
    var selectedCategoryId by remember {
        mutableStateOf(initial?.categoryId ?: categories.firstOrNull()?.id ?: "general")
    }
    var active by remember { mutableStateOf(initial?.active ?: true) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add New Item" else "Edit Item") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RemoteImageThumbnail(
                        imageUrl = imageUrl,
                        contentDescription = title,
                        modifier = Modifier.size(64.dp),
                        cornerRadius = 14.dp,
                        fallbackIcon = Icons.Rounded.ShoppingBag
                    )
                    OutlinedTextField(
                        value = imageUrl,
                        onValueChange = { imageUrl = it },
                        label = { Text("Image URL") },
                        placeholder = { Text("https://.../item.jpg") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorText = null },
                    label = { Text("Item Title *") },
                    placeholder = { Text("Whole Wheat Atta") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it; errorText = null },
                        label = { Text("Price (${BackendConfig.CURRENCY_SYMBOL}) *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("Unit") },
                        placeholder = { Text("1 kg") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = stockText,
                    onValueChange = { stockText = it },
                    label = { Text("Stock Qty") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                if (categories.isNotEmpty()) {
                    Text(
                        text = "Category",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategoryId == cat.id,
                                onClick = { selectedCategoryId = cat.id },
                                label = { Text(cat.name) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Visible to Users", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = active, onCheckedChange = { active = it })
                }

                androidx.compose.animation.AnimatedVisibility(visible = errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    val parsedPrice = priceText.trim().toDoubleOrNull()
                    if (cleanTitle.isEmpty()) {
                        errorText = "Enter an item title."
                    } else if (parsedPrice == null || parsedPrice < 0.0) {
                        errorText = "Enter a valid non-negative price."
                    } else {
                        val parsedStock = stockText.trim().toIntOrNull()?.coerceAtLeast(0) ?: 0
                        onSave(
                            ShopProduct(
                                id = initial?.id.orEmpty(),
                                title = cleanTitle,
                                description = description.trim(),
                                price = parsedPrice,
                                unit = unit.trim().ifBlank { "1 pc" },
                                categoryId = selectedCategoryId,
                                imageUrl = imageUrl.trim(),
                                stock = parsedStock,
                                active = active
                            )
                        )
                    }
                }
            ) {
                Text(if (initial == null) "Add Item" else "Save Changes")
            }
        }
    )
}

@Composable
fun CategoryEditorDialog(
    initial: ShopCategory?,
    onDismiss: () -> Unit,
    onSave: (ShopCategory) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var iconTag by remember { mutableStateOf(initial?.iconTag ?: "Store") }
    var sortText by remember { mutableStateOf((initial?.sortOrder ?: 1).toString()) }
    var active by remember { mutableStateOf(initial?.active ?: true) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Category" else "Edit Category") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorText = null },
                    label = { Text("Category Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = iconTag,
                        onValueChange = { iconTag = it },
                        label = { Text("Tag") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = sortText,
                        onValueChange = { sortText = it },
                        label = { Text("Order") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.width(96.dp)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Active", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
                androidx.compose.animation.AnimatedVisibility(visible = errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isEmpty()) {
                        errorText = "Enter a category name."
                    } else {
                        onSave(
                            ShopCategory(
                                id = initial?.id.orEmpty(),
                                name = name.trim(),
                                iconTag = iconTag.trim().ifBlank { "Store" },
                                active = active,
                                sortOrder = sortText.trim().toIntOrNull() ?: 1
                            )
                        )
                    }
                }
            ) {
                Text("Save")
            }
        }
    )
}

@Composable
fun BannerEditorDialog(
    initial: HomeBanner?,
    onDismiss: () -> Unit,
    onSave: (HomeBanner) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var subtitle by remember { mutableStateOf(initial?.subtitle.orEmpty()) }
    var imageUrl by remember { mutableStateOf(initial?.imageUrl.orEmpty()) }
    var badgeText by remember { mutableStateOf(initial?.badgeText ?: "FEATURED") }
    var ctaText by remember { mutableStateOf(initial?.ctaText ?: "Explore") }
    var priorityText by remember { mutableStateOf((initial?.priority ?: 1).toString()) }
    var active by remember { mutableStateOf(initial?.active ?: true) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Home Banner" else "Edit Banner") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RemoteImageThumbnail(
                        imageUrl = imageUrl,
                        contentDescription = title,
                        modifier = Modifier.size(64.dp),
                        cornerRadius = 14.dp,
                        fallbackIcon = Icons.Rounded.Campaign
                    )
                    OutlinedTextField(
                        value = imageUrl,
                        onValueChange = { imageUrl = it },
                        label = { Text("Banner Image URL") },
                        placeholder = { Text("https://.../banner.jpg") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorText = null },
                    label = { Text("Banner Title *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text("Subtitle / Notice Message") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = badgeText,
                        onValueChange = { badgeText = it },
                        label = { Text("Badge") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = ctaText,
                        onValueChange = { ctaText = it },
                        label = { Text("Button Label") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = priorityText,
                    onValueChange = { priorityText = it },
                    label = { Text("Display Priority (1 = first)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Live on Home Screen", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
                androidx.compose.animation.AnimatedVisibility(visible = errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.trim().isEmpty()) {
                        errorText = "Enter a banner title."
                    } else {
                        onSave(
                            HomeBanner(
                                id = initial?.id.orEmpty(),
                                title = title.trim(),
                                subtitle = subtitle.trim(),
                                imageUrl = imageUrl.trim(),
                                badgeText = badgeText.trim().ifBlank { "FEATURED" },
                                ctaText = ctaText.trim().ifBlank { "Explore" },
                                active = active,
                                priority = priorityText.trim().toIntOrNull() ?: 1
                            )
                        )
                    }
                }
            ) {
                Text(if (initial == null) "Publish Banner" else "Save")
            }
        }
    )
}

@Composable
fun OrderEditorDialog(
    initial: ShopOrder?,
    onDismiss: () -> Unit,
    onSave: (ShopOrder) -> Unit
) {
    var customerName by remember { mutableStateOf(initial?.customerName.orEmpty()) }
    var customerPhone by remember { mutableStateOf(initial?.customerPhone.orEmpty()) }
    var itemsSummary by remember { mutableStateOf(initial?.itemsSummary.orEmpty()) }
    var itemCountText by remember { mutableStateOf((initial?.itemCount ?: 1).toString()) }
    var totalText by remember {
        mutableStateOf(if (initial != null && initial.totalAmount > 0.0) initial.totalAmount.toString() else "")
    }
    var status by remember { mutableStateOf(initial?.status ?: OrderStatus.PENDING) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New Order" else "Edit Order") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it; errorText = null },
                    label = { Text("Customer Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = { customerPhone = it },
                    label = { Text("Phone Number") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = itemsSummary,
                    onValueChange = { itemsSummary = it },
                    label = { Text("Items Summary") },
                    placeholder = { Text("Atta 5 kg, Milk 1 L") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = totalText,
                        onValueChange = { totalText = it; errorText = null },
                        label = { Text("Total (${BackendConfig.CURRENCY_SYMBOL}) *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = itemCountText,
                        onValueChange = { itemCountText = it },
                        label = { Text("Qty") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.width(88.dp)
                    )
                }
                Text(
                    text = "Order Status",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OrderStatus.entries.forEach { option ->
                        FilterChip(
                            selected = status == option,
                            onClick = { status = option },
                            label = { Text(option.label) }
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                androidx.compose.animation.AnimatedVisibility(visible = errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = totalText.trim().toDoubleOrNull()
                    if (customerName.trim().isEmpty()) {
                        errorText = "Enter a customer name."
                    } else if (amount == null || amount < 0.0) {
                        errorText = "Enter a valid order total."
                    } else {
                        onSave(
                            ShopOrder(
                                id = initial?.id.orEmpty(),
                                customerName = customerName.trim(),
                                customerPhone = customerPhone.trim(),
                                itemsSummary = itemsSummary.trim(),
                                itemCount = itemCountText.trim().toIntOrNull()?.coerceAtLeast(1) ?: 1,
                                totalAmount = amount,
                                status = status,
                                createdAtMillis = initial?.createdAtMillis ?: System.currentTimeMillis()
                            )
                        )
                    }
                }
            ) {
                Text(if (initial == null) "Create Order" else "Save")
            }
        }
    )
}
