package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Agriculture
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DirectOrder
import com.example.data.ListingDraft
import com.example.data.ListingStatus
import com.example.data.OrderStatus
import com.example.data.ProduceCategory
import com.example.data.ProductListing
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.formatCurrency
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateView
import com.example.ui.components.FarmImage
import com.example.ui.components.LoadingStateView
import com.example.ui.components.MetricChipCard
import com.example.ui.components.StatusPill
import com.example.ui.components.ZeroMediatorBar

@Composable
fun SellScreen(
    currentUserId: String,
    profile: UserProfile?,
    myListingsState: UiState<List<ProductListing>>,
    ordersState: UiState<List<DirectOrder>>,
    isBusy: Boolean,
    editorDraft: ListingDraft?,
    onOpenEditor: (ListingDraft) -> Unit,
    onCloseEditor: () -> Unit,
    onSaveListing: (ListingDraft, String, String) -> Unit,
    onUpdateStatus: (String, ListingStatus) -> Unit,
    onDeleteListing: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingDelete by remember { mutableStateOf<ProductListing?>(null) }

    val listings = (myListingsState as? UiState.Success)?.data ?: emptyList()
    val liveCount = listings.count { it.parsedStatus == ListingStatus.ACTIVE }
    val pendingIncoming = ((ordersState as? UiState.Success)?.data ?: emptyList())
        .count { it.farmerId == currentUserId && it.parsedStatus == OrderStatus.PENDING }
    val totalStock = listings.sumOf { it.availableQty }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Farmer Harvest Studio",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Publish directly to buyers and keep 100% of your price",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricChipCard(
                    label = "Live Lots",
                    value = "$liveCount",
                    icon = Icons.Rounded.Agriculture,
                    modifier = Modifier.weight(1f)
                )
                MetricChipCard(
                    label = "Total Units",
                    value = "$totalStock",
                    icon = Icons.Rounded.Inventory2,
                    modifier = Modifier.weight(1f)
                )
                MetricChipCard(
                    label = "New Orders",
                    value = "$pendingIncoming",
                    icon = Icons.Rounded.ReceiptLong,
                    containerColor = if (pendingIncoming > 0) MaterialTheme.colorScheme.tertiaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Button(
                onClick = { onOpenEditor(ListingDraft()) },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("publish_harvest_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Publish New Harvest", style = MaterialTheme.typography.titleMedium)
            }
        }

        when (myListingsState) {
            is UiState.Loading -> item { LoadingStateView("Loading your harvest listings...") }
            is UiState.Error -> item { ErrorStateView(myListingsState.message) }
            is UiState.Success -> {
                if (myListingsState.data.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Agriculture,
                            title = "Sell your first harvest direct",
                            subtitle = "Skip wholesalers and commission agents. Set your own farm-gate price and let buyers order straight from your farm.",
                            actionLabel = "Create First Listing",
                            onAction = { onOpenEditor(ListingDraft()) }
                        )
                    }
                } else {
                    item {
                        Text(
                            text = "Your Direct Listings (${myListingsState.data.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    items(myListingsState.data, key = { it.id }) { listing ->
                        FarmerListingCard(
                            listing = listing,
                            onEdit = {
                                onOpenEditor(
                                    ListingDraft(
                                        existingId = listing.id,
                                        title = listing.title,
                                        category = listing.parsedCategory,
                                        description = listing.description,
                                        pricePerUnit = if (listing.pricePerUnit % 1.0 == 0.0) {
                                            listing.pricePerUnit.toLong().toString()
                                        } else listing.pricePerUnit.toString(),
                                        marketRetailPrice = if (listing.marketRetailPrice <= 0.0) "" else {
                                            if (listing.marketRetailPrice % 1.0 == 0.0) {
                                                listing.marketRetailPrice.toLong().toString()
                                            } else listing.marketRetailPrice.toString()
                                        },
                                        unit = listing.unit,
                                        availableQty = listing.availableQty.toString(),
                                        minOrderQty = listing.minOrderQty.toString(),
                                        harvestDate = listing.harvestDate,
                                        organic = listing.organic,
                                        status = listing.parsedStatus
                                    )
                                )
                            },
                            onToggleLive = {
                                val next = if (listing.parsedStatus == ListingStatus.ACTIVE) {
                                    ListingStatus.PAUSED
                                } else ListingStatus.ACTIVE
                                onUpdateStatus(listing.id, next)
                            },
                            onDelete = { pendingDelete = listing }
                        )
                    }
                }
            }
        }
    }

    if (editorDraft != null) {
        ListingEditorSheet(
            initialDraft = editorDraft,
            defaultFarmName = profile?.farmOrBusinessName.orEmpty(),
            defaultLocation = profile?.location.orEmpty(),
            isBusy = isBusy,
            onDismiss = onCloseEditor,
            onSubmit = { draft, farmName, location ->
                onSaveListing(draft, farmName, location)
            }
        )
    }

    val deleteTarget = pendingDelete
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete listing?") },
            text = { Text("Remove \"${deleteTarget.title}\" from the direct marketplace? Existing orders remain safe.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteListing(deleteTarget.id)
                        pendingDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_listing")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun FarmerListingCard(
    listing: ProductListing,
    onEdit: () -> Unit,
    onToggleLive: () -> Unit,
    onDelete: () -> Unit
) {
    val statusColors = when (listing.parsedStatus) {
        ListingStatus.ACTIVE -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        ListingStatus.PAUSED -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        ListingStatus.SOLD_OUT -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FarmImage(
                    resId = listing.parsedCategory.imageRes,
                    contentDescription = listing.title,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusPill(
                            label = listing.parsedStatus.label,
                            containerColor = statusColors.first,
                            contentColor = statusColors.second
                        )
                        if (listing.savingsPercent > 0) {
                            Text(
                                text = "-${listing.savingsPercent}% vs retail",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = listing.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${formatCurrency(listing.pricePerUnit)}/${listing.unit} • ${listing.availableQty} ${listing.unit} in stock",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onToggleLive,
                    modifier = Modifier.testTag("toggle_listing_${listing.id}")
                ) {
                    Icon(
                        imageVector = if (listing.parsedStatus == ListingStatus.ACTIVE) {
                            Icons.Rounded.PauseCircleOutline
                        } else Icons.Rounded.PlayCircleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (listing.parsedStatus == ListingStatus.ACTIVE) "Pause" else "Go Live")
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_listing_${listing.id}")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit listing")
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_listing_${listing.id}")
                ) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete listing",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ListingEditorSheet(
    initialDraft: ListingDraft,
    defaultFarmName: String,
    defaultLocation: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (ListingDraft, String, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember(initialDraft) { mutableStateOf(initialDraft) }
    var farmName by remember(defaultFarmName) { mutableStateOf(defaultFarmName) }
    var location by remember(defaultLocation) { mutableStateOf(defaultLocation) }
    var localError by remember { mutableStateOf<String?>(null) }

    val commonUnits = remember { listOf("kg", "crate", "dozen", "liter", "bunch", "quintal") }
    val previewFarmPrice = draft.pricePerUnit.toDoubleOrNull() ?: 0.0
    val previewRetailPrice = draft.marketRetailPrice.toDoubleOrNull() ?: 0.0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initialDraft.existingId == null) "Publish Harvest" else "Edit Harvest",
                style = MaterialTheme.typography.headlineLarge
            )
            Text(
                text = "Buyers see your direct farm-gate price with zero commission deducted.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = draft.title,
                onValueChange = { if (it.length <= 80) draft = draft.copy(title = it) },
                label = { Text("Produce Name *") },
                placeholder = { Text("e.g. Organic Heirloom Tomatoes") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_title_input")
            )

            Text("Category", style = MaterialTheme.typography.labelMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ProduceCategory.entries) { cat ->
                    FilterChip(
                        selected = draft.category == cat,
                        onClick = { draft = draft.copy(category = cat) },
                        label = { Text(cat.label) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = draft.pricePerUnit,
                    onValueChange = { draft = draft.copy(pricePerUnit = it) },
                    label = { Text("Your Price ($) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_price_input")
                )
                OutlinedTextField(
                    value = draft.marketRetailPrice,
                    onValueChange = { draft = draft.copy(marketRetailPrice = it) },
                    label = { Text("Retail Price ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_retail_input")
                )
            }

            if (previewFarmPrice > 0.0) {
                ZeroMediatorBar(
                    farmGatePrice = previewFarmPrice,
                    retailPrice = previewRetailPrice,
                    unit = draft.unit.ifBlank { "unit" }
                )
            }

            Text("Unit", style = MaterialTheme.typography.labelMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(commonUnits) { u ->
                    FilterChip(
                        selected = draft.unit.equals(u, ignoreCase = true),
                        onClick = { draft = draft.copy(unit = u) },
                        label = { Text(u) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = draft.availableQty,
                    onValueChange = { draft = draft.copy(availableQty = it.filter { ch -> ch.isDigit() }) },
                    label = { Text("Available Qty *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_qty_input")
                )
                OutlinedTextField(
                    value = draft.minOrderQty,
                    onValueChange = { draft = draft.copy(minOrderQty = it.filter { ch -> ch.isDigit() }) },
                    label = { Text("Min Order") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_min_qty_input")
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = farmName,
                    onValueChange = { if (it.length <= 80) farmName = it },
                    label = { Text("Farm Name") },
                    placeholder = { Text("Green Valley Farm") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { if (it.length <= 80) location = it },
                    label = { Text("Location") },
                    placeholder = { Text("Fresno, CA") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = draft.harvestDate,
                onValueChange = { if (it.length <= 30) draft = draft.copy(harvestDate = it) },
                label = { Text("Harvest Date / Freshness") },
                placeholder = { Text("Picked Today") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = draft.description,
                onValueChange = { if (it.length <= 500) draft = draft.copy(description = it) },
                label = { Text("About this harvest") },
                placeholder = { Text("Variety, soil care, bulk crate availability...") },
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Organic / Chemical-Free", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Highlight natural farming practices to buyers",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = draft.organic,
                        onCheckedChange = { draft = draft.copy(organic = it) }
                    )
                }
            }

            if (localError != null) {
                Text(
                    text = localError ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        when {
                            draft.title.trim().length < 2 ->
                                localError = "Enter a product name (at least 2 characters)."
                            (draft.pricePerUnit.toDoubleOrNull() ?: 0.0) <= 0.0 ->
                                localError = "Enter a valid price above $0."
                            (draft.availableQty.toLongOrNull() ?: -1L) < 0L ->
                                localError = "Enter available quantity."
                            else -> {
                                localError = null
                                onSubmit(draft, farmName, location)
                            }
                        }
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(52.dp)
                        .testTag("editor_submit_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(if (initialDraft.existingId == null) "Publish Direct" else "Save Changes")
                    }
                }
            }
        }
    }
}
