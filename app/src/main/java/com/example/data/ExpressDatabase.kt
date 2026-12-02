package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ResellerEntity::class,
        ClientDeviceEntity::class,
        BackgroundItemEntity::class,
        AdMediaEntity::class,
        LayoutSlotEntity::class,
        LauncherNotificationEntity::class,
        FavoriteAppEntity::class,
        UserCustomSlotEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ExpressDatabase : RoomDatabase() {
    abstract fun expressDao(): ExpressDao

    companion object {
        @Volatile
        private var INSTANCE: ExpressDatabase? = null

        fun getInstance(context: Context): ExpressDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ExpressDatabase::class.java,
                    "express_launcher_saas.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
