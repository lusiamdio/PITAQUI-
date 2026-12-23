package com.example.data.model

enum class AiAssistantMode {
    CATALOG,
    GOOGLE_MAPS,
    DOCUMENT_ANALYZER
}

data class GoogleMapsSource(
    val title: String,
    val uri: String,
    val placeId: String? = null
)

data class ExtractedDocField(
    val label: String,
    val value: String
)

data class DocumentAnalysisResult(
    val fileName: String,
    val fileTypeLabel: String,
    val documentType: String,
    val summary: String,
    val keyPoints: List<String>,
    val extractedFields: List<ExtractedDocField>,
    val recommendations: List<String>
)
