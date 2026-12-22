package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.RestaurantEntity
import com.example.data.model.UserProfile
import com.example.data.repository.AppRole
import com.example.ui.theme.LocalPitaquiColors
import com.example.util.CurrencyCode

@Composable
fun ProfileScreen(
    profile: UserProfile,
    currentRole: AppRole,
    isCloudSignedIn: Boolean,
    favoriteRestaurants: List<RestaurantEntity>,
    reservationsCount: Int,
    reviewsCount: Int,
    onOpenAuth: () -> Unit,
    onSignOut: () -> Unit,
    onUpdateProfile: (name: String, email: String, phone: String, loc: String, prefs: String) -> Unit,
    onToggleNotificationPrefs: (res: Boolean, daily: Boolean, promos: Boolean) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onSelectCurrency: (CurrencyCode) -> Unit,
    onDeleteAccount: () -> Unit,
    onRestaurantClick: (Long) -> Unit,
    onOpenBusinessPortal: () -> Unit,
    onOpenCorporatePortal: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onOpenArchitectureDocs: () -> Unit,
    onOpenLegalDocs: () -> Unit
) {
    val extra = LocalPitaquiColors.current
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Perfil & Ecossistema", style = MaterialTheme.typography.headlineMedium)
        }

        // User card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, extra.cardBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Surface(color = extra.orangeSoft, shape = CircleShape, modifier = Modifier.size(58.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(profile.fullName, style = MaterialTheme.typography.titleLarge)
                            Text(
                                if (profile.isGuest && !isCloudSignedIn) "Modo visitante • ${profile.preferredLocation}"
                                else "${profile.email.ifBlank { profile.phone.ifBlank { "Conta PITAQUI" } }} • ${profile.preferredLocation}",
                                style = MaterialTheme.typography.bodySmall,
                                color = extra.mutedText
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = extra.orangeSoft,
                                    shape = RoundedCornerShape(99.dp)
                                ) {
                                    Text(
                                        text = currentRole.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                Surface(
                                    color = if (isCloudSignedIn) extra.successSoft else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(99.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isCloudSignedIn) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                                            contentDescription = null,
                                            tint = if (isCloudSignedIn) extra.success else extra.mutedText,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = if (isCloudSignedIn) "Cloud activa" else "Local",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isCloudSignedIn) extra.success else extra.mutedText
                                        )
                                    }
                                }
                            }
                            if (profile.culinaryPreferences.isNotBlank()) {
                                Text(profile.culinaryPreferences, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        StatMini("${favoriteRestaurants.size}", "Favoritos", Modifier.weight(1f))
                        StatMini("$reservationsCount", "Reservas", Modifier.weight(1f))
                        StatMini("$reviewsCount", "Avaliações", Modifier.weight(1f))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        if (!isCloudSignedIn) {
                            Button(
                                onClick = onOpenAuth,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("profile_login_btn"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Entrar com Google", color = Color.White)
                            }
                        } else {
                            OutlinedButton(
                                onClick = onSignOut,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("profile_signout_btn"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Terminar sessão")
                            }
                        }
                        OutlinedButton(
                            onClick = { showEditDialog = true },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("profile_edit_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Editar perfil")
                        }
                    }
                }
            }
        }

        // Ecossistema PITAQUI — Portals Switcher
        item {
            Text("Ecossistema PITAQUI", style = MaterialTheme.typography.titleLarge)
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val showBusiness = currentRole == AppRole.BUSINESS || currentRole == AppRole.ADMIN
                val showCorporate = currentRole == AppRole.CORPORATE || currentRole == AppRole.ADMIN
                val showAdmin = currentRole == AppRole.ADMIN

                if (showBusiness) {
                    PortalMenuCard(
                        icon = Icons.Filled.Storefront,
                        title = "PITAQUI Business",
                        subtitle = "Portal de restaurantes: menus, Prato do Dia, reservas e analytics",
                        onClick = onOpenBusinessPortal,
                        testTag = "open_business_portal"
                    )
                }
                if (showCorporate) {
                    PortalMenuCard(
                        icon = Icons.Filled.BusinessCenter,
                        title = "PITAQUI Corporate",
                        subtitle = "Área empresarial B2B: refeições colectivas, catering e eventos",
                        onClick = onOpenCorporatePortal,
                        testTag = "open_corporate_portal"
                    )
                }
                if (showAdmin) {
                    PortalMenuCard(
                        icon = Icons.Filled.AdminPanelSettings,
                        title = "Super Admin Dashboard",
                        subtitle = "Aprovações, moderação, subscrições em Kz, auditoria e permissões",
                        onClick = onOpenAdminDashboard,
                        testTag = "open_admin_dashboard"
                    )
                }
                if (!showAdmin) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Os portais Business, Corporate e Admin são activados por função verificada no servidor (Firestore /users/{uid}.role ou /admins/{uid}).",
                            style = MaterialTheme.typography.bodySmall,
                            color = extra.mutedText,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                PortalMenuCard(
                    icon = Icons.Filled.Description,
                    title = "Arquitectura, Pagamentos & Roadmap",
                    subtitle = "Base de dados, APIs, prontidão Multicaixa Express e conformidade APD",
                    onClick = onOpenArchitectureDocs,
                    testTag = "open_architecture_docs"
                )
                PortalMenuCard(
                    icon = Icons.Filled.Security,
                    title = stringResource(R.string.legal_title),
                    subtitle = stringResource(R.string.legal_card_subtitle),
                    onClick = onOpenLegalDocs,
                    testTag = "open_legal_docs"
                )
            }
        }

        // Favorites list
        if (favoriteRestaurants.isNotEmpty()) {
            item {
                Text("Restaurantes Favoritos (${favoriteRestaurants.size})", style = MaterialTheme.typography.titleLarge)
            }
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, extra.cardBorder)
                ) {
                    Column {
                        favoriteRestaurants.forEachIndexed { idx, rest ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onRestaurantClick(rest.id) }
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Filled.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rest.name, style = MaterialTheme.typography.titleSmall)
                                    Text("${rest.neighborhood} • ★ ${rest.rating} • ${rest.priceBand}", style = MaterialTheme.typography.bodySmall, color = extra.mutedText)
                                }
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = extra.mutedText)
                            }
                            if (idx < favoriteRestaurants.lastIndex) HorizontalDivider()
                        }
                    }
                }
            }
        }

        // Preferences & Notifications
        item {
            Text("Definições & Privacidade", style = MaterialTheme.typography.titleLarge)
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, extra.cardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToggleRow("Notificações de reservas", profile.notifyReservations) {
                        onToggleNotificationPrefs(it, profile.notifyDailyDishes, profile.notifyPromotions)
                    }
                    ToggleRow("Alertas de Prato do Dia", profile.notifyDailyDishes) {
                        onToggleNotificationPrefs(profile.notifyReservations, it, profile.notifyPromotions)
                    }
                    ToggleRow("Promoções e campanhas", profile.notifyPromotions) {
                        onToggleNotificationPrefs(profile.notifyReservations, profile.notifyDailyDishes, it)
                    }
                    HorizontalDivider()
                    Text(
                        text = stringResource(R.string.currency_section_title),
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = stringResource(R.string.currency_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = extra.mutedText
                    )
                    val activeCurrency = CurrencyCode.fromRaw(profile.currency)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CurrencyCode.entries) { code ->
                            FilterChip(
                                selected = activeCurrency == code,
                                onClick = { onSelectCurrency(code) },
                                label = { Text("${code.name} (${code.symbol})") },
                                modifier = Modifier.testTag("currency_chip_${code.name}")
                            )
                        }
                    }
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Modo escuro", style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(checked = profile.darkMode, onCheckedChange = onToggleDarkMode)
                    }
                }
            }
        }

        // Privacy / APD Angola compliance
        item {
            Surface(
                color = extra.infoSoft,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Filled.Security, contentDescription = null, tint = extra.info)
                    Text(
                        "Protecção de dados: arquitectura alinhada com a legislação angolana (Agência de Protecção de Dados — APD). Sessão protegida por Google Sign-In e regras de acesso por função (RBAC) no Firebase Firestore.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extra.info
                    )
                }
            }
        }

        item {
            OutlinedButton(
                onClick = { showDeleteDialog = true },
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("delete_account_btn"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
            ) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text("Eliminar conta e dados locais")
            }
        }
    }

    if (showEditDialog) {
        var name by remember { mutableStateOf(profile.fullName) }
        var email by remember { mutableStateOf(profile.email) }
        var phone by remember { mutableStateOf(profile.phone) }
        var loc by remember { mutableStateOf(profile.preferredLocation) }
        var prefs by remember { mutableStateOf(profile.culinaryPreferences) }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Editar perfil") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nome") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Telefone (+244)") }, singleLine = true)
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true)
                    OutlinedTextField(value = loc, onValueChange = { loc = it }, label = { Text("Localização preferida") }, singleLine = true)
                    OutlinedTextField(value = prefs, onValueChange = { prefs = it }, label = { Text("Preferências gastronómicas") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateProfile(name, email, phone, loc, prefs)
                    showEditDialog = false
                }) { Text("Guardar", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancelar") }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Eliminar conta?") },
            text = { Text("Esta acção apaga as suas preferências, favoritos, notificações e reservas guardadas neste dispositivo.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Eliminar", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun StatMini(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = LocalPitaquiColors.current.mutedText)
        }
    }
}

@Composable
private fun PortalMenuCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    val extra = LocalPitaquiColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extra.cardBorder)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(color = extra.orangeSoft, shape = RoundedCornerShape(12.dp), modifier = Modifier.size(44.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = extra.mutedText)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = extra.mutedText)
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
