package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AiMessage
import com.example.ui.components.formatKz
import com.example.ui.layout.LocalWindowSizeClass
import com.example.ui.theme.LocalPitaquiColors
import com.example.util.tr

@Composable
fun AiAssistantScreen(
    messages: List<AiMessage>,
    isLoading: Boolean,
    errorMessage: String? = null,
    onDismissError: () -> Unit = {},
    onSendQuery: (String) -> Unit,
    onRestaurantClick: (Long) -> Unit,
    onBack: () -> Unit
) {
    val extra = LocalPitaquiColors.current
    val windowSize = LocalWindowSizeClass.current
    var input by remember { mutableStateOf("") }

    val quickPrompts = listOf(
        tr(
            "I want lunch in Luanda for under 5,000 Kz.",
            "Quero almoçar em Luanda por menos de 5.000 Kz.",
            "Je veux déjeuner à Luanda pour moins de 5 000 Kz."
        ),
        tr(
            "Which restaurants serve grilled fish?",
            "Quais restaurantes têm peixe grelhado?",
            "Quels restaurants servent du poisson grillé ?"
        ),
        tr(
            "Where can I find traditional Angolan food?",
            "Onde posso encontrar comida tradicional angolana?",
            "Où trouver de la cuisine traditionnelle angolaise ?"
        ),
        tr(
            "I need a table for 4 people today.",
            "Preciso de uma mesa para 4 pessoas hoje.",
            "J'ai besoin d'une table pour 4 personnes aujourd'hui."
        ),
        tr(
            "What are today's promotions?",
            "Quais são as promoções de hoje?",
            "Quelles sont les promotions du jour ?"
        )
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
            Column {
                Text("PITAQUI AI", style = MaterialTheme.typography.titleMedium)
                Text(
                    tr(
                        "Powered by Gemini • Grounded in live catalog",
                        "Powered by Gemini • Baseado no catálogo real",
                        "Propulsé par Gemini • Basé sur le catalogue en direct"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = extra.success
                )
            }
        }

        if (errorMessage != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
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

        // Quick prompt chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(quickPrompts) { prompt ->
                SuggestionChip(
                    onClick = { onSendQuery(prompt) },
                    label = { Text(prompt, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        // Messages
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (msg.isUser) Alignment.End else Alignment.Start
                ) {
                    Surface(
                        modifier = Modifier.widthIn(max = if (windowSize.isWide) 460.dp else 310.dp),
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
                        }
                    }
                }
            }
            if (isLoading) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(
                            tr("Checking live catalog...", "A consultar o catálogo...", "Consultation du catalogue..."),
                            style = MaterialTheme.typography.bodySmall,
                            color = extra.mutedText
                        )
                    }
                }
            }
        }

        // Input Bar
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
                    placeholder = { Text(tr("Ask where to eat in Luanda...", "Pergunte onde comer em Luanda...", "Demandez où manger à Luanda...")) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("ai_prompt_input")
                )
                Surface(color = MaterialTheme.colorScheme.primary, shape = CircleShape) {
                    IconButton(
                        onClick = {
                            if (input.isNotBlank()) {
                                onSendQuery(input)
                                input = ""
                            }
                        },
                        modifier = Modifier.testTag("ai_send_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = tr("Send prompt", "Enviar pergunta", "Envoyer la question"), tint = Color.White)
                    }
                }
            }
        }
        }
    }
}
