package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AUREVO_ADMIN_EMAIL
import com.example.data.AnalyticsSnapshot
import com.example.data.AnnouncementEntity
import com.example.data.AurevoRepository
import com.example.data.CartItemEntity
import com.example.data.NotificationEntity
import com.example.data.OrderEntity
import com.example.data.OrderStatus
import com.example.data.ProductEntity
import com.example.data.StaffMemberEntity
import com.example.data.StaffRole
import com.example.data.StoreConfigDoc
import com.example.data.StoreSettings
import com.example.data.SupportTicketEntity
import com.example.data.ThemeMode
import com.example.util.Formatters
import com.example.util.NotificationHelper
import com.example.util.WhatsAppHelper
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.random.Random

enum class AurevoDestination(val label: String) {
    SHOP("Shop"),
    STUDIO("3D Studio"),
    ORDERS("Orders"),
    SUPPORT("Support"),
    OWNER("Owner")
}

enum class AnalyticsPeriod(val label: String, val days: Int?) {
    WEEK("7D", 7),
    MONTH("30D", 30),
    ALL("ALL", null)
}

@OptIn(ExperimentalCoroutinesApi::class)
class AurevoViewModel(
    private val appContext: Context,
    private val repository: AurevoRepository,
    val currentUserId: String,
    val userEmail: String?,
    isEmailVerified: Boolean,
    initialRole: StaffRole = StaffRole.SHOPPER,
    initialDestination: AurevoDestination = AurevoDestination.SHOP
) : ViewModel() {

    private val isPrimaryOwnerEmail: Boolean =
        isEmailVerified && userEmail.equals(AUREVO_ADMIN_EMAIL, ignoreCase = true)

    private val _snackMessages = MutableSharedFlow<String>(extraBufferCapacity = 6)
    val snackMessages: SharedFlow<String> = _snackMessages.asSharedFlow()

    private val _cloudError = MutableStateFlow<String?>(null)
    val cloudError: StateFlow<String?> = _cloudError.asStateFlow()

    private fun <T> Flow<T>.safeStream(tag: String, fallback: T): StateFlow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w("AurevoVM", "Error observing $tag", root)
            _cloudError.value = root.message ?: "Unable to sync $tag"
            emit(fallback)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), fallback)

    private val isAdminDoc: StateFlow<Boolean> =
        if (isPrimaryOwnerEmail) {
            MutableStateFlow(true).asStateFlow()
        } else {
            repository.observeIsAdminDoc(currentUserId)
                .safeStream("admin_role", initialRole == StaffRole.OWNER)
        }

    private val delegatedStaffRole: StateFlow<StaffRole> =
        if (isPrimaryOwnerEmail) {
            MutableStateFlow(StaffRole.OWNER).asStateFlow()
        } else {
            repository.observeStaffRole(currentUserId, userEmail, isEmailVerified)
                .safeStream("staff_role", initialRole)
        }

    val staffRoleState: StateFlow<StaffRole> = combine(
        isAdminDoc,
        delegatedStaffRole
    ) { hasAdminDoc, staffRole ->
        when {
            isPrimaryOwnerEmail || hasAdminDoc || staffRole == StaffRole.OWNER -> StaffRole.OWNER
            staffRole == StaffRole.MANAGER -> StaffRole.MANAGER
            else -> StaffRole.SHOPPER
        }
    }
        .distinctUntilChanged()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            if (isPrimaryOwnerEmail) StaffRole.OWNER else initialRole
        )

    val isOwner: Boolean get() = staffRoleState.value.isOwner
    val isStaff: Boolean get() = staffRoleState.value.isStaff

    init {
        NotificationHelper.ensureChannels(appContext)
        viewModelScope.launch {
            staffRoleState.collect { role ->
                if (role.isOwner) {
                    repository.seedInitialCatalogIfAdminEmpty(isAdmin = true)
                }
            }
        }
    }

    val products: StateFlow<List<ProductEntity>> =
        repository.observeProducts().safeStream("products", emptyList())

    val wishlistIds: StateFlow<Set<String>> =
        repository.observeWishlistIds(currentUserId).safeStream("wishlist", emptySet())

    val cartItems: StateFlow<List<CartItemEntity>> =
        repository.observeCartItems(currentUserId).safeStream("cart", emptyList())

    val orders: StateFlow<List<OrderEntity>> =
        staffRoleState.map { it.isStaff }.distinctUntilChanged()
            .flatMapLatest { staff ->
                repository.observeOrders(currentUserId, isAdmin = staff)
            }.safeStream("orders", emptyList())

    val tickets: StateFlow<List<SupportTicketEntity>> =
        staffRoleState.map { it.isStaff }.distinctUntilChanged()
            .flatMapLatest { staff ->
                repository.observeTickets(currentUserId, isAdmin = staff)
            }.safeStream("tickets", emptyList())

    val staffMembers: StateFlow<List<StaffMemberEntity>> =
        staffRoleState.map { it.isOwner }.distinctUntilChanged()
            .flatMapLatest { owner ->
                if (owner) repository.observeStaffMembers()
                else MutableStateFlow(emptyList())
            }.safeStream("staff_members", emptyList())

    val userNotifications: StateFlow<List<NotificationEntity>> =
        repository.observeUserNotifications(currentUserId).safeStream("notifications", emptyList())

    val announcements: StateFlow<List<AnnouncementEntity>> =
        repository.observeAnnouncements().safeStream("announcements", emptyList())

    private val storeConfig: StateFlow<StoreConfigDoc> =
        repository.observeStoreConfig().safeStream("store_config", StoreConfigDoc())

    val settings: StateFlow<StoreSettings> = combine(
        repository.localSettings,
        storeConfig
    ) { local, remote ->
        local.copy(
            ownerWhatsApp = remote.ownerWhatsApp.ifBlank { local.ownerWhatsApp },
            supportEmail = remote.supportEmail.ifBlank { local.supportEmail },
            supportPhone = remote.supportPhone.ifBlank { local.supportPhone }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StoreSettings())

    private val _selectedPeriod = MutableStateFlow(AnalyticsPeriod.WEEK)
    val selectedPeriod: StateFlow<AnalyticsPeriod> = _selectedPeriod.asStateFlow()

    val analytics: StateFlow<AnalyticsSnapshot> =
        combine(orders, products, _selectedPeriod) { allOrders, allProducts, period ->
            val now = System.currentTimeMillis()
            val filteredOrders = if (period.days == null) {
                allOrders
            } else {
                val cutoff = now - period.days * 86_400_000L
                allOrders.filter { it.createdAtMillis >= cutoff }
            }
            val revenue = filteredOrders.sumOf { it.totalAmount }
            val count = filteredOrders.size
            val avg = if (count > 0) revenue / count else 0.0
            val lowStock = allProducts.count { it.stock <= 5 }

            val cal = Calendar.getInstance()
            val dayBuckets = (6 downTo 0).map { daysAgo ->
                val bucketCal = (cal.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_YEAR, -daysAgo)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val start = bucketCal.timeInMillis
                val end = start + 86_400_000L
                val label = Formatters.dayLabel(start)
                val total = allOrders.filter { it.createdAtMillis in start until end }.sumOf { it.totalAmount }
                label to total
            }

            val catTotals = filteredOrders.groupBy { it.primaryCategory }
                .mapValues { (_, list) -> list.sumOf { it.totalAmount } }
                .entries.sortedByDescending { it.value }
                .map { it.key to it.value }

            val statusCounts = OrderStatus.entries.associateWith { st ->
                allOrders.count { it.orderStatus == st }
            }

            AnalyticsSnapshot(
                totalRevenue = revenue,
                totalOrders = count,
                avgOrderValue = avg,
                lowStockCount = lowStock,
                dailySeries = dayBuckets,
                categoryShares = catTotals,
                statusCounts = statusCounts
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AnalyticsSnapshot())

    private val _selectedDestination = MutableStateFlow(initialDestination)
    val selectedDestination: StateFlow<AurevoDestination> = _selectedDestination.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _activeProductDetailId = MutableStateFlow<String?>(null)
    val activeProductDetail: StateFlow<ProductEntity?> =
        combine(products, _activeProductDetailId) { list, id ->
            if (id == null) null else list.firstOrNull { it.id == id }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    private val _studioSelectedProductId = MutableStateFlow<String?>(null)
    val studioSelectedProductId: StateFlow<String?> = _studioSelectedProductId.asStateFlow()

    private val _isCartOpen = MutableStateFlow(false)
    val isCartOpen: StateFlow<Boolean> = _isCartOpen.asStateFlow()

    private val _isNotificationsOpen = MutableStateFlow(false)
    val isNotificationsOpen: StateFlow<Boolean> = _isNotificationsOpen.asStateFlow()

    private val _lastPlacedOrder = MutableStateFlow<OrderEntity?>(null)
    val lastPlacedOrder: StateFlow<OrderEntity?> = _lastPlacedOrder.asStateFlow()

    fun navigateTo(destination: AurevoDestination) {
        _selectedDestination.value = destination
        _activeProductDetailId.value = null
        _isCartOpen.value = false
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun selectAnalyticsPeriod(period: AnalyticsPeriod) {
        _selectedPeriod.value = period
    }

    fun openProductDetail(product: ProductEntity) {
        _activeProductDetailId.value = product.id
    }

    fun closeProductDetail() {
        _activeProductDetailId.value = null
    }

    fun openIn3DStudio(productId: String) {
        _studioSelectedProductId.value = productId
        _activeProductDetailId.value = null
        _selectedDestination.value = AurevoDestination.STUDIO
    }

    fun selectStudioProduct(productId: String) {
        _studioSelectedProductId.value = productId
    }

    fun openCart() {
        _lastPlacedOrder.value = null
        _isCartOpen.value = true
    }

    fun closeCart() {
        _isCartOpen.value = false
        _lastPlacedOrder.value = null
    }

    fun openNotifications() {
        _isNotificationsOpen.value = true
        val unreadIds = userNotifications.value.filter { !it.read && it.id.isNotBlank() }.map { it.id }
        if (unreadIds.isNotEmpty()) {
            viewModelScope.launch {
                repository.markAllNotificationsRead(currentUserId, unreadIds)
            }
        }
    }

    fun closeNotifications() {
        _isNotificationsOpen.value = false
    }

    fun toggleTheme() {
        val next = when (settings.value.themeMode) {
            ThemeMode.DARK -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.SYSTEM -> ThemeMode.LIGHT
        }
        viewModelScope.launch { repository.setThemeMode(next) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun toggleWishlist(product: ProductEntity) {
        val currentlySaved = product.id in wishlistIds.value
        viewModelScope.launch {
            repository.toggleWishlist(product.id, currentlySaved)
                .onSuccess {
                    _snackMessages.emit(if (currentlySaved) "Removed from wishlist" else "Saved to wishlist")
                }
                .onFailure {
                    _snackMessages.emit("Couldn't update wishlist. Please retry.")
                }
        }
    }

    fun addToCart(product: ProductEntity, color: String, size: String) {
        if (product.stock <= 0) {
            _snackMessages.tryEmit("Currently out of stock")
            return
        }
        viewModelScope.launch {
            repository.addToCart(product, color, size)
                .onSuccess {
                    _snackMessages.emit("Added ${product.name} ($size) to bag")
                }
                .onFailure {
                    _snackMessages.emit("Couldn't add item to bag.")
                }
        }
    }

    fun updateCartQuantity(item: CartItemEntity, quantity: Int) {
        viewModelScope.launch {
            repository.updateCartQuantity(item, quantity)
                .onFailure { _snackMessages.emit("Couldn't update quantity.") }
        }
    }

    fun removeCartItem(item: CartItemEntity) {
        viewModelScope.launch {
            repository.removeCartItem(item)
                .onFailure { _snackMessages.emit("Couldn't remove item.") }
        }
    }

    fun placeOrder(
        customerName: String,
        customerPhone: String,
        customerEmail: String,
        shippingAddress: String,
        city: String,
        paymentMethod: String,
        promoApplied: Boolean,
        sendWhatsAppNow: Boolean
    ) {
        val items = cartItems.value
        if (items.isEmpty()) return

        val subtotal = items.sumOf { it.unitPrice * it.quantity }
        val discount = if (promoApplied) subtotal * 0.15 else 0.0
        val shippingFee = if ((subtotal - discount) >= 250.0) 0.0 else 18.0
        val total = (subtotal - discount) + shippingFee
        val orderNum = "AUR-${Random.nextInt(3000, 9999)}"
        val tracking = "AUR-TRK-${orderNum.substringAfter("-")}"
        val summary = items.joinToString(", ") {
            "${it.quantity}× ${it.productName} (${it.selectedSize}, ${it.selectedColor})"
        }
        val primaryProduct = products.value.firstOrNull { it.id == items.first().productId }
        val message = WhatsAppHelper.formatOrderMessage(
            orderNumber = orderNum,
            customerName = customerName.trim(),
            customerPhone = customerPhone.trim(),
            customerEmail = customerEmail.trim(),
            shippingAddress = shippingAddress.trim(),
            city = city.trim(),
            paymentMethod = paymentMethod,
            items = items,
            subtotal = subtotal,
            discount = discount,
            shipping = shippingFee,
            total = total
        )

        val order = OrderEntity(
            userId = currentUserId,
            orderNumber = orderNum,
            customerName = customerName.trim(),
            customerPhone = customerPhone.trim(),
            customerEmail = customerEmail.trim().ifBlank { null },
            shippingAddress = shippingAddress.trim(),
            city = city.trim(),
            paymentMethod = paymentMethod,
            itemsSummary = summary,
            primaryImageKey = items.first().imageKey,
            primaryCategory = primaryProduct?.category ?: "Hoodies",
            itemCount = items.sumOf { it.quantity },
            subtotal = subtotal,
            discountAmount = discount,
            shippingFee = shippingFee,
            totalAmount = total,
            status = OrderStatus.PLACED.name,
            trackingNumber = tracking,
            whatsAppMessage = message
        )

        viewModelScope.launch {
            repository.placeOrder(order, items)
                .onSuccess { persisted ->
                    _lastPlacedOrder.value = persisted
                    val notifTitle = "Order #$orderNum Confirmed"
                    val notifBody = "Thank you, ${customerName.trim()}! Total ${Formatters.currency(total)}. Preparing your drop at Aurevo Studio."
                    repository.logUserNotification(currentUserId, notifTitle, notifBody, "ORDER")
                    if (settings.value.shippingAlertsEnabled) {
                        NotificationHelper.sendNotification(
                            appContext,
                            NotificationHelper.CHANNEL_SHIPPING,
                            notifTitle,
                            notifBody
                        )
                    }
                    if (sendWhatsAppNow) {
                        val opened = WhatsAppHelper.openWhatsApp(appContext, settings.value.ownerWhatsApp, message)
                        if (!opened) {
                            _snackMessages.emit("Order message copied — WhatsApp not installed")
                        }
                    }
                }
                .onFailure {
                    _snackMessages.emit("Order could not be placed. Check connection and try again.")
                }
        }
    }

    fun advanceOrderStatus(order: OrderEntity) {
        val next = order.orderStatus.next() ?: return
        viewModelScope.launch {
            repository.advanceOrderStatus(order, next)
                .onSuccess {
                    val title = "Order #${order.orderNumber} — ${next.label}"
                    val body = "${next.description}. Tracking: ${order.trackingNumber}"
                    if (settings.value.shippingAlertsEnabled) {
                        NotificationHelper.sendNotification(
                            appContext,
                            NotificationHelper.CHANNEL_SHIPPING,
                            title,
                            body
                        )
                    }
                    _snackMessages.emit("Updated #${order.orderNumber} to ${next.label}")
                }
                .onFailure {
                    _snackMessages.emit("Only the store owner can update order status.")
                }
        }
    }

    fun saveProduct(product: ProductEntity) {
        viewModelScope.launch {
            repository.saveProduct(product)
                .onSuccess {
                    _snackMessages.emit(
                        if (product.id.isBlank()) "Added \"${product.name}\" to cloud catalog"
                        else "Updated \"${product.name}\""
                    )
                }
                .onFailure {
                    _snackMessages.emit("Couldn't save product. Owner permission required.")
                }
        }
    }

    fun deleteProduct(product: ProductEntity) {
        viewModelScope.launch {
            repository.deleteProduct(product.id)
                .onSuccess { _snackMessages.emit("Removed \"${product.name}\"") }
                .onFailure { _snackMessages.emit("Couldn't delete product.") }
        }
    }

    fun replaceCatalogWithStreetwearDefaults() {
        if (!isStaff) {
            _snackMessages.tryEmit("Owner or Manager access required.")
            return
        }
        viewModelScope.launch {
            repository.replaceCatalogWithStreetwearDefaults()
                .onSuccess { _snackMessages.emit("Loaded Drop 04 Hoodies & Trousers catalog") }
                .onFailure { _snackMessages.emit("Couldn't refresh catalog. Check connection and try again.") }
        }
    }

    fun submitSupportTicket(category: String, orderRef: String, name: String, message: String) {
        viewModelScope.launch {
            repository.submitTicket(category, orderRef, name, message)
                .onSuccess { _snackMessages.emit("Support request sent to Aurevo Concierge") }
                .onFailure { _snackMessages.emit("Couldn't submit request. Please retry.") }
        }
    }

    fun resolveTicket(ticket: SupportTicketEntity) {
        viewModelScope.launch {
            val next = if (ticket.status == "Resolved") "Open" else "Resolved"
            repository.updateTicketStatus(ticket.id, next)
                .onSuccess { _snackMessages.emit("Ticket marked as $next") }
                .onFailure { _snackMessages.emit("Couldn't update ticket status.") }
        }
    }

    fun updateStoreContacts(whatsApp: String, email: String, phone: String) {
        viewModelScope.launch {
            repository.updateStoreConfig(whatsApp, email, phone)
                .onSuccess { _snackMessages.emit("Store contact settings synced to cloud") }
                .onFailure { _snackMessages.emit("Couldn't save store settings.") }
        }
    }

    fun setSalesAlerts(enabled: Boolean) {
        viewModelScope.launch { repository.setSalesAlerts(enabled) }
    }

    fun setShippingAlerts(enabled: Boolean) {
        viewModelScope.launch { repository.setShippingAlerts(enabled) }
    }

    fun saveStaffMember(email: String, displayName: String, role: StaffRole) {
        if (!isOwner) {
            _snackMessages.tryEmit("Only an Owner can manage team roles.")
            return
        }
        viewModelScope.launch {
            val actor = userEmail ?: AUREVO_ADMIN_EMAIL
            repository.saveStaffMember(email, displayName, role, actor)
                .onSuccess {
                    _snackMessages.emit("Saved ${email.trim().lowercase()} as ${role.label}")
                }
                .onFailure { err ->
                    _snackMessages.emit(err.message ?: "Couldn't update team member.")
                }
        }
    }

    fun removeStaffMember(member: StaffMemberEntity) {
        if (!isOwner) {
            _snackMessages.tryEmit("Only an Owner can remove team members.")
            return
        }
        viewModelScope.launch {
            repository.removeStaffMember(member.email)
                .onSuccess { _snackMessages.emit("Removed ${member.email} from team") }
                .onFailure { err -> _snackMessages.emit(err.message ?: "Couldn't remove team member.") }
        }
    }

    fun broadcastSaleNotification(title: String, message: String) {
        viewModelScope.launch {
            if (isOwner) {
                repository.broadcastAnnouncement(title, message)
            } else {
                repository.logUserNotification(currentUserId, title, message, "SALE")
            }
            val posted = NotificationHelper.sendNotification(
                appContext,
                NotificationHelper.CHANNEL_SALES,
                title,
                message
            )
            _snackMessages.emit(
                if (posted) "Sale notification delivered"
                else "Alert saved (enable notifications for banner)"
            )
        }
    }

    fun emitMessage(text: String) {
        viewModelScope.launch { _snackMessages.emit(text) }
    }
}
