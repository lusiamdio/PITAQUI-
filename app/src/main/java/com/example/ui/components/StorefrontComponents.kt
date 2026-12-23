package com.example.ui.components

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CartItem
import com.example.data.model.FulfillmentType
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.RestaurantEntity
import com.example.data.model.StorefrontTheme
import com.example.data.model.UserProfile
import com.example.data.model.computeOrderTotals
import com.example.data.model.parseHexColor
import com.example.location.DeviceCoordinates
import com.example.location.fetchCurrentCoordinates
import com.example.location.hasLocationPermission
import com.example.ui.theme.LocalPitaquiColors
import com.example.util.tr
import kotlinx.coroutines.launch

@Composable
fun localizeOrderStatus(status: OrderStatus): String = when (status) {
    OrderStatus.PLACED -> tr("Placed", "Recebido", "Reçue")
    OrderStatus.ACCEPTED -> tr("Accepted", "Aceite", "Acceptée")
    OrderStatus.PREPARING -> tr("Preparing", "A preparar", "En préparation")
    OrderStatus.READY -> tr("Ready", "Pronto", "Prête")
    OrderStatus.OUT_FOR_DELIVERY -> tr("On the way", "A caminho", "En livraison")
    OrderStatus.DELIVERED -> tr("Delivered", "Entregue", "Livrée")
    OrderStatus.CANCELLED -> tr("Cancelled", "Cancelado", "Annulée")
}

@Composable
fun localizePaymentStatus(status: PaymentStatus): String = when (status) {
    PaymentStatus.PENDING -> tr("Payment pending", "Pagamento pendente", "Paiement en attente")
    PaymentStatus.AWAITING_CONFIRMATION -> tr("Verifying", "A verificar", "Vérification")
    PaymentStatus.PAID -> tr("Paid", "Pago", "Payé")
    PaymentStatus.REFUNDED -> tr("Refunded", "Reembolsado", "Remboursé")
}

@Composable
fun localizeFulfillment(type: FulfillmentType): String = when (type) {
    FulfillmentType.DELIVERY -> tr("Delivery", "Entrega", "Livraison")
    FulfillmentType.PICKUP -> tr("Pickup", "Levantamento", "À emporter")
    FulfillmentType.DINE_IN -> tr("Dine-in", "No local", "Sur place")
}

