package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CalculationEntity::class,
        BearingCatalogEntity::class,
        KeywayStandardEntity::class,
        FavoriteEntity::class,
        NoteEntity::class,
        MaintenanceEquipmentEntity::class,
        MaintenancePlanEntity::class,
        MaintenanceMeasurementEntity::class,
        MaintenanceWorkOrderEntity::class,
        AiConversationEntity::class,
        AiMessageEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun calculationDao(): CalculationDao
    abstract fun bearingCatalogDao(): BearingCatalogDao
    abstract fun keywayStandardDao(): KeywayStandardDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun noteDao(): NoteDao
    abstract fun maintenanceDao(): MaintenanceDao
    abstract fun aiChatDao(): AiChatDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `bearing_catalog` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `manufacturer` TEXT NOT NULL,
                        `code` TEXT NOT NULL,
                        `series` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `innerDiameterMm` REAL NOT NULL,
                        `outerDiameterMm` REAL NOT NULL,
                        `widthMm` REAL NOT NULL,
                        `dynamicRatingC_kN` REAL NOT NULL,
                        `staticRatingC0_kN` REAL NOT NULL,
                        `speedLimitRpm` REAL NOT NULL,
                        `referenceSpeedRpm` REAL NOT NULL,
                        `isRoller` INTEGER NOT NULL,
                        `defaultX` REAL NOT NULL,
                        `defaultY` REAL NOT NULL,
                        `catalogSource` TEXT NOT NULL,
                        `catalogVersionDate` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                val existingColumns = mutableSetOf<String>()
                db.query("PRAGMA table_info(`calculations`)").use { cursor ->
                    val nameIdx = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) {
                        if (nameIdx >= 0) existingColumns.add(cursor.getString(nameIdx))
                    }
                }
                if ("formulaUsed" !in existingColumns) {
                    db.execSQL("ALTER TABLE `calculations` ADD COLUMN `formulaUsed` TEXT NOT NULL DEFAULT ''")
                }
                if ("calculationSteps" !in existingColumns) {
                    db.execSQL("ALTER TABLE `calculations` ADD COLUMN `calculationSteps` TEXT NOT NULL DEFAULT ''")
                }
                if ("isFavorite" !in existingColumns) {
                    db.execSQL("ALTER TABLE `calculations` ADD COLUMN `isFavorite` INTEGER NOT NULL DEFAULT 0")
                }
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `keyway_standards` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `minDiameterMm` REAL NOT NULL,
                        `maxDiameterMm` REAL NOT NULL,
                        `keyWidthB_Mm` REAL NOT NULL,
                        `keyHeightH_Mm` REAL NOT NULL,
                        `shaftDepthT1_Mm` REAL NOT NULL,
                        `hubDepthT2_Mm` REAL NOT NULL,
                        `chamferMinMm` REAL NOT NULL,
                        `chamferMaxMm` REAL NOT NULL,
                        `widthToleranceB` TEXT NOT NULL,
                        `heightToleranceH` TEXT NOT NULL,
                        `depthToleranceT1` TEXT NOT NULL,
                        `depthToleranceT2` TEXT NOT NULL,
                        `standardName` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `favorites` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `uniqueKey` TEXT NOT NULL,
                        `itemType` TEXT NOT NULL,
                        `moduleKey` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `subtitle` TEXT NOT NULL,
                        `targetCode` TEXT,
                        `targetManufacturer` TEXT,
                        `sourceCalculationId` INTEGER,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_favorites_uniqueKey` ON `favorites` (`uniqueKey`)"
                )
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `favorites` (
                        `uniqueKey`, `itemType`, `moduleKey`, `title`, `subtitle`, `targetCode`, `targetManufacturer`, `sourceCalculationId`, `createdAt`
                    )
                    SELECT
                        'CALC|' || (
                            CASE
                                WHEN LOWER(`title` || ' ' || `category`) LIKE '%kama%' THEN 'keyway'
                                WHEN LOWER(`category`) LIKE '%dişli%' THEN 'gear'
                                WHEN LOWER(`category`) LIKE '%redüktör%' THEN 'reducer'
                                WHEN LOWER(`category`) LIKE '%rulman%' THEN 'bearing'
                                WHEN LOWER(`category`) LIKE '%kasnak%' OR LOWER(`category`) LIKE '%kayış%' THEN 'pulley_belt'
                                WHEN LOWER(`category`) LIKE '%mukavemet%' THEN 'mechanics'
                                ELSE LOWER(TRIM(`category`))
                            END
                        ) || '|' || LOWER(TRIM(`title`)) || '|' || LOWER(TRIM(`inputSummary`)),
                        CASE
                            WHEN LOWER(`title` || ' ' || `category`) LIKE '%kama%' THEN 'Kama Hesaplama'
                            WHEN LOWER(`category`) LIKE '%dişli%' THEN 'Dişli Hesaplama'
                            WHEN LOWER(`category`) LIKE '%redüktör%' THEN 'Redüktör Hesaplama'
                            WHEN LOWER(`category`) LIKE '%rulman%' THEN 'Rulman Hesaplama'
                            WHEN LOWER(`category`) LIKE '%kasnak%' OR LOWER(`category`) LIKE '%kayış%' THEN 'Kasnak ve Kayış Hesaplama'
                            WHEN LOWER(`category`) LIKE '%mukavemet%' THEN 'Mil ve Şaft Hesaplama'
                            ELSE TRIM(`category`) || ' Hesaplama'
                        END,
                        CASE
                            WHEN LOWER(`title` || ' ' || `category`) LIKE '%kama%' THEN 'keyway'
                            WHEN LOWER(`category`) LIKE '%dişli%' THEN 'gear'
                            WHEN LOWER(`category`) LIKE '%redüktör%' THEN 'reducer'
                            WHEN LOWER(`category`) LIKE '%rulman%' THEN 'bearing'
                            WHEN LOWER(`category`) LIKE '%kasnak%' OR LOWER(`category`) LIKE '%kayış%' THEN 'pulley_belt'
                            WHEN LOWER(`category`) LIKE '%mukavemet%' THEN 'mechanics'
                            ELSE 'history'
                        END,
                        `title`,
                        `resultSummary`,
                        NULL,
                        NULL,
                        `id`,
                        `timestamp`
                    FROM `calculations`
                    WHERE `isFavorite` = 1
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `notes` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `noteUuid` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `tagsCsv` TEXT NOT NULL,
                        `isPinned` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_notes_noteUuid` ON `notes` (`noteUuid`)"
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `maintenance_equipment` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `ownerUid` TEXT NOT NULL,
                        `assetCode` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `location` TEXT NOT NULL,
                        `modelSerial` TEXT NOT NULL,
                        `operatingHours` REAL NOT NULL,
                        `lubricantSpec` TEXT NOT NULL,
                        `greaseIntervalHours` REAL NOT NULL,
                        `lastServiceHours` REAL NOT NULL,
                        `sparePartsCsv` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_maintenance_equipment_ownerUid` ON `maintenance_equipment` (`ownerUid`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `maintenance_plans` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `ownerUid` TEXT NOT NULL,
                        `equipmentId` INTEGER NOT NULL,
                        `equipmentName` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `periodType` TEXT NOT NULL,
                        `intervalDays` INTEGER NOT NULL,
                        `nextDueTimestamp` INTEGER NOT NULL,
                        `lastCompletedTimestamp` INTEGER,
                        `checklistSerialized` TEXT NOT NULL,
                        `reminderEnabled` INTEGER NOT NULL,
                        `notificationId` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_maintenance_plans_ownerUid` ON `maintenance_plans` (`ownerUid`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `maintenance_measurements` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `ownerUid` TEXT NOT NULL,
                        `equipmentId` INTEGER NOT NULL,
                        `equipmentName` TEXT NOT NULL,
                        `measurementType` TEXT NOT NULL,
                        `primaryValue` REAL NOT NULL,
                        `secondaryValue` REAL,
                        `tertiaryValue` REAL,
                        `unit` TEXT NOT NULL,
                        `zoneOrStatus` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `recordedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_maintenance_measurements_ownerUid` ON `maintenance_measurements` (`ownerUid`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `maintenance_work_orders` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `ownerUid` TEXT NOT NULL,
                        `equipmentId` INTEGER NOT NULL,
                        `equipmentName` TEXT NOT NULL,
                        `reportType` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `downtimeHours` REAL NOT NULL,
                        `priority` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `assignedTo` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `completedAt` INTEGER
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_maintenance_work_orders_ownerUid` ON `maintenance_work_orders` (`ownerUid`)"
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ai_conversations` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `conversationUuid` TEXT NOT NULL,
                        `ownerUid` TEXT NOT NULL,
                        `projectTitle` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `disciplineId` TEXT NOT NULL,
                        `isAutoDiscipline` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_ai_conversations_conversationUuid` ON `ai_conversations` (`conversationUuid`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_ai_conversations_ownerUid` ON `ai_conversations` (`ownerUid`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ai_messages` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `messageUuid` TEXT NOT NULL,
                        `conversationUuid` TEXT NOT NULL,
                        `ownerUid` TEXT NOT NULL,
                        `isUser` INTEGER NOT NULL,
                        `text` TEXT NOT NULL,
                        `disciplineId` TEXT NOT NULL,
                        `isAutoDetectedDiscipline` INTEGER NOT NULL,
                        `resultOriginTag` TEXT NOT NULL,
                        `engineBundleSerialized` TEXT NOT NULL,
                        `attachedContextNote` TEXT NOT NULL,
                        `timestampLabel` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_ai_messages_messageUuid` ON `ai_messages` (`messageUuid`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_ai_messages_conversationUuid` ON `ai_messages` (`conversationUuid`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_ai_messages_ownerUid` ON `ai_messages` (`ownerUid`)"
                )
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "kaplan_mekanik_db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7
                    )
                    .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
