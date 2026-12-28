package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.StoreSettings
import com.example.data.SupportTicketEntity
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.SageSuccess
import com.example.ui.theme.WhatsAppEmerald
import com.example.util.Formatters
import com.example.util.WhatsAppHelper

private val SupportCategories = listOf("Order Issue", "Sizing & Fit", "Returns", "Bespoke")

private val AurevoFaqs = listOf(
    "How does WhatsApp order confirmation work?" to "As soon as you place an order, a preformatted summary containing your items, sizes, colors, and delivery address is prepared for our owner's WhatsApp number so our atelier can confirm dispatch immediately.",
    "How long does express shipping take?" to "Orders are packed within 24 hours and dispatched via DHL/FedEx Express. Delivery typically takes 2–4 business days. Shipping is complimentary on orders over $250.",
    "What is Aurevo's return & exchange policy?" to "Unworn pieces with original atelier tags may be exchanged or returned within 30 days of delivery. Contact our concierge on WhatsApp or submit a request below.",
    "How do the 3D Atelier templates help with fit?" to "Our interactive 3D Studio lets you tilt and rotate each silhouette, explore macro weave detail, and compare colorway tones under directional studio light before purchasing."
)

@Composable
fun SupportScreen(
    settings: StoreSettings,
    userEmail: String?,
    tickets: List<SupportTicketEntity>,
    onSubmitTicket: (category: String, orderRef: String, name: String, message: String) -> Unit,
    onSignOut: () -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var category by remember { mutableStateOf(SupportCategories.first()) }
    var orderRef by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var expandedFaq by remember { mutableStateOf<Int?>(0) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "CLIENT CONCIERGE",
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 1.8.sp,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = "Customer Support",
                    fontFamily = EditorialSerifFamily,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Direct line to our stylists and order specialists — reply within minutes on WhatsApp.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Direct WhatsApp Concierge Card
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.75.dp, WhatsAppEmerald.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "INSTANT WHATSAPP SUPPORT",
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 1.4.sp,
                        color = WhatsAppEmerald
                    )
                    Text(
                        text = "Speak directly with the Aurevo Atelier Owner",
                        fontFamily = EditorialSerifFamily,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "WhatsApp: ${settings.ownerWhatsApp} • Daily 9:00 AM – 9:00 PM",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            val opened = WhatsAppHelper.openWhatsApp(
                                context,
                                settings.ownerWhatsApp,
                                "Hello Aurevo Support! I need assistance with my order/collection inquiry."
                            )
                            onToast(
                                if (opened) "Opening WhatsApp Concierge..."
                                else "Support message copied to clipboard"
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WhatsAppEmerald,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("support_whatsapp_button")
                    ) {
                        Icon(Icons.Outlined.Chat, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("CHAT ON WHATSAPP", letterSpacing = 1.sp)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                val opened = WhatsAppHelper.openEmail(
                                    context,
                                    settings.supportEmail,
                                    "Aurevo Atelier Support Request"
                                )
                                if (!opened) onToast("Email copied: ${settings.supportEmail}")
                            },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Icon(Icons.Outlined.Email, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("EMAIL", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = {
                                val opened = WhatsAppHelper.openDialer(context, settings.supportPhone)
                                if (!opened) onToast("Phone copied: ${settings.supportPhone}")
                            },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Icon(Icons.Outlined.Call, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("CALL", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Support Ticket Form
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
                        text = "SUBMIT A SUPPORT TICKET",
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 1.4.sp,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SupportCategories) { item ->
                            FilterChip(
                                selected = category == item,
                                onClick = { category = item },
                                label = { Text(item, style = MaterialTheme.typography.labelSmall) },
                                shape = RoundedCornerShape(6.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Your Name *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = orderRef,
                        onValueChange = { orderRef = it },
                        label = { Text("Order Number (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text("How can we assist you? *") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            if (name.isBlank() || message.isBlank()) {
                                onToast("Please enter your name and message.")
                            } else {
                                onSubmitTicket(category, orderRef, name, message)
                                name = ""
                                orderRef = ""
                                message = ""
                            }
                        },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("submit_ticket_button")
                    ) {
                        Text("SEND REQUEST", letterSpacing = 1.sp)
                    }
                }
            }
        }

        if (tickets.isNotEmpty()) {
            item {
                Text(
                    text = "RECENT REQUESTS (${tickets.size})",
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 1.4.sp,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            items(tickets.take(4), key = { it.id }) { ticket ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${ticket.category} • ${ticket.customerName}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = ticket.status.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (ticket.status == "Resolved") SageSuccess else MaterialTheme.colorScheme.secondary
                            )
                        }
                        if (!ticket.orderReference.isNullOrBlank()) {
                            Text(
                                text = "Ref: ${ticket.orderReference}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = ticket.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = Formatters.dateTime(ticket.createdAtMillis),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }

        // FAQ Accordion
        item {
            Text(
                text = "FREQUENTLY ASKED QUESTIONS",
                style = MaterialTheme.typography.labelMedium,
                letterSpacing = 1.4.sp,
                color = MaterialTheme.colorScheme.secondary
            )
        }

        items(AurevoFaqs.size) { index ->
            val (q, a) = AurevoFaqs[index]
            val isOpen = expandedFaq == index
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expandedFaq = if (isOpen) null else index }
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = q,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = if (isOpen) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (isOpen) "Collapse" else "Expand",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    AnimatedVisibility(visible = isOpen) {
                        Text(
                            text = a,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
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
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SIGNED IN ACCOUNT",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = userEmail ?: "Google Account",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("support_sign_out_button")
                    ) {
                        Text("SIGN OUT", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
