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
        labelEn = "Business License (Alvará)",
        labelPt = "Alvará Comercial",
        labelFr = "Licence commerciale",
        hintEn = "Valid municipal operating license (PDF or photo)",
        hintPt = "Licença comercial válida (PDF ou foto)",
        hintFr = "Licence d'exploitation valide (PDF ou photo)"
    ),
    TAX_CERTIFICATE(
        required = true,
        labelEn = "Tax ID Certificate (NIF)",
        labelPt = "Certidão NIF / Fiscal",
        labelFr = "Certificat fiscal (NIF)",
        hintEn = "Official tax registration document",
        hintPt = "Comprovativo oficial de registo fiscal",
        hintFr = "Document officiel d'enregistrement fiscal"
    ),
    HYGIENE_LICENSE(
        required = true,
        labelEn = "Food Hygiene & Health License",
        labelPt = "Licença Sanitária / Higiene",
        labelFr = "Certificat d'hygiène alimentaire",
        hintEn = "Health inspection & kitchen safety certificate",
        hintPt = "Certificado de inspecção e segurança alimentar",
        hintFr = "Certificat d'inspection et de sécurité alimentaire"
    ),
    OWNER_ID(
        required = true,
        labelEn = "Owner ID / Passport",
        labelPt = "BI / Passaporte do Titular",
        labelFr = "Pièce d'identité / Passeport",
        hintEn = "Government-issued ID of legal representative",
        hintPt = "Documento oficial do representante legal",
        hintFr = "Pièce d'identité officielle du représentant légal"
    ),
    BANK_PROOF(
        required = true,
        labelEn = "Bank / Payout Proof (IBAN)",
        labelPt = "Comprovativo Bancário / IBAN",
        labelFr = "Relevé bancaire / IBAN",
        hintEn = "Account statement or IBAN header for payouts",
        hintPt = "Extracto ou IBAN para liquidação de pagamentos",
        hintFr = "Relevé ou IBAN pour les virements"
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
    BANK_TRANSFER("Bank Transfer (IBAN)", "Transferência Bancária (IBAN)", "Virement bancaire (IBAN)"),
    MULTICAIXA_EXPRESS("Multicaixa Express", "Multicaixa Express", "Multicaixa Express");

    companion object {
        fun fromRaw(raw: String?): PayoutMethod =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BANK_TRANSFER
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
