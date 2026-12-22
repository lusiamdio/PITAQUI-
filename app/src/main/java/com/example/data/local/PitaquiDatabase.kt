package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.AuditLogEntity
import com.example.data.model.CorporateRequestEntity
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
        FavoriteEntity::class,
        NotificationEntity::class,
        CorporateRequestEntity::class,
        AuditLogEntity::class,
        SubscriptionConfigEntity::class
    ],
    version = 2,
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
                    "pitaqui_app.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
