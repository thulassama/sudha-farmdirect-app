package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ChatMessage
import com.example.data.Conversation
import com.example.data.DirectOrder
import com.example.data.FarmDirectRepository
import com.example.data.FulfillmentType
import com.example.data.ListingDraft
import com.example.data.ListingStatus
import com.example.data.OrderStatus
import com.example.data.ProductListing
import com.example.data.SavedListing
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.userFriendlyFirestoreMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class FarmDirectViewModel(
    private val repository: FarmDirectRepository,
    val currentUserId: String,
    val fallbackDisplayName: String
) : ViewModel() {

    private fun <T> Flow<T>.toUiState(tag: String, errorFallback: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(tag, errorFallback, rootError)
                emit(UiState.Error(userFriendlyFirestoreMessage(rootError, errorFallback)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeProfile(currentUserId)
            .toUiState(TAG, "Unable to load your profile.")

    val activeListingsState: StateFlow<UiState<List<ProductListing>>> =
        repository.observeActiveListings(currentUserId)
            .toUiState(TAG, "Unable to load fresh farm listings.")

    val myListingsState: StateFlow<UiState<List<ProductListing>>> =
        repository.observeMyListings(currentUserId)
            .toUiState(TAG, "Unable to load your harvest listings.")

    val savedListingsState: StateFlow<UiState<List<SavedListing>>> =
        repository.observeSavedListings(currentUserId)
            .toUiState(TAG, "Unable to load saved listings.")

    val ordersState: StateFlow<UiState<List<DirectOrder>>> =
        repository.observeOrders(currentUserId)
            .toUiState(TAG, "Unable to load your direct orders.")

    val conversationsState: StateFlow<UiState<List<Conversation>>> =
        repository.observeConversations(currentUserId)
            .toUiState(TAG, "Unable to load direct messages.")

    private val _selectedConversationId = MutableStateFlow<String?>(null)
    val selectedConversationId: StateFlow<String?> = _selectedConversationId.asStateFlow()

    val messagesState: StateFlow<UiState<List<ChatMessage>>> =
        _selectedConversationId.flatMapLatest { convId ->
            if (convId.isNullOrBlank()) {
                flowOf<UiState<List<ChatMessage>>>(UiState.Success(emptyList()))
            } else {
                repository.observeMessages(convId, currentUserId)
                    .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing chat messages", rootError)
                        emit(UiState.Error(userFriendlyFirestoreMessage(rootError, "Unable to load messages.")))
                    }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun selectConversation(conversationId: String?) {
        _selectedConversationId.value = conversationId
    }

    private fun currentProfile(): UserProfile? =
        (profileState.value as? UiState.Success)?.data

    private fun effectiveDisplayName(): String =
        currentProfile()?.displayName?.takeIf { it.isNotBlank() }
            ?: fallbackDisplayName.takeIf { it.isNotBlank() }
            ?: "Sudhakar FarmDirect Member"

    fun saveProfile(
        displayName: String,
        role: UserRole,
        farmOrBusinessName: String,
        location: String,
        bio: String,
        onSuccess: () -> Unit = {}
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveProfile(
                displayName = displayName,
                role = role,
                farmOrBusinessName = farmOrBusinessName,
                location = location,
                bio = bio
            )
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _feedbackMessage.value = "Profile saved"
                    onSuccess()
                },
                onFailure = { error ->
                    _feedbackMessage.value = userFriendlyFirestoreMessage(error, "Could not save profile.")
                }
            )
        }
    }

    fun toggleSaved(listing: ProductListing, currentlySaved: Boolean) {
        viewModelScope.launch {
            val result = repository.toggleSaved(listing, currentlySaved)
            result.fold(
                onSuccess = {
                    _feedbackMessage.value = if (currentlySaved) "Removed from saved" else "Saved ${listing.title}"
                },
                onFailure = { error ->
                    _feedbackMessage.value = userFriendlyFirestoreMessage(error, "Could not update saved list.")
                }
            )
        }
    }

    fun saveListing(
        draft: ListingDraft,
        farmNameOverride: String = "",
        locationOverride: String = "",
        onSuccess: () -> Unit = {}
    ) {
        if (_isBusy.value) return
        val profile = currentProfile()
        val farmerName = effectiveDisplayName()
        val farmName = farmNameOverride.trim().ifEmpty {
            profile?.farmOrBusinessName?.trim().orEmpty().ifEmpty { "$farmerName's Farm" }
        }
        val location = locationOverride.trim().ifEmpty {
            profile?.location?.trim().orEmpty().ifEmpty { "Local Farm Region" }
        }
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.upsertListing(
                draft = draft,
                farmerName = farmerName,
                farmName = farmName,
                location = location
            )
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _feedbackMessage.value = if (draft.existingId == null) {
                        "Harvest published directly to buyers"
                    } else {
                        "Listing updated"
                    }
                    onSuccess()
                },
                onFailure = { error ->
                    _feedbackMessage.value = userFriendlyFirestoreMessage(error, "Could not save listing.")
                }
            )
        }
    }

    fun updateListingStatus(listingId: String, status: ListingStatus) {
        viewModelScope.launch {
            val result = repository.updateListingStatus(listingId, status)
            result.fold(
                onSuccess = { _feedbackMessage.value = "Listing marked ${status.label}" },
                onFailure = { error ->
                    _feedbackMessage.value = userFriendlyFirestoreMessage(error, "Could not update listing.")
                }
            )
        }
    }

    fun deleteListing(listingId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.deleteListing(listingId)
            result.fold(
                onSuccess = {
                    _feedbackMessage.value = "Listing deleted"
                    onSuccess()
                },
                onFailure = { error ->
                    _feedbackMessage.value = userFriendlyFirestoreMessage(error, "Could not delete listing.")
                }
            )
        }
    }

    fun placeOrder(
        listing: ProductListing,
        quantity: Long,
        fulfillmentType: FulfillmentType,
        deliveryNote: String,
        onSuccess: (String) -> Unit = {}
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.placeDirectOrder(
                listing = listing,
                buyerName = effectiveDisplayName(),
                quantity = quantity,
                fulfillmentType = fulfillmentType,
                deliveryNote = deliveryNote
            )
            _isBusy.value = false
            result.fold(
                onSuccess = { orderId ->
                    _feedbackMessage.value = "Direct order sent to ${listing.farmName}"
                    onSuccess(orderId)
                },
                onFailure = { error ->
                    _feedbackMessage.value = userFriendlyFirestoreMessage(error, "Could not place order.")
                }
            )
        }
    }

    fun updateOrderStatus(orderId: String, newStatus: OrderStatus) {
        viewModelScope.launch {
            val result = repository.updateOrderStatus(orderId, newStatus)
            result.fold(
                onSuccess = { _feedbackMessage.value = "Order updated to ${newStatus.label}" },
                onFailure = { error ->
                    _feedbackMessage.value = userFriendlyFirestoreMessage(error, "Could not update order.")
                }
            )
        }
    }

    fun startDirectChat(
        listing: ProductListing,
        onOpened: (String) -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.openOrCreateConversation(
                farmerId = listing.farmerId,
                farmerName = listing.farmerName,
                farmName = listing.farmName,
                buyerName = effectiveDisplayName(),
                listingTitle = listing.title
            )
            _isBusy.value = false
            result.fold(
                onSuccess = { convId ->
                    _selectedConversationId.value = convId
                    onOpened(convId)
                },
                onFailure = { error ->
                    _feedbackMessage.value = userFriendlyFirestoreMessage(error, "Could not open chat.")
                }
            )
        }
    }

    fun sendMessage(
        conversation: Conversation,
        text: String,
        offerPrice: Double? = null,
        offerQty: Long? = null,
        onSent: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.sendMessage(
                conversation = conversation,
                senderName = effectiveDisplayName(),
                text = text,
                offerPrice = offerPrice,
                offerQty = offerQty
            )
            result.fold(
                onSuccess = { onSent() },
                onFailure = { error ->
                    _feedbackMessage.value = userFriendlyFirestoreMessage(error, "Could not send message.")
                }
            )
        }
    }

    private companion object {
        const val TAG = "FarmDirectVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
