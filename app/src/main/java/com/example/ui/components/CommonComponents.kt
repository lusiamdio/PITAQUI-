package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.DailyDishAvailability
import com.example.data.model.MenuItemEntity
import com.example.data.model.RankingEngine
import com.example.data.model.ReservationStatus
import com.example.data.model.RestaurantEntity
import com.example.ui.theme.LocalPitaquiColors
import com.example.util.AppLanguage
import com.example.util.LocalAppCurrency
import com.example.util.LocalAppLanguage
import com.example.util.formatCurrencyAmount
import com.example.util.tr

@DrawableRes
fun resolveFoodDrawable(imageKey: String): Int = when (imageKey) {
    "muamba" -> R.drawable.img_dish_muamba
    "mufete" -> R.drawable.img_dish_mufete
    "marisco" -> R.drawable.img_dish_marisco
    "churrasco" -> R.drawable.img_churrasco_lounge
    else -> R.drawable.img_hero_luanda_dining
}

/**
 * Loads cloud-hosted dish/storefront photos (https:// or http://) via Coil with caching,
 * falling back seamlessly to bundled drawables for legacy keys or offline display.
 */
@Composable
fun PitaquiFoodImage(
    imageKey: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val fallback = resolveFoodDrawable(imageKey)
    if (imageKey.startsWith("https://") || imageKey.startsWith("http://")) {
        val context = LocalContext.current
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(imageKey)
                .crossfade(true)
                .build(),
            placeholder = painterResource(fallback),
            error = painterResource(fallback),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        Image(
            painter = painterResource(id = fallback),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    }
}

@Composable
fun formatKz(amount: Int): String = formatCurrencyAmount(amount, LocalAppCurrency.current)

@Composable
fun PitaquiBrandLogo(
    modifier: Modifier = Modifier,
    darkText: Boolean = true,
    compact: Boolean = false
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 32.dp else 40.dp)
                .clip(RoundedCornerShape(if (compact) 10.dp else 12.dp))
                .background(
                    Brush.linearGradient(
                        listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.LocalFireDepartment,
                contentDescription = "Logótipo PITAQUI",
                tint = Color.White,
                modifier = Modifier.size(if (compact) 20.dp else 24.dp)
            )
        }
        Text(
            text = "PITAQUI",
            style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.6.sp,
            color = if (darkText) MaterialTheme.colorScheme.onBackground else Color.White
        )
    }
}

