package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AiAssistantMode
import com.example.data.model.AiMessage
import com.example.data.model.DocumentAnalysisResult
import com.example.data.model.GoogleMapsSource
import com.example.location.openExternalUrl
import com.example.ui.components.formatKz
import com.example.ui.layout.LocalWindowSizeClass
import com.example.ui.theme.LocalPitaquiColors
import com.example.util.LoadedDocument
import com.example.util.SUPPORTED_DOCUMENT_MIME_TYPES
import com.example.util.tr

@Composable
fun AiAssistantScreen(
    mode: AiAssistantMode = AiAssistantMode.CATALOG,
    onModeChange: (AiAssistantMode) -> Unit = {},
    messages: List<AiMessage>,
    mapsMessages: List<AiMessage> = emptyList(),
    loadedDocument: LoadedDocument? = null,
    documentAnalysis: DocumentAnalysisResult? = null,
    docMessages: List<AiMessage> = emptyList(),
    isLoading: Boolean,
    errorMessage: String? = null,
    onDismissError: () -> Unit = {},
    onSendQuery: (String) -> Unit,
    onSendMapsQuery: (String) -> Unit = {},
    onPickDocument: (Uri) -> Unit = {},
    onAskDocument: (String) -> Unit = {},
    onClearDocument: () -> Unit = {},
    onRestaurantClick: (Long) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val extra = LocalPitaquiColors.current
    val windowSize = LocalWindowSizeClass.current
    var input by remember { mutableStateOf("") }

    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onPickDocument(uri)
        }
    }

    val catalogQuickPrompts = listOf(
        tr(
            "Lunch in Sandton under R180",
            "Almoço em Maputo por menos de 600 MT",
            "Déjeuner à Maputo à moins de 600 MT"
        ),
        tr(
            "Grilled prawns & piri-piri chicken",
            "Camarão grelhado e frango piri-piri",
            "Crevettes grillées et poulet piri-piri"
        ),
        tr(
            "Traditional SA braai & Mozambican matapa",
            "Braai sul-africano e matapa moçambicana",
            "Braai sud-africain et matapa mozambicaine"
        ),
        tr(
            "Today's active promotions",
            "Promoções activas hoje",
            "Promotions actives aujourd'hui"
        )
    )

    val mapsQuickPrompts = listOf(
        tr(
            "Best sunset restaurants near V&A Waterfront",
            "Melhores restaurantes ao pôr do sol na Costa do Sol",
            "Meilleurs restos coucher de soleil à Maputo"
        ),
        tr(
            "Cafes open now in Rosebank or Polana",
            "Cafés abertos agora na Polana ou Rosebank",
            "Cafés ouverts maintenant à Polana"
        ),
        tr(
            "Tourist dining spots in Cape Town & Maputo",
            "Locais turísticos e restaurantes em Maputo e Cidade do Cabo",
            "Adresses touristiques à Maputo et au Cap"
        ),
        tr(
            "Family-friendly seafood spots with parking",
            "Marisqueiras para família com estacionamento",
            "Restaurants fruits de mer famille avec parking"
        )
    )

    val docQuickPrompts = listOf(
        tr("Summarize the main terms", "Resumir os termos principais", "Résumer les termes principaux"),
        tr("List all dates & prices", "Listar datas e preços", "Lister toutes les dates et prix"),
        tr("Any missing compliance info?", "Falta algum dado de conformidade?", "Des infos de conformité manquantes ?")
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = windowSize.formMaxWidth)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("ai_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Back", "Voltar", "Retour"))
                }
                Surface(color = MaterialTheme.colorScheme.primary, shape = CircleShape, modifier = Modifier.size(38.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("PITAQUI AI", style = MaterialTheme.typography.titleMedium)
                    Text(
                        when (mode) {
                            AiAssistantMode.CATALOG -> tr(
                                "Gemini • Live PITAQUI catalog",
                                "Gemini • Catálogo PITAQUI ao vivo",
                                "Gemini • Catalogue PITAQUI en direct"
                            )
                            AiAssistantMode.GOOGLE_MAPS -> tr(
                                "Gemini • Grounded with Google Maps",
                                "Gemini • Com dados do Google Maps",
                                "Gemini • Données Google Maps"
                            )
                            AiAssistantMode.DOCUMENT_ANALYZER -> tr(
                                "Gemini • PDF, DOCX, XLSX & PPTX analyst",
                                "Gemini • Analista PDF, DOCX, XLSX & PPTX",
                                "Gemini • Analyste PDF, DOCX, XLSX & PPTX"
                            )
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = extra.success,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Mode switcher
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                SegmentedButton(
                    selected = mode == AiAssistantMode.CATALOG,
                    onClick = { onModeChange(AiAssistantMode.CATALOG) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                    modifier = Modifier.testTag("ai_mode_catalog")
                ) {
                    Text(tr("Catalog", "Catálogo", "Catalogue"), maxLines = 1, style = MaterialTheme.typography.labelSmall)
                }
                SegmentedButton(
                    selected = mode == AiAssistantMode.GOOGLE_MAPS,
                    onClick = { onModeChange(AiAssistantMode.GOOGLE_MAPS) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                    modifier = Modifier.testTag("ai_mode_maps")
                ) {
                    Text("Google Maps", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                }
                SegmentedButton(
                    selected = mode == AiAssistantMode.DOCUMENT_ANALYZER,
                    onClick = { onModeChange(AiAssistantMode.DOCUMENT_ANALYZER) },
                    shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                    modifier = Modifier.testTag("ai_mode_docs")
                ) {
                    Text(tr("Docs", "Ficheiros", "Fichiers"), maxLines = 1, style = MaterialTheme.typography.labelSmall)
                }
            }

            if (errorMessage != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clickable { onDismissError() },
                    color = extra.dangerSoft,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, extra.danger.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Outlined.Info, contentDescription = null, tint = extra.danger, modifier = Modifier.size(18.dp))
                        Text(errorMessage, style = MaterialTheme.typography.labelSmall, color = extra.danger)
                    }
                }
            }

            // Quick prompts row
            val activeQuickPrompts = when (mode) {
                AiAssistantMode.CATALOG -> catalogQuickPrompts
                AiAssistantMode.GOOGLE_MAPS -> mapsQuickPrompts
                AiAssistantMode.DOCUMENT_ANALYZER -> if (loadedDocument != null) docQuickPrompts else emptyList()
            }
            if (activeQuickPrompts.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(activeQuickPrompts) { prompt ->
                        SuggestionChip(
                            onClick = {
                                when (mode) {
                                    AiAssistantMode.CATALOG -> onSendQuery(prompt)
                                    AiAssistantMode.GOOGLE_MAPS -> onSendMapsQuery(prompt)
                                    AiAssistantMode.DOCUMENT_ANALYZER -> onAskDocument(prompt)
                                }
                            },
                            label = { Text(prompt, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }

            // Body content
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (mode == AiAssistantMode.DOCUMENT_ANALYZER) {
                    item(key = "doc_uploader") {
                        DocumentUploadCard(
                            loadedDocument = loadedDocument,
                            isLoading = isLoading && documentAnalysis == null,
                            onUploadClick = { documentPicker.launch(SUPPORTED_DOCUMENT_MIME_TYPES) },
                            onClearClick = onClearDocument
                        )
                    }
                    if (documentAnalysis != null) {
                        item(key = "doc_analysis_card") {
                            DocumentAnalysisCard(analysis = documentAnalysis)
                        }
                    }
                    items(docMessages, key = { it.id }) { msg ->
                        AiMessageBubble(
                            msg = msg,
                            isWide = windowSize.isWide,
                            onRestaurantClick = onRestaurantClick,
                            onOpenMapsUrl = { openExternalUrl(context, it) }
                        )
                    }
                } else {
                    val activeMessages = if (mode == AiAssistantMode.GOOGLE_MAPS) mapsMessages else messages
                    items(activeMessages, key = { it.id }) { msg ->
                        AiMessageBubble(
                            msg = msg,
                            isWide = windowSize.isWide,
                            onRestaurantClick = onRestaurantClick,
                            onOpenMapsUrl = { openExternalUrl(context, it) }
                        )
                    }
                }

                if (isLoading) {
                    item(key = "loading_indicator") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text(
                                when (mode) {
                                    AiAssistantMode.CATALOG -> tr("Checking live catalog...", "A consultar o catálogo...", "Consultation du catalogue...")
                                    AiAssistantMode.GOOGLE_MAPS -> tr("Searching Google Maps...", "A pesquisar no Google Maps...", "Recherche Google Maps...")
                                    AiAssistantMode.DOCUMENT_ANALYZER -> tr("Analyzing document...", "A analisar ficheiro...", "Analyse du document...")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = extra.mutedText
                            )
                        }
                    }
                }
            }

            // Input bar
            val inputEnabled = mode != AiAssistantMode.DOCUMENT_ANALYZER || loadedDocument != null
            Surface(shadowElevation = 6.dp, color = MaterialTheme.colorScheme.surface) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        enabled = inputEnabled && !isLoading,
                        placeholder = {
                            Text(
                                when (mode) {
                                    AiAssistantMode.CATALOG -> tr("Ask where to eat in ZA or MZ...", "Pergunte onde comer em MZ ou ZA...", "Demandez où manger en ZA ou MZ...")
                                    AiAssistantMode.GOOGLE_MAPS -> tr("Ask about places on Google Maps...", "Pesquise locais no Google Maps...", "Cherchez des lieux sur Google Maps...")
                                    AiAssistantMode.DOCUMENT_ANALYZER -> if (loadedDocument != null) {
                                        tr("Ask a question about this file...", "Pergunte sobre este ficheiro...", "Posez une question sur ce fichier...")
                                    } else {
                                        tr("Upload a file first...", "Carregue um ficheiro primeiro...", "Importez d'abord un fichier...")
                                    }
                                }
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("ai_prompt_input")
                    )
                    Surface(
                        color = if (inputEnabled && !isLoading) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        shape = CircleShape
                    ) {
                        IconButton(
                            enabled = inputEnabled && !isLoading,
                            onClick = {
                                val text = input.trim()
                                if (text.isNotEmpty()) {
                                    when (mode) {
                                        AiAssistantMode.CATALOG -> onSendQuery(text)
                                        AiAssistantMode.GOOGLE_MAPS -> onSendMapsQuery(text)
                                        AiAssistantMode.DOCUMENT_ANALYZER -> onAskDocument(text)
                                    }
                                    input = ""
                                }
                            },
                            modifier = Modifier.testTag("ai_send_btn")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Send,
                                contentDescription = tr("Send prompt", "Enviar pergunta", "Envoyer"),
                                tint = if (inputEnabled && !isLoading) Color.White else extra.mutedText
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiMessageBubble(
    msg: AiMessage,
    isWide: Boolean,
    onRestaurantClick: (Long) -> Unit,
    onOpenMapsUrl: (String) -> Unit
) {
    val extra = LocalPitaquiColors.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (msg.isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = if (isWide) 480.dp else 320.dp),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (msg.isUser) 18.dp else 4.dp,
                bottomEnd = if (msg.isUser) 4.dp else 18.dp
            ),
            color = if (msg.isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = msg.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (msg.isUser) Color.White else MaterialTheme.colorScheme.onSurface
                )
                if (msg.suggestedDishes.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        msg.suggestedDishes.forEach { dish ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onRestaurantClick(dish.restaurantId) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(dish.name, style = MaterialTheme.typography.labelMedium)
                                        Text(dish.restaurantName, style = MaterialTheme.typography.labelSmall, color = extra.mutedText)
                                    }
                                    Text(
                                        formatKz(dish.priceKz),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
                if (msg.suggestedRestaurants.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        msg.suggestedRestaurants.forEach { rest ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onRestaurantClick(rest.id) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rest.name, style = MaterialTheme.typography.labelMedium)
                                        Text("${rest.neighborhood} • ★ ${rest.rating}", style = MaterialTheme.typography.labelSmall, color = extra.mutedText)
                                    }
                                    Text(rest.priceBand, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
                if (msg.googleMapsSources.isNotEmpty()) {
                    GoogleMapsSourcesCard(
                        sources = msg.googleMapsSources,
                        onOpenUrl = onOpenMapsUrl
                    )
                }
            }
        }
    }
}

@Composable
private fun GoogleMapsSourcesCard(
    sources: List<GoogleMapsSource>,
    onOpenUrl: (String) -> Unit
) {
    val extra = LocalPitaquiColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extra.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                    Icons.Filled.LocationOn,
                    contentDescription = null,
                    tint = Color(0xFFEA4335),
                    modifier = Modifier.size(16.dp)
                )
                // Literal non-localized "Google Maps" attribution per Grounding with Google Maps terms
                Text(
                    text = "Google Maps",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    fontStyle = FontStyle.Normal,
                    color = Color(0xFF5E5E5E),
                    maxLines = 1
                )
            }
            HorizontalDivider(color = extra.cardBorder)
            sources.forEach { source ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenUrl(source.uri) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = source.title,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.size(8.dp))
                    Icon(
                        Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = source.title,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DocumentUploadCard(
    loadedDocument: LoadedDocument?,
    isLoading: Boolean,
    onUploadClick: () -> Unit,
    onClearClick: () -> Unit
) {
    val extra = LocalPitaquiColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extra.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Filled.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        tr("Analyze Documents & Files", "Analisar Documentos e Ficheiros", "Analyser Documents et Fichiers"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        tr(
                            "Upload PDF, Word (.docx), Excel (.xlsx), or PowerPoint (.pptx) up to 18 MB",
                            "Carregue PDF, Word (.docx), Excel (.xlsx) ou PowerPoint (.pptx) até 18 MB",
                            "Importez PDF, Word (.docx), Excel (.xlsx) ou PowerPoint (.pptx) jusqu'à 18 Mo"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = extra.mutedText
                    )
                }
            }

            if (loadedDocument != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(loadedDocument.fileName, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${loadedDocument.shortTypeLabel} • ${loadedDocument.readableSize()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = extra.mutedText
                            )
                        }
                        IconButton(onClick = onClearClick, modifier = Modifier.testTag("ai_clear_doc_btn")) {
                            Icon(Icons.Filled.Close, contentDescription = tr("Remove file", "Remover ficheiro", "Retirer le fichier"))
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (loadedDocument == null) {
                    Button(
                        onClick = onUploadClick,
                        enabled = !isLoading,
                        modifier = Modifier.fillMaxWidth().testTag("ai_upload_doc_btn")
                    ) {
                        Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(tr("Choose PDF, DOCX, XLSX or PPTX", "Escolher PDF, DOCX, XLSX ou PPTX", "Choisir PDF, DOCX, XLSX ou PPTX"))
                    }
                } else {
                    OutlinedButton(
                        onClick = onUploadClick,
                        enabled = !isLoading,
                        modifier = Modifier.fillMaxWidth().testTag("ai_replace_doc_btn")
                    ) {
                        Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(tr("Analyze another file", "Analisar outro ficheiro", "Analyser un autre fichier"))
                    }
                }
            }
        }
    }
}

@Composable
private fun DocumentAnalysisCard(analysis: DocumentAnalysisResult) {
    val extra = LocalPitaquiColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    tr("AI Summary", "Resumo AI", "Résumé IA"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                ) {
                    Text(
                        "${analysis.documentType} • ${analysis.fileTypeLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Text(analysis.summary, style = MaterialTheme.typography.bodyMedium)

            if (analysis.keyPoints.isNotEmpty()) {
                HorizontalDivider(color = extra.cardBorder)
                Text(
                    tr("Key Points", "Pontos Principais", "Points Clés"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    analysis.keyPoints.forEach { point ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = extra.success, modifier = Modifier.size(16.dp))
                            Text(point, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            if (analysis.extractedFields.isNotEmpty()) {
                HorizontalDivider(color = extra.cardBorder)
                Text(
                    tr("Extracted Data", "Dados Extraídos", "Données Extraites"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    analysis.extractedFields.forEach { field ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(field.label, style = MaterialTheme.typography.labelMedium, color = extra.mutedText, modifier = Modifier.weight(0.42f))
                            Text(field.value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(0.58f))
                        }
                    }
                }
            }

            if (analysis.recommendations.isNotEmpty()) {
                HorizontalDivider(color = extra.cardBorder)
                Text(
                    tr("Recommended Checks", "Recomendações", "Recommandations"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    analysis.recommendations.forEach { rec ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Outlined.Lightbulb, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Text(rec, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
        }
    }
}
