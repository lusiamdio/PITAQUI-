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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import com.example.data.model.LuandaLocations
import com.example.data.model.MenuItemEntity
import com.example.data.model.PromotionEntity
import com.example.data.model.RestaurantCategories
import com.example.data.model.RestaurantEntity
import com.example.data.model.UserProfile
import com.example.location.DeviceCoordinates
import com.example.location.fetchCurrentCoordinates
import com.example.location.hasLocationPermission
import com.example.ui.components.DailyDishHorizontalCard
import com.example.ui.components.PitaquiBrandLogo
import com.example.ui.components.RestaurantCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.resolveFoodDrawable
import com.example.ui.theme.LocalPitaquiColors
import kotlinx.coroutines.launch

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
    favoriteIds: Set<Long>,
    unreadNotifications: Int,
    profile: UserProfile,
    onSelectLocation: (String) -> Unit,
    onGpsLocationFound: (DeviceCoordinates) -> Unit,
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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showLocationSheet by remember { mutableStateOf(false) }
    var isFetchingGps by remember { mutableStateOf(false) }
    var gpsStatusMessage by remember { mutableStateOf<String?>(null) }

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
                gpsStatusMessage = "Não foi possível obter as coordenadas GPS. Seleccione manualmente o bairro abaixo."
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
            gpsStatusMessage = "Permissão de localização recusada. Pode escolher manualmente o bairro."
        }
    }

    val approvedRestaurants = remember(restaurants) {
        restaurants.filter { it.isApproved && !it.isSuspended }
    }
    val dailyDishes = remember(menuItems) {
        menuItems.filter { it.isDailyDish && it.computedAvailability() != DailyDishAvailability.SOLD_OUT }
    }
    val nearby = remember(approvedRestaurants) {
        approvedRestaurants.sortedBy { it.distanceKm }.take(4)
    }
    val popular = remember(approvedRestaurants) {
        approvedRestaurants.sortedByDescending { it.isSponsored }.take(4)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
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
                            contentDescription = "Localização actual",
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
                            Icon(Icons.Filled.Notifications, contentDescription = "Notificações")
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
                                contentDescription = "Perfil",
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
                            contentDescription = "Pesquisar",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Que prato procura hoje?",
                            style = MaterialTheme.typography.bodyLarge,
                            color = extra.mutedText
                        )
                    }
                }
            }
        }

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
                    contentDescription = "Gastronomia em Luanda",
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
                            text = "Luanda • Sua fome, nosso guia",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "Está com fome?\nDescubra onde comer.",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Text(
                        text = "${approvedRestaurants.size} restaurantes • ${dailyDishes.size} pratos do dia hoje",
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
                            text = "\"Quero almoçar em Luanda por menos de 5.000 Kz\"",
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
                            text = "Perguntar",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Categories (All 12)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = "Categorias",
                    actionLabel = "Ver todas",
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
                                    text = category,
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
                    title = "Prato do Dia",
                    actionLabel = if (dailyDishes.isNotEmpty()) "Comparar" else null,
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
                            Text("Sem pratos do dia publicados", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Os pratos publicados pelos restaurantes parceiros aparecerão aqui em tempo real.",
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
                        title = "Promoções",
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

        // Restaurantes Próximos
        item {
            SectionHeader(
                title = "Restaurantes Próximos",
                actionLabel = if (nearby.isNotEmpty()) "Ver mapa" else null,
                onActionClick = onOpenDiscover,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        if (nearby.isEmpty()) {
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
                        Text("Nenhum restaurante disponível ainda", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Assim que restaurantes parceiros forem aprovados na sua região, aparecerão aqui com menus, preços e reservas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = extra.mutedText
                        )
                    }
                }
            }
        } else {
            items(nearby, key = { "nearby_${it.id}" }) { restaurant ->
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
                    title = "Mais Populares",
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
                                                "Patrocinado",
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

    if (showLocationSheet) {
        ModalBottomSheet(onDismissRequest = { showLocationSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Escolher localização em Luanda", style = MaterialTheme.typography.titleLarge)
                Text(
                    "A geolocalização GPS é opcional. Use o GPS para calcular distâncias reais ou seleccione manualmente o bairro.",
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
                        .height(48.dp)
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
                            contentDescription = "Usar GPS",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (isFetchingGps) "A obter localização..." else "Usar minha localização GPS",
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
                var customCity by remember { mutableStateOf("") }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = customCity,
                        onValueChange = { customCity = it },
                        label = { Text("Outra cidade / bairro") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (customCity.isNotBlank()) {
                                onSelectLocation(customCity.trim())
                                showLocationSheet = false
                            }
                        },
                        enabled = customCity.isNotBlank(),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Definir", color = Color.White)
                    }
                }
                Spacer(Modifier.height(4.dp))
                LuandaLocations.neighborhoods.forEach { loc ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSelectLocation(loc)
                                showLocationSheet = false
                            }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = profile.preferredLocation == loc,
                            onClick = {
                                onSelectLocation(loc)
                                showLocationSheet = false
                            }
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(loc, style = MaterialTheme.typography.bodyLarge)
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
