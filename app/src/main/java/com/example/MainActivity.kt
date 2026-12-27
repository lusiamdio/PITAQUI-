package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.model.ReservationStatus
import com.example.firebase.attemptAutoSignIn
import com.example.firebase.configureAppCheck
import com.example.firebase.signOutFirebase
import com.example.ui.layout.LocalWindowSizeClass
import com.example.ui.layout.PitaquiWindowSize
import com.example.ui.navigation.PitaquiRoutes
import com.example.ui.navigation.pitaquiBottomDestinations
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.ArchitectureDocsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BusinessPortalScreen
import com.example.ui.screens.CorporatePortalScreen
import com.example.ui.screens.DailyDishScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LegalDocsScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.OrderTrackingScreen
import com.example.data.repository.AppRole
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReservationsScreen
import com.example.ui.screens.RestaurantDetailScreen
import com.example.ui.screens.RestaurantOnboardingScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.LocalPitaquiColors
import com.example.ui.theme.PitaquiTheme
import com.example.ui.viewmodel.PitaquiViewModel
import com.example.util.AppLanguage
import com.example.util.CurrencyCode
import com.example.util.LocalAppCurrency
import com.example.util.LocalAppLanguage
import com.example.util.withAppLanguage
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // REQUIRED: Configure App Check with launch intent before setContent, ViewModels, or Firebase calls
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            PitaquiApp()
        }
    }
}

