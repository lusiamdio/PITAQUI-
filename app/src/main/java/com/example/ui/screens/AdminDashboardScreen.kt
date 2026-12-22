package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AdminRole
import com.example.data.model.AuditLogEntity
import com.example.data.model.LuandaLocations
import com.example.data.model.ReservationEntity
import com.example.data.model.RestaurantEntity
import com.example.data.model.ReviewEntity
import com.example.data.model.SubscriptionConfigEntity
import com.example.data.repository.AppRole
import com.example.data.repository.CloudUserProfile
import com.example.ui.components.formatKz
import com.example.ui.theme.LocalPitaquiColors

@Composable
fun AdminDashboardScreen(
    activeRole: AdminRole,
    restaurants: List<RestaurantEntity>,
    reservations: List<ReservationEntity>,
    reviews: List<ReviewEntity>,
    subscriptionConfigs: List<SubscriptionConfigEntity>,
    auditLogs: List<AuditLogEntity>,
    cloudUsers: List<CloudUserProfile>,
    onChangeRole: (AdminRole) -> Unit,
    onUpdateUserRole: (String, AppRole) -> Unit,
    onApproveRestaurant: (RestaurantEntity) -> Unit,
    onToggleSuspendRestaurant: (RestaurantEntity) -> Unit,
    onToggleFlagReview: (ReviewEntity) -> Unit,
    onUpdateSubscription: (SubscriptionConfigEntity) -> Unit,
    onBack: () -> Unit
) {
    val extra = LocalPitaquiColors.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val rolesTabLabel = stringResource(R.string.admin_tab_roles)
    val tabs = listOf("Visão Geral", "Aprovações", rolesTabLabel, "Avaliações", "Subscrições", "Pagamentos", "Auditoria")
    var editingPlan by remember { mutableStateOf<SubscriptionConfigEntity?>(null) }

    val pendingCount = restaurants.count { !it.isApproved }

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
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
            }
            Column {
                Text("Super Admin Dashboard", style = MaterialTheme.typography.titleLarge)
                Text("Perfil activo: ${activeRole.label}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }

        // Role selector
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(AdminRole.entries) { role ->
                FilterChip(
                    selected = activeRole == role,
                    onClick = { onChangeRole(role) },
                    label = { Text(role.label) }
                )
            }
        }

        ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
            tabs.forEachIndexed { idx, label ->
                Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = {
                    Text(if (idx == 1 && pendingCount > 0) "$label ($pendingCount)" else label)
                })
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KpiCard("Restaurantes", "${restaurants.size}", extra.orangeSoft, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                            KpiCard("Pendentes", "$pendingCount", extra.warningSoft, extra.warning, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KpiCard("Reservas", "${reservations.size}", extra.infoSoft, extra.info, Modifier.weight(1f))
                            KpiCard("Avaliações", "${reviews.size}", extra.successSoft, extra.success, Modifier.weight(1f))
                        }
                        Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, extra.cardBorder), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Províncias & Expansão Nacional", style = MaterialTheme.typography.titleSmall)
                                LuandaLocations.provinces.forEach { p ->
                                    Text("• $p", style = MaterialTheme.typography.bodySmall, color = extra.mutedText)
                                }
                            }
                        }
                    }
                }
                1 -> items(restaurants, key = { it.id }) { rest ->
                    Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, extra.cardBorder)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rest.name, style = MaterialTheme.typography.titleSmall)
                                    Text("${rest.ownerName} • ${rest.neighborhood} • NIF: ${rest.nif.ifBlank { "N/A" }}", style = MaterialTheme.typography.bodySmall, color = extra.mutedText)
                                }
                                Surface(
                                    color = when {
                                        !rest.isApproved -> extra.warningSoft
                                        rest.isSuspended -> extra.dangerSoft
                                        else -> extra.successSoft
                                    },
                                    shape = RoundedCornerShape(99.dp)
                                ) {
                                    Text(
                                        when {
                                            !rest.isApproved -> "Pendente"
                                            rest.isSuspended -> "Suspenso"
                                            else -> "Activo"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when {
                                            !rest.isApproved -> extra.warning
                                            rest.isSuspended -> extra.danger
                                            else -> extra.success
                                        },
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                if (!rest.isApproved) {
                                    Button(onClick = { onApproveRestaurant(rest) }, modifier = Modifier.weight(1f).height(48.dp)) {
                                        Text("Aprovar & Publicar", color = Color.White)
                                    }
                                } else {
                                    OutlinedButton(onClick = { onToggleSuspendRestaurant(rest) }, modifier = Modifier.weight(1f).height(48.dp)) {
                                        Text(if (rest.isSuspended) "Reactivar" else "Suspender")
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    item {
                        Text(
                            text = stringResource(R.string.admin_roles_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = extra.mutedText
                        )
                    }
                    if (cloudUsers.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = stringResource(R.string.admin_no_users),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extra.mutedText,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    } else {
                        items(cloudUsers, key = { it.userId.ifBlank { it.id } }) { u ->
                            val uid = u.userId.ifBlank { u.id }
                            val currentUserRole = AppRole.fromRaw(u.role)
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, extra.cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(u.fullName.ifBlank { "Utilizador" }, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${u.email.ifBlank { uid }} • ${u.currency}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = extra.mutedText
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(AppRole.entries) { roleOption ->
                                            FilterChip(
                                                selected = currentUserRole == roleOption,
                                                onClick = {
                                                    if (currentUserRole != roleOption && uid.isNotBlank()) {
                                                        onUpdateUserRole(uid, roleOption)
                                                    }
                                                },
                                                label = { Text(roleOption.name) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                3 -> items(reviews, key = { it.id }) { rev ->
                    Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, extra.cardBorder)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${rev.authorName} • ★ ${rev.overallRating}", style = MaterialTheme.typography.titleSmall)
                                Text(if (rev.flagged) "Oculta" else "Visível", style = MaterialTheme.typography.labelSmall, color = if (rev.flagged) extra.danger else extra.success)
                            }
                            Text(rev.comment, style = MaterialTheme.typography.bodySmall)
                            OutlinedButton(onClick = { onToggleFlagReview(rev) }, modifier = Modifier.height(48.dp)) {
                                Text(if (rev.flagged) "Restaurar avaliação" else "Moderar / Ocultar")
                            }
                        }
                    }
                }
                4 -> items(subscriptionConfigs, key = { it.planKey }) { plan ->
                    Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, extra.cardBorder)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Plano ${plan.displayName}", style = MaterialTheme.typography.titleMedium)
                                Text("${formatKz(plan.monthlyPriceKz)}/mês", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
                            }
                            Text(plan.summary, style = MaterialTheme.typography.bodySmall, color = extra.mutedText)
                            Text("Período de teste gratuito: ${plan.freeTrialDays} dias", style = MaterialTheme.typography.labelSmall, color = extra.success)
                            OutlinedButton(onClick = { editingPlan = plan }, modifier = Modifier.height(48.dp)) {
                                Text("Configurar preço / teste")
                            }
                        }
                    }
                }
                5 -> item {
                    Surface(color = extra.warningSoft, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Prontidão de Pagamentos (Angola)", style = MaterialTheme.typography.titleMedium, color = extra.warning)
                            Text(
                                "Nenhum pagamento real é simulado nesta versão. A arquitectura está preparada para integração server-side segura com:",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text("• Multicaixa Express (webhook validado no servidor)\n• Referências de pagamento bancário (AOA)\n• Transferências bancárias corporativas (B2B)\n• Reserva de mesa sem pré-pagamento obrigatório", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                6 -> items(auditLogs, key = { it.id }) { log ->
                    Surface(shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, extra.cardBorder), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(log.actorRole, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Text(log.timeLabel, style = MaterialTheme.typography.labelSmall, color = extra.mutedText)
                            }
                            Text(log.action, style = MaterialTheme.typography.bodyMedium)
                            Text(log.target, style = MaterialTheme.typography.bodySmall, color = extra.mutedText)
                        }
                    }
                }
            }
        }
    }

    if (editingPlan != null) {
        val plan = editingPlan!!
        var priceText by remember(plan) { mutableStateOf(plan.monthlyPriceKz.toString()) }
        var trialText by remember(plan) { mutableStateOf(plan.freeTrialDays.toString()) }

        AlertDialog(
            onDismissRequest = { editingPlan = null },
            title = { Text("Configurar Plano ${plan.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = priceText, onValueChange = { priceText = it }, label = { Text("Preço mensal (Kz)") }, singleLine = true)
                    OutlinedTextField(value = trialText, onValueChange = { trialText = it }, label = { Text("Dias de teste gratuito") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateSubscription(
                        plan.copy(
                            monthlyPriceKz = priceText.toIntOrNull() ?: plan.monthlyPriceKz,
                            freeTrialDays = trialText.toIntOrNull() ?: plan.freeTrialDays
                        )
                    )
                    editingPlan = null
                }) { Text("Guardar", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { editingPlan = null }) { Text("Cancelar") } }
        )
    }
}
