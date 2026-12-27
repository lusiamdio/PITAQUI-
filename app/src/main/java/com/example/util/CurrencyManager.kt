package com.example.util

import androidx.compose.runtime.staticCompositionLocalOf

enum class CurrencyCode(
    val symbol: String,
    val displayName: String,
    val suffix: Boolean
) {
    ZAR("R", "South African Rand (ZAR)", suffix = false),
    MZN("MT", "Mozambican Metical (MZN)", suffix = true),
    AOA("Kz", "Angolan Kwanza (AOA)", suffix = true),
    USD("$", "US Dollar (USD)", suffix = false),
    EUR("€", "Euro (EUR)", suffix = true),
    GBP("£", "Pound (GBP)", suffix = false),
    BRL("R$", "Real (BRL)", suffix = false);

    companion object {
        fun fromRaw(raw: String?): CurrencyCode {
            val code = raw?.trim()?.uppercase().orEmpty()
            return entries.firstOrNull { it.name.equals(code, ignoreCase = true) } ?: ZAR
        }
    }
}

val LocalAppCurrency = staticCompositionLocalOf { CurrencyCode.ZAR }

fun formatCurrencyAmount(amount: Int, currency: CurrencyCode = CurrencyCode.ZAR): String {
    val negative = amount < 0
    val raw = kotlin.math.abs(amount).toString()
    val sb = StringBuilder()
    var count = 0
    for (i in raw.length - 1 downTo 0) {
        if (count > 0 && count % 3 == 0) sb.append(' ')
        sb.append(raw[i])
        count++
    }
    val formatted = sb.reverse().toString()
    val prefix = if (negative) "-" else ""
    return if (currency.suffix) {
        "$prefix$formatted ${currency.symbol}"
    } else {
        "$prefix${currency.symbol}$formatted"
    }
}
