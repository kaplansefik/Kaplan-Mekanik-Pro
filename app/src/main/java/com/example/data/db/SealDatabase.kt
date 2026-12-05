package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Dedicated offline Room database for the Seal Catalog module ("kaplan_seal_catalog_db"),
 * completely isolated from the Bearing / Calculation / Keyway database ("kaplan_mekanik_db").
 */
@Database(entities = [SealCatalogEntity::class], version = 1, exportSchema = false)
abstract class SealDatabase : RoomDatabase() {
    abstract fun sealCatalogDao(): SealCatalogDao

    companion object {
        @Volatile
        private var INSTANCE: SealDatabase? = null

        fun getDatabase(context: Context): SealDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SealDatabase::class.java,
                    "kaplan_seal_catalog_db"
                ).fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
