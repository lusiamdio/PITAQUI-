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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Remove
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
import com.example.data.model.MenuCategories
import com.example.data.model.MenuItemEntity
import com.example.data.model.PromotionEntity
import com.example.data.model.ReservationEntity
import com.example.data.model.ReservationStatus
import com.example.data.model.RestaurantCategories
import com.example.data.model.RestaurantEntity
import com.example.ui.components.AvailabilityBadge
import com.example.ui.components.ReservationStatusBadge
import com.example.ui.components.formatKz
import com.example.ui.theme.LocalPitaquiColors

@Composable
fun BusinessPortalScreen(
    restaurants: List<RestaurantEntity>,
    menuItems: List<MenuItemEntity>,
    reservations: List<ReservationEntity>,
    promotions: List<PromotionEntity>,
    selectedDishPhotoUri: Uri?,
    onDishPhotoSelected: (Uri?) -> Unit,
    onBack: () -> Unit,
    onAddMenuItem: (MenuItemEntity) -> Unit,
    onUpdateMenuItem: (MenuItemEntity) -> Unit,
    onDeleteMenuItem: (MenuItemEntity) -> Unit,
    onUpdateReservationStatus: (ReservationEntity, ReservationStatus, String?) -> Unit,
    onAddPromotion: (PromotionEntity) -> Unit,
    onRegisterRestaurant: (RestaurantEntity) -> Unit
) {
    val extra = LocalPitaquiColors.current
    val approved = remember(restaurants) { restaurants.filter { it.isApproved } }
    var activeRestaurantId by remember(approved) { mutableStateOf(approved.firstOrNull()?.id ?: 0L) }
    val activeRestaurant = approved.find { it.id == activeRestaurantId } ?: approved.firstOrNull()

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Dashboard", "Menus", "Prato do Dia", "Reservas", "Promoções", "Registar")

    val restMenu = remember(menuItems, activeRestaurantId) { menuItems.filter { it.restaurantId == activeRestaurantId } }
    val restDaily = remember(restMenu) { restMenu.filter { it.isDailyDish } }
    val restRes = remember(reservations, activeRestaurantId) { reservations.filter { it.restaurantId == activeRestaurantId } }
    val restPromos = remember(promotions, activeRestaurantId) { promotions.filter { it.restaurantId == activeRestaurantId } }

    var showAddDishDialog by remember { mutableStateOf(false) }
    var addAsDaily by remember { mutableStateOf(false) }
    var showAddPromoDialog by remember { mutableStateOf(false) }
    var proposeDialogRes by remember { mutableStateOf<ReservationEntity?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("business_back_btn")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
            }
            Column {
                Text("PITAQUI Business", style = MaterialTheme.typography.titleLarge)
                Text("Portal de Gestão para Restaurantes", style = MaterialTheme.typography.labelSmall, color = extra.mutedText)
            }
        }

        // Restaurant selector chips
        if (approved.isNotEmpty() && selectedTab != 5) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(approved) { r ->
                    FilterChip(
                        selected = activeRestaurantId == r.id,
                        onClick = { activeRestaurantId = r.id },
                        label = { Text(r.name, maxLines = 1) }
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
                0 -> if (activeRestaurant != null) {
                    item {
                        val confirmed = restRes.count { it.status == ReservationStatus.CONFIRMED.name || it.status == ReservationStatus.COMPLETED.name }
                        val conv = if (restRes.isEmpty()) 0 else (confirmed * 100 / restRes.size)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                KpiCard("Visualizações", "${activeRestaurant.viewsCount}", extra.orangeSoft, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                                KpiCard("Reservas", "${restRes.size}", extra.infoSoft, extra.info, Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                KpiCard("Confirmadas", "$confirmed", extra.successSoft, extra.success, Modifier.weight(1f))
                                KpiCard("Conversão", "$conv%", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                            }
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, extra.cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Reservas por Estado", style = MaterialTheme.typography.titleSmall)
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
                                            "Ainda sem reservas registadas para gerar o gráfico.",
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
                                    Text("Plano actual: ${activeRestaurant.subscriptionPlan} • Capacidade: ${activeRestaurant.capacity} lugares", style = MaterialTheme.typography.bodySmall, color = extra.mutedText)
                                }
                            }
                            Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, extra.cardBorder), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Pratos Mais Visualizados", style = MaterialTheme.typography.titleSmall)
                                    restMenu.sortedByDescending { it.viewsCount }.take(3).forEach { dish ->
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(dish.name, style = MaterialTheme.typography.bodySmall)
                                            Text("${dish.viewsCount} views", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    item {
                        Button(
                            onClick = { addAsDaily = false; showAddDishDialog = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("business_add_dish_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Adicionar prato ao menu", color = Color.White)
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
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Remover", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
                2 -> {
                    item {
                        Button(
                            onClick = { addAsDaily = true; showAddDishDialog = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Publicar Prato do Dia", color = Color.White)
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
                                    Text("Stock: ${dish.dailyStock} un.", style = MaterialTheme.typography.labelLarge)
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        IconButton(onClick = {
                                            val newStock = (dish.dailyStock - 1).coerceAtLeast(0)
                                            onUpdateMenuItem(dish.copy(dailyStock = newStock, isAvailable = if (dish.autoSoldOut && newStock == 0) false else dish.isAvailable))
                                        }) {
                                            Icon(Icons.Filled.Remove, contentDescription = "Diminuir stock")
                                        }
                                        IconButton(onClick = {
                                            onUpdateMenuItem(dish.copy(dailyStock = dish.dailyStock + 1, isAvailable = true))
                                        }) {
                                            Icon(Icons.Filled.Add, contentDescription = "Aumentar stock", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Esgotado automático quando stock = 0", style = MaterialTheme.typography.labelSmall, color = extra.mutedText)
                                    Switch(
                                        checked = dish.autoSoldOut,
                                        onCheckedChange = { onUpdateMenuItem(dish.copy(autoSoldOut = it)) }
                                    )
                                }
                            }
                        }
                    }
                }
                3 -> {
                    item {
                        var calMode by remember { mutableStateOf("Diário") }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Diário", "Semanal", "Mensal").forEach { m ->
                                FilterChip(selected = calMode == m, onClick = { calMode = m }, label = { Text(m) })
                            }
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
                                Text("${res.dateLabel} às ${res.timeSlot} • ${res.partySize} pess. • ${res.guestPhone}", style = MaterialTheme.typography.bodySmall, color = extra.mutedText)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = { onUpdateReservationStatus(res, ReservationStatus.CONFIRMED, null) },
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) { Text("Aceitar", color = Color.White, maxLines = 1) }
                                    OutlinedButton(
                                        onClick = { proposeDialogRes = res },
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) { Text("Alterar", maxLines = 1) }
                                    OutlinedButton(
                                        onClick = { onUpdateReservationStatus(res, ReservationStatus.CANCELLED, null) },
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) { Text("Rejeitar", maxLines = 1) }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    FilterChip(selected = st == ReservationStatus.CHECKED_IN, onClick = { onUpdateReservationStatus(res, ReservationStatus.CHECKED_IN, null) }, label = { Text("Check-in") })
                                    FilterChip(selected = st == ReservationStatus.COMPLETED, onClick = { onUpdateReservationStatus(res, ReservationStatus.COMPLETED, null) }, label = { Text("Concluir") })
                                    FilterChip(selected = st == ReservationStatus.NO_SHOW, onClick = { onUpdateReservationStatus(res, ReservationStatus.NO_SHOW, null) }, label = { Text("Falta") })
                                }
                            }
                        }
                    }
                }
                4 -> {
                    item {
                        Button(
                            onClick = { showAddPromoDialog = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Criar Promoção / Happy Hour", color = Color.White)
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
                5 -> {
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
            title = { Text(if (addAsDaily) "Publicar Prato do Dia" else "Novo Prato") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nome do prato") }, singleLine = true)
                    OutlinedTextField(value = priceText, onValueChange = { priceText = it }, label = { Text("Preço (Kz)") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Descrição") })
                    if (addAsDaily) {
                        OutlinedTextField(value = stockText, onValueChange = { stockText = it }, label = { Text("Quantidade disponível") }, singleLine = true)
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
                            if (selectedDishPhotoUri != null) "Alterar foto seleccionada"
                            else "Seleccionar foto do prato"
                        )
                    }
                    if (selectedDishPhotoUri != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Foto pronta: ${selectedDishPhotoUri.lastPathSegment ?: "imagem"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = extra.success,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { onDishPhotoSelected(null) }) {
                                Text("Remover")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onAddMenuItem(
                            MenuItemEntity(
                                restaurantId = activeRestaurant.id,
                                restaurantName = activeRestaurant.name,
                                category = cat,
                                name = name.trim(),
                                description = desc.ifBlank { "Prato preparado hoje com ingredientes frescos." },
                                priceKz = priceText.toIntOrNull() ?: 4000,
                                imageKey = selectedDishPhotoUri?.toString() ?: activeRestaurant.imageKey,
                                isDailyDish = addAsDaily,
                                dailyStock = if (addAsDaily) (stockText.toIntOrNull() ?: 10) else 0
                            )
                        )
                        onDishPhotoSelected(null)
                        showAddDishDialog = false
                    }
                }) { Text("Publicar", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = {
                    onDishPhotoSelected(null)
                    showAddDishDialog = false
                }) { Text("Cancelar") }
            }
        )
    }

    if (showAddPromoDialog && activeRestaurant != null) {
        var title by remember { mutableStateOf("") }
        var discount by remember { mutableStateOf("-20%") }
        var valid by remember { mutableStateOf("Hoje até 21:00") }

        AlertDialog(
            onDismissRequest = { showAddPromoDialog = false },
            title = { Text("Nova Promoção") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título da campanha") }, singleLine = true)
                    OutlinedTextField(value = discount, onValueChange = { discount = it }, label = { Text("Desconto (ex: -15%, 2x1)") }, singleLine = true)
                    OutlinedTextField(value = valid, onValueChange = { valid = it }, label = { Text("Validade") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        onAddPromotion(
                            PromotionEntity(
                                restaurantId = activeRestaurant.id,
                                restaurantName = activeRestaurant.name,
                                title = title.trim(),
                                subtitle = "Campanha criada no PITAQUI Business",
                                promoType = "Desconto",
                                discountLabel = discount,
                                validUntil = valid,
                                imageKey = activeRestaurant.imageKey
                            )
                        )
                        showAddPromoDialog = false
                    }
                }) { Text("Publicar", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { showAddPromoDialog = false }) { Text("Cancelar") } }
        )
    }

    if (proposeDialogRes != null) {
        var newTime by remember { mutableStateOf("14:00") }
        AlertDialog(
            onDismissRequest = { proposeDialogRes = null },
            title = { Text("Propor novo horário") },
            text = {
                OutlinedTextField(value = newTime, onValueChange = { newTime = it }, label = { Text("Novo horário (ex: 14:00)") }, singleLine = true)
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateReservationStatus(proposeDialogRes!!, ReservationStatus.PROPOSED_CHANGE, newTime)
                    proposeDialogRes = null
                }) { Text("Enviar proposta", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { proposeDialogRes = null }) { Text("Cancelar") } }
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
        Text("Registar Novo Restaurante", style = MaterialTheme.typography.titleLarge)
        Text("Todos os novos estabelecimentos ficam pendentes de aprovação pelo Super Admin antes da publicação.", style = MaterialTheme.typography.bodySmall, color = LocalPitaquiColors.current.mutedText)
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nome do estabelecimento") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = owner, onValueChange = { owner = it }, label = { Text("Proprietário / Responsável") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Telefone (ex: +244 ...)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = nif, onValueChange = { nif = it }, label = { Text("NIF (opcional)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = neighborhood, onValueChange = { neighborhood = it }, label = { Text("Bairro / Cidade") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Endereço completo") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = capacity, onValueChange = { capacity = it }, label = { Text("Capacidade de lugares") }, modifier = Modifier.fillMaxWidth())
        Button(
            onClick = {
                if (canSubmit) {
                    val cleanNeighborhood = neighborhood.trim()
                    onSubmit(
                        RestaurantEntity(
                            name = name.trim(),
                            ownerName = owner.trim().ifBlank { "Responsável" },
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
            Text("Submeter para Aprovação", color = Color.White)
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
