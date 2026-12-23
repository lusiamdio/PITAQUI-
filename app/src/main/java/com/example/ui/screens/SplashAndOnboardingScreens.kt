package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.LanguageSwitchPill
import com.example.ui.components.PitaquiBrandLogo
import com.example.ui.layout.LocalWindowSizeClass
import com.example.util.AppLanguage
import com.example.util.LocalAppLanguage
import com.example.util.tr
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onFinished: () -> Unit
) {
    val scale = remember { Animatable(0.72f) }
    var showSlogan by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        scale.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow)
        )
        showSlogan = true
        delay(1250)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primary,
                        Color(0xFFD95F13),
                        Color(0xFF171717)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(32.dp)
        ) {
            Surface(
                modifier = Modifier
                    .size(92.dp)
                    .scale(scale.value),
                shape = RoundedCornerShape(28.dp),
                color = Color.White,
                shadowElevation = 10.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.LocalFireDepartment,
                        contentDescription = "PITAQUI",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(54.dp)
                    )
                }
            }
            Text(
                text = "PITAQUI",
                style = MaterialTheme.typography.displayLarge,
                color = Color.White,
                letterSpacing = 2.sp,
                fontWeight = FontWeight.ExtraBold
            )
            AnimatedVisibility(visible = showSlogan, enter = fadeIn()) {
                Text(
                    text = tr("Your hunger, our guide.", "Sua fome, nosso guia.", "Votre faim, notre guide."),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center
                )
            }
        }
        Text(
            text = "EN • PT • FR",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.65f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 28.dp)
        )
    }
}

private data class OnboardingSlide(
    val title: String,
    val body: String,
    val imageRes: Int,
    val badge: String
)

