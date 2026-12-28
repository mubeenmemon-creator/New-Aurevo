package com.example.data

import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Alabaster"),
    DARK("Noir")
}

enum class OrderStatus(val label: String, val stepIndex: Int, val description: String) {
    PLACED("Order Placed", 0, "Received by Aurevo Atelier"),
    PACKED("Atelier Packed", 1, "Quality checked & tissue wrapped"),
    SHIPPED("In Transit", 2, "Dispatched via express courier"),
    DELIVERED("Delivered", 3, "Signed and delivered safely");

    fun next(): OrderStatus? = when (this) {
        PLACED -> PACKED
        PACKED -> SHIPPED
        SHIPPED -> DELIVERED
        DELIVERED -> null
    }

    companion object {
        fun fromRaw(raw: String): OrderStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PLACED
    }
}

enum class StudioTemplate(
    val title: String,
    val subtitle: String,
    val defaultRotX: Float,
    val defaultRotY: Float,
    val defaultZoom: Float,
    val showGrid: Boolean
) {
    TURNTABLE("Turntable", "360° studio spin", 4f, -18f, 1.0f, true),
    DRAPE("Atelier Drape", "Flowing silhouette tilt", 14f, 22f, 1.04f, false),
    SCULPTED("Sculpted", "Architectural low angle", -14f, -14f, 1.08f, true),
    MACRO("Fabric Macro", "Close weave inspection", 0f, 0f, 1.28f, false)
}

object ProductImageCatalog {
    const val KEY_HERO = "hero_campaign"
    const val KEY_ATELIER = "collection_atelier"
    const val KEY_KNIT = "collection_knit"
    const val KEY_TAILORED = "collection_tailored"

    data class PresetOption(val key: String, val label: String, val resId: Int)

    val presets: List<PresetOption> = listOf(
        PresetOption(KEY_ATELIER, "Charcoal Coat", R.drawable.img_collection_atelier),
        PresetOption(KEY_KNIT, "Ivory Knit", R.drawable.img_collection_knit),
        PresetOption(KEY_TAILORED, "Noir Tailored", R.drawable.img_collection_tailored),
        PresetOption(KEY_HERO, "Campaign Duo", R.drawable.img_hero_campaign)
    )

    fun resolveDrawable(keyOrUri: String): Int? = when (keyOrUri) {
        KEY_HERO -> R.drawable.img_hero_campaign
        KEY_ATELIER -> R.drawable.img_collection_atelier
        KEY_KNIT -> R.drawable.img_collection_knit
        KEY_TAILORED -> R.drawable.img_collection_tailored
        else -> null
    }
}

@Keep
@IgnoreExtraProperties
data class ProductEntity(
    @DocumentId val id: String = "",
    val name: String = "",
    val sku: String = "",
    val category: String = "Outerwear",
    val price: Double = 0.0,
    val salePrice: Double? = null,
    val description: String = "",
    val fabricNotes: String = "",
    val imageKey: String = ProductImageCatalog.KEY_ATELIER,
    val colorsCsv: String = "Obsidian,Charcoal,Bone",
    val sizesCsv: String = "XS,S,M,L,XL",
    val stock: Int = 0,
    val featured: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val effectivePrice: Double get() = salePrice?.takeIf { it > 0 && it < price } ?: price

    @get:Exclude
    val hasSale: Boolean get() = salePrice != null && salePrice > 0 && salePrice < price

    @get:Exclude
    val discountPercent: Int
        get() = if (hasSale && price > 0) (((price - salePrice!!) / price) * 100).toInt() else 0

    @get:Exclude
    val colors: List<String> get() = colorsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }

    @get:Exclude
    val sizes: List<String> get() = sizesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }

    @get:Exclude
    val createdAtMillis: Long get() = createdAt?.toDate()?.time ?: 0L
}

