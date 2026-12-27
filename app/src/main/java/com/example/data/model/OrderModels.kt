package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.location.calculateDistanceKm
import kotlin.math.roundToInt

enum class StorefrontTheme(
    val displayName: String,
    val description: String,
    val defaultAccentHex: String,
    val heroTintHex: Long,
    val surfaceTintHex: Long,
    val isDarkHero: Boolean
) {
    CLASSIC(
        displayName = "Classic Warm",
        description = "Clean editorial layout with warm hospitality accents",
        defaultAccentHex = "#FF6B2C",
        heroTintHex = 0xFF1A1614,
        surfaceTintHex = 0xFFFFFFFF,
        isDarkHero = true
    ),
    LUXURY_DARK(
        displayName = "Luxury Dark",
        description = "Obsidian gallery header with metallic gold accents",
        defaultAccentHex = "#D4AF37",
        heroTintHex = 0xFF0E0D0B,
        surfaceTintHex = 0xFF161513,
        isDarkHero = true
    ),
    COASTAL(
        displayName = "Coastal Fresh",
        description = "Oceanic slate & teal styling for seafood & grill venues",
        defaultAccentHex = "#0EA5A4",
        heroTintHex = 0xFF0B2530,
        surfaceTintHex = 0xFFF4FBFA,
        isDarkHero = true
    ),
    EDITORIAL(
        displayName = "Editorial Bistro",
        description = "High-contrast magazine framing for chef-driven menus",
        defaultAccentHex = "#C2410C",
        heroTintHex = 0xFF231917,
        surfaceTintHex = 0xFFFFFBF7,
        isDarkHero = true
    ),
    BISTRO_GOLD(
        displayName = "Midnight Velvet",
        description = "Deep emerald & brass palette for lounge & fine dining",
        defaultAccentHex = "#C89B3C",
        heroTintHex = 0xFF0C241E,
        surfaceTintHex = 0xFFF7FBF9,
        isDarkHero = true
    );

    companion object {
        fun fromRaw(raw: String?): StorefrontTheme =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CLASSIC
    }
}

fun parseHexColor(hex: String?, fallback: Color): Color {
    val clean = hex?.trim().orEmpty()
    if (!Regex("^#[0-9A-Fa-f]{6}$").matches(clean)) return fallback
    return try {
        Color(android.graphics.Color.parseColor(clean))
    } catch (_: Exception) {
        fallback
    }
}

enum class FulfillmentType(val label: String) {
    DELIVERY("Delivery"),
    PICKUP("Pickup"),
    DINE_IN("Dine-In");

    companion object {
        fun fromRaw(raw: String?): FulfillmentType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DELIVERY
    }
}

enum class PaymentMethod(val label: String, val shortLabel: String) {
    PAYFAST("PayFast (SA EFT / Card)", "PayFast"),
    OZOW("Ozow Instant EFT (SA)", "Ozow"),
    SNAPSCAN("SnapScan / Zapper QR (SA)", "SnapScan"),
    MPESA("M-Pesa Mozambique (+258)", "M-Pesa"),
    EMOLA("e-Mola Mozambique (+258)", "e-Mola"),
    PONTO24("Ponto24 / SIMOrede (MZ)", "Ponto24"),
    BANK_REFERENCE("EFT / Bank Reference", "EFT / Ref"),
    CARD("Card Payment (Visa / Mastercard)", "Card"),
    CASH("Cash on Delivery / Pickup", "Cash");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod {
            val clean = raw?.trim()?.uppercase().orEmpty()
            return when (clean) {
                "MULTICAIXA_EXPRESS" -> MPESA
                else -> entries.firstOrNull { it.name.equals(clean, ignoreCase = true) } ?: PAYFAST
            }
        }

        fun parseCsv(csv: String?): List<PaymentMethod> {
            if (csv.isNullOrBlank()) return entries.toList()
            val parsed = csv.split(",")
                .mapNotNull { raw ->
                    val token = raw.trim().uppercase()
                    if (token == "MULTICAIXA_EXPRESS") MPESA
                    else entries.firstOrNull { it.name.equals(token, ignoreCase = true) }
                }
                .distinct()
            return parsed.ifEmpty { entries.toList() }
        }
    }
}

enum class PaymentStatus(val label: String) {
    PENDING("Pending payment"),
    AWAITING_CONFIRMATION("Awaiting confirmation"),
    PAID("Paid & verified"),
    REFUNDED("Refunded");

