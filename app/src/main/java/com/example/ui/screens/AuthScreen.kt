package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TableRestaurant
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.firebase.onGoogleSignInClicked
import com.example.ui.components.LanguageSwitchPill
import com.example.ui.components.PitaquiBrandLogo
import com.example.ui.layout.LocalWindowSizeClass
import com.example.ui.theme.LocalPitaquiColors
import com.example.util.AppLanguage
import com.example.util.tr

data class AuthSubmission(
    val fullName: String,
    val phone: String,
    val location: String,
    val asPartner: Boolean,
    val isSignUp: Boolean,
    val consentAccepted: Boolean
)

@Composable
fun AuthScreen(
    initialRegisterMode: Boolean = false,
    initialPartnerMode: Boolean = false,
    isAlreadySignedIn: Boolean = false,
    currentDisplayName: String = "",
    onSelectLanguage: (AppLanguage) -> Unit,
    onBack: () -> Unit,
    onOpenLegal: () -> Unit,
    onAuthCompleted: (AuthSubmission) -> Unit,
    onContinueAlreadySignedInAsPartner: () -> Unit,
    onGuestContinue: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val extra = LocalPitaquiColors.current
    val windowSize = LocalWindowSizeClass.current

    var isPartner by remember(initialPartnerMode) { mutableStateOf(initialPartnerMode) }
    var isSignUp by remember(initialRegisterMode, initialPartnerMode) {
        mutableStateOf(initialRegisterMode || initialPartnerMode)
    }
    var fullName by remember { mutableStateOf(currentDisplayName) }
    var phone by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var consentChecked by remember { mutableStateOf(true) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val heroImage = if (isPartner) R.drawable.img_churrasco_lounge else R.drawable.img_hero_luanda_dining
    val accentColor by animateColorAsState(
        targetValue = if (isPartner) Color(0xFF1F2937) else MaterialTheme.colorScheme.primary,
        label = "authAccent"
    )

    val formPanelContent: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
                // Role Switcher: Diner vs Restaurant Partner
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AccountTypePill(
                            label = tr("Diner", "Cliente", "Client"),
                            icon = Icons.Filled.Restaurant,
                            selected = !isPartner,
                            onClick = { isPartner = false; errorMsg = null },
                            modifier = Modifier.weight(1f).testTag("auth_role_diner_tab")
                        )
                        AccountTypePill(
                            label = tr("Restaurant Partner", "Parceiro Restaurante", "Restaurant"),
                            icon = Icons.Filled.Storefront,
                            selected = isPartner,
                            onClick = { isPartner = true; isSignUp = true; errorMsg = null },
                            modifier = Modifier.weight(1.25f).testTag("auth_role_partner_tab")
                        )
                    }
                }

                // Sign In / Sign Up Mode Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ModeSegment(
                        text = tr("Sign In", "Entrar", "Connexion"),
                        selected = !isSignUp,
                        accent = accentColor,
                        onClick = { isSignUp = false; errorMsg = null },
                        modifier = Modifier.weight(1f).testTag("auth_mode_signin_tab")
                    )
                    ModeSegment(
                        text = tr("Create Account", "Criar Conta", "Créer un compte"),
                        selected = isSignUp,
                        accent = accentColor,
                        onClick = { isSignUp = true; errorMsg = null },
                        modifier = Modifier.weight(1f).testTag("auth_mode_signup_tab")
                    )
                }

                // Restaurant Partner Value Props Card
                AnimatedVisibility(
                    visible = isPartner,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = tr(
                                    "What you unlock after onboarding",
                                    "O que desbloqueia após o onboarding",
                                    "Ce que vous débloquez après l'inscription"
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            PartnerBenefitRow(
                                icon = Icons.Filled.Storefront,
                                text = tr(
                                    "5 premium storefront themes, custom colors & live promo banner",
                                    "5 temas premium, cores personalizadas e banner promocional",
                                    "5 thèmes premium, couleurs personnalisées et bannière promo"
                                )
                            )
                            PartnerBenefitRow(
                                icon = Icons.Filled.TableRestaurant,
                                text = tr(
                                    "Real-time table bookings & instant order/payment confirmation",
                                    "Reservas em tempo real e confirmação de pedidos/pagamentos",
                                    "Réservations en direct et validation commandes/paiements"
                                )
                            )
                            PartnerBenefitRow(
                                icon = Icons.Filled.DeliveryDining,
                                text = tr(
                                    "Live GPS courier dispatch & full analytics command dashboard",
                                    "Rastreamento GPS ao vivo e painel completo de analytics",
                                    "Suivi livreur GPS en direct et tableau de bord analytique"
                                )
                            )
                        }
                    }
                }

                // Optional Sign-Up Profile Fields (saved immediately after Google Sign-In)
                AnimatedVisibility(
                    visible = isSignUp && !(isAlreadySignedIn && isPartner),
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            label = {
                                Text(
                                    if (isPartner) tr("Owner / Manager name (optional)", "Nome do proprietário / gestor", "Nom du gérant (optionnel)")
                                    else tr("Full name (optional)", "Nome completo (opcional)", "Nom complet (optionnel)")
                                )
                            },
                            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("auth_name_input")
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it },
                                label = { Text(tr("Phone (optional)", "Telefone", "Téléphone")) },
                                leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).testTag("auth_phone_input")
                            )
                            OutlinedTextField(
                                value = city,
                                onValueChange = { city = it },
                                label = { Text(tr("City / Area", "Cidade / Bairro", "Ville / Quartier")) },
                                leadingIcon = { Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).testTag("auth_city_input")
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = consentChecked,
                                onCheckedChange = { consentChecked = it },
                                modifier = Modifier.testTag("auth_consent_checkbox")
                            )
                            Text(
                                text = tr("I accept the ", "Aceito os ", "J'accepte les "),
                                style = MaterialTheme.typography.bodySmall,
                                color = extra.mutedText
                            )
                            Text(
                                text = tr("Terms & Privacy Policy", "Termos e Privacidade", "Conditions & Confidentialité"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clickable { onOpenLegal() }
                                    .padding(vertical = 12.dp)
                            )
                        }
                    }
                }

                // Error feedback
                if (errorMsg != null) {
                    Surface(
                        color = extra.dangerSoft,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMsg.orEmpty(),
                            color = extra.danger,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                // Primary CTA
                if (isAlreadySignedIn && isPartner) {
                    Button(
                        onClick = onContinueAlreadySignedInAsPartner,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("auth_launch_partner_onboarding_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1F2937))
                    ) {
                        Text(
                            text = tr("Start Restaurant Onboarding", "Iniciar Onboarding do Restaurante", "Démarrer l'inscription restaurant"),
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color.White)
                    }
                } else {
                    Button(
                        onClick = {
                            if (isSignUp && !consentChecked) {
                                errorMsg = "Please accept the Terms & Privacy Policy / Termos / Conditions."
                                return@Button
                            }
                            isLoading = true
                            errorMsg = null
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthCompleted(
                                        AuthSubmission(
                                            fullName = fullName.trim(),
                                            phone = phone.trim(),
                                            location = city.trim(),
                                            asPartner = isPartner,
                                            isSignUp = isSignUp,
                                            consentAccepted = consentChecked
                                        )
                                    )
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMsg = msg
                                },
                                onAuthCancelled = {
                                    isLoading = false
                                }
                            )
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("google_sign_in_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.VerifiedUser,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = when {
                                    isPartner && isSignUp -> tr("Continue with Google as Partner", "Continuar com Google (Parceiro)", "Continuer avec Google (Partenaire)")
                                    isPartner -> tr("Partner Sign In with Google", "Acesso Parceiro com Google", "Connexion Partenaire Google")
                                    isSignUp -> tr("Create Account with Google", "Criar Conta com Google", "Créer un compte avec Google")
                                    else -> tr("Continue with Google", "Continuar com Google", "Continuer avec Google")
                                },
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                // Switcher helper
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isSignUp) {
                            tr("Already have an account?", "Já tem uma conta?", "Vous avez déjà un compte ?")
                        } else {
                            tr("New to PITAQUI?", "Novo na PITAQUI?", "Nouveau sur PITAQUI ?")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = extra.mutedText
                    )
                    TextButton(
                        onClick = { isSignUp = !isSignUp; errorMsg = null },
                        modifier = Modifier.testTag("auth_toggle_mode_btn")
                    ) {
                        Text(
                            text = if (isSignUp) tr("Sign In", "Entrar", "Connexion") else tr("Create Account", "Criar Conta", "Créer un compte"),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (!isPartner) {
                    OutlinedButton(
                        onClick = onGuestContinue,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("auth_guest_btn"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, extra.cardBorder)
                    ) {
                        Text(tr("Explore as guest first", "Explorar como visitante", "Explorer en invité"))
                    }
                }

                // Trust & security note
                Surface(
                    color = extra.infoSoft,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Security,
                            contentDescription = null,
                            tint = extra.info,
                            modifier = Modifier.size(18.dp).padding(top = 2.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (isPartner) {
                                    tr("Verified Partner Protection", "Protecção de Parceiro Verificado", "Protection Partenaire Vérifié")
                                } else {
                                    tr("Passwordless Google Security", "Segurança Google sem palavra-passe", "Sécurité Google sans mot de passe")
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = extra.info,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isPartner) {
                                    tr(
                                        "Your storefront draft opens immediately. Admin verification is required before going live to public diners.",
                                        "O rascunho da sua loja abre de imediato. A verificação Admin é necessária antes da publicação pública.",
                                        "Votre brouillon de vitrine s'ouvre immédiatement. Une validation Admin est requise avant la mise en ligne."
                                    )
                                } else {
                                    tr(
                                        "Accounts are protected with verified Google Sign-In and server-enforced access control — no passwords stored on your device.",
                                        "As contas são protegidas por Google Sign-In verificado e controlo de acesso no servidor — sem palavras-passe no dispositivo.",
                                        "Les comptes sont protégés par Google Sign-In et un contrôle d'accès côté serveur — aucun mot de passe stocké localement."
                                    )
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = extra.info
                            )
                        }
                }
            }
        }
    }

    if (windowSize.isWide) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Left Editorial Hero Pane
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Crossfade(targetState = heroImage, label = "authHeroWide") { res ->
                    Image(
                        painter = painterResource(res),
                        contentDescription = if (isPartner) "Restaurant partner kitchen" else "Dining experience",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.55f),
                                    Color.Black.copy(alpha = 0.25f),
                                    Color.Black.copy(alpha = 0.88f)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(color = Color.Black.copy(alpha = 0.42f), shape = CircleShape) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("auth_back_btn")) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White
                            )
                        }
                    }
                    PitaquiBrandLogo(darkText = false, compact = true)
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 32.dp, vertical = 40.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = if (isPartner) Color(0xFFF59E0B) else MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(99.dp)
                    ) {
                        Text(
                            text = if (isPartner) {
                                tr("PITAQUI FOR RESTAURANTS", "PITAQUI PARA RESTAURANTES", "PITAQUI POUR RESTAURANTS")
                            } else {
                                tr("WELCOME TO PITAQUI", "BEM-VINDO À PITAQUI", "BIENVENUE SUR PITAQUI")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isPartner) Color(0xFF171717) else Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                    Text(
                        text = when {
                            isPartner && isSignUp -> tr("Launch your restaurant storefront", "Lance a loja do seu restaurante", "Lancez votre vitrine restaurant")
                            isPartner -> tr("Partner sign in", "Acesso de parceiro", "Connexion partenaire")
                            isSignUp -> tr("Create your diner account", "Crie a sua conta", "Créez votre compte")
                            else -> tr("Sign in to your table", "Entrar na sua conta", "Connectez-vous")
                        },
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (isPartner) {
                            tr(
                                "Design your branded menu, accept orders, manage bookings & track live deliveries.",
                                "Personalize o menu, aceite pedidos, gira reservas e acompanhe entregas ao vivo.",
                                "Créez votre menu, acceptez les commandes, gérez les réservations et livraisons en direct."
                            )
                        } else {
                            tr(
                                "Sync your bookings, orders, live delivery tracking, and favorites across devices.",
                                "Sincronize reservas, pedidos, acompanhamento ao vivo e favoritos entre dispositivos.",
                                "Synchronisez réservations, commandes, suivi de livraison et favoris."
                            )
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
            }

            // Right Centered Scrollable Form Pane
            Column(
                modifier = Modifier
                    .weight(1.05f)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.background)
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    LanguageSwitchPill(onSelectLanguage = onSelectLanguage, darkSurface = false)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 520.dp)
                    ) {
                        formPanelContent()
                    }
                }
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(255.dp)
            ) {
                Crossfade(targetState = heroImage, label = "authHero") { res ->
                    Image(
                        painter = painterResource(res),
                        contentDescription = if (isPartner) "Restaurant partner kitchen" else "Dining experience",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.58f),
                                    Color.Black.copy(alpha = 0.30f),
                                    Color.Black.copy(alpha = 0.85f)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.42f),
                        shape = CircleShape
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("auth_back_btn")) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White
                            )
                        }
                    }
                    PitaquiBrandLogo(darkText = false, compact = true)
                    LanguageSwitchPill(onSelectLanguage = onSelectLanguage, darkSurface = true)
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = if (isPartner) Color(0xFFF59E0B) else MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(99.dp)
                    ) {
                        Text(
                            text = if (isPartner) {
                                tr("PITAQUI FOR RESTAURANTS", "PITAQUI PARA RESTAURANTES", "PITAQUI POUR RESTAURANTS")
                            } else {
                                tr("WELCOME TO PITAQUI", "BEM-VINDO À PITAQUI", "BIENVENUE SUR PITAQUI")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isPartner) Color(0xFF171717) else Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = when {
                            isPartner && isSignUp -> tr("Launch your restaurant storefront", "Lance a loja do seu restaurante", "Lancez votre vitrine restaurant")
                            isPartner -> tr("Partner sign in", "Acesso de parceiro", "Connexion partenaire")
                            isSignUp -> tr("Create your diner account", "Crie a sua conta", "Créez votre compte")
                            else -> tr("Sign in to your table", "Entrar na sua conta", "Connectez-vous")
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (isPartner) {
                            tr(
                                "Design your branded menu, accept orders, manage bookings & track live deliveries.",
                                "Personalize o menu, aceite pedidos, gira reservas e acompanhe entregas ao vivo.",
                                "Créez votre menu, acceptez les commandes, gérez les réservations et livraisons en direct."
                            )
                        } else {
                            tr(
                                "Sync your bookings, orders, live delivery tracking, and favorites across devices.",
                                "Sincronize reservas, pedidos, acompanhamento ao vivo e favoritos entre dispositivos.",
                                "Synchronisez réservations, commandes, suivi de livraison et favoris."
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = (-22).dp),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MaterialTheme.colorScheme.background,
                tonalElevation = 2.dp
            ) {
                formPanelContent()
            }
        }
    }
}

@Composable
private fun AccountTypePill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        shadowElevation = if (selected) 2.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else LocalPitaquiColors.current.mutedText,
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onSurface else LocalPitaquiColors.current.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ModeSegment(
    text: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accent.copy(alpha = 0.12f) else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, accent.copy(alpha = 0.45f)) else null
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) accent else LocalPitaquiColors.current.mutedText
            )
        }
    }
}

@Composable
private fun PartnerBenefitRow(icon: ImageVector, text: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = Color(0xFFF59E0B).copy(alpha = 0.16f),
            shape = CircleShape,
            modifier = Modifier.size(30.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(16.dp))
            }
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = LocalPitaquiColors.current.success, modifier = Modifier.size(16.dp))
    }
}
