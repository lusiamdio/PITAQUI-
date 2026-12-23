package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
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
import com.example.ui.layout.LocalWindowSizeClass
import com.example.ui.theme.LocalPitaquiColors
import com.example.util.tr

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
    val windowSize = LocalWindowSizeClass.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        tr("Overview", "Visão Geral", "Vue d'ensemble"),
        tr("Approvals", "Aprovações", "Approbations"),
        tr("Users & Roles", "Utilizadores & Perfis", "Utilisateurs & Rôles"),
        tr("Reviews", "Avaliações", "Avis"),
        tr("Plans", "Subscrições", "Abonnements"),
        tr("Payments", "Pagamentos", "Paiements"),
        tr("Audit", "Auditoria", "Audit")
    )
    var editingPlan by remember { mutableStateOf<SubscriptionConfigEntity?>(null) }

    val pendingCount = restaurants.count { !it.isApproved }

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
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Back", "Voltar", "Retour"))
            }
            Column {
                Text(tr("Super Admin Dashboard", "Painel Super Admin", "Tableau de bord Admin"), style = MaterialTheme.typography.titleLarge)
                Text(tr("Active role: ${activeRole.label}", "Perfil activo: ${activeRole.label}", "Rôle actif : ${activeRole.label}"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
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
                        if (windowSize.isWide) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                KpiCard(tr("Restaurants", "Restaurantes", "Restaurants"), "${restaurants.size}", extra.orangeSoft, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                                KpiCard(tr("Pending", "Pendentes", "En attente"), "$pendingCount", extra.warningSoft, extra.warning, Modifier.weight(1f))
                                KpiCard(tr("Bookings", "Reservas", "Réservations"), "${reservations.size}", extra.infoSoft, extra.info, Modifier.weight(1f))
                                KpiCard(tr("Reviews", "Avaliações", "Avis"), "${reviews.size}", extra.successSoft, extra.success, Modifier.weight(1f))
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                KpiCard(tr("Restaurants", "Restaurantes", "Restaurants"), "${restaurants.size}", extra.orangeSoft, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                                KpiCard(tr("Pending", "Pendentes", "En attente"), "$pendingCount", extra.warningSoft, extra.warning, Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                KpiCard(tr("Bookings", "Reservas", "Réservations"), "${reservations.size}", extra.infoSoft, extra.info, Modifier.weight(1f))
                                KpiCard(tr("Reviews", "Avaliações", "Avis"), "${reviews.size}", extra.successSoft, extra.success, Modifier.weight(1f))
                            }
                        }
                        Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, extra.cardBorder), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(tr("Regions & Expansion", "Províncias & Expansão", "Régions & Expansion"), style = MaterialTheme.typography.titleSmall)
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
                                            !rest.isApproved -> tr("Pending", "Pendente", "En attente")
                                            rest.isSuspended -> tr("Suspended", "Suspenso", "Suspendu")
                                            else -> tr("Active", "Activo", "Actif")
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
                                        Text(tr("Approve & Publish", "Aprovar & Publicar", "Approuver & Publier"), color = Color.White)
                                    }
                                } else {
                                    OutlinedButton(onClick = { onToggleSuspendRestaurant(rest) }, modifier = Modifier.weight(1f).height(48.dp)) {
                                        Text(if (rest.isSuspended) tr("Reactivate", "Reactivar", "Réactiver") else tr("Suspend", "Suspender", "Suspendre"))
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    item {
                        Text(
                            text = tr(
                                "Assign global roles stored securely in Firestore. Only verified Admins can change roles.",
                                "Atribua perfis globais guardados em segurança no Firestore. Apenas Admins podem alterar perfis.",
                                "Attribuez les rôles globaux stockés de manière sécurisée. Seuls les admins peuvent modifier les rôles."
                            ),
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
                                    text = tr("No cloud users yet.", "Ainda sem utilizadores na nuvem.", "Aucun utilisateur cloud."),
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
                                    Text(u.fullName.ifBlank { tr("User", "Utilizador", "Utilisateur") }, style = MaterialTheme.typography.titleSmall)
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
                                Text(if (rev.flagged) tr("Hidden", "Oculta", "Masqué") else tr("Visible", "Visível", "Visible"), style = MaterialTheme.typography.labelSmall, color = if (rev.flagged) extra.danger else extra.success)
                            }
                            Text(rev.comment, style = MaterialTheme.typography.bodySmall)
                            OutlinedButton(onClick = { onToggleFlagReview(rev) }, modifier = Modifier.height(48.dp)) {
                                Text(if (rev.flagged) tr("Restore review", "Restaurar avaliação", "Restaurer l'avis") else tr("Moderate / Hide", "Moderar / Ocultar", "Modérer / Masquer"))
                            }
                        }
                    }
                }
                4 -> items(subscriptionConfigs, key = { it.planKey }) { plan ->
                    Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, extra.cardBorder)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(tr("Plan ${plan.displayName}", "Plano ${plan.displayName}", "Forfait ${plan.displayName}"), style = MaterialTheme.typography.titleMedium)
                                Text("${formatKz(plan.monthlyPriceKz)}${tr("/mo", "/mês", "/mois")}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
                            }
                            Text(plan.summary, style = MaterialTheme.typography.bodySmall, color = extra.mutedText)
                            Text(tr("Free trial: ${plan.freeTrialDays} days", "Teste gratuito: ${plan.freeTrialDays} dias", "Essai gratuit : ${plan.freeTrialDays} jours"), style = MaterialTheme.typography.labelSmall, color = extra.success)
                            OutlinedButton(onClick = { editingPlan = plan }, modifier = Modifier.height(48.dp)) {
                                Text(tr("Configure price / trial", "Configurar preço / teste", "Configurer prix / essai"))
                            }
                        }
                    }
                }
                5 -> item {
                    Surface(color = extra.warningSoft, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(tr("Global Payments Readiness", "Prontidão de Pagamentos", "Préparation des paiements"), style = MaterialTheme.typography.titleMedium, color = extra.warning)
                            Text(
                                tr(
                                    "Payments are verified directly by restaurants via reference proof with server-ready webhook architecture for:",
                                    "Os pagamentos são verificados directamente pelos restaurantes com referência de comprovativo, pronto para webhooks seguros:",
                                    "Les paiements sont vérifiés directement par les restaurants avec référence, prêt pour l'intégration sécurisée :"
                                ),
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                tr(
                                    "• Mobile / Multicaixa Express\n• Bank transfers & references\n• Corporate B2B invoicing\n• Pay on delivery / pickup",
                                    "• Multicaixa Express\n• Referências bancárias\n• Transferências corporativas (B2B)\n• Pagamento na entrega / levantamento",
                                    "• Paiement mobile / Express\n• Virements et références bancaires\n• Facturation entreprise (B2B)\n• Paiement à la livraison"
                                ),
                                style = MaterialTheme.typography.bodySmall
                            )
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
    }

    if (editingPlan != null) {
        val plan = editingPlan!!
        var priceText by remember(plan) { mutableStateOf(plan.monthlyPriceKz.toString()) }
        var trialText by remember(plan) { mutableStateOf(plan.freeTrialDays.toString()) }

        AlertDialog(
            onDismissRequest = { editingPlan = null },
            title = { Text(tr("Configure Plan ${plan.displayName}", "Configurar Plano ${plan.displayName}", "Configurer le forfait ${plan.displayName}")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = priceText, onValueChange = { priceText = it }, label = { Text(tr("Monthly price", "Preço mensal", "Prix mensuel")) }, singleLine = true)
                    OutlinedTextField(value = trialText, onValueChange = { trialText = it }, label = { Text(tr("Free trial days", "Dias de teste gratuito", "Jours d'essai gratuit")) }, singleLine = true)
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
                }) { Text(tr("Save", "Guardar", "Enregistrer"), color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { editingPlan = null }) { Text(tr("Cancel", "Cancelar", "Annuler")) } }
        )
    }
}
