package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.CartItemEntity
import com.example.data.ProductEntity

object WhatsAppHelper {

    fun sanitizePhoneDigits(phone: String): String =
        phone.filter { it.isDigit() }

    fun formatOrderMessage(
        orderNumber: String,
        customerName: String,
        customerPhone: String,
        customerEmail: String,
        shippingAddress: String,
        city: String,
        paymentMethod: String,
        items: List<CartItemEntity>,
        subtotal: Double,
        discount: Double,
        shipping: Double,
        total: Double
    ): String = buildString {
        appendLine("✨ *NEW AUREVO ORDER — #$orderNumber*")
        appendLine("━━━━━━━━━━━━━━━━━━")
        appendLine("*Items:*")
        items.forEach { item ->
            appendLine(
                "• ${item.quantity}× ${item.productName} (${item.selectedSize}, ${item.selectedColor}) — ${
                    Formatters.currency(item.unitPrice * item.quantity)
                }"
            )
        }
        appendLine("━━━━━━━━━━━━━━━━━━")
        appendLine("Subtotal: ${Formatters.currency(subtotal)}")
        if (discount > 0.0) {
            appendLine("Promo Discount: -${Formatters.currency(discount)}")
        }
        appendLine("Shipping: ${if (shipping == 0.0) "Complimentary" else Formatters.currency(shipping)}")
        appendLine("*Total: ${Formatters.currency(total)}*")
        appendLine("Payment: $paymentMethod")
        appendLine("━━━━━━━━━━━━━━━━━━")
        appendLine("*Customer Details:*")
        appendLine("Name: $customerName")
        appendLine("Phone: $customerPhone")
        if (customerEmail.isNotBlank()) appendLine("Email: $customerEmail")
        appendLine("Address: $shippingAddress, $city")
        appendLine("")
        append("Please confirm dispatch timeline. Thank you — Aurevo Atelier.")
    }

    fun formatProductInquiry(product: ProductEntity, color: String, size: String): String =
        "Hello Aurevo Atelier! I'd like to inquire about *${product.name}* (SKU: ${product.sku}), Color: $color, Size: $size — ${
            Formatters.currency(product.effectivePrice)
        }."

    /**
     * Opens WhatsApp with prefilled message to the owner number.
     * Returns true if an activity handled the intent, or false (copying message as fallback).
     */
    fun openWhatsApp(context: Context, phoneNumber: String, message: String): Boolean {
        val digits = sanitizePhoneDigits(phoneNumber)
        val encoded = Uri.encode(message)
        val url = "https://wa.me/$digits?text=$encoded"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            copyToClipboard(context, "Aurevo WhatsApp Order", message)
            false
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun openEmail(context: Context, email: String, subject: String, body: String = ""): Boolean {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:${Uri.encode(email)}?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            copyToClipboard(context, "Aurevo Email", email)
            false
        }
    }

    fun openDialer(context: Context, phone: String): Boolean {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${phone.filter { it.isDigit() || it == '+' }}")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            copyToClipboard(context, "Aurevo Phone", phone)
            false
        }
    }
}
