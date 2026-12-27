package com.example.util

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Structured city entry with real coordinates for instant distance calculation worldwide.
 */
data class CityLocation(
    val label: String,
    val countryCode: String,
    val provinceOrRegion: String,
    val latitude: Double,
    val longitude: Double
)

/**
 * Primary supported operating markets: South Africa (ZA), Mozambique (MZ), and Angola (AO),
 * plus global discovery support for users anywhere in the world.
 */
enum class MarketRegion(
    val code: String,
    val flagEmoji: String,
    val nameEn: String,
    val namePt: String,
    val nameFr: String,
    val defaultCurrency: CurrencyCode,
    val defaultLanguage: AppLanguage,
    val dialingCode: String,
    val defaultCity: String,
    val defaultLat: Double,
    val defaultLng: Double,
    val taxIdLabelEn: String,
    val taxIdLabelPt: String,
    val taxIdLabelFr: String,
    val privacyRegulatorEn: String,
    val privacyRegulatorPt: String,
    val privacyRegulatorFr: String,
    val bankHintPlaceholderEn: String,
    val bankHintPlaceholderPt: String,
    val neighborhoods: List<String>,
    val provinces: List<String>
) {
    SOUTH_AFRICA(
        code = "ZA",
        flagEmoji = "🇿🇦",
        nameEn = "South Africa",
        namePt = "África do Sul",
        nameFr = "Afrique du Sud",
        defaultCurrency = CurrencyCode.ZAR,
        defaultLanguage = AppLanguage.ENGLISH,
        dialingCode = "+27",
        defaultCity = "Johannesburg",
        defaultLat = -26.2041,
        defaultLng = 28.0473,
        taxIdLabelEn = "CIPC / SARS Tax No.",
        taxIdLabelPt = "N.º Fiscal (CIPC / SARS)",
        taxIdLabelFr = "N° fiscal (CIPC / SARS)",
        privacyRegulatorEn = "POPIA (Information Regulator SA)",
        privacyRegulatorPt = "POPIA (Regulador de Informação da África do Sul)",
        privacyRegulatorFr = "POPIA (Afrique du Sud)",
        bankHintPlaceholderEn = "e.g. FNB / Standard Bank / Capitec EFT or PayFast ID",
        bankHintPlaceholderPt = "ex: Conta EFT (FNB / Standard Bank / Capitec) ou PayFast",
        neighborhoods = listOf(
            "Sandton — Johannesburg",
            "Rosebank — Johannesburg",
            "Maboneng — Johannesburg",
            "V&A Waterfront — Cape Town",
            "Camps Bay — Cape Town",
            "Kloof Street — Cape Town",
            "Umhlanga — Durban",
            "Florida Road — Durban",
            "Menlyn — Pretoria",
            "Gqeberha (Port Elizabeth)",
            "Bloemfontein",
            "Stellenbosch",
            "East London",
            "Polokwane",
            "Nelspruit (Mbombela)"
        ),
        provinces = listOf(
            "Gauteng — ZA (Active)",
            "Western Cape — ZA (Active)",
            "KwaZulu-Natal — ZA (Active)",
            "Eastern Cape — ZA (Expansion)",
            "Maputo Cidade — MZ (Active)",
            "Maputo Província — MZ (Active)",
            "Sofala / Beira — MZ (Active)",
            "Nampula / Nacala — MZ (Active)",
            "Inhambane / Gaza — MZ (Expansion)",
            "Tete / Zambézia / Manica — MZ (Expansion)",
            "Cabo Delgado / Niassa — MZ (Expansion)",
            "Luanda — AO (Active)",
            "Benguela / Lobito — AO (Active)",
            "Huambo / Huíla — AO (Active)",
            "Cabinda / Zaire — AO (Expansion)",
            "Malanje / Namibe / Bié — AO (Expansion)"
        )
    ),
    MOZAMBIQUE(
        code = "MZ",
        flagEmoji = "🇲🇿",
        nameEn = "Mozambique",
        namePt = "Moçambique",
        nameFr = "Mozambique",
        defaultCurrency = CurrencyCode.MZN,
        defaultLanguage = AppLanguage.PORTUGUESE,
        dialingCode = "+258",
        defaultCity = "Maputo",
        defaultLat = -25.9692,
        defaultLng = 32.5732,
        taxIdLabelEn = "NUIT (Tax ID — AT)",
        taxIdLabelPt = "NUIT (Autoridade Tributária)",
        taxIdLabelFr = "NUIT (Administration fiscale)",
        privacyRegulatorEn = "Mozambique Data Protection Framework",
        privacyRegulatorPt = "Quadro de Protecção de Dados de Moçambique",
        privacyRegulatorFr = "Cadre de protection des données du Mozambique",
        bankHintPlaceholderEn = "e.g. M-Pesa +258 84..., e-Mola +258 86..., or NIB",
        bankHintPlaceholderPt = "ex: M-Pesa +258 84..., e-Mola +258 86... ou NIB (BIM/BCI)",
        neighborhoods = listOf(
            "Polana — Maputo",
            "Sommerschield — Maputo",
            "Baixa — Maputo",
            "Costa do Sol — Maputo",
            "Ponta Vermelha — Maputo",
            "Matola",
            "Xai-Xai",
            "Inhambane",
            "Maxixe",
            "Vilankulo",
            "Beira (Macuti / Centro)",
            "Dondo",
            "Chimoio",
            "Tete",
            "Quelimane",
            "Mocuba",
            "Nampula",
            "Nacala",
            "Pemba",
            "Montepuez",
            "Lichinga",
            "Cuamba"
        ),
        provinces = listOf(
            "Maputo Cidade — MZ (Active)",
            "Maputo Província — MZ (Active)",
            "Gaza (Xai-Xai) — MZ (Expansion)",
            "Inhambane / Vilankulo — MZ (Expansion)",
            "Sofala (Beira / Dondo) — MZ (Active)",
            "Manica (Chimoio) — MZ (Expansion)",
            "Tete — MZ (Expansion)",
            "Zambézia (Quelimane / Mocuba) — MZ (Expansion)",
            "Nampula / Nacala — MZ (Active)",
            "Cabo Delgado (Pemba / Montepuez) — MZ (Expansion)",
            "Niassa (Lichinga / Cuamba) — MZ (Expansion)"
        )
    ),
    ANGOLA(
        code = "AO",
        flagEmoji = "🇦🇴",
        nameEn = "Angola",
        namePt = "Angola",
        nameFr = "Angola",
        defaultCurrency = CurrencyCode.AOA,
        defaultLanguage = AppLanguage.PORTUGUESE,
        dialingCode = "+244",
        defaultCity = "Luanda",
        defaultLat = -8.8390,
        defaultLng = 13.2894,
        taxIdLabelEn = "NIF (Tax ID — AGT)",
        taxIdLabelPt = "NIF (Administração Geral Tributária)",
        taxIdLabelFr = "NIF (Administration fiscale)",
        privacyRegulatorEn = "APD Angola (Data Protection Agency)",
        privacyRegulatorPt = "APD Angola (Agência de Protecção de Dados)",
        privacyRegulatorFr = "APD Angola (Agence de protection des données)",
        bankHintPlaceholderEn = "e.g. IBAN AO06..., BAI / BFA / BIC, or Multicaixa Express",
        bankHintPlaceholderPt = "ex: IBAN AO06..., BAI / BFA / BIC ou Multicaixa Express",
        neighborhoods = listOf(
            "Ingombota — Luanda",
            "Ilha do Cabo — Luanda",
            "Miramar — Luanda",
            "Maianga — Luanda",
            "Talatona — Luanda",
            "Kilamba — Luanda",
            "Viana — Luanda",
            "Benguela",
            "Lobito",
            "Huambo",
            "Lubango",
            "Cabinda",
            "Soyo",
            "Mbanza-Kongo",
            "Uíge",
            "Malanje",
            "Namibe (Moçâmedes)",
            "Kuito (Cuíto)",
            "Menongue",
            "Saurimo",
            "Dundo",
            "Ndalatando",
            "Sumbe",
            "Luena",
            "Ondjiva",
            "Caxito"
        ),
        provinces = listOf(
            "Luanda — AO (Active)",
            "Benguela / Lobito — AO (Active)",
            "Huambo — AO (Active)",
            "Huíla (Lubango) — AO (Active)",
            "Cabinda — AO (Expansion)",
            "Zaire (Soyo / Mbanza-Kongo) — AO (Expansion)",
            "Uíge — AO (Expansion)",
            "Malanje — AO (Expansion)",
            "Namibe — AO (Expansion)",
            "Bié (Kuito) — AO (Expansion)",
            "Cuando Cubango (Menongue) — AO (Expansion)",
            "Lunda Sul (Saurimo) — AO (Expansion)",
            "Lunda Norte (Dundo) — AO (Expansion)",
            "Cuanza Norte (Ndalatando) — AO (Expansion)",
            "Cuanza Sul (Sumbe) — AO (Expansion)",
            "Moxico (Luena) — AO (Expansion)",
            "Cunene (Ondjiva) — AO (Expansion)",
            "Bengo (Caxito) — AO (Expansion)"
        )
    );

    fun displayName(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> nameEn
        AppLanguage.PORTUGUESE -> namePt
        AppLanguage.FRENCH -> nameFr
    }

    companion object {
        fun fromRaw(raw: String?): MarketRegion {
            val normalized = raw?.trim()?.uppercase().orEmpty()
            return when {
                normalized == "AO" || normalized.startsWith("ANG") -> ANGOLA
                normalized == "MZ" || normalized.startsWith("MOZ") -> MOZAMBIQUE
                normalized == "ZA" || normalized.startsWith("SOUTH") || normalized.startsWith("SA") -> SOUTH_AFRICA
                else -> SOUTH_AFRICA
            }
        }

        fun fromCurrency(currency: CurrencyCode): MarketRegion = when (currency) {
            CurrencyCode.MZN -> MOZAMBIQUE
            CurrencyCode.AOA -> ANGOLA
            else -> SOUTH_AFRICA
        }

        val allNeighborhoods: List<String> =
            SOUTH_AFRICA.neighborhoods + MOZAMBIQUE.neighborhoods + ANGOLA.neighborhoods

        val allProvinces: List<String> =
            (SOUTH_AFRICA.provinces + MOZAMBIQUE.provinces + ANGOLA.provinces).distinct()

        /**
         * Complete catalog of major cities with real GPS coordinates across South Africa,
         * Mozambique, Angola, and major Global cities.
         */
        val southAfricaCities: List<CityLocation> = listOf(
            CityLocation("Sandton — Johannesburg", "ZA", "Gauteng", -26.1076, 28.0567),
            CityLocation("Rosebank — Johannesburg", "ZA", "Gauteng", -26.1462, 28.0416),
            CityLocation("Maboneng — Johannesburg", "ZA", "Gauteng", -26.2044, 28.0598),
            CityLocation("V&A Waterfront — Cape Town", "ZA", "Western Cape", -33.9036, 18.4209),
            CityLocation("Camps Bay — Cape Town", "ZA", "Western Cape", -33.9508, 18.3776),
            CityLocation("Kloof Street — Cape Town", "ZA", "Western Cape", -33.9301, 18.4090),
            CityLocation("Umhlanga — Durban", "ZA", "KwaZulu-Natal", -29.7277, 31.0846),
            CityLocation("Florida Road — Durban", "ZA", "KwaZulu-Natal", -29.8328, 31.0110),
            CityLocation("Menlyn — Pretoria", "ZA", "Gauteng", -25.7824, 28.2752),
            CityLocation("Gqeberha (Port Elizabeth)", "ZA", "Eastern Cape", -33.9608, 25.6022),
            CityLocation("Bloemfontein", "ZA", "Free State", -29.0852, 26.1596),
            CityLocation("Stellenbosch", "ZA", "Western Cape", -33.9321, 18.8602),
            CityLocation("East London", "ZA", "Eastern Cape", -33.0153, 27.9116),
            CityLocation("Polokwane", "ZA", "Limpopo", -23.9045, 29.4689),
            CityLocation("Nelspruit (Mbombela)", "ZA", "Mpumalanga", -25.4753, 30.9694)
        )

        val mozambiqueCities: List<CityLocation> = listOf(
            CityLocation("Polana — Maputo", "MZ", "Maputo Cidade", -25.9679, 32.5936),
            CityLocation("Sommerschield — Maputo", "MZ", "Maputo Cidade", -25.9558, 32.5944),
            CityLocation("Baixa — Maputo", "MZ", "Maputo Cidade", -25.9692, 32.5732),
            CityLocation("Costa do Sol — Maputo", "MZ", "Maputo Cidade", -25.9255, 32.6330),
            CityLocation("Ponta Vermelha — Maputo", "MZ", "Maputo Cidade", -25.9746, 32.5877),
            CityLocation("Matola", "MZ", "Maputo Província", -25.9622, 32.4589),
            CityLocation("Xai-Xai", "MZ", "Gaza", -25.0519, 33.6442),
            CityLocation("Inhambane", "MZ", "Inhambane", -23.8650, 35.3833),
            CityLocation("Maxixe", "MZ", "Inhambane", -23.8597, 35.3472),
            CityLocation("Vilankulo", "MZ", "Inhambane", -22.0086, 35.3183),
            CityLocation("Beira (Macuti / Centro)", "MZ", "Sofala", -19.8436, 34.8389),
            CityLocation("Dondo", "MZ", "Sofala", -19.6094, 34.7431),
            CityLocation("Chimoio", "MZ", "Manica", -19.1164, 33.4833),
            CityLocation("Tete", "MZ", "Tete", -16.1564, 33.5867),
            CityLocation("Quelimane", "MZ", "Zambézia", -17.8786, 36.8883),
            CityLocation("Mocuba", "MZ", "Zambézia", -16.8392, 36.9856),
            CityLocation("Nampula", "MZ", "Nampula", -15.1165, 39.2666),
            CityLocation("Nacala", "MZ", "Nampula", -14.5626, 40.6854),
            CityLocation("Pemba", "MZ", "Cabo Delgado", -12.9740, 40.5178),
            CityLocation("Montepuez", "MZ", "Cabo Delgado", -13.1256, 38.9997),
            CityLocation("Lichinga", "MZ", "Niassa", -13.3128, 35.2406),
            CityLocation("Cuamba", "MZ", "Niassa", -14.8031, 36.5372)
        )

        val angolaCities: List<CityLocation> = listOf(
            CityLocation("Ingombota — Luanda", "AO", "Luanda", -8.8147, 13.2302),
            CityLocation("Ilha do Cabo — Luanda", "AO", "Luanda", -8.7850, 13.2130),
            CityLocation("Miramar — Luanda", "AO", "Luanda", -8.8036, 13.2494),
            CityLocation("Maianga — Luanda", "AO", "Luanda", -8.8312, 13.2345),
            CityLocation("Talatona — Luanda", "AO", "Luanda", -8.9185, 13.1840),
            CityLocation("Kilamba — Luanda", "AO", "Luanda", -8.9958, 13.2683),
            CityLocation("Viana — Luanda", "AO", "Luanda", -8.9036, 13.3746),
            CityLocation("Benguela", "AO", "Benguela", -12.5763, 13.4055),
            CityLocation("Lobito", "AO", "Benguela", -12.3644, 13.5360),
            CityLocation("Huambo", "AO", "Huambo", -12.7761, 15.7392),
            CityLocation("Lubango", "AO", "Huíla", -14.9172, 13.4925),
            CityLocation("Cabinda", "AO", "Cabinda", -5.5500, 12.2000),
            CityLocation("Soyo", "AO", "Zaire", -6.1349, 12.3689),
            CityLocation("Mbanza-Kongo", "AO", "Zaire", -6.2670, 14.2401),
            CityLocation("Uíge", "AO", "Uíge", -7.6087, 15.0613),
            CityLocation("Malanje", "AO", "Malanje", -9.5402, 16.3410),
            CityLocation("Namibe (Moçâmedes)", "AO", "Namibe", -15.1961, 12.1522),
            CityLocation("Kuito (Cuíto)", "AO", "Bié", -12.3833, 16.9333),
            CityLocation("Menongue", "AO", "Cuando Cubango", -14.6585, 17.6910),
            CityLocation("Saurimo", "AO", "Lunda Sul", -9.6608, 20.3916),
            CityLocation("Dundo", "AO", "Lunda Norte", -7.3800, 20.8347),
            CityLocation("Ndalatando", "AO", "Cuanza Norte", -9.2978, 14.9116),
            CityLocation("Sumbe", "AO", "Cuanza Sul", -11.2061, 13.8437),
            CityLocation("Luena", "AO", "Moxico", -11.7833, 19.9167),
            CityLocation("Ondjiva", "AO", "Cunene", -17.0667, 15.7333),
            CityLocation("Caxito", "AO", "Bengo", -8.5785, 13.6643)
        )

        val globalCities: List<CityLocation> = listOf(
            CityLocation("Lisbon, Portugal", "GLOBAL", "Europe", 38.7223, -9.1393),
            CityLocation("Porto, Portugal", "GLOBAL", "Europe", 41.1579, -8.6291),
            CityLocation("London, United Kingdom", "GLOBAL", "Europe", 51.5072, -0.1276),
            CityLocation("Paris, France", "GLOBAL", "Europe", 48.8566, 2.3522),
            CityLocation("Madrid, Spain", "GLOBAL", "Europe", 40.4168, -3.7038),
            CityLocation("Windhoek, Namibia", "GLOBAL", "Southern Africa", -22.5609, 17.0658),
            CityLocation("Gaborone, Botswana", "GLOBAL", "Southern Africa", -24.6282, 25.9231),
            CityLocation("Harare, Zimbabwe", "GLOBAL", "Southern Africa", -17.8252, 31.0335),
            CityLocation("Lusaka, Zambia", "GLOBAL", "Southern Africa", -15.3875, 28.3228),
            CityLocation("Nairobi, Kenya", "GLOBAL", "East Africa", -1.2921, 36.8219),
            CityLocation("Lagos, Nigeria", "GLOBAL", "West Africa", 6.5244, 3.3792),
            CityLocation("São Paulo, Brazil", "GLOBAL", "Americas", -23.5505, -46.6333),
            CityLocation("New York, United States", "GLOBAL", "Americas", 40.7128, -74.0060),
            CityLocation("Toronto, Canada", "GLOBAL", "Americas", 43.6532, -79.3832),
            CityLocation("Dubai, UAE", "GLOBAL", "Middle East", 25.2048, 55.2708)
        )

        val allCities: List<CityLocation> =
            southAfricaCities + mozambiqueCities + angolaCities + globalCities
    }
}

