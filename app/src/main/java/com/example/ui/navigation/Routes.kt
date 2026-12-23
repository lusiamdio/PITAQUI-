package com.example.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalDining
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalDining
import androidx.compose.material.icons.outlined.Person
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R

object PitaquiRoutes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val AUTH = "auth"
    const val HOME = "home"
    const val DISCOVER = "discover"
    const val DAILY_DISH = "daily_dish"
    const val RESERVATIONS = "reservations"
    const val PROFILE = "profile"
    const val RESTAURANT_DETAIL = "restaurant_detail/{restaurantId}"
    const val AI_ASSISTANT = "ai_assistant"
    const val NOTIFICATIONS = "notifications"
    const val BUSINESS_PORTAL = "business_portal"
    const val CORPORATE_PORTAL = "corporate_portal"
    const val ADMIN_DASHBOARD = "admin_dashboard"
    const val ARCHITECTURE_DOCS = "architecture_docs"
    const val LEGAL_DOCS = "legal_docs"
    const val ORDER_TRACKING = "order_tracking/{orderId}"
    const val RESTAURANT_ONBOARDING = "restaurant_onboarding"

    fun restaurantDetail(id: Long) = "restaurant_detail/$id"
    fun orderTracking(orderId: String) = "order_tracking/$orderId"
}

data class BottomNavDestination(
    val route: String,
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

val pitaquiBottomDestinations = listOf(
    BottomNavDestination(
        route = PitaquiRoutes.HOME,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home"
    ),
    BottomNavDestination(
        route = PitaquiRoutes.DISCOVER,
        labelRes = R.string.nav_discover,
        selectedIcon = Icons.Filled.Explore,
        unselectedIcon = Icons.Outlined.Explore,
        testTag = "nav_discover"
    ),
    BottomNavDestination(
        route = PitaquiRoutes.DAILY_DISH,
        labelRes = R.string.nav_daily,
        selectedIcon = Icons.Filled.LocalDining,
        unselectedIcon = Icons.Outlined.LocalDining,
        testTag = "nav_daily_dish"
    ),
    BottomNavDestination(
        route = PitaquiRoutes.RESERVATIONS,
        labelRes = R.string.nav_reservations,
        selectedIcon = Icons.Filled.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth,
        testTag = "nav_reservations"
    ),
    BottomNavDestination(
        route = PitaquiRoutes.PROFILE,
        labelRes = R.string.nav_profile,
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.Person,
        testTag = "nav_profile"
    )
)
