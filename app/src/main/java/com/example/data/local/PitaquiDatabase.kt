package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.AuditLogEntity
import com.example.data.model.CorporateRequestEntity
import com.example.data.model.DishReviewEntity
import com.example.data.model.FavoriteEntity
import com.example.data.model.MenuItemEntity
import com.example.data.model.NotificationEntity
import com.example.data.model.PromotionEntity
import com.example.data.model.ReservationEntity
import com.example.data.model.RestaurantEntity
import com.example.data.model.ReviewEntity
import com.example.data.model.SubscriptionConfigEntity

@Database(
    entities = [
        RestaurantEntity::class,
        MenuItemEntity::class,
        ReservationEntity::class,
        PromotionEntity::class,
        ReviewEntity::class,
        DishReviewEntity::class,
        FavoriteEntity::class,
        NotificationEntity::class,
        CorporateRequestEntity::class,
        AuditLogEntity::class,
        SubscriptionConfigEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class PitaquiDatabase : RoomDatabase() {
    abstract fun pitaquiDao(): PitaquiDao

    companion object {
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_menu_items_restaurantId` ON `menu_items` (`restaurantId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_menu_items_isDailyDish_isAvailable` ON `menu_items` (`isDailyDish`, `isAvailable`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reservations_restaurantId_dateLabel_timeSlot_status` ON `reservations` (`restaurantId`, `dateLabel`, `timeSlot`, `status`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reservations_createdAt` ON `reservations` (`createdAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_promotions_restaurantId_active` ON `promotions` (`restaurantId`, `active`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reviews_restaurantId_flagged_createdAt` ON `reviews` (`restaurantId`, `flagged`, `createdAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notifications_isRead_createdAt` ON `notifications` (`isRead`, `createdAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_corporate_requests_status_createdAt` ON `corporate_requests` (`status`, `createdAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_audit_logs_createdAt` ON `audit_logs` (`createdAt`)")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Restaurant ranking, tourist & contract compliance fields
                db.execSQL("ALTER TABLE `restaurants` ADD COLUMN `likesCount` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `restaurants` ADD COLUMN `sharesCount` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `restaurants` ADD COLUMN `bestTimeToVisit` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `restaurants` ADD COLUMN `peakHoursCsv` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `restaurants` ADD COLUMN `isTouristFriendly` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `restaurants` ADD COLUMN `languagesSpokenCsv` TEXT NOT NULL DEFAULT 'PT'")
                db.execSQL("ALTER TABLE `restaurants` ADD COLUMN `contractAccepted` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `restaurants` ADD COLUMN `contractVersion` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `restaurants` ADD COLUMN `contractAcceptedAtMs` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `restaurants` ADD COLUMN `documentsStatus` TEXT NOT NULL DEFAULT 'MISSING'")
                db.execSQL("ALTER TABLE `restaurants` ADD COLUMN `submittedDocsJson` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `restaurants` ADD COLUMN `adminReviewNote` TEXT NOT NULL DEFAULT ''")

                // Menu item / dish ranking fields
                db.execSQL("ALTER TABLE `menu_items` ADD COLUMN `likesCount` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `menu_items` ADD COLUMN `sharesCount` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `menu_items` ADD COLUMN `recommendationsCount` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `menu_items` ADD COLUMN `reviewCount` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `menu_items` ADD COLUMN `rating` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `menu_items` ADD COLUMN `isTouristFavorite` INTEGER NOT NULL DEFAULT 0")

                // Dish reviews table
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `dish_reviews` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dishId` INTEGER NOT NULL,
                        `restaurantId` INTEGER NOT NULL,
                        `authorName` TEXT NOT NULL,
                        `rating` INTEGER NOT NULL,
                        `comment` TEXT NOT NULL,
                        `recommended` INTEGER NOT NULL,
                        `bestTimeSlot` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_dish_reviews_dishId_createdAt` ON `dish_reviews` (`dishId`, `createdAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_dish_reviews_restaurantId_createdAt` ON `dish_reviews` (`restaurantId`, `createdAt`)")
            }
        }

        @Volatile
        private var INSTANCE: PitaquiDatabase? = null

        fun getInstance(context: Context): PitaquiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PitaquiDatabase::class.java,
                    "pitaqui_app.db"
                )
                    .addMigrations(MIGRATION_3_4, MIGRATION_4_5)
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
