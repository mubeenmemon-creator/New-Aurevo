package com.example.data

import com.google.firebase.Firebase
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

class AurevoRepository(
    private val db: FirebaseFirestore,
    private val preferences: StorePreferences,
    private val auth: FirebaseAuth = Firebase.auth
) {
    val localSettings: Flow<StoreSettings> = preferences.settings

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> Flow<T>.logAndRethrow(op: OperationType, path: String, expectedUid: String? = null): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: (error as? Exception)
            if (root != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
                handleFirestoreError(root, op, path)
            }
            throw error
        }

    fun observeProducts(): Flow<List<ProductEntity>> =
        db.collection("products")
            .snapshots()
            .map { snap ->
                snap.toObjects(ProductEntity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareByDescending<ProductEntity> { it.featured }.thenByDescending { it.createdAtMillis })
            }
            .logAndRethrow(OperationType.LIST, "products")

    fun observeWishlistIds(userId: String): Flow<Set<String>> = flow {
        val path = "users/$userId/wishlist"
        emitAll(
            db.collection("users").document(userId).collection("wishlist")
                .snapshots()
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .logAndRethrow(OperationType.LIST, path, userId)
        )
    }

    fun observeCartItems(userId: String): Flow<List<CartItemEntity>> = flow {
        val path = "users/$userId/cart"
        emitAll(
            db.collection("users").document(userId).collection("cart")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CartItemEntity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(OperationType.LIST, path, userId)
        )
    }

    fun observeOrders(userId: String, isAdmin: Boolean): Flow<List<OrderEntity>> {
        val query = if (isAdmin) {
            db.collection("orders")
        } else {
            db.collection("orders").whereEqualTo("userId", userId)
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(OrderEntity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAtMillis }
            }
            .logAndRethrow(OperationType.LIST, "orders", userId)
    }

    fun observeTickets(userId: String, isAdmin: Boolean): Flow<List<SupportTicketEntity>> {
        val query = if (isAdmin) {
            db.collection("support_tickets")
        } else {
            db.collection("support_tickets").whereEqualTo("userId", userId)
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(SupportTicketEntity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAtMillis }
            }
            .logAndRethrow(OperationType.LIST, "support_tickets", userId)
    }

    fun observeUserNotifications(userId: String): Flow<List<NotificationEntity>> =
        db.collection("users").document(userId).collection("notifications")
            .snapshots()
            .map { snap ->
                snap.toObjects(NotificationEntity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAtMillis }
            }
            .logAndRethrow(OperationType.LIST, "users/$userId/notifications", userId)

    fun observeAnnouncements(): Flow<List<AnnouncementEntity>> =
        db.collection("announcements")
            .snapshots()
            .map { snap ->
                snap.toObjects(AnnouncementEntity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAtMillis }
            }
            .logAndRethrow(OperationType.LIST, "announcements")

    fun observeStoreConfig(): Flow<StoreConfigDoc> =
        db.collection("store_config").document("public")
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(StoreConfigDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: StoreConfigDoc()
                } else {
                    StoreConfigDoc()
                }
            }
            .logAndRethrow(OperationType.GET, "store_config/public")

    fun observeIsAdminDoc(userId: String): Flow<Boolean> =
        db.collection("admins").document(userId)
            .snapshots()
            .map { it.exists() }
            .logAndRethrow(OperationType.GET, "admins/$userId", userId)

    fun observeStaffRole(
        userId: String,
        email: String?,
        isEmailVerified: Boolean
    ): Flow<StaffRole> {
        val normalized = email?.trim()?.lowercase().orEmpty()
        if (!isEmailVerified || normalized.isBlank()) {
            return flow { emit(StaffRole.SHOPPER) }
        }
        if (normalized == AUREVO_ADMIN_EMAIL.lowercase()) {
            return flow { emit(StaffRole.OWNER) }
        }
        return db.collection("staff").document(normalized)
            .snapshots()
            .map { snap ->
                if (snap.exists()) StaffRole.fromRaw(snap.getString("role"))
                else StaffRole.SHOPPER
            }
            .logAndRethrow(OperationType.GET, "staff/$normalized", userId)
    }

    fun observeStaffMembers(): Flow<List<StaffMemberEntity>> =
        db.collection("staff")
            .snapshots()
            .map { snap ->
                snap.toObjects(StaffMemberEntity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareByDescending<StaffMemberEntity> { it.staffRole == StaffRole.OWNER }
                            .thenBy { it.email }
                    )
            }
            .logAndRethrow(OperationType.LIST, "staff")

    suspend fun resolveStaffRole(
        userId: String,
        email: String?,
        isEmailVerified: Boolean
    ): StaffRole {
        val normalized = email?.trim()?.lowercase().orEmpty()
        if (isEmailVerified && normalized == AUREVO_ADMIN_EMAIL.lowercase()) {
            return StaffRole.OWNER
        }
        val hasAdminDoc = try {
            db.collection("admins").document(userId).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "admins/$userId")
            false
        }
        if (hasAdminDoc) return StaffRole.OWNER
        if (!isEmailVerified || normalized.isBlank()) return StaffRole.SHOPPER

        return try {
            val snap = db.collection("staff").document(normalized).get().await()
            if (snap.exists()) StaffRole.fromRaw(snap.getString("role"))
            else StaffRole.SHOPPER
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "staff/$normalized")
            StaffRole.SHOPPER
        }
    }

    suspend fun saveStaffMember(
        rawEmail: String,
        displayName: String,
        role: StaffRole,
        addedByEmail: String
    ): Result<Unit> {
        val normalized = rawEmail.trim().lowercase()
        return runMutation(OperationType.WRITE, "staff/$normalized") {
            requireUserId()
            require(role == StaffRole.OWNER || role == StaffRole.MANAGER) {
                "Role must be OWNER or MANAGER"
            }
            require(normalized != AUREVO_ADMIN_EMAIL.lowercase()) {
                "Primary owner permissions cannot be modified"
            }
            val emailRegex = Regex("^[a-z0-9._%+\\-]+@[a-z0-9.\\-]+\\.[a-z]{2,}$")
            require(emailRegex.matches(normalized) && normalized.length in 5..160) {
                "Please enter a valid Google email address"
            }
            val cleanName = displayName.trim().ifBlank {
                normalized.substringBefore("@").replace(".", " ").replaceFirstChar { it.uppercase() }
            }.take(100)
            val ref = db.collection("staff").document(normalized)
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "role" to role.name,
                        "displayName" to cleanName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "email" to normalized,
                        "role" to role.name,
                        "displayName" to cleanName,
                        "addedByEmail" to addedByEmail.trim().lowercase().take(160),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
    }

    suspend fun removeStaffMember(email: String): Result<Unit> {
        val normalized = email.trim().lowercase()
        return runMutation(OperationType.DELETE, "staff/$normalized") {
            requireUserId()
            require(normalized != AUREVO_ADMIN_EMAIL.lowercase()) {
                "Primary owner cannot be removed"
            }
            db.collection("staff").document(normalized).delete().await()
        }
    }

    /**
     * Seeds initial catalog & config ONLY when the signed-in user is the verified store admin
     * and the catalog collection is empty.
     */
    suspend fun seedInitialCatalogIfAdminEmpty(isAdmin: Boolean): Result<Unit> {
        if (!isAdmin) return Result.success(Unit)
        return try {
            val uid = requireUserId()
            val existing = db.collection("products").limit(1).get().await()
            if (!existing.isEmpty) return Result.success(Unit)

            val starter = listOf(
                mapOf(
                    "name" to "Atelier Double-Breasted Overcoat",
                    "sku" to "AUR-OTW-01",
                    "category" to "Outerwear",
                    "price" to 680.0,
                    "salePrice" to 578.0,
                    "description" to "Sculpted full-length overcoat tailored in brushed Italian virgin wool with hand-finished peak lapels and horn buttons.",
                    "fabricNotes" to "90% Virgin Wool, 10% Cashmere • Unlined Atelier Finish • Dry clean only",
                    "imageKey" to ProductImageCatalog.KEY_ATELIER,
                    "colorsCsv" to "Charcoal,Obsidian,Sand",
                    "sizesCsv" to "XS,S,M,L,XL",
                    "stock" to 14,
                    "featured" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                mapOf(
                    "name" to "Nordic Ribbed Cashmere Turtleneck",
                    "sku" to "AUR-KNT-02",
                    "category" to "Knitwear",
                    "price" to 340.0,
                    "description" to "Heavyweight fisherman-rib knit spun from two-ply Grade-A Mongolian cashmere with a relaxed architectural shoulder drop.",
                    "fabricNotes" to "100% Mongolian Cashmere • 7-Gauge Knit • Hand wash cold",
                    "imageKey" to ProductImageCatalog.KEY_KNIT,
                    "colorsCsv" to "Bone,Stone,Charcoal",
                    "sizesCsv" to "XS,S,M,L,XL",
                    "stock" to 19,
                    "featured" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                mapOf(
                    "name" to "Pleated Obsidian Wide-Leg Trouser",
                    "sku" to "AUR-TLR-03",
                    "category" to "Tailoring",
                    "price" to 295.0,
                    "salePrice" to 249.0,
                    "description" to "High-waisted fluid wool gabardine trouser pressed with crisp front creases and concealed hook-and-bar closure.",
                    "fabricNotes" to "100% Super 120s Wool • Relaxed straight drape • Made in Milan",
                    "imageKey" to ProductImageCatalog.KEY_TAILORED,
                    "colorsCsv" to "Obsidian,Espresso,Slate",
                    "sizesCsv" to "XS,S,M,L,XL",
                    "stock" to 11,
                    "featured" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                mapOf(
                    "name" to "Travertine Draped Wrap Coat",
                    "sku" to "AUR-OTW-04",
                    "category" to "Outerwear",
                    "price" to 720.0,
                    "description" to "Unstructured double-faced cashmere wrap coat inspired by quiet travertine arches, finished with concealed French seams.",
                    "fabricNotes" to "100% Double-Faced Cashmere • Reversible belt tie • Breathable warmth",
                    "imageKey" to ProductImageCatalog.KEY_HERO,
                    "colorsCsv" to "Bone,Camel,Obsidian",
                    "sizesCsv" to "XS,S,M,L",
                    "stock" to 4,
                    "featured" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                mapOf(
                    "name" to "Sculpted Espresso Leather Belt",
                    "sku" to "AUR-ESS-05",
                    "category" to "Essentials",
                    "price" to 145.0,
                    "description" to "Full-grain vegetable-tanned saddle leather belt paired with a solid brushed champagne-brass buckle.",
                    "fabricNotes" to "100% Italian Calfskin • Brushed Brass Hardware • 32mm Width",
                    "imageKey" to ProductImageCatalog.KEY_TAILORED,
                    "colorsCsv" to "Espresso,Obsidian,Sand",
                    "sizesCsv" to "S,M,L,XL",
                    "stock" to 26,
                    "featured" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                mapOf(
                    "name" to "Silk Fluid Atelier Shirt",
                    "sku" to "AUR-ESS-06",
                    "category" to "Essentials",
                    "price" to 265.0,
                    "salePrice" to 225.0,
                    "description" to "Washed mulberry silk button-down with matte mother-of-pearl buttons, covered placket, and soft luminous drape.",
                    "fabricNotes" to "100% 22-Momme Mulberry Silk • Sand-washed matte finish",
                    "imageKey" to ProductImageCatalog.KEY_HERO,
                    "colorsCsv" to "Charcoal,Bone,Espresso",
                    "sizesCsv" to "XS,S,M,L",
                    "stock" to 16,
                    "featured" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val batch = db.batch()
            starter.forEach { payload ->
                val docRef = db.collection("products").document()
                batch.set(docRef, payload)
            }
            val configRef = db.collection("store_config").document("public")
            batch.set(
                configRef,
                mapOf(
                    "ownerWhatsApp" to "+15550192834",
                    "supportEmail" to "concierge@aurevo.studio",
                    "supportPhone" to "+1 (555) 019-2834",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val welcomeAnnRef = db.collection("announcements").document()
            batch.set(
                welcomeAnnRef,
                mapOf(
                    "title" to "AW26 Private Sale Live",
                    "body" to "Enjoy 15% off Outerwear & Tailoring with code AUREVO15 at checkout.",
                    "type" to "SALE",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            // Log welcome notification for admin
            logUserNotification(
                userId = uid,
                title = "Cloud Catalog Initialized",
                body = "Your Aurevo storefront is now live on Firestore.",
                type = "SALE"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "products")
            Result.failure(e)
        }
    }

    suspend fun toggleWishlist(productId: String, currentlyWishlisted: Boolean): Result<Unit> =
        runMutation(OperationType.WRITE, "users/${auth.currentUser?.uid}/wishlist/$productId") {
            val uid = requireUserId()
            require(productId.isNotBlank()) { "Product ID must not be blank" }
            val ref = db.collection("users").document(uid).collection("wishlist").document(productId)
            if (currentlyWishlisted) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "productId" to productId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

    suspend fun addToCart(product: ProductEntity, color: String, size: String): Result<Unit> =
        runMutation(OperationType.WRITE, "users/${auth.currentUser?.uid}/cart") {
            val uid = requireUserId()
            require(product.id.isNotBlank()) { "Product ID must not be blank" }
            val safeKey = "${product.id}_${color.filter { it.isLetterOrDigit() }}_${size.filter { it.isLetterOrDigit() }}"
                .take(120)
            val ref = db.collection("users").document(uid).collection("cart").document(safeKey)
            val snap = ref.get().await()
            if (snap.exists()) {
                val prevQty = (snap.getLong("quantity") ?: 1L).toInt()
                val nextQty = (prevQty + 1).coerceAtMost(99)
                ref.update(
                    mapOf(
                        "quantity" to nextQty,
                        "unitPrice" to product.effectivePrice,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "productId" to product.id,
                        "productName" to product.name.take(140),
                        "imageKey" to product.imageKey.take(1000),
                        "unitPrice" to product.effectivePrice,
                        "selectedColor" to color.take(40),
                        "selectedSize" to size.take(20),
                        "quantity" to 1,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

    suspend fun updateCartQuantity(item: CartItemEntity, newQty: Int): Result<Unit> =
        runMutation(OperationType.UPDATE, "users/${auth.currentUser?.uid}/cart/${item.id}") {
            val uid = requireUserId()
            require(item.id.isNotBlank()) { "Cart item ID must not be blank" }
            val ref = db.collection("users").document(uid).collection("cart").document(item.id)
            if (newQty <= 0) {
                ref.delete().await()
            } else {
                ref.update(
                    mapOf(
                        "quantity" to newQty.coerceIn(1, 99),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

    suspend fun removeCartItem(item: CartItemEntity): Result<Unit> =
        runMutation(OperationType.DELETE, "users/${auth.currentUser?.uid}/cart/${item.id}") {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("cart").document(item.id).delete().await()
        }

    suspend fun placeOrder(order: OrderEntity, cartItems: List<CartItemEntity>): Result<OrderEntity> {
        var docPath = "orders"
        return try {
            val uid = requireUserId()
            val ref = db.collection("orders").document()
            docPath = ref.path

            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "orderNumber" to order.orderNumber.take(32),
                "customerName" to order.customerName.take(120),
                "customerPhone" to order.customerPhone.take(40),
                "customerEmail" to order.customerEmail?.takeIf { it.isNotBlank() }?.take(160),
                "shippingAddress" to order.shippingAddress.take(300),
                "city" to order.city.take(120),
                "paymentMethod" to order.paymentMethod.take(80),
                "itemsSummary" to order.itemsSummary.take(1500),
                "primaryImageKey" to order.primaryImageKey.take(1000),
                "primaryCategory" to order.primaryCategory.take(60),
                "itemCount" to order.itemCount.coerceIn(1, 500),
                "subtotal" to order.subtotal.coerceAtLeast(0.0),
                "discountAmount" to order.discountAmount.coerceAtLeast(0.0),
                "shippingFee" to order.shippingFee.coerceAtLeast(0.0),
                "totalAmount" to order.totalAmount.coerceAtLeast(0.0),
                "status" to OrderStatus.PLACED.name,
                "trackingNumber" to order.trackingNumber.take(60),
                "whatsAppMessage" to order.whatsAppMessage.take(4000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val batch = db.batch()
            batch.set(ref, payload)
            cartItems.forEach { cartItem ->
                if (cartItem.id.isNotBlank()) {
                    batch.delete(db.collection("users").document(uid).collection("cart").document(cartItem.id))
                }
            }
            batch.commit().await()
            Result.success(order.copy(id = ref.id, userId = uid))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun advanceOrderStatus(order: OrderEntity, nextStatus: OrderStatus): Result<Unit> =
        runMutation(OperationType.UPDATE, "orders/${order.id}") {
            requireUserId()
            require(order.id.isNotBlank()) { "Order ID must not be blank" }
            db.collection("orders").document(order.id).update(
                mapOf(
                    "status" to nextStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (order.userId.isNotBlank()) {
                logUserNotification(
                    userId = order.userId,
                    title = "Order #${order.orderNumber} — ${nextStatus.label}",
                    body = "${nextStatus.description}. Tracking: ${order.trackingNumber}",
                    type = "SHIPPING"
                )
            }
        }

    suspend fun saveProduct(product: ProductEntity): Result<Unit> {
        val isCreate = product.id.isBlank()
        val path = if (isCreate) "products" else "products/${product.id}"
        return runMutation(if (isCreate) OperationType.CREATE else OperationType.UPDATE, path) {
            requireUserId()
            val ref = if (isCreate) db.collection("products").document()
            else db.collection("products").document(product.id)

            val payload = mutableMapOf<String, Any?>(
                "name" to product.name.trim().take(140),
                "sku" to product.sku.trim().take(40),
                "category" to product.category,
                "price" to product.price.coerceAtLeast(0.01),
                "salePrice" to product.salePrice?.takeIf { it > 0.0 && it < product.price },
                "description" to product.description.trim().take(1200),
                "fabricNotes" to product.fabricNotes.trim().take(400),
                "imageKey" to product.imageKey.take(1000),
                "colorsCsv" to product.colorsCsv.take(200),
                "sizesCsv" to product.sizesCsv.take(100),
                "stock" to product.stock.coerceIn(0, 100000),
                "featured" to product.featured,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isCreate) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload.filterValues { it != null }).await()
            } else {
                val clean = payload.filterValues { it != null }.toMutableMap()
                if (product.salePrice == null) {
                    clean["salePrice"] = FieldValue.delete()
                }
                ref.update(clean).await()
            }
        }
    }

    suspend fun deleteProduct(productId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "products/$productId") {
            requireUserId()
            require(productId.isNotBlank()) { "Product ID must not be blank" }
            db.collection("products").document(productId).delete().await()
        }

    suspend fun submitTicket(
        category: String,
        orderRef: String,
        customerName: String,
        message: String
    ): Result<Unit> = runMutation(OperationType.CREATE, "support_tickets") {
        val uid = requireUserId()
        val ref = db.collection("support_tickets").document()
        val payload = mutableMapOf<String, Any?>(
            "userId" to uid,
            "category" to category.take(60),
            "orderReference" to orderRef.trim().takeIf { it.isNotBlank() }?.take(60),
            "customerName" to customerName.trim().take(120),
            "message" to message.trim().take(2000),
            "status" to "Open",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }
        ref.set(payload).await()
    }

    suspend fun updateTicketStatus(ticketId: String, nextStatus: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "support_tickets/$ticketId") {
            requireUserId()
            db.collection("support_tickets").document(ticketId).update(
                mapOf(
                    "status" to nextStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun logUserNotification(
        userId: String,
        title: String,
        body: String,
        type: String
    ): Result<Unit> = runMutation(OperationType.CREATE, "users/$userId/notifications") {
        requireUserId()
        val ref = db.collection("users").document(userId).collection("notifications").document()
        ref.set(
            mapOf(
                "userId" to userId,
                "title" to title.take(140),
                "body" to body.take(600),
                "type" to if (type in listOf("ORDER", "SHIPPING", "SALE")) type else "SALE",
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun markAllNotificationsRead(userId: String, unreadIds: List<String>): Result<Unit> =
        runMutation(OperationType.UPDATE, "users/$userId/notifications") {
            if (unreadIds.isEmpty()) return@runMutation
            val uid = requireUserId()
            check(uid == userId) { "User mismatch" }
            val batch = db.batch()
            unreadIds.forEach { id ->
                batch.update(
                    db.collection("users").document(uid).collection("notifications").document(id),
                    mapOf("read" to true)
                )
            }
            batch.commit().await()
        }

    suspend fun broadcastAnnouncement(title: String, body: String): Result<Unit> =
        runMutation(OperationType.CREATE, "announcements") {
            requireUserId()
            db.collection("announcements").document().set(
                mapOf(
                    "title" to title.take(140),
                    "body" to body.take(600),
                    "type" to "SALE",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun updateStoreConfig(whatsApp: String, email: String, phone: String): Result<Unit> =
        runMutation(OperationType.WRITE, "store_config/public") {
            requireUserId()
            db.collection("store_config").document("public").set(
                mapOf(
                    "ownerWhatsApp" to whatsApp.trim().take(30),
                    "supportEmail" to email.trim().take(160),
                    "supportPhone" to phone.trim().take(40),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun setThemeMode(mode: ThemeMode) = preferences.setThemeMode(mode)
    suspend fun setSalesAlerts(enabled: Boolean) = preferences.setSalesAlerts(enabled)
    suspend fun setShippingAlerts(enabled: Boolean) = preferences.setShippingAlerts(enabled)

    private suspend fun runMutation(
        op: OperationType,
        path: String,
        block: suspend () -> Unit
    ): Result<Unit> = try {
        block()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }
}
