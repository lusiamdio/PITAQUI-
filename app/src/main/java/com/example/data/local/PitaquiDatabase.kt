package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.AdminRole
import com.example.data.model.AuditLogEntity
import com.example.data.model.CorporateRequestEntity
import com.example.data.model.FavoriteEntity
import com.example.data.model.MenuItemEntity
import com.example.data.model.NotificationEntity
import com.example.data.model.PromotionEntity
import com.example.data.model.ReservationEntity
import com.example.data.model.ReservationStatus
import com.example.data.model.RestaurantEntity
import com.example.data.model.ReviewEntity
import com.example.data.model.SubscriptionConfigEntity
import com.example.data.model.SubscriptionPlan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Database(
    entities = [
        RestaurantEntity::class,
        MenuItemEntity::class,
        ReservationEntity::class,
        PromotionEntity::class,
        ReviewEntity::class,
        FavoriteEntity::class,
        NotificationEntity::class,
        CorporateRequestEntity::class,
        AuditLogEntity::class,
        SubscriptionConfigEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class PitaquiDatabase : RoomDatabase() {
    abstract fun pitaquiDao(): PitaquiDao

    companion object {
        @Volatile
        private var INSTANCE: PitaquiDatabase? = null

        fun getInstance(context: Context): PitaquiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PitaquiDatabase::class.java,
                    "pitaqui_local.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

object DemoDataSeeder {
    suspend fun seedIfEmpty(dao: PitaquiDao) = withContext(Dispatchers.IO) {
        if (dao.countRestaurants() > 0) return@withContext

        val r1 = dao.insertRestaurant(
            RestaurantEntity(
                name = "Casa da Muamba (Demo)",
                ownerName = "Helena Mateus",
                phone = "+244 923 410 112",
                email = "contato@casadamuamba.demo",
                nif = "5412009811",
                municipality = "Luanda",
                neighborhood = "Ingombota",
                address = "Rua Rei Katyavala, 42 — Ingombota",
                latitude = -8.8147,
                longitude = 13.2302,
                distanceKm = 0.8,
                category = "Comida Tradicional",
                specialty = "Muamba, Calulu e Funge Fresco",
                description = "Cozinha tradicional angolana com toque contemporâneo no coração da Ingombota. Pratos preparados diariamente com ingredientes locais frescos.",
                openingHours = "11:00 — 22:30",
                priceBand = "3 500 — 7 500 Kz",
                avgPriceKz = 4800,
                rating = 4.9,
                reviewCount = 3,
                isOpen = true,
                isSponsored = true,
                isApproved = true,
                imageKey = "muamba",
                capacity = 44,
                subscriptionPlan = SubscriptionPlan.PREMIUM.name,
                viewsCount = 1480
            )
        )
        val r2 = dao.insertRestaurant(
            RestaurantEntity(
                name = "Terraço da Ilha (Demo)",
                ownerName = "Carlos Domingos",
                phone = "+244 924 551 208",
                email = "reservas@terracodailha.demo",
                nif = "5409981203",
                municipality = "Luanda",
                neighborhood = "Ilha do Cabo",
                address = "Av. Murtala Mohamed, 118 — Ilha de Luanda",
                latitude = -8.7892,
                longitude = 13.2284,
                distanceKm = 2.4,
                category = "Peixe e Marisco",
                specialty = "Arroz de Marisco e Grelhados do Mar",
                description = "Esplanada virada para a Baía de Luanda com peixe fresco do dia, lagosta grelhada e pôr-do-sol inesquecível.",
                openingHours = "12:00 — 23:30",
                priceBand = "6 500 — 15 000 Kz",
                avgPriceKz = 9200,
                rating = 4.8,
                reviewCount = 2,
                isOpen = true,
                isSponsored = true,
                isApproved = true,
                imageKey = "hero_luanda",
                capacity = 60,
                subscriptionPlan = SubscriptionPlan.PREMIUM.name,
                viewsCount = 1820
            )
        )
        val r3 = dao.insertRestaurant(
            RestaurantEntity(
                name = "Sabor do Mufete (Demo)",
                ownerName = "Manuel Tavares",
                phone = "+244 931 208 441",
                email = "ola@sabordomufete.demo",
                nif = "5411223344",
                municipality = "Luanda",
                neighborhood = "Maianga",
                address = "Rua Comandante Valódia, 77 — Maianga",
                latitude = -8.8260,
                longitude = 13.2355,
                distanceKm = 1.5,
                category = "Comida Tradicional",
                specialty = "Mufete Clássico e Feijão de Óleo de Palma",
                description = "Ambiente acolhedor especializado no autêntico mufete luandense, peixe assado na brasa e acompanhamentos tradicionais.",
                openingHours = "11:30 — 21:00",
                priceBand = "3 200 — 6 000 Kz",
                avgPriceKz = 4200,
                rating = 4.7,
                reviewCount = 2,
                isOpen = true,
                isSponsored = false,
                isApproved = true,
                imageKey = "mufete",
                capacity = 36,
                subscriptionPlan = SubscriptionPlan.PROFESSIONAL.name,
                viewsCount = 940
            )
        )
        val r4 = dao.insertRestaurant(
            RestaurantEntity(
                name = "Brasa do Miramar (Demo)",
                ownerName = "Sofia Kialunda",
                phone = "+244 912 330 884",
                email = "equipa@brasadomiramar.demo",
                nif = "5403319901",
                municipality = "Luanda",
                neighborhood = "Miramar",
                address = "Rua Eduardo Mondlane, 19 — Miramar",
                latitude = -8.8035,
                longitude = 13.2490,
                distanceKm = 1.9,
                category = "Churrascarias",
                specialty = "Picanha na Brasa e Frango Peri-Peri",
                description = "Churrascaria moderna com carnes seleccionadas, petiscos para partilhar, molhos da casa e transmissões de jogos ao vivo.",
                openingHours = "12:00 — 23:00",
                priceBand = "4 500 — 11 000 Kz",
                avgPriceKz = 6800,
                rating = 4.6,
                reviewCount = 1,
                isOpen = true,
                isSponsored = false,
                isApproved = true,
                imageKey = "churrasco",
                capacity = 52,
                subscriptionPlan = SubscriptionPlan.PROFESSIONAL.name,
                viewsCount = 760
            )
        )
        val r5 = dao.insertRestaurant(
            RestaurantEntity(
                name = "Marisqueira Baía Sul (Demo)",
                ownerName = "Pedro Ngunza",
                phone = "+244 929 770 118",
                email = "mesa@baiasul.demo",
                nif = "5418802291",
                municipality = "Belas",
                neighborhood = "Talatona",
                address = "Via AL15, Condomínio Sol — Talatona",
                latitude = -8.9182,
                longitude = 13.1973,
                distanceKm = 6.2,
                category = "Peixe e Marisco",
                specialty = "Arroz de Marisco em Panela de Barro",
                description = "Referência em Talatona para almoços de negócios, jantares em família e mariscos frescos da costa angolana.",
                openingHours = "12:00 — 22:00",
                priceBand = "5 500 — 13 500 Kz",
                avgPriceKz = 8400,
                rating = 4.7,
                reviewCount = 1,
                isOpen = true,
                isSponsored = false,
                isApproved = true,
                imageKey = "marisco",
                capacity = 40,
                subscriptionPlan = SubscriptionPlan.STARTER.name,
                viewsCount = 610
            )
        )
        val r6 = dao.insertRestaurant(
            RestaurantEntity(
                name = "Cantina Kilamba Express (Demo)",
                ownerName = "Joana Félix",
                phone = "+244 940 120 554",
                email = "info@kilambaexpress.demo",
                nif = "5415510099",
                municipality = "Belas",
                neighborhood = "Kilamba",
                address = "Bloco D, Loja 12 — Centralidade do Kilamba",
                latitude = -8.9990,
                longitude = 13.2650,
                distanceKm = 8.9,
                category = "Fast Food",
                specialty = "Hambúrgueres Artesanais & Combos",
                description = "Refeições rápidas, hambúrgueres grelhados e menus económicos pensados para o dia-a-dia de famílias e estudantes.",
                openingHours = "10:00 — 22:00",
                priceBand = "2 200 — 4 800 Kz",
                avgPriceKz = 3200,
                rating = 4.5,
                reviewCount = 1,
                isOpen = false,
                isSponsored = false,
                isApproved = true,
                imageKey = "churrasco",
                capacity = 30,
                subscriptionPlan = SubscriptionPlan.STARTER.name,
                viewsCount = 415
            )
        )
        // Pending approval restaurant for Super Admin demo workflow
        dao.insertRestaurant(
            RestaurantEntity(
                name = "Pastelaria & Café Alvalade (Demo)",
                ownerName = "Teresa Gaspar",
                phone = "+244 926 300 412",
                email = "teresa@cafealvalade.demo",
                nif = "5419901122",
                municipality = "Luanda",
                neighborhood = "Alvalade",
                address = "Rua Comandante Gika, 88 — Alvalade",
                latitude = -8.8312,
                longitude = 13.2412,
                distanceKm = 2.1,
                category = "Pastelarias",
                specialty = "Pequenos-almoços e Pastelaria Fina",
                description = "Aguardando aprovação administrativa. Cafetaria acolhedora com café angolano do Uíge, bolos caseiros e snacks executivos.",
                openingHours = "07:00 — 19:30",
                priceBand = "1 500 — 4 000 Kz",
                avgPriceKz = 2600,
                rating = 4.6,
                reviewCount = 0,
                isOpen = true,
                isSponsored = false,
                isApproved = false,
                imageKey = "hero_luanda",
                capacity = 24,
                subscriptionPlan = SubscriptionPlan.STARTER.name,
                viewsCount = 45
            )
        )

        val items = listOf(
            // Casa da Muamba
            MenuItemEntity(
                restaurantId = r1, restaurantName = "Casa da Muamba (Demo)",
                category = "Pratos tradicionais", name = "Muamba de Galinha com Funge",
                description = "Galinha estufada lentamente em dendém, quiabos frescos e ginguba, servida com funge de bombó quentinho.",
                priceKz = 4500, isAvailable = true,
                ingredients = "Galinha, óleo de palma, quiabo, alho, fuba de mandioca",
                allergens = "Ginguba (amendoim)",
                imageKey = "muamba", isDailyDish = true, dailyStock = 14,
                dailyTimeWindow = "11:30 — 15:30", viewsCount = 420
            ),
            MenuItemEntity(
                restaurantId = r1, restaurantName = "Casa da Muamba (Demo)",
                category = "Pratos tradicionais", name = "Calulu de Peixe Fresco",
                description = "Peixe seco e fresco cozinhado com gimboa, beringela, quiabo e óleo de palma aromático.",
                priceKz = 4800, isAvailable = true,
                ingredients = "Peixe corvina, gimboa, quiabo, cebola, beringela",
                allergens = "Peixe",
                imageKey = "mufete", isDailyDish = true, dailyStock = 4,
                dailyTimeWindow = "12:00 — 15:00", viewsCount = 310
            ),
            MenuItemEntity(
                restaurantId = r1, restaurantName = "Casa da Muamba (Demo)",
                category = "Entradas", name = "Kizaka com Ginguba",
                description = "Folhas de mandioca salteadas com creme ligeiro de ginguba torrada e malagueta opcional.",
                priceKz = 1800, isAvailable = true,
                ingredients = "Folha de mandioca, ginguba, cebola", allergens = "Amendoim",
                imageKey = "muamba", viewsCount = 140
            ),
            MenuItemEntity(
                restaurantId = r1, restaurantName = "Casa da Muamba (Demo)",
                category = "Bebidas", name = "Sumo Natural de Múcua",
                description = "Refrescante sumo artesanal de múcua bem fresco.",
                priceKz = 950, isAvailable = true,
                ingredients = "Polpa de múcua, água filtrada, açúcar mascavado",
                imageKey = "hero_luanda", viewsCount = 195
            ),
            MenuItemEntity(
                restaurantId = r1, restaurantName = "Casa da Muamba (Demo)",
                category = "Sobremesas", name = "Cocada Amarela Caseira",
                description = "Doce tradicional angolano de coco ralado e gema, servido com canela.",
                priceKz = 1500, isAvailable = true,
                ingredients = "Coco fresco, gemas, açúcar", allergens = "Ovos",
                imageKey = "hero_luanda", viewsCount = 110
            ),
            // Terraço da Ilha
            MenuItemEntity(
                restaurantId = r2, restaurantName = "Terraço da Ilha (Demo)",
                category = "Pratos principais", name = "Arroz de Marisco à Luanda",
                description = "Arroz caldoso em panela de barro com camarão tigre, mexilhão, lulas e coentros frescos.",
                priceKz = 9500, isAvailable = true,
                ingredients = "Camarão, mexilhão, lulas, arroz carolino, coentros",
                allergens = "Marisco, crustáceos",
                imageKey = "marisco", isDailyDish = true, dailyStock = 8,
                dailyTimeWindow = "12:00 — 16:00", viewsCount = 530
            ),
            MenuItemEntity(
                restaurantId = r2, restaurantName = "Terraço da Ilha (Demo)",
                category = "Pratos principais", name = "Peixe Grelhado com Batata-Doce",
                description = "Garoupa fresca grelhada no carvão com limão, batata-doce assada e legumes da época.",
                priceKz = 7800, isAvailable = true,
                ingredients = "Garoupa fresca, batata-doce, limão, azeite",
                allergens = "Peixe",
                imageKey = "mufete", viewsCount = 290
            ),
            MenuItemEntity(
                restaurantId = r2, restaurantName = "Terraço da Ilha (Demo)",
                category = "Combos", name = "Combo Baía para 2",
                description = "Arroz de marisco para duas pessoas + 2 sumos naturais ou águas + entrada de camarão ao alho.",
                priceKz = 17500, isAvailable = true,
                ingredients = "Camarão, mariscos, arroz, pão torrado",
                allergens = "Marisco, glúten",
                imageKey = "hero_luanda", viewsCount = 240
            ),
            // Sabor do Mufete
            MenuItemEntity(
                restaurantId = r3, restaurantName = "Sabor do Mufete (Demo)",
                category = "Pratos tradicionais", name = "Mufete Completo",
                description = "Peixe cacusso grelhado, mandioca cozida, batata-doce, banana pão frita, feijão de óleo de palma e vinagrete.",
                priceKz = 3900, isAvailable = true,
                ingredients = "Cacusso, mandioca, batata-doce, banana pão, feijão, dendém",
                allergens = "Peixe",
                imageKey = "mufete", isDailyDish = true, dailyStock = 3,
                dailyTimeWindow = "11:30 — 15:30", viewsCount = 490
            ),
            MenuItemEntity(
                restaurantId = r3, restaurantName = "Sabor do Mufete (Demo)",
                category = "Pratos tradicionais", name = "Feijão de Óleo de Palma & Funge",
                description = "Porção generosa de feijão bem apurado em óleo de palma acompanhado de funge ou arroz.",
                priceKz = 2800, isAvailable = true,
                ingredients = "Feijão macunde, óleo de palma, cebola, funge",
                imageKey = "muamba", isDailyDish = true, dailyStock = 18,
                dailyTimeWindow = "11:30 — 16:00", viewsCount = 215
            ),
            // Brasa do Miramar
            MenuItemEntity(
                restaurantId = r4, restaurantName = "Brasa do Miramar (Demo)",
                category = "Pratos principais", name = "Tábua de Churrasco Misto",
                description = "Picanha laminada, frango peri-peri na brasa, pimentos assados, batatas fritas estaladiças e molho verde.",
                priceKz = 6500, isAvailable = true,
                ingredients = "Picanha bovina, frango, pimentos, batata, ervas",
                imageKey = "churrasco", isDailyDish = true, dailyStock = 9,
                dailyTimeWindow = "12:00 — 22:00", viewsCount = 380
            ),
            MenuItemEntity(
                restaurantId = r4, restaurantName = "Brasa do Miramar (Demo)",
                category = "Combos", name = "Executivo da Brasa",
                description = "Meio frango grelhado + arroz de alho + salada + bebida fresca de 330ml.",
                priceKz = 4200, isAvailable = true,
                ingredients = "Frango, alho, arroz, alface, tomate",
                imageKey = "churrasco", isDailyDish = true, dailyStock = 0,
                dailyTimeWindow = "12:00 — 15:00", viewsCount = 260
            ),
            // Marisqueira Baía Sul
            MenuItemEntity(
                restaurantId = r5, restaurantName = "Marisqueira Baía Sul (Demo)",
                category = "Menus especiais", name = "Mariscada Executiva",
                description = "Lulas grelhadas, camarão tigre e arroz de marisco para partilha rápida ao almoço.",
                priceKz = 8900, isAvailable = true,
                ingredients = "Lulas, camarão, arroz, limão, manteiga de alho",
                allergens = "Marisco, laticínios",
                imageKey = "marisco", isDailyDish = true, dailyStock = 6,
                dailyTimeWindow = "12:00 — 15:30", viewsCount = 275
            ),
            // Kilamba Express
            MenuItemEntity(
                restaurantId = r6, restaurantName = "Cantina Kilamba Express (Demo)",
                category = "Combos", name = "Combo Almoço Urbano",
                description = "Hambúrguer grelhado com queijo, batata rústica e sumo natural.",
                priceKz = 3200, isAvailable = true,
                ingredients = "Carne bovina, pão brioche, queijo, batata",
                allergens = "Glúten, laticínios",
                imageKey = "churrasco", isDailyDish = true, dailyStock = 12,
                dailyTimeWindow = "11:00 — 16:00", viewsCount = 190
            )
        )
        dao.insertMenuItems(items)

        dao.insertPromotions(
            listOf(
                PromotionEntity(
                    restaurantId = r1, restaurantName = "Casa da Muamba (Demo)",
                    title = "Almoço Tradicional -15%",
                    subtitle = "De Segunda a Quarta na Muamba e no Calulu",
                    promoType = "Desconto", discountLabel = "-15%",
                    validUntil = "Válido até 15:30", imageKey = "muamba"
                ),
                PromotionEntity(
                    restaurantId = r2, restaurantName = "Terraço da Ilha (Demo)",
                    title = "Happy Hour da Baía",
                    subtitle = "Cocktails e petiscos do mar ao pôr-do-sol",
                    promoType = "Happy Hour", discountLabel = "2x1",
                    validUntil = "17:00 — 19:30", imageKey = "hero_luanda"
                ),
                PromotionEntity(
                    restaurantId = r3, restaurantName = "Sabor do Mufete (Demo)",
                    title = "Sábado de Mufete em Família",
                    subtitle = "Mufete para 4 pessoas + jarro de sumo de múcua",
                    promoType = "Combo", discountLabel = "14 500 Kz",
                    validUntil = "Aos sábados", imageKey = "mufete"
                )
            )
        )

        dao.insertReviews(
            listOf(
                ReviewEntity(
                    restaurantId = r1, authorName = "António Neto",
                    foodRating = 5, serviceRating = 5, ambianceRating = 5, valueRating = 5,
                    overallRating = 5.0,
                    comment = "A melhor muamba de galinha da Ingombota! Funge sempre no ponto e atendimento rápido."
                ),
                ReviewEntity(
                    restaurantId = r1, authorName = "Beatriz Lopes",
                    foodRating = 5, serviceRating = 5, ambianceRating = 4, valueRating = 5,
                    overallRating = 4.8,
                    comment = "Excelente relação qualidade/preço ao almoço. Recomendo reservar antes das 12h30."
                ),
                ReviewEntity(
                    restaurantId = r2, authorName = "Rui Mendes",
                    foodRating = 5, serviceRating = 5, ambianceRating = 5, valueRating = 4,
                    overallRating = 4.8,
                    comment = "Vista incrível da Ilha ao entardecer e o arroz de marisco vem mesmo a fumegar."
                ),
                ReviewEntity(
                    restaurantId = r3, authorName = "Márcia Silva",
                    foodRating = 5, serviceRating = 4, ambianceRating = 5, valueRating = 5,
                    overallRating = 4.7,
                    comment = "Mufete fresquinho e banana pão estaladiça. Óptimo preço em Luanda!"
                ),
                ReviewEntity(
                    restaurantId = r4, authorName = "Dário Fernandes",
                    foodRating = 5, serviceRating = 4, ambianceRating = 5, valueRating = 4,
                    overallRating = 4.6,
                    comment = "Picanha suculenta e óptimo espaço para ir com colegas depois do trabalho."
                )
            )
        )

        dao.insertFavorite(FavoriteEntity(restaurantId = r1))
        dao.insertFavorite(FavoriteEntity(restaurantId = r2))

        dao.insertReservation(
            ReservationEntity(
                code = "PTQ-2048",
                restaurantId = r2,
                restaurantName = "Terraço da Ilha (Demo)",
                guestName = "Visitante Demo",
                guestPhone = "+244 923 000 100",
                dateLabel = "Hoje",
                timeSlot = "19:30",
                partySize = 4,
                notes = "Mesa na esplanada com vista para a baía.",
                status = ReservationStatus.CONFIRMED.name
            )
        )
        dao.insertReservation(
            ReservationEntity(
                code = "PTQ-2051",
                restaurantId = r1,
                restaurantName = "Casa da Muamba (Demo)",
                guestName = "Visitante Demo",
                guestPhone = "+244 923 000 100",
                dateLabel = "Amanhã",
                timeSlot = "13:00",
                partySize = 2,
                notes = "Preferência por lugar tranquilo.",
                status = ReservationStatus.PROPOSED_CHANGE.name,
                proposedTimeSlot = "13:30"
            )
        )

        dao.insertNotifications(
            listOf(
                NotificationEntity(
                    title = "Reserva confirmada",
                    body = "Terraço da Ilha (Demo) confirmou a sua mesa para 4 pessoas hoje às 19:30 (PTQ-2048).",
                    category = "Reserva", timeLabel = "Há 12 min"
                ),
                NotificationEntity(
                    title = "Proposta de novo horário",
                    body = "Casa da Muamba (Demo) propôs alterar a reserva PTQ-2051 para as 13:30.",
                    category = "Reserva", timeLabel = "Há 38 min"
                ),
                NotificationEntity(
                    title = "Novo Prato do Dia perto de si",
                    body = "Mufete Completo disponível hoje por 3 900 Kz — últimas 3 unidades!",
                    category = "Prato do Dia", timeLabel = "Há 1 h"
                ),
                NotificationEntity(
                    title = "Promoção disponível",
                    body = "Happy Hour da Baía no Terraço da Ilha (2x1 entre as 17:00 e 19:30).",
                    category = "Promoção", timeLabel = "Há 2 h", isRead = true
                )
            )
        )

        dao.insertCorporateRequest(
            CorporateRequestEntity(
                companyName = "Sonangol Inovação (Demo)",
                contactName = "Eng. Paulo Quaresma",
                phone = "+244 923 888 210",
                serviceType = "Refeições colectivas",
                restaurantName = "Casa da Muamba (Demo)",
                headcount = 45,
                budgetKz = 225000,
                preferredDate = "Próxima Sexta-feira",
                details = "Almoço de equipa com opções tradicionais angolanas e opção vegetariana.",
                status = "Proposta solicitada"
            )
        )

        dao.insertSubscriptionConfigs(
            listOf(
                SubscriptionConfigEntity(
                    planKey = SubscriptionPlan.STARTER.name,
                    displayName = "Starter",
                    monthlyPriceKz = 15000,
                    freeTrialDays = 14,
                    summary = "Perfil público, divulgação no mapa e gestão básica de menus."
                ),
                SubscriptionConfigEntity(
                    planKey = SubscriptionPlan.PROFESSIONAL.name,
                    displayName = "Professional",
                    monthlyPriceKz = 38000,
                    freeTrialDays = 14,
                    summary = "Gestão avançada de reservas, promoções, Prato do Dia e analytics."
                ),
                SubscriptionConfigEntity(
                    planKey = SubscriptionPlan.PREMIUM.name,
                    displayName = "Premium",
                    monthlyPriceKz = 75000,
                    freeTrialDays = 30,
                    summary = "Campanhas patrocinadas, relatórios avançados, corporate e suporte prioritário."
                )
            )
        )

        dao.insertAuditLog(
            AuditLogEntity(
                actorRole = AdminRole.SUPER_ADMIN.label,
                action = "Base de demonstração inicializada",
                target = "Catálogo Luanda (7 restaurantes, 14 pratos)",
                timeLabel = "Agora"
            )
        )
    }
}
