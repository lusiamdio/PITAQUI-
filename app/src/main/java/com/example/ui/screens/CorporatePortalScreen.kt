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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CorporateRequestEntity
import com.example.data.model.RestaurantEntity
import com.example.ui.components.formatKz
import com.example.ui.layout.LocalWindowSizeClass
import com.example.ui.theme.LocalPitaquiColors
import com.example.util.tr

@Composable
fun CorporatePortalScreen(
    restaurants: List<RestaurantEntity>,
    requests: List<CorporateRequestEntity>,
    onSubmitRequest: (CorporateRequestEntity) -> Unit,
    onBack: () -> Unit
) {
    val extra = LocalPitaquiColors.current
    val windowSize = LocalWindowSizeClass.current
    val services = listOf(
        tr("Corporate meals", "Refeições colectivas", "Repas d'entreprise"),
        tr("Catering", "Catering", "Traiteur"),
        tr("Corporate event", "Evento empresarial", "Événement d'entreprise"),
        tr("Team lunch", "Almoço de equipa", "Déjeuner d'équipe")
    )
    var company by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var serviceType by remember { mutableStateOf(services.first()) }
    var headcount by remember { mutableStateOf("30") }
    var budget by remember { mutableStateOf("180000") }
    val defaultDate = tr("Next Friday", "Próxima Sexta-feira", "Vendredi prochain")
    var date by remember { mutableStateOf(defaultDate) }
    var details by remember { mutableStateOf("") }
    val partners = remember(restaurants) { restaurants.filter { it.isApproved } }
    val defaultPartner = tr("To be defined", "A definir", "À définir")
    var selectedPartner by remember(partners) { mutableStateOf(partners.firstOrNull()?.name ?: defaultPartner) }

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
            Column {
                Text("PITAQUI Corporate", style = MaterialTheme.typography.titleLarge)
                Text(tr("Global B2B dining solutions", "Soluções B2B para Empresas", "Solutions B2B pour entreprises"), style = MaterialTheme.typography.labelSmall, color = extra.mutedText)
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(color = extra.orangeSoft, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(tr("Request corporate quote", "Solicitar proposta corporativa", "Demander un devis entreprise"), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text(
                            tr(
                                "Receive proposals from partner restaurants for catering, daily team lunches, and corporate events.",
                                "Receba propostas de restaurantes parceiros para catering, almoços diários de equipa e eventos empresariais.",
                                "Recevez des propositions de restaurants partenaires pour traiteur, déjeuners d'équipe et événements."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = extra.mutedText
                        )
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = company, onValueChange = { company = it }, label = { Text(tr("Company name", "Nome da empresa", "Nom de l'entreprise")) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text(tr("Contact person", "Pessoa de contacto", "Contact")) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(tr("Phone", "Telefone", "Téléphone")) }, modifier = Modifier.fillMaxWidth())
                    Text(tr("Service type", "Tipo de serviço", "Type de service"), style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(services) { s ->
                            FilterChip(selected = serviceType == s, onClick = { serviceType = s }, label = { Text(s) })
                        }
                    }
                    Text(tr("Partner restaurant", "Restaurante parceiro", "Restaurant partenaire"), style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(partners) { r ->
                            FilterChip(selected = selectedPartner == r.name, onClick = { selectedPartner = r.name }, label = { Text(r.name) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = headcount, onValueChange = { headcount = it }, label = { Text(tr("Headcount", "Nº pessoas", "Participants")) }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = budget, onValueChange = { budget = it }, label = { Text(tr("Budget", "Orçamento", "Budget")) }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text(tr("Preferred date", "Data pretendida", "Date souhaitée")) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = details, onValueChange = { details = it }, label = { Text(tr("Details / dietary needs", "Detalhes / requisitos alimentares", "Détails / régime alimentaire")) }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            if (company.isNotBlank()) {
                                onSubmitRequest(
                                    CorporateRequestEntity(
                                        companyName = company.trim(),
                                        contactName = contact.ifBlank { "B2B Team" },
                                        phone = phone,
                                        serviceType = serviceType,
                                        restaurantName = selectedPartner,
                                        headcount = headcount.toIntOrNull() ?: 20,
                                        budgetKz = budget.toIntOrNull() ?: 100000,
                                        preferredDate = date,
                                        details = details.ifBlank { "Standard quote request." }
                                    )
                                )
                                company = ""; contact = ""; details = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(tr("Send B2B Request", "Enviar Solicitação B2B", "Envoyer la demande B2B"), color = Color.White)
                    }
                }
            }

            item {
                Text(tr("Request History (${requests.size})", "Histórico de Pedidos (${requests.size})", "Historique (${requests.size})"), style = MaterialTheme.typography.titleLarge)
            }

            items(requests, key = { it.id }) { req ->
                Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, extra.cardBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(req.companyName, style = MaterialTheme.typography.titleSmall)
                            Surface(color = extra.infoSoft, shape = RoundedCornerShape(99.dp)) {
                                Text(req.status, style = MaterialTheme.typography.labelSmall, color = extra.info, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                            }
                        }
                        Text("${req.serviceType} • ${req.restaurantName}", style = MaterialTheme.typography.bodySmall, color = extra.mutedText)
                        Text("${req.headcount} ${tr("guests", "pessoas", "pers.")} • ${formatKz(req.budgetKz)} • ${req.preferredDate}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        }
    }
}
