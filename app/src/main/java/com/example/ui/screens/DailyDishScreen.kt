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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.LocalDining
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DailyDishAvailability
import com.example.data.model.MenuItemEntity
import com.example.data.model.RestaurantEntity
import com.example.ui.components.AvailabilityBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.formatKz
import com.example.ui.components.resolveFoodDrawable
import com.example.ui.layout.AdaptiveCardRow
import com.example.ui.layout.LocalWindowSizeClass
import com.example.ui.theme.LocalPitaquiColors
import com.example.util.tr

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyDishScreen(
    menuItems: List<MenuItemEntity>,
    restaurants: List<RestaurantEntity>,
    compareDishIds: List<Long>,
    onToggleCompare: (Long) -> Unit,
    onClearCompare: () -> Unit,
    onRestaurantClick: (Long) -> Unit
) {
    val extra = LocalPitaquiColors.current
    val windowSize = LocalWindowSizeClass.current
    var sortFilter by remember { mutableStateOf("Todos") }
    var showOnlyAvailable by remember { mutableStateOf(false) }
    var showCompareSheet by remember { mutableStateOf(false) }

    val sortOptions = listOf("Todos", "Menor preço", "Mais populares", "Tradicionais", "Peixe & Marisco")
    val sortLabels = mapOf(
        "Todos" to tr("All", "Todos", "Tous"),
        "Menor preço" to tr("Lowest price", "Menor preço", "Prix croissant"),
        "Mais populares" to tr("Most popular", "Mais populares", "Plus populaires"),
        "Tradicionais" to tr("Traditional", "Tradicionais", "Traditionnels"),
        "Peixe & Marisco" to tr("Seafood", "Peixe & Marisco", "Fruits de mer")
    )
    val restMap = remember(restaurants) { restaurants.associateBy { it.id } }

    val dailyDishes = remember(menuItems, sortFilter, showOnlyAvailable) {
        menuItems
            .filter { it.isDailyDish }
            .filter { if (showOnlyAvailable) it.computedAvailability() != DailyDishAvailability.SOLD_OUT else true }
            .filter {
                when (sortFilter) {
                    "Tradicionais" -> it.category.contains("tradicional", true)
                    "Peixe & Marisco" -> (it.name + it.description).lowercase().let { s ->
                        "peixe" in s || "marisco" in s || "mufete" in s
                    }
                    else -> true
                }
            }
            .let { list ->
                when (sortFilter) {
                    "Menor preço" -> list.sortedBy { it.priceKz }
                    "Mais populares" -> list.sortedByDescending { it.viewsCount }
                    else -> list.sortedBy { it.computedAvailability() == DailyDishAvailability.SOLD_OUT }
                }
            }
    }

    val comparedDishes = remember(menuItems, compareDishIds) {
        menuItems.filter { it.id in compareDishIds }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(modifier = Modifier.fillMaxSize().widthIn(max = windowSize.contentMaxWidth)) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(tr("Daily Dish", "Prato do Dia", "Plat du jour"), style = MaterialTheme.typography.headlineMedium)
                        Text(
                            tr(
                                "Updated by restaurants • Compare up to 3 dishes",
                                "Actualizado pelos restaurantes • Compare até 3 pratos",
                                "Mis à jour par les restaurants • Comparez jusqu'à 3 plats"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = extra.mutedText
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(sortOptions) { option ->
                        FilterChip(
                            selected = sortFilter == option,
                            onClick = { sortFilter = option },
                            label = { Text(sortLabels[option] ?: option) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                    item {
                        FilterChip(
                            selected = showOnlyAvailable,
                            onClick = { showOnlyAvailable = !showOnlyAvailable },
                            label = { Text(tr("Available only", "Só disponíveis", "Disponibles")) }
                        )
                    }
                }
            }

            if (dailyDishes.isEmpty()) {
                val hasAnyDaily = menuItems.any { it.isDailyDish }
                EmptyStateView(
                    icon = { Icon(Icons.Filled.LocalDining, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    title = if (hasAnyDaily) {
                        tr("No dishes match this filter", "Sem pratos para este filtro", "Aucun plat pour ce filtre")
                    } else {
                        tr("No daily dishes published", "Sem pratos do dia publicados", "Aucun plat du jour publié")
                    },
                    subtitle = if (hasAnyDaily) {
                        tr(
                            "Change filters to see more options available today.",
                            "Altere os filtros para ver mais opções disponíveis hoje.",
                            "Modifiez les filtres pour voir plus d'options aujourd'hui."
                        )
                    } else {
                        tr(
                            "As soon as partner restaurants publish daily specials, they will appear here.",
                            "Assim que os restaurantes parceiros publicarem os seus pratos do dia, aparecerão aqui.",
                            "Dès que nos restaurants partenaires publieront leurs plats du jour, ils apparaîtront ici."
                        )
                    }
                )
            } else {
                val cols = windowSize.cardColumns
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 6.dp,
                        bottom = if (compareDishIds.isNotEmpty()) 96.dp else 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(dailyDishes.chunked(cols), key = { row -> "dd_row_${row.joinToString("_") { it.id.toString() }}" }) { rowDishes ->
                        AdaptiveCardRow(rowItems = rowDishes, columns = cols, horizontalSpacing = 12.dp) { dish ->
                            val availability = dish.computedAvailability()
                            val isSoldOut = availability == DailyDishAvailability.SOLD_OUT
                            val isSelectedForCompare = dish.id in compareDishIds
                            val rest = restMap[dish.restaurantId]

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onRestaurantClick(dish.restaurantId) }
                                    .testTag("daily_dish_card_${dish.id}"),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSoldOut) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                    else MaterialTheme.colorScheme.surface
                                ),
                                border = BorderStroke(
                                    if (isSelectedForCompare) 2.dp else 1.dp,
                                    if (isSelectedForCompare) MaterialTheme.colorScheme.primary else extra.cardBorder
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Image(
                                        painter = painterResource(resolveFoodDrawable(dish.imageKey)),
                                        contentDescription = dish.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(104.dp)
                                            .clip(RoundedCornerShape(14.dp)),
                                        alpha = if (isSoldOut) 0.45f else 1f
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            AvailabilityBadge(availability)
                                            Text(
                                                text = if (isSoldOut) "0 un." else "${dish.dailyStock} un.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = extra.mutedText
                                            )
                                        }
                                        Text(
                                            dish.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "${dish.restaurantName} • ${rest?.neighborhood ?: "Luanda"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = extra.mutedText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(Icons.Outlined.Schedule, contentDescription = null, tint = extra.mutedText, modifier = Modifier.size(13.dp))
                                            Text("${dish.dailyDateLabel} • ${dish.dailyTimeWindow}", style = MaterialTheme.typography.labelSmall, color = extra.mutedText)
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                formatKz(dish.priceKz),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { onToggleCompare(dish.id) }
                                                    .padding(horizontal = 4.dp)
                                            ) {
                                                Checkbox(
                                                    checked = isSelectedForCompare,
                                                    onCheckedChange = { onToggleCompare(dish.id) }
                                                )
                                                Text(tr("Compare", "Comparar", "Comparer"), style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating comparison bar
        if (compareDishIds.isNotEmpty()) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondary,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            tr(
                                "${compareDishIds.size} dishes selected",
                                "${compareDishIds.size} pratos seleccionados",
                                "${compareDishIds.size} plats sélectionnés"
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSecondary
                        )
                        Text(
                            tr(
                                "Tap to compare prices & stock",
                                "Toque para comparar preços e stock",
                                "Touchez pour comparer les prix et le stock"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.72f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onClearCompare) {
                            Text(tr("Clear", "Limpar", "Effacer"), color = Color.White.copy(alpha = 0.8f))
                        }
                        Button(
                            onClick = { showCompareSheet = true },
                            modifier = Modifier.testTag("open_compare_sheet_btn")
                        ) {
                            Icon(Icons.Filled.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tr("Compare", "Comparar", "Comparer"))
                        }
                    }
                }
            }
        }
    }

    if (showCompareSheet && comparedDishes.isNotEmpty()) {
        ModalBottomSheet(onDismissRequest = { showCompareSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    tr("Daily Dish Comparison", "Comparação de Pratos do Dia", "Comparaison des plats du jour"),
                    style = MaterialTheme.typography.titleLarge
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    comparedDishes.forEach { dish ->
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, extra.cardBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Image(
                                    painter = painterResource(resolveFoodDrawable(dish.imageKey)),
                                    contentDescription = dish.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(74.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Text(dish.name, style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                HorizontalDivider()
                                Text(
                                    formatKz(dish.priceKz),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(dish.restaurantName, style = MaterialTheme.typography.labelSmall, color = extra.mutedText, maxLines = 1)
                                AvailabilityBadge(dish.computedAvailability())
                                Text(
                                    tr("Hours: ${dish.dailyTimeWindow}", "Horário: ${dish.dailyTimeWindow}", "Horaire : ${dish.dailyTimeWindow}"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extra.mutedText
                                )
                                Text(
                                    tr(
                                        "Stock: ${if (dish.computedAvailability() == DailyDishAvailability.SOLD_OUT) "Sold out" else "${dish.dailyStock} left"}",
                                        "Stock: ${if (dish.computedAvailability() == DailyDishAvailability.SOLD_OUT) "Esgotado" else "${dish.dailyStock} un."}",
                                        "Stock : ${if (dish.computedAvailability() == DailyDishAvailability.SOLD_OUT) "Épuisé" else "${dish.dailyStock} disp."}"
                                    ),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
