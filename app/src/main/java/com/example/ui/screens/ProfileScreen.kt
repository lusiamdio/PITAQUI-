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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Language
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
import com.example.ui.layout.LocalWindowSizeClass
import com.example.ui.theme.LocalPitaquiColors
import com.example.util.AppLanguage
import com.example.util.CurrencyCode
import com.example.util.LocalAppLanguage
import com.example.util.tr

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
    onToggleTouristMode: (Boolean) -> Unit = {},
    onSelectCurrency: (CurrencyCode) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onDeleteAccount: () -> Unit,
    onRestaurantClick: (Long) -> Unit,
    onOpenBusinessPortal: () -> Unit,
    onOpenRestaurantOnboarding: () -> Unit,
    onOpenCorporatePortal: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onOpenArchitectureDocs: () -> Unit,
    onOpenLegalDocs: () -> Unit
) {
    val extra = LocalPitaquiColors.current
    val activeLang = LocalAppLanguage.current
    val windowSize = LocalWindowSizeClass.current
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    val roleLabel = when (currentRole) {
        AppRole.CONSUMER -> tr("Diner", "Consumidor", "Client")
        AppRole.BUSINESS -> tr("Restaurant Partner", "Parceiro Business", "Partenaire Restaurant")
        AppRole.CORPORATE -> tr("Corporate B2B", "Corporate B2B", "Entreprise B2B")
        AppRole.ADMIN -> tr("Super Admin", "Super Admin", "Super Admin")
    }

    val userCard: @Composable () -> Unit = {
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
                            if (profile.isGuest && !isCloudSignedIn) {
                                "${tr("Guest mode", "Modo visitante", "Mode invité")} • ${profile.preferredLocation}"
                            } else {
                                "${profile.email.ifBlank { profile.phone.ifBlank { tr("PITAQUI Account", "Conta PITAQUI", "Compte PITAQUI") } }} • ${profile.preferredLocation}"
                            },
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
                                    text = roleLabel,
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
                                        text = if (isCloudSignedIn) {
                                            tr("Cloud active", "Cloud activa", "Cloud actif")
                                        } else {
                                            tr("Local", "Local", "Local")
                                        },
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
                    StatMini("${favoriteRestaurants.size}", tr("Favorites", "Favoritos", "Favoris"), Modifier.weight(1f))
                    StatMini("$reservationsCount", tr("Bookings", "Reservas", "Réservations"), Modifier.weight(1f))
                    StatMini("$reviewsCount", tr("Reviews", "Avaliações", "Avis"), Modifier.weight(1f))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    if (!isCloudSignedIn) {
                        Button(
                            onClick = onOpenAuth,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("profile_login_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(tr("Sign In", "Entrar", "Se connecter"), color = Color.White)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { showLogoutDialog = true },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("profile_signout_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(tr("Log Out", "Terminar sessão", "Se déconnecter"))
                        }
                    }
                    OutlinedButton(
                        onClick = { showEditDialog = true },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("profile_edit_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(tr("Edit profile", "Editar perfil", "Modifier"))
                    }
                }
            }
        }
    }

    val ecosystemSection: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                tr("PITAQUI Ecosystem", "Ecossistema PITAQUI", "Écosystème PITAQUI"),
                style = MaterialTheme.typography.titleLarge
            )
            val showBusiness = currentRole == AppRole.BUSINESS || currentRole == AppRole.ADMIN
            val showCorporate = currentRole == AppRole.CORPORATE || currentRole == AppRole.ADMIN
            val showAdmin = currentRole == AppRole.ADMIN

            if (showBusiness) {
                PortalMenuCard(
                    icon = Icons.Filled.Storefront,
                    title = tr("Restaurant Storefront Dashboard", "Painel da Loja do Restaurante", "Tableau de Bord Restaurant"),
                    subtitle = tr(
                        "Storefront themes, live orders, payments, bookings & GPS delivery",
                        "Temas da loja, pedidos em tempo real, pagamentos, reservas e GPS",
                        "Thèmes, commandes en direct, paiements, réservations et livraison GPS"
                    ),
                    onClick = onOpenBusinessPortal,
                    testTag = "open_business_portal"
                )
            } else {
                PortalMenuCard(
                    icon = Icons.Filled.Storefront,
                    title = tr("Become a Restaurant Partner", "Tornar-se Parceiro Restaurante", "Devenir Restaurant Partenaire"),
                    subtitle = tr(
                        "Launch your branded storefront, receive orders, payments & bookings live",
                        "Lance a sua loja personalizada e receba pedidos, pagamentos e reservas",
                        "Lancez votre vitrine et recevez commandes, paiements et réservations"
                    ),
                    onClick = onOpenRestaurantOnboarding,
                    testTag = "open_restaurant_onboarding"
                )
            }
            if (showCorporate) {
                PortalMenuCard(
                    icon = Icons.Filled.BusinessCenter,
                    title = "PITAQUI Corporate",
                    subtitle = tr(
                        "B2B meals, catering & corporate events",
                        "Área empresarial B2B: refeições colectivas, catering e eventos",
                        "Repas B2B, traiteur et événements d'entreprise"
                    ),
                    onClick = onOpenCorporatePortal,
                    testTag = "open_corporate_portal"
                )
            }
            if (showAdmin) {
                PortalMenuCard(
                    icon = Icons.Filled.AdminPanelSettings,
                    title = "Super Admin Dashboard",
                    subtitle = tr(
                        "Approvals, moderation, subscriptions, audit logs & roles",
                        "Aprovações, moderação, subscrições, auditoria e permissões",
                        "Approbations, modération, abonnements, audits et rôles"
                    ),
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
                        text = tr(
                            "Business, Corporate and Admin portals are enforced server-side via Firestore roles.",
                            "Os portais Business, Corporate e Admin são activados por função verificada no servidor (Firestore).",
                            "Les portails Business, Corporate et Admin sont protégés par les rôles vérifiés côté serveur (Firestore)."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = extra.mutedText,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
            PortalMenuCard(
                icon = Icons.Filled.Description,
                title = tr("Architecture, Payments & Roadmap", "Arquitectura, Pagamentos & Roadmap", "Architecture, Paiements & Feuille de route"),
                subtitle = tr(
                    "Database, APIs, Multicaixa Express readiness & data protection",
                    "Base de dados, APIs, prontidão Multicaixa Express e conformidade APD",
                    "Base de données, APIs, préparation paiements et conformité APD"
                ),
                onClick = onOpenArchitectureDocs,
                testTag = "open_architecture_docs"
            )
            PortalMenuCard(
                icon = Icons.Filled.Security,
                title = tr("Privacy, Terms & Safety", "Privacidade, Termos & Segurança", "Confidentialité, Conditions & Sécurité"),
                subtitle = tr(
                    "Privacy Policy, Terms of Service, Data Consent & Data Safety",
                    "Política de Privacidade, Termos de Uso, Consentimento e Data Safety",
                    "Politique de confidentialité, Conditions, Consentement et Sécurité"
                ),
                onClick = onOpenLegalDocs,
                testTag = "open_legal_docs"
            )
        }
    }

    val favoritesSection: @Composable () -> Unit = {
        if (favoriteRestaurants.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "${tr("Favorite Restaurants", "Restaurantes Favoritos", "Restaurants Favoris")} (${favoriteRestaurants.size})",
                    style = MaterialTheme.typography.titleLarge
                )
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
    }

    val settingsSection: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                tr("Settings & Privacy", "Definições & Privacidade", "Paramètres & Confidentialité"),
                style = MaterialTheme.typography.titleLarge
            )
            Surface(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, extra.cardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Text(
                            text = tr("Language", "Idioma", "Langue"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = tr(
                            "Choose the language for the entire platform.",
                            "Escolha o idioma de toda a plataforma.",
                            "Choisissez la langue de toute la plateforme."
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = extra.mutedText
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = activeLang == lang,
                                onClick = { onSelectLanguage(lang) },
                                label = { Text(lang.nativeName, fontWeight = if (activeLang == lang) FontWeight.Bold else FontWeight.Normal) },
                                modifier = Modifier.testTag("language_chip_${lang.code}")
                            )
                        }
                    }

                    HorizontalDivider()

                    ToggleRow(tr("Booking notifications", "Notificações de reservas", "Notifications de réservation"), profile.notifyReservations) {
                        onToggleNotificationPrefs(it, profile.notifyDailyDishes, profile.notifyPromotions)
                    }
                    ToggleRow(tr("Daily Dish alerts", "Alertas de Prato do Dia", "Alertes Plat du Jour"), profile.notifyDailyDishes) {
                        onToggleNotificationPrefs(profile.notifyReservations, it, profile.notifyPromotions)
                    }
                    ToggleRow(tr("Promotions & offers", "Promoções e campanhas", "Promotions et offres"), profile.notifyPromotions) {
                        onToggleNotificationPrefs(profile.notifyReservations, profile.notifyDailyDishes, it)
                    }

                    HorizontalDivider()

                    Text(
                        text = tr("Currency & Region", "Moeda & Região", "Devise & Région"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = tr(
                            "Used to display dish and menu prices globally.",
                            "Usada para apresentar preços de pratos e menus.",
                            "Utilisée pour afficher les prix des plats et menus."
                        ),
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Explore, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text(tr("Tourist Guide Mode", "Modo Guia Turístico", "Mode Guide Touristique"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    tr(
                                        "Highlights EN/PT/FR venues, best visit hours & local favorites",
                                        "Destaca locais EN/PT/FR, melhores horários e favoritos locais",
                                        "Met en avant les lieux EN/PT/FR, horaires idéaux et spécialités"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extra.mutedText
                                )
                            }
                        }
                        Switch(
                            checked = profile.isTouristMode,
                            onCheckedChange = onToggleTouristMode,
                            modifier = Modifier.testTag("profile_tourist_mode_switch")
                        )
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(tr("Dark mode", "Modo escuro", "Mode sombre"), style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(checked = profile.darkMode, onCheckedChange = onToggleDarkMode)
                    }
                }
            }
        }
    }

    val complianceAndActions: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(
                color = extra.infoSoft,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Filled.Security, contentDescription = null, tint = extra.info)
                    Text(
                        tr(
                            "Data protection: architecture aligned with global privacy standards and Angola's APD framework. Protected by Google Sign-In and server-enforced Firestore roles.",
                            "Protecção de dados: arquitectura alinhada com a legislação angolana (Agência de Protecção de Dados — APD). Sessão protegida por Google Sign-In e regras de acesso por função (RBAC) no Firebase Firestore.",
                            "Protection des données : architecture alignée avec les normes internationales et l'APD Angola. Protégée par Google Sign-In et des règles d'accès Firestore côté serveur."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = extra.info
                    )
                }
            }

            Button(
                onClick = { showLogoutDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("profile_logout_btn"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text(tr("Log Out", "Terminar sessão", "Se déconnecter"), fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = { showDeleteDialog = true },
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("delete_account_btn"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
            ) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text(tr("Delete account & local data", "Eliminar conta e dados locais", "Supprimer le compte et les données"))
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = windowSize.contentMaxWidth),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    tr("Profile & Ecosystem", "Perfil & Ecossistema", "Profil & Écosystème"),
                    style = MaterialTheme.typography.headlineMedium
                )
            }

            if (windowSize.isWide) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            userCard()
                            ecosystemSection()
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            favoritesSection()
                            settingsSection()
                            complianceAndActions()
                        }
                    }
                }
            } else {
                item { userCard() }
                item { ecosystemSection() }
                if (favoriteRestaurants.isNotEmpty()) {
                    item { favoritesSection() }
                }
                item { settingsSection() }
                item { complianceAndActions() }
            }
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text(tr("Log out of PITAQUI?", "Terminar sessão na PITAQUI?", "Se déconnecter de PITAQUI ?")) },
            text = {
                Text(
                    tr(
                        "You will be signed out of your session on this device and returned to the sign-in screen.",
                        "A sua sessão neste dispositivo será encerrada e voltará ao ecrã de início de sessão.",
                        "Vous serez déconnecté de votre session sur cet appareil et redirigé vers l'écran de connexion."
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        onSignOut()
                    },
                    modifier = Modifier.testTag("confirm_logout_btn")
                ) { Text(tr("Log Out", "Terminar sessão", "Se déconnecter"), color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text(tr("Cancel", "Cancelar", "Annuler"))
                }
            }
        )
    }

    if (showEditDialog) {
        var name by remember { mutableStateOf(profile.fullName) }
        var email by remember { mutableStateOf(profile.email) }
        var phone by remember { mutableStateOf(profile.phone) }
        var loc by remember { mutableStateOf(profile.preferredLocation) }
        var prefs by remember { mutableStateOf(profile.culinaryPreferences) }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text(tr("Edit profile", "Editar perfil", "Modifier le profil")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(tr("Name", "Nome", "Nom")) }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(tr("Phone", "Telefone", "Téléphone")) }, singleLine = true)
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true)
                    OutlinedTextField(value = loc, onValueChange = { loc = it }, label = { Text(tr("Preferred location", "Localização preferida", "Lieu préféré")) }, singleLine = true)
                    OutlinedTextField(value = prefs, onValueChange = { prefs = it }, label = { Text(tr("Culinary preferences", "Preferências gastronómicas", "Préférences culinaires")) })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateProfile(name, email, phone, loc, prefs)
                    showEditDialog = false
                }) { Text(tr("Save", "Guardar", "Enregistrer"), color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text(tr("Cancel", "Cancelar", "Annuler")) }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(tr("Delete account?", "Eliminar conta?", "Supprimer le compte ?")) },
            text = {
                Text(
                    tr(
                        "This clears your preferences, favorites, notifications, and bookings stored on this device.",
                        "Esta acção apaga as suas preferências, favoritos, notificações e reservas guardadas neste dispositivo.",
                        "Cette action supprime vos préférences, favoris, notifications et réservations stockés sur cet appareil."
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(tr("Delete", "Eliminar", "Supprimer"), color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text(tr("Cancel", "Cancelar", "Annuler")) }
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