@Composable
fun PitaquiApp(viewModel: PitaquiViewModel = viewModel()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val currentRole by viewModel.currentRole.collectAsStateWithLifecycle()
    val isCloudSignedIn by viewModel.isCloudSignedIn.collectAsStateWithLifecycle()
    val currentCloudUid by viewModel.currentCloudUid.collectAsStateWithLifecycle()
    val restaurants by viewModel.restaurants.collectAsStateWithLifecycle()
    val menuItems by viewModel.menuItems.collectAsStateWithLifecycle()
    val reservations by viewModel.reservations.collectAsStateWithLifecycle()
    val promotions by viewModel.promotions.collectAsStateWithLifecycle()
    val reviews by viewModel.reviews.collectAsStateWithLifecycle()
    val dishReviews by viewModel.dishReviews.collectAsStateWithLifecycle()
    val restaurantPayouts by viewModel.restaurantPayouts.collectAsStateWithLifecycle()
    val allPayoutsForAdmin by viewModel.allPayoutsForAdmin.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val likedRestaurantIds by viewModel.likedRestaurantIds.collectAsStateWithLifecycle()
    val likedDishIds by viewModel.likedDishIds.collectAsStateWithLifecycle()
    val recommendedDishIds by viewModel.recommendedDishIds.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val corporateRequests by viewModel.corporateRequests.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val subscriptionConfigs by viewModel.subscriptionConfigs.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val compareDishIds by viewModel.compareDishIds.collectAsStateWithLifecycle()
    val selectedDishPhotoUri by viewModel.selectedDishPhotoUri.collectAsStateWithLifecycle()
    val aiMode by viewModel.aiMode.collectAsStateWithLifecycle()
    val aiMessages by viewModel.aiMessages.collectAsStateWithLifecycle()
    val aiMapsMessages by viewModel.aiMapsMessages.collectAsStateWithLifecycle()
    val loadedDocument by viewModel.loadedDocument.collectAsStateWithLifecycle()
    val documentAnalysis by viewModel.documentAnalysis.collectAsStateWithLifecycle()
    val aiDocMessages by viewModel.aiDocMessages.collectAsStateWithLifecycle()
    val aiLoading by viewModel.aiLoading.collectAsStateWithLifecycle()
    val aiError by viewModel.aiError.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val activeAdminRole by viewModel.activeAdminRole.collectAsStateWithLifecycle()
    val cloudUsers by viewModel.cloudUsers.collectAsStateWithLifecycle()
    val customerOrders by viewModel.customerOrders.collectAsStateWithLifecycle()
    val restaurantOrders by viewModel.restaurantOrders.collectAsStateWithLifecycle()
    val incomingReservations by viewModel.incomingReservations.collectAsStateWithLifecycle()
    val cartRestaurantId by viewModel.cartRestaurantId.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val backendHealth by viewModel.backendHealth.collectAsStateWithLifecycle()
    val backendHealthError by viewModel.backendHealthError.collectAsStateWithLifecycle()
    val pendingCheckoutUrls by viewModel.pendingCheckoutUrls.collectAsStateWithLifecycle()
    val customerCloudReservations by viewModel.customerCloudReservations.collectAsStateWithLifecycle()

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* handled gracefully by PitaquiNotificationHelper permission check */ }

    LaunchedEffect(isCloudSignedIn) {
        com.example.util.PitaquiNotificationHelper.ensureChannels(context)
        if (isCloudSignedIn &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !com.example.util.PitaquiNotificationHelper.hasNotificationPermission(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Track real-time Firestore order & reservation transitions to emit Android notifications
    var seenOrderStatuses by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var ordersInitialized by remember { mutableStateOf(false) }
    LaunchedEffect(customerOrders) {
        if (!ordersInitialized) {
            if (customerOrders.isNotEmpty()) {
                seenOrderStatuses = customerOrders.associate { it.id to "${it.orderStatus.name}|${it.paymentStatus.name}" }
                ordersInitialized = true
            }
            return@LaunchedEffect
        }
        val next = mutableMapOf<String, String>()
        customerOrders.forEach { ord ->
            val key = "${ord.orderStatus.name}|${ord.paymentStatus.name}"
            next[ord.id] = key
            val prev = seenOrderStatuses[ord.id]
            if (prev != null && prev != key) {
                com.example.util.PitaquiNotificationHelper.notifyOrderUpdate(
                    context = context,
                    orderId = ord.id,
                    title = "${ord.orderCode} • ${ord.restaurantName}",
                    message = "Status: ${ord.orderStatus.label} • Payment: ${ord.paymentStatus.label}"
                )
            }
        }
        seenOrderStatuses = next
    }

    var seenReservationStatuses by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var reservationsInitialized by remember { mutableStateOf(false) }
    LaunchedEffect(customerCloudReservations) {
        if (!reservationsInitialized) {
            if (customerCloudReservations.isNotEmpty()) {
                seenReservationStatuses = customerCloudReservations.associate { it.id to it.status }
                reservationsInitialized = true
            }
            return@LaunchedEffect
        }
        val next = mutableMapOf<String, String>()
        customerCloudReservations.forEach { res ->
            next[res.id] = res.status
            val prev = seenReservationStatuses[res.id]
            if (prev != null && prev != res.status) {
                com.example.util.PitaquiNotificationHelper.notifyReservationUpdate(
                    context = context,
                    reservationId = res.id,
                    title = "${res.code} • ${res.restaurantName}",
                    message = "Reservation status updated to ${res.status}."
                )
            }
        }
        seenReservationStatuses = next
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener {
            viewModel.refreshCloudSession()
        }
        Firebase.auth.addAuthStateListener(listener)
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = { viewModel.refreshCloudSession() },
            onUnauthenticated = { }
        )
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    var authRegisterMode by remember { mutableStateOf(false) }
    var authPartnerMode by remember { mutableStateOf(false) }
    var autoOpenReserveSheet by remember { mutableStateOf(false) }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in pitaquiBottomDestinations.map { it.route }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSnackbar()
        }
    }

    val unreadCount = remember(notifications) { notifications.count { !it.isRead } }
    val activeLanguage = remember(profile.language) {
        if (profile.language.isBlank()) AppLanguage.systemDefault() else AppLanguage.fromRaw(profile.language)
    }
    val localizedContext = remember(context, activeLanguage) {
        context.withAppLanguage(activeLanguage)
    }

    PitaquiTheme(darkTheme = profile.darkMode) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val windowSize = PitaquiWindowSize.fromWidth(maxWidth)
            val useRail = windowSize.isWide && showBottomBar
            val useBottomBar = !windowSize.isWide && showBottomBar

            CompositionLocalProvider(
                LocalAppCurrency provides CurrencyCode.fromRaw(profile.currency),
                LocalAppLanguage provides activeLanguage,
                LocalWindowSizeClass provides windowSize
            ) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (useBottomBar) {
                            NavigationBar(
                                windowInsets = WindowInsets.navigationBars,
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                pitaquiBottomDestinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    val navLabel = localizedContext.getString(dest.labelRes)
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            navController.navigate(dest.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = navLabel
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = navLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = LocalPitaquiColors.current.orangeSoft
                                        ),
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface,
                                windowInsets = WindowInsets.safeDrawing.only(
                                    WindowInsetsSides.Vertical + WindowInsetsSides.Start
                                ),
                                header = {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .padding(top = 8.dp, bottom = 12.dp)
                                            .size(44.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.LocalFireDepartment,
                                                contentDescription = "PITAQUI",
                                                tint = Color.White,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                Spacer(Modifier.height(8.dp))
                                pitaquiBottomDestinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    val navLabel = localizedContext.getString(dest.labelRes)
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = {
                                            navController.navigate(dest.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = navLabel
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = navLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = LocalPitaquiColors.current.orangeSoft
                                        ),
                                        modifier = Modifier
                                            .padding(vertical = 4.dp)
                                            .testTag(dest.testTag)
                                    )
                                }
                            }
                            VerticalDivider(color = LocalPitaquiColors.current.cardBorder)
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                NavHost(
                    navController = navController,
                    startDestination = PitaquiRoutes.SPLASH
                ) {
                    composable(PitaquiRoutes.SPLASH) {
                        SplashScreen(
                            onFinished = {
                                val next = if (profile.isOnboardingDone) PitaquiRoutes.HOME else PitaquiRoutes.ONBOARDING
                                navController.navigate(next) {
                                    popUpTo(PitaquiRoutes.SPLASH) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(PitaquiRoutes.ONBOARDING) {
                        OnboardingScreen(
                            onSelectLanguage = { viewModel.setLanguage(it) },
                            onStartAuth = {
                                authRegisterMode = false
                                authPartnerMode = false
                                navController.navigate(PitaquiRoutes.AUTH)
                            },
                            onCreateAccount = {
                                authRegisterMode = true
                                authPartnerMode = false
                                navController.navigate(PitaquiRoutes.AUTH)
                            },
                            onRestaurantPartner = {
                                authRegisterMode = true
                                authPartnerMode = true
                                navController.navigate(PitaquiRoutes.AUTH)
                            },
                            onExploreAsGuest = {
                                viewModel.completeOnboardingAsGuest()
                                navController.navigate(PitaquiRoutes.HOME) {
                                    popUpTo(PitaquiRoutes.ONBOARDING) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(PitaquiRoutes.AUTH) {
                        AuthScreen(
                            initialRegisterMode = authRegisterMode,
                            initialPartnerMode = authPartnerMode,
                            isAlreadySignedIn = isCloudSignedIn,
                            currentDisplayName = profile.fullName.takeIf { !profile.isGuest }.orEmpty(),
                            onSelectLanguage = { viewModel.setLanguage(it) },
                            onBack = { navController.popBackStack() },
                            onOpenLegal = { navController.navigate(PitaquiRoutes.LEGAL_DOCS) },
                            onAuthCompleted = { submission ->
                                viewModel.onGoogleAuthComplete(
                                    fullName = submission.fullName,
                                    phone = submission.phone,
                                    location = submission.location,
                                    asPartner = submission.asPartner,
                                    acceptConsent = submission.consentAccepted
                                ) { role, hasVenue ->
                                    val target = when {
                                        submission.asPartner && !hasVenue -> PitaquiRoutes.RESTAURANT_ONBOARDING
                                        submission.asPartner && (role == AppRole.BUSINESS || role == AppRole.ADMIN) -> PitaquiRoutes.BUSINESS_PORTAL
                                        else -> PitaquiRoutes.HOME
                                    }
                                    navController.navigate(target) {
                                        popUpTo(0) { inclusive = true }
                                    }
                                }
                            },
                            onContinueAlreadySignedInAsPartner = {
                                navController.navigate(PitaquiRoutes.RESTAURANT_ONBOARDING)
                            },
                            onGuestContinue = {
                                viewModel.completeOnboardingAsGuest()
                                navController.navigate(PitaquiRoutes.HOME) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(PitaquiRoutes.RESTAURANT_ONBOARDING) {
                        RestaurantOnboardingScreen(
                            profile = profile,
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(PitaquiRoutes.HOME) {
                                        popUpTo(0) { inclusive = true }
                                    }
                                }
                            },
                            onLaunchStorefront = { draft, done ->
                                viewModel.completeRestaurantOnboarding(draft) { result ->
                                    done(result)
                                    if (result.isSuccess) {
                                        navController.navigate(PitaquiRoutes.BUSINESS_PORTAL) {
                                            popUpTo(PitaquiRoutes.RESTAURANT_ONBOARDING) { inclusive = true }
                                        }
                                    }
                                }
                            }
                        )
                    }

                    composable(PitaquiRoutes.HOME) {
                        HomeScreen(
                            restaurants = restaurants,
                            menuItems = menuItems,
                            promotions = promotions,
                            reviews = reviews,
                            favoriteIds = favoriteIds,
                            unreadNotifications = unreadCount,
                            profile = profile,
                            onSelectLocation = { viewModel.setLocation(it) },
                            onSelectCityLocation = { label, coords -> viewModel.setManualLocation(label, coords) },
                            onGpsLocationFound = { viewModel.updateDeviceCoordinates(it) },
                            onToggleTouristMode = { viewModel.setTouristMode(it) },
                            onSearchClick = { navController.navigate(PitaquiRoutes.DISCOVER) },
                            onCategoryClick = { cat ->
                                viewModel.setSelectedCategory(cat)
                                navController.navigate(PitaquiRoutes.DISCOVER)
                            },
                            onOpenNotifications = { navController.navigate(PitaquiRoutes.NOTIFICATIONS) },
                            onOpenProfile = { navController.navigate(PitaquiRoutes.PROFILE) },
                            onOpenAi = { navController.navigate(PitaquiRoutes.AI_ASSISTANT) },
                            onOpenDailyDishes = { navController.navigate(PitaquiRoutes.DAILY_DISH) },
                            onOpenDiscover = { navController.navigate(PitaquiRoutes.DISCOVER) },
                            onRestaurantClick = { id ->
                                autoOpenReserveSheet = false
                                navController.navigate(PitaquiRoutes.restaurantDetail(id))
                            },
                            onReserveClick = { id ->
                                autoOpenReserveSheet = true
                                navController.navigate(PitaquiRoutes.restaurantDetail(id))
                            },
                            onToggleFavorite = { viewModel.toggleFavorite(it) }
                        )
                    }

                    composable(PitaquiRoutes.DISCOVER) {
                        DiscoverScreen(
                            restaurants = restaurants,
                            menuItems = menuItems,
                            promotions = promotions,
                            reviews = reviews,
                            isTouristMode = profile.isTouristMode,
                            favoriteIds = favoriteIds,
                            searchQuery = searchQuery,
                            selectedCategory = selectedCategory,
                            onSearchChange = { viewModel.setSearchQuery(it) },
                            onCategoryChange = { viewModel.setSelectedCategory(it) },
                            onToggleFavorite = { viewModel.toggleFavorite(it) },
                            onRestaurantClick = { id ->
                                autoOpenReserveSheet = false
                                navController.navigate(PitaquiRoutes.restaurantDetail(id))
                            },
                            onReserveClick = { id ->
                                autoOpenReserveSheet = true
                                navController.navigate(PitaquiRoutes.restaurantDetail(id))
                            }
                        )
                    }

                    composable(PitaquiRoutes.DAILY_DISH) {
                        DailyDishScreen(
                            menuItems = menuItems,
                            restaurants = restaurants,
                            dishReviews = dishReviews,
                            likedDishIds = likedDishIds,
                            recommendedDishIds = recommendedDishIds,
                            isTouristMode = profile.isTouristMode,
                            compareDishIds = compareDishIds,
                            onToggleCompare = { viewModel.toggleCompareDish(it) },
                            onClearCompare = { viewModel.clearCompareDishes() },
                            onToggleDishLike = { viewModel.toggleDishLike(it) },
                            onToggleDishRecommend = { viewModel.toggleDishRecommend(it) },
                            onShareDish = { viewModel.shareDish(it) },
                            onSubmitDishReview = { dish, rating, comment, rec, slot ->
                                viewModel.submitDishReview(dish, rating, comment, rec, slot)
                            },
                            onRestaurantClick = { id ->
                                autoOpenReserveSheet = false
                                navController.navigate(PitaquiRoutes.restaurantDetail(id))
                            }
                        )
                    }

                    composable(PitaquiRoutes.RESERVATIONS) {
                        ReservationsScreen(
                            reservations = reservations,
                            orders = customerOrders,
                            onTrackOrder = { orderId ->
                                navController.navigate(PitaquiRoutes.orderTracking(orderId))
                            },
                            onAcceptProposedTime = { res ->
                                viewModel.updateReservationStatus(res, ReservationStatus.CONFIRMED)
                            },
                            onCancelReservation = { res ->
                                viewModel.updateReservationStatus(res, ReservationStatus.CANCELLED)
                            },
                            onExploreClick = { navController.navigate(PitaquiRoutes.DISCOVER) }
                        )
                    }

                    composable(PitaquiRoutes.PROFILE) {
                        ProfileScreen(
                            profile = profile,
                            currentRole = currentRole,
                            isCloudSignedIn = isCloudSignedIn,
                            favoriteRestaurants = restaurants.filter { it.id in favoriteIds },
                            reservationsCount = reservations.size,
                            reviewsCount = reviews.size,
                            onOpenAuth = {
                                authRegisterMode = false
                                authPartnerMode = false
                                navController.navigate(PitaquiRoutes.AUTH)
                            },
                            onSignOut = {
                                signOutFirebase(credentialManager, scope) {
                                    viewModel.onSignedOut()
                                    authRegisterMode = false
                                    authPartnerMode = false
                                    navController.navigate(PitaquiRoutes.AUTH) {
                                        popUpTo(0) { inclusive = true }
                                    }
                                }
                            },
                            onUpdateProfile = { name, email, phone, loc, prefs ->
                                viewModel.updateProfile(name, email, phone, loc, prefs)
                            },
                            onToggleNotificationPrefs = { r, d, p -> viewModel.setNotificationPrefs(r, d, p) },
                            onToggleDarkMode = { viewModel.setDarkMode(it) },
                            onToggleTouristMode = { viewModel.setTouristMode(it) },
                            onSelectCurrency = { viewModel.setCurrency(it) },
                            onSelectLanguage = { viewModel.setLanguage(it) },
                            onDeleteAccount = {
                                signOutFirebase(credentialManager, scope) {
                                    viewModel.deleteAccount {
                                        navController.navigate(PitaquiRoutes.ONBOARDING) {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    }
                                }
                            },
                            onRestaurantClick = { id ->
                                autoOpenReserveSheet = false
                                navController.navigate(PitaquiRoutes.restaurantDetail(id))
                            },
                            onOpenBusinessPortal = {
                                if (viewModel.canAccessBusinessPortal()) navController.navigate(PitaquiRoutes.BUSINESS_PORTAL)
                            },
                            onOpenRestaurantOnboarding = {
                                if (isCloudSignedIn) {
                                    navController.navigate(PitaquiRoutes.RESTAURANT_ONBOARDING)
                                } else {
                                    authRegisterMode = true
                                    authPartnerMode = true
                                    navController.navigate(PitaquiRoutes.AUTH)
                                }
                            },
                            onOpenCorporatePortal = {
                                if (viewModel.canAccessCorporatePortal()) navController.navigate(PitaquiRoutes.CORPORATE_PORTAL)
                            },
                            onOpenAdminDashboard = {
                                if (viewModel.canAccessAdminDashboard()) navController.navigate(PitaquiRoutes.ADMIN_DASHBOARD)
                            },
                            onOpenArchitectureDocs = { navController.navigate(PitaquiRoutes.ARCHITECTURE_DOCS) },
                            onOpenLegalDocs = { navController.navigate(PitaquiRoutes.LEGAL_DOCS) }
                        )
                    }

                    composable(
                        route = PitaquiRoutes.RESTAURANT_DETAIL,
                        arguments = listOf(navArgument("restaurantId") { type = NavType.LongType })
                    ) { entry ->
                        val restId = entry.arguments?.getLong("restaurantId") ?: 0L
                        val rest = restaurants.find { it.id == restId }
                        if (rest != null) {
                            RestaurantDetailScreen(
                                restaurant = rest,
                                menuItems = menuItems,
                                promotions = promotions,
                                reviews = reviews,
                                dishReviews = dishReviews,
                                isFavorite = rest.id in favoriteIds,
                                isLiked = rest.id in likedRestaurantIds,
                                likedDishIds = likedDishIds,
                                recommendedDishIds = recommendedDishIds,
                                profile = profile,
                                cartItems = cartItems,
                                cartBelongsToThisRestaurant = cartRestaurantId == rest.id,
                                autoOpenReserveSheet = autoOpenReserveSheet,
                                onBack = { navController.popBackStack() },
                                onRecordedView = { viewModel.recordRestaurantView(rest.id) },
                                onToggleFavorite = { viewModel.toggleFavorite(rest.id) },
                                onToggleLike = { viewModel.toggleRestaurantLike(rest.id) },
                                onShare = { viewModel.shareRestaurant(rest) },
                                onToggleDishLike = { viewModel.toggleDishLike(it) },
                                onToggleDishRecommend = { viewModel.toggleDishRecommend(it) },
                                onShareDish = { viewModel.shareDish(it) },
                                onSubmitDishReview = { dish, rating, comment, rec, slot ->
                                    viewModel.submitDishReview(dish, rating, comment, rec, slot)
                                },
                                onAddToCart = { dish -> viewModel.addToCart(rest.id, dish) },
                                onRemoveFromCart = { dishId -> viewModel.removeFromCart(dishId) },
                                onPlaceOrder = { name, phone, fulfillment, address, coords, method, ref, notes ->
                                    viewModel.placeOrder(
                                        restaurant = rest,
                                        customerName = name,
                                        customerPhone = phone,
                                        fulfillmentType = fulfillment,
                                        deliveryAddress = address,
                                        deliveryCoords = coords,
                                        paymentMethod = method,
                                        paymentReference = ref,
                                        notes = notes
                                    ) { result ->
                                        result.onSuccess { order ->
                                            navController.navigate(PitaquiRoutes.orderTracking(order.id))
                                        }
                                    }
                                },
                                onCreateReservation = { name, phone, date, time, people, notes, done ->
                                    viewModel.createReservation(rest, name, phone, date, time, people, notes, done)
                                },
                                onSubmitReview = { f, s, a, v, comment ->
                                    viewModel.submitReview(rest.id, f, s, a, v, comment)
                                }
                            )
                        }
                    }

                    composable(PitaquiRoutes.AI_ASSISTANT) {
                        AiAssistantScreen(
                            mode = aiMode,
                            onModeChange = { viewModel.setAiMode(it) },
                            messages = aiMessages,
                            mapsMessages = aiMapsMessages,
                            loadedDocument = loadedDocument,
                            documentAnalysis = documentAnalysis,
                            docMessages = aiDocMessages,
                            isLoading = aiLoading,
                            errorMessage = aiError,
                            onDismissError = { viewModel.clearAiError() },
                            onSendQuery = { viewModel.askAi(it) },
                            onSendMapsQuery = { viewModel.askAiWithGoogleMaps(it) },
                            onPickDocument = { viewModel.pickAndAnalyzeDocument(it) },
                            onAskDocument = { viewModel.askAboutCurrentDocument(it) },
                            onClearDocument = { viewModel.clearCurrentDocument() },
                            onRestaurantClick = { id ->
                                autoOpenReserveSheet = false
                                navController.navigate(PitaquiRoutes.restaurantDetail(id))
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(PitaquiRoutes.NOTIFICATIONS) {
                        NotificationsScreen(
                            notifications = notifications,
                            onMarkAllRead = { viewModel.markAllNotificationsRead() },
                            onMarkRead = { viewModel.markNotificationRead(it) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(PitaquiRoutes.BUSINESS_PORTAL) {
                        if (viewModel.canAccessBusinessPortal()) {
                            BusinessPortalScreen(
                                restaurants = restaurants,
                                menuItems = menuItems,
                                reservations = reservations,
                                incomingReservations = incomingReservations,
                                restaurantOrders = restaurantOrders,
                                restaurantPayouts = restaurantPayouts,
                                promotions = promotions,
                                currentCloudUid = currentCloudUid,
                                selectedDishPhotoUri = selectedDishPhotoUri,
                                onDishPhotoSelected = { viewModel.setSelectedDishPhoto(it) },
                                onBack = {
                                    if (!navController.popBackStack()) {
                                        navController.navigate(PitaquiRoutes.HOME) {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    }
                                },
                                onPreviewStorefront = { id ->
                                    autoOpenReserveSheet = false
                                    navController.navigate(PitaquiRoutes.restaurantDetail(id))
                                },
                                onStartOnboarding = {
                                    navController.navigate(PitaquiRoutes.RESTAURANT_ONBOARDING)
                                },
                                onSaveStorefront = { viewModel.updateStorefront(it) },
                                onSubmitPartnerContract = { rest, docsJson ->
                                    viewModel.submitPartnerContractAndDocuments(
                                        restaurant = rest,
                                        submittedDocsJson = docsJson
                                    )
                                },
                                onRequestPayout = { rest, amount, method, account, notes, available ->
                                    viewModel.requestPayout(
                                        restaurant = rest,
                                        amountKz = amount,
                                        method = method,
                                        accountHint = account,
                                        notes = notes,
                                        availableBalanceKz = available
                                    )
                                },
                                onAdvanceOrderStatus = { order, st -> viewModel.advanceOrderStatus(order, st) },
                                onConfirmOrderPayment = { order, st -> viewModel.confirmOrderPayment(order, st) },
                                onDispatchCourier = { order, cName, cPhone, eta, coords, markOut ->
                                    viewModel.updateCourierDispatch(order, cName, cPhone, eta, coords, markOut)
                                },
                                onUpdateCloudReservationStatus = { id, code, st, prop ->
                                    viewModel.updateCloudReservationStatus(id, code, st, prop)
                                },
                                onAddMenuItem = { viewModel.addMenuItem(it) },
                                onUpdateMenuItem = { viewModel.updateMenuItem(it) },
                                onDeleteMenuItem = { viewModel.deleteMenuItem(it) },
                                onUpdateReservationStatus = { res, st, prop ->
                                    viewModel.updateReservationStatus(res, st, prop)
                                },
                                onAddPromotion = { viewModel.addPromotion(it) },
                                onRegisterRestaurant = { viewModel.registerRestaurant(it) }
                            )
                        }
                    }

                    composable(PitaquiRoutes.CORPORATE_PORTAL) {
                        if (viewModel.canAccessCorporatePortal()) {
                            CorporatePortalScreen(
                                restaurants = restaurants,
                                requests = corporateRequests,
                                onSubmitRequest = { viewModel.submitCorporateRequest(it) },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    composable(PitaquiRoutes.ADMIN_DASHBOARD) {
                        if (viewModel.canAccessAdminDashboard()) {
                            AdminDashboardScreen(
                                activeRole = activeAdminRole,
                                restaurants = restaurants,
                                reservations = reservations,
                                reviews = reviews,
                                subscriptionConfigs = subscriptionConfigs,
                                auditLogs = auditLogs,
                                cloudUsers = cloudUsers,
                                payoutRequests = allPayoutsForAdmin,
                                backendHealth = backendHealth,
                                backendHealthError = backendHealthError,
                                onRefreshBackendHealth = { viewModel.refreshBackendHealth() },
                                onChangeRole = { viewModel.setAdminRole(it) },
                                onUpdateUserRole = { uid, role -> viewModel.updateUserRole(uid, role) },
                                onApproveRestaurant = { viewModel.approveRestaurant(it) },
                                onRequestRestaurantChanges = { rest, note ->
                                    viewModel.requestRestaurantChanges(rest, note)
                                },
                                onAdminUpdatePayout = { payout, status, ref, note ->
                                    viewModel.adminUpdatePayout(payout, status, ref, note)
                                },
                                onToggleSuspendRestaurant = { viewModel.toggleSuspendRestaurant(it) },
                                onToggleFlagReview = { viewModel.toggleFlagReview(it) },
                                onUpdateSubscription = { viewModel.updateSubscriptionConfig(it) },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    composable(PitaquiRoutes.ARCHITECTURE_DOCS) {
                        ArchitectureDocsScreen(onBack = { navController.popBackStack() })
                    }

                    composable(PitaquiRoutes.LEGAL_DOCS) {
                        LegalDocsScreen(
                            consentAccepted = profile.consentAccepted,
                            isCloudSignedIn = isCloudSignedIn,
                            onAcceptConsent = { viewModel.acceptConsent() },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = PitaquiRoutes.ORDER_TRACKING,
                        arguments = listOf(navArgument("orderId") { type = NavType.StringType })
                    ) { entry ->
                        val orderId = entry.arguments?.getString("orderId").orEmpty()
                        val liveOrder by remember(orderId) {
                            viewModel.observeOrderLive(orderId)
                        }.collectAsStateWithLifecycle(initialValue = customerOrders.find { it.id == orderId })
                        OrderTrackingScreen(
                            order = liveOrder,
                            checkoutUrl = pendingCheckoutUrls[orderId],
                            onBack = { navController.popBackStack() },
                            onSubmitPaymentReference = { id, ref -> viewModel.submitPaymentReference(id, ref) },
                            onCancelOrder = { id -> viewModel.cancelOrder(id) }
                        )
                    }
                            }
                        }
                    }
                }
            }
        }
    }
}
