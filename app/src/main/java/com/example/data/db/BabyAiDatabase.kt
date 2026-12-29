package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ConversationEntity::class,
        ChatMessageEntity::class,
        ReminderEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class BabyAiDatabase : RoomDatabase() {
    abstract fun babyAiDao(): BabyAiDao

    companion object {
        @Volatile
        private var INSTANCE: BabyAiDatabase? = null

        fun getInstance(context: Context): BabyAiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BabyAiDatabase::class.java,
                    "baby_ai_local.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