val LocalAppMarket = staticCompositionLocalOf { MarketRegion.SOUTH_AFRICA }

/**
 * Fallback normalized map pin coordinates for Southern African dining hubs
 * (South Africa, Mozambique, Angola) when a partner venue has not saved exact GPS coordinates yet.
 */
fun fallbackMapCoords(neighborhood: String): Pair<Float, Float> = when {
    // South Africa
    neighborhood.contains("V&A", true) || neighborhood.contains("Waterfront", true) -> 0.16f to 0.78f
    neighborhood.contains("Camps Bay", true) -> 0.12f to 0.84f
    neighborhood.contains("Kloof", true) || neighborhood.contains("Cape Town", true) || neighborhood.contains("Stellenbosch", true) -> 0.20f to 0.82f
    neighborhood.contains("Sandton", true) -> 0.50f to 0.42f
    neighborhood.contains("Rosebank", true) -> 0.46f to 0.46f
    neighborhood.contains("Maboneng", true) || neighborhood.contains("Johannesburg", true) -> 0.52f to 0.52f
    neighborhood.contains("Menlyn", true) || neighborhood.contains("Pretoria", true) -> 0.54f to 0.36f
    neighborhood.contains("Umhlanga", true) || neighborhood.contains("Florida", true) || neighborhood.contains("Durban", true) -> 0.68f to 0.68f
    neighborhood.contains("Gqeberha", true) || neighborhood.contains("Port Elizabeth", true) -> 0.44f to 0.82f
    neighborhood.contains("Bloemfontein", true) -> 0.48f to 0.64f
    // Mozambique
    neighborhood.contains("Costa do Sol", true) -> 0.86f to 0.40f
    neighborhood.contains("Polana", true) || neighborhood.contains("Sommerschield", true) -> 0.82f to 0.46f
    neighborhood.contains("Baixa", true) || neighborhood.contains("Ponta Vermelha", true) || neighborhood.contains("Maputo", true) -> 0.79f to 0.50f
    neighborhood.contains("Matola", true) -> 0.75f to 0.52f
    neighborhood.contains("Xai-Xai", true) || neighborhood.contains("Inhambane", true) || neighborhood.contains("Maxixe", true) || neighborhood.contains("Vilankulo", true) -> 0.87f to 0.34f
    neighborhood.contains("Beira", true) || neighborhood.contains("Macuti", true) || neighborhood.contains("Dondo", true) || neighborhood.contains("Chimoio", true) -> 0.88f to 0.24f
    neighborhood.contains("Tete", true) || neighborhood.contains("Quelimane", true) || neighborhood.contains("Mocuba", true) -> 0.86f to 0.18f
    neighborhood.contains("Nampula", true) || neighborhood.contains("Nacala", true) || neighborhood.contains("Pemba", true) || neighborhood.contains("Lichinga", true) -> 0.90f to 0.12f
    // Angola
    neighborhood.contains("Ilha do Cabo", true) -> 0.14f to 0.14f
    neighborhood.contains("Ingombota", true) || neighborhood.contains("Miramar", true) || neighborhood.contains("Maianga", true) || neighborhood.contains("Luanda", true) -> 0.18f to 0.18f
    neighborhood.contains("Talatona", true) || neighborhood.contains("Kilamba", true) || neighborhood.contains("Viana", true) -> 0.22f to 0.22f
    neighborhood.contains("Cabinda", true) || neighborhood.contains("Soyo", true) || neighborhood.contains("Mbanza", true) -> 0.16f to 0.08f
    neighborhood.contains("Benguela", true) || neighborhood.contains("Lobito", true) || neighborhood.contains("Sumbe", true) -> 0.18f to 0.28f
    neighborhood.contains("Huambo", true) || neighborhood.contains("Kuito", true) || neighborhood.contains("Luena", true) -> 0.28f to 0.26f
    neighborhood.contains("Lubango", true) || neighborhood.contains("Namibe", true) || neighborhood.contains("Ondjiva", true) || neighborhood.contains("Menongue", true) -> 0.22f to 0.36f
    else -> 0.50f to 0.50f
}
