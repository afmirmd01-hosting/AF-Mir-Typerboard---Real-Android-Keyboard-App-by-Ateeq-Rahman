package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [ShortcutEntity::class, PaymentReceiptEntity::class],
    version = 1,
    exportSchema = false
)
abstract class TyperboardDatabase : RoomDatabase() {
    abstract fun typerboardDao(): TyperboardDao

    companion object {
        @Volatile
        private var INSTANCE: TyperboardDatabase? = null

        fun getInstance(context: Context): TyperboardDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    TyperboardDatabase::class.java,
                    "af_mir_typerboard.db"
                )
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                val dao = getInstance(context).typerboardDao()
                                if (dao.getShortcutCount() == 0) {
                                    dao.insertShortcuts(defaultShortcuts())
                                }
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }

        fun defaultShortcuts(): List<ShortcutEntity> = listOf(
            ShortcutEntity(
                trigger = "/name",
                expansion = "Ateeq Rahman",
                category = "Quick",
                autoDropSend = true,
                usageCount = 18
            ),
            ShortcutEntity(
                trigger = "/salam",
                expansion = "Assalam-o-Alaikum! Kaise hain aap?",
                category = "Greeting",
                autoDropSend = true,
                usageCount = 12
            ),
            ShortcutEntity(
                trigger = "/gm",
                expansion = "Good morning! Wishing you a fast & productive day.",
                category = "Greeting",
                autoDropSend = true,
                usageCount = 9
            ),
            ShortcutEntity(
                trigger = "/omw",
                expansion = "On my way! Reaching in 5 minutes.",
                category = "Auto Drop",
                autoDropSend = true,
                usageCount = 8
            ),
            ShortcutEntity(
                trigger = "/ty",
                expansion = "Thank you so much! Appreciate it.",
                category = "Quick",
                autoDropSend = true,
                usageCount = 15
            ),
            ShortcutEntity(
                trigger = "/pay",
                expansion = "JazzCash: 03701849710 (Ateeq Rahman)",
                category = "Business",
                autoDropSend = true,
                usageCount = 7
            ),
            ShortcutEntity(
                trigger = "/ok",
                expansion = "Done! Sent and confirmed.",
                category = "Auto Drop",
                autoDropSend = true,
                usageCount = 11
            ),
            ShortcutEntity(
                trigger = "/call",
                expansion = "Busy right now, I will call you back shortly!",
                category = "Quick",
                autoDropSend = true,
                usageCount = 5
            ),
            ShortcutEntity(
                trigger = "/fast",
                expansion = "Typed super fast with AF Mir Typerboard!",
                category = "Auto Drop",
                autoDropSend = true,
                usageCount = 6
            )
        )
    }
}