@Keep
@IgnoreExtraProperties
data class CartItemEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val productName: String = "",
    val imageKey: String = ProductImageCatalog.KEY_ATELIER,
    val unitPrice: Double = 0.0,
    val selectedColor: String = "Obsidian",
    val selectedSize: String = "M",
    val quantity: Int = 1,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrderEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderNumber: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val customerEmail: String? = null,
    val shippingAddress: String = "",
    val city: String = "",
    val paymentMethod: String = "",
    val itemsSummary: String = "",
    val primaryImageKey: String = ProductImageCatalog.KEY_ATELIER,
    val primaryCategory: String = "Essentials",
    val itemCount: Int = 1,
    val subtotal: Double = 0.0,
    val discountAmount: Double = 0.0,
    val shippingFee: Double = 0.0,
    val totalAmount: Double = 0.0,
    val status: String = OrderStatus.PLACED.name,
    val trackingNumber: String = "",
    val whatsAppMessage: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val orderStatus: OrderStatus get() = OrderStatus.fromRaw(status)

    @get:Exclude
    val createdAtMillis: Long get() = createdAt?.toDate()?.time ?: System.currentTimeMillis()
}

@Keep
@IgnoreExtraProperties
data class SupportTicketEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "Order Issue",
    val orderReference: String? = null,
    val customerName: String = "",
    val message: String = "",
    val status: String = "Open",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val createdAtMillis: Long get() = createdAt?.toDate()?.time ?: System.currentTimeMillis()
}

@Keep
@IgnoreExtraProperties
data class NotificationEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = "SALE",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    @get:Exclude
    val createdAtMillis: Long get() = createdAt?.toDate()?.time ?: System.currentTimeMillis()
}

@Keep
@IgnoreExtraProperties
data class AnnouncementEntity(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = "SALE",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    @get:Exclude
    val createdAtMillis: Long get() = createdAt?.toDate()?.time ?: System.currentTimeMillis()
}

@Keep
@IgnoreExtraProperties
data class StoreConfigDoc(
    val ownerWhatsApp: String = "+15550192834",
    val supportEmail: String = "concierge@aurevo.studio",
    val supportPhone: String = "+1 (555) 019-2834",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class StoreSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val ownerWhatsApp: String = "+15550192834",
    val supportEmail: String = "concierge@aurevo.studio",
    val supportPhone: String = "+1 (555) 019-2834",
    val salesAlertsEnabled: Boolean = true,
    val shippingAlertsEnabled: Boolean = true
)

data class AnalyticsSnapshot(
    val totalRevenue: Double = 0.0,
    val totalOrders: Int = 0,
    val avgOrderValue: Double = 0.0,
    val lowStockCount: Int = 0,
    val dailySeries: List<Pair<String, Double>> = emptyList(),
    val categoryShares: List<Pair<String, Double>> = emptyList(),
    val statusCounts: Map<OrderStatus, Int> = emptyMap()
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

val StoreCategories = listOf("All", "Outerwear", "Knitwear", "Tailoring", "Essentials", "Sale")

val ColorSwatchHexMap: Map<String, Long> = mapOf(
    "Obsidian" to 0xFF17171A,
    "Charcoal" to 0xFF3E3F44,
    "Bone" to 0xFFEAE3D5,
    "Sand" to 0xFFCBB89D,
    "Espresso" to 0xFF4A372B,
    "Stone" to 0xFF8B867D,
    "Camel" to 0xFF9F7E56,
    "Slate" to 0xFF5A616A
)

enum class StaffRole(val label: String, val summary: String) {
    SHOPPER("Shopper", "Browse collections and place orders"),
    MANAGER("Manager", "Add articles, manage orders & support"),
    OWNER("Owner", "Full store control & team management");

    val isStaff: Boolean get() = this == MANAGER || this == OWNER
    val isOwner: Boolean get() = this == OWNER

    companion object {
        fun fromRaw(raw: String?): StaffRole = when {
            raw.equals("OWNER", ignoreCase = true) -> OWNER
            raw.equals("MANAGER", ignoreCase = true) -> MANAGER
            else -> SHOPPER
        }
    }
}

@Keep
@IgnoreExtraProperties
data class StaffMemberEntity(
    @DocumentId val id: String = "",
    val email: String = "",
    val role: String = StaffRole.MANAGER.name,
    val displayName: String = "",
    val addedByEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val staffRole: StaffRole get() = StaffRole.fromRaw(role)

    @get:Exclude
    val createdAtMillis: Long get() = createdAt?.toDate()?.time ?: 0L
}

const val AUREVO_ADMIN_EMAIL = "mubeenmemon2008@gmail.com"
