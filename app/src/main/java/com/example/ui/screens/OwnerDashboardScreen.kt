package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AnalyticsSnapshot
import com.example.data.OrderEntity
import com.example.data.OrderStatus
import com.example.data.ProductEntity
import com.example.data.ProductImageCatalog
import com.example.data.StaffMemberEntity
import com.example.data.StaffRole
import com.example.data.StoreSettings
import com.example.data.SupportTicketEntity
import com.example.data.ThemeMode
import com.example.ui.AnalyticsPeriod
import com.example.ui.components.AurevoProductImage
import com.example.ui.components.CategoryShareList
import com.example.ui.components.RevenueTrendChart
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.SageSuccess
import com.example.ui.theme.WhatsAppEmerald
import com.example.util.Formatters
import com.example.util.NotificationHelper
import com.example.util.WhatsAppHelper

private val EditableCategories = listOf("Hoodies", "Trousers", "Sets", "Tees")

@Composable
fun OwnerDashboardScreen(
    staffRole: StaffRole,
    staffMembers: List<StaffMemberEntity>,
    userEmail: String?,
    analytics: AnalyticsSnapshot,
    selectedPeriod: AnalyticsPeriod,
    products: List<ProductEntity>,
    orders: List<OrderEntity>,
    tickets: List<SupportTicketEntity>,
    settings: StoreSettings,
    onSelectPeriod: (AnalyticsPeriod) -> Unit,
    onSaveProduct: (ProductEntity) -> Unit,
    onDeleteProduct: (ProductEntity) -> Unit,
    onReplaceCatalogWithStreetwear: () -> Unit,
    onAdvanceOrderStatus: (OrderEntity) -> Unit,
    onResolveTicket: (SupportTicketEntity) -> Unit,
    onUpdateContacts: (whatsApp: String, email: String, phone: String) -> Unit,
    onSaveStaffMember: (email: String, displayName: String, role: StaffRole) -> Unit,
    onRemoveStaffMember: (StaffMemberEntity) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetSalesAlerts: (Boolean) -> Unit,
    onSetShippingAlerts: (Boolean) -> Unit,
    onBroadcastSale: (title: String, message: String) -> Unit,
    onSwitchToOwnerLogin: () -> Unit,
    onSignOut: () -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isOwner = staffRole.isOwner
    if (!staffRole.isStaff) {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "DROP MANAGEMENT",
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 1.8.sp,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = "Owner & Admin Login",
                    fontFamily = EditorialSerifFamily,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AdminPanelSettings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "ADMINISTRATOR ACCESS REQUIRED",
                                style = MaterialTheme.typography.labelSmall,
                                letterSpacing = 1.4.sp,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Text(
                            text = "Signed in as ${userEmail ?: "a shopper account"}.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Catalog management, sales analytics, and order fulfillment are protected by Firestore rules for the primary owner (${com.example.data.AUREVO_ADMIN_EMAIL}) and any Manager or Co-Owner added under Team & Role Access.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onSwitchToOwnerLogin,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("owner_portal_login_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AdminPanelSettings,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("OWNER / ADMIN SIGN-IN")
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("owner_portal_signout_button")
                        ) {
                            Text("SIGN OUT")
                        }
                    }
                }
            }
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "APPEARANCE THEME",
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 1.4.sp,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = settings.themeMode == mode,
                                    onClick = { onSetThemeMode(mode) },
                                    label = { Text(mode.label, style = MaterialTheme.typography.labelMedium) },
                                    shape = RoundedCornerShape(6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
        return
    }
    val context = LocalContext.current
    var activeTab by remember { mutableIntStateOf(0) }
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var isEditorOpen by remember { mutableStateOf(false) }
    var productToDelete by remember { mutableStateOf<ProductEntity?>(null) }
    var productSearch by remember { mutableStateOf("") }
    var isAddStaffOpen by remember { mutableStateOf(false) }
    var staffToRemove by remember { mutableStateOf<StaffMemberEntity?>(null) }
    var confirmLoadStreetwear by remember { mutableStateOf(false) }

    // Settings state
    var waInput by remember(settings.ownerWhatsApp) { mutableStateOf(settings.ownerWhatsApp) }
    var emailInput by remember(settings.supportEmail) { mutableStateOf(settings.supportEmail) }
    var phoneInput by remember(settings.supportPhone) { mutableStateOf(settings.supportPhone) }
    var promoTitle by remember { mutableStateOf("Drop 04 Flash Sale — 15% Off") }
    var promoBody by remember { mutableStateOf("Enjoy 15% off Drop 04 Hoodies & Trousers with code AUREVO15.") }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { onBroadcastSale(promoTitle, promoBody) }

    val tabs = listOf("Analytics", "Products", "Orders", "Settings")

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "DROP MANAGEMENT",
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 1.8.sp,
                    color = MaterialTheme.colorScheme.secondary
                )
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SageSuccess.copy(alpha = 0.14f),
                    border = BorderStroke(0.75.dp, SageSuccess.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.VerifiedUser,
                            contentDescription = null,
                            tint = SageSuccess,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (isOwner) "OWNER" else "MANAGER",
                            style = MaterialTheme.typography.labelSmall,
                            color = SageSuccess,
                            letterSpacing = 0.8.sp
                        )
                    }
                }
            }
            Text(
                text = if (isOwner) "Owner Dashboard" else "Manager Dashboard",
                fontFamily = EditorialSerifFamily,
                fontSize = 30.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (!userEmail.isNullOrBlank()) {
                Text(
                    text = userEmail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        PrimaryTabRow(
            selectedTabIndex = activeTab,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = activeTab == idx,
                    onClick = { activeTab = idx },
                    text = {
                        Text(
                            text = label.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 0.8.sp
                        )
                    },
                    modifier = Modifier.testTag("owner_tab_${label.lowercase()}")
                )
            }
        }

        when (activeTab) {
            // TAB 0: SALES ANALYTICS
            0 -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AnalyticsPeriod.entries.forEach { period ->
                            FilterChip(
                                selected = selectedPeriod == period,
                                onClick = { onSelectPeriod(period) },
                                label = { Text(period.label, style = MaterialTheme.typography.labelMedium) },
                                shape = RoundedCornerShape(6.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricCard(
                            label = "TOTAL REVENUE",
                            value = Formatters.currencyCompact(analytics.totalRevenue),
                            modifier = Modifier.weight(1f)
                        )
                        MetricCard(
                            label = "ORDERS",
                            value = analytics.totalOrders.toString(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricCard(
                            label = "AVG ORDER VALUE",
                            value = Formatters.currency(analytics.avgOrderValue),
                            modifier = Modifier.weight(1f)
                        )
                        MetricCard(
                            label = "LOW STOCK ITEMS",
                            value = analytics.lowStockCount.toString(),
                            highlightError = analytics.lowStockCount > 0,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "7-DAY REVENUE TREND",
                                style = MaterialTheme.typography.labelSmall,
                                letterSpacing = 1.4.sp,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            RevenueTrendChart(series = analytics.dailySeries)
                        }
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "REVENUE BY CATEGORY",
                                style = MaterialTheme.typography.labelSmall,
                                letterSpacing = 1.4.sp,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            CategoryShareList(shares = analytics.categoryShares)
                        }
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "FULFILLMENT PIPELINE",
                                style = MaterialTheme.typography.labelSmall,
                                letterSpacing = 1.4.sp,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                OrderStatus.entries.forEach { st ->
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = (analytics.statusCounts[st] ?: 0).toString(),
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = when (st) {
                                                OrderStatus.PLACED -> "Placed"
                                                OrderStatus.PACKED -> "Packed"
                                                OrderStatus.SHIPPED -> "Transit"
                                                OrderStatus.DELIVERED -> "Done"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(12.dp)) }
            }

            // TAB 1: PRODUCT MANAGEMENT
            1 -> {
                val filteredProducts = remember(products, productSearch) {
                    if (productSearch.isBlank()) products
                    else products.filter {
                        it.name.contains(productSearch, ignoreCase = true) ||
                            it.sku.contains(productSearch, ignoreCase = true) ||
                            it.category.contains(productSearch, ignoreCase = true)
                    }
                }
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = productSearch,
                                onValueChange = { productSearch = it },
                                label = { Text("Search catalog") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    editingProduct = null
                                    isEditorOpen = true
                                },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("owner_add_product_button")
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = "Add product", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("NEW")
                            }
                        }
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "DROP 04 STREETWEAR PRESET",
                                        style = MaterialTheme.typography.labelSmall,
                                        letterSpacing = 1.2.sp,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = "Replace catalog with 6 hoodies, trousers, sets & tees",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = { confirmLoadStreetwear = true },
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("owner_load_streetwear_button")
                                ) {
                                    Text("LOAD DROP", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }

                    items(filteredProducts, key = { it.id }) { product ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AurevoProductImage(
                                    imageKeyOrUri = product.imageKey,
                                    contentDescription = product.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = product.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${product.category} • ${product.sku}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = "${Formatters.currency(product.effectivePrice)}  •  Stock: ${product.stock}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (product.stock <= 5) MaterialTheme.colorScheme.error
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        editingProduct = product
                                        isEditorOpen = true
                                    }
                                ) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit product")
                                }
                                IconButton(
                                    onClick = { productToDelete = product }
                                ) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete product",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(12.dp)) }
                }
            }

            // TAB 2: ORDER FULFILLMENT
            2 -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(orders, key = { it.id }) { order ->
                    val nextStatus = order.orderStatus.next()
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "#${order.orderNumber} • ${order.customerName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = Formatters.currency(order.totalAmount),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = order.itemsSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Status: ${order.orderStatus.label}  •  ${order.city}  •  ${order.paymentMethod}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (nextStatus != null) {
                                    Button(
                                        onClick = { onAdvanceOrderStatus(order) },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .testTag("owner_advance_order_${order.orderNumber}")
                                    ) {
                                        Text("MARK ${nextStatus.label.uppercase()}", style = MaterialTheme.typography.labelSmall)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(Icons.Rounded.ArrowForward, null, modifier = Modifier.size(14.dp))
                                    }
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = SageSuccess.copy(alpha = 0.16f),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                "FULFILLED",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SageSuccess
                                            )
                                        }
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        val target = order.customerPhone.ifBlank { settings.ownerWhatsApp }
                                        val opened = WhatsAppHelper.openWhatsApp(context, target, order.whatsAppMessage)
                                        if (!opened) onToast("WhatsApp message copied")
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(0.75.dp, WhatsAppEmerald),
                                    modifier = Modifier.height(44.dp)
                                ) {
                                    Icon(Icons.Outlined.Chat, "WhatsApp", tint = WhatsAppEmerald, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(12.dp)) }
            }

            // TAB 3: SETTINGS, WHATSAPP, PUSH ALERTS & TICKETS
            3 -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Appearance Theme Card
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "APPEARANCE THEME",
                                style = MaterialTheme.typography.labelSmall,
                                letterSpacing = 1.4.sp,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ThemeMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = settings.themeMode == mode,
                                        onClick = { onSetThemeMode(mode) },
                                        label = { Text(mode.label, style = MaterialTheme.typography.labelMedium) },
                                        shape = RoundedCornerShape(6.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Team & Role Delegation (Owners Only)
                if (isOwner) {
                    item {
                        TeamManagementCard(
                            staffMembers = staffMembers,
                            onAddClick = { isAddStaffOpen = true },
                            onToggleRole = { member ->
                                val nextRole = if (member.staffRole == StaffRole.OWNER) StaffRole.MANAGER else StaffRole.OWNER
                                onSaveStaffMember(member.email, member.displayName, nextRole)
                            },
                            onRequestRemove = { staffToRemove = it }
                        )
                    }

                    // Owner WhatsApp & Support Contact
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "OWNER WHATSAPP & SUPPORT",
                                    style = MaterialTheme.typography.labelSmall,
                                    letterSpacing = 1.4.sp,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                OutlinedTextField(
                                    value = waInput,
                                    onValueChange = { waInput = it },
                                    label = { Text("Owner WhatsApp Number (with country code)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_whatsapp_input")
                                )
                                OutlinedTextField(
                                    value = emailInput,
                                    onValueChange = { emailInput = it },
                                    label = { Text("Support Email") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = phoneInput,
                                    onValueChange = { phoneInput = it },
                                    label = { Text("Support Phone") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = { onUpdateContacts(waInput, emailInput, phoneInput) },
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("settings_save_contacts_button")
                                ) {
                                    Text("SAVE CONTACT SETTINGS")
                                }
                            }
                        }
                    }

                    // Push Notification Broadcast
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "PUSH NOTIFICATIONS",
                                    style = MaterialTheme.typography.labelSmall,
                                    letterSpacing = 1.4.sp,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Sale & Drop Alerts", style = MaterialTheme.typography.bodyMedium)
                                    Switch(checked = settings.salesAlertsEnabled, onCheckedChange = onSetSalesAlerts)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Order & Shipping Updates", style = MaterialTheme.typography.bodyMedium)
                                    Switch(checked = settings.shippingAlertsEnabled, onCheckedChange = onSetShippingAlerts)
                                }
                                OutlinedTextField(
                                    value = promoTitle,
                                    onValueChange = { promoTitle = it },
                                    label = { Text("Alert Title") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = promoBody,
                                    onValueChange = { promoBody = it },
                                    label = { Text("Alert Message") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            !NotificationHelper.hasNotificationPermission(context)
                                        ) {
                                            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            onBroadcastSale(promoTitle, promoBody)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.secondary,
                                        contentColor = MaterialTheme.colorScheme.onSecondary
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("broadcast_sale_alert_button")
                                ) {
                                    Icon(Icons.Outlined.NotificationsActive, null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("SEND SALE NOTIFICATION")
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "MANAGER PERMISSIONS",
                                    style = MaterialTheme.typography.labelSmall,
                                    letterSpacing = 1.4.sp,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = "You can add or edit articles, view analytics, advance orders, and resolve support tickets. Store-wide contact settings, sale broadcasts, and team role management are reserved for Owners.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Support Inbox for Owner
                if (tickets.isNotEmpty()) {
                    item {
                        Text(
                            text = "SUPPORT INBOX (${tickets.size})",
                            style = MaterialTheme.typography.labelMedium,
                            letterSpacing = 1.4.sp,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    items(tickets, key = { it.id }) { ticket ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${ticket.customerName} • ${ticket.category}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    TextButton(onClick = { onResolveTicket(ticket) }) {
                                        Text(
                                            text = if (ticket.status == "Resolved") "REOPEN" else "RESOLVE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (ticket.status == "Resolved") SageSuccess else MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                                Text(
                                    text = ticket.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                item {
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("owner_sign_out_button")
                    ) {
                        Text("SIGN OUT (${userEmail ?: "OWNER"})", style = MaterialTheme.typography.labelSmall)
                    }
                }

                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }

    if (isEditorOpen) {
        ProductEditorSheet(
            initial = editingProduct,
            onDismiss = { isEditorOpen = false },
            onSave = {
                onSaveProduct(it)
                isEditorOpen = false
            }
        )
    }

    productToDelete?.let { prod ->
        AlertDialog(
            onDismissRequest = { productToDelete = null },
            title = { Text("Remove Product?") },
            text = { Text("Delete \"${prod.name}\" from the Aurevo catalog?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteProduct(prod)
                        productToDelete = null
                    }
                ) {
                    Text("DELETE", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { productToDelete = null }) { Text("CANCEL") }
            }
        )
    }

    if (confirmLoadStreetwear) {
        AlertDialog(
            onDismissRequest = { confirmLoadStreetwear = false },
            title = { Text("Load Drop 04 Streetwear?") },
            text = { Text("This replaces all current catalog items with the 6 Drop 04 hoodies, cargo trousers, hoodie set, and heavy tee.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onReplaceCatalogWithStreetwear()
                        confirmLoadStreetwear = false
                    }
                ) {
                    Text("LOAD DROP")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmLoadStreetwear = false }) { Text("CANCEL") }
            }
        )
    }

    if (isAddStaffOpen) {
        AddStaffMemberSheet(
            onDismiss = { isAddStaffOpen = false },
            onSave = { email, name, role ->
                onSaveStaffMember(email, name, role)
                isAddStaffOpen = false
            }
        )
    }

    staffToRemove?.let { member ->
        RemoveStaffConfirmDialog(
            member = member,
            onDismiss = { staffToRemove = null },
            onConfirm = {
                onRemoveStaffMember(member)
                staffToRemove = null
            }
        )
    }
}

@Composable
private fun MetricCard(
    label: String,
    value: String,
    highlightError: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 1.2.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                fontFamily = EditorialSerifFamily,
                fontSize = 30.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (highlightError) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductEditorSheet(
    initial: ProductEntity?,
    onDismiss: () -> Unit,
    onSave: (ProductEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var sku by remember { mutableStateOf(initial?.sku ?: "AUR-NEW-${(10..99).random()}") }
    var category by remember { mutableStateOf(initial?.category?.takeIf { it in EditableCategories } ?: "Hoodies") }
    var priceText by remember { mutableStateOf(initial?.price?.toString() ?: "") }
    var salePriceText by remember { mutableStateOf(initial?.salePrice?.toString() ?: "") }
    var stockText by remember { mutableStateOf(initial?.stock?.toString() ?: "10") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var fabricNotes by remember { mutableStateOf(initial?.fabricNotes ?: "520GSM 100% Cotton Fleece • Cold wash inside out") }
    var imageKey by remember { mutableStateOf(initial?.imageKey ?: ProductImageCatalog.KEY_ATELIER) }
    var featured by remember { mutableStateOf(initial?.featured ?: false) }

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            imageKey = uri.toString()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    text = if (initial == null) "Add New Garment" else "Edit Garment",
                    fontFamily = EditorialSerifFamily,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AurevoProductImage(
                        imageKeyOrUri = imageKey,
                        contentDescription = "Selected product preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Outlined.PhotoLibrary, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("PICK PHOTO")
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ProductImageCatalog.presets) { preset ->
                        FilterChip(
                            selected = imageKey == preset.key,
                            onClick = { imageKey = preset.key },
                            label = { Text(preset.label, style = MaterialTheme.typography.labelSmall) },
                            shape = RoundedCornerShape(6.dp)
                        )
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Product Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sku,
                        onValueChange = { sku = it },
                        label = { Text("SKU") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = stockText,
                        onValueChange = { stockText = it },
                        label = { Text("Stock") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.7f)
                    )
                }
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(EditableCategories) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat, style = MaterialTheme.typography.labelSmall) },
                            shape = RoundedCornerShape(6.dp)
                        )
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text("Price ($) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = salePriceText,
                        onValueChange = { salePriceText = it },
                        label = { Text("Sale Price ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            item {
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                OutlinedTextField(
                    value = fabricNotes,
                    onValueChange = { fabricNotes = it },
                    label = { Text("Fabric & Care Notes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Featured on Storefront", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = featured, onCheckedChange = { featured = it })
                }
            }
            item {
                Button(
                    onClick = {
                        val priceVal = priceText.toDoubleOrNull() ?: return@Button
                        if (name.isBlank() || priceVal <= 0.0) return@Button
                        val saleVal = salePriceText.toDoubleOrNull()?.takeIf { it > 0.0 && it < priceVal }
                        val stockVal = stockText.toIntOrNull()?.coerceAtLeast(0) ?: 10
                        onSave(
                            ProductEntity(
                                id = initial?.id ?: "",
                                name = name.trim(),
                                sku = sku.trim().ifBlank { "AUR-001" },
                                category = category,
                                price = priceVal,
                                salePrice = saleVal,
                                description = description.trim().ifBlank { "Tailored minimalist Aurevo piece." },
                                fabricNotes = fabricNotes.trim(),
                                imageKey = imageKey,
                                colorsCsv = initial?.colorsCsv ?: "Obsidian,Charcoal,Bone",
                                sizesCsv = initial?.sizesCsv ?: "XS,S,M,L,XL",
                                stock = stockVal,
                                featured = featured,
                                createdAt = initial?.createdAt
                            )
                        )
                    },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(if (initial == null) "ADD TO CATALOG" else "SAVE CHANGES", letterSpacing = 1.sp)
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
