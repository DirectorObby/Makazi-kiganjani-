package com.example.core

import java.util.UUID

object SelcomPaymentConfig {
    // Public verified platform administrator email (enforced in firestore.rules with email_verified == true)
    const val BOOTSTRAP_ADMIN_EMAIL = "obbyitmasters@gmail.com"
    const val PROVIDER_NAME = "SELCOM"

    // Public list of Selcom checkout channels in Tanzania
    val CHANNELS = listOf(
        "MPESA" to "M-Pesa",
        "TIGOPESA" to "Mixx by Yas (Tigo Pesa)",
        "AIRTELMONEY" to "Airtel Money",
        "HALOPESA" to "HaloPesa",
        "CARD" to "Benki / Kadi (Visa/MC)"
    )

    // Generates a unique transaction reference to prevent duplicate payment processing
    fun generateReference(prefix: String = "MK"): String {
        val short = UUID.randomUUID().toString().replace("-", "").take(10).uppercase()
        return "$prefix-$short"
    }

    fun normalizeTzPhone(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return when {
            digits.startsWith("255") && digits.length >= 12 -> digits.take(12)
            digits.startsWith("0") && digits.length >= 10 -> "255" + digits.drop(1).take(9)
            else -> digits
        }
    }

    fun isValidTzPhone(raw: String): Boolean {
        val norm = normalizeTzPhone(raw)
        return norm.startsWith("255") && norm.length == 12
    }
}