@Composable
fun OrderStatusBadge(status: OrderStatus, modifier: Modifier = Modifier) {
    val extra = LocalPitaquiColors.current
    val (bg, fg) = when (status) {
        OrderStatus.DELIVERED -> extra.successSoft to extra.success
        OrderStatus.OUT_FOR_DELIVERY, OrderStatus.READY -> extra.infoSoft to extra.info
        OrderStatus.PLACED, OrderStatus.ACCEPTED, OrderStatus.PREPARING -> extra.warningSoft to extra.warning
        OrderStatus.CANCELLED -> extra.dangerSoft to extra.danger
    }
    Surface(modifier = modifier, color = bg, shape = RoundedCornerShape(99.dp)) {
        Text(
            text = localizeOrderStatus(status),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun PaymentStatusBadge(status: PaymentStatus, modifier: Modifier = Modifier) {
    val extra = LocalPitaquiColors.current
    val (bg, fg) = when (status) {
        PaymentStatus.PAID -> extra.successSoft to extra.success
        PaymentStatus.AWAITING_CONFIRMATION -> extra.infoSoft to extra.info
        PaymentStatus.PENDING -> extra.warningSoft to extra.warning
        PaymentStatus.REFUNDED -> extra.dangerSoft to extra.danger
    }
    Surface(modifier = modifier, color = bg, shape = RoundedCornerShape(99.dp)) {
        Text(
            text = localizePaymentStatus(status),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun StorefrontHeroBanner(
    restaurant: RestaurantEntity,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val theme = remember(restaurant.storefrontTheme) { StorefrontTheme.fromRaw(restaurant.storefrontTheme) }
    val accent = remember(restaurant.brandColorHex, theme) {
        parseHexColor(restaurant.brandColorHex, parseHexColor(theme.defaultAccentHex, Color(0xFFFF6B2C)))
    }
    val heroTint = Color(theme.heroTintHex)
    val extra = LocalPitaquiColors.current

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth().height(300.dp)) {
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
                            colors = listOf(
                                heroTint.copy(alpha = 0.62f),
                                heroTint.copy(alpha = 0.25f),
                                heroTint.copy(alpha = 0.92f)
                            )
                        )
                    )
            )

            // Top bar actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(color = Color.White.copy(alpha = 0.92f), shape = CircleShape) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Back", "Voltar", "Retour"), tint = Color(0xFF171717))
                    }
                }
                Surface(
                    color = accent.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(99.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Filled.Storefront, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Text(
                            theme.displayName.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Surface(color = Color.White.copy(alpha = 0.92f), shape = CircleShape) {
                    IconButton(onClick = onToggleFavorite, modifier = Modifier.testTag("detail_fav_btn")) {
                        Icon(
                            if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = tr("Favorite", "Favorito", "Favori"),
                            tint = if (isFavorite) accent else Color(0xFF171717)
                        )
                    }
                }
            }

            // Bottom branded headline block
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = if (restaurant.isOpen) extra.success else Color(0xFF424242),
                        shape = RoundedCornerShape(99.dp)
                    ) {
                        Text(
                            if (restaurant.isOpen) tr("Open now", "Aberto agora", "Ouvert") else tr("Closed", "Fechado", "Fermé"),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (restaurant.acceptsDelivery) {
                        Surface(color = accent, shape = RoundedCornerShape(99.dp)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.DeliveryDining, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                Text("${restaurant.etaMinutes} min", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (restaurant.acceptsPickup) {
                        Surface(color = Color.White.copy(alpha = 0.22f), shape = RoundedCornerShape(99.dp)) {
                            Text(
                                tr("Pickup", "Levantamento", "À emporter"),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Text(
                    restaurant.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (restaurant.tagline.isNotBlank()) {
                    Text(
                        restaurant.tagline,
                        style = MaterialTheme.typography.bodyMedium,
                        color = accent.copy(alpha = 0.95f),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2
                    )
                }

                Text(
                    "${restaurant.category} • ${restaurant.neighborhood}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }

        // Live announcement banner
        if (restaurant.announcement.isNotBlank()) {
            Surface(
                color = accent.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Campaign, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    Text(
                        restaurant.announcement,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Storefront fulfillment & payment strip
        val methods = remember(restaurant.paymentMethodsCsv) { PaymentMethod.parseCsv(restaurant.paymentMethodsCsv) }
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (restaurant.acceptsDelivery) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.DeliveryDining, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                            Text(
                                if (restaurant.deliveryFeeKz == 0) tr("Free delivery", "Entrega grátis", "Livraison gratuite")
                                else tr(
                                    "Delivery ${formatKz(restaurant.deliveryFeeKz)}",
                                    "Entrega ${formatKz(restaurant.deliveryFeeKz)}",
                                    "Livraison ${formatKz(restaurant.deliveryFeeKz)}"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
            if (restaurant.minOrderKz > 0) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, extra.cardBorder)
                    ) {
                        Text(
                            "Min ${formatKz(restaurant.minOrderKz)}",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
            items(methods) { method ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            if (method == PaymentMethod.CASH) Icons.Filled.Payments else Icons.Filled.CreditCard,
                            contentDescription = null,
                            tint = extra.mutedText,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(method.shortLabel, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderCheckoutSheet(
    restaurant: RestaurantEntity,
    cartItems: List<CartItem>,
    profile: UserProfile,
    onDismiss: () -> Unit,
    onPlaceOrder: (
        customerName: String,
        customerPhone: String,
        fulfillmentType: FulfillmentType,
        deliveryAddress: String,
        deliveryCoords: DeviceCoordinates?,
        paymentMethod: PaymentMethod,
        paymentReference: String,
        notes: String
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extra = LocalPitaquiColors.current
    val accent = remember(restaurant.brandColorHex) {
        parseHexColor(restaurant.brandColorHex, Color(0xFFFF6B2C))
    }

    val fulfillmentOptions = remember(restaurant.acceptsDelivery, restaurant.acceptsPickup) {
        buildList {
            if (restaurant.acceptsDelivery) add(FulfillmentType.DELIVERY)
            if (restaurant.acceptsPickup) add(FulfillmentType.PICKUP)
            add(FulfillmentType.DINE_IN)
        }
    }
    val paymentMethods = remember(restaurant.paymentMethodsCsv) {
        PaymentMethod.parseCsv(restaurant.paymentMethodsCsv)
    }

    var fulfillment by remember { mutableStateOf(fulfillmentOptions.first()) }
    var paymentMethod by remember { mutableStateOf(paymentMethods.first()) }
    var customerName by remember { mutableStateOf(if (profile.isGuest) "" else profile.fullName) }
    var customerPhone by remember { mutableStateOf(profile.phone) }
    var address by remember { mutableStateOf(profile.preferredLocation.takeIf { !it.startsWith("Definir") }.orEmpty()) }
    var deliveryCoords by remember { mutableStateOf<DeviceCoordinates?>(null) }
    var paymentReference by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var fetchingGps by remember { mutableStateOf(false) }

    val totals = remember(cartItems, fulfillment, restaurant.deliveryFeeKz) {
        computeOrderTotals(cartItems, fulfillment, restaurant.deliveryFeeKz)
    }
    val meetsMinimum = restaurant.minOrderKz <= 0 || totals.subtotalKz >= restaurant.minOrderKz
    val canSubmit = totals.itemCount > 0 &&
        customerPhone.trim().length >= 6 &&
        meetsMinimum &&
        (fulfillment != FulfillmentType.DELIVERY || address.isNotBlank())

    val gpsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            scope.launch {
                fetchingGps = true
                val coords = fetchCurrentCoordinates(context)
                if (coords != null) {
                    deliveryCoords = coords
                    if (address.isBlank()) {
                        address = "GPS ${"%.5f".format(coords.latitude)}, ${"%.5f".format(coords.longitude)}"
                    }
                }
                fetchingGps = false
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                tr("Checkout • ${restaurant.name}", "Finalizar • ${restaurant.name}", "Paiement • ${restaurant.name}"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            // Cart summary
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    cartItems.forEach { item ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${item.quantity}x ${item.dish.name}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            Text(formatKz(item.dish.priceKz * item.quantity), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    HorizontalDivider()
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(tr("Subtotal", "Subtotal", "Sous-total"), style = MaterialTheme.typography.bodySmall, color = extra.mutedText)
                        Text(formatKz(totals.subtotalKz), style = MaterialTheme.typography.bodySmall)
                    }
                    if (fulfillment == FulfillmentType.DELIVERY) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(tr("Delivery fee", "Taxa de entrega", "Frais de livraison"), style = MaterialTheme.typography.bodySmall, color = extra.mutedText)
                            Text(
                                if (totals.deliveryFeeKz == 0) tr("Free", "Grátis", "Gratuit") else formatKz(totals.deliveryFeeKz),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                        Text(formatKz(totals.totalKz), style = MaterialTheme.typography.titleSmall, color = accent, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            if (!meetsMinimum) {
                Text(
                    tr(
                        "Minimum order is ${formatKz(restaurant.minOrderKz)}. Add ${formatKz(restaurant.minOrderKz - totals.subtotalKz)} more.",
                        "Pedido mínimo de ${formatKz(restaurant.minOrderKz)}. Adicione mais ${formatKz(restaurant.minOrderKz - totals.subtotalKz)}.",
                        "Commande minimale de ${formatKz(restaurant.minOrderKz)}. Ajoutez ${formatKz(restaurant.minOrderKz - totals.subtotalKz)}."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = extra.danger
                )
            }

            // Fulfillment selector
            Text(tr("Fulfillment", "Modalidade", "Mode de réception"), style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(fulfillmentOptions) { option ->
                    FilterChip(
                        selected = fulfillment == option,
                        onClick = { fulfillment = option },
                        leadingIcon = {
                            Icon(
                                when (option) {
                                    FulfillmentType.DELIVERY -> Icons.Filled.DeliveryDining
                                    FulfillmentType.PICKUP -> Icons.Filled.ShoppingBag
                                    FulfillmentType.DINE_IN -> Icons.Filled.Restaurant
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(localizeFulfillment(option)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = accent.copy(alpha = 0.16f))
                    )
                }
            }

            if (fulfillment == FulfillmentType.DELIVERY) {
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(tr("Delivery address", "Morada de entrega", "Adresse de livraison")) },
                    modifier = Modifier.fillMaxWidth().testTag("checkout_address_input"),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                if (hasLocationPermission(context)) {
                                    scope.launch {
                                        fetchingGps = true
                                        val coords = fetchCurrentCoordinates(context)
                                        if (coords != null) {
                                            deliveryCoords = coords
                                            if (address.isBlank()) {
                                                address = "GPS ${"%.5f".format(coords.latitude)}, ${"%.5f".format(coords.longitude)}"
                                            }
                                        }
                                        fetchingGps = false
                                    }
                                } else {
                                    gpsLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            }
                        ) {
                            Icon(
                                Icons.Filled.MyLocation,
                                contentDescription = tr("Use GPS for live delivery pin", "Usar GPS para entrega", "Utiliser le GPS pour la livraison"),
                                tint = if (deliveryCoords != null) extra.success else accent
                            )
                        }
                    }
                )
                if (deliveryCoords != null) {
                    Text(
                        tr(
                            "Live GPS pin attached for accurate route tracking.",
                            "Localização GPS anexada para rastreio preciso.",
                            "Position GPS ajoutée pour un suivi précis."
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = extra.success
                    )
                } else if (fetchingGps) {
                    Text(
                        tr("Getting GPS pin…", "A obter pin GPS…", "Localisation GPS…"),
                        style = MaterialTheme.typography.labelSmall,
                        color = extra.mutedText
                    )
                }
            }

            // Customer details
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it },
                    label = { Text(tr("Your name", "Seu nome", "Votre nom")) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = { customerPhone = it },
                    label = { Text(tr("Phone", "Telefone", "Téléphone")) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("checkout_phone_input")
                )
            }

            // Payment method selector
            Text(tr("Payment Method", "Método de Pagamento", "Moyen de paiement"), style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(paymentMethods) { method ->
                    FilterChip(
                        selected = paymentMethod == method,
                        onClick = { paymentMethod = method },
                        label = { Text(method.shortLabel) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = accent.copy(alpha = 0.16f))
                    )
                }
            }

            if (paymentMethod != PaymentMethod.CASH) {
                Surface(
                    color = extra.infoSoft,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            tr("Restaurant Payment Verification", "Verificação de Pagamento", "Vérification du paiement"),
                            style = MaterialTheme.typography.labelLarge,
                            color = extra.info
                        )
                        Text(
                            if (restaurant.paymentAccountHint.isNotBlank()) {
                                "${paymentMethod.label}: ${restaurant.paymentAccountHint}"
                            } else {
                                tr(
                                    "Pay via ${paymentMethod.label} and paste your receipt/transaction reference below (or submit it later on the live tracking screen). The restaurant confirms receipt in real time.",
                                    "Pague via ${paymentMethod.label} e insira a referência abaixo (ou envie mais tarde no rastreio). O restaurante confirma em tempo real.",
                                    "Payez via ${paymentMethod.label} et indiquez votre référence ci-dessous (ou plus tard dans le suivi). Le restaurant confirme en temps réel."
                                )
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                OutlinedTextField(
                    value = paymentReference,
                    onValueChange = { paymentReference = it },
                    label = { Text(tr("Payment / transfer reference (optional)", "Referência de pagamento (opcional)", "Référence de paiement (optionnel)")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("checkout_payment_ref_input")
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(tr("Order notes / allergies (optional)", "Notas / alergias (opcional)", "Notes / allergies (optionnel)")) },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Schedule, contentDescription = null, tint = extra.mutedText, modifier = Modifier.size(16.dp))
                Text(
                    tr(
                        "Estimated time: ~${restaurant.etaMinutes} min • Live status updates enabled",
                        "Tempo estimado: ~${restaurant.etaMinutes} min • Actualizações em tempo real",
                        "Temps estimé : ~${restaurant.etaMinutes} min • Suivi en direct activé"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = extra.mutedText
                )
            }

            Button(
                onClick = {
                    onPlaceOrder(
                        customerName,
                        customerPhone,
                        fulfillment,
                        address,
                        deliveryCoords,
                        paymentMethod,
                        paymentReference,
                        notes
                    )
                },
                enabled = canSubmit,
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("place_order_confirm_btn")
            ) {
                Text(
                    tr(
                        "Place Order • ${formatKz(totals.totalKz)}",
                        "Confirmar Pedido • ${formatKz(totals.totalKz)}",
                        "Commander • ${formatKz(totals.totalKz)}"
                    ),
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text(tr("Keep browsing", "Continuar a ver", "Continuer"))
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}
