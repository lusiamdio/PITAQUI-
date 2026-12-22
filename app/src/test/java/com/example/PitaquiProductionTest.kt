package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.DailyDishAvailability
import com.example.data.model.MenuItemEntity
import com.example.data.repository.AppRole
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
        assertEquals("4 500 Kz", formatCurrencyAmount(4500, CurrencyCode.AOA))
        assertEquals("\$1 250", formatCurrencyAmount(1250, CurrencyCode.USD))
        assertEquals("980 €", formatCurrencyAmount(980, CurrencyCode.EUR))
        assertEquals("R\$2 000", formatCurrencyAmount(2000, CurrencyCode.BRL))
        assertEquals("£750", formatCurrencyAmount(750, CurrencyCode.GBP))
        assertEquals(CurrencyCode.AOA, CurrencyCode.fromRaw("UNKNOWN"))
        assertEquals(CurrencyCode.USD, CurrencyCode.fromRaw("usd"))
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
