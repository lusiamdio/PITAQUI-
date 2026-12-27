package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.layout.LocalWindowSizeClass
import com.example.ui.theme.LocalPitaquiColors
import com.example.util.tr

@Composable
fun ArchitectureDocsScreen(onBack: () -> Unit) {
    val extra = LocalPitaquiColors.current
    val windowSize = LocalWindowSizeClass.current
    val sections = listOf(
        tr("1. Ecosystem Architecture", "1. Arquitectura do Ecossistema", "1. Architecture de l'écosystème") to
            tr(
                "• Native Android mobile app (Kotlin + Jetpack Compose + Material 3)\n• Reactive local persistence via Room SQLite + DataStore Preferences\n• Decoupled repositories synchronized in real time with Firebase Firestore\n• PITAQUI AI powered by Gemini (Firebase AI Logic + App Check)",
                "• Aplicação móvel nativa Android (Kotlin + Jetpack Compose + Material 3)\n• Persistência local reactiva via Room SQLite + DataStore Preferences\n• Repositórios desacoplados sincronizados em tempo real com Firebase Firestore\n• PITAQUI AI alimentado por Gemini (Firebase AI Logic + App Check)",
                "• Application mobile Android native (Kotlin + Jetpack Compose + Material 3)\n• Persistance locale réactive via Room SQLite + DataStore Preferences\n• Dépôts découplés synchronisés en temps réel avec Firebase Firestore\n• PITAQUI AI propulsé par Gemini (Firebase AI Logic + App Check)"
            ),
        tr("2. Database Structure", "2. Estrutura da Base de Dados", "2. Structure de la base de données") to
            tr(
                "Active collections & tables:\n• restaurants, menu_items, orders, table_bookings\n• reservations, promotions, reviews, favorites\n• notifications, corporate_requests, subscription_configs, audit_logs",
                "Colecções e tabelas activas:\n• restaurants, menu_items, orders, table_bookings\n• reservations, promotions, reviews, favorites\n• notifications, corporate_requests, subscription_configs, audit_logs",
                "Collections et tables actives :\n• restaurants, menu_items, orders, table_bookings\n• reservations, promotions, reviews, favorites\n• notifications, corporate_requests, subscription_configs, audit_logs"
            ),
        tr("3. Real-Time Flows", "3. Fluxos em Tempo Real", "3. Flux en temps réel") to
            tr(
                "• Live restaurant storefronts & menu catalog\n• Daily Dish stock updates with auto sold-out\n• Real-time food ordering, payment verification & delivery tracking\n• Real-time table bookings & partner confirmation\n• Zero-trust role-based access for Business, Corporate & Admin",
                "• Vitrines de restaurantes e catálogos em tempo real\n• Actualização de stock do Prato do Dia com esgotado automático\n• Pedidos, verificação de pagamento e seguimento de entrega em tempo real\n• Reservas de mesa e confirmação pelo parceiro em tempo real\n• Controlo de acesso zero-trust para Business, Corporate e Admin",
                "• Vitrines de restaurants et menus en temps réel\n• Stock des plats du jour avec épuisement automatique\n• Commandes, vérification de paiement et suivi de livraison en direct\n• Réservations de tables et confirmation en temps réel\n• Contrôle d'accès zéro confiance pour Business, Corporate et Admin"
            ),
        tr("4. Digital Payments (ZA & MZ)", "4. Pagamentos Digitais (ZA & MZ)", "4. Paiements numériques (ZA & MZ)") to
            tr(
                "• South Africa (ZAR): PayFast, Ozow Instant EFT, SnapScan / Zapper QR, Card & Corporate EFT.\n• Mozambique (MZN): M-Pesa, e-Mola, Ponto24 / SIMOrede, NIB Bank Transfer & Card.\n• Payment confirmations are verified by the restaurant partner or server webhook.",
                "• África do Sul (ZAR): PayFast, Ozow Instant EFT, SnapScan / Zapper QR, Cartão e EFT Corporativo.\n• Moçambique (MZN): M-Pesa, e-Mola, Ponto24 / SIMOrede, Transferência NIB e Cartão.\n• Confirmações de pagamento validadas pelo parceiro ou webhook no servidor.",
                "• Afrique du Sud (ZAR) : PayFast, Ozow EFT, SnapScan, Carte et virement entreprise.\n• Mozambique (MZN) : M-Pesa, e-Mola, Ponto24, Virement NIB et Carte.\n• Confirmations vérifiées par le partenaire ou webhook serveur."
            ),
        tr("5. Security, POPIA (ZA) & Mozambique Privacy", "5. Segurança, POPIA (ZA) & Moçambique", "5. Sécurité, POPIA (ZA) & Mozambique") to
            tr(
                "• Optional geolocation with manual city/neighborhood selection.\n• In-app account and personal data deletion available in Profile.\n• Immutable audit logs for admin actions and review moderation.",
                "• Geolocalização opcional com selecção manual por cidade/bairro.\n• Eliminação de conta e dados pessoais disponível no Perfil.\n• Registo de auditoria imutável para acções administrativas e moderação.",
                "• Géolocalisation facultative avec sélection manuelle de la ville/quartier.\n• Suppression du compte et des données disponible dans le Profil.\n• Journal d'audit immuable pour les actions d'administration et de modération."
            ),
        tr("6. Platform Roadmap", "6. Roadmap da Plataforma", "6. Feuille de route") to
            tr(
                "• Phase 1 (Core): Consumer app, Daily Dish, table bookings, Business storefront & Admin.\n• Phase 2 (Growth): Real-time orders, live GPS delivery tracking, promotions, reviews & PITAQUI AI.\n• Phase 3 (Scale): Corporate portal, PSP webhooks & global expansion.",
                "• Fase 1 (Base): App consumidor, Prato do Dia, reservas, vitrine Business e Admin.\n• Fase 2 (Crescimento): Pedidos em tempo real, seguimento GPS, promoções, avaliações e PITAQUI AI.\n• Fase 3 (Escala): Portal Corporate, webhooks de pagamento e expansão global.",
                "• Phase 1 (Base) : App client, plat du jour, réservations, vitrine Business et Admin.\n• Phase 2 (Croissance) : Commandes en direct, suivi GPS, promotions, avis et PITAQUI AI.\n• Phase 3 (Échelle) : Portail Corporate, webhooks PSP et expansion mondiale."
            )
    )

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
                .widthIn(max = windowSize.formMaxWidth)
        ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Back", "Voltar", "Retour"))
            }
            Text(tr("Technical Documentation", "Documentação Técnica", "Documentation technique"), style = MaterialTheme.typography.titleLarge)
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(sections.size) { i ->
                val (title, body) = sections[i]
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, extra.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
        }
    }
}
