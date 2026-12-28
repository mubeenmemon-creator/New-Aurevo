package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.CartItemEntity
import com.example.data.OrderEntity
import com.example.ui.components.AurevoProductImage
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.SageSuccess
import com.example.ui.theme.WhatsAppEmerald
import com.example.util.Formatters
import com.example.util.WhatsAppHelper

private enum class CartStep { BAG, CHECKOUT, CONFIRMED }

@Composable
fun CartCheckoutScreen(
    cartItems: List<CartItemEntity>,
    ownerWhatsApp: String,
    lastPlacedOrder: OrderEntity?,
    onBack: () -> Unit,
    onUpdateQuantity: (CartItemEntity, Int) -> Unit,
    onRemoveItem: (CartItemEntity) -> Unit,
    onPlaceOrder: (
        name: String,
        phone: String,
        email: String,
        address: String,
        city: String,
        paymentMethod: String,
        promoApplied: Boolean,
        sendWhatsApp: Boolean
    ) -> Unit,
    onGoToOrders: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var step by remember { mutableStateOf(if (lastPlacedOrder != null) CartStep.CONFIRMED else CartStep.BAG) }
    var promoCode by remember { mutableStateOf("") }
    var promoApplied by remember { mutableStateOf(false) }

    // Checkout form
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var customerEmail by remember { mutableStateOf("") }
    var shippingAddress by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf("Card •••• 4242 (Demo)") }
    var sendWhatsAppImmediately by remember { mutableStateOf(true) }
    var formError by remember { mutableStateOf<String?>(null) }

    val effectiveStep = if (lastPlacedOrder != null) CartStep.CONFIRMED else step

    BackHandler {
        when (effectiveStep) {
            CartStep.CHECKOUT -> step = CartStep.BAG
            else -> onBack()
        }
    }

    val subtotal = cartItems.sumOf { it.unitPrice * it.quantity }
    val discount = if (promoApplied) subtotal * 0.15 else 0.0
    val shipping = if (cartItems.isEmpty() || (subtotal - discount) >= 250.0) 0.0 else 18.0
    val total = (subtotal - discount) + shipping

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (effectiveStep == CartStep.CHECKOUT) step = CartStep.BAG else onBack()
                    },
                    modifier = Modifier.testTag("cart_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Text(
                    text = when (effectiveStep) {
                        CartStep.BAG -> "Shopping Bag (${cartItems.sumOf { it.quantity }})"
                        CartStep.CHECKOUT -> "Secure Checkout"
                        CartStep.CONFIRMED -> "Order Confirmed"
                    },
                    fontFamily = EditorialSerifFamily,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    ) { innerPadding ->
        when (effectiveStep) {
            CartStep.CONFIRMED -> {
                val order = lastPlacedOrder
                if (order != null) {
                    OrderConfirmedView(
                        order = order,
                        ownerWhatsApp = ownerWhatsApp,
                        onSendWhatsApp = {
                            val opened = WhatsAppHelper.openWhatsApp(context, ownerWhatsApp, order.whatsAppMessage)
                            onToast(
                                if (opened) "Opening WhatsApp with order #${order.orderNumber}"
                                else "Order message copied — paste in WhatsApp"
                            )
                        },
                        onCopyMessage = {
                            WhatsAppHelper.copyToClipboard(context, "Aurevo Order", order.whatsAppMessage)
                            onToast("WhatsApp order message copied")
                        },
                        onTrackOrder = onGoToOrders,
                        onContinueShopping = onBack,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }

            CartStep.BAG -> {
                if (cartItems.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ShoppingBag,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(56.dp)
                            )
                            Text(
                                text = "Your bag is empty",
                                fontFamily = EditorialSerifFamily,
                                fontSize = 26.sp,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Explore our latest AW26 arrivals or rotate silhouettes in the 3D Studio.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = onBack,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("BROWSE COLLECTION", letterSpacing = 1.2.sp)
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(cartItems, key = { it.id }) { item ->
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
                                        imageKeyOrUri = item.imageKey,
                                        contentDescription = item.productName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(84.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = item.productName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${item.selectedColor} • Size ${item.selectedSize}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = Formatters.currency(item.unitPrice * item.quantity),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = { onUpdateQuantity(item, item.quantity - 1) },
                                                modifier = Modifier.testTag("qty_minus_${item.id}")
                                            ) {
                                                Icon(Icons.Outlined.Remove, "Decrease quantity", modifier = Modifier.size(18.dp))
                                            }
                                            Text(
                                                text = item.quantity.toString(),
                                                style = MaterialTheme.typography.titleSmall,
                                                modifier = Modifier.padding(horizontal = 4.dp)
                                            )
                                            IconButton(
                                                onClick = { onUpdateQuantity(item, item.quantity + 1) },
                                                modifier = Modifier.testTag("qty_plus_${item.id}")
                                            ) {
                                                Icon(Icons.Outlined.Add, "Increase quantity", modifier = Modifier.size(18.dp))
                                            }
                                            Spacer(modifier = Modifier.weight(1f))
                                            IconButton(onClick = { onRemoveItem(item) }) {
                                                Icon(
                                                    Icons.Outlined.DeleteOutline,
                                                    "Remove item",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Promo Code Card
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = promoCode,
                                    onValueChange = { promoCode = it },
                                    label = { Text("Promo code (try AUREVO15)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        if (promoCode.trim().equals("AUREVO15", ignoreCase = true)) {
                                            promoApplied = true
                                            onToast("15% private sale discount applied!")
                                        } else {
                                            promoApplied = false
                                            onToast("Invalid code. Try AUREVO15.")
                                        }
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(54.dp)
                                ) {
                                    Text("APPLY")
                                }
                            }
                        }

                        // Summary Card
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SummaryLine("Subtotal", Formatters.currency(subtotal))
                                    if (promoApplied) {
                                        SummaryLine(
                                            "Discount (AUREVO15)",
                                            "-${Formatters.currency(discount)}",
                                            valueColor = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    SummaryLine(
                                        "Shipping",
                                        if (shipping == 0.0) "Complimentary" else Formatters.currency(shipping)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(0.75.dp)
                                            .background(MaterialTheme.colorScheme.outlineVariant)
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "TOTAL",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = Formatters.currency(total),
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Button(
                                onClick = { step = CartStep.CHECKOUT },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("proceed_checkout_button")
                            ) {
                                Icon(Icons.Outlined.Lock, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("PROCEED TO SECURE CHECKOUT", letterSpacing = 1.sp)
                            }
                        }
                    }
                }
            }

            CartStep.CHECKOUT -> {
                val paymentOptions = listOf(
                    "Card •••• 4242 (Demo)",
                    "Bank Transfer",
                    "Cash on Delivery"
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Chat,
                                    contentDescription = null,
                                    tint = WhatsAppEmerald,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Order details are sent directly to owner WhatsApp ($ownerWhatsApp) upon confirmation.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = customerName,
                            onValueChange = { customerName = it; formError = null },
                            label = { Text("Full Name *") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_name_input")
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = customerPhone,
                            onValueChange = { customerPhone = it; formError = null },
                            label = { Text("Phone / WhatsApp Number *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_phone_input")
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = customerEmail,
                            onValueChange = { customerEmail = it },
                            label = { Text("Email (for receipt)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = shippingAddress,
                            onValueChange = { shippingAddress = it; formError = null },
                            label = { Text("Street Shipping Address *") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_address_input")
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = city,
                            onValueChange = { city = it; formError = null },
                            label = { Text("City & Postal Code *") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_city_input")
                        )
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "PAYMENT METHOD",
                                    style = MaterialTheme.typography.labelSmall,
                                    letterSpacing = 1.4.sp,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                paymentOptions.forEach { option ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = paymentMethod == option,
                                            onClick = { paymentMethod = option }
                                        )
                                        Text(
                                            text = option,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }
                                Text(
                                    text = "Encrypted local order preview — no live card is charged.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Send Order on WhatsApp",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Launch owner WhatsApp chat with full order summary",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = sendWhatsAppImmediately,
                                    onCheckedChange = { sendWhatsAppImmediately = it }
                                )
                            }
                        }
                    }

                    if (formError != null) {
                        item {
                            Text(
                                text = formError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    item {
                        Button(
                            onClick = {
                                if (customerName.isBlank() || customerPhone.isBlank() ||
                                    shippingAddress.isBlank() || city.isBlank()
                                ) {
                                    formError = "Please complete all required shipping fields."
                                } else {
                                    onPlaceOrder(
                                        customerName,
                                        customerPhone,
                                        customerEmail,
                                        shippingAddress,
                                        city,
                                        paymentMethod,
                                        promoApplied,
                                        sendWhatsAppImmediately
                                    )
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("confirm_order_button")
                        ) {
                            Icon(Icons.Outlined.Lock, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "PLACE ORDER • ${Formatters.currency(total)}",
                                letterSpacing = 1.sp
                            )
                        }
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun OrderConfirmedView(
    order: OrderEntity,
    ownerWhatsApp: String,
    onSendWhatsApp: () -> Unit,
    onCopyMessage: () -> Unit,
    onTrackOrder: () -> Unit,
    onContinueShopping: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = CircleShape,
                color = SageSuccess.copy(alpha = 0.16f),
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = "Order confirmed",
                        tint = SageSuccess,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }
        }

        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "ORDER #${order.orderNumber}",
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 2.sp,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = "Thank you, ${order.customerName}",
                    fontFamily = EditorialSerifFamily,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Tracking ${order.trackingNumber} • Total ${Formatters.currency(order.totalAmount)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "WHATSAPP MESSAGE TO OWNER ($ownerWhatsApp)",
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 1.2.sp,
                        color = WhatsAppEmerald
                    )
                    Text(
                        text = order.whatsAppMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        item {
            Button(
                onClick = onSendWhatsApp,
                colors = ButtonDefaults.buttonColors(
                    containerColor = WhatsAppEmerald,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirmed_send_whatsapp_button")
            ) {
                Icon(Icons.Outlined.Chat, null, modifier = Modifier.size(19.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("SEND ORDER TO OWNER ON WHATSAPP", letterSpacing = 0.8.sp)
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onCopyMessage,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Outlined.ContentCopy, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("COPY")
                }
                OutlinedButton(
                    onClick = onTrackOrder,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("confirmed_track_order_button")
                ) {
                    Text("TRACK ORDER")
                }
            }
        }

        item {
            Button(
                onClick = onContinueShopping,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("CONTINUE SHOPPING", letterSpacing = 1.sp)
            }
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String, valueColor: Color = MaterialTheme.colorScheme.onSurface) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = valueColor
        )
    }
}
