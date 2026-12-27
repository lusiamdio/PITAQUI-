package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject

const val PARTNER_CONTRACT_VERSION = "2026.1"

enum class RestaurantRankingMode {
    FEATURED,
    MOST_VISITED,
    LEAST_VISITED,
    BEST_TIME,
    TOURIST_PICKS
}

enum class DishRankingMode {
    TOP_RANKED,
    MOST_RECOMMENDED,
    MOST_COMMENTED,
    MOST_LIKED,
    LOWEST_PRICE
}

enum class DocumentsReviewStatus(val labelEn: String, val labelPt: String, val labelFr: String) {
    MISSING("Documents missing", "Documentos em falta", "Documents manquants"),
    PENDING_REVIEW("Under admin review", "Em análise pelo Admin", "En cours de révision"),
    VERIFIED("Verified", "Verificados", "Vérifiés"),
    CHANGES_REQUESTED("Changes requested", "Alterações solicitadas", "Modifications requises");

    companion object {
        fun fromRaw(raw: String?): DocumentsReviewStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MISSING
    }
}

enum class PartnerDocType(
    val required: Boolean,
    val labelEn: String,
    val labelPt: String,
    val labelFr: String,
    val hintEn: String,
    val hintPt: String,
    val hintFr: String
) {
    BUSINESS_LICENSE(
        required = true,
        labelEn = "Business Registration (CIPC / Alvará)",
        labelPt = "Registo Comercial (Alvará / CIPC)",
        labelFr = "Licence commerciale (CIPC / Alvará)",
        hintEn = "Valid SA CIPC registration or MZ Alvará Comercial (PDF/photo)",
        hintPt = "Registo CIPC (África do Sul) ou Alvará Comercial (Moçambique)",
        hintFr = "Enregistrement CIPC (ZA) ou Alvará Comercial (MZ)"
    ),
    TAX_CERTIFICATE(
        required = true,
        labelEn = "Tax Certificate (SARS Tax / NUIT)",
        labelPt = "Certidão Fiscal (NUIT / SARS)",
        labelFr = "Certificat fiscal (SARS / NUIT)",
        hintEn = "South Africa SARS tax clearance/VAT or Mozambique NUIT",
        hintPt = "NUIT (Autoridade Tributária MZ) ou certificado SARS (ZA)",
        hintFr = "Certificat fiscal SARS (ZA) ou NUIT (MZ)"
    ),
    HYGIENE_LICENSE(
        required = true,
        labelEn = "Food Hygiene / COA Certificate",
        labelPt = "Certificado Sanitário / COA",
        labelFr = "Certificat d'hygiène (COA / Sanitaire)",
        hintEn = "SA Certificate of Acceptability (COA) or MZ health inspection",
        hintPt = "Licença sanitária MZ ou Certificado de Aceitabilidade (COA ZA)",
        hintFr = "Certificat d'acceptabilité (COA) ou inspection sanitaire"
    ),
    OWNER_ID(
        required = true,
        labelEn = "Owner ID / BI / Passport",
        labelPt = "BI / Smart ID / Passaporte",
        labelFr = "Pièce d'identité / BI / Passeport",
        hintEn = "SA Smart ID, MZ Bilhete de Identidade (BI), or passport",
        hintPt = "Smart ID (ZA), BI (MZ) ou passaporte do representante",
        hintFr = "Carte d'identité officielle (ZA/MZ) ou passeport"
    ),
    BANK_PROOF(
        required = true,
        labelEn = "Bank / Mobile Wallet Proof (EFT / NIB)",
        labelPt = "Comprovativo Bancário / NIB / M-Pesa",
        labelFr = "Relevé bancaire (EFT / NIB / M-Pesa)",
        hintEn = "SA EFT confirmation letter, MZ NIB statement, or M-Pesa/e-Mola proof",
        hintPt = "Extracto NIB (MZ), carta EFT (ZA) ou comprovativo M-Pesa/e-Mola",
        hintFr = "Attestation EFT (ZA), NIB (MZ) ou justificatif M-Pesa"
    );

    companion object {
        val requiredTypes: List<PartnerDocType> = entries.filter { it.required }
    }
}

data class SubmittedPartnerDocument(
    val type: PartnerDocType,
    val fileName: String,
    val uriString: String,
    val mimeType: String = "application/pdf",
    val uploadedAtMs: Long = System.currentTimeMillis(),
    val cloudUrl: String = "",
    val checksumSha256: String = "",
    val sizeBytes: Long = 0L
) {
    val isCloudStored: Boolean
        get() = cloudUrl.startsWith("https://")
}

