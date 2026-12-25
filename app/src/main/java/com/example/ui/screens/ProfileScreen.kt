package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Agriculture
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DirectOrder
import com.example.data.OrderStatus
import com.example.data.SavedListing
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.formatCurrency
import com.example.ui.components.FarmImage
import com.example.ui.components.InitialAvatar
import com.example.ui.components.MetricChipCard
import com.example.ui.components.StatusPill
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
fun ProfileScreen(
    currentUserId: String,
    fallbackName: String,
    profileState: UiState<UserProfile?>,
    savedListingsState: UiState<List<SavedListing>>,
    ordersState: UiState<List<DirectOrder>>,
    isBusy: Boolean,
    onSaveProfile: (String, UserRole, String, String, String) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val existing = (profileState as? UiState.Success)?.data
    var displayName by remember(existing?.displayName, fallbackName) {
        mutableStateOf(existing?.displayName?.ifBlank { fallbackName } ?: fallbackName)
    }
    var selectedRole by remember(existing?.role) {
        mutableStateOf(existing?.parsedRole ?: UserRole.BUYER)
    }
    var farmOrBusiness by remember(existing?.farmOrBusinessName) {
        mutableStateOf(existing?.farmOrBusinessName.orEmpty())
    }
    var location by remember(existing?.location) {
        mutableStateOf(existing?.location.orEmpty())
    }
    var bio by remember(existing?.bio) {
        mutableStateOf(existing?.bio.orEmpty())
    }

    LaunchedEffect(existing) {
        if (existing != null) {
            displayName = existing.displayName
            selectedRole = existing.parsedRole
            farmOrBusiness = existing.farmOrBusinessName
            location = existing.location
            bio = existing.bio
        }
    }

    val orders = (ordersState as? UiState.Success)?.data ?: emptyList()
    val completedCount = orders.count { it.parsedStatus == OrderStatus.COMPLETED }
    val savedCount = ((savedListingsState as? UiState.Success)?.data ?: emptyList()).size
    val totalSavings = orders
        .filter { it.buyerId == currentUserId && it.parsedStatus != OrderStatus.CANCELLED }
        .sumOf { it.estimatedSavings }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    InitialAvatar(
                        name = displayName.ifBlank { "F" },
                        modifier = Modifier.size(62.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName.ifBlank { "Sudhakar FarmDirect Member" },
                            style = MaterialTheme.typography.headlineMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val authEmail = Firebase.auth.currentUser?.email
                        if (!authEmail.isNullOrBlank()) {
                            Text(
                                text = authEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        StatusPill(
                            label = if (existing?.verifiedFarmer == true) "Verified Farm" else selectedRole.label,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            icon = if (existing?.verifiedFarmer == true) Icons.Rounded.Verified
                            else if (selectedRole == UserRole.FARMER) Icons.Rounded.Agriculture
                            else Icons.Rounded.Storefront
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricChipCard(
                    label = "Completed",
                    value = "$completedCount",
                    icon = Icons.Rounded.CheckCircle,
                    modifier = Modifier.weight(1f)
                )
                MetricChipCard(
                    label = "Saved Markup",
                    value = formatCurrency(totalSavings),
                    icon = Icons.Rounded.Verified,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Role selector
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("How do you use Sudhakar FarmDirect?", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    UserRole.entries.forEach { role ->
                        val selected = selectedRole == role
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedRole = role }
                                .testTag("role_option_${role.name.lowercase()}"),
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Icon(
                                    imageVector = if (role == UserRole.FARMER) Icons.Rounded.Agriculture
                                    else Icons.Rounded.Storefront,
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = role.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = role.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Editable profile details (No PII like email/phone/address stored)
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Farm / Buyer Details", style = MaterialTheme.typography.titleMedium)

                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { if (it.length <= 60) displayName = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_name_input")
                    )

                    OutlinedTextField(
                        value = farmOrBusiness,
                        onValueChange = { if (it.length <= 80) farmOrBusiness = it },
                        label = {
                            Text(if (selectedRole == UserRole.FARMER) "Farm Name" else "Shop / Kitchen Name")
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_business_input")
                    )

                    OutlinedTextField(
                        value = location,
                        onValueChange = { if (it.length <= 80) location = it },
                        label = { Text("Town / Region") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_location_input")
                    )

                    OutlinedTextField(
                        value = bio,
                        onValueChange = { if (it.length <= 300) bio = it },
                        label = { Text("Short Story / Sourcing Focus") },
                        maxLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_bio_input")
                    )

                    Button(
                        onClick = {
                            onSaveProfile(displayName, selectedRole, farmOrBusiness, location, bio)
                        },
                        enabled = !isBusy && displayName.trim().isNotEmpty(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("save_profile_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Save Profile")
                        }
                    }
                }
            }
        }

        // Saved bookmarks
        if (savedCount > 0) {
            val savedItems = (savedListingsState as? UiState.Success)?.data ?: emptyList()
            item {
                Text(
                    text = "Saved Direct Harvests ($savedCount)",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(savedItems, key = { it.id }) { item ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.width(170.dp)
                        ) {
                            Column {
                                FarmImage(
                                    resId = item.parsedCategory.imageRes,
                                    contentDescription = item.title,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(92.dp)
                                        .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                                )
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${formatCurrency(item.pricePerUnit)}/${item.unit}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = item.farmName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Sign Out")
            }
        }
    }
}
