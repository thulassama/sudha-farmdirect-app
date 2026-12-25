package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Agriculture
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ProduceCategory
import com.example.data.ProductListing
import com.example.data.SavedListing
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.formatCurrency
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateView
import com.example.ui.components.FarmImage
import com.example.ui.components.LoadingStateView
import com.example.ui.components.OrganicBadge
import com.example.ui.components.SavingsBadge

@Composable
fun MarketScreen(
    profile: UserProfile?,
    listingsState: UiState<List<ProductListing>>,
    savedListingsState: UiState<List<SavedListing>>,
    onListingClick: (ProductListing) -> Unit,
    onToggleSave: (ProductListing, Boolean) -> Unit,
    onNavigateToSell: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ProduceCategory?>(null) }
    var organicOnly by remember { mutableStateOf(false) }

    val savedIds by remember(savedListingsState) {
        derivedStateOf {
            ((savedListingsState as? UiState.Success)?.data ?: emptyList())
                .map { it.listingId }
                .toSet()
        }
    }

    val greetingName = profile?.displayName?.split(" ")?.firstOrNull().orEmpty().ifEmpty { "Neighbor" }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Good harvest, $greetingName",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Direct from local farms — zero mediators",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Handshake,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "0% Fee",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Editorial hero banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(152.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .clickable(onClick = onNavigateToSell)
                        .testTag("market_hero_banner")
                ) {
                    FarmImage(
                        resId = R.drawable.img_hero_farm_1798159031277,
                        contentDescription = "Direct farm market hero banner",
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xDD112A19),
                                        Color(0x99112A19),
                                        Color(0x22112A19)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(18.dp)
                    ) {
                        Text(
                            text = "FARMER TO OWNER",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFF3B462),
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Keep 100% of every harvest sale.",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color(0xFFFAF6EE)
                        )
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            color = Color(0xFFF3B462),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "List Your Harvest",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF2E1A00),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search tomatoes, mangoes, farms, towns...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search produce"
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("market_search_input")
                )
            }
        }

        // Category filter chips
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedCategory == null && !organicOnly,
                        onClick = {
                            selectedCategory = null
                            organicOnly = false
                        },
                        label = { Text("All Fresh") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("filter_all")
                    )
                }
                item {
                    FilterChip(
                        selected = organicOnly,
                        onClick = { organicOnly = !organicOnly },
                        label = { Text("Organic") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("filter_organic")
                    )
                }
                items(ProduceCategory.entries) { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = {
                            selectedCategory = if (selectedCategory == category) null else category
                        },
                        label = { Text(category.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("filter_${category.name.lowercase()}")
                    )
                }
            }
        }

        when (listingsState) {
            is UiState.Loading -> {
                item { LoadingStateView("Loading fresh farm harvests...") }
            }

            is UiState.Error -> {
                item { ErrorStateView(listingsState.message) }
            }

            is UiState.Success -> {
                val filtered = listingsState.data.filter { item ->
                    val matchesCategory = selectedCategory == null || item.parsedCategory == selectedCategory
                    val matchesOrganic = !organicOnly || item.organic
                    val q = searchQuery.trim()
                    val matchesQuery = q.isEmpty() ||
                        item.title.contains(q, ignoreCase = true) ||
                        item.farmName.contains(q, ignoreCase = true) ||
                        item.farmerName.contains(q, ignoreCase = true) ||
                        item.location.contains(q, ignoreCase = true)
                    matchesCategory && matchesOrganic && matchesQuery
                }

                if (filtered.isEmpty()) {
                    item {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            EmptyStateCard(
                                icon = Icons.Rounded.Storefront,
                                title = if (listingsState.data.isEmpty()) {
                                    "Fresh harvest listings appear here"
                                } else {
                                    "No matching harvests found"
                                },
                                subtitle = if (listingsState.data.isEmpty()) {
                                    "Are you a farmer? Publish your first crop directly so local owners can order with 0% mediator fees."
                                } else {
                                    "Try clearing your search or choosing another category."
                                },
                                actionLabel = if (listingsState.data.isEmpty()) "Post a Harvest" else "Reset Filters",
                                onAction = {
                                    if (listingsState.data.isEmpty()) {
                                        onNavigateToSell()
                                    } else {
                                        searchQuery = ""
                                        selectedCategory = null
                                        organicOnly = false
                                    }
                                }
                            )
                        }
                    }
                } else {
                    item {
                        Text(
                            text = "${filtered.size} direct ${if (filtered.size == 1) "harvest" else "harvests"} available",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    items(filtered, key = { it.id }) { listing ->
                        val isSaved = listing.id in savedIds
                        ListingCard(
                            listing = listing,
                            saved = isSaved,
                            onClick = { onListingClick(listing) },
                            onToggleSave = { onToggleSave(listing, isSaved) },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ListingCard(
    listing: ProductListing,
    saved: Boolean,
    onClick: () -> Unit,
    onToggleSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("listing_card_${listing.id}"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 1.dp
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
            ) {
                FarmImage(
                    resId = listing.parsedCategory.imageRes,
                    contentDescription = "${listing.title} from ${listing.farmName}",
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0x44000000),
                                    Color.Transparent,
                                    Color(0x55000000)
                                )
                            )
                        )
                )

                // Top badges
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (listing.organic) {
                        OrganicBadge()
                    }
                    if (listing.savingsPercent > 0) {
                        SavingsBadge(listing.savingsPercent)
                    }
                }

                // Bookmark icon button (minimum 48.dp touch target)
                Surface(
                    color = Color(0xCCFFFFFF),
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                ) {
                    IconButton(
                        onClick = onToggleSave,
                        modifier = Modifier.testTag("save_listing_${listing.id}")
                    ) {
                        Icon(
                            imageVector = if (saved) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (saved) "Remove bookmark" else "Save listing",
                            tint = if (saved) MaterialTheme.colorScheme.secondary else Color(0xFF1E1B16),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Bottom-left category & harvest tag
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = Color(0xCC12291A),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = Color(0xFFF3B462),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Harvest: ${listing.harvestDate}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFAF6EE)
                            )
                        }
                    }
                }
            }

            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = listing.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Agriculture,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = listing.farmName,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = formatCurrency(listing.pricePerUnit),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "per ${listing.unit}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (listing.marketRetailPrice > listing.pricePerUnit) {
                            Text(
                                text = formatCurrency(listing.marketRetailPrice),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textDecoration = TextDecoration.LineThrough
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = listing.location,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${listing.availableQty} ${listing.unit} left • min ${listing.minOrderQty}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
