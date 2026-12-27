package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BakeryDining
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocalPizza
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.LunchDining
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.OutdoorGrill
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.RoomService
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SetMeal
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DailyDishAvailability
import com.example.data.model.SouthernAfricaLocations
import com.example.data.model.MenuItemEntity
import com.example.data.model.PromotionEntity
import com.example.data.model.RankingEngine
import com.example.data.model.RestaurantCategories
import com.example.data.model.RestaurantEntity
import com.example.data.model.RestaurantRankingMode
import com.example.data.model.ReviewEntity
import com.example.data.model.UserProfile
import com.example.location.DeviceCoordinates
import com.example.location.fetchCurrentCoordinates
import com.example.location.hasLocationPermission
import com.example.ui.components.DailyDishHorizontalCard
import com.example.ui.components.PitaquiBrandLogo
import com.example.ui.components.RestaurantCard
import com.example.ui.components.RestaurantRankingBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.TouristModeBanner
import com.example.ui.components.resolveFoodDrawable
import com.example.ui.layout.AdaptiveCardRow
import com.example.ui.layout.LocalWindowSizeClass
import com.example.ui.theme.LocalPitaquiColors
import com.example.util.tr
import kotlinx.coroutines.launch

@Composable
fun localizeCategory(cat: String): String = when (cat) {
    "Todos" -> tr("All", "Todos", "Tous")
    "Comida Tradicional" -> tr("Traditional", "Comida Tradicional", "Cuisine traditionnelle")
    "Churrascarias" -> tr("Grill & BBQ", "Churrascarias", "Grillades & BBQ")
    "Fast Food" -> tr("Fast Food", "Fast Food", "Restauration rapide")
    "Pizzarias" -> tr("Pizza", "Pizzarias", "Pizzerias")
    "Hambúrgueres" -> tr("Burgers", "Hambúrgueres", "Burgers")
    "Peixe e Marisco" -> tr("Seafood", "Peixe e Marisco", "Poissons & Fruits de mer")
    "Cafetarias" -> tr("Cafés", "Cafetarias", "Cafés")
    "Pastelarias" -> tr("Bakery", "Pastelarias", "Pâtisseries")
    "Internacional" -> tr("International", "Internacional", "Internationale")
    "Buffet" -> "Buffet"
    "Catering" -> tr("Catering", "Catering", "Traiteur")
    "Saudável" -> tr("Healthy", "Saudável", "Équilibré")
    else -> cat
}

