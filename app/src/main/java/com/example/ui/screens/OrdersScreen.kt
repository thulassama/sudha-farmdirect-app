package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DirectOrder
import com.example.data.OrderStatus
import com.example.data.UiState
import com.example.data.formatCurrency
import com.example.data.formatTimestamp
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateView
import com.example.ui.components.FarmImage
import com.example.ui.components.LoadingStateView
import com.example.ui.components.StatusPill

@Composable
fun OrdersScreen(
    currentUserId: String,
    ordersState: UiState<List<DirectOrder>>,
    onUpdateOrderStatus: (String, OrderStatus) -> Unit,
    onBrowseMarket: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Buying, 1 = Selling

    val allOrders = (ordersState as? UiState.Success)?.data ?: emptyList()
    val buyingOrders = allOrders.filter { it.buyerId == currentUserId }
    val sellingOrders = allOrders.filter { it.farmerId == currentUserId }
    val totalSavings = buyingOrders
        .filter { it.parsedStatus != OrderStatus.CANCELLED }
        .sumOf { it.estimatedSavings }
    val directRevenue = sellingOrders
        .filter { it.parsedStatus == OrderStatus.COMPLETED }
        .sumOf { it.totalAmount }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Direct Orders",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Track farm-to-owner orders with zero middlemen",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Impact banner
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Savings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (selectedTab == 0) {
                                "Mediator markup saved: ${formatCurrency(totalSavings)}"
                            } else {
                                "100% direct earnings completed: ${formatCurrency(directRevenue)}"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Every order connects buyer and grower directly.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val options = listOf("My Purchases (${buyingOrders.size})", "Incoming Sales (${sellingOrders.size})")
                options.forEachIndexed { index, label ->
                    SegmentedButton(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                        modifier = Modifier.testTag("orders_tab_$index")
                    ) {
                        Text(label, maxLines = 1)
                    }
                }
            }
        }

        when (ordersState) {
            is UiState.Loading -> item { LoadingStateView("Loading direct orders...") }
            is UiState.Error -> item { ErrorStateView(ordersState.message) }
            is UiState.Success -> {
                val visibleOrders = if (selectedTab == 0) buyingOrders else sellingOrders
                if (visibleOrders.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.ReceiptLong,
                            title = if (selectedTab == 0) "No direct orders yet" else "No incoming farm orders yet",
                            subtitle = if (selectedTab == 0) {
                                "Order fresh harvests straight from local farmers and track every step here."
                            } else {
                                "When buyers order from your live listings, their requests appear here for instant confirmation."
                            },
                            actionLabel = if (selectedTab == 0) "Browse Harvests" else null,
                            onAction = if (selectedTab == 0) onBrowseMarket else null
                        )
                    }
                } else {
                    items(visibleOrders, key = { it.id }) { order ->
                        OrderCard(
                            order = order,
                            isFarmerView = selectedTab == 1,
                            onUpdateStatus = { newStatus -> onUpdateOrderStatus(order.id, newStatus) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderCard(
    order: DirectOrder,
    isFarmerView: Boolean,
    onUpdateStatus: (OrderStatus) -> Unit
) {
    val (badgeBg, badgeFg) = when (order.parsedStatus) {
        OrderStatus.PENDING -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        OrderStatus.CONFIRMED -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        OrderStatus.READY -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        OrderStatus.COMPLETED -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.onPrimary
        OrderStatus.CANCELLED -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FarmImage(
                    resId = order.parsedCategory.imageRes,
                    contentDescription = order.listingTitle,
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            label = order.parsedStatus.label,
                            containerColor = badgeBg,
                            contentColor = badgeFg
                        )
                        Text(
                            text = formatCurrency(order.totalAmount),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = order.listingTitle,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (isFarmerView) {
                            "Buyer: ${order.buyerName} • ${order.quantity} ${order.unit}"
                        } else {
                            "${order.farmName} • ${order.quantity} ${order.unit}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (order.parsedStatus != OrderStatus.CANCELLED) {
                OrderStepper(currentStatus = order.parsedStatus)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalShipping,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "${order.parsedFulfillment.label} • ${formatTimestamp(order.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (order.deliveryNote.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Note: ${order.deliveryNote}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Action buttons strictly mirroring Firestore state transition rules
            val actionsRow: @Composable () -> Unit = when {
                isFarmerView && order.parsedStatus == OrderStatus.PENDING -> ({
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onUpdateStatus(OrderStatus.CANCELLED) },
                            modifier = Modifier.weight(1f)
                        ) { Text("Decline") }
                        Button(
                            onClick = { onUpdateStatus(OrderStatus.CONFIRMED) },
                            modifier = Modifier.weight(1.3f)
                        ) { Text("Confirm Order") }
                    }
                })
                isFarmerView && order.parsedStatus == OrderStatus.CONFIRMED -> ({
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onUpdateStatus(OrderStatus.CANCELLED) },
                            modifier = Modifier.weight(1f)
                        ) { Text("Cancel") }
                        Button(
                            onClick = { onUpdateStatus(OrderStatus.READY) },
                            modifier = Modifier.weight(1.3f)
                        ) { Text("Mark Ready") }
                    }
                })
                order.parsedStatus == OrderStatus.READY -> ({
                    Button(
                        onClick = { onUpdateStatus(OrderStatus.COMPLETED) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Mark Completed")
                    }
                })
                !isFarmerView && order.parsedStatus == OrderStatus.PENDING -> ({
                    OutlinedButton(
                        onClick = { onUpdateStatus(OrderStatus.CANCELLED) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Cancel Request") }
                })
                else -> ({})
            }
            actionsRow()
        }
    }
}

@Composable
private fun OrderStepper(currentStatus: OrderStatus) {
    val steps = listOf(OrderStatus.PENDING, OrderStatus.CONFIRMED, OrderStatus.READY, OrderStatus.COMPLETED)
    val currentIndex = steps.indexOf(currentStatus).coerceAtLeast(0)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        steps.forEachIndexed { idx, step ->
            val reached = idx <= currentIndex
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(
                            if (reached) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline
                        )
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = step.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (reached) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (idx < steps.lastIndex) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = 16.dp, start = 4.dp, end = 4.dp)
                        .height(2.dp)
                        .background(
                            if (idx < currentIndex) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline
                        )
                )
            }
        }
    }
}
