package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.rememberCoroutineScope
import com.example.data.model.DocumentsReviewStatus
import com.example.data.model.PARTNER_CONTRACT_VERSION
import com.example.data.model.PartnerDocType
import com.example.data.model.PayoutMethod
import com.example.data.model.PayoutStatus
import com.example.data.model.SubmittedPartnerDocument
import com.example.data.repository.BackendApiClient
import com.example.ui.theme.LocalPitaquiColors
import com.example.util.AppLanguage
import com.example.util.LocalAppLanguage
import com.example.util.tr
import kotlinx.coroutines.launch

@Composable
fun DocumentsStatusBadge(status: DocumentsReviewStatus, modifier: Modifier = Modifier) {
    val extra = LocalPitaquiColors.current
    val lang = LocalAppLanguage.current
    val (bg, fg) = when (status) {
        DocumentsReviewStatus.VERIFIED -> extra.successSoft to extra.success
        DocumentsReviewStatus.PENDING_REVIEW -> extra.warningSoft to extra.warning
        DocumentsReviewStatus.CHANGES_REQUESTED -> extra.dangerSoft to extra.danger
        DocumentsReviewStatus.MISSING -> MaterialTheme.colorScheme.surfaceVariant to extra.mutedText
    }
    val text = when (lang) {
        AppLanguage.ENGLISH -> status.labelEn
        AppLanguage.PORTUGUESE -> status.labelPt
        AppLanguage.FRENCH -> status.labelFr
    }
    Surface(modifier = modifier, color = bg, shape = RoundedCornerShape(99.dp)) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun PayoutStatusBadge(status: PayoutStatus, modifier: Modifier = Modifier) {
    val extra = LocalPitaquiColors.current
    val lang = LocalAppLanguage.current
    val (bg, fg) = when (status) {
        PayoutStatus.PAID -> extra.successSoft to extra.success
        PayoutStatus.APPROVED -> extra.infoSoft to extra.info
        PayoutStatus.PENDING -> extra.warningSoft to extra.warning
        PayoutStatus.REJECTED -> extra.dangerSoft to extra.danger
    }
    val text = when (lang) {
        AppLanguage.ENGLISH -> status.labelEn
        AppLanguage.PORTUGUESE -> status.labelPt
        AppLanguage.FRENCH -> status.labelFr
    }
    Surface(modifier = modifier, color = bg, shape = RoundedCornerShape(99.dp)) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun PartnerContractSection(
    contractAccepted: Boolean,
    onToggleAccepted: (Boolean) -> Unit,
    submittedDocs: List<SubmittedPartnerDocument>,
    onAttachDocument: (SubmittedPartnerDocument) -> Unit,
    onRemoveDocument: (PartnerDocType) -> Unit,
    restaurantId: Long = 1L,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extra = LocalPitaquiColors.current
    val lang = LocalAppLanguage.current
    val scope = rememberCoroutineScope()
    val backendApi = remember { BackendApiClient() }

    var pendingDocType by remember { mutableStateOf<PartnerDocType?>(null) }
    var uploadingDocType by remember { mutableStateOf<PartnerDocType?>(null) }
    var uploadNotice by remember { mutableStateOf<String?>(null) }
    val msgUploadSuccess = tr(
        "Document uploaded securely to cloud storage for admin review.",
        "Documento enviado com segurança para a nuvem para revisão do Admin.",
        "Document téléversé de façon sécurisée pour vérification."
    )
    val msgUploadFallback = tr(
        "Saved locally. Cloud upload will succeed once backend server is reachable.",
        "Guardado localmente. O envio para a nuvem funcionará quando o servidor estiver online.",
        "Enregistré localement. L'envoi cloud s'effectuera dès que le serveur sera actif."
    )
    val msgBackendUnconfigured = tr(
        "Saved locally. Configure PITAQUI_API_BASE_URL to enable cross-device cloud verification.",
        "Guardado localmente. Configure PITAQUI_API_BASE_URL para envio à nuvem.",
        "Enregistré localement. Configurez PITAQUI_API_BASE_URL pour le stockage cloud."
    )

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val docType = pendingDocType ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
                // Provider may not support persistable permissions; safe to continue.
            }
            var resolvedName = uri.lastPathSegment ?: "${docType.name.lowercase()}.pdf"
            try {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) {
                            resolvedName = c.getString(idx) ?: resolvedName
                        }
                    }
                }
            } catch (_: Exception) {
                // Fallback to lastPathSegment
            }
            val mimeType = try {
                context.contentResolver.getType(uri) ?: "application/pdf"
            } catch (_: Exception) {
                "application/pdf"
            }
            val initialDoc = SubmittedPartnerDocument(
                type = docType,
                fileName = resolvedName.take(120),
                uriString = uri.toString(),
                mimeType = mimeType
            )
            onAttachDocument(initialDoc)
            uploadNotice = null
            if (backendApi.isBackendConfigured) {
                uploadingDocType = docType
                scope.launch {
                    backendApi.uploadComplianceDocument(
                        context = context,
                        uri = uri,
                        restaurantId = restaurantId,
                        docType = docType,
                        fileName = initialDoc.fileName,
                        mimeType = mimeType
                    ).onSuccess { uploaded ->
                        onAttachDocument(
                            initialDoc.copy(
                                fileName = uploaded.fileName,
                                mimeType = uploaded.mimeType,
                                cloudUrl = uploaded.cloudUrl,
                                checksumSha256 = uploaded.checksumSha256,
                                sizeBytes = uploaded.sizeBytes
                            )
                        )
                        uploadNotice = msgUploadSuccess
                    }.onFailure { err ->
                        uploadNotice = err.localizedMessage ?: msgUploadFallback
                    }
                    uploadingDocType = null
                }
            } else {
                uploadNotice = msgBackendUnconfigured
            }
        }
        pendingDocType = null
    }

    val requiredTypes = PartnerDocType.requiredTypes
    val submittedMap = remember(submittedDocs) { submittedDocs.associateBy { it.type } }
    val attachedCount = remember(submittedMap) { requiredTypes.count { it in submittedMap } }
    val progress = attachedCount.toFloat() / requiredTypes.size.coerceAtLeast(1).toFloat()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Legal Contract Terms Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, if (contractAccepted) extra.success.copy(alpha = 0.6f) else extra.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Gavel,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(
                                "PITAQUI Partner Contract (v$PARTNER_CONTRACT_VERSION)",
                                "Contrato de Parceiro PITAQUI (v$PARTNER_CONTRACT_VERSION)",
                                "Contrat Partenaire PITAQUI (v$PARTNER_CONTRACT_VERSION)"
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = tr(
                                "Required before storefront review & public launch.",
                                "Obrigatório antes da revisão e publicação da vitrine.",
                                "Requis avant la vérification et la publication."
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = extra.mutedText
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 170.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = tr(
                                "1. Verification & Authenticity: The Partner certifies that all business registrations (CIPC / Alvará), tax certificates (SARS / NUIT), hygiene/COA certificates, owner ID (Smart ID / BI / Passport), and bank/wallet proofs (EFT / NIB / M-Pesa / e-Mola) submitted are genuine, valid, and up to date.",
                                "1. Veracidade & Licenciamento: O Parceiro declara que o registo comercial (Alvará / CIPC), certidão fiscal (NUIT / SARS), licença sanitária / COA, BI/ID/Passaporte e comprovativo bancário ou carteira móvel (NIB / EFT / M-Pesa / e-Mola) são autênticos, válidos e actualizados.",
                                "1. Vérification & Authenticité : Le Partenaire certifie que l'enregistrement commercial (CIPC / Alvará), le certificat fiscal (SARS / NUIT), l'hygiène (COA), la pièce d'identité et le justificatif bancaire/mobile sont authentiques et valides."
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = tr(
                                "2. Pre-Launch Compliance Gate: The storefront remains private (PENDING REVIEW) until PITAQUI Administration verifies the signed contract and all 5 required compliance documents.",
                                "2. Aprovação Pré-Lançamento: A vitrine permanece privada (EM REVISÃO) até que a Administração PITAQUI valide o contrato aceite e os 5 documentos obrigatórios.",
                                "2. Validation avant lancement : La vitrine reste privée (EN ATTENTE) jusqu'à ce que l'administration PITAQUI valide le contrat et les 5 documents requis."
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = tr(
                                "3. Food Safety & Quality: The Partner commits to maintaining accurate menus, prices, allergens, daily stock, and hygienic food preparation and delivery standards.",
                                "3. Segurança Alimentar & Qualidade: O Parceiro compromete-se a manter menus, preços, alergénios e stock actualizados e cumprir normas de higiene alimentar e entrega.",
                                "3. Hygiène & Qualité : Le Partenaire s'engage à maintenir les menus, prix, allergènes et stocks exacts et à respecter les normes d'hygiène."
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = tr(
                                "4. Settlements & Payouts: Payout requests cover verified PAID orders only (excluding cancelled orders). PITAQUI Admin reviews, approves, and transfers funds via SA EFT (ZAR) or Mozambique NIB / M-Pesa / e-Mola (MZN).",
                                "4. Liquidações & Pagamentos: Os pedidos de levantamento abrangem apenas pedidos PAGOS e não cancelados. A Administração PITAQUI revê, aprova e liquida por EFT (ZAR), NIB, M-Pesa ou e-Mola (MZN).",
                                "4. Versements : Les demandes de versement couvrent uniquement les commandes PAYÉES non annulées, réglées par EFT (ZAR), NIB, M-Pesa ou e-Mola (MZN)."
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = tr(
                                "5. Data Privacy & Suspension: The Partner handles customer booking/delivery data strictly for fulfillment in compliance with South Africa's POPIA and Mozambique data protection rules. Non-compliance may lead to suspension.",
                                "5. Protecção de Dados & Suspensão: Os dados dos clientes destinam-se apenas à entrega/reserva (conformidade POPIA África do Sul e legislação de Moçambique). Incumprimento pode implicar suspensão da vitrine.",
                                "5. Confidentialité & Suspension : Les données clients servent uniquement au traitement des commandes/réservations (POPIA ZA & Mozambique). Tout manquement peut entraîner la suspension."
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onToggleAccepted(!contractAccepted) }
                        .padding(vertical = 4.dp)
                        .testTag("contract_accept_row"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = contractAccepted,
                        onCheckedChange = onToggleAccepted,
                        modifier = Modifier.testTag("contract_accept_checkbox")
                    )
                    Text(
                        text = tr(
                            "I have read and acknowledge the PITAQUI Partner Contract v$PARTNER_CONTRACT_VERSION and confirm my documents are valid.",
                            "Li e aceito o Contrato de Parceiro PITAQUI v$PARTNER_CONTRACT_VERSION e confirmo que os documentos são válidos.",
                            "J'ai lu et j'accepte le Contrat Partenaire PITAQUI v$PARTNER_CONTRACT_VERSION et confirme la validité de mes documents."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Required Compliance Documents Checklist
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, extra.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = tr("Required Documents", "Documentos Obrigatórios", "Documents requis"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Surface(
                        color = if (attachedCount == requiredTypes.size) extra.successSoft else extra.warningSoft,
                        shape = RoundedCornerShape(99.dp)
                    ) {
                        Text(
                            text = "$attachedCount / ${requiredTypes.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (attachedCount == requiredTypes.size) extra.success else extra.warning,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(99.dp)),
                    color = if (attachedCount == requiredTypes.size) extra.success else MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                Text(
                    text = tr(
                        "Attach PDF or clear photo for each document using the system file picker (no storage permission needed).",
                        "Anexe PDF ou foto nítida para cada documento através do selector seguro do sistema.",
                        "Joignez un PDF ou une photo nette pour chaque document via le sélecteur sécurisé."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = extra.mutedText
                )
                uploadNotice?.let { notice ->
                    Text(
                        text = notice,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (notice.contains("securely", true) || notice.contains("segurança", true) || notice.contains("sécurisée", true)) extra.success else extra.warning
                    )
                }

                requiredTypes.forEach { docType ->
                    val existing = submittedMap[docType]
                    val title = when (lang) {
                        AppLanguage.ENGLISH -> docType.labelEn
                        AppLanguage.PORTUGUESE -> docType.labelPt
                        AppLanguage.FRENCH -> docType.labelFr
                    }
                    val hint = when (lang) {
                        AppLanguage.ENGLISH -> docType.hintEn
                        AppLanguage.PORTUGUESE -> docType.hintPt
                        AppLanguage.FRENCH -> docType.hintFr
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (existing != null) extra.successSoft.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(
                            1.dp,
                            if (existing != null) extra.success.copy(alpha = 0.45f) else extra.cardBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (existing != null) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (existing != null) extra.success else extra.mutedText,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    text = existing?.fileName ?: hint,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (existing != null) extra.success else extra.mutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                when {
                                    uploadingDocType == docType -> {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 1.5.dp)
                                            Text(tr("Uploading to cloud...", "A enviar para a nuvem...", "Envoi cloud..."), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                    existing?.isCloudStored == true -> {
                                        Text(
                                            tr("Cloud verified • SHA-256 ${existing.checksumSha256.take(8)}…", "Na nuvem • SHA-256 ${existing.checksumSha256.take(8)}…", "Stocké cloud • SHA-256 ${existing.checksumSha256.take(8)}…"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = extra.success,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    existing != null -> {
                                        Text(
                                            tr("Pending cloud upload", "Pendente de envio à nuvem", "En attente d'envoi cloud"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = extra.warning
                                        )
                                    }
                                }
                            }
                            if (existing != null) {
                                IconButton(
                                    onClick = { onRemoveDocument(docType) },
                                    modifier = Modifier.testTag("remove_doc_${docType.name.lowercase()}")
                                ) {
                                    Icon(
                                        Icons.Filled.DeleteOutline,
                                        contentDescription = tr("Remove document", "Remover documento", "Retirer"),
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        pendingDocType = docType
                                        openDocLauncher.launch(arrayOf("application/pdf", "image/*"))
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("attach_doc_${docType.name.lowercase()}")
                                ) {
                                    Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(tr("Upload", "Enviar", "Joindre"), maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PayoutRequestDialog(
    availableKz: Int,
    defaultAccountHint: String,
    onDismiss: () -> Unit,
    onSubmit: (amountKz: Int, method: PayoutMethod, accountHint: String, notes: String) -> Unit
) {
    val extra = LocalPitaquiColors.current
    val lang = LocalAppLanguage.current
    var amountText by remember(availableKz) { mutableStateOf(if (availableKz > 0) availableKz.toString() else "") }
    var method by remember { mutableStateOf(PayoutMethod.BANK_TRANSFER) }
    var accountHint by remember(defaultAccountHint) { mutableStateOf(defaultAccountHint) }
    var notes by remember { mutableStateOf("") }

    val parsedAmount = amountText.toIntOrNull() ?: 0
    val isValid = parsedAmount in 1..availableKz && accountHint.trim().length >= 6

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.PendingActions, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(tr("Request Payout", "Solicitar Pagamento", "Demander un versement"))
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = extra.successSoft,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            tr("Available Balance", "Saldo Disponível", "Solde disponible"),
                            style = MaterialTheme.typography.labelSmall,
                            color = extra.success
                        )
                        Text(
                            formatKz(availableKz),
                            style = MaterialTheme.typography.titleLarge,
                            color = extra.success,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                if (availableKz <= 0) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = extra.warning, modifier = Modifier.size(16.dp))
                        Text(
                            tr(
                                "No withdrawable balance yet. Paid, non-cancelled orders appear here automatically.",
                                "Sem saldo disponível. Apenas pedidos pagos e não cancelados entram no saldo.",
                                "Aucun solde retirable. Seules les commandes payées non annulées sont éligibles."
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = extra.warning
                        )
                    }
                }

                val activeSymbol = com.example.util.LocalAppCurrency.current.symbol
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text(tr("Amount ($activeSymbol)", "Valor ($activeSymbol)", "Montant ($activeSymbol)")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payout_amount_input")
                )

                Text(tr("Payout method", "Método de recebimento", "Mode de versement"), style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PayoutMethod.entries) { m ->
                        val label = when (lang) {
                            AppLanguage.ENGLISH -> m.labelEn
                            AppLanguage.PORTUGUESE -> m.labelPt
                            AppLanguage.FRENCH -> m.labelFr
                        }
                        FilterChip(
                            selected = method == m,
                            onClick = { method = m },
                            label = { Text(label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = accountHint,
                    onValueChange = { accountHint = it.take(160) },
                    label = {
                        Text(
                            when (method) {
                                PayoutMethod.EFT_SA -> tr("SA Bank & Account Number (EFT)", "Banco SA & N.º de Conta (EFT)", "Banque SA & Compte (EFT)")
                                PayoutMethod.MPESA -> tr("M-Pesa number (+258 84/85...)", "Número M-Pesa (+258 84/85...)", "Numéro M-Pesa (+258)")
                                PayoutMethod.EMOLA -> tr("e-Mola number (+258 86/87...)", "Número e-Mola (+258 86/87...)", "Numéro e-Mola (+258)")
                                PayoutMethod.MULTICAIXA_EXPRESS -> tr("Multicaixa Express (+244 9...)", "Multicaixa Express (+244 9...)", "Multicaixa Express (+244)")
                                PayoutMethod.NIB_MZ -> tr("MZ NIB / BIM / BCI Account", "NIB / Conta BIM / BCI", "NIB / Compte BIM / BCI")
                                PayoutMethod.BANK_TRANSFER -> tr("IBAN AO06 / SWIFT Account", "IBAN AO06 / SWIFT", "IBAN AO06 / SWIFT")
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payout_account_input")
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(240) },
                    label = { Text(tr("Notes for Admin (optional)", "Notas para o Admin (opcional)", "Notes pour l'Admin (optionnel)")) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider()
                Text(
                    tr(
                        "Requests are reviewed by PITAQUI Administration before transfer.",
                        "Os pedidos são revistos pela Administração PITAQUI antes da transferência.",
                        "Les demandes sont vérifiées par l'administration PITAQUI avant virement."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = extra.mutedText
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isValid) {
                        onSubmit(parsedAmount, method, accountHint.trim(), notes.trim())
                    }
                },
                enabled = isValid,
                modifier = Modifier.testTag("confirm_payout_request_btn")
            ) {
                Text(tr("Submit Request", "Enviar Pedido", "Envoyer"), color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Cancel", "Cancelar", "Annuler"))
            }
        }
    )
}
