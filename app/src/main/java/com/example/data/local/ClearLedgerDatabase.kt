package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TransactionEntity::class,
        SavingsGoalEntity::class,
        DueEntity::class,
        DueInstallmentEntity::class,
        CategoryHabitEntity::class,
        AccountConfigEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ClearLedgerDatabase : RoomDatabase() {
    abstract fun dao(): ClearLedgerDao

    companion object {
        @Volatile
        private var INSTANCE: ClearLedgerDatabase? = null

        fun getInstance(context: Context): ClearLedgerDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ClearLedgerDatabase::class.java,
                    "clearledger_native.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
