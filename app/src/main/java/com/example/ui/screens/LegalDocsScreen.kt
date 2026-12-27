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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.layout.LocalWindowSizeClass
import com.example.ui.theme.LocalPitaquiColors
import com.example.util.tr

@Composable
fun LegalDocsScreen(
    consentAccepted: Boolean,
    isCloudSignedIn: Boolean,
    onAcceptConsent: () -> Unit,
    onBack: () -> Unit
) {
    val extra = LocalPitaquiColors.current
    val windowSize = LocalWindowSizeClass.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        tr("Privacy", "Privacidade", "Confidentialité"),
        tr("Terms", "Termos", "Conditions"),
        tr("Consent", "Consentimento", "Consentement"),
        tr("Data Safety", "Segurança", "Sécurité")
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
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("legal_back_btn")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Back", "Voltar", "Retour"))
            }
            Column {
                Text(tr("Legal & Privacy", "Legal e Privacidade", "Mentions et confidentialité"), style = MaterialTheme.typography.titleLarge)
                Text(
                    tr("POPIA (ZA), Mozambique, APD (AO) & Global", "POPIA (ZA), Moçambique, APD (AO) & Global", "POPIA (ZA), Mozambique, APD (AO) & Global"),
                    style = MaterialTheme.typography.labelSmall,
                    color = extra.mutedText
                )
            }
        }

        ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(label) }
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    item {
                        LegalSectionCard(
                            title = tr("1. Data We Collect", "1. Dados que Recolhemos", "1. Données collectées"),
                            body = tr(
                                "When you sign in with Google, PITAQUI stores your name, email address, preferred location, currency preference, reservations, reviews, and favorites. Location (GPS) is optional and only requested when you tap \"Use GPS\".",
                                "Ao iniciar sessão com Google, a PITAQUI guarda o seu nome, email, localização preferida, moeda, reservas, avaliações e favoritos. A localização (GPS) é opcional e só é pedida quando toca em \"Usar GPS\".",
                                "Lors de la connexion avec Google, PITAQUI enregistre votre nom, e-mail, lieu préféré, devise, réservations, avis et favoris. La localisation (GPS) est facultative et demandée uniquement lorsque vous touchez « Utiliser le GPS »."
                            )
                        )
                    }
                    item {
                        LegalSectionCard(
                            title = tr("2. Purpose & AI Processing", "2. Finalidade e Processamento de IA", "2. Finalité et traitement IA"),
                            body = tr(
                                "Your data powers restaurant discovery, table reservations, and optional meal recommendations via PITAQUI AI (Gemini). Prompts sent to PITAQUI AI are grounded in the live restaurant catalog and protected by Firebase App Check.",
                                "Os seus dados permitem a descoberta de restaurantes, reservas de mesa e recomendações opcionais via PITAQUI AI (Gemini). Os pedidos enviados ao PITAQUI AI baseiam-se no catálogo real e são protegidos pelo Firebase App Check.",
                                "Vos données servent à la découverte de restaurants, aux réservations de tables et aux recommandations via PITAQUI AI (Gemini), protégées par Firebase App Check."
                            )
                        )
                    }
                    item {
                        LegalSectionCard(
                            title = tr("3. Storage, Security & Rights (POPIA ZA / MZ / APD Angola)", "3. Armazenamento, Segurança e Direitos (POPIA ZA / MZ / APD AO)", "3. Stockage, sécurité et droits (POPIA ZA / MZ / APD AO)"),
                            body = tr(
                                "Aligned with South Africa's POPIA, Mozambique's data protection framework, and Angola's APD (Agência de Protecção de Dados). Private user records are isolated per user ID in Firebase Firestore with role-based access rules. You may update your profile or permanently delete both your device data and cloud account directly from Profile at any time.",
                                "Alinhado com a POPIA (África do Sul), o quadro de protecção de dados de Moçambique e a APD de Angola. Os registos privados são isolados por ID de utilizador no Firebase Firestore. Pode actualizar o perfil ou eliminar permanentemente os dados locais e a conta na nuvem no Perfil a qualquer momento.",
                                "Aligné sur la loi POPIA (Afrique du Sud), le cadre du Mozambique et l'APD d'Angola. Les données privées sont isolées par identifiant utilisateur dans Firebase Firestore. Vous pouvez modifier ou supprimer vos données locales et votre compte cloud à tout moment depuis le Profil."
                            )
                        )
                    }
                }
                1 -> {
                    item {
                        LegalSectionCard(
                            title = tr("1. Marketplace Role", "1. Papel da Plataforma", "1. Rôle de la plateforme"),
                            body = tr(
                                "PITAQUI connects diners with independent restaurants. Menus, daily dish availability, pricing, and reservation confirmations are managed by partner restaurants.",
                                "A PITAQUI liga clientes a restaurantes independentes. Menus, disponibilidade do prato do dia, preços e confirmações de reserva são geridos pelos restaurantes parceiros.",
                                "PITAQUI connecte les clients aux restaurants indépendants. Les menus, plats du jour, prix et confirmations de réservation sont gérés par les restaurants partenaires."
                            )
                        )
                    }
                    item {
                        LegalSectionCard(
                            title = tr("2. Partner & Admin Responsibilities", "2. Responsabilidades de Parceiros e Administradores", "2. Responsabilités des partenaires et administrateurs"),
                            body = tr(
                                "Business, Corporate, and Admin roles are strictly assigned server-side by verified administrators. Partners must keep menu prices, allergen notices, and opening hours accurate.",
                                "As funções Business, Corporate e Admin são atribuídas no servidor por administradores verificados. Os parceiros devem manter preços, alergénios e horários actualizados.",
                                "Les rôles Business, Corporate et Admin sont attribués côté serveur par des administrateurs vérifiés. Les partenaires doivent maintenir des prix, allergènes et horaires exacts."
                            )
                        )
                    }
                    item {
                        LegalSectionCard(
                            title = tr("3. Acceptable Use & Reviews", "3. Utilização Aceitável e Avaliações", "3. Utilisation acceptable et avis"),
                            body = tr(
                                "Reviews must reflect genuine dining experiences. Abusive or fraudulent content may be hidden by moderators with an immutable audit trail.",
                                "As avaliações devem reflectir experiências reais. Conteúdo abusivo ou fraudulento pode ser ocultado por moderadores com registo de auditoria.",
                                "Les avis doivent refléter des expériences réelles. Tout contenu abusif ou frauduleux peut être masqué par les modérateurs avec journal d'audit."
                            )
                        )
                    }
                }
                2 -> {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, if (consentAccepted) extra.success.copy(alpha = 0.4f) else extra.cardBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (consentAccepted) Icons.Filled.CheckCircle else Icons.Filled.PrivacyTip,
                                        contentDescription = null,
                                        tint = if (consentAccepted) extra.success else MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = if (consentAccepted) tr("Consent accepted", "Consentimento aceite", "Consentement accepté")
                                        else tr("Review & accept consent", "Rever e aceitar consentimento", "Examiner et accepter"),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                Text(
                                    text = tr(
                                        "By continuing, you acknowledge PITAQUI's Privacy Policy and Terms of Use. Optional GPS location is only requested when you tap Use GPS. You can delete your data anytime from Profile.",
                                        "Ao continuar, reconhece a Política de Privacidade e os Termos de Uso da PITAQUI. O GPS é opcional e só é pedido ao tocar em Usar GPS. Pode eliminar os seus dados a qualquer momento no Perfil.",
                                        "En continuant, vous acceptez la politique de confidentialité et les conditions d'utilisation de PITAQUI. Le GPS est facultatif. Vous pouvez supprimer vos données depuis le Profil."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extra.mutedText
                                )
                                if (!consentAccepted) {
                                    Button(
                                        onClick = onAcceptConsent,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("accept_consent_btn")
                                    ) {
                                        Text(tr("Accept Privacy & Terms", "Aceitar Privacidade e Termos", "Accepter les conditions"), color = Color.White)
                                    }
                                } else {
                                    Surface(
                                        color = extra.successSoft,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = if (isCloudSignedIn) {
                                                tr(
                                                    "Recorded in your cloud account & on this device.",
                                                    "Registado na sua conta cloud e neste dispositivo.",
                                                    "Enregistré sur votre compte cloud et cet appareil."
                                                )
                                            } else {
                                                tr(
                                                    "Recorded on this device. Sign in with Google to sync.",
                                                    "Registado neste dispositivo. Inicie sessão com Google para sincronizar.",
                                                    "Enregistré sur cet appareil. Connectez-vous avec Google pour synchroniser."
                                                )
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = extra.success,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                3 -> {
                    item {
                        Surface(
                            color = extra.infoSoft,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Filled.Security, contentDescription = null, tint = extra.info)
                                Text(
                                    text = tr(
                                        "Summary aligned with Google Play Data Safety declarations.",
                                        "Resumo alinhado com as declarações de Segurança de Dados do Google Play.",
                                        "Résumé aligné sur les déclarations de sécurité des données Google Play."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extra.info
                                )
                            }
                        }
                    }
                    item {
                        LegalSectionCard(
                            title = tr("Collected Data", "Dados Recolhidos", "Données collectées"),
                            body = tr(
                                "• Account info: Name, Email, Auth UID (Google Sign-In)\n• Optional Location: Approximate/Precise GPS (only when requested)\n• User-generated content: Reservations, Reviews, Corporate Requests\n• Photos: Selected via zero-permission Android Photo Picker (no broad gallery permission)",
                                "• Conta: Nome, Email, Auth UID (Google Sign-In)\n• Localização opcional: GPS aproximado/preciso (apenas quando pedido)\n• Conteúdo do utilizador: Reservas, Avaliações, Pedidos Corporativos\n• Fotos: Seleccionadas via Android Photo Picker sem permissões alargadas",
                                "• Compte : Nom, e-mail, UID (connexion Google)\n• Localisation facultative : GPS approximatif/précis (sur demande)\n• Contenu utilisateur : Réservations, avis, demandes entreprises\n• Photos : Sélectionnées via Android Photo Picker sans accès complet à la galerie"
                            )
                        )
                    }
                    item {
                        LegalSectionCard(
                            title = tr("Security Practices", "Práticas de Segurança", "Pratiques de sécurité"),
                            body = tr(
                                "• Data encrypted in transit (HTTPS/TLS)\n• Zero-trust Firestore security rules per user & role\n• Firebase App Check attestation on Gemini AI\n• In-app account/data deletion control in Profile\n• No ads SDK or third-party data broker sharing",
                                "• Dados encriptados em trânsito (HTTPS/TLS)\n• Regras de segurança zero-trust no Firestore por utilizador e função\n• Atestação Firebase App Check no Gemini AI\n• Controlo de eliminação de conta/dados no Perfil\n• Sem SDK de anúncios nem partilha com intermediários de dados",
                                "• Données chiffrées en transit (HTTPS/TLS)\n• Règles Firestore zéro confiance par utilisateur et rôle\n• Attestation Firebase App Check sur Gemini AI\n• Suppression de compte et données intégrée dans le Profil\n• Aucun SDK publicitaire ni revente de données"
                            )
                        )
                    }
                    item {
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun LegalSectionCard(title: String, body: String) {
    val extra = LocalPitaquiColors.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, extra.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(body, style = MaterialTheme.typography.bodySmall, color = extra.mutedText)
        }
    }
}
