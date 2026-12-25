package com.example.data

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

enum class UserRole(val label: String, val subtitle: String) {
    FARMER("Farmer / Grower", "Sell harvests directly with 0% commission"),
    BUYER("Owner / Direct Buyer", "Source fresh produce straight from farms");

    companion object {
        fun safeValueOf(raw: String): UserRole =
            entries.firstOrNull { it.name == raw } ?: BUYER
    }
}

enum class ProduceCategory(
    val label: String,
    @DrawableRes val imageRes: Int
) {
    VEGETABLES("Vegetables", R.drawable.img_produce_veg_1798159031534),
    FRUITS("Fruits", R.drawable.img_produce_fruit_1798159033097),
    GRAINS("Grains & Pulses", R.drawable.img_produce_grain_1798159033044),
    DAIRY("Dairy & Eggs", R.drawable.img_hero_farm_1798159031277),
    SPICES("Spices & Herbs", R.drawable.img_produce_veg_1798159031534),
    HONEY("Honey & Pantry", R.drawable.img_produce_grain_1798159033044);

    companion object {
        fun safeValueOf(raw: String): ProduceCategory =
            entries.firstOrNull { it.name == raw } ?: VEGETABLES
    }
}

enum class ListingStatus(val label: String) {
    ACTIVE("Live"),
    PAUSED("Paused"),
    SOLD_OUT("Sold Out");

    companion object {
        fun safeValueOf(raw: String): ListingStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class OrderStatus(val label: String) {
    PENDING("Pending"),
    CONFIRMED("Confirmed"),
    READY("Ready"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    companion object {
        fun safeValueOf(raw: String): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class FulfillmentType(val label: String, val detail: String) {
    FARM_PICKUP("Farm Pickup", "Collect fresh at the farm gate"),
    DIRECT_DELIVERY("Direct Delivery", "Farmer brings it straight to you");

    companion object {
        fun safeValueOf(raw: String): FulfillmentType =
            entries.firstOrNull { it.name == raw } ?: FARM_PICKUP
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val role: String = UserRole.BUYER.name,
    val farmOrBusinessName: String = "",
    val location: String = "",
    val bio: String = "",
    val verifiedFarmer: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: UserRole get() = UserRole.safeValueOf(role)
}

@Keep
@IgnoreExtraProperties
data class SavedListing(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val title: String = "",
    val farmName: String = "",
    val pricePerUnit: Double = 0.0,
    val unit: String = "kg",
    val category: String = ProduceCategory.VEGETABLES.name,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val parsedCategory: ProduceCategory get() = ProduceCategory.safeValueOf(category)
}

@Keep
@IgnoreExtraProperties
data class ProductListing(
    @DocumentId val id: String = "",
    val farmerId: String = "",
    val farmerName: String = "",
    val farmName: String = "",
    val location: String = "",
    val title: String = "",
    val category: String = ProduceCategory.VEGETABLES.name,
    val description: String = "",
    val pricePerUnit: Double = 0.0,
    val marketRetailPrice: Double = 0.0,
    val unit: String = "kg",
    val availableQty: Long = 0L,
    val minOrderQty: Long = 1L,
    val harvestDate: String = "",
    val organic: Boolean = false,
    val status: String = ListingStatus.ACTIVE.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedCategory: ProduceCategory get() = ProduceCategory.safeValueOf(category)
    val parsedStatus: ListingStatus get() = ListingStatus.safeValueOf(status)

    val savingsPerUnit: Double
        get() = max(0.0, marketRetailPrice - pricePerUnit)

    val savingsPercent: Int
        get() = if (marketRetailPrice > pricePerUnit && marketRetailPrice > 0.0) {
            (((marketRetailPrice - pricePerUnit) / marketRetailPrice) * 100.0).roundToInt()
        } else 0
}

@Keep
@IgnoreExtraProperties
data class DirectOrder(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val listingTitle: String = "",
    val category: String = ProduceCategory.VEGETABLES.name,
    val farmerId: String = "",
    val farmerName: String = "",
    val farmName: String = "",
    val buyerId: String = "",
    val buyerName: String = "",
    val participantUids: List<String> = emptyList(),
    val quantity: Long = 1L,
    val unit: String = "kg",
    val unitPrice: Double = 0.0,
    val totalAmount: Double = 0.0,
    val estimatedSavings: Double = 0.0,
    val deliveryNote: String = "",
    val fulfillmentType: String = FulfillmentType.FARM_PICKUP.name,
    val status: String = OrderStatus.PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedCategory: ProduceCategory get() = ProduceCategory.safeValueOf(category)
    val parsedStatus: OrderStatus get() = OrderStatus.safeValueOf(status)
    val parsedFulfillment: FulfillmentType get() = FulfillmentType.safeValueOf(fulfillmentType)
}

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val participantUids: List<String> = emptyList(),
    val farmerId: String = "",
    val farmerName: String = "",
    val farmName: String = "",
    val buyerId: String = "",
    val buyerName: String = "",
    val lastMessage: String = "",
    val lastListingTitle: String = "",
    val lastSenderId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val participantUids: List<String> = emptyList(),
    val text: String = "",
    val offerPrice: Double? = null,
    val offerQty: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class ListingDraft(
    val existingId: String? = null,
    val title: String = "",
    val category: ProduceCategory = ProduceCategory.VEGETABLES,
    val description: String = "",
    val pricePerUnit: String = "",
    val marketRetailPrice: String = "",
    val unit: String = "kg",
    val availableQty: String = "",
    val minOrderQty: String = "1",
    val harvestDate: String = "Today",
    val organic: Boolean = true,
    val status: ListingStatus = ListingStatus.ACTIVE
)

fun formatCurrency(amount: Double): String {
    val formatter = NumberFormat.getCurrencyInstance(Locale.US)
    return formatter.format(amount)
}

fun formatTimestamp(timestamp: Timestamp?): String {
    if (timestamp == null) return "Just now"
    return SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(timestamp.toDate())
}

fun conversationIdFor(uidA: String, uidB: String): String =
    if (uidA < uidB) "${uidA}_${uidB}" else "${uidB}_${uidA}"