fun encodePartnerDocs(docs: List<SubmittedPartnerDocument>): String {
    if (docs.isEmpty()) return ""
    val arr = JSONArray()
    docs.forEach { doc ->
        val obj = JSONObject()
            .put("type", doc.type.name)
            .put("fileName", doc.fileName.take(120))
            .put("uri", doc.uriString.take(400))
            .put("mimeType", doc.mimeType.take(80))
            .put("uploadedAtMs", doc.uploadedAtMs)
        if (doc.cloudUrl.isNotBlank()) obj.put("cloudUrl", doc.cloudUrl.take(400))
        if (doc.checksumSha256.isNotBlank()) obj.put("checksumSha256", doc.checksumSha256.take(64))
        if (doc.sizeBytes > 0L) obj.put("sizeBytes", doc.sizeBytes)
        arr.put(obj)
    }
    return arr.toString()
}

fun decodePartnerDocs(json: String): List<SubmittedPartnerDocument> {
    if (json.isBlank()) return emptyList()
    return try {
        val arr = JSONArray(json)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val typeName = obj.optString("type")
                val docType = PartnerDocType.entries.firstOrNull { it.name == typeName } ?: continue
                val fileName = obj.optString("fileName").ifBlank { docType.labelEn }
                val uri = obj.optString("uri")
                val cloudUrl = obj.optString("cloudUrl")
                if (uri.isNotBlank() || cloudUrl.isNotBlank()) {
                    add(
                        SubmittedPartnerDocument(
                            type = docType,
                            fileName = fileName,
                            uriString = uri,
                            mimeType = obj.optString("mimeType", "application/pdf"),
                            uploadedAtMs = obj.optLong("uploadedAtMs", 0L),
                            cloudUrl = cloudUrl,
                            checksumSha256 = obj.optString("checksumSha256"),
                            sizeBytes = obj.optLong("sizeBytes", 0L)
                        )
                    )
                }
            }
        }
    } catch (_: Exception) {
        emptyList()
    }
}

fun hasAllRequiredDocuments(docs: List<SubmittedPartnerDocument>): Boolean {
    val submittedTypes = docs.map { it.type }.toSet()
    return PartnerDocType.requiredTypes.all { it in submittedTypes }
}

fun isStorefrontComplianceReady(restaurant: RestaurantEntity): Boolean {
    if (!restaurant.contractAccepted) return false
    val docs = decodePartnerDocs(restaurant.submittedDocsJson)
    return hasAllRequiredDocuments(docs)
}

enum class PayoutStatus(val labelEn: String, val labelPt: String, val labelFr: String) {
    PENDING("Pending", "Pendente", "En attente"),
    APPROVED("Approved", "Aprovado", "Approuvé"),
    PAID("Paid", "Pago", "Payé"),
    REJECTED("Rejected", "Rejeitado", "Rejeté");

    companion object {
        fun fromRaw(raw: String?): PayoutStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class PayoutMethod(val labelEn: String, val labelPt: String, val labelFr: String) {
    EFT_SA("SA Bank EFT (FNB/Standard/Absa/Capitec)", "EFT Bancário SA (FNB/Standard/Absa/Capitec)", "Virement EFT SA"),
    MPESA("M-Pesa Mobile Wallet (+258)", "Carteira M-Pesa (+258)", "Portefeuille M-Pesa (+258)"),
    EMOLA("e-Mola Mobile Wallet (+258)", "Carteira e-Mola (+258)", "Portefeuille e-Mola (+258)"),
    NIB_MZ("MZ Bank Transfer (NIB / BIM / BCI)", "Transferência NIB (BIM / BCI)", "Virement NIB MZ"),
    BANK_TRANSFER("Bank Transfer (IBAN / SWIFT)", "Transferência Bancária (IBAN / SWIFT)", "Virement bancaire (IBAN)");

    companion object {
        fun fromRaw(raw: String?): PayoutMethod {
            val clean = raw?.trim()?.uppercase().orEmpty()
            return when (clean) {
                "MULTICAIXA_EXPRESS" -> MPESA
                else -> entries.firstOrNull { it.name.equals(clean, ignoreCase = true) } ?: EFT_SA
            }
        }
    }
}

data class PayoutRequest(
    val id: String = "",
    val restaurantId: Long = 0L,
    val restaurantOwnerUid: String = "",
    val restaurantName: String = "",
    val amountKz: Int = 0,
    val method: PayoutMethod = PayoutMethod.BANK_TRANSFER,
    val accountHint: String = "",
    val notes: String = "",
    val status: PayoutStatus = PayoutStatus.PENDING,
    val payoutReference: String = "",
    val adminNote: String = "",
    val requestedByUid: String = "",
    val reviewedByUid: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)
