package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DocumentsReviewStatus
import com.example.data.model.PARTNER_CONTRACT_VERSION
import com.example.data.model.PartnerDocType
import com.example.data.model.PaymentMethod
import com.example.data.model.RestaurantCategories
import com.example.data.model.RestaurantEntity
import com.example.data.model.StorefrontTheme
import com.example.data.model.SubmittedPartnerDocument
import com.example.data.model.UserProfile
import com.example.data.model.encodePartnerDocs
import com.example.data.model.hasAllRequiredDocuments
import com.example.data.model.parseHexColor
import com.example.location.fetchCurrentCoordinates
import com.example.location.hasLocationPermission
import com.example.ui.components.PartnerContractSection
import com.example.ui.components.formatKz
import com.example.ui.layout.LocalWindowSizeClass
import com.example.ui.theme.LocalPitaquiColors
import com.example.util.tr
import kotlinx.coroutines.launch

private val partnerAccentPalette = listOf(
    "#FF6B2C", "#D4AF37", "#0284C7", "#16A34A", "#9333EA", "#BE123C", "#1F2937"
)

private val priceBands = listOf("$", "$$", "$$$", "$$$$")

@Composable
fun RestaurantOnboardingScreen(
    profile: UserProfile,
    onBack: () -> Unit,
    onLaunchStorefront: (RestaurantEntity, (Result<Long>) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extra = LocalPitaquiColors.current
    val windowSize = LocalWindowSizeClass.current

    var step by remember { mutableIntStateOf(0) }
    val totalSteps = 5

    // Step 1: Brand Identity
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(RestaurantCategories.all.first()) }
    var tagline by remember { mutableStateOf("") }
    var ownerName by remember { mutableStateOf(profile.fullName.takeIf { !profile.isGuest }.orEmpty()) }
    var phone by remember { mutableStateOf(profile.phone) }
    var email by remember { mutableStateOf(profile.email) }
    var nif by remember { mutableStateOf("") }

    // Step 2: Location & Hours
    var neighborhood by remember { mutableStateOf(profile.preferredLocation.takeIf { !it.startsWith("Definir") }.orEmpty()) }
    var address by remember { mutableStateOf("") }
    var openingHours by remember { mutableStateOf("11:00 — 23:00") }
    var bestTimeToVisit by remember { mutableStateOf("12:30 — 14:30") }
    var capacity by remember { mutableStateOf("40") }
    var priceBand by remember { mutableStateOf("$$") }
    var isTouristFriendly by remember { mutableStateOf(true) }
    var spokenLanguages by remember { mutableStateOf(setOf("EN", "PT")) }
    var lat by remember { mutableStateOf(0.0) }
    var lng by remember { mutableStateOf(0.0) }
    var hasGpsPin by remember { mutableStateOf(false) }

    // Step 3: Storefront Design
    var selectedTheme by remember { mutableStateOf(StorefrontTheme.LUXURY_DARK) }
    var accentHex by remember { mutableStateOf(StorefrontTheme.LUXURY_DARK.defaultAccentHex) }
    var announcement by remember { mutableStateOf("") }

    // Step 4: Delivery & Payments
    var acceptsDelivery by remember { mutableStateOf(true) }
    var acceptsPickup by remember { mutableStateOf(true) }
    var deliveryFee by remember { mutableStateOf("45") }
    var minOrder by remember { mutableStateOf("120") }
    var etaMinutes by remember { mutableStateOf("35") }
    var selectedMethods by remember {
        mutableStateOf(setOf(PaymentMethod.PAYFAST, PaymentMethod.MPESA, PaymentMethod.CARD, PaymentMethod.CASH))
    }
    var paymentHint by remember { mutableStateOf("") }

    // Step 5: Mandatory Partner Contract & Compliance Documents
    var contractAccepted by remember { mutableStateOf(false) }
    var submittedDocs by remember { mutableStateOf<List<SubmittedPartnerDocument>>(emptyList()) }

    var isSubmitting by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val progress by animateFloatAsState(
        targetValue = (step + 1).toFloat() / totalSteps.toFloat(),
        label = "onboardProgress"
    )

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.any { it }) {
            scope.launch {
                val coords = fetchCurrentCoordinates(context)
                if (coords != null) {
                    lat = coords.latitude
                    lng = coords.longitude
                    hasGpsPin = true
                }
            }
        }
    }

    BackHandler {
        if (step > 0) step -= 1 else onBack()
    }

    val previewAccent = parseHexColor(accentHex, Color(0xFFFF6B2C))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Premium Editorial Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF111827), Color(0xFF1F2937), previewAccent.copy(alpha = 0.72f))
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = windowSize.formMaxWidth),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { if (step > 0) step -= 1 else onBack() },
                        modifier = Modifier.testTag("partner_onboard_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Back", "Voltar", "Retour"), tint = Color.White)
                    }
                    Surface(
                        color = Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(99.dp)
                    ) {
                        Text(
                            text = tr("Step ${step + 1} of $totalSteps", "Passo ${step + 1} de $totalSteps", "Étape ${step + 1} sur $totalSteps"),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                    Spacer(Modifier.width(48.dp))
                }
                Column(modifier = Modifier.padding(horizontal = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = when (step) {
                            0 -> tr("Brand Identity", "Identidade da Marca", "Identité de la marque")
                            1 -> tr("Location, Hours & Tourists", "Localização, Horários e Turistas", "Lieu, Horaires & Touristes")
                            2 -> tr("Design Your Storefront", "Desenhe a sua Vitrine", "Design de votre vitrine")
                            3 -> tr("Payments & Delivery", "Pagamentos e Entrega", "Paiements & Livraison")
                            else -> tr("Partner Contract & Documents", "Contrato e Documentos", "Contrat & Documents")
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = when (step) {
                            0 -> tr(
                                "Tell diners who you are and how to reach your venue.",
                                "Mostre aos clientes quem é e como contactar o seu espaço.",
                                "Présentez votre restaurant et vos coordonnées aux clients."
                            )
                            1 -> tr(
                                "Set your address, hours, spoken languages, and GPS pin.",
                                "Defina morada, horários, idiomas falados e pin GPS.",
                                "Définissez votre adresse, horaires, langues et position GPS."
                            )
                            2 -> tr(
                                "Pick a signature theme with live preview before publishing.",
                                "Escolha um tema exclusivo com pré-visualização ao vivo.",
                                "Choisissez un thème avec aperçu en direct avant publication."
                            )
                            3 -> tr(
                                "Configure delivery, pickup, and accepted payment options.",
                                "Configure entregas, levantamento e métodos de pagamento.",
                                "Configurez la livraison, le retrait et les paiements."
                            )
                            else -> tr(
                                "Acknowledge the Partner Contract and upload all 5 required documents for Admin review.",
                                "Aceite o Contrato de Parceiro e anexe os 5 documentos obrigatórios para revisão.",
                                "Acceptez le contrat partenaire et joignez les 5 documents requis."
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .height(6.dp)
                        .clip(RoundedCornerShape(99.dp)),
                    color = previewAccent,
                    trackColor = Color.White.copy(alpha = 0.22f)
                )
            }
        }

        // Animated Step Content
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = windowSize.formMaxWidth)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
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

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    if (targetState > initialState) {
                        (slideInHorizontally { it / 3 } + fadeIn()) togetherWith
                            (slideOutHorizontally { -it / 3 } + fadeOut())
                    } else {
                        (slideInHorizontally { -it / 3 } + fadeIn()) togetherWith
                            (slideOutHorizontally { it / 3 } + fadeOut())
                    }
                },
                label = "onboardStep"
            ) { currentStep ->
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    when (currentStep) {
                        0 -> {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it; errorMsg = null },
                                label = { Text(tr("Restaurant name *", "Nome do restaurante *", "Nom du restaurant *")) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("onboard_name_input")
                            )
                            Text(tr("Cuisine category", "Categoria gastronómica", "Catégorie culinaire"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(RestaurantCategories.all) { cat ->
                                    FilterChip(
                                        selected = category == cat,
                                        onClick = { category = cat },
                                        label = { Text(localizeCategory(cat)) }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = tagline,
                                onValueChange = { tagline = it.take(140) },
                                label = { Text(tr("Storefront tagline", "Slogan da vitrine", "Slogan de la vitrine")) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = ownerName,
                                onValueChange = { ownerName = it },
                                label = { Text(tr("Owner / Manager full name *", "Nome do proprietário / gerente *", "Nom complet du responsable *")) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("onboard_owner_input")
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = phone,
                                    onValueChange = { phone = it; errorMsg = null },
                                    label = { Text(tr("Business phone *", "Telefone *", "Téléphone pro *")) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f).testTag("onboard_phone_input")
                                )
                                OutlinedTextField(
                                    value = nif,
                                    onValueChange = { nif = it },
                                    label = { Text(tr("Tax ID (SARS / CIPC / NUIT)", "NUIT / SARS / CIPC", "N° fiscal (SARS / NUIT)")) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(0.8f)
                                )
                            }
                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it; errorMsg = null },
                                label = { Text(tr("Business email *", "Email comercial *", "E-mail pro *")) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("onboard_email_input")
                            )
                        }

                        1 -> {
                            OutlinedTextField(
                                value = neighborhood,
                                onValueChange = { neighborhood = it; errorMsg = null },
                                label = { Text(tr("City / Neighborhood *", "Cidade / Bairro *", "Ville / Quartier *")) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("onboard_neighborhood_input")
                            )
                            OutlinedTextField(
                                value = address,
                                onValueChange = { address = it },
                                label = { Text(tr("Full street address", "Morada completa", "Adresse complète")) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = openingHours,
                                    onValueChange = { openingHours = it },
                                    label = { Text(tr("Opening hours", "Horário", "Horaires")) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1.3f)
                                )
                                OutlinedTextField(
                                    value = capacity,
                                    onValueChange = { capacity = it.filter { ch -> ch.isDigit() } },
                                    label = { Text(tr("Seats", "Lugares", "Places")) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(0.7f)
                                )
                            }
                            Text(tr("Price range", "Faixa de preço", "Gamme de prix"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                priceBands.forEach { band ->
                                    FilterChip(
                                        selected = priceBand == band,
                                        onClick = { priceBand = band },
                                        label = { Text(band, fontWeight = FontWeight.Bold) }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = bestTimeToVisit,
                                onValueChange = { bestTimeToVisit = it },
                                label = { Text(tr("Best time to visit (optional)", "Melhor horário para visitar (opcional)", "Meilleur moment (optionnel)")) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, extra.cardBorder),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(tr("Tourist-friendly venue", "Espaço preparado para turistas", "Adapté aux touristes"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Switch(checked = isTouristFriendly, onCheckedChange = { isTouristFriendly = it })
                                    }
                                    Text(tr("Languages spoken by staff", "Idiomas falados pela equipa", "Langues parlées"), style = MaterialTheme.typography.labelSmall, color = extra.mutedText)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf("PT", "EN", "FR", "ES").forEach { code ->
                                            val sel = code in spokenLanguages
                                            FilterChip(
                                                selected = sel,
                                                onClick = {
                                                    spokenLanguages = if (sel && spokenLanguages.size > 1) spokenLanguages - code else spokenLanguages + code
                                                },
                                                label = { Text(code) }
                                            )
                                        }
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    if (hasLocationPermission(context)) {
                                        scope.launch {
                                            val coords = fetchCurrentCoordinates(context)
                                            if (coords != null) {
                                                lat = coords.latitude
                                                lng = coords.longitude
                                                hasGpsPin = true
                                            }
                                        }
                                    } else {
                                        locationLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(50.dp)
                            ) {
                                Icon(
                                    imageVector = if (hasGpsPin) Icons.Filled.CheckCircle else Icons.Filled.MyLocation,
                                    contentDescription = null,
                                    tint = if (hasGpsPin) extra.success else MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (hasGpsPin) tr("GPS pinned (${"%.4f".format(lat)}, ${"%.4f".format(lng)})", "GPS fixado (${"%.4f".format(lat)}, ${"%.4f".format(lng)})", "GPS fixé (${"%.4f".format(lat)}, ${"%.4f".format(lng)})")
                                    else tr("Pin restaurant GPS location (optional)", "Fixar GPS do restaurante (opcional)", "Épingler la position GPS (optionnel)")
                                )
                            }
                        }

                        2 -> {
                            // Live Mini Storefront Preview
                            MiniStorefrontPreview(
                                name = name.ifBlank { tr("Your Restaurant Name", "Nome do Restaurante", "Nom du restaurant") },
                                category = localizeCategory(category),
                                tagline = tagline.ifBlank { tr("Fresh flavors, crafted daily", "Sabores frescos todos os dias", "Saveurs fraîches au quotidien") },
                                announcement = announcement,
                                theme = selectedTheme,
                                accent = previewAccent,
                                etaMinutes = etaMinutes.toIntOrNull() ?: 35,
                                acceptsDelivery = acceptsDelivery
                            )

                            Text(tr("Choose a storefront theme", "Escolha um tema para a vitrine", "Choisissez un thème de vitrine"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(StorefrontTheme.entries) { theme ->
                                    val themeAccent = parseHexColor(theme.defaultAccentHex, Color(0xFFFF6B2C))
                                    val selected = selectedTheme == theme
                                    Surface(
                                        modifier = Modifier
                                            .width(132.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                selectedTheme = theme
                                                accentHex = theme.defaultAccentHex
                                            },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) themeAccent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) themeAccent else extra.cardBorder
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(themeAccent)
                                            )
                                            Text(theme.displayName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                                            Text(theme.description, style = MaterialTheme.typography.labelSmall, color = extra.mutedText, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }

                            Text(tr("Brand accent color", "Cor de destaque da marca", "Couleur d'accentuation"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(partnerAccentPalette) { hex ->
                                    val c = parseHexColor(hex, Color(0xFFFF6B2C))
                                    val isSel = accentHex.equals(hex, ignoreCase = true)
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(c)
                                            .border(
                                                width = if (isSel) 3.dp else 1.dp,
                                                color = if (isSel) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.5f),
                                                shape = CircleShape
                                            )
                                            .clickable { accentHex = hex },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSel) {
                                            Icon(Icons.Filled.Check, contentDescription = tr("Selected", "Seleccionado", "Sélectionné"), tint = Color.White, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = announcement,
                                onValueChange = { announcement = it.take(200) },
                                label = { Text(tr("Live storefront announcement (optional)", "Anúncio em destaque (opcional)", "Annonce en direct (optionnel)")) },
                                placeholder = { Text(tr("e.g. Free delivery on orders above R250!", "ex: Entrega grátis acima de 1.000 MT!", "ex : Livraison offerte dès R250 !")) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        3 -> {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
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
                                        Text(tr("Accept Delivery Orders", "Aceitar Pedidos de Entrega", "Accepter les livraisons"), style = MaterialTheme.typography.titleSmall)
                                        Switch(checked = acceptsDelivery, onCheckedChange = { acceptsDelivery = it })
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(tr("Accept Pickup / Takeaway", "Aceitar Levantamento", "Accepter à emporter"), style = MaterialTheme.typography.titleSmall)
                                        Switch(checked = acceptsPickup, onCheckedChange = { acceptsPickup = it })
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = deliveryFee,
                                    onValueChange = { deliveryFee = it.filter { c -> c.isDigit() } },
                                    label = { Text(tr("Fee", "Taxa", "Frais")) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = minOrder,
                                    onValueChange = { minOrder = it.filter { c -> c.isDigit() } },
                                    label = { Text(tr("Min order", "Mínimo", "Minimum")) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = etaMinutes,
                                    onValueChange = { etaMinutes = it.filter { c -> c.isDigit() } },
                                    label = { Text(tr("ETA min", "Tempo min", "Délai min")) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(0.9f)
                                )
                            }

                            Text(tr("Accepted payment methods", "Métodos de pagamento aceites", "Moyens de paiement acceptés"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(PaymentMethod.entries) { method ->
                                    val selected = method in selectedMethods
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            selectedMethods = if (selected && selectedMethods.size > 1) {
                                                selectedMethods - method
                                            } else {
                                                selectedMethods + method
                                            }
                                        },
                                        label = { Text(method.label) }
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = paymentHint,
                                onValueChange = { paymentHint = it.take(160) },
                                label = { Text(tr("Public payment instructions (optional)", "Instruções de pagamento (opcional)", "Instructions de paiement (optionnel)")) },
                                placeholder = { Text(tr("e.g. FNB EFT / PayFast ID or M-Pesa +258...", "ex: M-Pesa +258..., e-Mola ou NIB", "ex : EFT SA, M-Pesa +258 ou NIB")) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        else -> {
                            PartnerContractSection(
                                contractAccepted = contractAccepted,
                                onToggleAccepted = { contractAccepted = it; errorMsg = null },
                                submittedDocs = submittedDocs,
                                onAttachDocument = { newDoc ->
                                    submittedDocs = submittedDocs.filterNot { it.type == newDoc.type } + newDoc
                                    errorMsg = null
                                },
                                onRemoveDocument = { docType ->
                                    submittedDocs = submittedDocs.filterNot { it.type == docType }
                                }
                            )

                            // Ready to Submit Summary Card
                            Surface(
                                color = previewAccent.copy(alpha = 0.1f),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, previewAccent.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Filled.Storefront, contentDescription = null, tint = previewAccent)
                                        Text(
                                            text = tr(
                                                "Ready for review: ${name.ifBlank { "Your Storefront" }}",
                                                "Pronto para revisão: ${name.ifBlank { "A sua Vitrine" }}",
                                                "Prêt pour révision : ${name.ifBlank { "Votre Vitrine" }}"
                                            ),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = tr(
                                            "Your storefront will stay pending until PITAQUI Admin approves your signed contract and 5 documents.",
                                            "A vitrine ficará em revisão até a Administração PITAQUI aprovar o contrato e os 5 documentos.",
                                            "Votre vitrine restera en attente jusqu'à la validation du contrat et des 5 documents."
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = extra.mutedText
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }
        }

        // Bottom Navigation Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = windowSize.formMaxWidth)
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                if (step > 0) {
                    OutlinedButton(
                        onClick = { step -= 1; errorMsg = null },
                        enabled = !isSubmitting,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(0.45f).height(52.dp)
                    ) {
                        Text(tr("Back", "Voltar", "Retour"))
                    }
                }
                val step0Err = tr(
                    "Please complete restaurant name, owner name, phone, and email.",
                    "Preencha o nome do restaurante, proprietário, telefone e email.",
                    "Veuillez renseigner le nom du restaurant, du responsable, le téléphone et l'e-mail."
                )
                val step1Err = tr(
                    "Please enter your city or neighborhood.",
                    "Indique a sua cidade ou bairro.",
                    "Veuillez indiquer votre ville ou quartier."
                )
                val contractErr = tr(
                    "Please accept the Partner Contract and upload all 5 required documents before submitting.",
                    "Aceite o Contrato de Parceiro e envie os 5 documentos obrigatórios antes de submeter.",
                    "Veuillez accepter le contrat et joindre les 5 documents requis avant de soumettre."
                )
                val launchErr = tr(
                    "Could not launch storefront.",
                    "Não foi possível lançar a vitrine.",
                    "Impossible de lancer la vitrine."
                )
                Button(
                    onClick = {
                        errorMsg = null
                        when (step) {
                            0 -> {
                                if (name.isBlank() || ownerName.isBlank() || phone.isBlank() || email.isBlank()) {
                                    errorMsg = step0Err
                                } else {
                                    step = 1
                                }
                            }
                            1 -> {
                                if (neighborhood.isBlank()) {
                                    errorMsg = step1Err
                                } else {
                                    step = 2
                                }
                            }
                            2 -> step = 3
                            3 -> step = 4
                            else -> {
                                if (!contractAccepted || !hasAllRequiredDocuments(submittedDocs)) {
                                    errorMsg = contractErr
                                    return@Button
                                }
                                isSubmitting = true
                                val cleanNeighborhood = neighborhood.trim()
                                val draft = RestaurantEntity(
                                    name = name.trim(),
                                    ownerName = ownerName.trim(),
                                    phone = phone.trim(),
                                    email = email.trim(),
                                    nif = nif.trim(),
                                    municipality = cleanNeighborhood,
                                    neighborhood = cleanNeighborhood,
                                    address = address.trim().ifBlank { cleanNeighborhood },
                                    latitude = lat,
                                    longitude = lng,
                                    distanceKm = 0.0,
                                    category = category,
                                    specialty = tagline.trim(),
                                    description = tagline.trim(),
                                    openingHours = openingHours.trim().ifBlank { "11:00 — 23:00" },
                                    priceBand = priceBand,
                                    avgPriceKz = minOrder.toIntOrNull() ?: 0,
                                    rating = 0.0,
                                    reviewCount = 0,
                                    isOpen = true,
                                    isApproved = false,
                                    imageKey = "churrasco_lounge",
                                    capacity = capacity.toIntOrNull()?.coerceIn(1, 2000) ?: 40,
                                    storefrontTheme = selectedTheme.name,
                                    tagline = tagline.trim(),
                                    announcement = announcement.trim(),
                                    brandColorHex = accentHex,
                                    acceptsDelivery = acceptsDelivery,
                                    acceptsPickup = acceptsPickup,
                                    deliveryFeeKz = deliveryFee.toIntOrNull()?.coerceIn(0, 500000) ?: 0,
                                    minOrderKz = minOrder.toIntOrNull()?.coerceIn(0, 5000000) ?: 0,
                                    etaMinutes = etaMinutes.toIntOrNull()?.coerceIn(5, 240) ?: 35,
                                    paymentMethodsCsv = selectedMethods.joinToString(",") { it.name },
                                    paymentAccountHint = paymentHint.trim(),
                                    bestTimeToVisit = bestTimeToVisit.trim(),
                                    isTouristFriendly = isTouristFriendly,
                                    languagesSpokenCsv = spokenLanguages.joinToString(","),
                                    contractAccepted = true,
                                    contractVersion = PARTNER_CONTRACT_VERSION,
                                    contractAcceptedAtMs = System.currentTimeMillis(),
                                    documentsStatus = DocumentsReviewStatus.PENDING_REVIEW.name,
                                    submittedDocsJson = encodePartnerDocs(submittedDocs)
                                )
                                onLaunchStorefront(draft) { result ->
                                    isSubmitting = false
                                    result.onFailure { err ->
                                        errorMsg = err.message ?: launchErr
                                    }
                                }
                            }
                        }
                    },
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = previewAccent),
                    modifier = Modifier
                        .weight(if (step > 0) 0.55f else 1f)
                        .height(52.dp)
                        .testTag("partner_onboard_next_btn")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else if (step < totalSteps - 1) {
                        Text(tr("Continue", "Continuar", "Continuer"), color = Color.White, style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    } else {
                        Icon(Icons.Filled.RocketLaunch, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(tr("Submit for Review", "Enviar para Revisão", "Soumettre"), color = Color.White, style = MaterialTheme.typography.labelLarge)
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun MiniStorefrontPreview(
    name: String,
    category: String,
    tagline: String,
    announcement: String,
    theme: StorefrontTheme,
    accent: Color,
    etaMinutes: Int,
    acceptsDelivery: Boolean
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
        shadowElevation = 4.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        when (theme) {
                            StorefrontTheme.LUXURY_DARK -> listOf(Color(0xFF0F172A), Color(0xFF1E293B), accent.copy(alpha = 0.5f))
                            StorefrontTheme.COASTAL -> listOf(Color(0xFF0C4A6E), Color(0xFF0369A1), accent.copy(alpha = 0.65f))
                            StorefrontTheme.EDITORIAL -> listOf(Color(0xFF1C1917), Color(0xFF44403C), accent.copy(alpha = 0.5f))
                            StorefrontTheme.BISTRO_GOLD -> listOf(Color(0xFF292524), Color(0xFF78350F), accent.copy(alpha = 0.65f))
                            StorefrontTheme.CLASSIC -> listOf(Color(0xFF171717), accent.copy(alpha = 0.85f))
                        }
                    )
                )
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(color = accent, shape = RoundedCornerShape(99.dp)) {
                        Text(
                            text = tr(
                                "LIVE PREVIEW • ${theme.displayName.uppercase()}",
                                "PRÉ-VISUALIZAÇÃO • ${theme.displayName.uppercase()}",
                                "APERÇU EN DIRECT • ${theme.displayName.uppercase()}"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(color = Color.White.copy(alpha = 0.16f), shape = RoundedCornerShape(99.dp)) {
                        Text(
                            text = category,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = tagline,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.86f),
                    maxLines = 2
                )
                if (announcement.isNotBlank()) {
                    Surface(
                        color = accent.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = announcement,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (acceptsDelivery) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Filled.DeliveryDining, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Text(tr("Delivery", "Entrega", "Livraison"), style = MaterialTheme.typography.labelSmall, color = Color.White)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.Schedule, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Text("$etaMinutes min", style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }
            }
        }
    }
}
