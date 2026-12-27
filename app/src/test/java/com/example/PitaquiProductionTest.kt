package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.DailyDishAvailability
import com.example.data.model.MenuItemEntity
import com.example.data.repository.AppRole
import com.example.data.model.CartItem
import com.example.data.model.FoodOrder
import com.example.data.model.FulfillmentType
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.PayoutMethod
import com.example.data.model.StorefrontTheme
import com.example.data.model.computeOrderTotals
import com.example.data.model.estimateEtaMinutes
import com.example.location.calculateDistanceKm
import com.example.util.CurrencyCode
import com.example.util.formatCurrencyAmount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PitaquiProductionTest {

    @Test
    fun `haversine distance between same point is zero`() {
        val dist = calculateDistanceKm(-8.8147, 13.2302, -8.8147, 13.2302)
        assertEquals(0.0, dist, 0.01)
    }

    @Test
    fun `haversine distance between Ingombota and Talatona is realistic`() {
        // Ingombota (-8.8147, 13.2302) to Talatona (-8.9185, 13.1840) is ~12.6 km straight line
        val dist = calculateDistanceKm(-8.8147, 13.2302, -8.9185, 13.1840)
        assertTrue("Expected distance between 10 and 15 km, got $dist", dist in 10.0..15.0)
    }

    @Test
    fun `daily dish computedAvailability handles stock and expiration`() {
        val base = MenuItemEntity(
            restaurantId = 1L,
            restaurantName = "Casa Luanda",
            category = "Pratos tradicionais",
            name = "Muamba de Galinha",
            description = "Tradicional angolana",
            priceKz = 4500,
            imageKey = "muamba",
            isDailyDish = true,
            dailyStock = 10
        )

        assertEquals(DailyDishAvailability.AVAILABLE, base.computedAvailability())
        assertEquals(DailyDishAvailability.LOW_STOCK, base.copy(dailyStock = 3).computedAvailability())
        assertEquals(DailyDishAvailability.SOLD_OUT, base.copy(dailyStock = 0).computedAvailability())
        assertEquals(DailyDishAvailability.SOLD_OUT, base.copy(isExpired = true).computedAvailability())
        assertEquals(DailyDishAvailability.SOLD_OUT, base.copy(isAvailable = false).computedAvailability())
    }

    @Test
    fun `AppRole fromRaw safely defaults unknown roles to CONSUMER`() {
        assertEquals(AppRole.ADMIN, AppRole.fromRaw("admin"))
        assertEquals(AppRole.BUSINESS, AppRole.fromRaw("BUSINESS"))
        assertEquals(AppRole.CORPORATE, AppRole.fromRaw("Corporate"))
        assertEquals(AppRole.CONSUMER, AppRole.fromRaw("SUPERUSER_INVALID"))
        assertEquals(AppRole.CONSUMER, AppRole.fromRaw(null))
        assertEquals(AppRole.CONSUMER, AppRole.fromRaw(""))
    }

    @Test
    fun `formatCurrencyAmount formats all supported global currencies`() {
        assertEquals("R450", formatCurrencyAmount(450, CurrencyCode.ZAR))
        assertEquals("1 200 MT", formatCurrencyAmount(1200, CurrencyCode.MZN))
        assertEquals("4 500 Kz", formatCurrencyAmount(4500, CurrencyCode.AOA))
        assertEquals("\$1 250", formatCurrencyAmount(1250, CurrencyCode.USD))
        assertEquals("980 €", formatCurrencyAmount(980, CurrencyCode.EUR))
        assertEquals("R\$2 000", formatCurrencyAmount(2000, CurrencyCode.BRL))
        assertEquals("£750", formatCurrencyAmount(750, CurrencyCode.GBP))
        assertEquals(CurrencyCode.ZAR, CurrencyCode.fromRaw("UNKNOWN"))
        assertEquals(CurrencyCode.AOA, CurrencyCode.fromRaw("AOA"))
        assertEquals(CurrencyCode.USD, CurrencyCode.fromRaw("usd"))
    }

    @Test
    fun `city catalogs include all major Mozambique, Angola, South Africa, and global cities with valid coordinates`() {
        val mz = com.example.util.MarketRegion.mozambiqueCities.map { it.label }
        val ao = com.example.util.MarketRegion.angolaCities.map { it.label }
        val gl = com.example.util.MarketRegion.globalCities.map { it.label }

        listOf("Maputo", "Matola", "Xai-Xai", "Inhambane", "Vilankulo", "Beira", "Chimoio", "Tete", "Quelimane", "Nampula", "Nacala", "Pemba", "Lichinga").forEach { city ->
            assertTrue("Missing Mozambique city: $city", mz.any { it.contains(city, ignoreCase = true) })
        }
        listOf("Luanda", "Benguela", "Lobito", "Huambo", "Lubango", "Cabinda", "Soyo", "Malanje", "Namibe", "Uíge", "Kuito", "Menongue", "Saurimo", "Dundo", "Ndalatando", "Sumbe", "Luena", "Ondjiva").forEach { city ->
            assertTrue("Missing Angola city: $city", ao.any { it.contains(city, ignoreCase = true) })
        }
        assertTrue("Expected global hubs", gl.isNotEmpty())
        com.example.util.MarketRegion.allCities.forEach { c ->
            assertTrue("Invalid lat for ${c.label}", c.latitude in -90.0..90.0)
            assertTrue("Invalid lng for ${c.label}", c.longitude in -180.0..180.0)
        }
        assertEquals(com.example.util.MarketRegion.ANGOLA, com.example.util.MarketRegion.fromCurrency(CurrencyCode.AOA))
        assertEquals(com.example.util.MarketRegion.MOZAMBIQUE, com.example.util.MarketRegion.fromCurrency(CurrencyCode.MZN))
        assertEquals(com.example.util.MarketRegion.SOUTH_AFRICA, com.example.util.MarketRegion.fromCurrency(CurrencyCode.ZAR))
    }

    @Test
    fun `order totals, ETA, and live delivery progress compute accurately`() {
        val dish = MenuItemEntity(
            id = 1L,
            restaurantId = 10L,
            restaurantName = "Bistro",
            category = "Main",
            name = "Grilled Salmon",
            description = "Fresh",
            priceKz = 5000,
            imageKey = "marisco"
        )
        val cart = listOf(CartItem(dish = dish, quantity = 2))
        val deliveryTotals = computeOrderTotals(cart, FulfillmentType.DELIVERY, 1200)
        assertEquals(2, deliveryTotals.itemCount)
        assertEquals(10000, deliveryTotals.subtotalKz)
        assertEquals(1200, deliveryTotals.deliveryFeeKz)
        assertEquals(11200, deliveryTotals.totalKz)

        val pickupTotals = computeOrderTotals(cart, FulfillmentType.PICKUP, 1200)
        assertEquals(0, pickupTotals.deliveryFeeKz)
        assertEquals(10000, pickupTotals.totalKz)

        assertEquals(OrderStatus.OUT_FOR_DELIVERY, OrderStatus.READY.nextAction(FulfillmentType.DELIVERY))
        assertEquals(OrderStatus.DELIVERED, OrderStatus.READY.nextAction(FulfillmentType.PICKUP))
        assertTrue(estimateEtaMinutes(4.2, 20) in 25..40)
        assertEquals(StorefrontTheme.LUXURY_DARK, StorefrontTheme.fromRaw("luxury_dark"))
        assertEquals(StorefrontTheme.CLASSIC, StorefrontTheme.fromRaw("INVALID_THEME"))
        assertEquals(listOf(PaymentMethod.MULTICAIXA_EXPRESS, PaymentMethod.CASH), PaymentMethod.parseCsv("MULTICAIXA_EXPRESS, CASH"))
        assertEquals(listOf(PaymentMethod.PAYFAST, PaymentMethod.EMOLA), PaymentMethod.parseCsv("PAYFAST, EMOLA"))
        assertEquals(PayoutMethod.MULTICAIXA_EXPRESS, PayoutMethod.fromRaw("MULTICAIXA_EXPRESS"))

        val order = FoodOrder(
            id = "o1",
            userId = "u1",
            orderCode = "ORD-1111",
            restaurantId = 10L,
            restaurantOwnerUid = "owner1",
            restaurantName = "Bistro",
            customerName = "Guest",
            customerPhone = "+258840000000",
            fulfillmentType = FulfillmentType.DELIVERY,
            restaurantLat = -25.90,
            restaurantLng = 32.57,
            deliveryLat = -26.00,
            deliveryLng = 32.57,
            courierLat = -25.95,
            courierLng = 32.57,
            itemsSummary = "2x Grilled Prawns",
            itemCount = 2,
            subtotalKz = 1000,
            deliveryFeeKz = 120,
            totalKz = 1120,
            paymentMethod = PaymentMethod.MPESA,
            paymentStatus = PaymentStatus.PAID,
            orderStatus = OrderStatus.OUT_FOR_DELIVERY
        )
        assertTrue("Expected courier halfway progress ~0.5, got ${order.deliveryProgress()}", order.deliveryProgress() in 0.45f..0.55f)
        assertTrue((order.remainingDistanceKm() ?: 0.0) in 5.0..6.0)
    }

    @Test
    fun `app metadata and firestore config resources are valid`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("PITAQUI", context.getString(R.string.app_name))
        assertEquals("Home", context.getString(R.string.nav_home))
        val dbId = context.getString(R.string.firestore_database_id)
        assertTrue("Expected named firestore_database_id", dbId.isNotBlank() && dbId != "(default)")
    }
}
