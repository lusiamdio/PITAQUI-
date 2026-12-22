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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalPitaquiColors

@Composable
fun LegalDocsScreen(
    consentAccepted: Boolean,
    isCloudSignedIn: Boolean,
    onAcceptConsent: () -> Unit,
    onBack: () -> Unit
) {
    val extra = LocalPitaquiColors.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        stringResource(R.string.legal_tab_privacy),
        stringResource(R.string.legal_tab_terms),
        stringResource(R.string.legal_tab_consent),
        stringResource(R.string.legal_tab_datasafety)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("legal_back_btn")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
            }
            Column {
                Text(stringResource(R.string.legal_title), style = MaterialTheme.typography.titleLarge)
                Text(
                    stringResource(R.string.legal_subtitle),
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
                            title = "1. Data We Collect",
                            body = "When you sign in with Google, PITAQUI stores your name, email address, preferred location, currency preference, reservations, reviews, and favorites. Location (GPS) is optional and only requested when you tap \"Use GPS\"."
                        )
                    }
                    item {
                        LegalSectionCard(
                            title = "2. Purpose & AI Processing",
                            body = "Your data powers restaurant discovery, table reservations, and optional meal recommendations via PITAQUI AI (Gemini). Prompts sent to PITAQUI AI are grounded in the live restaurant catalog and protected by Firebase App Check."
                        )
                    }
                    item {
                        LegalSectionCard(
                            title = "3. Storage, Security & Rights (APD Angola / Global)",
                            body = "Private user records are isolated per user ID in Firebase Firestore with role-based access rules. You may update your profile or permanently delete your local and account data directly from Profile at any time."
                        )
                    }
                }
                1 -> {
                    item {
                        LegalSectionCard(
                            title = "1. Marketplace Role",
                            body = "PITAQUI connects diners with independent restaurants. Menus, daily dish availability, pricing, and reservation confirmations are managed by partner restaurants."
                        )
                    }
                    item {
                        LegalSectionCard(
                            title = "2. Partner & Admin Responsibilities",
                            body = "Business, Corporate, and Admin roles are strictly assigned server-side by verified administrators. Partners must keep menu prices, allergen notices, and opening hours accurate."
                        )
                    }
                    item {
                        LegalSectionCard(
                            title = "3. Acceptable Use & Reviews",
                            body = "Reviews must reflect genuine dining experiences. Abusive or fraudulent content may be hidden by moderators with an immutable audit trail."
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
                                        text = if (consentAccepted) stringResource(R.string.consent_accepted_title)
                                        else stringResource(R.string.consent_pending_title),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.consent_body),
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
                                        Text(stringResource(R.string.consent_accept_btn), color = Color.White)
                                    }
                                } else {
                                    Surface(
                                        color = extra.successSoft,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = if (isCloudSignedIn) {
                                                stringResource(R.string.consent_recorded_cloud)
                                            } else {
                                                stringResource(R.string.consent_recorded_local)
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
                                    text = "Summary aligned with Google Play Data Safety declarations.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extra.info
                                )
                            }
                        }
                    }
                    item {
                        LegalSectionCard(
                            title = "Collected Data",
                            body = "• Account info: Name, Email, Auth UID (Google Sign-In)\n• Optional Location: Approximate/Precise GPS (only when requested)\n• User-generated content: Reservations, Reviews, Corporate Requests\n• Photos: Selected via zero-permission Android Photo Picker (no broad gallery permission)"
                        )
                    }
                    item {
                        LegalSectionCard(
                            title = "Security Practices",
                            body = "• Data encrypted in transit (HTTPS/TLS)\n• Zero-trust Firestore security rules per user & role\n• Firebase App Check attestation on Gemini AI\n• In-app account/data deletion control in Profile\n• No ads SDK or third-party data broker sharing"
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
