package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.VerticalDivider
import com.example.data.model.FoodOrder
import com.example.data.model.ReservationEntity
import com.example.data.model.ReservationStatus
import com.example.ui.components.EmptyStateView
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.components.ReservationStatusBadge
import com.example.ui.components.formatKz
import com.example.ui.layout.AdaptiveCardRow
import com.example.ui.layout.LocalWindowSizeClass
import com.example.ui.theme.LocalPitaquiColors
import com.example.util.tr

@Composable
fun ReservationsScreen(
    reservations: List<ReservationEntity>,
    orders: List<FoodOrder>,
    onTrackOrder: (String) -> Unit,
    onAcceptProposedTime: (ReservationEntity) -> Unit,
    onCancelReservation: (ReservationEntity) -> Unit,
    onExploreClick: () -> Unit
) {
    val extra = LocalPitaquiColors.current
    val windowSize = LocalWindowSizeClass.current
    var sectionTab by remember { mutableStateOf(0) }
    var filter by remember { mutableStateOf("Activas") }
    val filters = listOf("Activas", "Todas", "Concluídas", "Canceladas")
    val filterLabels = mapOf(
        "Activas" to tr("Active", "Activas", "Actives"),
        "Todas" to tr("All", "Todas", "Toutes"),
        "Concluídas" to tr("Completed", "Concluídas", "Terminées"),
        "Canceladas" to tr("Cancelled", "Canceladas", "Annulées")
    )

    val filtered = remember(reservations, filter) {
        reservations.filter { res ->
            val st = ReservationStatus.entries.firstOrNull { it.name == res.status } ?: ReservationStatus.PENDING
            when (filter) {
                "Activas" -> st in listOf(
                    ReservationStatus.PENDING,
                    ReservationStatus.CONFIRMED,
                    ReservationStatus.PROPOSED_CHANGE,
                    ReservationStatus.CHECKED_IN
                )
                "Concluídas" -> st == ReservationStatus.COMPLETED
                "Canceladas" -> st == ReservationStatus.CANCELLED || st == ReservationStatus.NO_SHOW
                else -> true
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = windowSize.contentMaxWidth)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(tr("Orders & Bookings", "Pedidos e Reservas", "Commandes & Réservations"), style = MaterialTheme.typography.headlineMedium)
                Text(
                    tr(
                        "Track live food deliveries, payment verification, and table confirmations.",
                        "Acompanhe entregas em tempo real, pagamentos e confirmações de mesa.",
                        "Suivez les livraisons en direct, paiements et confirmations de table."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = extra.mutedText
                )
                if (!windowSize.isExpanded) {
                    TabRow(
                        selectedTabIndex = sectionTab,
                        modifier = Modifier.widthIn(max = 520.dp)
                    ) {
                        Tab(
                            selected = sectionTab == 0,
                            onClick = { sectionTab = 0 },
                            text = { Text(tr("Live Orders (${orders.size})", "Pedidos (${orders.size})", "Commandes (${orders.size})")) }
                        )
                        Tab(
                            selected = sectionTab == 1,
                            onClick = { sectionTab = 1 },
                            text = { Text(tr("Bookings (${reservations.size})", "Reservas (${reservations.size})", "Réservations (${reservations.size})")) }
                        )
                    }
                    if (sectionTab == 1) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(filters) { f ->
                                FilterChip(
                                    selected = filter == f,
                                    onClick = { filter = f },
                                    label = { Text(filterLabels[f] ?: f) }
                                )
                            }
                        }
                    }
                }
            }

            if (windowSize.isExpanded) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 8.dp)
                ) {
                    // Left pane: Live Orders
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Text(
                            text = tr("Live Orders (${orders.size})", "Pedidos (${orders.size})", "Commandes (${orders.size})"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                        if (orders.isEmpty()) {
                            EmptyStateView(
                                icon = { Icon(Icons.Filled.DeliveryDining, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                title = tr("No orders yet", "Ainda sem pedidos", "Aucune commande"),
                                subtitle = tr(
                                    "Open any restaurant storefront to order food with real-time delivery tracking.",
                                    "Abra qualquer vitrine de restaurante para pedir comida com rastreio em tempo real.",
                                    "Ouvrez la vitrine d'un restaurant pour commander avec suivi en direct."
                                ),
                                actionLabel = tr("Explore storefronts", "Explorar vitrines", "Explorer les restaurants"),
                                onAction = onExploreClick
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(orders, key = { it.id }) { order ->
                                    OrderCard(order = order, onTrackOrder = onTrackOrder)
                                }
                            }
                        }
                    }

                    VerticalDivider(color = extra.cardBorder)

                    // Right pane: Table Bookings
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr("Bookings (${reservations.size})", "Reservas (${reservations.size})", "Réservations (${reservations.size})"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filters) { f ->
                                FilterChip(
                                    selected = filter == f,
                                    onClick = { filter = f },
                                    label = { Text(filterLabels[f] ?: f) }
                                )
                            }
                        }
                        if (filtered.isEmpty()) {
                            EmptyStateView(
                                icon = { Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                title = tr("No table bookings here", "Sem reservas nesta lista", "Aucune réservation ici"),
                                subtitle = tr(
                                    "Explore restaurants and book a table in real time.",
                                    "Explore os restaurantes e reserve uma mesa em tempo real.",
                                    "Explorez les restaurants et réservez une table en temps réel."
                                ),
                                actionLabel = tr("Discover restaurants", "Descobrir restaurantes", "Découvrir des restaurants"),
                                onAction = onExploreClick
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(filtered, key = { it.id }) { res ->
                                    ReservationCard(
                                        res = res,
                                        onAcceptProposedTime = onAcceptProposedTime,
                                        onCancelReservation = onCancelReservation
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (sectionTab == 0) {
                if (orders.isEmpty()) {
                    EmptyStateView(
                        icon = { Icon(Icons.Filled.DeliveryDining, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        title = tr("No orders yet", "Ainda sem pedidos", "Aucune commande"),
                        subtitle = tr(
                            "Open any restaurant storefront to order food with real-time delivery tracking.",
                            "Abra qualquer vitrine de restaurante para pedir comida com rastreio em tempo real.",
                            "Ouvrez la vitrine d'un restaurant pour commander avec suivi en direct."
                        ),
                        actionLabel = tr("Explore storefronts", "Explorar vitrines", "Explorer les restaurants"),
                        onAction = onExploreClick
                    )
                } else {
                    val cols = windowSize.cardColumns
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (cols == 1) {
                            items(orders, key = { it.id }) { order ->
                                OrderCard(order = order, onTrackOrder = onTrackOrder)
                            }
                        } else {
                            val rows = orders.chunked(cols)
                            items(rows, key = { row -> row.joinToString(",") { it.id } }) { row ->
                                AdaptiveCardRow(rowItems = row, columns = cols) { order ->
                                    OrderCard(order = order, onTrackOrder = onTrackOrder)
                                }
                            }
                        }
                    }
                }
            } else if (filtered.isEmpty()) {
                EmptyStateView(
                    icon = { Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    title = tr("No table bookings here", "Sem reservas nesta lista", "Aucune réservation ici"),
                    subtitle = tr(
                        "Explore restaurants and book a table in real time.",
                        "Explore os restaurantes e reserve uma mesa em tempo real.",
                        "Explorez les restaurants et réservez une table en temps réel."
                    ),
                    actionLabel = tr("Discover restaurants", "Descobrir restaurantes", "Découvrir des restaurants"),
                    onAction = onExploreClick
                )
            } else {
                val cols = windowSize.cardColumns
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (cols == 1) {
                        items(filtered, key = { it.id }) { res ->
                            ReservationCard(
                                res = res,
                                onAcceptProposedTime = onAcceptProposedTime,
                                onCancelReservation = onCancelReservation
                            )
                        }
                    } else {
                        val rows = filtered.chunked(cols)
                        items(rows, key = { row -> row.joinToString(",") { it.id.toString() } }) { row ->
                            AdaptiveCardRow(rowItems = row, columns = cols) { res ->
                                ReservationCard(
                                    res = res,
                                    onAcceptProposedTime = onAcceptProposedTime,
                                    onCancelReservation = onCancelReservation
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderCard(
    order: FoodOrder,
    onTrackOrder: (String) -> Unit
) {
    val extra = LocalPitaquiColors.current
    Card(
        modifier = Modifier.fillMaxWidth().testTag("order_card_${order.orderCode}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, extra.cardBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${order.orderCode} • ${order.restaurantName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                OrderStatusBadge(order.orderStatus)
            }
            Text(order.itemsSummary, style = MaterialTheme.typography.bodySmall, color = extra.mutedText, maxLines = 2)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(formatKz(order.totalKz), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
                PaymentStatusBadge(order.paymentStatus)
            }
            Button(
                onClick = { onTrackOrder(order.id) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("track_order_btn_${order.orderCode}")
            ) {
                Icon(Icons.Filled.DeliveryDining, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    tr(
                        "Track Live (~${order.etaMinutes} min)",
                        "Acompanhar (~${order.etaMinutes} min)",
                        "Suivre en direct (~${order.etaMinutes} min)"
                    ),
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun ReservationCard(
    res: ReservationEntity,
    onAcceptProposedTime: (ReservationEntity) -> Unit,
    onCancelReservation: (ReservationEntity) -> Unit
) {
    val extra = LocalPitaquiColors.current
    val status = ReservationStatus.entries.firstOrNull { it.name == res.status } ?: ReservationStatus.PENDING
    val canCancel = status in listOf(
        ReservationStatus.PENDING,
        ReservationStatus.CONFIRMED,
        ReservationStatus.PROPOSED_CHANGE
    )

    Card(
        modifier = Modifier.fillMaxWidth().testTag("reservation_card_${res.code}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, extra.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.QrCode2, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text(res.code, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                }
                ReservationStatusBadge(status)
            }

            Text(res.restaurantName, style = MaterialTheme.typography.titleMedium)

            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = extra.mutedText, modifier = Modifier.size(15.dp))
                    Text(res.dateLabel, style = MaterialTheme.typography.bodySmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Filled.Schedule, contentDescription = null, tint = extra.mutedText, modifier = Modifier.size(15.dp))
                    Text(res.timeSlot, style = MaterialTheme.typography.bodySmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Filled.Groups, contentDescription = null, tint = extra.mutedText, modifier = Modifier.size(15.dp))
                    Text(
                        tr("${res.partySize} guests", "${res.partySize} pess.", "${res.partySize} pers."),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            if (status == ReservationStatus.PROPOSED_CHANGE && !res.proposedTimeSlot.isNullOrBlank()) {
                Surface(color = extra.warningSoft, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        tr(
                            "The restaurant proposed a new time: ${res.proposedTimeSlot}. Accept the change?",
                            "O restaurante propôs um novo horário: ${res.proposedTimeSlot}. Aceita a alteração?",
                            "Le restaurant propose un nouvel horaire : ${res.proposedTimeSlot}. Accepter ?"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = extra.warning,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (res.notes.isNotBlank()) {
                Text(
                    tr("Note: ${res.notes}", "Nota: ${res.notes}", "Note : ${res.notes}"),
                    style = MaterialTheme.typography.bodySmall,
                    color = extra.mutedText
                )
            }

            HorizontalDivider()
            Text(res.instructions, style = MaterialTheme.typography.labelSmall, color = extra.mutedText)

            if (canCancel || status == ReservationStatus.PROPOSED_CHANGE) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (status == ReservationStatus.PROPOSED_CHANGE) {
                        Button(
                            onClick = { onAcceptProposedTime(res) },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                tr("Accept ${res.proposedTimeSlot}", "Aceitar ${res.proposedTimeSlot}", "Accepter ${res.proposedTimeSlot}"),
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                    if (canCancel) {
                        OutlinedButton(
                            onClick = { onCancelReservation(res) },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(tr("Cancel", "Cancelar", "Annuler"))
                        }
                    }
                }
            }
        }
    }
}
