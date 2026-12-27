package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DocumentsReviewStatus
import com.example.data.model.FoodOrder
import com.example.data.model.MenuCategories
import com.example.data.model.MenuItemEntity
import com.example.data.model.OrderStatus
import com.example.data.model.PARTNER_CONTRACT_VERSION
import com.example.data.model.PaymentStatus
import com.example.data.model.PayoutMethod
import com.example.data.model.PayoutRequest
import com.example.data.model.PayoutStatus
import com.example.data.model.PromotionEntity
import com.example.data.model.RankingEngine
import com.example.data.model.ReservationEntity
import com.example.data.model.ReservationStatus
import com.example.data.model.RestaurantCategories
import com.example.data.model.RestaurantEntity
import com.example.data.model.StorefrontTheme
import com.example.data.model.decodePartnerDocs
import com.example.data.model.encodePartnerDocs
import com.example.data.model.hasAllRequiredDocuments
import com.example.data.model.parseHexColor
import com.example.data.repository.CloudReservation
import com.example.location.DeviceCoordinates
import com.example.ui.components.AvailabilityBadge
import com.example.ui.components.DocumentsStatusBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.PartnerContractSection
import com.example.ui.components.PayoutRequestDialog
import com.example.ui.components.PayoutStatusBadge
import com.example.ui.components.ReservationStatusBadge
import com.example.ui.components.formatKz
import com.example.ui.layout.LocalWindowSizeClass
import com.example.ui.theme.LocalPitaquiColors
import com.example.util.tr

