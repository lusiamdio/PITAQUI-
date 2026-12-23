package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.ThumbUp
import com.example.location.openGoogleMapsDirections
import com.example.location.openGoogleMapsPlace
import com.example.data.model.CartItem
import com.example.data.model.DishReviewEntity
import com.example.data.model.FulfillmentType
import com.example.data.model.MenuItemEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.PromotionEntity
import com.example.data.model.RankingEngine
import com.example.data.model.ReservationEntity
import com.example.data.model.RestaurantEntity
import com.example.data.model.ReviewEntity
import com.example.data.model.UserProfile
import com.example.data.model.parseHexColor
import com.example.location.DeviceCoordinates
import com.example.ui.components.AvailabilityBadge
import com.example.ui.components.BestTimeBadge
import com.example.ui.components.DishReviewBottomSheet
import com.example.ui.components.EngagementStatPillRow
import com.example.ui.components.OrderCheckoutSheet
import com.example.ui.components.StorefrontHeroBanner
import com.example.ui.components.TouristFriendlyChip
import com.example.ui.components.formatKz
import com.example.ui.components.resolveFoodDrawable
import com.example.ui.layout.AdaptiveCardRow
import com.example.ui.layout.LocalWindowSizeClass
import com.example.ui.theme.LocalPitaquiColors
import com.example.util.tr

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestaurantDetailScreen(
    restaurant: RestaurantEntity,
    menuItems: List<MenuItemEntity>,
    promotions: List<PromotionEntity>,
    reviews: List<ReviewEntity>,
    dishReviews: List<DishReviewEntity> = emptyList(),
    isFavorite: Boolean,
    isLiked: Boolean = false,
    likedDishIds: Set<Long> = emptySet(),
    recommendedDishIds: Set<Long> = emptySet(),
    profile: UserProfile,
    cartItems: Map<Long, CartItem>,
    cartBelongsToThisRestaurant: Boolean,
    autoOpenReserveSheet: Boolean = false,
    onBack: () -> Unit,
    onRecordedView: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleLike: () -> Unit = {},
    onShare: () -> Unit = {},
    onToggleDishLike: (Long) -> Unit = {},
    onToggleDishRecommend: (Long) -> Unit = {},
    onShareDish: (MenuItemEntity) -> Unit = {},
    onSubmitDishReview: (MenuItemEntity, Int, String, Boolean, String) -> Unit = { _, _, _, _, _ -> },
    onAddToCart: (MenuItemEntity) -> Unit,
    onRemoveFromCart: (Long) -> Unit,
    onPlaceOrder: (
        customerName: String,
        customerPhone: String,
        fulfillmentType: FulfillmentType,
        deliveryAddress: String,
        deliveryCoords: DeviceCoordinates?,
        paymentMethod: PaymentMethod,
        paymentReference: String,
        notes: String
    ) -> Unit,
    onCreateReservation: (
        guestName: String,
        guestPhone: String,
        dateLabel: String,
        timeSlot: String,
        partySize: Int,
        notes: String,
        onDone: (Result<ReservationEntity>) -> Unit
    ) -> Unit,
    onSubmitReview: (food: Int, service: Int, ambiance: Int, value: Int, comment: String) -> Unit
) {
    val context = LocalContext.current
    val extra = LocalPitaquiColors.current
    val windowSize = LocalWindowSizeClass.current
    val storefrontAccent = remember(restaurant.brandColorHex) {
        parseHexColor(restaurant.brandColorHex, Color(0xFFFF6B2C))
    }
    var showReserveSheet by remember { mutableStateOf(autoOpenReserveSheet) }
    var showCheckoutSheet by remember { mutableStateOf(false) }
    var showReviewSheet by remember { mutableStateOf(false) }
    var reviewTargetDish by remember { mutableStateOf<MenuItemEntity?>(null) }
    var selectedMenuCat by remember { mutableStateOf("Todos") }

    val activeCartList = remember(cartItems, cartBelongsToThisRestaurant) {
        if (cartBelongsToThisRestaurant) cartItems.values.toList() else emptyList()
    }
    val cartCount = remember(activeCartList) { activeCartList.sumOf { it.quantity } }
    val cartSubtotal = remember(activeCartList) { activeCartList.sumOf { it.dish.priceKz * it.quantity } }

    LaunchedEffect(restaurant.id) {
        onRecordedView()
    }

    val restMenu = remember(menuItems, restaurant.id) { menuItems.filter { it.restaurantId == restaurant.id } }
    val restPromos = remember(promotions, restaurant.id) { promotions.filter { it.restaurantId == restaurant.id && it.active } }
    val restReviews = remember(reviews, restaurant.id) { reviews.filter { it.restaurantId == restaurant.id && !it.flagged } }
    val dishReviewsByDish = remember(dishReviews) { dishReviews.groupBy { it.dishId } }
    val menuCategories = remember(restMenu) { listOf("Todos") + restMenu.map { it.category }.distinct() }
    val visibleMenu = remember(restMenu, selectedMenuCat) {
        if (selectedMenuCat == "Todos") restMenu else restMenu.filter { it.category == selectedMenuCat }
    }

    Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = windowSize.contentMaxWidth),
            contentPadding = PaddingValues(bottom = 104.dp)
        ) {
            // Premium Branded Storefront Hero Header
            item {
                StorefrontHeroBanner(
                    restaurant = restaurant,
                    isFavorite = isFavorite,
                    onBack = onBack,
                    onToggleFavorite = onToggleFavorite
                )
            }

            // Key Info Card
            item {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(restaurant.description, style = MaterialTheme.typography.bodyLarge, color = extra.mutedText)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            color = extra.orangeSoft,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Icon(Icons.Filled.Star, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    Text("${restaurant.rating}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                }
                                Text(
                                    tr("${restReviews.size} reviews", "${restReviews.size} avaliações", "${restReviews.size} avis"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extra.mutedText
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${restaurant.distanceKm} km", style = MaterialTheme.typography.titleMedium)
                                Text(tr("Distance", "Distância", "Distance"), style = MaterialTheme.typography.labelSmall, color = extra.mutedText)
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    tr("${restaurant.capacity} seats", "${restaurant.capacity} lug.", "${restaurant.capacity} pl."),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(tr("Capacity", "Capacidade", "Capacité"), style = MaterialTheme.typography.labelSmall, color = extra.mutedText)
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, extra.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text(restaurant.address, style = MaterialTheme.typography.bodyMedium)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text(
                                    tr("Hours: ${restaurant.openingHours}", "Horário: ${restaurant.openingHours}", "Horaires : ${restaurant.openingHours}"),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text("${restaurant.phone} • ${restaurant.email}", style = MaterialTheme.typography.bodyMedium)
                            }
                            Text(
                                tr("Price range: ${restaurant.priceBand}", "Faixa de preços: ${restaurant.priceBand}", "Gamme de prix : ${restaurant.priceBand}"),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        openGoogleMapsPlace(
                                            context = context,
                                            name = restaurant.name,
                                            latitude = restaurant.latitude.takeIf { it != 0.0 },
                                            longitude = restaurant.longitude.takeIf { it != 0.0 },
                                            address = restaurant.address
                                        )
                                    },
                                    modifier = Modifier.weight(1f).testTag("detail_google_maps_btn")
                                ) {
                                    Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Google Maps", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                }
                                Button(
                                    onClick = {
                                        openGoogleMapsDirections(
                                            context = context,
                                            latitude = restaurant.latitude.takeIf { it != 0.0 },
                                            longitude = restaurant.longitude.takeIf { it != 0.0 },
                                            destinationLabel = restaurant.name
                                        )
                                    },
                                    modifier = Modifier.weight(1f).testTag("detail_directions_btn")
                                ) {
                                    Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(tr("Directions", "Direções", "Itinéraire"), maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }

                    // Engagement Bar: Like, Share, Best Time to Visit
                    val bestTimeWindow = RankingEngine.computeBestTimeWindowLabel(restaurant, restReviews)
                    val langs = RankingEngine.spokenLanguagesList(restaurant)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, extra.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                EngagementStatPillRow(
                                    viewsCount = restaurant.viewsCount,
                                    likesCount = restaurant.likesCount,
                                    sharesCount = restaurant.sharesCount,
                                    commentsCount = restReviews.size
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    OutlinedButton(
                                        onClick = onToggleLike,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.height(48.dp).testTag("detail_like_btn")
                                    ) {
                                        Icon(
                                            imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                            contentDescription = tr("Like", "Gostar", "Aimer"),
                                            tint = if (isLiked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(tr("Like", "Gosto", "J'aime"))
                                    }
                                    OutlinedButton(
                                        onClick = onShare,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.height(48.dp).testTag("detail_share_btn")
                                    ) {
                                        Icon(Icons.Filled.Share, contentDescription = tr("Share", "Partilhar", "Partager"), modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                BestTimeBadge(label = bestTimeWindow)
                                if (restaurant.isTouristFriendly || langs.size > 1) {
                                    TouristFriendlyChip(languages = langs)
                                }
                            }
                        }
                    }

                    // Tourist Essentials Card (shown when Tourist Mode active or venue is tourist-friendly)
                    if (profile.isTouristMode || restaurant.isTouristFriendly) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = extra.infoSoft,
                            border = BorderStroke(1.dp, extra.info.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth().testTag("tourist_essentials_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.Translate, contentDescription = null, tint = extra.info, modifier = Modifier.size(18.dp))
                                    Text(
                                        tr("Tourist Guide Tips", "Guia para Turistas", "Conseils aux touristes"),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = extra.info,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    tr(
                                        "Languages spoken: ${langs.joinToString(", ")}",
                                        "Idiomas falados: ${langs.joinToString(", ")}",
                                        "Langues parlées : ${langs.joinToString(", ")}"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    tr(
                                        "Best time to visit: $bestTimeWindow (based on guest visits & reviews)",
                                        "Melhor horário para visitar: $bestTimeWindow (baseado em visitas e avaliações)",
                                        "Meilleur moment : $bestTimeWindow (selon les visites et avis)"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    tr(
                                        "Accepted payments: ${restaurant.paymentMethodsCsv.replace("_", " ").replace(",", " • ")}",
                                        "Pagamentos aceites: ${restaurant.paymentMethodsCsv.replace("_", " ").replace(",", " • ")}",
                                        "Paiements acceptés : ${restaurant.paymentMethodsCsv.replace("_", " ").replace(",", " • ")}"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extra.mutedText
                                )
                            }
                        }
                    }
                }
            }

            // Promotions
            if (restPromos.isNotEmpty()) {
                item {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(tr("Active Promotions", "Promoções Activas", "Promotions actives"), style = MaterialTheme.typography.titleLarge)
                        restPromos.forEach { promo ->
                            Surface(
                                color = extra.orangeSoft,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(promo.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                        Text("${promo.subtitle} • ${promo.validUntil}", style = MaterialTheme.typography.bodySmall, color = extra.mutedText)
                                    }
                                    Surface(color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(8.dp)) {
                                        Text(
                                            promo.discountLabel,
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Menu Header & Categories
            item {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    Text(
                        tr("Full Menu (${restMenu.size})", "Menu Completo (${restMenu.size})", "Menu complet (${restMenu.size})"),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(menuCategories) { cat ->
                            FilterChip(
                                selected = selectedMenuCat == cat,
                                onClick = { selectedMenuCat = cat },
                                label = { Text(if (cat == "Todos") tr("All", "Todos", "Tous") else cat) }
                            )
                        }
                    }
                }
            }

            val menuCols = windowSize.cardColumns
            if (menuCols == 1) {
                items(visibleMenu, key = { it.id }) { item ->
                    val qty = if (cartBelongsToThisRestaurant) cartItems[item.id]?.quantity ?: 0 else 0
                    DetailMenuItemCard(
                        item = item,
                        qty = qty,
                        storefrontAccent = storefrontAccent,
                        isLiked = item.id in likedDishIds,
                        isRecommended = item.id in recommendedDishIds,
                        reviewCount = maxOf(item.reviewCount, dishReviewsByDish[item.id]?.size ?: 0),
                        onToggleLike = { onToggleDishLike(item.id) },
                        onToggleRecommend = { onToggleDishRecommend(item.id) },
                        onShare = { onShareDish(item) },
                        onOpenReviews = { reviewTargetDish = item },
                        onAddToCart = onAddToCart,
                        onRemoveFromCart = onRemoveFromCart,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
            } else {
                val menuRows = visibleMenu.chunked(menuCols)
                items(menuRows, key = { row -> row.joinToString(",") { it.id.toString() } }) { row ->
                    AdaptiveCardRow(
                        rowItems = row,
                        columns = menuCols,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    ) { item ->
                        val qty = if (cartBelongsToThisRestaurant) cartItems[item.id]?.quantity ?: 0 else 0
                        DetailMenuItemCard(
                            item = item,
                            qty = qty,
                            storefrontAccent = storefrontAccent,
                            isLiked = item.id in likedDishIds,
                            isRecommended = item.id in recommendedDishIds,
                            reviewCount = maxOf(item.reviewCount, dishReviewsByDish[item.id]?.size ?: 0),
                            onToggleLike = { onToggleDishLike(item.id) },
                            onToggleRecommend = { onToggleDishRecommend(item.id) },
                            onShare = { onShareDish(item) },
                            onOpenReviews = { reviewTargetDish = item },
                            onAddToCart = onAddToCart,
                            onRemoveFromCart = onRemoveFromCart
                        )
                    }
                }
            }

            // Reviews Section
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(tr("Reviews (${restReviews.size})", "Avaliações (${restReviews.size})", "Avis (${restReviews.size})"), style = MaterialTheme.typography.titleLarge)
                        OutlinedButton(
                            onClick = { showReviewSheet = true },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("write_review_btn")
                        ) {
                            Icon(Icons.Outlined.RateReview, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tr("Review", "Avaliar", "Noter"))
                        }
                    }

                    restReviews.forEach { review ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, extra.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(review.authorName, style = MaterialTheme.typography.titleSmall)
                                        if (review.verified) {
                                            Icon(Icons.Filled.Verified, contentDescription = tr("Verified", "Verificada", "Vérifié"), tint = extra.success, modifier = Modifier.size(15.dp))
                                        }
                                    }
                                    Text("★ ${review.overallRating}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                                Text(review.comment, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    tr(
                                        "Food ${review.foodRating} • Service ${review.serviceRating} • Ambiance ${review.ambianceRating} • Value ${review.valueRating}",
                                        "Comida ${review.foodRating} • Serviço ${review.serviceRating} • Ambiente ${review.ambianceRating} • Preço ${review.valueRating}",
                                        "Cuisine ${review.foodRating} • Service ${review.serviceRating} • Ambiance ${review.ambianceRating} • Prix ${review.valueRating}"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extra.mutedText
                                )
                            }
                        }
                    }
                }
            }
        }

        // Fixed Bottom Reserve + Live Order Cart CTA
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            shadowElevation = 10.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                OutlinedButton(
                    onClick = { showReserveSheet = true },
                    modifier = Modifier.weight(if (cartCount > 0) 0.44f else 1f).height(50.dp).testTag("detail_reserve_cta"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, storefrontAccent.copy(alpha = 0.6f))
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp), tint = storefrontAccent)
                    Spacer(Modifier.width(6.dp))
                    Text(tr("Reserve", "Reservar", "Réserver"), color = storefrontAccent, maxLines = 1)
                }
                if (cartCount > 0) {
                    Button(
                        onClick = { showCheckoutSheet = true },
                        modifier = Modifier.weight(0.56f).height(50.dp).testTag("detail_checkout_cta"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = storefrontAccent)
                    ) {
                        Icon(Icons.Filled.ShoppingBag, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Order ($cartCount) • ${formatKz(cartSubtotal)}", "Pedir ($cartCount) • ${formatKz(cartSubtotal)}", "Commander ($cartCount) • ${formatKz(cartSubtotal)}"), color = Color.White, maxLines = 1)
                    }
                }
                }
            }
        }
    }

    if (showCheckoutSheet && activeCartList.isNotEmpty()) {
        OrderCheckoutSheet(
            restaurant = restaurant,
            cartItems = activeCartList,
            profile = profile,
            onDismiss = { showCheckoutSheet = false },
            onPlaceOrder = { name, phone, fulfillment, address, coords, method, ref, notes ->
                onPlaceOrder(name, phone, fulfillment, address, coords, method, ref, notes)
                showCheckoutSheet = false
            }
        )
    }

    if (showReserveSheet) {
        ReservationBookingSheet(
            restaurant = restaurant,
            profile = profile,
            onDismiss = { showReserveSheet = false },
            onConfirm = { name, phone, date, time, people, notes ->
                onCreateReservation(name, phone, date, time, people, notes) { result ->
                    if (result.isSuccess) showReserveSheet = false
                }
            }
        )
    }

    if (showReviewSheet) {
        ReviewSubmissionSheet(
            restaurantName = restaurant.name,
            onDismiss = { showReviewSheet = false },
            onSubmit = { f, s, a, v, comment ->
                onSubmitReview(f, s, a, v, comment)
                showReviewSheet = false
            }
        )
    }

    reviewTargetDish?.let { target ->
        DishReviewBottomSheet(
            dish = target,
            existingReviews = dishReviewsByDish[target.id].orEmpty(),
            onDismiss = { reviewTargetDish = null },
            onSubmitReview = { rating, comment, recommended, slot ->
                onSubmitDishReview(target, rating, comment, recommended, slot)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReservationBookingSheet(
    restaurant: RestaurantEntity,
    profile: UserProfile,
    onDismiss: () -> Unit,
    onConfirm: (name: String, phone: String, date: String, time: String, people: Int, notes: String) -> Unit
) {
    val extra = LocalPitaquiColors.current
    val dates = listOf(
        tr("Today", "Hoje", "Aujourd'hui"),
        tr("Tomorrow", "Amanhã", "Demain"),
        tr("Thu", "Quinta", "Jeu"),
        tr("Fri", "Sexta", "Ven"),
        tr("Sat", "Sábado", "Sam")
    )
    val times = listOf("12:00", "12:30", "13:00", "13:30", "19:00", "19:30", "20:00", "21:00")

    var guestName by remember { mutableStateOf(if (profile.isGuest) "" else profile.fullName) }
    var guestPhone by remember { mutableStateOf(profile.phone) }
    var selectedDate by remember { mutableStateOf(dates.first()) }
    var selectedTime by remember { mutableStateOf("13:00") }
    var partySize by remember { mutableIntStateOf(2) }
    var notes by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                tr("Reserve at ${restaurant.name}", "Reservar em ${restaurant.name}", "Réserver chez ${restaurant.name}"),
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                tr(
                    "Your request stays Pending until the restaurant confirms availability (capacity: ${restaurant.capacity} seats).",
                    "O pedido fica Pendente até validação de disponibilidade pelo restaurante (capacidade: ${restaurant.capacity} lugares).",
                    "La demande reste En attente jusqu'à confirmation par le restaurant (capacité : ${restaurant.capacity} places)."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = extra.mutedText
            )

            Text(tr("Date", "Data", "Date"), style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(dates) { date ->
                    FilterChip(
                        selected = selectedDate == date,
                        onClick = { selectedDate = date },
                        label = { Text(date) }
                    )
                }
            }

            Text(tr("Time", "Horário", "Heure"), style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(times) { time ->
                    FilterChip(
                        selected = selectedTime == time,
                        onClick = { selectedTime = time },
                        label = { Text(time) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(tr("Party size", "Número de pessoas", "Nombre de personnes"), style = MaterialTheme.typography.labelLarge)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant) {
                        IconButton(onClick = { if (partySize > 1) partySize-- }) {
                            Icon(Icons.Filled.Remove, contentDescription = tr("Fewer guests", "Menos pessoas", "Moins"))
                        }
                    }
                    Text("$partySize", style = MaterialTheme.typography.titleLarge)
                    Surface(shape = CircleShape, color = extra.orangeSoft) {
                        IconButton(onClick = { if (partySize < 16) partySize++ }) {
                            Icon(Icons.Filled.Add, contentDescription = tr("More guests", "Mais pessoas", "Plus"), tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = guestName,
                onValueChange = { guestName = it },
                label = { Text(tr("Your name", "Seu nome", "Votre nom")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = guestPhone,
                onValueChange = { guestPhone = it },
                label = { Text(tr("Phone", "Telefone", "Téléphone")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(tr("Notes (optional)", "Observações (opcional)", "Remarques (optionnel)")) },
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { onConfirm(guestName, guestPhone, selectedDate, selectedTime, partySize, notes) },
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("confirm_reservation_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(tr("Send booking request", "Enviar pedido de reserva", "Envoyer la demande"), color = Color.White)
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReviewSubmissionSheet(
    restaurantName: String,
    onDismiss: () -> Unit,
    onSubmit: (food: Int, service: Int, ambiance: Int, value: Int, comment: String) -> Unit
) {
    var food by remember { mutableIntStateOf(5) }
    var service by remember { mutableIntStateOf(5) }
    var ambiance by remember { mutableIntStateOf(4) }
    var value by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }
    val defaultComment = tr("Great experience!", "Óptima experiência!", "Excellente expérience !")

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(tr("Review $restaurantName", "Avaliar $restaurantName", "Évaluer $restaurantName"), style = MaterialTheme.typography.titleLarge)
            RatingRow(tr("Food quality", "Qualidade da comida", "Qualité des plats"), food) { food = it }
            RatingRow(tr("Service", "Atendimento", "Service"), service) { service = it }
            RatingRow(tr("Ambiance", "Ambiente", "Ambiance"), ambiance) { ambiance = it }
            RatingRow(tr("Value for money", "Relação qualidade/preço", "Rapport qualité/prix"), value) { value = it }
            HorizontalDivider()
            OutlinedTextField(
                value = comment,
                onValueChange = { comment = it },
                label = { Text(tr("Share your experience", "Conte a sua experiência", "Partagez votre expérience")) },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { onSubmit(food, service, ambiance, value, comment.ifBlank { defaultComment }) },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(tr("Publish verified review", "Publicar avaliação verificada", "Publier l'avis vérifié"), color = Color.White)
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun DetailMenuItemCard(
    item: MenuItemEntity,
    qty: Int,
    storefrontAccent: Color,
    isLiked: Boolean = false,
    isRecommended: Boolean = false,
    reviewCount: Int = 0,
    onToggleLike: () -> Unit = {},
    onToggleRecommend: () -> Unit = {},
    onShare: () -> Unit = {},
    onOpenReviews: () -> Unit = {},
    onAddToCart: (MenuItemEntity) -> Unit,
    onRemoveFromCart: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalPitaquiColors.current
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, extra.cardBorder)
    ) {
        Column {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(resolveFoodDrawable(item.imageKey)),
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(86.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(item.category, style = MaterialTheme.typography.labelSmall, color = extra.mutedText)
                        if (item.isDailyDish) {
                            AvailabilityBadge(item.computedAvailability())
                        }
                    }
                    Text(item.name, style = MaterialTheme.typography.titleSmall)
                    Text(item.description, style = MaterialTheme.typography.bodySmall, color = extra.mutedText, maxLines = 2)
                    if (item.ingredients.isNotBlank()) {
                        Text(tr("Ingredients: ${item.ingredients}", "Ingredientes: ${item.ingredients}", "Ingrédients : ${item.ingredients}"), style = MaterialTheme.typography.labelSmall, color = extra.mutedText)
                    }
                    if (item.allergens.isNotBlank()) {
                        Text(tr("Allergens: ${item.allergens}", "Alergénios: ${item.allergens}", "Allergènes : ${item.allergens}"), style = MaterialTheme.typography.labelSmall, color = extra.danger)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            formatKz(item.priceKz),
                            style = MaterialTheme.typography.titleSmall,
                            color = storefrontAccent,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (item.isAvailable && !item.isExpired) {
                            if (qty == 0) {
                                Surface(
                                    color = storefrontAccent.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    IconButton(
                                        onClick = { onAddToCart(item) },
                                        modifier = Modifier.testTag("add_cart_${item.id}")
                                    ) {
                                        Icon(
                                            Icons.Filled.Add,
                                            contentDescription = tr("Add to order", "Adicionar ao pedido", "Ajouter"),
                                            tint = storefrontAccent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { onRemoveFromCart(item.id) }) {
                                        Icon(Icons.Filled.Remove, contentDescription = tr("Remove one", "Remover um", "Retirer"), modifier = Modifier.size(18.dp))
                                    }
                                    Text("$qty", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
                                    IconButton(onClick = { onAddToCart(item) }) {
                                        Icon(Icons.Filled.Add, contentDescription = tr("Add one", "Adicionar um", "Ajouter"), tint = storefrontAccent, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = extra.cardBorder)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleLike) {
                        Icon(
                            imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = tr("Like dish", "Gostar", "Aimer"),
                            tint = if (isLiked) MaterialTheme.colorScheme.primary else extra.mutedText,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Text("${item.likesCount}", style = MaterialTheme.typography.labelSmall, color = extra.mutedText)
                    IconButton(onClick = onToggleRecommend) {
                        Icon(
                            imageVector = if (isRecommended) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                            contentDescription = tr("Recommend", "Recomendar", "Recommander"),
                            tint = if (isRecommended) extra.success else extra.mutedText,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Text("${item.recommendationsCount}", style = MaterialTheme.typography.labelSmall, color = extra.mutedText)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onOpenReviews) {
                        Icon(
                            Icons.Outlined.RateReview,
                            contentDescription = tr("Review dish", "Avaliar prato", "Noter le plat"),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Text("$reviewCount", style = MaterialTheme.typography.labelSmall, color = extra.mutedText)
                    IconButton(onClick = onShare) {
                        Icon(
                            Icons.Filled.Share,
                            contentDescription = tr("Share dish", "Partilhar", "Partager"),
                            tint = extra.mutedText,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RatingRow(label: String, value: Int, onChange: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Row {
            (1..5).forEach { star ->
                IconButton(onClick = { onChange(star) }) {
                    Icon(
                        if (star <= value) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        contentDescription = tr("$star stars", "$star estrelas", "$star étoiles"),
                        tint = if (star <= value) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}
