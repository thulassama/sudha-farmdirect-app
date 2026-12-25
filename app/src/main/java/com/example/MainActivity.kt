package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddBusiness
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.AddBusiness
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.signOut
import com.example.data.FarmDirectRepository
import com.example.data.ListingDraft
import com.example.data.ProductListing
import com.example.data.UiState
import com.example.ui.FarmDirectViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.ListingDetailSheet
import com.example.ui.screens.MarketScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SellScreen
import com.example.ui.theme.FarmDirectTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_MARKET = "market"
const val ROUTE_SELL = "sell"
const val ROUTE_ORDERS = "orders"
const val ROUTE_CHAT = "chat"
const val ROUTE_PROFILE = "profile"

private data class FarmNavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val farmNavDestinations = listOf(
    FarmNavDestination(ROUTE_MARKET, "Market", Icons.Rounded.Storefront, Icons.Outlined.Storefront, "nav_market"),
    FarmNavDestination(ROUTE_SELL, "Sell", Icons.Rounded.AddBusiness, Icons.Outlined.AddBusiness, "nav_sell"),
    FarmNavDestination(ROUTE_ORDERS, "Orders", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong, "nav_orders"),
    FarmNavDestination(ROUTE_CHAT, "Chat", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_chat"),
    FarmNavDestination(ROUTE_PROFILE, "Profile", Icons.Rounded.Person, Icons.Outlined.PersonOutline, "nav_profile")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FarmDirectTheme {
                FarmDirectRoot()
            }
        }
    }
}

@Composable
private fun FarmDirectRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        val displayName = user.displayName.orEmpty()
        key(uid) {
            val viewModel: FarmDirectViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        FarmDirectViewModel(
                            repository = FarmDirectRepository(db),
                            currentUserId = uid,
                            fallbackDisplayName = displayName
                        )
                    }
                }
            )
            FarmDirectApp(viewModel = viewModel)
        }
    }
}

@Composable
private fun FarmDirectApp(viewModel: FarmDirectViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_MARKET

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val activeListingsState by viewModel.activeListingsState.collectAsStateWithLifecycle()
    val myListingsState by viewModel.myListingsState.collectAsStateWithLifecycle()
    val savedListingsState by viewModel.savedListingsState.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val conversationsState by viewModel.conversationsState.collectAsStateWithLifecycle()
    val selectedConversationId by viewModel.selectedConversationId.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    var selectedListing by remember { mutableStateOf<ProductListing?>(null) }
    var editorDraft by remember { mutableStateOf<ListingDraft?>(null) }

    val currentProfile = (profileState as? UiState.Success)?.data

    LaunchedEffect(feedback) {
        val msg = feedback ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearFeedback()
    }

    fun navigateTop(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ) {
                        farmNavDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTop(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ) {
                        farmNavDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTop(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_MARKET
                    ) {
                        composable(ROUTE_MARKET) {
                            MarketScreen(
                                profile = currentProfile,
                                listingsState = activeListingsState,
                                savedListingsState = savedListingsState,
                                onListingClick = { selectedListing = it },
                                onToggleSave = { listing, saved -> viewModel.toggleSaved(listing, saved) },
                                onNavigateToSell = {
                                    editorDraft = ListingDraft()
                                    navigateTop(ROUTE_SELL)
                                }
                            )
                        }
                        composable(ROUTE_SELL) {
                            SellScreen(
                                currentUserId = viewModel.currentUserId,
                                profile = currentProfile,
                                myListingsState = myListingsState,
                                ordersState = ordersState,
                                isBusy = isBusy,
                                editorDraft = editorDraft,
                                onOpenEditor = { editorDraft = it },
                                onCloseEditor = { editorDraft = null },
                                onSaveListing = { draft, farmName, location ->
                                    viewModel.saveListing(
                                        draft = draft,
                                        farmNameOverride = farmName,
                                        locationOverride = location,
                                        onSuccess = { editorDraft = null }
                                    )
                                },
                                onUpdateStatus = { id, status -> viewModel.updateListingStatus(id, status) },
                                onDeleteListing = { id -> viewModel.deleteListing(id) }
                            )
                        }
                        composable(ROUTE_ORDERS) {
                            OrdersScreen(
                                currentUserId = viewModel.currentUserId,
                                ordersState = ordersState,
                                onUpdateOrderStatus = { orderId, status ->
                                    viewModel.updateOrderStatus(orderId, status)
                                },
                                onBrowseMarket = { navigateTop(ROUTE_MARKET) }
                            )
                        }
                        composable(ROUTE_CHAT) {
                            ChatScreen(
                                currentUserId = viewModel.currentUserId,
                                conversationsState = conversationsState,
                                selectedConversationId = selectedConversationId,
                                messagesState = messagesState,
                                onSelectConversation = { viewModel.selectConversation(it) },
                                onSendMessage = { conv, text, offerPrice, offerQty, onSent ->
                                    viewModel.sendMessage(conv, text, offerPrice, offerQty, onSent)
                                },
                                onBrowseMarket = { navigateTop(ROUTE_MARKET) }
                            )
                        }
                        composable(ROUTE_PROFILE) {
                            ProfileScreen(
                                currentUserId = viewModel.currentUserId,
                                fallbackName = viewModel.fallbackDisplayName,
                                profileState = profileState,
                                savedListingsState = savedListingsState,
                                ordersState = ordersState,
                                isBusy = isBusy,
                                onSaveProfile = { name, role, farm, location, bio ->
                                    viewModel.saveProfile(name, role, farm, location, bio)
                                },
                                onSignOut = {
                                    signOut(credentialManager = credentialManager, scope = scope)
                                }
                            )
                        }
                    }
                }
            }
        }

        val activeDetail = selectedListing
        if (activeDetail != null) {
            ListingDetailSheet(
                listing = activeDetail,
                isOwner = activeDetail.farmerId == viewModel.currentUserId,
                isBusy = isBusy,
                onDismiss = { selectedListing = null },
                onPlaceOrder = { qty, fulfillment, note ->
                    viewModel.placeOrder(
                        listing = activeDetail,
                        quantity = qty,
                        fulfillmentType = fulfillment,
                        deliveryNote = note,
                        onSuccess = {
                            selectedListing = null
                            navigateTop(ROUTE_ORDERS)
                        }
                    )
                },
                onChatWithFarmer = {
                    viewModel.startDirectChat(
                        listing = activeDetail,
                        onOpened = {
                            selectedListing = null
                            navigateTop(ROUTE_CHAT)
                        }
                    )
                },
                onEditListing = {
                    editorDraft = ListingDraft(
                        existingId = activeDetail.id,
                        title = activeDetail.title,
                        category = activeDetail.parsedCategory,
                        description = activeDetail.description,
                        pricePerUnit = if (activeDetail.pricePerUnit % 1.0 == 0.0) {
                            activeDetail.pricePerUnit.toLong().toString()
                        } else activeDetail.pricePerUnit.toString(),
                        marketRetailPrice = if (activeDetail.marketRetailPrice <= 0.0) "" else {
                            if (activeDetail.marketRetailPrice % 1.0 == 0.0) {
                                activeDetail.marketRetailPrice.toLong().toString()
                            } else activeDetail.marketRetailPrice.toString()
                        },
                        unit = activeDetail.unit,
                        availableQty = activeDetail.availableQty.toString(),
                        minOrderQty = activeDetail.minOrderQty.toString(),
                        harvestDate = activeDetail.harvestDate,
                        organic = activeDetail.organic,
                        status = activeDetail.parsedStatus
                    )
                    selectedListing = null
                    navigateTop(ROUTE_SELL)
                }
            )
        }
    }
}
