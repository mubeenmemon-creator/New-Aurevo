package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.ViewInAr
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.AnalyticsSnapshot
import com.example.data.AurevoRepository
import com.example.data.OrderEntity
import com.example.data.ProductEntity
import com.example.data.StaffMemberEntity
import com.example.data.StaffRole
import com.example.data.StorePreferences
import com.example.data.StoreSettings
import com.example.data.SupportTicketEntity
import com.example.data.ThemeMode
import com.example.ui.auth.AurevoAuthScreen
import com.example.ui.auth.AuthPortalMode
import com.example.ui.auth.signOutFromAurevo
import com.example.ui.components.AurevoTopBar
import com.example.ui.screens.CartCheckoutScreen
import com.example.ui.screens.NotificationsSheet
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.OwnerDashboardScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.screens.Studio3DScreen
import com.example.ui.screens.SupportScreen
import com.example.ui.theme.AurevoTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Surface
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun AurevoApp() {
    val context = LocalContext.current
    val appCtx = context.applicationContext

    val startup = remember(appCtx) {
        try {
            if (FirebaseApp.getApps(appCtx).isEmpty()) {
                val initialized = FirebaseApp.initializeApp(appCtx)
                if (initialized == null) {
                    return@remember Result.failure<Pair<FirebaseAuth, AurevoRepository>>(
                        IllegalStateException("Firebase configuration is missing from this APK (app/google-services.json was not bundled).")
                    )
                }
            }
            val databaseId = appCtx.getString(R.string.firestore_database_id)
            if (databaseId.isBlank()) {
                return@remember Result.failure<Pair<FirebaseAuth, AurevoRepository>>(
                    IllegalStateException("Firestore database ID is missing from res/values/firebase_applet_config.xml.")
                )
            }
            val auth = Firebase.auth
            val db = FirebaseFirestore.getInstance(databaseId)
            val repo = AurevoRepository(db, StorePreferences(appCtx))
            Result.success(auth to repo)
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    val startupFailure = startup.exceptionOrNull()
    if (startupFailure != null) {
        val message = startupFailure.localizedMessage ?: startupFailure.javaClass.simpleName
        AurevoTheme(themeMode = ThemeMode.DARK) {
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "AUREVO",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "App Setup Required",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        return
    }

    val (auth, authRepository) = startup.getOrThrow()
    var currentUser by remember { mutableStateOf<FirebaseUser?>(auth.currentUser) }
    var isHoldingForOwnerCheck by remember { mutableStateOf(false) }
    var initialAuthPortal by remember { mutableStateOf(AuthPortalMode.SHOPPER) }
    var startOnOwnerTab by remember { mutableStateOf(false) }
    var initialResolvedRole by remember { mutableStateOf(StaffRole.SHOPPER) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null || isHoldingForOwnerCheck) {
        AurevoTheme(themeMode = ThemeMode.DARK) {
            AurevoAuthScreen(
                initialPortalMode = initialAuthPortal,
                onBeginOwnerVerification = { isHoldingForOwnerCheck = true },
                onCancelOwnerVerification = { isHoldingForOwnerCheck = false },
                onResolveStaffRole = { uid, email, verified ->
                    authRepository.resolveStaffRole(uid, email, verified)
                },
                onAuthSuccess = { openOwnerDashboard, resolvedRole ->
                    startOnOwnerTab = openOwnerDashboard
                    initialResolvedRole = resolvedRole
                    isHoldingForOwnerCheck = false
                    initialAuthPortal = AuthPortalMode.SHOPPER
                    currentUser = auth.currentUser
                }
            )
        }
    } else {
        key(user.uid) {
            val vm: AurevoViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        val repo = AurevoRepository(db, StorePreferences(app))
                        AurevoViewModel(
                            appContext = app.applicationContext,
                            repository = repo,
                            currentUserId = user.uid,
                            userEmail = user.email,
                            isEmailVerified = user.isEmailVerified,
                            initialRole = initialResolvedRole,
                            initialDestination = if (startOnOwnerTab) {
                                AurevoDestination.OWNER
                            } else {
                                AurevoDestination.SHOP
                            }
                        )
                    }
                }
            )
            AurevoMainShell(
                vm = vm,
                onRequestOwnerLogin = {
                    initialAuthPortal = AuthPortalMode.OWNER
                    startOnOwnerTab = true
                    initialResolvedRole = StaffRole.SHOPPER
                    isHoldingForOwnerCheck = false
                }
            )
        }
    }
}

