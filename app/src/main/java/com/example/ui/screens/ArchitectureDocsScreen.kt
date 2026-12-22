package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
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
import com.example.ui.theme.LocalPitaquiColors

@Composable
fun ArchitectureDocsScreen(onBack: () -> Unit) {
    val extra = LocalPitaquiColors.current
    val sections = listOf(
        "1. Arquitectura do Ecossistema" to
            "• Aplicação móvel nativa Android (Kotlin + Jetpack Compose + Material 3)\n" +
            "• Persistência local reactiva via Room SQLite + DataStore Preferences (modo offline-first)\n" +
            "• Repositórios desacoplados prontos para sincronização REST/WebSockets ou Firebase Firestore\n" +
            "• Interface AiRepository preparada para ligar ao Gemini (Firebase AI Logic) quando activado",
        "2. Estrutura da Base de Dados" to
            "Tabelas criadas e em funcionamento:\n" +
            "• restaurants, menu_items, reservations, promotions\n" +
            "• reviews, favorites, notifications\n" +
            "• corporate_requests, subscription_configs, audit_logs",
        "3. Fluxo de APIs Preparadas" to
            "• GET /restaurants?bairro&categoria&aberto\n" +
            "• GET /daily-dishes?maxPriceKz&sort\n" +
            "• POST /reservations (validação de capacidade)\n" +
            "• PATCH /business/daily-dishes/{id}/stock (auto-esgotado)\n" +
            "• POST /corporate/requests\n" +
            "• PATCH /admin/restaurants/{id}/approve",
        "4. Pagamentos Digitais Africanos" to
            "• Arquitectado para Multicaixa Express, Referências Bancárias (AOA) e Transferências Corporativas.\n" +
            "• Nenhum pagamento real é simulado no cliente; validação deverá ocorrer no servidor via webhooks assinados.",
        "5. Segurança e Conformidade APD (Angola)" to
            "• Geolocalização opcional com selecção manual por bairro/município.\n" +
            "• Eliminação de conta e dados pessoais disponível no Perfil.\n" +
            "• Registo de auditoria para acções administrativas e moderação de avaliações.",
        "6. Roadmap de Implementação" to
            "• Fase 1 (MVP): App consumidor, Prato do Dia, reservas, PITAQUI Business e Admin básico.\n" +
            "• Fase 2 (Crescimento): Avaliações, promoções, notificações, analytics, subscrições e PITAQUI AI.\n" +
            "• Fase 3 (Expansão): PITAQUI Corporate, pagamentos reais, entregas e expansão nacional (Benguela, Huíla, Cabinda, Huambo)."
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
            }
            Text("Documentação Técnica", style = MaterialTheme.typography.titleLarge)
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
