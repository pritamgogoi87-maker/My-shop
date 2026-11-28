package com.example.core

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

object CurrencyUtils {
  private val inrFormat: NumberFormat by lazy {
    NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply {
      maximumFractionDigits = 0
    }
  }

  private val inrDecimalFormat: NumberFormat by lazy {
    NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply {
      minimumFractionDigits = 2
      maximumFractionDigits = 2
    }
  }

  fun formatInr(amount: Double, showDecimals: Boolean = false): String {
    val safe = if (amount.isNaN() || amount.isInfinite()) 0.0 else amount
    return if (showDecimals) inrDecimalFormat.format(safe) else inrFormat.format(safe)
  }

  /** MyShop platform commission: 20%; Seller share: 80% before applicable deductions. */
  fun splitCommission(subtotal: Double, commissionPercent: Double = 20.0): Pair<Double, Double> {
    val rate = (commissionPercent / 100.0).coerceIn(0.0, 0.5)
    val commission = ((subtotal * rate) * 100.0).roundToInt() / 100.0
    val sellerShare = ((subtotal - commission) * 100.0).roundToInt() / 100.0
    return commission to sellerShare
  }
}

object ExternalIntents {
  const val ADMIN_WHATSAPP_DIGITS = "916000871696"
  const val ADMIN_WHATSAPP_DISPLAY = "+91 6000871696"

  fun openWhatsAppSupport(context: Context, message: String) {
    val encoded = Uri.encode(message)
    val uri = Uri.parse("https://wa.me/$ADMIN_WHATSAPP_DIGITS?text=$encoded")
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
      context.startActivity(intent)
    } catch (_: Exception) {
      Toast.makeText(
        context,
        "WhatsApp not installed. Support: $ADMIN_WHATSAPP_DISPLAY",
        Toast.LENGTH_LONG
      ).show()
    }
  }

  fun dialPhone(context: Context, phone: String) {
    val cleaned = phone.filter { it.isDigit() || it == '+' }
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleaned")).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
      context.startActivity(intent)
    } catch (_: Exception) {
      Toast.makeText(context, "Phone: $phone", Toast.LENGTH_SHORT).show()
    }
  }

  fun launchUpiIntent(context: Context, amount: Double, orderNumber: String): Boolean {
    val amtStr = String.format(Locale.US, "%.2f", amount)
    val uri = Uri.Builder()
      .scheme("upi")
      .authority("pay")
      .appendQueryParameter("pa", "myshopdhemaji@upi")
      .appendQueryParameter("pn", "MyShop Marketplace Dhemaji")
      .appendQueryParameter("tn", "Order $orderNumber")
      .appendQueryParameter("am", amtStr)
      .appendQueryParameter("cu", "INR")
      .build()
    val intent = Intent(Intent.ACTION_VIEW, uri)
    return try {
      context.startActivity(Intent.createChooser(intent, "Pay with UPI"))
      true
    } catch (_: Exception) {
      Toast.makeText(
        context,
        "No UPI app found on device. Order saved as awaiting payment verification.",
        Toast.LENGTH_LONG
      ).show()
      false
    }
  }
}
