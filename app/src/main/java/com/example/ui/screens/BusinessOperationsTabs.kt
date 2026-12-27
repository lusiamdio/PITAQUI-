package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.FoodOrder
import com.example.data.model.FulfillmentType
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.ReservationStatus
import com.example.data.model.RestaurantEntity
import com.example.data.model.StorefrontTheme
import com.example.data.model.parseHexColor
import com.example.data.repository.CloudReservation
import com.example.location.DeviceCoordinates
import com.example.location.fetchCurrentCoordinates
import com.example.location.hasLocationPermission
import com.example.ui.components.EmptyStateView
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.components.ReservationStatusBadge
import com.example.ui.components.formatKz
import com.example.ui.components.localizeFulfillment
import com.example.ui.components.localizeOrderStatus
import com.example.ui.theme.LocalPitaquiColors
import com.example.util.tr
import kotlinx.coroutines.launch

@Composable
fun StorefrontDesignerCard(
    restaurant: RestaurantEntity,
    onSaveStorefront: (RestaurantEntity) -> Unit
) {
    val extra = LocalPitaquiColors.current
    val accentOptions = listOf("#FF6B2C", "#D4AF37", "#0EA5A4", "#C2410C", "#166534", "#1D4ED8")

    var selectedTheme by remember(restaurant.id) { mutableStateOf(StorefrontTheme.fromRaw(restaurant.storefrontTheme)) }
    var accentHex by remember(restaurant.id) { mutableStateOf(restaurant.brandColorHex.ifBlank { selectedTheme.defaultAccentHex }) }
    var tagline by remember(restaurant.id) { mutableStateOf(restaurant.tagline) }
    var announcement by remember(restaurant.id) { mutableStateOf(restaurant.announcement) }
    var isOpen by remember(restaurant.id) { mutableStateOf(restaurant.isOpen) }
    var acceptsDelivery by remember(restaurant.id) { mutableStateOf(restaurant.acceptsDelivery) }
    var acceptsPickup by remember(restaurant.id) { mutableStateOf(restaurant.acceptsPickup) }
    var deliveryFeeText by remember(restaurant.id) { mutableStateOf(restaurant.deliveryFeeKz.toString()) }
    var minOrderText by remember(restaurant.id) { mutableStateOf(restaurant.minOrderKz.toString()) }
    var etaText by remember(restaurant.id) { mutableStateOf(restaurant.etaMinutes.toString()) }
    var selectedMethods by remember(restaurant.id) {
        mutableStateOf(PaymentMethod.parseCsv(restaurant.paymentMethodsCsv).toSet())
    }
    var accountHint by remember(restaurant.id) { mutableStateOf(restaurant.paymentAccountHint) }

    val previewAccent = parseHexColor(accentHex, Color(0xFFFF6B2C))

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Live Storefront Preview
        Surface(
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            listOf(Color(selectedTheme.heroTintHex), previewAccent.copy(alpha = 0.72f))
                        )
                    )
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Storefront, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Text(
                            tr(
                                "LIVE STOREFRONT PREVIEW • ${selectedTheme.displayName.uppercase()}",
                                "PRÉ-VISUALIZAÇÃO • ${selectedTheme.displayName.uppercase()}",
                                "APERÇU EN DIRECT • ${selectedTheme.displayName.uppercase()}"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.9f),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(restaurant.name, style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.ExtraBold)
                    Text(
                        tagline.ifBlank { tr("Add a signature tagline for your guests", "Adicione um slogan para os clientes", "Ajoutez un slogan pour vos clients") },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                    if (announcement.isNotBlank()) {
                        Surface(color = Color.White.copy(alpha = 0.18f), shape = RoundedCornerShape(8.dp)) {
                            Text(announcement, style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                }
            }
        }

        // Theme selection
        Text(tr("Storefront Theme", "Tema da Vitrine", "Thème de la vitrine"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(StorefrontTheme.entries) { theme ->
                FilterChip(
                    selected = selectedTheme == theme,
                    onClick = {
                        selectedTheme = theme
                        accentHex = theme.defaultAccentHex
                    },
                    label = { Text(theme.displayName) }
                )
            }
        }

        // Brand accent swatches
        Text(tr("Brand Accent Color", "Cor de Destaque", "Couleur d'accentuation"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(accentOptions) { hex ->
                val color = parseHexColor(hex, Color(0xFFFF6B2C))
                FilterChip(
                    selected = accentHex.equals(hex, ignoreCase = true),
                    onClick = { accentHex = hex },
                    leadingIcon = {
                        Box(modifier = Modifier.size(14.dp).background(color, CircleShape))
                    },
                    label = { Text(hex) }
                )
            }
        }

        OutlinedTextField(value = tagline, onValueChange = { tagline = it }, label = { Text(tr("Storefront tagline", "Slogan da vitrine", "Slogan de la vitrine")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = announcement, onValueChange = { announcement = it }, label = { Text(tr("Live announcement banner (optional)", "Anúncio em destaque (opcional)", "Bannière d'annonce (optionnel)")) }, modifier = Modifier.fillMaxWidth())

        // Fulfillment & Delivery settings
        Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, extra.cardBorder), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr("Ordering & Delivery", "Pedidos e Entregas", "Commandes & Livraison"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Storefront Open", "Vitrine Aberta", "Vitrine ouverte"), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isOpen, onCheckedChange = { isOpen = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Accept Delivery Orders", "Aceitar Entregas", "Accepter les livraisons"), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = acceptsDelivery, onCheckedChange = { acceptsDelivery = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Accept Pickup Orders", "Aceitar Levantamento", "Accepter à emporter"), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = acceptsPickup, onCheckedChange = { acceptsPickup = it })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = deliveryFeeText, onValueChange = { deliveryFeeText = it }, label = { Text(tr("Delivery fee", "Entrega", "Livraison")) }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = minOrderText, onValueChange = { minOrderText = it }, label = { Text(tr("Min order", "Mínimo", "Minimum")) }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = etaText, onValueChange = { etaText = it }, label = { Text(tr("ETA (m)", "Tempo (m)", "Délai (m)")) }, singleLine = true, modifier = Modifier.weight(1f))
                }
            }
        }

        // Accepted payment methods & verification instructions
        Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, extra.cardBorder), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr("Payments Accepted", "Pagamentos Aceites", "Paiements acceptés"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PaymentMethod.entries) { method ->
                        val active = method in selectedMethods
                        FilterChip(
                            selected = active,
                            onClick = {
                                val next = selectedMethods.toMutableSet()
                                if (active && next.size > 1) next.remove(method) else next.add(method)
                                selectedMethods = next
                            },
                            label = { Text(method.shortLabel) }
                        )
                    }
                }
                OutlinedTextField(
                    value = accountHint,
                    onValueChange = { accountHint = it },
                    label = { Text(tr("Payment instructions (PayFast / EFT / M-Pesa / NIB)", "Instruções (M-Pesa / e-Mola / NIB / EFT)", "Instructions (EFT / M-Pesa / NIB)")) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Button(
            onClick = {
                onSaveStorefront(
                    restaurant.copy(
                        storefrontTheme = selectedTheme.name,
                        brandColorHex = accentHex,
                        tagline = tagline.trim(),
                        announcement = announcement.trim(),
                        isOpen = isOpen,
                        acceptsDelivery = acceptsDelivery,
                        acceptsPickup = acceptsPickup,
                        deliveryFeeKz = deliveryFeeText.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                        minOrderKz = minOrderText.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                        etaMinutes = etaText.toIntOrNull()?.coerceIn(5, 240) ?: 30,
                        paymentMethodsCsv = selectedMethods.joinToString(",") { it.name },
                        paymentAccountHint = accountHint.trim()
                    )
                )
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_storefront_btn")
        ) {
            Text(tr("Publish Storefront Live", "Publicar Vitrine", "Publier la vitrine"), color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun IncomingOrderCard(
    order: FoodOrder,
    onAdvanceStatus: (FoodOrder, OrderStatus) -> Unit,
    onConfirmPayment: (FoodOrder, PaymentStatus) -> Unit,
    onDispatchCourier: (FoodOrder, String, String, Int, DeviceCoordinates?, Boolean) -> Unit
) {
    val extra = LocalPitaquiColors.current
    val nextStatus = order.orderStatus.nextAction(order.fulfillmentType)
    var showDispatchDialog by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, extra.cardBorder),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${order.orderCode} • ${order.customerName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                OrderStatusBadge(order.orderStatus)
            }
            Text(
                "${localizeFulfillment(order.fulfillmentType)} • ${order.customerPhone}" +
                    if (order.deliveryAddress.isNotBlank()) " • ${order.deliveryAddress}" else "",
                style = MaterialTheme.typography.bodySmall,
                color = extra.mutedText
            )
            Text(order.itemsSummary, style = MaterialTheme.typography.bodySmall)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${formatKz(order.totalKz)} (${order.paymentMethod.shortLabel})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                PaymentStatusBadge(order.paymentStatus)
            }
            if (order.paymentReference.isNotBlank()) {
                Text(tr("Ref: ${order.paymentReference}", "Ref: ${order.paymentReference}", "Réf : ${order.paymentReference}"), style = MaterialTheme.typography.labelSmall, color = extra.info)
            }

            // Payment confirmation button
            if (order.paymentStatus != PaymentStatus.PAID && order.orderStatus != OrderStatus.CANCELLED) {
                OutlinedButton(
                    onClick = { onConfirmPayment(order, PaymentStatus.PAID) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(16.dp), tint = extra.success)
                    Spacer(Modifier.width(6.dp))
                    Text(tr("Confirm Payment Received", "Confirmar Pagamento Recebido", "Confirmer le paiement"), color = extra.success)
                }
            }

            // Order status + live courier GPS controls
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (nextStatus != null) {
                    Button(
                        onClick = { onAdvanceStatus(order, nextStatus) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(localizeOrderStatus(nextStatus), color = Color.White, maxLines = 1)
                    }
                }
                if (order.fulfillmentType == FulfillmentType.DELIVERY &&
                    order.orderStatus !in listOf(OrderStatus.DELIVERED, OrderStatus.CANCELLED)
                ) {
                    OutlinedButton(
                        onClick = { showDispatchDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Filled.DeliveryDining, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Live GPS", "GPS ao Vivo", "GPS direct"), maxLines = 1)
                    }
                }
            }
        }
    }

    if (showDispatchDialog) {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        var courierName by remember { mutableStateOf(order.courierName) }
        var courierPhone by remember { mutableStateOf(order.courierPhone) }
        var etaText by remember { mutableStateOf(order.etaMinutes.toString()) }
        var liveCoords by remember {
            mutableStateOf(
                if (order.courierLat != null && order.courierLng != null) {
                    DeviceCoordinates(order.courierLat, order.courierLng)
                } else null
            )
        }
        var gpsLoading by remember { mutableStateOf(false) }

        val gpsLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { result ->
            if (result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
            ) {
                scope.launch {
                    gpsLoading = true
                    liveCoords = fetchCurrentCoordinates(context)
                    gpsLoading = false
                }
            }
        }

        AlertDialog(
            onDismissRequest = { showDispatchDialog = false },
            title = { Text(tr("Dispatch & Live GPS", "Despacho e GPS ao Vivo", "Envoi & GPS en direct")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = courierName, onValueChange = { courierName = it }, label = { Text(tr("Courier name", "Nome do estafeta", "Nom du livreur")) }, singleLine = true)
                    OutlinedTextField(value = courierPhone, onValueChange = { courierPhone = it }, label = { Text(tr("Courier phone", "Telefone do estafeta", "Téléphone du livreur")) }, singleLine = true)
                    OutlinedTextField(value = etaText, onValueChange = { etaText = it }, label = { Text(tr("Updated ETA (minutes)", "Tempo estimado (min)", "Délai estimé (min)")) }, singleLine = true)
                    OutlinedButton(
                        onClick = {
                            if (hasLocationPermission(context)) {
                                scope.launch {
                                    gpsLoading = true
                                    liveCoords = fetchCurrentCoordinates(context)
                                    gpsLoading = false
                                }
                            } else {
                                gpsLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            when {
                                gpsLoading -> tr("Reading GPS…", "A ler GPS…", "Lecture GPS…")
                                liveCoords != null -> "GPS (${"%.4f".format(liveCoords!!.latitude)}, ${"%.4f".format(liveCoords!!.longitude)})"
                                else -> tr("Share My Live GPS Pin", "Partilhar o meu GPS", "Partager mon GPS")
                            }
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onDispatchCourier(
                        order,
                        courierName,
                        courierPhone,
                        etaText.toIntOrNull()?.coerceIn(1, 240) ?: order.etaMinutes,
                        liveCoords,
                        order.orderStatus in listOf(OrderStatus.PLACED, OrderStatus.ACCEPTED, OrderStatus.PREPARING, OrderStatus.READY)
                    )
                    showDispatchDialog = false
                }) { Text(tr("Broadcast Live", "Transmitir ao Vivo", "Diffuser en direct"), color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showDispatchDialog = false }) { Text(tr("Cancel", "Cancelar", "Annuler")) }
            }
        )
    }
}

@Composable
fun IncomingCloudReservationCard(
    res: CloudReservation,
    onUpdateStatus: (String, String, ReservationStatus, String?) -> Unit
) {
    val extra = LocalPitaquiColors.current
    val st = ReservationStatus.entries.firstOrNull { it.name == res.status } ?: ReservationStatus.PENDING
    Card(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, extra.cardBorder),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${res.code} • ${res.guestName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                ReservationStatusBadge(st)
            }
            Text("${res.dateLabel} • ${res.timeSlot} • ${res.partySize} ${tr("guests", "pess.", "pers.")} • ${res.guestPhone}", style = MaterialTheme.typography.bodySmall, color = extra.mutedText)
            if (res.notes.isNotBlank()) {
                Text(tr("Notes: ${res.notes}", "Notas: ${res.notes}", "Notes : ${res.notes}"), style = MaterialTheme.typography.labelSmall, color = extra.mutedText)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { onUpdateStatus(res.id, res.code, ReservationStatus.CONFIRMED, null) },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text(tr("Accept", "Aceitar", "Accepter"), color = Color.White) }
                OutlinedButton(
                    onClick = { onUpdateStatus(res.id, res.code, ReservationStatus.CHECKED_IN, null) },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("Check-in") }
                OutlinedButton(
                    onClick = { onUpdateStatus(res.id, res.code, ReservationStatus.CANCELLED, null) },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text(tr("Cancel", "Cancelar", "Annuler")) }
            }
        }
    }
}