@Composable
private fun AurevoMainShell(
    vm: AurevoViewModel,
    onRequestOwnerLogin: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val settings by vm.settings.collectAsStateWithLifecycle()
    val staffRole by vm.staffRoleState.collectAsStateWithLifecycle()
    val staffMembers by vm.staffMembers.collectAsStateWithLifecycle()
    val products by vm.products.collectAsStateWithLifecycle()
    val wishlistIds by vm.wishlistIds.collectAsStateWithLifecycle()
    val cartItems by vm.cartItems.collectAsStateWithLifecycle()
    val orders by vm.orders.collectAsStateWithLifecycle()
    val tickets by vm.tickets.collectAsStateWithLifecycle()
    val userNotifications by vm.userNotifications.collectAsStateWithLifecycle()
    val announcements by vm.announcements.collectAsStateWithLifecycle()
    val analytics by vm.analytics.collectAsStateWithLifecycle()
    val selectedPeriod by vm.selectedPeriod.collectAsStateWithLifecycle()
    val destination by vm.selectedDestination.collectAsStateWithLifecycle()
    val selectedCategory by vm.selectedCategory.collectAsStateWithLifecycle()
    val activeDetail by vm.activeProductDetail.collectAsStateWithLifecycle()
    val studioProductId by vm.studioSelectedProductId.collectAsStateWithLifecycle()
    val isCartOpen by vm.isCartOpen.collectAsStateWithLifecycle()
    val isNotifOpen by vm.isNotificationsOpen.collectAsStateWithLifecycle()
    val lastPlacedOrder by vm.lastPlacedOrder.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        vm.snackMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val isDark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val unreadCount = remember(userNotifications) { userNotifications.count { !it.read } }
    val cartCount = remember(cartItems) { cartItems.sumOf { it.quantity } }

    val onSignOut: () -> Unit = {
        signOutFromAurevo(credentialManager, scope)
    }

    val onSwitchToOwnerLogin: () -> Unit = {
        onRequestOwnerLogin()
        signOutFromAurevo(credentialManager, scope)
    }

    AurevoTheme(themeMode = settings.themeMode) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { outerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(outerPadding)
            ) {
                when {
                    isCartOpen -> {
                        CartCheckoutScreen(
                            cartItems = cartItems,
                            ownerWhatsApp = settings.ownerWhatsApp,
                            lastPlacedOrder = lastPlacedOrder,
                            onBack = vm::closeCart,
                            onUpdateQuantity = vm::updateCartQuantity,
                            onRemoveItem = vm::removeCartItem,
                            onPlaceOrder = vm::placeOrder,
                            onGoToOrders = {
                                vm.closeCart()
                                vm.navigateTo(AurevoDestination.ORDERS)
                            },
                            onToast = vm::emitMessage
                        )
                    }

                    activeDetail != null -> {
                        ProductDetailScreen(
                            product = activeDetail!!,
                            isWishlisted = activeDetail!!.id in wishlistIds,
                            ownerWhatsApp = settings.ownerWhatsApp,
                            onBack = vm::closeProductDetail,
                            onToggleWishlist = vm::toggleWishlist,
                            onAddToCart = vm::addToCart,
                            onOpenCart = {
                                vm.closeProductDetail()
                                vm.openCart()
                            },
                            onToast = vm::emitMessage
                        )
                    }

                    else -> {
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val useRail = maxWidth >= 600.dp

                            if (useRail) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                                        AurevoDestination.entries.forEach { dest ->
                                            val selected = dest == destination
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = { vm.navigateTo(dest) },
                                                icon = {
                                                    Icon(
                                                        imageVector = navIcon(dest, selected, staffRole.isStaff),
                                                        contentDescription = dest.label,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                },
                                                label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                                modifier = Modifier.testTag("nav_${dest.name.lowercase()}")
                                            )
                                        }
                                    }

                                    Scaffold(
                                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                                        containerColor = MaterialTheme.colorScheme.background,
                                        topBar = {
                                            AurevoTopBar(
                                                isDark = isDark,
                                                unreadNotifications = unreadCount,
                                                cartCount = cartCount,
                                                onToggleTheme = vm::toggleTheme,
                                                onOpenNotifications = vm::openNotifications,
                                                onOpenCart = vm::openCart
                                            )
                                        }
                                    ) { inner ->
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(inner),
                                            contentAlignment = Alignment.TopCenter
                                        ) {
                                            MainTabContent(
                                                destination = destination,
                                                vm = vm,
                                                products = products,
                                                wishlistIds = wishlistIds,
                                                orders = orders,
                                                tickets = tickets,
                                                settings = settings,
                                                analytics = analytics,
                                                selectedPeriod = selectedPeriod,
                                                selectedCategory = selectedCategory,
                                                studioProductId = studioProductId,
                                                staffRole = staffRole,
                                                staffMembers = staffMembers,
                                                onSignOut = onSignOut,
                                                onSwitchToOwnerLogin = onSwitchToOwnerLogin,
                                                modifier = Modifier.widthIn(max = 840.dp)
                                            )
                                        }
                                    }
                                }
                            } else {
                                Scaffold(
                                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                                    containerColor = MaterialTheme.colorScheme.background,
                                    topBar = {
                                        AurevoTopBar(
                                            isDark = isDark,
                                            unreadNotifications = unreadCount,
                                            cartCount = cartCount,
                                            onToggleTheme = vm::toggleTheme,
                                            onOpenNotifications = vm::openNotifications,
                                            onOpenCart = vm::openCart
                                        )
                                    },
                                    bottomBar = {
                                        NavigationBar(
                                            containerColor = MaterialTheme.colorScheme.surface,
                                            tonalElevation = 2.dp
                                        ) {
                                            AurevoDestination.entries.forEach { dest ->
                                                val selected = dest == destination
                                                NavigationBarItem(
                                                    selected = selected,
                                                    onClick = { vm.navigateTo(dest) },
                                                    icon = {
                                                        Icon(
                                                            imageVector = navIcon(dest, selected, staffRole.isStaff),
                                                            contentDescription = dest.label,
                                                            modifier = Modifier.size(22.dp)
                                                        )
                                                    },
                                                    label = {
                                                        Text(
                                                            text = dest.label,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            maxLines = 1
                                                        )
                                                    },
                                                    colors = NavigationBarItemDefaults.colors(
                                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                                    ),
                                                    modifier = Modifier.testTag("nav_${dest.name.lowercase()}")
                                                )
                                            }
                                        }
                                    }
                                ) { inner ->
                                    MainTabContent(
                                        destination = destination,
                                        vm = vm,
                                        products = products,
                                        wishlistIds = wishlistIds,
                                        orders = orders,
                                        tickets = tickets,
                                        settings = settings,
                                        analytics = analytics,
                                        selectedPeriod = selectedPeriod,
                                        selectedCategory = selectedCategory,
                                        studioProductId = studioProductId,
                                        staffRole = staffRole,
                                        staffMembers = staffMembers,
                                        onSignOut = onSignOut,
                                        onSwitchToOwnerLogin = onSwitchToOwnerLogin,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(inner)
                                    )
                                }
                            }
                        }
                    }
                }

                if (isNotifOpen) {
                    NotificationsSheet(
                        userNotifications = userNotifications,
                        announcements = announcements,
                        onDismiss = vm::closeNotifications,
                        onSendTestAlert = {
                            vm.broadcastSaleNotification(
                                "Aurevo Private Access",
                                "Sale & shipping alerts are active. Enjoy 15% off with AUREVO15."
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MainTabContent(
    destination: AurevoDestination,
    vm: AurevoViewModel,
    products: List<ProductEntity>,
    wishlistIds: Set<String>,
    orders: List<OrderEntity>,
    tickets: List<SupportTicketEntity>,
    settings: StoreSettings,
    analytics: AnalyticsSnapshot,
    selectedPeriod: AnalyticsPeriod,
    selectedCategory: String,
    studioProductId: String?,
    staffRole: StaffRole,
    staffMembers: List<StaffMemberEntity>,
    onSignOut: () -> Unit,
    onSwitchToOwnerLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = destination,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "tab_content",
        modifier = modifier
    ) { target ->
        when (target) {
            AurevoDestination.SHOP -> ShopScreen(
                products = products,
                wishlistIds = wishlistIds,
                selectedCategory = selectedCategory,
                onSelectCategory = vm::selectCategory,
                onOpenProduct = vm::openProductDetail,
                onToggleWishlist = vm::toggleWishlist,
                onOpen3DStudio = { id ->
                    if (id != null) vm.openIn3DStudio(id)
                    else vm.navigateTo(AurevoDestination.STUDIO)
                },
                onEnableSaleAlert = {
                    vm.broadcastSaleNotification(
                        "Drop 04 Streetwear Live",
                        "15% off Hoodies & Trousers — use code AUREVO15 at checkout."
                    )
                }
            )

            AurevoDestination.STUDIO -> Studio3DScreen(
                products = products,
                selectedProductId = studioProductId,
                onSelectProduct = vm::selectStudioProduct,
                onOpenProductDetail = vm::openProductDetail,
                onAddToCart = vm::addToCart
            )

            AurevoDestination.ORDERS -> OrdersScreen(
                orders = orders,
                ownerWhatsApp = settings.ownerWhatsApp,
                onOpenSupport = { vm.navigateTo(AurevoDestination.SUPPORT) },
                onToast = vm::emitMessage
            )

            AurevoDestination.SUPPORT -> SupportScreen(
                settings = settings,
                userEmail = vm.userEmail,
                tickets = tickets,
                onSubmitTicket = vm::submitSupportTicket,
                onSignOut = onSignOut,
                onToast = vm::emitMessage
            )

            AurevoDestination.OWNER -> OwnerDashboardScreen(
                staffRole = staffRole,
                staffMembers = staffMembers,
                userEmail = vm.userEmail,
                analytics = analytics,
                selectedPeriod = selectedPeriod,
                products = products,
                orders = orders,
                tickets = tickets,
                settings = settings,
                onSelectPeriod = vm::selectAnalyticsPeriod,
                onSaveProduct = vm::saveProduct,
                onDeleteProduct = vm::deleteProduct,
                onReplaceCatalogWithStreetwear = vm::replaceCatalogWithStreetwearDefaults,
                onAdvanceOrderStatus = vm::advanceOrderStatus,
                onResolveTicket = vm::resolveTicket,
                onUpdateContacts = vm::updateStoreContacts,
                onSaveStaffMember = vm::saveStaffMember,
                onRemoveStaffMember = vm::removeStaffMember,
                onSetThemeMode = vm::setThemeMode,
                onSetSalesAlerts = vm::setSalesAlerts,
                onSetShippingAlerts = vm::setShippingAlerts,
                onBroadcastSale = vm::broadcastSaleNotification,
                onSwitchToOwnerLogin = onSwitchToOwnerLogin,
                onSignOut = onSignOut,
                onToast = vm::emitMessage
            )
        }
    }
}

private fun navIcon(dest: AurevoDestination, selected: Boolean, isStaff: Boolean) = when (dest) {
    AurevoDestination.SHOP -> if (selected) Icons.Rounded.Storefront else Icons.Outlined.Storefront
    AurevoDestination.STUDIO -> if (selected) Icons.Rounded.ViewInAr else Icons.Outlined.ViewInAr
    AurevoDestination.ORDERS -> if (selected) Icons.Rounded.LocalShipping else Icons.Outlined.LocalShipping
    AurevoDestination.SUPPORT -> if (selected) Icons.Rounded.SupportAgent else Icons.Outlined.SupportAgent
    AurevoDestination.OWNER -> when {
        isStaff && selected -> Icons.Rounded.Dashboard
        isStaff -> Icons.Outlined.Dashboard
        selected -> Icons.Rounded.AdminPanelSettings
        else -> Icons.Outlined.AdminPanelSettings
    }
}