    companion object {
        fun fromRaw(raw: String?): PaymentStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class OrderStatus(val label: String, val stepIndex: Int) {
    PLACED("Order placed", 0),
    ACCEPTED("Accepted", 1),
    PREPARING("Preparing", 2),
    READY("Ready", 3),
    OUT_FOR_DELIVERY("On the way", 4),
    DELIVERED("Delivered", 5),
    CANCELLED("Cancelled", -1);

    fun nextAction(fulfillment: FulfillmentType): OrderStatus? = when (this) {
        PLACED -> ACCEPTED
        ACCEPTED -> PREPARING
        PREPARING -> READY
        READY -> if (fulfillment == FulfillmentType.DELIVERY) OUT_FOR_DELIVERY else DELIVERED
        OUT_FOR_DELIVERY -> DELIVERED
        DELIVERED, CANCELLED -> null
    }

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PLACED
    }
}

data class CartItem(
    val dish: MenuItemEntity,
    val quantity: Int
)

data class OrderTotals(
    val itemCount: Int,
    val subtotalKz: Int,
    val deliveryFeeKz: Int,
    val totalKz: Int
)

fun computeOrderTotals(
    items: Collection<CartItem>,
    fulfillmentType: FulfillmentType,
    configuredDeliveryFeeKz: Int
): OrderTotals {
    val active = items.filter { it.quantity > 0 }
    val count = active.sumOf { it.quantity }
    val subtotal = active.sumOf { it.dish.priceKz.coerceAtLeast(0) * it.quantity }
    val fee = if (fulfillmentType == FulfillmentType.DELIVERY && count > 0) {
        configuredDeliveryFeeKz.coerceAtLeast(0)
    } else {
        0
    }
    return OrderTotals(
        itemCount = count,
        subtotalKz = subtotal,
        deliveryFeeKz = fee,
        totalKz = subtotal + fee
    )
}

fun buildItemsSummary(items: Collection<CartItem>): String =
    items.filter { it.quantity > 0 }
        .joinToString(" • ") { "${it.quantity}x ${it.dish.name}" }
        .take(1000)

data class FoodOrder(
    val id: String,
    val userId: String,
    val orderCode: String,
    val restaurantId: Long,
    val restaurantOwnerUid: String,
    val restaurantName: String,
    val customerName: String,
    val customerPhone: String,
    val fulfillmentType: FulfillmentType,
    val deliveryAddress: String = "",
    val deliveryLat: Double? = null,
    val deliveryLng: Double? = null,
    val restaurantLat: Double? = null,
    val restaurantLng: Double? = null,
    val itemsSummary: String,
    val itemCount: Int,
    val subtotalKz: Int,
    val deliveryFeeKz: Int,
    val totalKz: Int,
    val paymentMethod: PaymentMethod,
    val paymentStatus: PaymentStatus,
    val paymentReference: String = "",
    val orderStatus: OrderStatus,
    val courierName: String = "",
    val courierPhone: String = "",
    val courierLat: Double? = null,
    val courierLng: Double? = null,
    val etaMinutes: Int = 30,
    val notes: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    /**
     * Returns progress from 0f (restaurant) to 1f (customer destination) using live courier GPS
     * when available, otherwise falling back cleanly to the current fulfillment step.
     */
    fun deliveryProgress(): Float {
        if (orderStatus == OrderStatus.DELIVERED) return 1f
        if (orderStatus == OrderStatus.CANCELLED) return 0f
        if (courierLat != null && courierLng != null &&
            restaurantLat != null && restaurantLng != null &&
            deliveryLat != null && deliveryLng != null
        ) {
            val totalKm = calculateDistanceKm(restaurantLat, restaurantLng, deliveryLat, deliveryLng)
            if (totalKm > 0.05) {
                val remainingKm = calculateDistanceKm(courierLat, courierLng, deliveryLat, deliveryLng)
                return (1.0 - (remainingKm / totalKm)).toFloat().coerceIn(0.05f, 0.98f)
            }
        }
        return when (orderStatus) {
            OrderStatus.PLACED -> 0.08f
            OrderStatus.ACCEPTED -> 0.22f
            OrderStatus.PREPARING -> 0.42f
            OrderStatus.READY -> 0.58f
            OrderStatus.OUT_FOR_DELIVERY -> 0.78f
            OrderStatus.DELIVERED -> 1f
            OrderStatus.CANCELLED -> 0f
        }
    }

    fun remainingDistanceKm(): Double? {
        val cLat = courierLat ?: return null
        val cLng = courierLng ?: return null
        val dLat = deliveryLat ?: return null
        val dLng = deliveryLng ?: return null
        return calculateDistanceKm(cLat, cLng, dLat, dLng)
    }
}

fun estimateEtaMinutes(distanceKm: Double?, basePrepMinutes: Int = 20): Int {
    if (distanceKm == null || distanceKm <= 0.0) return basePrepMinutes.coerceIn(5, 180)
    val travelMins = (distanceKm / 0.42).roundToInt() // ~25 km/h urban average
    return (basePrepMinutes + travelMins).coerceIn(5, 180)
}
