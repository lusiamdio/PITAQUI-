package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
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
import com.example.ui.theme.LocalPitaquiColors

@Composable
fun CorporatePortalScreen(
    restaurants: List<RestaurantEntity>,
    requests: List<CorporateRequestEntity>,
    onSubmitRequest: (CorporateRequestEntity) -> Unit,
    onBack: () -> Unit
) {
    val extra = LocalPitaquiColors.current
    val services = listOf("Refeições colectivas", "Catering", "Evento empresarial", "Almoço de equipa")
    var company by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("+244 ") }
    var serviceType by remember { mutableStateOf(services.first()) }
    var headcount by remember { mutableStateOf("30") }
    var budget by remember { mutableStateOf("180000") }
    var date by remember { mutableStateOf("Próxima Sexta-feira") }
    var details by remember { mutableStateOf("") }
    val partners = remember(restaurants) { restaurants.filter { it.isApproved } }
    var selectedPartner by remember(partners) { mutableStateOf(partners.firstOrNull()?.name ?: "A definir") }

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
            Column {
                Text("PITAQUI Corporate", style = MaterialTheme.typography.titleLarge)
                Text("Soluções B2B para Empresas em Angola", style = MaterialTheme.typography.labelSmall, color = extra.mutedText)
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(color = extra.orangeSoft, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Solicitar proposta corporativa", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text("Receba propostas de restaurantes parceiros para catering, almoços diários de equipa e eventos empresariais.", style = MaterialTheme.typography.bodySmall, color = extra.mutedText)
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = company, onValueChange = { company = it }, label = { Text("Nome da empresa") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text("Pessoa de contacto") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Telefone (+244)") }, modifier = Modifier.fillMaxWidth())
                    Text("Tipo de serviço", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(services) { s ->
                            FilterChip(selected = serviceType == s, onClick = { serviceType = s }, label = { Text(s) })
                        }
                    }
                    Text("Restaurante parceiro", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(partners) { r ->
                            FilterChip(selected = selectedPartner == r.name, onClick = { selectedPartner = r.name }, label = { Text(r.name) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = headcount, onValueChange = { headcount = it }, label = { Text("Nº pessoas") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = budget, onValueChange = { budget = it }, label = { Text("Orçamento (Kz)") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Data pretendida") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = details, onValueChange = { details = it }, label = { Text("Detalhes / requisitos alimentares") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            if (company.isNotBlank()) {
                                onSubmitRequest(
                                    CorporateRequestEntity(
                                        companyName = company.trim(),
                                        contactName = contact.ifBlank { "Equipa B2B" },
                                        phone = phone,
                                        serviceType = serviceType,
                                        restaurantName = selectedPartner,
                                        headcount = headcount.toIntOrNull() ?: 20,
                                        budgetKz = budget.toIntOrNull() ?: 100000,
                                        preferredDate = date,
                                        details = details.ifBlank { "Solicitação de proposta padrão." }
                                    )
                                )
                                company = ""; contact = ""; details = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Enviar Solicitação B2B", color = Color.White)
                    }
                }
            }

            item {
                Text("Histórico de Pedidos (${requests.size})", style = MaterialTheme.typography.titleLarge)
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
                        Text("${req.headcount} pessoas • ${formatKz(req.budgetKz)} • ${req.preferredDate}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
