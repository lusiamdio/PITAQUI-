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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.MenuItemEntity
import com.example.data.model.PromotionEntity
import com.example.data.model.ReservationEntity
import com.example.data.model.RestaurantEntity
import com.example.data.model.ReviewEntity
import com.example.data.model.UserProfile
import com.example.ui.components.AvailabilityBadge
import com.example.ui.components.formatKz
import com.example.ui.components.resolveFoodDrawable
import com.example.ui.theme.LocalPitaquiColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestaurantDetailScreen(
    restaurant: RestaurantEntity,
    menuItems: List<MenuItemEntity>,
    promotions: List<PromotionEntity>,
    reviews: List<ReviewEntity>,
    isFavorite: Boolean,
    profile: UserProfile,
    autoOpenReserveSheet: Boolean = false,
    onBack: () -> Unit,
    onRecordedView: () -> Unit,
    onToggleFavorite: () -> Unit,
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
    val extra = LocalPitaquiColors.current
    var showReserveSheet by remember { mutableStateOf(autoOpenReserveSheet) }
    var showReviewSheet by remember { mutableStateOf(false) }
    var selectedMenuCat by remember { mutableStateOf("Todos") }

    LaunchedEffect(restaurant.id) {
        onRecordedView()
    }

    val restMenu = remember(menuItems, restaurant.id) { menuItems.filter { it.restaurantId == restaurant.id } }
    val restPromos = remember(promotions, restaurant.id) { promotions.filter { it.restaurantId == restaurant.id && it.active } }
    val restReviews = remember(reviews, restaurant.id) { reviews.filter { it.restaurantId == restaurant.id && !it.flagged } }
    val menuCategories = remember(restMenu) { listOf("Todos") + restMenu.map { it.category }.distinct() }
    val visibleMenu = remember(restMenu, selectedMenuCat) {
        if (selectedMenuCat == "Todos") restMenu else restMenu.filter { it.category == selectedMenuCat }
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 104.dp)
        ) {
            // Hero Image Header
            item {
                Box(modifier = Modifier.fillMaxWidth().height(270.dp)) {
                    Image(
                        painter = painterResource(resolveFoodDrawable(restaurant.imageKey)),
                        contentDescription = restaurant.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Black.copy(alpha = 0.5f), Color.Transparent, Color.Black.copy(alpha = 0.7f))
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(color = Color.White.copy(alpha = 0.9f), shape = CircleShape) {
                            IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_btn")) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar", tint = Color(0xFF171717))
                            }
                        }
                        Surface(color = Color.White.copy(alpha = 0.9f), shape = CircleShape) {
                            IconButton(onClick = onToggleFavorite, modifier = Modifier.testTag("detail_fav_btn")) {
                                Icon(
                                    if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = "Favorito",
                                    tint = if (isFavorite) MaterialTheme.colorScheme.primary else Color(0xFF171717)
                                )
                            }
                        }
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(color = if (restaurant.isOpen) extra.success else Color(0xFF424242), shape = RoundedCornerShape(99.dp)) {
                                Text(
                                    if (restaurant.isOpen) "Aberto agora" else "Fechado",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            if (restaurant.isSponsored) {
                                Surface(color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(99.dp)) {
                                    Text(
                                        "Patrocinado",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        Text(restaurant.name, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                        Text("${restaurant.category} • ${restaurant.neighborhood}", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.88f))
                    }
                }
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
                                Text("${restReviews.size} avaliações", style = MaterialTheme.typography.labelSmall, color = extra.mutedText)
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${restaurant.distanceKm} km", style = MaterialTheme.typography.titleMedium)
                                Text("Distância", style = MaterialTheme.typography.labelSmall, color = extra.mutedText)
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${restaurant.capacity} lug.", style = MaterialTheme.typography.titleMedium)
                                Text("Capacidade", style = MaterialTheme.typography.labelSmall, color = extra.mutedText)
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
                                Text("Horário: ${restaurant.openingHours}", style = MaterialTheme.typography.bodyMedium)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text("${restaurant.phone} • ${restaurant.email}", style = MaterialTheme.typography.bodyMedium)
                            }
                            Text("Faixa de preços: ${restaurant.priceBand}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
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
                        Text("Promoções Activas", style = MaterialTheme.typography.titleLarge)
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
                        "Menu Completo (${restMenu.size})",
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
                                label = { Text(cat) }
                            )
                        }
                    }
                }
            }

            items(visibleMenu, key = { it.id }) { item ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, extra.cardBorder)
                ) {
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
                                Text("Ingredientes: ${item.ingredients}", style = MaterialTheme.typography.labelSmall, color = extra.mutedText)
                            }
                            if (item.allergens.isNotBlank()) {
                                Text("Alergénios: ${item.allergens}", style = MaterialTheme.typography.labelSmall, color = extra.danger)
                            }
                            Text(
                                formatKz(item.priceKz),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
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
                        Text("Avaliações (${restReviews.size})", style = MaterialTheme.typography.titleLarge)
                        OutlinedButton(
                            onClick = { showReviewSheet = true },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("write_review_btn")
                        ) {
                            Icon(Icons.Outlined.RateReview, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Avaliar")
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
                                            Icon(Icons.Filled.Verified, contentDescription = "Verificada", tint = extra.success, modifier = Modifier.size(15.dp))
                                        }
                                    }
                                    Text("★ ${review.overallRating}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                                Text(review.comment, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "Comida ${review.foodRating} • Serviço ${review.serviceRating} • Ambiente ${review.ambianceRating} • Preço ${review.valueRating}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extra.mutedText
                                )
                            }
                        }
                    }
                }
            }
        }

        // Fixed Bottom Reserve CTA
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            shadowElevation = 10.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Sem pré-pagamento obrigatório", style = MaterialTheme.typography.labelSmall, color = extra.mutedText)
                    Text(restaurant.priceBand, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
                }
                Button(
                    onClick = { showReserveSheet = true },
                    modifier = Modifier.height(50.dp).testTag("detail_reserve_cta"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Reservar Mesa", color = Color.White)
                }
            }
        }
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
    val dates = listOf("Hoje", "Amanhã", "Quinta", "Sexta", "Sábado")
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
            Text("Reservar em ${restaurant.name}", style = MaterialTheme.typography.titleLarge)
            Text(
                "O pedido fica Pendente até validação de disponibilidade pelo restaurante (capacidade: ${restaurant.capacity} lugares).",
                style = MaterialTheme.typography.bodySmall,
                color = extra.mutedText
            )

            Text("Data", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(dates) { date ->
                    FilterChip(
                        selected = selectedDate == date,
                        onClick = { selectedDate = date },
                        label = { Text(date) }
                    )
                }
            }

            Text("Horário", style = MaterialTheme.typography.labelLarge)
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
                Text("Número de pessoas", style = MaterialTheme.typography.labelLarge)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant) {
                        IconButton(onClick = { if (partySize > 1) partySize-- }) {
                            Icon(Icons.Filled.Remove, contentDescription = "Menos pessoas")
                        }
                    }
                    Text("$partySize", style = MaterialTheme.typography.titleLarge)
                    Surface(shape = CircleShape, color = extra.orangeSoft) {
                        IconButton(onClick = { if (partySize < 16) partySize++ }) {
                            Icon(Icons.Filled.Add, contentDescription = "Mais pessoas", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = guestName,
                onValueChange = { guestName = it },
                label = { Text("Seu nome") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = guestPhone,
                onValueChange = { guestPhone = it },
                label = { Text("Telefone (+244)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Observações (opcional)") },
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { onConfirm(guestName, guestPhone, selectedDate, selectedTime, partySize, notes) },
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("confirm_reservation_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Enviar pedido de reserva", color = Color.White)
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

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Avaliar $restaurantName", style = MaterialTheme.typography.titleLarge)
            RatingRow("Qualidade da comida", food) { food = it }
            RatingRow("Atendimento", service) { service = it }
            RatingRow("Ambiente", ambiance) { ambiance = it }
            RatingRow("Relação qualidade/preço", value) { value = it }
            HorizontalDivider()
            OutlinedTextField(
                value = comment,
                onValueChange = { comment = it },
                label = { Text("Conte a sua experiência") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { onSubmit(food, service, ambiance, value, comment.ifBlank { "Óptima experiência!" }) },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Publicar avaliação verificada", color = Color.White)
            }
            Spacer(Modifier.height(14.dp))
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
                        contentDescription = "$star estrelas",
                        tint = if (star <= value) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}
