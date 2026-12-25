package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.max

class FarmDirectRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Please sign in with Google before continuing.")
        }
        return uid
    }

    private fun <T> Flow<T>.logFirestoreErrors(
        ownerUid: String,
        operationType: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == ownerUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    // --- Profile ---

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    suspend fun saveProfile(
        displayName: String,
        role: UserRole,
        farmOrBusinessName: String,
        location: String,
        bio: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(60)
            require(cleanName.isNotEmpty()) { "Display name is required." }
            val cleanFarm = farmOrBusinessName.trim().take(80)
            val cleanLocation = location.trim().take(80)
            val cleanBio = bio.trim().take(300)

            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "role" to role.name,
                    "farmOrBusinessName" to cleanFarm,
                    "location" to cleanLocation,
                    "bio" to cleanBio,
                    "verifiedFarmer" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "role" to role.name,
                        "farmOrBusinessName" to cleanFarm,
                        "location" to cleanLocation,
                        "bio" to cleanBio,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- Saved / Bookmarks ---

    fun observeSavedListings(userId: String): Flow<List<SavedListing>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed." }
        val path = "users/$uid/saved"
        emitAll(
            db.collection("users").document(uid).collection("saved")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun toggleSaved(listing: ProductListing, currentlySaved: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/saved/${listing.id}"
        return try {
            val uid = requireUserId()
            require(listing.id.isNotBlank()) { "Listing ID is required." }
            val docRef = db.collection("users").document(uid)
                .collection("saved").document(listing.id)
            docPath = docRef.path
            if (currentlySaved) {
                docRef.delete().await()
            } else {
                val payload = mapOf(
                    "listingId" to listing.id,
                    "title" to listing.title.trim().take(80),
                    "farmName" to listing.farmName.trim().take(80),
                    "pricePerUnit" to listing.pricePerUnit,
                    "unit" to listing.unit.trim().take(20),
                    "category" to listing.parsedCategory.name,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- Listings ---

    fun observeActiveListings(userId: String): Flow<List<ProductListing>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed." }
        val path = "listings"
        emitAll(
            db.collection("listings")
                .whereEqualTo("status", ListingStatus.ACTIVE.name)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ProductListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeMyListings(userId: String): Flow<List<ProductListing>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed." }
        val path = "listings"
        emitAll(
            db.collection("listings")
                .whereEqualTo("farmerId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ProductListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun upsertListing(
        draft: ListingDraft,
        farmerName: String,
        farmName: String,
        location: String
    ): Result<String> {
        var docPath = "listings"
        return try {
            val uid = requireUserId()
            val title = draft.title.trim()
            require(title.length in 2..80) { "Product name must be 2–80 characters." }
            val description = draft.description.trim().take(500)
            val price = draft.pricePerUnit.trim().toDoubleOrNull()
                ?: throw IllegalArgumentException("Enter a valid farm-gate price.")
            require(price > 0.0 && price <= 100000.0) { "Price must be between $0.01 and $100,000." }
            val retailPrice = draft.marketRetailPrice.trim().toDoubleOrNull() ?: 0.0
            require(retailPrice in 0.0..150000.0) { "Retail comparison price is out of range." }
            val unit = draft.unit.trim()
            require(unit.length in 1..20) { "Enter a unit (e.g. kg, crate, liter)." }
            val availableQty = draft.availableQty.trim().toLongOrNull()
                ?: throw IllegalArgumentException("Enter available quantity.")
            require(availableQty in 0L..100000L) { "Available quantity must be 0–100,000." }
            val minOrderQty = draft.minOrderQty.trim().toLongOrNull() ?: 1L
            require(minOrderQty in 1L..10000L) { "Minimum order must be 1–10,000." }
            val harvestDate = draft.harvestDate.trim().ifEmpty { "Today" }.take(30)
            val cleanFarmerName = farmerName.trim().ifEmpty { "Local Farmer" }.take(60)
            val cleanFarmName = farmName.trim().ifEmpty { "$cleanFarmerName's Farm" }.take(80)
            val cleanLocation = location.trim().ifEmpty { "Regional Farm Belt" }.take(80)

            val col = db.collection("listings")
            val existingId = draft.existingId
            if (existingId.isNullOrBlank()) {
                val docRef = col.document()
                docPath = docRef.path
                val payload = mapOf(
                    "farmerId" to uid,
                    "farmerName" to cleanFarmerName,
                    "farmName" to cleanFarmName,
                    "location" to cleanLocation,
                    "title" to title,
                    "category" to draft.category.name,
                    "description" to description,
                    "pricePerUnit" to price,
                    "marketRetailPrice" to retailPrice,
                    "unit" to unit,
                    "availableQty" to availableQty,
                    "minOrderQty" to minOrderQty,
                    "harvestDate" to harvestDate,
                    "organic" to draft.organic,
                    "status" to draft.status.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                Result.success(docRef.id)
            } else {
                val docRef = col.document(existingId)
                docPath = docRef.path
                docRef.update(
                    mapOf(
                        "farmerName" to cleanFarmerName,
                        "farmName" to cleanFarmName,
                        "location" to cleanLocation,
                        "title" to title,
                        "category" to draft.category.name,
                        "description" to description,
                        "pricePerUnit" to price,
                        "marketRetailPrice" to retailPrice,
                        "unit" to unit,
                        "availableQty" to availableQty,
                        "minOrderQty" to minOrderQty,
                        "harvestDate" to harvestDate,
                        "organic" to draft.organic,
                        "status" to draft.status.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(existingId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateListingStatus(listingId: String, status: ListingStatus): Result<Unit> {
        val docPath = "listings/$listingId"
        return try {
            requireUserId()
            require(listingId.isNotBlank()) { "Listing ID is required." }
            db.collection("listings").document(listingId)
                .update(
                    mapOf(
                        "status" to status.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteListing(listingId: String): Result<Unit> {
        val docPath = "listings/$listingId"
        return try {
            requireUserId()
            require(listingId.isNotBlank()) { "Listing ID is required." }
            db.collection("listings").document(listingId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Direct Orders ---

    fun observeOrders(userId: String): Flow<List<DirectOrder>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed." }
        val path = "orders"
        emitAll(
            db.collection("orders")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DirectOrder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun placeDirectOrder(
        listing: ProductListing,
        buyerName: String,
        quantity: Long,
        fulfillmentType: FulfillmentType,
        deliveryNote: String
    ): Result<String> {
        var docPath = "orders"
        return try {
            val uid = requireUserId()
            require(listing.id.isNotBlank()) { "Invalid listing." }
            require(listing.farmerId != uid) { "You cannot place an order on your own listing." }
            require(quantity >= listing.minOrderQty) {
                "Minimum direct order is ${listing.minOrderQty} ${listing.unit}."
            }
            require(quantity <= 100000L) { "Order quantity is too large." }
            if (listing.availableQty > 0L) {
                require(quantity <= listing.availableQty) {
                    "Only ${listing.availableQty} ${listing.unit} currently available."
                }
            }
            val totalAmount = listing.pricePerUnit * quantity
            require(totalAmount > 0.0 && totalAmount <= 10000000.0) { "Order total is out of bounds." }
            val savings = max(0.0, listing.marketRetailPrice - listing.pricePerUnit) * quantity
            val cleanBuyer = buyerName.trim().ifEmpty { "Direct Buyer" }.take(60)
            val cleanNote = deliveryNote.trim().take(300)

            val docRef = db.collection("orders").document()
            docPath = docRef.path
            val payload = mapOf(
                "listingId" to listing.id,
                "listingTitle" to listing.title.trim().take(80),
                "category" to listing.parsedCategory.name,
                "farmerId" to listing.farmerId,
                "farmerName" to listing.farmerName.trim().ifEmpty { "Farmer" }.take(60),
                "farmName" to listing.farmName.trim().ifEmpty { "Local Farm" }.take(80),
                "buyerId" to uid,
                "buyerName" to cleanBuyer,
                "participantUids" to listOf(uid, listing.farmerId),
                "quantity" to quantity,
                "unit" to listing.unit.trim().take(20),
                "unitPrice" to listing.pricePerUnit,
                "totalAmount" to totalAmount,
                "estimatedSavings" to savings,
                "deliveryNote" to cleanNote,
                "fulfillmentType" to fulfillmentType.name,
                "status" to OrderStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(orderId: String, newStatus: OrderStatus): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Order ID is required." }
            db.collection("orders").document(orderId)
                .update(
                    mapOf(
                        "status" to newStatus.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- Direct Conversations & Negotiation Chat ---

    fun observeConversations(userId: String): Flow<List<Conversation>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed." }
        val path = "conversations"
        emitAll(
            db.collection("conversations")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Conversation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeMessages(conversationId: String, userId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed." }
        require(conversationId.isNotBlank()) { "Conversation ID is required." }
        val path = "conversations/$conversationId/messages"
        emitAll(
            db.collection("conversations").document(conversationId).collection("messages")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun openOrCreateConversation(
        farmerId: String,
        farmerName: String,
        farmName: String,
        buyerName: String,
        listingTitle: String,
        openingMessage: String = ""
    ): Result<String> {
        var docPath = "conversations"
        return try {
            val uid = requireUserId()
            require(farmerId.isNotBlank() && farmerId != uid) {
                "You cannot start a direct chat with yourself."
            }
            val convId = conversationIdFor(uid, farmerId)
            val convRef = db.collection("conversations").document(convId)
            docPath = convRef.path
            val snapshot = convRef.get().await()
            val cleanListing = listingTitle.trim().take(80)
            val initialMsg = openingMessage.trim().take(300)
                .ifEmpty { "Interested in $cleanListing — is it available directly?" }

            if (!snapshot.exists()) {
                val payload = mapOf(
                    "participantUids" to listOf(uid, farmerId),
                    "farmerId" to farmerId,
                    "farmerName" to farmerName.trim().ifEmpty { "Farmer" }.take(60),
                    "farmName" to farmName.trim().ifEmpty { "Local Farm" }.take(80),
                    "buyerId" to uid,
                    "buyerName" to buyerName.trim().ifEmpty { "Direct Buyer" }.take(60),
                    "lastMessage" to initialMsg,
                    "lastListingTitle" to cleanListing,
                    "lastSenderId" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                convRef.set(payload).await()
            } else if (cleanListing.isNotBlank()) {
                convRef.update(
                    mapOf(
                        "lastListingTitle" to cleanListing,
                        "lastSenderId" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        conversation: Conversation,
        senderName: String,
        text: String,
        offerPrice: Double? = null,
        offerQty: Long? = null
    ): Result<Unit> {
        val convId = conversation.id
        var docPath = "conversations/$convId/messages"
        return try {
            val uid = requireUserId()
            require(convId.isNotBlank()) { "Conversation ID is required." }
            require(uid in conversation.participantUids) { "Not a participant in this chat." }
            val cleanText = text.trim()
            require(cleanText.length in 1..1000) { "Message must be between 1 and 1000 characters." }
            if (offerPrice != null) {
                require(offerPrice in 0.0..100000.0) { "Offer price must be valid." }
            }
            if (offerQty != null) {
                require(offerQty in 1L..100000L) { "Offer quantity must be valid." }
            }

            val convRef = db.collection("conversations").document(convId)
            val msgRef = convRef.collection("messages").document()
            docPath = msgRef.path

            val rawMessage = mutableMapOf<String, Any?>(
                "senderId" to uid,
                "senderName" to senderName.trim().ifEmpty { "Member" }.take(60),
                "participantUids" to conversation.participantUids,
                "text" to cleanText,
                "offerPrice" to offerPrice,
                "offerQty" to offerQty,
                "createdAt" to FieldValue.serverTimestamp()
            )
            val filteredMessage: Map<String, Any> = buildMap {
                for ((key, value) in rawMessage) {
                    if (value != null) put(key, value)
                }
            }

            msgRef.set(filteredMessage).await()
            convRef.update(
                mapOf(
                    "lastMessage" to cleanText.take(300),
                    "lastListingTitle" to conversation.lastListingTitle.take(80),
                    "lastSenderId" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
