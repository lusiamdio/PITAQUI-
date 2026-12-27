package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.FoodOrder
import com.example.data.model.FulfillmentType
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.ui.components.EmptyStateView
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.components.formatKz
import com.example.ui.components.localizeFulfillment
import com.example.ui.components.localizeOrderStatus
import com.example.ui.layout.LocalWindowSizeClass
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import com.example.location.openExternalUrl
import com.example.ui.theme.LocalPitaquiColors
import com.example.util.tr

@Composable
fun OrderTrackingScreen(
    order: FoodOrder?,
    checkoutUrl: String? = null,
    onBack: () -> Unit,
    onSubmitPaymentReference: (orderId: String, reference: String) -> Unit,
    onCancelOrder: (orderId: String) -> Unit
) {
    val extra = LocalPitaquiColors.current
    val context = LocalContext.current
    val windowSize = LocalWindowSizeClass.current
    var paymentRefInput by remember(order?.id) { mutableStateOf(order?.paymentReference.orEmpty()) }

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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("tracking_back_btn")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Back", "Voltar", "Retour"))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(tr("Live Order Tracking", "Rastreio em Tempo Real", "Suivi en direct"), style = MaterialTheme.typography.titleLarge)
                Text(
                    order?.let { "${it.orderCode} • ${it.restaurantName}" }
                        ?: tr("Connecting to live updates…", "A ligar às actualizações…", "Connexion au suivi…"),
                    style = MaterialTheme.typography.labelSmall,
                    color = extra.mutedText
                )
            }
            if (order != null) {
                Surface(color = extra.successSoft, shape = RoundedCornerShape(99.dp)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(extra.success, CircleShape)
                        )
                        Text(tr("LIVE", "AO VIVO", "DIRECT"), style = MaterialTheme.typography.labelSmall, color = extra.success, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        if (order == null) {
            EmptyStateView(
                icon = { Icon(Icons.Filled.DeliveryDining, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                title = tr("Loading live order…", "A carregar pedido…", "Chargement de la commande…"),
                subtitle = tr("Waiting for real-time status from Firestore.", "A aguardar actualizações em tempo real.", "En attente du statut en temps réel.")
            )
            return@Column
        }

        val progress = order.deliveryProgress()
        val remainingKm = order.remainingDistanceKm()

        val etaCard: @Composable () -> Unit = {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, extra.cardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                when (order.orderStatus) {
                                    OrderStatus.DELIVERED -> tr("Delivered", "Entregue", "Livré")
                                    OrderStatus.CANCELLED -> tr("Order cancelled", "Pedido cancelado", "Commande annulée")
                                    else -> "~${order.etaMinutes} min ETA"
                                },
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                "${localizeFulfillment(order.fulfillmentType)} • ${localizeOrderStatus(order.orderStatus)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = extra.mutedText
                            )
                        }
                        OrderStatusBadge(order.orderStatus)
                    }

                    LiveDeliveryRouteCanvas(
                        progress = progress,
                        isCancelled = order.orderStatus == OrderStatus.CANCELLED,
                        hasLiveGps = order.courierLat != null && order.courierLng != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (windowSize.isExpanded) 260.dp else 180.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Filled.Restaurant, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Text(order.restaurantName, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                        }
                        if (remainingKm != null) {
                            Text(
                                tr("$remainingKm km away", "A $remainingKm km", "À $remainingKm km"),
                                style = MaterialTheme.typography.labelSmall,
                                color = extra.info,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Text(
                                if (order.fulfillmentType == FulfillmentType.DELIVERY) {
                                    tr("Awaiting courier GPS", "A aguardar GPS do estafeta", "En attente du GPS livreur")
                                } else {
                                    localizeFulfillment(order.fulfillmentType)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = extra.mutedText
                            )
                        }
                    }
                }
            }
        }

        val courierCard: @Composable () -> Unit = {
            if (order.courierName.isNotBlank() || order.courierPhone.isNotBlank()) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, extra.cardBorder)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Surface(color = extra.infoSoft, shape = CircleShape, modifier = Modifier.size(44.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.DeliveryDining, contentDescription = null, tint = extra.info)
                                }
                            }
                            Column {
                                Text(
                                    order.courierName.ifBlank { tr("Assigned Courier", "Estafeta Atribuído", "Livreur assigné") },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    if (order.courierLat != null && order.courierLng != null) {
                                        tr("Sharing live GPS location", "A partilhar GPS em tempo real", "Partage GPS en direct")
                                    } else {
                                        tr("Courier assigned to your order", "Estafeta atribuído ao seu pedido", "Livreur assigné à votre commande")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extra.mutedText
                                )
                            }
                        }
                        if (order.courierPhone.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${order.courierPhone}"))
                                    context.startActivity(intent)
                                }
                            ) {
                                Icon(Icons.Filled.Call, contentDescription = tr("Call courier", "Ligar ao estafeta", "Appeler le livreur"), tint = extra.success)
                            }
                        }
                    }
                }
            }
        }

        val paymentCard: @Composable () -> Unit = {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, extra.cardBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Payments, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(order.paymentMethod.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        PaymentStatusBadge(order.paymentStatus)
                    }

                    if (order.paymentReference.isNotBlank()) {
                        Text(
                            tr("Reference: ${order.paymentReference}", "Referência: ${order.paymentReference}", "Référence : ${order.paymentReference}"),
                            style = MaterialTheme.typography.bodySmall,
                            color = extra.mutedText
                        )
                    }

                    if (!checkoutUrl.isNullOrBlank() &&
                        checkoutUrl.startsWith("https://") &&
                        order.paymentStatus in setOf(PaymentStatus.PENDING, PaymentStatus.AWAITING_CONFIRMATION) &&
                        order.orderStatus != OrderStatus.CANCELLED
                    ) {
                        Button(
                            onClick = { openExternalUrl(context, checkoutUrl) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("tracking_complete_payment_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                tr("Complete Payment Now", "Concluir Pagamento Agora", "Finaliser le paiement"),
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (order.paymentStatus == PaymentStatus.PENDING &&
                        order.paymentMethod != PaymentMethod.CASH &&
                        order.orderStatus != OrderStatus.CANCELLED
                    ) {
                        OutlinedTextField(
                            value = paymentRefInput,
                            onValueChange = { paymentRefInput = it },
                            label = { Text(tr("Enter payment / MCX reference", "Insira a referência de pagamento", "Saisissez la référence de paiement")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("tracking_payment_ref_input")
                        )
                        Button(
                            onClick = { onSubmitPaymentReference(order.id, paymentRefInput) },
                            enabled = paymentRefInput.trim().length >= 3,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("tracking_submit_ref_btn")
                        ) {
                            Text(tr("Send payment proof to restaurant", "Enviar comprovativo ao restaurante", "Envoyer la preuve au restaurant"), color = Color.White)
                        }
                    }
                }
            }
        }

        val timelineCard: @Composable () -> Unit = {
            val steps = remember(order.fulfillmentType) {
                if (order.fulfillmentType == FulfillmentType.DELIVERY) {
                    listOf(
                        OrderStatus.PLACED,
                        OrderStatus.ACCEPTED,
                        OrderStatus.PREPARING,
                        OrderStatus.READY,
                        OrderStatus.OUT_FOR_DELIVERY,
                        OrderStatus.DELIVERED
                    )
                } else {
                    listOf(
                        OrderStatus.PLACED,
                        OrderStatus.ACCEPTED,
                        OrderStatus.PREPARING,
                        OrderStatus.READY,
                        OrderStatus.DELIVERED
                    )
                }
            }
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, extra.cardBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr("Live Progress", "Progresso ao Vivo", "Avancement en direct"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    steps.forEach { step ->
                        val reached = order.orderStatus != OrderStatus.CANCELLED && order.orderStatus.stepIndex >= step.stepIndex
                        val isCurrent = order.orderStatus == step
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = if (reached) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                contentDescription = localizeOrderStatus(step),
                                tint = when {
                                    isCurrent -> MaterialTheme.colorScheme.primary
                                    reached -> extra.success
                                    else -> extra.mutedText.copy(alpha = 0.5f)
                                },
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = localizeOrderStatus(step),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isCurrent) FontWeight.ExtraBold else if (reached) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (reached) MaterialTheme.colorScheme.onSurface else extra.mutedText
                            )
                            if (isCurrent && order.orderStatus != OrderStatus.DELIVERED) {
                                Spacer(Modifier.weight(1f))
                                Text(tr("Now", "Agora", "En cours"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        val summaryCard: @Composable () -> Unit = {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, extra.cardBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(
                            tr(
                                "Order Summary (${order.itemCount} items)",
                                "Resumo do Pedido (${order.itemCount} itens)",
                                "Récapitulatif (${order.itemCount} articles)"
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(order.itemsSummary, style = MaterialTheme.typography.bodySmall)
                    if (order.deliveryAddress.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = extra.mutedText, modifier = Modifier.size(15.dp))
                            Text(order.deliveryAddress, style = MaterialTheme.typography.bodySmall, color = extra.mutedText)
                        }
                    }
                    if (order.notes.isNotBlank()) {
                        Text(tr("Notes: ${order.notes}", "Notas: ${order.notes}", "Notes : ${order.notes}"), style = MaterialTheme.typography.labelSmall, color = extra.mutedText)
                    }
                    HorizontalDivider()
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(tr("Subtotal", "Subtotal", "Sous-total"), style = MaterialTheme.typography.bodySmall, color = extra.mutedText)
                        Text(formatKz(order.subtotalKz), style = MaterialTheme.typography.bodySmall)
                    }
                    if (order.fulfillmentType == FulfillmentType.DELIVERY) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(tr("Delivery", "Entrega", "Livraison"), style = MaterialTheme.typography.bodySmall, color = extra.mutedText)
                            Text(
                                if (order.deliveryFeeKz == 0) tr("Free", "Grátis", "Gratuit") else formatKz(order.deliveryFeeKz),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                        Text(formatKz(order.totalKz), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
                    }
                    if (order.orderStatus == OrderStatus.PLACED) {
                        Spacer(Modifier.height(4.dp))
                        OutlinedButton(
                            onClick = { onCancelOrder(order.id) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(tr("Cancel Order", "Cancelar Pedido", "Annuler la commande"), color = extra.danger)
                        }
                    }
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (windowSize.isExpanded) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1.1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            etaCard()
                            courierCard()
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            paymentCard()
                            timelineCard()
                            summaryCard()
                        }
                    }
                }
            } else {
                item { etaCard() }
                if (order.courierName.isNotBlank() || order.courierPhone.isNotBlank()) {
                    item { courierCard() }
                }
                item { paymentCard() }
                item { timelineCard() }
                item { summaryCard() }
            }
        }
        }
    }
}

@Composable
private fun LiveDeliveryRouteCanvas(
    progress: Float,
    isCancelled: Boolean,
    hasLiveGps: Boolean,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val extra = LocalPitaquiColors.current
    val pulseTransition = rememberInfiniteTransition(label = "courierPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseScale"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseAlpha"
    )

    val bgColor = MaterialTheme.colorScheme.surfaceVariant
    Canvas(
        modifier = modifier
            .background(
                Brush.linearGradient(listOf(bgColor, bgColor.copy(alpha = 0.65f))),
                RoundedCornerShape(18.dp)
            )
    ) {
        val w = size.width
        val h = size.height
        // Subtle street-grid lines
        val gridColor = Color.Gray.copy(alpha = 0.14f)
        for (i in 1..4) {
            val y = h * (i / 5f)
            drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.5f)
        }
        for (j in 1..5) {
            val x = w * (j / 6f)
            drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1.5f)
        }

        val start = Offset(w * 0.12f, h * 0.72f)
        val control = Offset(w * 0.50f, h * 0.18f)
        val end = Offset(w * 0.88f, h * 0.62f)

        // Full dashed route path
        val fullPath = Path().apply {
            moveTo(start.x, start.y)
            quadraticTo(control.x, control.y, end.x, end.y)
        }
        drawPath(
            path = fullPath,
            color = Color.Gray.copy(alpha = 0.4f),
            style = Stroke(
                width = 6f,
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 12f), 0f)
            )
        )

        // Completed bezier interpolation
        val t = progress.coerceIn(0f, 1f)
        val courierPos = Offset(
            x = (1 - t) * (1 - t) * start.x + 2 * (1 - t) * t * control.x + t * t * end.x,
            y = (1 - t) * (1 - t) * start.y + 2 * (1 - t) * t * control.y + t * t * end.y
        )
        val activeColor = if (isCancelled) extra.danger else primary
        val activePath = Path().apply {
            moveTo(start.x, start.y)
            val steps = 24
            for (s in 1..steps) {
                val u = t * (s.toFloat() / steps)
                val px = (1 - u) * (1 - u) * start.x + 2 * (1 - u) * u * control.x + u * u * end.x
                val py = (1 - u) * (1 - u) * start.y + 2 * (1 - u) * u * control.y + u * u * end.y
                lineTo(px, py)
            }
        }
        drawPath(activePath, color = activeColor, style = Stroke(width = 8f, cap = StrokeCap.Round))

        // Origin Restaurant pin
        drawCircle(color = activeColor, radius = 14f, center = start)
        drawCircle(color = Color.White, radius = 6f, center = start)

        // Destination pin
        drawCircle(color = extra.success, radius = 14f, center = end)
        drawCircle(color = Color.White, radius = 6f, center = end)

        // Pulsing live courier marker
        if (!isCancelled) {
            drawCircle(
                color = (if (hasLiveGps) extra.info else activeColor).copy(alpha = pulseAlpha),
                radius = 18f * pulseScale,
                center = courierPos
            )
        }
        drawCircle(color = if (hasLiveGps) extra.info else activeColor, radius = 16f, center = courierPos)
        drawCircle(color = Color.White, radius = 7f, center = courierPos)
    }
}