@Composable
fun AvailabilityBadge(availability: DailyDishAvailability, modifier: Modifier = Modifier) {
    val extra = LocalPitaquiColors.current
    val (bg, fg) = when (availability) {
        DailyDishAvailability.AVAILABLE -> extra.successSoft to extra.success
        DailyDishAvailability.LOW_STOCK -> extra.warningSoft to extra.warning
        DailyDishAvailability.SOLD_OUT -> extra.dangerSoft to extra.danger
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(99.dp)
    ) {
        Text(
            text = when (availability) {
                DailyDishAvailability.AVAILABLE -> tr("Available today", "Disponível hoje", "Disponible")
                DailyDishAvailability.LOW_STOCK -> tr("Low stock", "Últimas unidades", "Stock limité")
                DailyDishAvailability.SOLD_OUT -> tr("Sold out", "Esgotado", "Épuisé")
            },
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun ReservationStatusBadge(status: ReservationStatus, modifier: Modifier = Modifier) {
    val extra = LocalPitaquiColors.current
    val (bg, fg) = when (status) {
        ReservationStatus.CONFIRMED, ReservationStatus.CHECKED_IN, ReservationStatus.COMPLETED ->
            extra.successSoft to extra.success
        ReservationStatus.PENDING, ReservationStatus.PROPOSED_CHANGE ->
            extra.warningSoft to extra.warning
        ReservationStatus.CANCELLED, ReservationStatus.NO_SHOW ->
            extra.dangerSoft to extra.danger
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(99.dp)
    ) {
        Text(
            text = when (status) {
                ReservationStatus.PENDING -> tr("Pending", "Pendente", "En attente")
                ReservationStatus.CONFIRMED -> tr("Confirmed", "Confirmada", "Confirmée")
                ReservationStatus.PROPOSED_CHANGE -> tr("Time change proposed", "Aguardando alteração", "Changement proposé")
                ReservationStatus.CHECKED_IN -> tr("Checked in", "Em check-in", "Enregistrée")
                ReservationStatus.COMPLETED -> tr("Completed", "Concluída", "Terminée")
                ReservationStatus.CANCELLED -> tr("Cancelled", "Cancelada", "Annulée")
                ReservationStatus.NO_SHOW -> tr("No show", "Não compareceu", "Absent")
            },
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun RestaurantCard(
    restaurant: RestaurantEntity,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onViewClick: () -> Unit,
    onReserveClick: () -> Unit,
    modifier: Modifier = Modifier,
    showActions: Boolean = true
) {
    val extra = LocalPitaquiColors.current
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onViewClick() }
            .testTag("restaurant_card_${restaurant.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, extra.cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(168.dp)
            ) {
                PitaquiFoodImage(
                    imageKey = restaurant.imageKey,
                    contentDescription = restaurant.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.25f), Color.Transparent, Color.Black.copy(alpha = 0.55f))
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            color = if (restaurant.isOpen) extra.success else MaterialTheme.colorScheme.secondary,
                            shape = RoundedCornerShape(99.dp)
                        ) {
                            Text(
                                text = if (restaurant.isOpen) tr("Open", "Aberto", "Ouvert") else tr("Closed", "Fechado", "Fermé"),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        if (restaurant.isSponsored) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.72f),
                                shape = RoundedCornerShape(99.dp)
                            ) {
                                Text(
                                    text = tr("Sponsored", "Patrocinado", "Sponsorisé"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    Surface(
                        color = Color.White.copy(alpha = 0.92f),
                        shape = CircleShape
                    ) {
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier.testTag("fav_btn_${restaurant.id}")
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = if (isFavorite) {
                                    tr("Remove from favorites", "Remover dos favoritos", "Retirer des favoris")
                                } else {
                                    tr("Save to favorites", "Guardar nos favoritos", "Ajouter aux favoris")
                                },
                                tint = if (isFavorite) MaterialTheme.colorScheme.primary else Color(0xFF171717),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(99.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = "Classificação",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${restaurant.rating}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF171717)
                            )
                        }
                    }
                    Surface(
                        color = Color.Black.copy(alpha = 0.68f),
                        shape = RoundedCornerShape(99.dp)
                    ) {
                        Text(
                            text = "${restaurant.distanceKm} km",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = restaurant.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${restaurant.category} • ${restaurant.specialty}",
                    style = MaterialTheme.typography.bodySmall,
                    color = extra.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = restaurant.neighborhood,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = extra.mutedText,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = restaurant.openingHours,
                            style = MaterialTheme.typography.labelSmall,
                            color = extra.mutedText
                        )
                    }
                }
                Text(
                    text = "${tr("Avg. price:", "Faixa média:", "Prix moyen :")} ${restaurant.priceBand}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                val bestTimeLabel = RankingEngine.computeBestTimeWindowLabel(restaurant)
                val langs = RankingEngine.spokenLanguagesList(restaurant)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BestTimeBadge(label = bestTimeLabel)
                    if (restaurant.isTouristFriendly || langs.size > 1) {
                        TouristFriendlyChip(languages = langs)
                    }
                }
                EngagementStatPillRow(
                    viewsCount = restaurant.viewsCount,
                    likesCount = restaurant.likesCount,
                    sharesCount = restaurant.sharesCount,
                    commentsCount = restaurant.reviewCount
                )
                if (showActions) {
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onViewClick,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("view_restaurant_${restaurant.id}"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, extra.cardBorder)
                        ) {
                            Text(tr("View", "Ver restaurante", "Voir"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = onReserveClick,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("reserve_restaurant_${restaurant.id}"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text(tr("Reserve", "Reservar", "Réserver"), color = Color.White, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DailyDishHorizontalCard(
    dish: MenuItemEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalPitaquiColors.current
    val availability = dish.computedAvailability()
    Card(
        modifier = modifier
            .width(232.dp)
            .clickable { onClick() }
            .testTag("daily_dish_home_${dish.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, extra.cardBorder)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
            ) {
                PitaquiFoodImage(
                    imageKey = dish.imageKey,
                    contentDescription = dish.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                AvailabilityBadge(
                    availability = availability,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                )
            }
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = dish.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = dish.restaurantName,
                    style = MaterialTheme.typography.bodySmall,
                    color = extra.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatKz(dish.priceKz),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (availability == DailyDishAvailability.SOLD_OUT) {
                            tr("Sold out", "Indisponível", "Épuisé")
                        } else {
                            "${dish.dailyStock} ${tr("left", "un.", "rest.")}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = extra.mutedText
                    )
                }
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (actionLabel != null && onActionClick != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onActionClick() }
                    .padding(horizontal = 8.dp, vertical = 12.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun EmptyStateView(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val extra = LocalPitaquiColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            color = extra.orangeSoft,
            shape = CircleShape,
            modifier = Modifier.size(64.dp)
        ) {
            Box(contentAlignment = Alignment.Center) { icon() }
        }
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = extra.mutedText)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun LanguageSwitchPill(
    onSelectLanguage: (AppLanguage) -> Unit,
    darkSurface: Boolean = false,
    modifier: Modifier = Modifier
) {
    val active = LocalAppLanguage.current
    val bg = if (darkSurface) Color.Black.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceVariant
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(99.dp)
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppLanguage.entries.forEach { lang ->
                val selected = active == lang
                Surface(
                    color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    shape = RoundedCornerShape(99.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .clickable { onSelectLanguage(lang) }
                        .testTag("lang_pill_${lang.code}")
                ) {
                    Text(
                        text = lang.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                        color = when {
                            selected -> Color.White
                            darkSurface -> Color.White.copy(alpha = 0.85f)
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}
