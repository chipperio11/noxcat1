package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ChatThreadEntity::class,
        ChatMessageEntity::class,
        ProviderProfileEntity::class,
        AiSkillEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class NoxCatDatabase : RoomDatabase() {
    abstract fun chatDao(): ChatDao
    abstract fun providerDao(): ProviderDao
    abstract fun skillDao(): SkillDao

    companion object {
        @Volatile
        private var INSTANCE: NoxCatDatabase? = null

        fun getInstance(context: Context): NoxCatDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NoxCatDatabase::class.java,
                    "noxcat_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
