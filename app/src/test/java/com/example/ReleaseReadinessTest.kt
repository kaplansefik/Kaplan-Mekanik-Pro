package com.example

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.db.SealCatalogEntity
import com.example.data.db.SealDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReleaseReadinessTest {

    @Test
    fun `application identity version and manifest compliance match production config`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pm = context.packageManager
        val packageInfo = pm.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS or PackageManager.GET_META_DATA
        )
        val appInfo = packageInfo.applicationInfo!!

        assertEquals("com.aistudio.kaplanmekanik.pro", context.packageName)
        assertEquals(2, BuildConfig.VERSION_CODE)
        assertEquals("1.1.0", BuildConfig.VERSION_NAME)
        assertEquals(24, appInfo.minSdkVersion)
        assertEquals(36, appInfo.targetSdkVersion)
        assertTrue(
            "allowBackup must be enabled for Room DB persistence",
            (appInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP) != 0
        )

        val appName = context.getString(R.string.app_name)
        assertEquals("Kaplan Mekanik Pro", appName)
        assertTrue("Play policy limits app title to 30 chars", appName.length <= 30)
        assertFalse("Play policy forbids ALL-CAPS launcher title", appName == appName.uppercase())

        val permissions = packageInfo.requestedPermissions?.toSet().orEmpty()
        assertFalse(permissions.contains("android.permission.READ_EXTERNAL_STORAGE"))
        assertFalse(permissions.contains("android.permission.WRITE_EXTERNAL_STORAGE"))
        assertFalse(permissions.contains("android.permission.READ_MEDIA_IMAGES"))
        assertFalse(permissions.contains("android.permission.READ_MEDIA_VIDEO"))
    }

    @Test
    fun `security and backup xml configs are present and valid`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val res = context.resources

        listOf(
            R.xml.network_security_config,
            R.xml.backup_rules,
            R.xml.data_extraction_rules,
            R.xml.file_paths
        ).forEach { xmlId ->
            val parser = res.getXml(xmlId)
            assertNotNull("XML resource $xmlId should exist", parser)
            while (parser.next() != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
                // Consume XML document cleanly to assert valid structure
            }
            parser.close()
        }
    }

    @Test
    fun `room upgrade from v1 to v4 preserves calculations and favorites without wipe`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_upgrade_v1_v4_${UUID.randomUUID()}.db"
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        // Create legacy v1 schema (calculations only, pre-expansion columns)
        val rawDb = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        rawDb.execSQL(
            """
            CREATE TABLE `calculations` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `title` TEXT NOT NULL,
                `category` TEXT NOT NULL,
                `inputSummary` TEXT NOT NULL,
                `resultSummary` TEXT NOT NULL,
                `timestamp` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        rawDb.execSQL(
            """
            INSERT INTO `calculations` (`id`, `title`, `category`, `inputSummary`, `resultSummary`, `timestamp`)
            VALUES (10, 'Eski v1 Dişli Hesabı', 'Dişli', 'm=2.5, z1=20', 'd=50 mm', 1700000001000)
            """.trimIndent()
        )
        rawDb.version = 1
        rawDb.close()

        val migratedDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(
                AppDatabase.MIGRATION_1_2,
                AppDatabase.MIGRATION_2_3,
                AppDatabase.MIGRATION_3_4,
                AppDatabase.MIGRATION_4_5,
                AppDatabase.MIGRATION_5_6,
                AppDatabase.MIGRATION_6_7
            )
            .allowMainThreadQueries()
            .build()

        try {
            val allCalculations = migratedDb.calculationDao().getAllCalculations().first()
            assertEquals(1, allCalculations.size)
            assertEquals("Eski v1 Dişli Hesabı", allCalculations.first().title)
            assertEquals("", allCalculations.first().formulaUsed)
            assertFalse(allCalculations.first().isFavorite)
        } finally {
            migratedDb.close()
            deleteDatabaseFiles(dbFile)
        }
    }

    @Test
    fun `room upgrade from v3 to v4 preserves calculations catalog and promotes legacy favorites`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_upgrade_v3_v4_${UUID.randomUUID()}.db"
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        val rawDb = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        rawDb.execSQL(
            """
            CREATE TABLE `calculations` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `title` TEXT NOT NULL,
                `category` TEXT NOT NULL,
                `inputSummary` TEXT NOT NULL,
                `resultSummary` TEXT NOT NULL,
                `formulaUsed` TEXT NOT NULL,
                `calculationSteps` TEXT NOT NULL,
                `timestamp` INTEGER NOT NULL,
                `isFavorite` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        rawDb.execSQL(
            """
            CREATE TABLE `bearing_catalog` (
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
        rawDb.execSQL(
            """
            CREATE TABLE `keyway_standards` (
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
        rawDb.execSQL(
            """
            INSERT INTO `calculations`
            (`id`, `title`, `category`, `inputSummary`, `resultSummary`, `formulaUsed`, `calculationSteps`, `timestamp`, `isFavorite`)
            VALUES
            (1, '6205 Ömür Analizi', 'Rulman', 'C=14.8 kN, P=2.1 kN', 'L10h=5830 saat', 'ISO 281', 'Adım 1', 1710000001000, 1),
            (2, 'Geçmiş Redüktör', 'Redüktör', 'P=4 kW, i=12', 'M2=250 Nm', 'DIN 3990', 'Adım 1', 1710000002000, 0)
            """.trimIndent()
        )
        rawDb.execSQL(
            """
            INSERT INTO `bearing_catalog`
            VALUES (1, 'SKF', '6205', '6200', 'Derin Oluklu', 25.0, 52.0, 15.0, 14.8, 7.8, 18000.0, 28000.0, 0, 1.0, 0.0, 'SKF', '2024')
            """.trimIndent()
        )
        rawDb.version = 3
        rawDb.close()

        val migratedDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(
                AppDatabase.MIGRATION_1_2,
                AppDatabase.MIGRATION_2_3,
                AppDatabase.MIGRATION_3_4,
                AppDatabase.MIGRATION_4_5,
                AppDatabase.MIGRATION_5_6,
                AppDatabase.MIGRATION_6_7
            )
            .allowMainThreadQueries()
            .build()

        try {
            val calcs = migratedDb.calculationDao().getAllCalculations().first()
            assertEquals(2, calcs.size)

            val bearings = migratedDb.bearingCatalogDao().getAllBearings().first()
            assertEquals(1, bearings.size)
            assertEquals("6205", bearings.first().code)

            val favorites = migratedDb.favoriteDao().getAllFavorites().first()
            assertEquals(1, favorites.size)
            assertEquals("6205 Ömür Analizi", favorites.first().title)
            assertEquals("bearing", favorites.first().moduleKey)
        } finally {
            migratedDb.close()
            deleteDatabaseFiles(dbFile)
        }
    }

    @Test
    fun `seal catalog database preserves user favorites across reopen`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_seal_persist_${UUID.randomUUID()}.db"
        val dbFile = context.getDatabasePath(dbName)

        val db1 = Room.databaseBuilder(context, SealDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        db1.sealCatalogDao().insertAll(
            listOf(
                SealCatalogEntity(
                    manufacturer = "SKF",
                    code = "35x52x7 HMS5 RG",
                    series = "HMS5",
                    innerDiameterMm = 35.0,
                    outerDiameterMm = 52.0,
                    widthMm = 7.0,
                    sealType = "Tek dudaklı radyal mil keçesi",
                    lipType = "Yaylı ana dudak",
                    hasDustLip = false,
                    housingType = "Kauçuk kaplı dış gövde",
                    material = "NBR",
                    materialCompoundCode = "RG",
                    standards = "DIN 3760",
                    standardComplianceScope = "DIN 3760 uyumlu",
                    minTempC = -40.0,
                    maxTempC = 100.0,
                    maxPressureBar = 0.5,
                    maxSpeedMps = 14.0,
                    fluidCompatibilitySummary = "Mineral yağlar",
                    shaftSurfaceRequirement = "Ra 0.2-0.8 µm",
                    operatingNotes = "Standart montaj",
                    technicalDocumentName = "SKF Radial Shaft Seals",
                    catalogSource = "SKF",
                    catalogUpdateDate = "2024",
                    isFavorite = true
                )
            )
        )
        db1.close()

        val db2 = Room.databaseBuilder(context, SealDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        try {
            val saved = db2.sealCatalogDao().getAllSeals().first()
            assertEquals(1, saved.size)
            assertTrue(saved.first().isFavorite)
            assertEquals("35x52x7 HMS5 RG", saved.first().code)
        } finally {
            db2.close()
            deleteDatabaseFiles(dbFile)
        }
    }

    private fun deleteDatabaseFiles(dbFile: File) {
        dbFile.delete()
        File("${dbFile.path}-wal").delete()
        File("${dbFile.path}-shm").delete()
        File("${dbFile.path}-journal").delete()
    }
}