@Composable
fun OnboardingScreen(
    onSelectLanguage: (AppLanguage) -> Unit,
    onStartAuth: () -> Unit,
    onCreateAccount: () -> Unit,
    onRestaurantPartner: () -> Unit,
    onExploreAsGuest: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val slides = remember(lang) {
        when (lang) {
            AppLanguage.ENGLISH -> listOf(
                OnboardingSlide(
                    title = "Discover where to eat.",
                    body = "Explore partner restaurants by neighborhood, cuisine, and verified reviews.",
                    imageRes = R.drawable.img_hero_luanda_dining,
                    badge = "Global FoodTech"
                ),
                OnboardingSlide(
                    title = "Compare dishes and prices.",
                    body = "Check live daily specials, real availability, and prices in your preferred currency.",
                    imageRes = R.drawable.img_dish_mufete,
                    badge = "Daily Dish"
                ),
                OnboardingSlide(
                    title = "Book tables & order live.",
                    body = "Reserve a table or place food orders with real-time delivery tracking.",
                    imageRes = R.drawable.img_dish_marisco,
                    badge = "Live Bookings & Delivery"
                )
            )
            AppLanguage.PORTUGUESE -> listOf(
                OnboardingSlide(
                    title = "Descubra onde comer.",
                    body = "Explore restaurantes parceiros por bairro, especialidade e avaliações verificadas.",
                    imageRes = R.drawable.img_hero_luanda_dining,
                    badge = "FoodTech Global"
                ),
                OnboardingSlide(
                    title = "Compare pratos e preços.",
                    body = "Consulte o Prato do Dia em tempo real e compare preços na sua moeda preferida.",
                    imageRes = R.drawable.img_dish_mufete,
                    badge = "Prato do Dia"
                ),
                OnboardingSlide(
                    title = "Reserve mesas e peça ao vivo.",
                    body = "Reserve uma mesa ou faça pedidos com acompanhamento de entrega em tempo real.",
                    imageRes = R.drawable.img_dish_marisco,
                    badge = "Reservas & Entregas"
                )
            )
            AppLanguage.FRENCH -> listOf(
                OnboardingSlide(
                    title = "Découvrez où manger.",
                    body = "Explorez les restaurants partenaires par quartier, cuisine et avis vérifiés.",
                    imageRes = R.drawable.img_hero_luanda_dining,
                    badge = "FoodTech Mondiale"
                ),
                OnboardingSlide(
                    title = "Comparez les plats et les prix.",
                    body = "Consultez les plats du jour en direct et les prix dans votre devise préférée.",
                    imageRes = R.drawable.img_dish_mufete,
                    badge = "Plat du Jour"
                ),
                OnboardingSlide(
                    title = "Réservez et commandez en direct.",
                    body = "Réservez une table ou commandez avec suivi de livraison en temps réel.",
                    imageRes = R.drawable.img_dish_marisco,
                    badge = "Réservations & Livraison"
                )
            )
        }
    }
    val pagerState = rememberPagerState(pageCount = { slides.size })
    val windowSize = LocalWindowSizeClass.current

    if (windowSize.isWide) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF141414))
        ) {
            // Left Editorial Photo Pager
            Box(
                modifier = Modifier
                    .weight(1.15f)
                    .fillMaxHeight()
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val slide = slides[page]
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            painter = painterResource(slide.imageRes),
                            contentDescription = slide.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Black.copy(alpha = 0.42f),
                                            Color.Black.copy(alpha = 0.12f),
                                            Color.Black.copy(alpha = 0.85f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(horizontal = 36.dp, vertical = 40.dp)
                                .widthIn(max = 520.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(99.dp)
                            ) {
                                Text(
                                    text = slide.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                            Text(
                                text = slide.title,
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = slide.body,
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(horizontal = 28.dp, vertical = 20.dp)
                ) {
                    PitaquiBrandLogo(darkText = false, compact = false)
                }
            }

            // Right Dark Action & Language Panel
            Column(
                modifier = Modifier
                    .weight(0.85f)
                    .fillMaxHeight()
                    .background(Color(0xFF171717))
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 32.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LanguageSwitchPill(onSelectLanguage = onSelectLanguage, darkSurface = true)
                    Spacer(Modifier.width(6.dp))
                    TextButton(onClick = onExploreAsGuest, modifier = Modifier.testTag("onboarding_skip")) {
                        Text(tr("Skip", "Saltar", "Passer"), color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(slides.size) { index ->
                            val selected = pagerState.currentPage == index
                            Box(
                                modifier = Modifier
                                    .height(8.dp)
                                    .width(if (selected) 28.dp else 8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary
                                        else Color.White.copy(alpha = 0.35f)
                                    )
                            )
                        }
                    }
                    Text(
                        text = tr("Your hunger, our guide.", "Sua fome, nosso guia.", "Votre faim, notre guide."),
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = onCreateAccount,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("onboarding_start_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text(
                            tr("Get Started / Create Account", "Começar / Criar conta", "Commencer / Créer un compte"),
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    OutlinedButton(
                        onClick = onStartAuth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("onboarding_login_btn"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f))
                    ) {
                        Text(tr("Sign In", "Entrar", "Connexion"), color = Color.White, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onExploreAsGuest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("onboarding_guest_btn"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                    ) {
                        Text(tr("Explore as guest", "Explorar visitante", "Explorer en invité"), color = Color.White, maxLines = 1)
                    }
                    TextButton(
                        onClick = onRestaurantPartner,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("onboarding_partner_btn")
                    ) {
                        Text(
                            text = tr(
                                "Restaurant Partner? Launch your storefront →",
                                "Parceiro Restaurante? Lance a sua loja →",
                                "Partenaire Restaurant ? Lancez votre vitrine →"
                            ),
                            color = Color(0xFFFCD34D),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Text(
                    text = "EN • PT • FR",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.5f)
                )
            }
        }
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val slide = slides[page]
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(slide.imageRes),
                    contentDescription = slide.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.50f),
                                    Color.Black.copy(alpha = 0.15f),
                                    Color.Black.copy(alpha = 0.88f),
                                    Color(0xFF171717)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 278.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(99.dp)
                    ) {
                        Text(
                            text = slide.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                    Text(
                        text = slide.title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = slide.body,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.86f)
                    )
                }
            }
        }

        // Top logo bar + Language Switcher (EN | PT | FR)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PitaquiBrandLogo(darkText = false, compact = true)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LanguageSwitchPill(onSelectLanguage = onSelectLanguage, darkSurface = true)
                TextButton(onClick = onExploreAsGuest, modifier = Modifier.testTag("onboarding_skip")) {
                    Text(tr("Skip", "Saltar", "Passer"), color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Bottom controls
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(slides.size) { index ->
                    val selected = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(if (selected) 26.dp else 8.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary
                                else Color.White.copy(alpha = 0.4f)
                            )
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = onCreateAccount,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("onboarding_start_btn"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(
                    tr("Get Started / Create Account", "Começar / Criar conta", "Commencer / Créer un compte"),
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onStartAuth,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("onboarding_login_btn"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f))
                ) {
                    Text(tr("Sign In", "Entrar", "Connexion"), color = Color.White, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onExploreAsGuest,
                    modifier = Modifier
                        .weight(1.3f)
                        .height(48.dp)
                        .testTag("onboarding_guest_btn"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f))
                ) {
                    Text(tr("Explore as guest", "Explorar visitante", "Explorer en invité"), color = Color.White, maxLines = 1)
                }
            }
            TextButton(
                onClick = onRestaurantPartner,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("onboarding_partner_btn")
            ) {
                Text(
                    text = tr(
                        "Restaurant Partner? Launch your storefront →",
                        "Parceiro Restaurante? Lance a sua loja →",
                        "Partenaire Restaurant ? Lancez votre vitrine →"
                    ),
                    color = Color(0xFFFCD34D),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
