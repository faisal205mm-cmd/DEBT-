package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [DebtEntity::class, PaymentEntity::class, ReminderEntity::class],
    version = 1,
    exportSchema = false
)
abstract class DebtDatabase : RoomDatabase() {
    abstract fun debtDao(): DebtDao

    companion object {
        @Volatile
        private var INSTANCE: DebtDatabase? = null

        fun getInstance(context: Context): DebtDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DebtDatabase::class.java,
                    "debt_manager_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