@Composable
fun BusinessPortalScreen(
    restaurants: List<RestaurantEntity>,
    menuItems: List<MenuItemEntity>,
    reservations: List<ReservationEntity>,
    incomingReservations: List<CloudReservation>,
    restaurantOrders: List<FoodOrder>,
    restaurantPayouts: List<PayoutRequest> = emptyList(),
    promotions: List<PromotionEntity>,
    currentCloudUid: String,
    selectedDishPhotoUri: Uri?,
    onDishPhotoSelected: (Uri?) -> Unit,
    onBack: () -> Unit,
    onPreviewStorefront: (Long) -> Unit,
    onStartOnboarding: () -> Unit,
    onSaveStorefront: (RestaurantEntity) -> Unit,
    onSubmitPartnerContract: (RestaurantEntity, String) -> Unit = { _, _ -> },
    onRequestPayout: (RestaurantEntity, Int, PayoutMethod, String, String, Int) -> Unit = { _, _, _, _, _, _ -> },
    onAdvanceOrderStatus: (FoodOrder, OrderStatus) -> Unit,
    onConfirmOrderPayment: (FoodOrder, PaymentStatus) -> Unit,
    onDispatchCourier: (FoodOrder, String, String, Int, DeviceCoordinates?, Boolean) -> Unit,
    onUpdateCloudReservationStatus: (String, String, ReservationStatus, String?) -> Unit,
    onAddMenuItem: (MenuItemEntity) -> Unit,
    onUpdateMenuItem: (MenuItemEntity) -> Unit,
    onDeleteMenuItem: (MenuItemEntity) -> Unit,
    onUpdateReservationStatus: (ReservationEntity, ReservationStatus, String?) -> Unit,
    onAddPromotion: (PromotionEntity) -> Unit,
    onRegisterRestaurant: (RestaurantEntity) -> Unit
) {
    val extra = LocalPitaquiColors.current
    val windowSize = LocalWindowSizeClass.current
    val managed = remember(restaurants, currentCloudUid) {
        val owned = if (currentCloudUid.isNotBlank()) restaurants.filter { it.ownerUid == currentCloudUid } else emptyList()
        val live = restaurants.filter { it.isApproved }
        (owned + live).distinctBy { it.id }
    }
    var activeRestaurantId by remember(managed) { mutableStateOf(managed.firstOrNull()?.id ?: 0L) }
    val activeRestaurant = managed.find { it.id == activeRestaurantId } ?: managed.firstOrNull()

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        tr("Dashboard", "Painel", "Tableau de bord"),
        tr("Orders", "Pedidos", "Commandes"),
        tr("Storefront", "Vitrine", "Vitrine"),
        tr("Menus", "Menus", "Menus"),
        tr("Daily Dish", "Prato do Dia", "Plat du jour"),
        tr("Bookings", "Reservas", "Réservations"),
        tr("Promos", "Promoções", "Promotions"),
        tr("Payouts & Contract", "Pagamentos & Contrato", "Versements & Contrat"),
        tr("Register", "Registar", "Inscrire")
    )

    val restMenu = remember(menuItems, activeRestaurantId) { menuItems.filter { it.restaurantId == activeRestaurantId } }
    val restDaily = remember(restMenu) { restMenu.filter { it.isDailyDish } }
    val restRes = remember(reservations, activeRestaurantId) { reservations.filter { it.restaurantId == activeRestaurantId } }
    val restCloudRes = remember(incomingReservations, activeRestaurantId) {
        incomingReservations.filter { activeRestaurantId == 0L || it.restaurantId == activeRestaurantId }
    }
    val restOrders = remember(restaurantOrders, activeRestaurantId) {
        restaurantOrders.filter { activeRestaurantId == 0L || it.restaurantId == activeRestaurantId }
    }
    val restPayouts = remember(restaurantPayouts, activeRestaurantId) {
        restaurantPayouts.filter { activeRestaurantId == 0L || it.restaurantId == activeRestaurantId }
    }
    val restPromos = remember(promotions, activeRestaurantId) { promotions.filter { it.restaurantId == activeRestaurantId } }

    var showAddDishDialog by remember { mutableStateOf(false) }
    var addAsDaily by remember { mutableStateOf(false) }
    var showAddPromoDialog by remember { mutableStateOf(false) }
    var showPayoutDialog by remember { mutableStateOf(false) }
    var proposeDialogRes by remember { mutableStateOf<ReservationEntity?>(null) }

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
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("business_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Back", "Voltar", "Retour"))
                }
                Column {
                    Text(tr("Storefront Dashboard", "Painel da Vitrine", "Tableau de bord"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(tr("Full restaurant management hub", "Centro de gestão do restaurante", "Gestion complète du restaurant"), style = MaterialTheme.typography.labelSmall, color = extra.mutedText)
                }
            }
            TextButton(
                onClick = onStartOnboarding,
                modifier = Modifier.testTag("business_new_venue_btn")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(tr("New Venue", "Novo Espaço", "Nouveau lieu"), fontWeight = FontWeight.Bold)
            }
        }

        // Storefront Command Header Card
        if (activeRestaurant != null && selectedTab != 8) {
            val activeAccent = parseHexColor(activeRestaurant.brandColorHex, MaterialTheme.colorScheme.primary)
            val activeTheme = StorefrontTheme.fromRaw(activeRestaurant.storefrontTheme)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, activeAccent.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                color = if (activeRestaurant.isApproved) extra.successSoft else Color(0xFFFEF3C7),
                                shape = RoundedCornerShape(99.dp)
                            ) {
                                Text(
                                    text = if (activeRestaurant.isApproved) tr("LIVE", "ACTIVO", "EN LIGNE") else tr("PENDING REVIEW", "EM REVISÃO", "EN ATTENTE"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (activeRestaurant.isApproved) extra.success else Color(0xFFB45309),
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = activeTheme.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = activeAccent,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(activeRestaurant.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onPreviewStorefront(activeRestaurant.id) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp).testTag("business_preview_storefront_btn")
                    ) {
                        Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Preview", "Ver", "Aperçu"))
                    }
                }
            }
        }

        // Restaurant selector chips
        if (managed.size > 1 && selectedTab != 8) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(managed) { r ->
                    FilterChip(
                        selected = activeRestaurantId == r.id,
                        onClick = { activeRestaurantId = r.id },
                        label = { Text(if (r.isApproved) r.name else "${r.name} (${tr("Draft", "Rascunho", "Brouillon")})", maxLines = 1) }
                    )
                }
            }
        }

        ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
            tabs.forEachIndexed { idx, title ->
                Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(title) })
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            when (selectedTab) {
                0 -> if (activeRestaurant == null) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, extra.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Filled.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
                                Text(tr("Launch your first storefront", "Lance a sua primeira vitrine", "Lancez votre première vitrine"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    tr(
                                        "Use our guided 4-step onboarding to brand your storefront, configure payments & delivery, and start managing orders and bookings in real time.",
                                        "Use o assistente de 4 passos para personalizar a sua vitrine, configurar pagamentos e entregas e gerir pedidos em tempo real.",
                                        "Utilisez l'assistant en 4 étapes pour personnaliser votre vitrine, configurer paiements et livraisons et gérer vos commandes en direct."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extra.mutedText
                                )
                                Button(
                                    onClick = onStartOnboarding,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("business_launch_onboarding_btn")
                                ) {
                                    Icon(Icons.Filled.RocketLaunch, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(tr("Start Restaurant Onboarding", "Iniciar Configuração", "Démarrer l'inscription"), color = Color.White)
                                }
                            }
                        }
                    }
                } else {
                    item {
                        val confirmed = restRes.count { it.status == ReservationStatus.CONFIRMED.name || it.status == ReservationStatus.COMPLETED.name } +
                            restCloudRes.count { it.status == ReservationStatus.CONFIRMED.name || it.status == ReservationStatus.COMPLETED.name }
                        val paidRevenue = restOrders.filter { it.paymentStatus == PaymentStatus.PAID }.sumOf { it.totalKz }
                        val awaitingPayments = restOrders.count { it.paymentStatus == PaymentStatus.AWAITING_CONFIRMATION }
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (awaitingPayments > 0) {
                                Surface(
                                    color = Color(0xFFFEF3C7),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, Color(0xFFF59E0B)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                            Icon(Icons.Filled.Payments, contentDescription = null, tint = Color(0xFFB45309))
                                            Text(
                                                tr(
                                                    "$awaitingPayments payment(s) awaiting confirmation",
                                                    "$awaitingPayments pagamento(s) a aguardar confirmação",
                                                    "$awaitingPayments paiement(s) à confirmer"
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFF78350F),
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        TextButton(onClick = { selectedTab = 1 }) {
                                            Text(tr("Verify", "Verificar", "Vérifier"), color = Color(0xFFB45309), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                            if (windowSize.isWide) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    KpiCard(tr("Live Orders", "Pedidos", "Commandes"), "${restOrders.size}", extra.orangeSoft, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                                    KpiCard(tr("Paid Revenue", "Receita Paga", "Revenus payés"), formatKz(paidRevenue), extra.successSoft, extra.success, Modifier.weight(1f))
                                    KpiCard(tr("Bookings", "Reservas", "Réservations"), "${restRes.size + restCloudRes.size}", extra.infoSoft, extra.info, Modifier.weight(1f))
                                    KpiCard(tr("Confirmed", "Confirmadas", "Confirmées"), "$confirmed", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                                }
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    KpiCard(tr("Live Orders", "Pedidos", "Commandes"), "${restOrders.size}", extra.orangeSoft, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                                    KpiCard(tr("Paid Revenue", "Receita Paga", "Revenus payés"), formatKz(paidRevenue), extra.successSoft, extra.success, Modifier.weight(1f))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    KpiCard(tr("Bookings", "Reservas", "Réservations"), "${restRes.size + restCloudRes.size}", extra.infoSoft, extra.info, Modifier.weight(1f))
                                    KpiCard(tr("Confirmed", "Confirmadas", "Confirmées"), "$confirmed", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                                }
                            }
                            // Storefront Readiness Checklist
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, extra.cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(tr("Storefront Launch Checklist", "Lista de Lançamento da Vitrine", "Liste de lancement"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    ReadinessRow(tr("Brand theme & accent configured", "Tema e cor configurados", "Thème et couleur configurés"), activeRestaurant.tagline.isNotBlank(), tr("Edit", "Editar", "Modifier")) { selectedTab = 2 }
                                    ReadinessRow(tr("Add your first menu dish (${restMenu.size} live)", "Adicione o primeiro prato (${restMenu.size})", "Ajoutez un plat (${restMenu.size})"), restMenu.isNotEmpty(), tr("Menus", "Menus", "Menus")) { selectedTab = 3 }
                                    ReadinessRow(tr("Payment methods active", "Métodos de pagamento activos", "Paiements actifs"), activeRestaurant.paymentMethodsCsv.isNotBlank(), tr("Config", "Configurar", "Configurer")) { selectedTab = 2 }
                                    ReadinessRow(
                                        if (activeRestaurant.isApproved) tr("Verified & live for diners", "Verificado e público", "Vérifié et en ligne")
                                        else tr("Pending admin verification", "A aguardar verificação", "En attente de validation"),
                                        activeRestaurant.isApproved,
                                        tr("Preview", "Ver", "Aperçu")
                                    ) { onPreviewStorefront(activeRestaurant.id) }
                                }
                            }
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, extra.cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(tr("Bookings by Status", "Reservas por Estado", "Réservations par statut"), style = MaterialTheme.typography.titleSmall)
                                    val statusCounts = listOf(
                                        restRes.count { it.status == ReservationStatus.PENDING.name },
                                        restRes.count { it.status == ReservationStatus.CONFIRMED.name },
                                        restRes.count { it.status == ReservationStatus.PROPOSED_CHANGE.name },
                                        restRes.count { it.status == ReservationStatus.CHECKED_IN.name },
                                        restRes.count { it.status == ReservationStatus.COMPLETED.name },
                                        restRes.count { it.status == ReservationStatus.CANCELLED.name }
                                    )
                                    val maxCount = statusCounts.maxOrNull()?.coerceAtLeast(1) ?: 1
                                    if (restRes.isEmpty()) {
                                        Text(
                                            tr(
                                                "No bookings yet to build the chart.",
                                                "Ainda sem reservas registadas para gerar o gráfico.",
                                                "Aucune réservation pour générer le graphique."
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = extra.mutedText
                                        )
                                    } else {
                                        val barColor = MaterialTheme.colorScheme.primary
                                        val trackColor = extra.orangeSoft
                                        Canvas(modifier = Modifier.fillMaxWidth().height(110.dp)) {
                                            val vals = statusCounts.map { it.toFloat() / maxCount.toFloat() }
                                            val gap = 14f
                                            val barW = (size.width - gap * (vals.size - 1)) / vals.size
                                            vals.forEachIndexed { i, v ->
                                                val left = i * (barW + gap)
                                                drawRoundRect(trackColor, Offset(left, 0f), Size(barW, size.height), CornerRadius(12f, 12f))
                                                val h = size.height * v
                                                if (h > 0f) {
                                                    drawRoundRect(barColor, Offset(left, size.height - h), Size(barW, h), CornerRadius(12f, 12f))
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        tr(
                                            "Current plan: ${activeRestaurant.subscriptionPlan} • Capacity: ${activeRestaurant.capacity} seats",
                                            "Plano actual: ${activeRestaurant.subscriptionPlan} • Capacidade: ${activeRestaurant.capacity} lugares",
                                            "Forfait : ${activeRestaurant.subscriptionPlan} • Capacité : ${activeRestaurant.capacity} places"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = extra.mutedText
                                    )
                                }
                            }
                            Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, extra.cardBorder), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(tr("Most Viewed Dishes", "Pratos Mais Visualizados", "Plats les plus vus"), style = MaterialTheme.typography.titleSmall)
                                    restMenu.sortedByDescending { it.viewsCount }.take(3).forEach { dish ->
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(dish.name, style = MaterialTheme.typography.bodySmall)
                                            Text("${dish.viewsCount} ${tr("views", "vistas", "vues")}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (restOrders.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = { Icon(Icons.Filled.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                title = tr("No live food orders yet", "Sem pedidos ainda", "Aucune commande en direct"),
                                subtitle = tr(
                                    "Customer orders from your storefront appear here in real time for payment verification and live delivery dispatch.",
                                    "Os pedidos dos clientes aparecem aqui em tempo real para verificação de pagamento e envio.",
                                    "Les commandes des clients apparaissent ici en temps réel pour validation et livraison."
                                )
                            )
                        }
                    } else {
                        items(restOrders, key = { "ord_${it.id}" }) { order ->
                            IncomingOrderCard(
                                order = order,
                                onAdvanceStatus = onAdvanceOrderStatus,
                                onConfirmPayment = onConfirmOrderPayment,
                                onDispatchCourier = onDispatchCourier
                            )
                        }
                    }
                }
                2 -> {
                    if (activeRestaurant != null) {
                        item {
                            StorefrontDesignerCard(
                                restaurant = activeRestaurant,
                                onSaveStorefront = onSaveStorefront
                            )
                        }
                    } else {
                        item {
                            EmptyStateView(
                                icon = { Icon(Icons.Filled.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                title = tr("No venue selected", "Nenhum espaço seleccionado", "Aucun lieu sélectionné"),
                                subtitle = tr(
                                    "Register your restaurant to customize your premium storefront.",
                                    "Registe o seu restaurante para personalizar a sua vitrine premium.",
                                    "Inscrivez votre restaurant pour personnaliser votre vitrine."
                                )
                            )
                        }
                    }
                }
                3 -> {
                    item {
                        Button(
                            onClick = { addAsDaily = false; showAddDishDialog = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("business_add_dish_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(tr("Add menu dish", "Adicionar prato ao menu", "Ajouter un plat au menu"), color = Color.White)
                        }
                    }
                    items(restMenu, key = { it.id }) { item ->
                        Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, extra.cardBorder)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, style = MaterialTheme.typography.titleSmall)
                                    Text("${item.category} • ${formatKz(item.priceKz)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Switch(
                                    checked = item.isAvailable,
                                    onCheckedChange = { onUpdateMenuItem(item.copy(isAvailable = it)) }
                                )
                                IconButton(onClick = { onDeleteMenuItem(item) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = tr("Remove", "Remover", "Supprimer"), tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
                4 -> {
                    item {
                        Button(
                            onClick = { addAsDaily = true; showAddDishDialog = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(tr("Publish Daily Dish", "Publicar Prato do Dia", "Publier le plat du jour"), color = Color.White)
                        }
                    }
                    items(restDaily, key = { it.id }) { dish ->
                        Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, extra.cardBorder)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(dish.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    AvailabilityBadge(dish.computedAvailability())
                                }
                                Text("${formatKz(dish.priceKz)} • ${dish.dailyTimeWindow}", style = MaterialTheme.typography.bodySmall, color = extra.mutedText)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(tr("Stock: ${dish.dailyStock} units", "Stock: ${dish.dailyStock} un.", "Stock : ${dish.dailyStock} u."), style = MaterialTheme.typography.labelLarge)
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        IconButton(onClick = {
                                            val newStock = (dish.dailyStock - 1).coerceAtLeast(0)
                                            onUpdateMenuItem(dish.copy(dailyStock = newStock, isAvailable = if (dish.autoSoldOut && newStock == 0) false else dish.isAvailable))
                                        }) {
                                            Icon(Icons.Filled.Remove, contentDescription = tr("Decrease stock", "Diminuir stock", "Réduire le stock"))
                                        }
                                        IconButton(onClick = {
                                            onUpdateMenuItem(dish.copy(dailyStock = dish.dailyStock + 1, isAvailable = true))
                                        }) {
                                            Icon(Icons.Filled.Add, contentDescription = tr("Increase stock", "Aumentar stock", "Augmenter le stock"), tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(tr("Auto sold-out when stock = 0", "Esgotado automático quando stock = 0", "Épuisé automatiquement à 0"), style = MaterialTheme.typography.labelSmall, color = extra.mutedText)
                                    Switch(
                                        checked = dish.autoSoldOut,
                                        onCheckedChange = { onUpdateMenuItem(dish.copy(autoSoldOut = it)) }
                                    )
                                }
                            }
                        }
                    }
                }
                5 -> {
                    item {
                        var calMode by remember { mutableStateOf("Diário") }
                        val calLabels = mapOf(
                            "Diário" to tr("Daily", "Diário", "Jour"),
                            "Semanal" to tr("Weekly", "Semanal", "Semaine"),
                            "Mensal" to tr("Monthly", "Mensal", "Mois")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Diário", "Semanal", "Mensal").forEach { m ->
                                FilterChip(selected = calMode == m, onClick = { calMode = m }, label = { Text(calLabels[m] ?: m) })
                            }
                        }
                    }
                    if (restCloudRes.isNotEmpty()) {
                        item {
                            Text(tr("Real-Time Incoming Bookings", "Reservas em Tempo Real", "Réservations en temps réel"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        items(restCloudRes, key = { "cloud_res_${it.id}" }) { cloudRes ->
                            IncomingCloudReservationCard(
                                res = cloudRes,
                                onUpdateStatus = onUpdateCloudReservationStatus
                            )
                        }
                    }
                    items(restRes, key = { it.id }) { res ->
                        val st = ReservationStatus.entries.firstOrNull { it.name == res.status } ?: ReservationStatus.PENDING
                        Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, extra.cardBorder)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${res.code} • ${res.guestName}", style = MaterialTheme.typography.titleSmall)
                                    ReservationStatusBadge(st)
                                }
                                Text("${res.dateLabel} • ${res.timeSlot} • ${res.partySize} ${tr("guests", "pess.", "pers.")} • ${res.guestPhone}", style = MaterialTheme.typography.bodySmall, color = extra.mutedText)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = { onUpdateReservationStatus(res, ReservationStatus.CONFIRMED, null) },
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) { Text(tr("Accept", "Aceitar", "Accepter"), color = Color.White, maxLines = 1) }
                                    OutlinedButton(
                                        onClick = { proposeDialogRes = res },
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) { Text(tr("Change", "Alterar", "Modifier"), maxLines = 1) }
                                    OutlinedButton(
                                        onClick = { onUpdateReservationStatus(res, ReservationStatus.CANCELLED, null) },
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) { Text(tr("Reject", "Rejeitar", "Refuser"), maxLines = 1) }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    FilterChip(selected = st == ReservationStatus.CHECKED_IN, onClick = { onUpdateReservationStatus(res, ReservationStatus.CHECKED_IN, null) }, label = { Text("Check-in") })
                                    FilterChip(selected = st == ReservationStatus.COMPLETED, onClick = { onUpdateReservationStatus(res, ReservationStatus.COMPLETED, null) }, label = { Text(tr("Complete", "Concluir", "Terminer")) })
                                    FilterChip(selected = st == ReservationStatus.NO_SHOW, onClick = { onUpdateReservationStatus(res, ReservationStatus.NO_SHOW, null) }, label = { Text(tr("No-show", "Falta", "Absent")) })
                                }
                            }
                        }
                    }
                }
                6 -> {
                    item {
                        Button(
                            onClick = { showAddPromoDialog = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(tr("Create Promotion / Happy Hour", "Criar Promoção / Happy Hour", "Créer une promotion"), color = Color.White)
                        }
                    }
                    items(restPromos, key = { it.id }) { promo ->
                        Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, extra.cardBorder)) {
                            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(promo.title, style = MaterialTheme.typography.titleSmall)
                                    Text("${promo.promoType} • ${promo.validUntil}", style = MaterialTheme.typography.bodySmall, color = extra.mutedText)
                                }
                                Surface(color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(8.dp)) {
                                    Text(promo.discountLabel, color = Color.White, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                }
                            }
                        }
                    }
                }
                7 -> {
                    if (activeRestaurant == null) {
                        item {
                            EmptyStateView(
                                icon = { Icon(Icons.Filled.Payments, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                title = tr("No venue selected", "Nenhum espaço seleccionado", "Aucun lieu sélectionné"),
                                subtitle = tr("Select or create a restaurant to request payouts and manage contract documents.", "Seleccione ou crie um restaurante para solicitar pagamentos e gerir o contrato.", "Sélectionnez ou créez un restaurant pour gérer vos versements et documents.")
                            )
                        }
                    } else {
                        val grossPaidKz = restOrders.filter { it.paymentStatus == PaymentStatus.PAID && it.orderStatus != OrderStatus.CANCELLED }.sumOf { it.totalKz }
                        val reservedKz = restPayouts.filter { it.status != PayoutStatus.REJECTED }.sumOf { it.amountKz }
                        val availableKz = RankingEngine.computeAvailablePayoutKz(restOrders, restPayouts)
                        val docStatus = DocumentsReviewStatus.fromRaw(activeRestaurant.documentsStatus)

                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    KpiCard(tr("Available Payout", "Saldo Disponível", "Solde disponible"), formatKz(availableKz), extra.successSoft, extra.success, Modifier.weight(1f))
                                    KpiCard(tr("Paid Gross", "Bruto Pago", "Total payé"), formatKz(grossPaidKz), extra.infoSoft, extra.info, Modifier.weight(1f))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    KpiCard(tr("Reserved/Paid Out", "Reservado/Pago", "Réservé/Payé"), formatKz(reservedKz), extra.orangeSoft, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                                    KpiCard(tr("Requests", "Pedidos", "Demandes"), "${restPayouts.size}", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                                }
                                Button(
                                    onClick = { showPayoutDialog = true },
                                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("request_payout_btn"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Filled.Payments, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(tr("Request Payout from Admin", "Solicitar Pagamento ao Admin", "Demander un versement"), color = Color.White)
                                }
                            }
                        }

                        if (restPayouts.isNotEmpty()) {
                            item {
                                Text(tr("Payout History", "Histórico de Pagamentos", "Historique des versements"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            items(restPayouts, key = { "payout_${it.id}" }) { p ->
                                Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, extra.cardBorder)) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text(formatKz(p.amountKz), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                                            PayoutStatusBadge(p.status)
                                        }
                                        Text("${p.method.name.replace("_", " ")} • ${p.accountHint}", style = MaterialTheme.typography.bodySmall, color = extra.mutedText)
                                        if (p.payoutReference.isNotBlank()) {
                                            Text("${tr("Ref", "Ref", "Réf")}: ${p.payoutReference}", style = MaterialTheme.typography.labelSmall, color = extra.success)
                                        }
                                        if (p.adminNote.isNotBlank()) {
                                            Text("${tr("Admin note", "Nota do Admin", "Note Admin")}: ${p.adminNote}", style = MaterialTheme.typography.labelSmall, color = extra.warning)
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            var localAccepted by remember(activeRestaurant.id, activeRestaurant.contractAccepted) {
                                mutableStateOf(activeRestaurant.contractAccepted)
                            }
                            var localDocs by remember(activeRestaurant.id, activeRestaurant.submittedDocsJson) {
                                mutableStateOf(decodePartnerDocs(activeRestaurant.submittedDocsJson))
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, extra.cardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(tr("Contract & Compliance Status", "Estado do Contrato & Documentos", "Statut du contrat"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            DocumentsStatusBadge(docStatus)
                                        }
                                        if (activeRestaurant.contractVersion.isNotBlank()) {
                                            Text("v${activeRestaurant.contractVersion}", style = MaterialTheme.typography.labelSmall, color = extra.mutedText)
                                        }
                                        if (activeRestaurant.adminReviewNote.isNotBlank()) {
                                            Text(
                                                "${tr("Admin feedback", "Parecer Admin", "Retour Admin")}: ${activeRestaurant.adminReviewNote}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (docStatus == DocumentsReviewStatus.CHANGES_REQUESTED) extra.danger else extra.mutedText
                                            )
                                        }
                                    }
                                }
                                if (docStatus != DocumentsReviewStatus.VERIFIED) {
                                    PartnerContractSection(
                                        contractAccepted = localAccepted,
                                        onToggleAccepted = { localAccepted = it },
                                        submittedDocs = localDocs,
                                        onAttachDocument = { doc ->
                                            localDocs = localDocs.filterNot { it.type == doc.type } + doc
                                        },
                                        onRemoveDocument = { docType ->
                                            localDocs = localDocs.filterNot { it.type == docType }
                                        }
                                    )
                                    val canResubmit = localAccepted && hasAllRequiredDocuments(localDocs)
                                    Button(
                                        onClick = {
                                            onSubmitPartnerContract(activeRestaurant, encodePartnerDocs(localDocs))
                                        },
                                        enabled = canResubmit,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("resubmit_contract_docs_btn")
                                    ) {
                                        Text(tr("Submit Contract & Documents for Review", "Enviar Contrato & Documentos para Revisão", "Soumettre le contrat et les documents"), color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
                8 -> {
                    item {
                        RegisterRestaurantForm(onSubmit = { rest ->
                            onRegisterRestaurant(rest)
                            selectedTab = 0
                        })
                    }
                }
            }
        }
        }
    }

    if (showAddDishDialog && activeRestaurant != null) {
        var name by remember { mutableStateOf("") }
        var priceText by remember { mutableStateOf("4500") }
        var desc by remember { mutableStateOf("") }
        var cat by remember { mutableStateOf(MenuCategories.all[1]) }
        var stockText by remember { mutableStateOf("10") }

        val photoPickerLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                onDishPhotoSelected(uri)
            }
        }

        AlertDialog(
            onDismissRequest = {
                onDishPhotoSelected(null)
                showAddDishDialog = false
            },
            title = {
                Text(
                    if (addAsDaily) tr("Publish Daily Dish", "Publicar Prato do Dia", "Publier le plat du jour")
                    else tr("New Dish", "Novo Prato", "Nouveau plat")
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(tr("Dish name", "Nome do prato", "Nom du plat")) }, singleLine = true)
                    val currencySym = com.example.util.LocalAppCurrency.current.symbol
                    OutlinedTextField(value = priceText, onValueChange = { priceText = it }, label = { Text(tr("Price ($currencySym)", "Preço ($currencySym)", "Prix ($currencySym)")) }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text(tr("Description", "Descrição", "Description")) })
                    if (addAsDaily) {
                        OutlinedTextField(value = stockText, onValueChange = { stockText = it }, label = { Text(tr("Available quantity", "Quantidade disponível", "Quantité disponible")) }, singleLine = true)
                    }
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("business_pick_dish_photo_btn")
                    ) {
                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (selectedDishPhotoUri != null) tr("Change selected photo", "Alterar foto seleccionada", "Changer la photo")
                            else tr("Select dish photo", "Seleccionar foto do prato", "Choisir une photo")
                        )
                    }
                    if (selectedDishPhotoUri != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr(
                                    "Photo ready: ${selectedDishPhotoUri.lastPathSegment ?: "image"}",
                                    "Foto pronta: ${selectedDishPhotoUri.lastPathSegment ?: "imagem"}",
                                    "Photo prête : ${selectedDishPhotoUri.lastPathSegment ?: "image"}"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = extra.success,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { onDishPhotoSelected(null) }) {
                                Text(tr("Remove", "Remover", "Supprimer"))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                val defaultDesc = tr(
                    "Dish prepared fresh today.",
                    "Prato preparado hoje com ingredientes frescos.",
                    "Plat préparé aujourd'hui avec des ingrédients frais."
                )
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onAddMenuItem(
                            MenuItemEntity(
                                restaurantId = activeRestaurant.id,
                                restaurantName = activeRestaurant.name,
                                category = cat,
                                name = name.trim(),
                                description = desc.ifBlank { defaultDesc },
                                priceKz = priceText.toIntOrNull() ?: 4000,
                                imageKey = selectedDishPhotoUri?.toString() ?: activeRestaurant.imageKey,
                                isDailyDish = addAsDaily,
                                dailyStock = if (addAsDaily) (stockText.toIntOrNull() ?: 10) else 0
                            )
                        )
                        onDishPhotoSelected(null)
                        showAddDishDialog = false
                    }
                }) { Text(tr("Publish", "Publicar", "Publier"), color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = {
                    onDishPhotoSelected(null)
                    showAddDishDialog = false
                }) { Text(tr("Cancel", "Cancelar", "Annuler")) }
            }
        )
    }

    if (showAddPromoDialog && activeRestaurant != null) {
        val defaultValid = tr("Today until 21:00", "Hoje até 21:00", "Aujourd'hui jusqu'à 21h00")
        var title by remember { mutableStateOf("") }
        var discount by remember { mutableStateOf("-20%") }
        var valid by remember { mutableStateOf(defaultValid) }

        AlertDialog(
            onDismissRequest = { showAddPromoDialog = false },
            title = { Text(tr("New Promotion", "Nova Promoção", "Nouvelle promotion")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(tr("Campaign title", "Título da campanha", "Titre de la campagne")) }, singleLine = true)
                    OutlinedTextField(value = discount, onValueChange = { discount = it }, label = { Text(tr("Discount (e.g. -15%, 2x1)", "Desconto (ex: -15%, 2x1)", "Remise (ex : -15 %, 2x1)")) }, singleLine = true)
                    OutlinedTextField(value = valid, onValueChange = { valid = it }, label = { Text(tr("Validity", "Validade", "Validité")) }, singleLine = true)
                }
            },
            confirmButton = {
                val defaultSubtitle = tr(
                    "Campaign created in PITAQUI Business",
                    "Campanha criada no PITAQUI Business",
                    "Campagne créée dans PITAQUI Business"
                )
                val promoTypeLabel = tr("Discount", "Desconto", "Remise")
                Button(onClick = {
                    if (title.isNotBlank()) {
                        onAddPromotion(
                            PromotionEntity(
                                restaurantId = activeRestaurant.id,
                                restaurantName = activeRestaurant.name,
                                title = title.trim(),
                                subtitle = defaultSubtitle,
                                promoType = promoTypeLabel,
                                discountLabel = discount,
                                validUntil = valid,
                                imageKey = activeRestaurant.imageKey
                            )
                        )
                        showAddPromoDialog = false
                    }
                }) { Text(tr("Publish", "Publicar", "Publier"), color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { showAddPromoDialog = false }) { Text(tr("Cancel", "Cancelar", "Annuler")) } }
        )
    }

    if (proposeDialogRes != null) {
        var newTime by remember { mutableStateOf("14:00") }
        AlertDialog(
            onDismissRequest = { proposeDialogRes = null },
            title = { Text(tr("Propose new time", "Propor novo horário", "Proposer un nouvel horaire")) },
            text = {
                OutlinedTextField(value = newTime, onValueChange = { newTime = it }, label = { Text(tr("New time (e.g. 14:00)", "Novo horário (ex: 14:00)", "Nouvel horaire (ex : 14:00)")) }, singleLine = true)
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateReservationStatus(proposeDialogRes!!, ReservationStatus.PROPOSED_CHANGE, newTime)
                    proposeDialogRes = null
                }) { Text(tr("Send proposal", "Enviar proposta", "Envoyer"), color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { proposeDialogRes = null }) { Text(tr("Cancel", "Cancelar", "Annuler")) } }
        )
    }

    if (showPayoutDialog && activeRestaurant != null) {
        val availableKz = RankingEngine.computeAvailablePayoutKz(restOrders, restPayouts)
        PayoutRequestDialog(
            availableKz = availableKz,
            defaultAccountHint = activeRestaurant.paymentAccountHint,
            onDismiss = { showPayoutDialog = false },
            onSubmit = { amount, method, account, notes ->
                onRequestPayout(activeRestaurant, amount, method, account, notes, availableKz)
                showPayoutDialog = false
            }
        )
    }
}

@Composable
private fun RegisterRestaurantForm(onSubmit: (RestaurantEntity) -> Unit) {
    var name by remember { mutableStateOf("") }
    var owner by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var nif by remember { mutableStateOf("") }
    var neighborhood by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(RestaurantCategories.all.first()) }
    var capacity by remember { mutableStateOf("40") }

    val canSubmit = name.isNotBlank() && phone.isNotBlank() && email.isNotBlank()

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(tr("Register New Restaurant", "Registar Novo Restaurante", "Inscrire un restaurant"), style = MaterialTheme.typography.titleLarge)
        Text(
            tr(
                "All new venues stay pending until verified by Admin before public listing.",
                "Todos os novos estabelecimentos ficam pendentes de aprovação pelo Super Admin antes da publicação.",
                "Tout nouvel établissement reste en attente de validation avant publication."
            ),
            style = MaterialTheme.typography.bodySmall,
            color = LocalPitaquiColors.current.mutedText
        )
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(tr("Venue name", "Nome do estabelecimento", "Nom du restaurant")) }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = owner, onValueChange = { owner = it }, label = { Text(tr("Owner / Manager", "Proprietário / Responsável", "Propriétaire / Gérant")) }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(tr("Phone", "Telefone", "Téléphone")) }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text(tr("Email", "Email", "E-mail")) }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = nif, onValueChange = { nif = it }, label = { Text(tr("Tax ID / SARS / NUIT (optional)", "NUIT / SARS / CIPC (opcional)", "N° fiscal / NUIT (optionnel)")) }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = neighborhood, onValueChange = { neighborhood = it }, label = { Text(tr("Neighborhood / City", "Bairro / Cidade", "Quartier / Ville")) }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text(tr("Full address", "Endereço completo", "Adresse complète")) }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = capacity, onValueChange = { capacity = it }, label = { Text(tr("Seating capacity", "Capacidade de lugares", "Capacité en places")) }, modifier = Modifier.fillMaxWidth())
        Button(
            onClick = {
                if (canSubmit) {
                    val cleanNeighborhood = neighborhood.trim()
                    onSubmit(
                        RestaurantEntity(
                            name = name.trim(),
                            ownerName = owner.trim().ifBlank { "Manager" },
                            phone = phone.trim(),
                            email = email.trim(),
                            nif = nif.trim(),
                            municipality = cleanNeighborhood.ifBlank { "" },
                            neighborhood = cleanNeighborhood,
                            address = address.trim().ifBlank { cleanNeighborhood },
                            latitude = 0.0,
                            longitude = 0.0,
                            distanceKm = 0.0,
                            category = category,
                            specialty = "",
                            description = "",
                            openingHours = "",
                            priceBand = "",
                            avgPriceKz = 0,
                            rating = 0.0,
                            reviewCount = 0,
                            isOpen = true,
                            isApproved = false,
                            imageKey = "hero_luanda",
                            capacity = capacity.toIntOrNull()?.coerceAtLeast(1) ?: 40
                        )
                    )
                }
            },
            enabled = canSubmit,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(tr("Submit for Approval", "Submeter para Aprovação", "Soumettre pour validation"), color = Color.White)
        }
    }
}

@Composable
private fun ReadinessRow(
    label: String,
    done: Boolean,
    actionLabel: String,
    onClick: () -> Unit
) {
    val extra = LocalPitaquiColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = if (done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (done) extra.success else extra.mutedText,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = if (done) MaterialTheme.colorScheme.onSurface else extra.mutedText
            )
        }
        TextButton(onClick = onClick) {
            Text(actionLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun KpiCard(title: String, value: String, bg: Color, fg: Color, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, color = bg, shape = RoundedCornerShape(16.dp)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = fg, fontWeight = FontWeight.ExtraBold)
            Text(title, style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = 0.85f))
        }
    }
}