private fun categoryIcon(cat: String): ImageVector = when (cat) {
    "Comida Tradicional" -> Icons.Filled.Restaurant
    "Churrascarias" -> Icons.Filled.OutdoorGrill
    "Fast Food" -> Icons.Filled.Fastfood
    "Pizzarias" -> Icons.Filled.LocalPizza
    "Hambúrgueres" -> Icons.Filled.LunchDining
    "Peixe e Marisco" -> Icons.Filled.SetMeal
    "Cafetarias" -> Icons.Filled.Coffee
    "Pastelarias" -> Icons.Filled.BakeryDining
    "Internacional" -> Icons.Filled.Public
    "Buffet" -> Icons.Filled.RoomService
    "Catering" -> Icons.Filled.RoomService
    else -> Icons.Filled.Restaurant
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    restaurants: List<RestaurantEntity>,
    menuItems: List<MenuItemEntity>,
    promotions: List<PromotionEntity>,
    reviews: List<ReviewEntity> = emptyList(),
    favoriteIds: Set<Long>,
    unreadNotifications: Int,
    profile: UserProfile,
    onSelectLocation: (String) -> Unit,
    onSelectCityLocation: (String, DeviceCoordinates?) -> Unit = { loc, _ -> onSelectLocation(loc) },
    onGpsLocationFound: (DeviceCoordinates) -> Unit,
    onToggleTouristMode: (Boolean) -> Unit = {},
    onSearchClick: () -> Unit,
    onCategoryClick: (String) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenDailyDishes: () -> Unit,
    onOpenDiscover: () -> Unit,
    onRestaurantClick: (Long) -> Unit,
    onReserveClick: (Long) -> Unit,
    onToggleFavorite: (Long) -> Unit
) {
    val extra = LocalPitaquiColors.current
    val windowSize = LocalWindowSizeClass.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showLocationSheet by remember { mutableStateOf(false) }
    var isFetchingGps by remember { mutableStateOf(false) }
    var gpsStatusMessage by remember { mutableStateOf<String?>(null) }
    var rankingMode by remember(profile.isTouristMode) {
        mutableStateOf(if (profile.isTouristMode) RestaurantRankingMode.TOURIST_PICKS else RestaurantRankingMode.FEATURED)
    }

    val gpsUnavailableMsg = tr(
        "Unable to fetch GPS coordinates. Select your neighborhood manually below.",
        "Não foi possível obter as coordenadas GPS. Seleccione manualmente o bairro abaixo.",
        "Impossible d'obtenir les coordonnées GPS. Choisissez votre quartier manuellement ci-dessous."
    )
    val gpsDeniedMsg = tr(
        "Location permission denied. You can choose your neighborhood manually.",
        "Permissão de localização recusada. Pode escolher manualmente o bairro.",
        "Autorisation de localisation refusée. Vous pouvez choisir votre quartier manuellement."
    )

    val requestGps = {
        isFetchingGps = true
        gpsStatusMessage = null
        scope.launch {
            val coords = fetchCurrentCoordinates(context)
            isFetchingGps = false
            if (coords != null) {
                onGpsLocationFound(coords)
                showLocationSheet = false
            } else {
                gpsStatusMessage = gpsUnavailableMsg
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            requestGps()
        } else {
            gpsStatusMessage = gpsDeniedMsg
        }
    }

    val reviewsByRest = remember(reviews) { reviews.filter { !it.flagged }.groupBy { it.restaurantId } }
    val approvedRestaurants = remember(restaurants) {
        restaurants.filter { it.isApproved && !it.isSuspended }
    }
    val dailyDishes = remember(menuItems) {
        menuItems.filter { it.isDailyDish && it.computedAvailability() != DailyDishAvailability.SOLD_OUT }
    }
    val rankedRestaurants = remember(approvedRestaurants, rankingMode, reviewsByRest, profile.isTouristMode) {
        RankingEngine.rankRestaurants(
            restaurants = approvedRestaurants,
            mode = rankingMode,
            reviewsByRestaurant = reviewsByRest,
            touristModeActive = profile.isTouristMode
        ).take(6)
    }
    val popular = remember(approvedRestaurants, reviewsByRest) {
        RankingEngine.rankRestaurants(
            restaurants = approvedRestaurants,
            mode = RestaurantRankingMode.MOST_VISITED,
            reviewsByRestaurant = reviewsByRest
        ).take(5)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = windowSize.contentMaxWidth)
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    PitaquiBrandLogo(compact = true)
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showLocationSheet = true }
                            .padding(vertical = 4.dp, horizontal = 2.dp)
                            .testTag("home_location_picker"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            Icons.Filled.LocationOn,
                            contentDescription = tr("Current location", "Localização actual", "Position actuelle"),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = profile.preferredLocation,
                            style = MaterialTheme.typography.labelMedium,
                            color = extra.mutedText
                        )
                        Icon(
                            Icons.Filled.KeyboardArrowDown,
                            contentDescription = null,
                            tint = extra.mutedText,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("home_notifications_btn")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadNotifications > 0) {
                                    Badge(containerColor = MaterialTheme.colorScheme.primary) {
                                        Text("$unreadNotifications", color = Color.White)
                                    }
                                }
                            }
                        ) {
                            Icon(
                                Icons.Filled.Notifications,
                                contentDescription = tr("Notifications", "Notificações", "Notifications")
                            )
                        }
                    }
                    Surface(
                        color = extra.orangeSoft,
                        shape = CircleShape,
                        modifier = Modifier.testTag("home_profile_btn")
                    ) {
                        IconButton(onClick = onOpenProfile) {
                            Icon(
                                Icons.Outlined.Person,
                                contentDescription = tr("Profile", "Perfil", "Profil"),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // Search bar
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clickable { onSearchClick() }
                        .testTag("home_search_bar"),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, extra.cardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = tr("Search", "Pesquisar", "Rechercher"),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = tr("What are you craving today?", "Que prato procura hoje?", "De quoi avez-vous envie aujourd'hui ?"),
                            style = MaterialTheme.typography.bodyLarge,
                            color = extra.mutedText
                        )
                    }
                }
                TouristModeBanner(
                    isTouristMode = profile.isTouristMode,
                    onToggleTouristMode = onToggleTouristMode,
                    onOpenLanguage = onOpenProfile
                )
            }
        }

        // Hero Banner + PITAQUI AI Card (side-by-side on Expanded tablets)
        if (windowSize.isExpanded) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1.45f)
                            .height(216.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .clickable { onOpenDiscover() }
                            .testTag("home_hero_banner")
                    ) {
                        Image(
                            painter = painterResource(R.drawable.img_hero_luanda_dining),
                            contentDescription = tr("Southern Africa Dining", "Gastronomia ZA & MZ", "Gastronomie ZA & MZ"),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color(0xFF171717).copy(alpha = 0.88f),
                                            Color(0xFF171717).copy(alpha = 0.45f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(99.dp)
                            ) {
                                Text(
                                    text = tr(
                                        "${profile.preferredLocation} • Your hunger, our guide",
                                        "${profile.preferredLocation} • Sua fome, nosso guia",
                                        "${profile.preferredLocation} • Votre faim, notre guide"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = tr(
                                    "Hungry?\nDiscover where to eat.",
                                    "Está com fome?\nDescubra onde comer.",
                                    "Faim ?\nDécouvrez où manger."
                                ),
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Text(
                                text = tr(
                                    "${approvedRestaurants.size} restaurants • ${dailyDishes.size} daily specials today",
                                    "${approvedRestaurants.size} restaurantes • ${dailyDishes.size} pratos do dia hoje",
                                    "${approvedRestaurants.size} restaurants • ${dailyDishes.size} plats du jour"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }

                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .height(216.dp)
                            .clickable { onOpenAi() }
                            .testTag("home_ai_card"),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondary)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = CircleShape,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Filled.AutoAwesome,
                                            contentDescription = "PITAQUI AI",
                                            tint = Color.White
                                        )
                                    }
                                }
                                Text(
                                    text = "PITAQUI AI",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSecondary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = tr(
                                    "\"Find me lunch nearby within my budget\"",
                                    "\"Quero almoçar perto dentro do meu orçamento\"",
                                    "\"Je cherche un déjeuner près d'ici dans mon budget\""
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.82f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = tr("Ask PITAQUI AI", "Perguntar à IA", "Demander à l'IA"),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Hero Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(186.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable { onOpenDiscover() }
                        .testTag("home_hero_banner")
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_hero_luanda_dining),
                        contentDescription = tr("Southern Africa Dining", "Gastronomia ZA & MZ", "Gastronomie ZA & MZ"),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFF171717).copy(alpha = 0.88f),
                                        Color(0xFF171717).copy(alpha = 0.45f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(99.dp)
                        ) {
                            Text(
                                text = tr(
                                    "${profile.preferredLocation} • Your hunger, our guide",
                                    "${profile.preferredLocation} • Sua fome, nosso guia",
                                    "${profile.preferredLocation} • Votre faim, notre guide"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = tr(
                                "Hungry?\nDiscover where to eat.",
                                "Está com fome?\nDescubra onde comer.",
                                "Faim ?\nDécouvrez où manger."
                            ),
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Text(
                            text = tr(
                                "${approvedRestaurants.size} restaurants • ${dailyDishes.size} daily specials today",
                                "${approvedRestaurants.size} restaurantes • ${dailyDishes.size} pratos do dia hoje",
                                "${approvedRestaurants.size} restaurants • ${dailyDishes.size} plats du jour"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            // PITAQUI AI Assistant Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { onOpenAi() }
                        .testTag("home_ai_card"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = CircleShape,
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Filled.AutoAwesome,
                                    contentDescription = "PITAQUI AI",
                                    tint = Color.White
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "PITAQUI AI",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSecondary
                            )
                            Text(
                                text = tr(
                                    "\"Find me lunch nearby within my budget\"",
                                    "\"Quero almoçar perto dentro do meu orçamento\"",
                                    "\"Je cherche un déjeuner près d'ici dans mon budget\""
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = tr("Ask", "Perguntar", "Demander"),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // Categories (All 12)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = tr("Categories", "Categorias", "Catégories"),
                    actionLabel = tr("See all", "Ver todas", "Tout voir"),
                    onActionClick = onOpenDiscover,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(RestaurantCategories.all) { category ->
                        Surface(
                            modifier = Modifier
                                .clickable { onCategoryClick(category) }
                                .testTag("category_chip_$category"),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, extra.cardBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = categoryIcon(category),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = localizeCategory(category),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Prato do Dia Rail
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = tr("Daily Dish", "Prato do Dia", "Plat du jour"),
                    actionLabel = if (dailyDishes.isNotEmpty()) tr("Compare", "Comparar", "Comparer") else null,
                    onActionClick = onOpenDailyDishes,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                if (dailyDishes.isEmpty()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, extra.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                tr("No daily dishes published yet", "Sem pratos do dia publicados", "Aucun plat du jour publié"),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                tr(
                                    "Daily specials published by partner restaurants will appear here in real time.",
                                    "Os pratos publicados pelos restaurantes parceiros aparecerão aqui em tempo real.",
                                    "Les plats publiés par nos restaurants partenaires apparaîtront ici en temps réel."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = extra.mutedText
                            )
                        }
                    }
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(dailyDishes) { dish ->
                            DailyDishHorizontalCard(
                                dish = dish,
                                onClick = { onRestaurantClick(dish.restaurantId) }
                            )
                        }
                    }
                }
            }
        }

        // Promotions Rail
        if (promotions.any { it.active }) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = tr("Promotions", "Promoções", "Promotions"),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(promotions.filter { it.active }) { promo ->
                            Card(
                                modifier = Modifier
                                    .width(268.dp)
                                    .clickable { onRestaurantClick(promo.restaurantId) },
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, extra.cardBorder)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Image(
                                        painter = painterResource(resolveFoodDrawable(promo.imageKey)),
                                        contentDescription = promo.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(68.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Surface(color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(6.dp)) {
                                                Text(
                                                    text = promo.discountLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            Icon(Icons.Filled.LocalOffer, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                                        }
                                        Text(promo.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(promo.restaurantName, style = MaterialTheme.typography.labelSmall, color = extra.mutedText, maxLines = 1)
                                        Text(promo.validUntil, style = MaterialTheme.typography.labelSmall, color = extra.success)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Ranked Restaurants
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(
                    title = when (rankingMode) {
                        RestaurantRankingMode.FEATURED -> tr("Featured & Nearby", "Destaques & Próximos", "Sélection & À proximité")
                        RestaurantRankingMode.MOST_VISITED -> tr("Most Visited", "Mais Visitados", "Les plus visités")
                        RestaurantRankingMode.LEAST_VISITED -> tr("Hidden Gems (Least Visited)", "Joias Escondidas (Menos Visitados)", "Pépites cachées")
                        RestaurantRankingMode.BEST_TIME -> tr("Best Time to Visit Now", "Melhor Horário para Visitar", "Meilleur moment pour visiter")
                        RestaurantRankingMode.TOURIST_PICKS -> tr("Best for Tourists", "Melhores para Turistas", "Idéal pour les touristes")
                    },
                    actionLabel = if (rankedRestaurants.isNotEmpty()) tr("View map", "Ver mapa", "Voir la carte") else null,
                    onActionClick = onOpenDiscover,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                RestaurantRankingBar(
                    selectedMode = rankingMode,
                    onSelectMode = { rankingMode = it }
                )
            }
        }

        if (rankedRestaurants.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, extra.cardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            tr("No restaurants available yet", "Nenhum restaurante disponível ainda", "Aucun restaurant disponible pour le moment"),
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            tr(
                                "As soon as partner restaurants are approved in your region, they will appear here with menus, prices, and bookings.",
                                "Assim que restaurantes parceiros forem aprovados na sua região, aparecerão aqui com menus, preços e reservas.",
                                "Dès que des restaurants partenaires seront approuvés dans votre région, ils apparaîtront ici avec leurs menus, prix et réservations."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = extra.mutedText
                        )
                    }
                }
            }
        } else if (windowSize.isWide) {
            val cols = windowSize.cardColumns
            items(rankedRestaurants.chunked(cols), key = { row -> "nearby_row_${row.joinToString("_") { it.id.toString() }}" }) { rowItems ->
                AdaptiveCardRow(
                    rowItems = rowItems,
                    columns = cols,
                    horizontalSpacing = 14.dp,
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) { restaurant ->
                    RestaurantCard(
                        restaurant = restaurant,
                        isFavorite = restaurant.id in favoriteIds,
                        onToggleFavorite = { onToggleFavorite(restaurant.id) },
                        onViewClick = { onRestaurantClick(restaurant.id) },
                        onReserveClick = { onReserveClick(restaurant.id) }
                    )
                }
            }
        } else {
            items(rankedRestaurants, key = { "nearby_${it.id}" }) { restaurant ->
                RestaurantCard(
                    restaurant = restaurant,
                    isFavorite = restaurant.id in favoriteIds,
                    onToggleFavorite = { onToggleFavorite(restaurant.id) },
                    onViewClick = { onRestaurantClick(restaurant.id) },
                    onReserveClick = { onReserveClick(restaurant.id) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        // Mais Populares / Patrocinados
        if (popular.isNotEmpty()) {
            item {
                SectionHeader(
                    title = tr("Most Popular", "Mais Populares", "Les plus populaires"),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(popular) { rest ->
                        Card(
                            modifier = Modifier
                                .width(240.dp)
                                .clickable { onRestaurantClick(rest.id) },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, extra.cardBorder)
                        ) {
                            Column {
                                Box(modifier = Modifier.fillMaxWidth().height(120.dp)) {
                                    Image(
                                        painter = painterResource(resolveFoodDrawable(rest.imageKey)),
                                        contentDescription = rest.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (rest.isSponsored) {
                                        Surface(
                                            color = Color.Black.copy(alpha = 0.72f),
                                            shape = RoundedCornerShape(99.dp),
                                            modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                                        ) {
                                            Text(
                                                tr("Sponsored", "Patrocinado", "Sponsorisé"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(rest.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${rest.neighborhood} • ★ ${rest.rating}", style = MaterialTheme.typography.labelSmall, color = extra.mutedText)
                                    Text(rest.priceBand, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }

    if (showLocationSheet) {
        var searchQuery by remember { mutableStateOf("") }
        var selectedCountryFilter by remember { mutableStateOf("ALL") }
        val filterOptions = listOf(
            "ALL" to tr("All", "Todos", "Tous"),
            "ZA" to "🇿🇦 ZA",
            "MZ" to "🇲🇿 MZ",
            "AO" to "🇦🇴 AO",
            "GLOBAL" to "🌍 " + tr("Global", "Global", "Monde")
        )
        val filteredCities = remember(searchQuery, selectedCountryFilter) {
            val q = searchQuery.trim().lowercase()
            SouthernAfricaLocations.allCities.filter { city ->
                val countryOk = selectedCountryFilter == "ALL" || city.countryCode == selectedCountryFilter
                val queryOk = q.isEmpty() ||
                    city.label.lowercase().contains(q) ||
                    city.provinceOrRegion.lowercase().contains(q) ||
                    city.countryCode.lowercase().contains(q)
                countryOk && queryOk
            }
        }

        ModalBottomSheet(onDismissRequest = { showLocationSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    tr("Choose your location", "Escolher localização", "Choisir votre position"),
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    tr(
                        "Auto-detect with GPS or pick any city in South Africa, Mozambique, Angola, or worldwide.",
                        "Detecte automaticamente via GPS ou escolha qualquer cidade em África do Sul, Moçambique, Angola ou no mundo.",
                        "Détection automatique par GPS ou choix manuel partout en Afrique du Sud, Mozambique, Angola ou dans le monde."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = extra.mutedText
                )
                Button(
                    onClick = {
                        if (hasLocationPermission(context)) {
                            requestGps()
                        } else {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    },
                    enabled = !isFetchingGps,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("location_gps_btn")
                ) {
                    if (isFetchingGps) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    } else {
                        Icon(
                            Icons.Filled.MyLocation,
                            contentDescription = tr("Use GPS", "Usar GPS", "Utiliser le GPS"),
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (isFetchingGps) tr("Detecting your city...", "A detectar a sua cidade...", "Détection en cours...")
                        else tr("Auto-detect my location (GPS)", "Detectar automaticamente (GPS)", "Détecter ma position (GPS)"),
                        color = Color.White
                    )
                }
                gpsStatusMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = {
                            Text(tr("Search or type any city worldwide", "Pesquisar ou escrever cidade", "Rechercher ou saisir une ville"))
                        },
                        leadingIcon = {
                            Icon(Icons.Filled.Search, contentDescription = null)
                        },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("location_search_input")
                    )
                    Button(
                        onClick = {
                            val clean = searchQuery.trim()
                            if (clean.isNotEmpty()) {
                                onSelectCityLocation(clean, null)
                                showLocationSheet = false
                            }
                        },
                        enabled = searchQuery.isNotBlank(),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(tr("Set", "Definir", "Définir"), color = Color.White)
                    }
                }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(filterOptions) { (code, label) ->
                        FilterChip(
                            selected = selectedCountryFilter == code,
                            onClick = { selectedCountryFilter = code },
                            label = { Text(label) }
                        )
                    }
                }
                if (filteredCities.isEmpty() && searchQuery.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            onSelectCityLocation(searchQuery.trim(), null)
                            showLocationSheet = false
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            tr(
                                "Use \"${searchQuery.trim()}\" (Global)",
                                "Usar \"${searchQuery.trim()}\" (Global)",
                                "Utiliser « ${searchQuery.trim()} » (Monde)"
                            )
                        )
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(filteredCities, key = { "${it.countryCode}_${it.label}" }) { city ->
                        val flag = when (city.countryCode) {
                            "ZA" -> "🇿🇦"
                            "MZ" -> "🇲🇿"
                            "AO" -> "🇦🇴"
                            else -> "🌍"
                        }
                        val selected = profile.preferredLocation == city.label
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onSelectCityLocation(
                                        city.label,
                                        DeviceCoordinates(city.latitude, city.longitude)
                                    )
                                    showLocationSheet = false
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = {
                                    onSelectCityLocation(
                                        city.label,
                                        DeviceCoordinates(city.latitude, city.longitude)
                                    )
                                    showLocationSheet = false
                                }
                            )
                            Spacer(Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$flag  ${city.label}",
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = city.provinceOrRegion,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extra.mutedText
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
