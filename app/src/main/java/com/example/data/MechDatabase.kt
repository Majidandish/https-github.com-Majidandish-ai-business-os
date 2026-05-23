package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        MechBuild::class,
        SandboxConfig::class,
        PlayerProgress::class,
        AiTelemetry::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MechDatabase : RoomDatabase() {
    abstract fun mechDao(): MechDao

    companion object {
        @Volatile
        private var INSTANCE: MechDatabase? = null

        fun getDatabase(context: Context): MechDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MechDatabase::class.java,
                    "mech_core_ascension_db"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
