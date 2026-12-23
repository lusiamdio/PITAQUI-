package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.location.openGoogleMapsDirections
import com.example.location.openGoogleMapsPlace
import com.example.data.model.DailyDishAvailability
import com.example.data.model.MenuItemEntity
import com.example.data.model.PromotionEntity
import com.example.data.model.RankingEngine
import com.example.data.model.RestaurantCategories
import com.example.data.model.RestaurantEntity
import com.example.data.model.RestaurantRankingMode
import com.example.data.model.ReviewEntity
import com.example.ui.components.EmptyStateView
import com.example.ui.components.RestaurantCard
import com.example.ui.components.RestaurantRankingBar
import com.example.ui.layout.AdaptiveCardRow
import com.example.ui.layout.LocalWindowSizeClass
import com.example.ui.theme.LocalPitaquiColors
import com.example.util.tr
import kotlin.math.roundToInt

@Composable
fun DiscoverScreen(
    restaurants: List<RestaurantEntity>,
    menuItems: List<MenuItemEntity>,
    promotions: List<PromotionEntity>,
    reviews: List<ReviewEntity> = emptyList(),
    isTouristMode: Boolean = false,
    favoriteIds: Set<Long>,
    searchQuery: String,
    selectedCategory: String,
    onSearchChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onRestaurantClick: (Long) -> Unit,
    onReserveClick: (Long) -> Unit
) {
    val extra = LocalPitaquiColors.current
    val windowSize = LocalWindowSizeClass.current
    var isMapView by remember { mutableStateOf(false) }
    var activeFilter by remember { mutableStateOf("Próximo de mim") }
    var rankingMode by remember(isTouristMode) {
        mutableStateOf(if (isTouristMode) RestaurantRankingMode.TOURIST_PICKS else RestaurantRankingMode.FEATURED)
    }
    var selectedMapRestaurantId by remember { mutableStateOf<Long?>(null) }

    val quickFilters = listOf(
        "Próximo de mim",
        "Aberto agora",
        "Turistas",
        "Menor preço",
        "Mais bem avaliados",
        "Prato do dia",
        "Promoções"
    )
    val reviewsByRest = remember(reviews) { reviews.filter { !it.flagged }.groupBy { it.restaurantId } }

    val filtered = remember(restaurants, menuItems, promotions, reviewsByRest, searchQuery, selectedCategory, activeFilter, rankingMode, isTouristMode) {
        val dailyRestIds = menuItems
            .filter { it.isDailyDish && it.computedAvailability() != DailyDishAvailability.SOLD_OUT }
            .map { it.restaurantId }.toSet()
        val promoRestIds = promotions.filter { it.active }.map { it.restaurantId }.toSet()

        restaurants
            .filter { it.isApproved && !it.isSuspended }
            .filter { r ->
                if (searchQuery.isBlank()) true
                else {
                    val q = searchQuery.lowercase()
                    r.name.lowercase().contains(q) ||
                        r.category.lowercase().contains(q) ||
                        r.neighborhood.lowercase().contains(q) ||
                        r.specialty.lowercase().contains(q) ||
                        menuItems.any { it.restaurantId == r.id && it.name.lowercase().contains(q) }
                }
            }
            .filter { r ->
                if (selectedCategory == "Todos") true else r.category == selectedCategory
            }
            .filter { r ->
                when (activeFilter) {
                    "Aberto agora" -> r.isOpen
                    "Turistas" -> r.isTouristFriendly || RankingEngine.spokenLanguagesList(r).size > 1
                    "Prato do dia" -> r.id in dailyRestIds
                    "Promoções" -> r.id in promoRestIds
                    else -> true
                }
            }
            .let { list ->
                when (activeFilter) {
                    "Menor preço" -> list.sortedBy { it.avgPriceKz }
                    "Mais bem avaliados" -> list.sortedByDescending { it.rating }
                    else -> RankingEngine.rankRestaurants(
                        restaurants = list,
                        mode = rankingMode,
                        reviewsByRestaurant = reviewsByRest,
                        touristModeActive = isTouristMode
                    )
                }
            }
    }

    val quickFilterLabels = mapOf(
        "Próximo de mim" to tr("Near me", "Próximo de mim", "Près de moi"),
        "Aberto agora" to tr("Open now", "Aberto agora", "Ouvert"),
        "Turistas" to tr("Tourist-friendly", "Para turistas", "Touristes"),
        "Menor preço" to tr("Lowest price", "Menor preço", "Prix croissant"),
        "Mais bem avaliados" to tr("Top rated", "Mais bem avaliados", "Mieux notés"),
        "Prato do dia" to tr("Daily dish", "Prato do dia", "Plat du jour"),
        "Promoções" to tr("Deals", "Promoções", "Promotions")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    tr("Discover Restaurants", "Descobrir Restaurantes", "Découvrir les restaurants"),
                    style = MaterialTheme.typography.headlineMedium
                )
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text(tr("Search restaurant, dish or neighborhood...", "Pesquisar restaurante, prato ou bairro...", "Rechercher un restaurant, plat ou quartier...")) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Filled.Close, contentDescription = tr("Clear search", "Limpar pesquisa", "Effacer la recherche"))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("discover_search_input")
            )

            if (!windowSize.isExpanded) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp)) {
                    SegmentedButton(
                        selected = !isMapView,
                        onClick = { isMapView = false },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        icon = { Icon(Icons.Filled.FormatListBulleted, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.testTag("discover_list_toggle")
                    ) {
                        Text(tr("List (${filtered.size})", "Lista (${filtered.size})", "Liste (${filtered.size})"))
                    }
                    SegmentedButton(
                        selected = isMapView,
                        onClick = { isMapView = true },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        icon = { Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.testTag("discover_map_toggle")
                    ) {
                        Text(tr("Map", "Mapa", "Carte"))
                    }
                }
            }
        }

        // Ranking selector (Most Visited, Hidden Gems, Best Time, Tourist Picks)
        RestaurantRankingBar(
            selectedMode = rankingMode,
            onSelectMode = { rankingMode = it },
            modifier = Modifier.padding(bottom = 4.dp)
        )

        // Quick filters
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(quickFilters) { filter ->
                FilterChip(
                    selected = activeFilter == filter,
                    onClick = { activeFilter = filter },
                    label = { Text(quickFilterLabels[filter] ?: filter) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        // Category filter chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(listOf("Todos") + RestaurantCategories.all) { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { onCategoryChange(cat) },
                    label = { Text(localizeCategory(cat), style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        if (filtered.isEmpty()) {
            EmptyStateView(
                icon = { Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                title = if (restaurants.isEmpty()) {
                    tr("No published restaurants", "Sem restaurantes publicados", "Aucun restaurant publié")
                } else {
                    tr("No restaurants found", "Nenhum restaurante encontrado", "Aucun restaurant trouvé")
                },
                subtitle = if (restaurants.isEmpty()) {
                    tr(
                        "Approved restaurants in your area will appear here with menus, hours, and bookings.",
                        "Os restaurantes aprovados na sua região aparecerão aqui com menus, horários e reservas.",
                        "Les restaurants approuvés dans votre région apparaîtront ici avec menus, horaires et réservations."
                    )
                } else {
                    tr(
                        "Try clearing your filters or searching another dish or neighborhood.",
                        "Experimente limpar os filtros ou pesquisar outro prato ou bairro.",
                        "Essayez d'effacer les filtres ou de rechercher un autre plat ou quartier."
                    )
                },
                actionLabel = if (restaurants.isEmpty()) null else tr("Clear filters", "Limpar filtros", "Effacer les filtres"),
                onAction = {
                    onSearchChange("")
                    onCategoryChange("Todos")
                    activeFilter = "Próximo de mim"
                }
            )
        } else if (windowSize.isExpanded) {
            // Canonical tablet List + Interactive Map split view
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.weight(0.48f).fillMaxHeight()
                ) {
                    items(filtered, key = { it.id }) { rest ->
                        RestaurantCard(
                            restaurant = rest,
                            isFavorite = rest.id in favoriteIds,
                            onToggleFavorite = { onToggleFavorite(rest.id) },
                            onViewClick = {
                                selectedMapRestaurantId = rest.id
                                onRestaurantClick(rest.id)
                            },
                            onReserveClick = { onReserveClick(rest.id) }
                        )
                    }
                }
                DiscoverMapPane(
                    filtered = filtered,
                    selectedMapRestaurantId = selectedMapRestaurantId,
                    onSelectPin = { selectedMapRestaurantId = it },
                    onRestaurantClick = onRestaurantClick,
                    onReserveClick = onReserveClick,
                    modifier = Modifier.weight(0.52f).fillMaxHeight().padding(bottom = 16.dp)
                )
            }
        } else if (!isMapView) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (windowSize.isWide) {
                    val cols = windowSize.cardColumns
                    items(filtered.chunked(cols), key = { row -> "disc_row_${row.joinToString("_") { it.id.toString() }}" }) { rowItems ->
                        AdaptiveCardRow(
                            rowItems = rowItems,
                            columns = cols,
                            horizontalSpacing = 14.dp
                        ) { rest ->
                            RestaurantCard(
                                restaurant = rest,
                                isFavorite = rest.id in favoriteIds,
                                onToggleFavorite = { onToggleFavorite(rest.id) },
                                onViewClick = { onRestaurantClick(rest.id) },
                                onReserveClick = { onReserveClick(rest.id) }
                            )
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { rest ->
                        RestaurantCard(
                            restaurant = rest,
                            isFavorite = rest.id in favoriteIds,
                            onToggleFavorite = { onToggleFavorite(rest.id) },
                            onViewClick = { onRestaurantClick(rest.id) },
                            onReserveClick = { onReserveClick(rest.id) }
                        )
                    }
                }
            }
        } else {
            DiscoverMapPane(
                filtered = filtered,
                selectedMapRestaurantId = selectedMapRestaurantId,
                onSelectPin = { selectedMapRestaurantId = it },
                onRestaurantClick = onRestaurantClick,
                onReserveClick = onReserveClick,
                modifier = Modifier.fillMaxSize().padding(16.dp)
            )
        }
    }
}

@Composable
private fun DiscoverMapPane(
    filtered: List<RestaurantEntity>,
    selectedMapRestaurantId: Long?,
    onSelectPin: (Long) -> Unit,
    onRestaurantClick: (Long) -> Unit,
    onReserveClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extra = LocalPitaquiColors.current
    val activeRest = filtered.find { it.id == selectedMapRestaurantId } ?: filtered.first()
    val coords = remember(filtered) {
        filtered.mapNotNull { r ->
            if (r.latitude != 0.0 && r.longitude != 0.0) r.latitude to r.longitude else null
        }
    }
    val hasGpsBounds = coords.size >= 2
    val minLat = coords.minOfOrNull { it.first } ?: -8.98
    val maxLat = coords.maxOfOrNull { it.first } ?: -8.76
    val minLng = coords.minOfOrNull { it.second } ?: 13.15
    val maxLng = coords.maxOfOrNull { it.second } ?: 13.38
    val latSpan = (maxLat - minLat).coerceAtLeast(0.02)
    val lngSpan = (maxLng - minLng).coerceAtLeast(0.02)

    Box(modifier = modifier) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, extra.cardBorder),
            modifier = Modifier.fillMaxSize()
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val mapW = constraints.maxWidth.toFloat()
                val mapH = constraints.maxHeight.toFloat()

                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Land background
                    drawRect(color = Color(0xFFF3EFE8))
                    // Atlantic Ocean / Baía de Luanda
                    val seaPath = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(size.width * 0.48f, 0f)
                        cubicTo(
                            size.width * 0.36f, size.height * 0.25f,
                            size.width * 0.56f, size.height * 0.48f,
                            size.width * 0.25f, size.height * 0.72f
                        )
                        lineTo(0f, size.height)
                        close()
                    }
                    drawPath(seaPath, color = Color(0xFFCDE6F5))
                    // Main roads schematic
                    val roadColor = Color(0xFFFFFFFF)
                    drawLine(roadColor, Offset(size.width * 0.45f, 0f), Offset(size.width * 0.85f, size.height), strokeWidth = 10f)
                    drawLine(roadColor, Offset(size.width * 0.2f, size.height * 0.3f), Offset(size.width, size.height * 0.36f), strokeWidth = 8f)
                    drawLine(roadColor, Offset(size.width * 0.3f, size.height * 0.62f), Offset(size.width, size.height * 0.58f), strokeWidth = 8f)
                    drawLine(roadColor, Offset(size.width * 0.58f, 0f), Offset(size.width * 0.52f, size.height), strokeWidth = 7f)
                }

                // Map header badge + Open full Google Maps action
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.94f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            tr(
                                "${if (hasGpsBounds) "GPS map" else "City map"} (${filtered.size} places)",
                                "${if (hasGpsBounds) "Mapa GPS" else "Mapa"} (${filtered.size} locais)",
                                "${if (hasGpsBounds) "Carte GPS" else "Carte"} (${filtered.size} lieux)"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF171717),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                        shape = RoundedCornerShape(12.dp),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .clickable {
                                openGoogleMapsPlace(
                                    context = context,
                                    name = activeRest.name,
                                    latitude = activeRest.latitude.takeIf { it != 0.0 },
                                    longitude = activeRest.longitude.takeIf { it != 0.0 },
                                    address = activeRest.address
                                )
                            }
                            .testTag("discover_open_google_maps")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.Map, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Text(
                                "Google Maps",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF171717),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Interactive pins mapped via real GPS bounds when available
                filtered.forEachIndexed { index, rest ->
                    val useGps = hasGpsBounds && rest.latitude != 0.0 && rest.longitude != 0.0
                    val relX = if (useGps) {
                        (0.14f + ((rest.longitude - minLng) / lngSpan).toFloat() * 0.72f).coerceIn(0.08f, 0.86f)
                    } else when (rest.neighborhood) {
                        "Ilha do Cabo" -> 0.30f
                        "Ingombota" -> 0.50f
                        "Miramar" -> 0.68f
                        "Maianga" -> 0.56f
                        "Alvalade" -> 0.64f
                        "Talatona" -> 0.40f
                        "Kilamba" -> 0.72f
                        else -> 0.44f + (index % 3) * 0.14f
                    }
                    val relY = if (useGps) {
                        (0.18f + (1f - ((rest.latitude - minLat) / latSpan).toFloat()) * 0.48f).coerceIn(0.14f, 0.66f)
                    } else when (rest.neighborhood) {
                        "Ilha do Cabo" -> 0.16f
                        "Miramar" -> 0.24f
                        "Ingombota" -> 0.34f
                        "Maianga" -> 0.44f
                        "Alvalade" -> 0.50f
                        "Talatona" -> 0.60f
                        "Kilamba" -> 0.56f
                        else -> 0.24f + (index % 4) * 0.12f
                    }
                    val isSelected = activeRest.id == rest.id
                    val pinX = (relX * mapW).roundToInt().coerceIn(8, (mapW - 90f).roundToInt().coerceAtLeast(8))
                    val pinY = (relY * mapH).roundToInt().coerceIn(58, (mapH - 190f).roundToInt().coerceAtLeast(58))
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset { IntOffset(pinX, pinY) }
                            .clickable { onSelectPin(rest.id) },
                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color(0xFF171717),
                        shape = CircleShape,
                        shadowElevation = if (isSelected) 8.dp else 3.dp,
                        border = BorderStroke(2.dp, Color.White)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                Icons.Filled.LocationOn,
                                contentDescription = rest.name,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${rest.rating}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Selected restaurant preview card floating at bottom of map
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth().clickable { onRestaurantClick(activeRest.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(activeRest.name, style = MaterialTheme.typography.titleMedium)
                                Text("${activeRest.neighborhood} • ${activeRest.distanceKm} km • ★ ${activeRest.rating}", style = MaterialTheme.typography.bodySmall, color = extra.mutedText)
                                Text(activeRest.priceBand, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.size(8.dp))
                            IconButton(
                                onClick = {
                                    openGoogleMapsDirections(
                                        context = context,
                                        latitude = activeRest.latitude.takeIf { it != 0.0 },
                                        longitude = activeRest.longitude.takeIf { it != 0.0 },
                                        destinationLabel = activeRest.name
                                    )
                                },
                                modifier = Modifier.testTag("discover_directions_btn")
                            ) {
                                Icon(
                                    Icons.Filled.Directions,
                                    contentDescription = tr("Directions in Google Maps", "Direções no Google Maps", "Itinéraire Google Maps"),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.clickable { onReserveClick(activeRest.id) }
                            ) {
                                Text(
                                    tr("Reserve", "Reservar", "Réserver"),
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
