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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import com.example.location.openExternalUrl
import com.example.R
import com.example.data.model.AdminRole
import com.example.data.model.AuditLogEntity
import com.example.data.model.DocumentsReviewStatus
import com.example.data.model.SouthernAfricaLocations
import com.example.data.model.PayoutRequest
import com.example.data.model.PayoutStatus
import com.example.data.model.ReservationEntity
import com.example.data.model.RestaurantEntity
import com.example.data.model.ReviewEntity
import com.example.data.model.SubscriptionConfigEntity
import com.example.data.model.decodePartnerDocs
import com.example.data.model.isStorefrontComplianceReady
import com.example.data.repository.AppRole
import com.example.data.repository.BackendHealth
import com.example.data.repository.CloudUserProfile
import com.example.ui.components.DocumentsStatusBadge
import com.example.ui.components.PayoutStatusBadge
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
    payoutRequests: List<PayoutRequest> = emptyList(),
    backendHealth: BackendHealth? = null,
    backendHealthError: String? = null,
    onRefreshBackendHealth: () -> Unit = {},
    onChangeRole: (AdminRole) -> Unit,
    onUpdateUserRole: (String, AppRole) -> Unit,
    onApproveRestaurant: (RestaurantEntity) -> Unit,
    onRequestRestaurantChanges: (RestaurantEntity, String) -> Unit = { _, _ -> },
    onAdminUpdatePayout: (PayoutRequest, PayoutStatus, String, String) -> Unit = { _, _, _, _ -> },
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
        tr("Payouts", "Pagamentos Solicitados", "Versements"),
        tr("Users & Roles", "Utilizadores & Perfis", "Utilisateurs & Rôles"),
        tr("Reviews", "Avaliações", "Avis"),
        tr("Plans", "Subscrições", "Abonnements"),
        tr("Payments", "Pagamentos", "Paiements"),
        tr("Audit", "Auditoria", "Audit")
    )
    var editingPlan by remember { mutableStateOf<SubscriptionConfigEntity?>(null) }
    var changesTargetRest by remember { mutableStateOf<RestaurantEntity?>(null) }
    var payoutActionTarget by remember { mutableStateOf<Pair<PayoutRequest, PayoutStatus>?>(null) }

    val pendingCount = restaurants.count { !it.isApproved }
    val pendingPayoutCount = payoutRequests.count { it.status == PayoutStatus.PENDING }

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
                val text = when {
                    idx == 1 && pendingCount > 0 -> "$label ($pendingCount)"
                    idx == 2 && pendingPayoutCount > 0 -> "$label ($pendingPayoutCount)"
                    else -> label
                }
                Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(text) })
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
                                SouthernAfricaLocations.provinces.forEach { p ->
                                    Text("• $p", style = MaterialTheme.typography.bodySmall, color = extra.mutedText)
                                }
                            }
                        }
                    }
                }
                1 -> items(restaurants, key = { it.id }) { rest ->
                    val docs = decodePartnerDocs(rest.submittedDocsJson)
                    val docStatus = DocumentsReviewStatus.fromRaw(rest.documentsStatus)
                    val compliant = isStorefrontComplianceReady(rest)
                    Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, extra.cardBorder)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rest.name, style = MaterialTheme.typography.titleSmall)
                                    Text("${rest.ownerName} • ${rest.neighborhood} • Tax ID/NUIT: ${rest.nif.ifBlank { "N/A" }}", style = MaterialTheme.typography.bodySmall, color = extra.mutedText)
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
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                DocumentsStatusBadge(docStatus)
                                Text(
                                    text = if (rest.contractAccepted) {
                                        tr("Contract v${rest.contractVersion.ifBlank { "2026.1" }} ✓", "Contrato v${rest.contractVersion.ifBlank { "2026.1" }} ✓", "Contrat v${rest.contractVersion.ifBlank { "2026.1" }} ✓")
                                    } else {
                                        tr("Contract missing", "Contrato em falta", "Contrat manquant")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (rest.contractAccepted) extra.success else extra.danger,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${docs.size}/5 docs",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (docs.size >= 5) extra.success else extra.warning,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (docs.isNotEmpty()) {
                                val adminContext = LocalContext.current
                                docs.forEach { d ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "• ${d.type.name.replace("_", " ")}: ${d.fileName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = extra.mutedText,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (d.isCloudStored) {
                                            Row(
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .clickable { openExternalUrl(adminContext, d.cloudUrl) }
                                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(tr("Open", "Abrir", "Ouvrir"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = d.fileName, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                            }
                                        } else {
                                            Text(tr("Local only", "Só local", "Local"), style = MaterialTheme.typography.labelSmall, color = extra.warning)
                                        }
                                    }
                                }
                            }
                            if (rest.adminReviewNote.isNotBlank()) {
                                Text(
                                    "${tr("Note", "Nota", "Note")}: ${rest.adminReviewNote}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extra.warning
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                if (!rest.isApproved) {
                                    Button(
                                        onClick = { onApproveRestaurant(rest) },
                                        enabled = compliant,
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Text(tr("Approve & Publish", "Aprovar & Publicar", "Approuver"), color = Color.White, maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = { changesTargetRest = rest },
                                        modifier = Modifier.weight(0.85f).height(48.dp)
                                    ) {
                                        Text(tr("Request Changes", "Pedir Ajustes", "Corriger"), maxLines = 1)
                                    }
                                } else {
                                    OutlinedButton(onClick = { onToggleSuspendRestaurant(rest) }, modifier = Modifier.weight(1f).height(48.dp)) {
                                        Text(if (rest.isSuspended) tr("Reactivate", "Reactivar", "Réactiver") else tr("Suspend", "Suspender", "Suspendre"))
                                    }
                                }
                            }
                            if (!rest.isApproved && !compliant) {
                                Text(
                                    tr(
                                        "Approval locked until partner accepts contract and uploads all 5 required documents.",
                                        "Aprovação bloqueada até o parceiro aceitar o contrato e enviar os 5 documentos obrigatórios.",
                                        "Validation bloquée jusqu'à signature du contrat et envoi des 5 documents."
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extra.danger
                                )
                            }
                        }
                    }
                }
                2 -> {
                    if (payoutRequests.isEmpty()) {
                        item {
                            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    tr("No payout requests yet.", "Ainda sem pedidos de pagamento.", "Aucune demande de versement."),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extra.mutedText,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    } else {
                        items(payoutRequests, key = { "adm_pay_${it.id}" }) { p ->
                            Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, extra.cardBorder), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(p.restaurantName.ifBlank { "Restaurant #${p.restaurantId}" }, style = MaterialTheme.typography.titleSmall)
                                            Text("${p.method.name.replace("_", " ")} • ${p.accountHint}", style = MaterialTheme.typography.bodySmall, color = extra.mutedText)
                                        }
                                        PayoutStatusBadge(p.status)
                                    }
                                    Text(formatKz(p.amountKz), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
                                    if (p.notes.isNotBlank()) {
                                        Text("${tr("Partner note", "Nota do parceiro", "Note partenaire")}: ${p.notes}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (p.payoutReference.isNotBlank()) {
                                        Text("${tr("Reference", "Referência", "Référence")}: ${p.payoutReference}", style = MaterialTheme.typography.labelSmall, color = extra.success)
                                    }
                                    if (p.status == PayoutStatus.PENDING || p.status == PayoutStatus.APPROVED) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            if (p.status == PayoutStatus.PENDING) {
                                                Button(
                                                    onClick = { payoutActionTarget = p to PayoutStatus.APPROVED },
                                                    modifier = Modifier.weight(1f).height(48.dp)
                                                ) { Text(tr("Approve", "Aprovar", "Approuver"), color = Color.White, maxLines = 1) }
                                            }
                                            Button(
                                                onClick = { payoutActionTarget = p to PayoutStatus.PAID },
                                                modifier = Modifier.weight(1f).height(48.dp)
                                            ) { Text(tr("Mark Paid", "Marcar Pago", "Payé"), color = Color.White, maxLines = 1) }
                                            OutlinedButton(
                                                onClick = { payoutActionTarget = p to PayoutStatus.REJECTED },
                                                modifier = Modifier.weight(0.9f).height(48.dp)
                                            ) { Text(tr("Reject", "Rejeitar", "Rejeter"), maxLines = 1) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                3 -> {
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
                4 -> items(reviews, key = { it.id }) { rev ->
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
                5 -> items(subscriptionConfigs, key = { it.planKey }) { plan ->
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
                6 -> item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, extra.cardBorder), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(tr("Live Backend & Gateways", "Backend & Gateways ao Vivo", "Backend & Passerelles en direct"), style = MaterialTheme.typography.titleMedium)
                                    OutlinedButton(onClick = onRefreshBackendHealth, modifier = Modifier.heightIn(min = 48.dp)) {
                                        Text(tr("Refresh", "Actualizar", "Actualiser"))
                                    }
                                }
                                if (backendHealth != null) {
                                    val checks = listOf(
                                        tr("Backend API", "API Backend", "API Backend") to backendHealth.ok,
                                        tr("Firebase Auth", "Firebase Auth", "Firebase Auth") to backendHealth.firebaseAuthConfigured,
                                        tr("Stripe (Cards)", "Stripe (Cartões)", "Stripe (Cartes)") to backendHealth.stripeConfigured,
                                        tr("Stripe Webhooks", "Webhooks Stripe", "Webhooks Stripe") to backendHealth.stripeWebhookConfigured,
                                        tr("PayFast (ZA)", "PayFast (ZA)", "PayFast (ZA)") to backendHealth.payfastConfigured,
                                        tr("Ozow EFT (ZA)", "Ozow EFT (ZA)", "Ozow EFT (ZA)") to backendHealth.ozowConfigured,
                                        tr("M-Pesa (MZ)", "M-Pesa (MZ)", "M-Pesa (MZ)") to backendHealth.mpesaConfigured,
                                        tr("e-Mola (MZ)", "e-Mola (MZ)", "e-Mola (MZ)") to backendHealth.emolaConfigured,
                                        tr("Multicaixa Express (AO)", "Multicaixa Express (AO)", "Multicaixa Express (AO)") to backendHealth.multicaixaConfigured,
                                        tr("Compliance Storage", "Armazenamento Docs", "Stockage conformité") to backendHealth.storageReady
                                    )
                                    checks.forEach { (label, active) ->
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text(label, style = MaterialTheme.typography.bodyMedium)
                                            Surface(
                                                color = if (active) extra.successSoft else extra.dangerSoft,
                                                shape = RoundedCornerShape(99.dp)
                                            ) {
                                                Text(
                                                    text = if (active) tr("Live", "Activo", "Actif") else tr("Key missing", "Chave em falta", "Clé manquante"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (active) extra.success else extra.danger,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Surface(color = extra.warningSoft, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = backendHealthError ?: tr("Backend health not yet checked.", "Estado do backend ainda não verificado.", "État du backend non vérifié."),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = extra.warning,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Surface(color = extra.infoSoft, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(tr("Supported Payment Rails", "Meios de Pagamento Suportados", "Moyens de paiement pris en charge"), style = MaterialTheme.typography.titleSmall, color = extra.info)
                                Text(
                                    tr(
                                        "• South Africa (ZAR): PayFast, Ozow Instant EFT, SnapScan, Card\n• Mozambique (MZN): Vodacom M-Pesa, Movitel e-Mola, Ponto24, NIB transfer\n• Angola (AOA): Multicaixa Express, IBAN (AO06)\n• Corporate B2B invoicing\n• Cash on delivery / pickup",
                                        "• África do Sul (ZAR): PayFast, Ozow EFT, SnapScan, Cartão\n• Moçambique (MZN): M-Pesa, e-Mola, Ponto24, NIB\n• Angola (AOA): Multicaixa Express, IBAN (AO06)\n• Facturação corporativa (B2B)\n• Pagamento na entrega / levantamento",
                                        "• Afrique du Sud (ZAR) : PayFast, Ozow EFT, SnapScan, Carte\n• Mozambique (MZN) : M-Pesa, e-Mola, Ponto24, NIB\n• Angola (AOA) : Multicaixa Express, IBAN (AO06)\n• Facturation entreprise (B2B)\n• Paiement à la livraison"
                                    ),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
                7 -> items(auditLogs, key = { it.id }) { log ->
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

    changesTargetRest?.let { rest ->
        var note by remember(rest) { mutableStateOf(rest.adminReviewNote) }
        AlertDialog(
            onDismissRequest = { changesTargetRest = null },
            title = { Text(tr("Request Document Changes", "Solicitar Ajustes Documentais", "Demander des corrections")) },
            text = {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(tr("Reason / instructions for partner", "Motivo / instruções para o parceiro", "Motif / instructions")) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onRequestRestaurantChanges(rest, note)
                    changesTargetRest = null
                }) { Text(tr("Send Feedback", "Enviar", "Envoyer"), color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { changesTargetRest = null }) { Text(tr("Cancel", "Cancelar", "Annuler")) } }
        )
    }

    payoutActionTarget?.let { (payout, targetStatus) ->
        var refText by remember(payout, targetStatus) { mutableStateOf(payout.payoutReference) }
        var noteText by remember(payout, targetStatus) { mutableStateOf(payout.adminNote) }
        AlertDialog(
            onDismissRequest = { payoutActionTarget = null },
            title = {
                Text(
                    when (targetStatus) {
                        PayoutStatus.APPROVED -> tr("Approve Payout", "Aprovar Pagamento", "Approuver le versement")
                        PayoutStatus.PAID -> tr("Mark Payout as Paid", "Confirmar Pagamento Efectuado", "Marquer comme payé")
                        else -> tr("Reject Payout", "Rejeitar Pedido", "Rejeter la demande")
                    }
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${payout.restaurantName} • ${formatKz(payout.amountKz)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    if (targetStatus == PayoutStatus.PAID) {
                        OutlinedTextField(
                            value = refText,
                            onValueChange = { refText = it },
                            label = { Text(tr("Transfer reference", "Referência bancária", "Référence de virement")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text(tr("Admin note (optional)", "Nota Admin (opcional)", "Note Admin (optionnel)")) },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAdminUpdatePayout(payout, targetStatus, refText.trim(), noteText.trim())
                    payoutActionTarget = null
                }) { Text(tr("Confirm", "Confirmar", "Confirmer"), color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { payoutActionTarget = null }) { Text(tr("Cancel", "Cancelar", "Annuler")) } }
        )
    }
}
