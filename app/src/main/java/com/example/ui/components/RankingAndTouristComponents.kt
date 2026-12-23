package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.Comment
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DishRankingMode
import com.example.data.model.DishReviewEntity
import com.example.data.model.MenuItemEntity
import com.example.data.model.RestaurantRankingMode
import com.example.ui.theme.LocalPitaquiColors
import com.example.util.tr

@Composable
fun TouristModeBanner(
    isTouristMode: Boolean,
    onToggleTouristMode: (Boolean) -> Unit,
    onOpenLanguage: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val extra = LocalPitaquiColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("tourist_mode_banner"),
        shape = RoundedCornerShape(18.dp),
        color = if (isTouristMode) extra.infoSoft else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isTouristMode) extra.info.copy(alpha = 0.55f) else extra.cardBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = if (isTouristMode) extra.info else extra.orangeSoft,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(40.dp)
                    ) {
                        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Explore,
                                contentDescription = null,
                                tint = if (isTouristMode) Color.White else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (isTouristMode) {
                                tr("Tourist Guide Active", "Guia Turístico Activo", "Guide Touristique Actif")
                            } else {
                                tr("Visiting as a Tourist?", "Está de visita?", "De passage en touriste ?")
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isTouristMode) extra.info else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isTouristMode) {
                                tr(
                                    "Prioritizing EN/PT/FR venues, best visit times & local signature picks.",
                                    "A destacar locais EN/PT/FR, melhores horários e sabores típicos.",
                                    "Mise en avant des lieux EN/PT/FR, meilleurs horaires et spécialités."
                                )
                            } else {
                                tr(
                                    "Get multilingual venues, currency tips & best times to visit.",
                                    "Veja espaços multilingues, moeda e melhores horários.",
                                    "Découvrez les lieux multilingues, devises et meilleurs horaires."
                                )
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = extra.mutedText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Switch(
                    checked = isTouristMode,
                    onCheckedChange = onToggleTouristMode,
                    modifier = Modifier.testTag("tourist_mode_switch")
                )
            }
            if (isTouristMode && onOpenLanguage != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(99.dp)
                    ) {
                        Text(
                            text = tr(
                                "Tip: Kz / Card / Express",
                                "Dica: Kz / Cartão / Express",
                                "Astuce : Kz / Carte / Express"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = extra.info,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Surface(
                        color = extra.info.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(99.dp),
                        modifier = Modifier
                            .clickable { onOpenLanguage() }
                            .testTag("tourist_language_shortcut")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.Translate, contentDescription = null, tint = extra.info, modifier = Modifier.size(13.dp))
                            Text(
                                text = tr("Language & Currency", "Idioma & Moeda", "Langue & Devise"),
                                style = MaterialTheme.typography.labelSmall,
                                color = extra.info,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RestaurantRankingBar(
    selectedMode: RestaurantRankingMode,
    onSelectMode: (RestaurantRankingMode) -> Unit,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp),
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.testTag("restaurant_ranking_bar"),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(RestaurantRankingMode.entries) { mode ->
            val label = when (mode) {
                RestaurantRankingMode.FEATURED -> tr("Top Picks", "Destaques", "Sélection")
                RestaurantRankingMode.MOST_VISITED -> tr("Most Visited", "Mais Visitados", "Plus visités")
                RestaurantRankingMode.LEAST_VISITED -> tr("Hidden Gems", "Menos Visitados", "Pépites")
                RestaurantRankingMode.BEST_TIME -> tr("Best Time", "Melhor Horário", "Meilleur moment")
                RestaurantRankingMode.TOURIST_PICKS -> tr("Tourist Picks", "Para Turistas", "Pour touristes")
            }
            val icon = when (mode) {
                RestaurantRankingMode.FEATURED -> Icons.Filled.AutoAwesome
                RestaurantRankingMode.MOST_VISITED -> Icons.Filled.LocalFireDepartment
                RestaurantRankingMode.LEAST_VISITED -> Icons.Filled.Star
                RestaurantRankingMode.BEST_TIME -> Icons.Filled.AccessTime
                RestaurantRankingMode.TOURIST_PICKS -> Icons.Filled.Explore
            }
            FilterChip(
                selected = selectedMode == mode,
                onClick = { onSelectMode(mode) },
                leadingIcon = {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text(label, maxLines = 1) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = Color.White,
                    selectedLeadingIconColor = Color.White
                ),
                modifier = Modifier.testTag("rank_rest_${mode.name.lowercase()}")
            )
        }
    }
}

@Composable
fun DishRankingBar(
    selectedMode: DishRankingMode,
    onSelectMode: (DishRankingMode) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.testTag("dish_ranking_bar"),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(DishRankingMode.entries) { mode ->
            val label = when (mode) {
                DishRankingMode.TOP_RANKED -> tr("Top Ranked", "Top Pratos", "Top Plats")
                DishRankingMode.MOST_RECOMMENDED -> tr("Recommended", "Mais Recomendados", "Recommandés")
                DishRankingMode.MOST_COMMENTED -> tr("Most Reviewed", "Mais Comentados", "Plus commentés")
                DishRankingMode.MOST_LIKED -> tr("Most Liked", "Mais Curtidos", "Plus aimés")
                DishRankingMode.LOWEST_PRICE -> tr("Lowest Price", "Menor Preço", "Prix croissant")
            }
            FilterChip(
                selected = selectedMode == mode,
                onClick = { onSelectMode(mode) },
                label = { Text(label, maxLines = 1) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = Color.White
                ),
                modifier = Modifier.testTag("rank_dish_${mode.name.lowercase()}")
            )
        }
    }
}

@Composable
fun BestTimeBadge(
    label: String,
    modifier: Modifier = Modifier
) {
    val extra = LocalPitaquiColors.current
    Surface(
        modifier = modifier,
        color = extra.warningSoft,
        shape = RoundedCornerShape(99.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.AccessTime,
                contentDescription = null,
                tint = extra.warning,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = "${tr("Best", "Melhor", "Idéal")}: $label",
                style = MaterialTheme.typography.labelSmall,
                color = extra.warning,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun TouristFriendlyChip(
    languages: List<String>,
    modifier: Modifier = Modifier
) {
    val extra = LocalPitaquiColors.current
    Surface(
        modifier = modifier,
        color = extra.infoSoft,
        shape = RoundedCornerShape(99.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Translate,
                contentDescription = null,
                tint = extra.info,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = languages.joinToString("/"),
                style = MaterialTheme.typography.labelSmall,
                color = extra.info,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun EngagementStatPillRow(
    viewsCount: Int,
    likesCount: Int,
    sharesCount: Int,
    commentsCount: Int,
    modifier: Modifier = Modifier
) {
    val extra = LocalPitaquiColors.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "$viewsCount ${tr("visits", "visitas", "visites")}",
            style = MaterialTheme.typography.labelSmall,
            color = extra.mutedText
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Icon(Icons.Filled.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(12.dp))
            Text("$likesCount", style = MaterialTheme.typography.labelSmall, color = extra.mutedText)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Icon(Icons.Outlined.Comment, contentDescription = null, tint = extra.mutedText, modifier = Modifier.size(12.dp))
            Text("$commentsCount", style = MaterialTheme.typography.labelSmall, color = extra.mutedText)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Icon(Icons.Filled.Share, contentDescription = null, tint = extra.mutedText, modifier = Modifier.size(12.dp))
            Text("$sharesCount", style = MaterialTheme.typography.labelSmall, color = extra.mutedText)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DishReviewBottomSheet(
    dish: MenuItemEntity,
    existingReviews: List<DishReviewEntity>,
    onDismiss: () -> Unit,
    onSubmitReview: (rating: Int, comment: String, recommended: Boolean, bestTimeSlot: String) -> Unit
) {
    val extra = LocalPitaquiColors.current
    var rating by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }
    var recommended by remember { mutableStateOf(true) }
    var bestTimeSlot by remember { mutableStateOf("LUNCH") }

    val timeSlots = listOf(
        "MORNING" to tr("Morning", "Manhã", "Matin"),
        "LUNCH" to tr("Lunch", "Almoço", "Déjeuner"),
        "SUNSET" to tr("Sunset", "Fim de tarde", "Coucher"),
        "DINNER" to tr("Dinner", "Jantar", "Dîner")
    )

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = dish.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${dish.restaurantName} • ${formatKz(dish.priceKz)}",
                style = MaterialTheme.typography.bodySmall,
                color = extra.mutedText
            )

            // Star rating row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(tr("Your rating", "Sua avaliação", "Votre note"), style = MaterialTheme.typography.labelLarge)
                Row {
                    (1..5).forEach { star ->
                        IconButton(
                            onClick = { rating = star },
                            modifier = Modifier.testTag("dish_star_$star")
                        ) {
                            Icon(
                                imageVector = if (star <= rating) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                contentDescription = tr("$star stars", "$star estrelas", "$star étoiles"),
                                tint = if (star <= rating) MaterialTheme.colorScheme.primary else extra.mutedText,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            // Recommend switch
            Surface(
                color = if (recommended) extra.successSoft else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ThumbUp,
                            contentDescription = null,
                            tint = if (recommended) extra.success else extra.mutedText,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = tr("Recommend this dish", "Recomendar este prato", "Recommander ce plat"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Switch(
                        checked = recommended,
                        onCheckedChange = { recommended = it },
                        modifier = Modifier.testTag("dish_recommend_switch")
                    )
                }
            }

            // Best time slot
            Text(tr("Best time to enjoy", "Melhor horário para provar", "Meilleur moment"), style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(timeSlots) { (key, label) ->
                    FilterChip(
                        selected = bestTimeSlot == key,
                        onClick = { bestTimeSlot = key },
                        label = { Text(label) }
                    )
                }
            }

            OutlinedTextField(
                value = comment,
                onValueChange = { comment = it },
                label = { Text(tr("Comment (taste, portion, tips)", "Comentário (sabor, porção, dicas)", "Commentaire (goût, portion, conseils)")) },
                minLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dish_review_comment_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(0.4f).height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(tr("Close", "Fechar", "Fermer"))
                }
                Button(
                    onClick = {
                        onSubmitReview(rating, comment.trim(), recommended, bestTimeSlot)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(0.6f)
                        .height(48.dp)
                        .testTag("submit_dish_review_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(tr("Post Review", "Publicar", "Publier"), color = Color.White)
                }
            }

            if (existingReviews.isNotEmpty()) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text(
                    text = tr(
                        "Community reviews (${existingReviews.size})",
                        "Avaliações da comunidade (${existingReviews.size})",
                        "Avis de la communauté (${existingReviews.size})"
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                existingReviews.take(6).forEach { rev ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, extra.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(rev.authorName, style = MaterialTheme.typography.labelLarge)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (rev.recommended) {
                                        Text(
                                            text = tr("Recommended", "Recomendado", "Recommandé"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = extra.success,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = "★ ${rev.rating}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            if (rev.comment.isNotBlank()) {
                                Text(rev.comment, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}
