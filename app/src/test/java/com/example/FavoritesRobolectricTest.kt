package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.db.BearingCatalogEntity
import com.example.data.db.CalculationEntity
import com.example.data.db.FavoriteEntity
import com.example.data.db.SealDatabase
import com.example.data.repository.FavoriteKeyBuilder
import com.example.data.repository.FavoriteRepository
import com.example.data.repository.SealCatalogRepository
import com.example.ui.screens.FavoritesTab
import com.example.ui.theme.KaplanMekanikTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FavoritesRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var appDb: AppDatabase
    private lateinit var sealDb: SealDatabase
    private lateinit var sealRepo: SealCatalogRepository
    private lateinit var favoriteRepo: FavoriteRepository

    private val sampleBearing = BearingCatalogEntity(
        id = 1L,
        manufacturer = "SKF",
        code = "6205-2RS1",
        series = "6200",
        category = "Derin Oluklu Bilyalı",
        innerDiameterMm = 25.0,
        outerDiameterMm = 52.0,
        widthMm = 15.0,
        dynamicRatingC_kN = 14.8,
        staticRatingC0_kN = 7.8,
        speedLimitRpm = 8500.0,
        referenceSpeedRpm = 14000.0,
        isRoller = false,
        catalogSource = "SKF Rolling Bearings Catalogue",
        catalogVersionDate = "2024"
    )

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        appDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        sealDb = Room.inMemoryDatabaseBuilder(context, SealDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        sealRepo = SealCatalogRepository(sealDb.sealCatalogDao(), autoSync = false)
        favoriteRepo = FavoriteRepository(
            favoriteDao = appDb.favoriteDao(),
            calculationDao = appDb.calculationDao(),
            sealCatalogDao = sealDb.sealCatalogDao(),
            autoSync = false
        )
    }

    @After
    fun teardown() {
        appDb.close()
        sealDb.close()
    }

    // Test 1: Bir rulmanı favorilere ekle → Favoriler ekranında görünmeli
    @Test
    fun `test1 bearing added to favorites appears in favorites list`() = runBlocking {
        val added = favoriteRepo.toggleBearingFavorite(sampleBearing).getOrThrow()
        assertTrue("Bearing should be marked as favorited", added)

        val favorites = favoriteRepo.allFavorites.first()
        assertEquals(1, favorites.size)
        val fav = favorites.first()
        assertEquals("bearing_catalog", fav.moduleKey)
        assertEquals("Rulman Kataloğu", fav.itemType)
        assertEquals("SKF 6205-2RS1", fav.title)
        assertEquals("6205-2RS1", fav.targetCode)
        assertEquals("SKF", fav.targetManufacturer)
        assertTrue(fav.createdAt > 0L)
    }

    // Test 2: Bir hesaplamayı favorilere ekle → Favoriler ekranında görünmeli
    @Test
    fun `test2 calculation added to favorites appears across modules`() = runBlocking {
        val gearCalc = CalculationEntity(
            title = "Helisel Dişli Hesabı (Z1=20, Z2=45)",
            category = "Dişli",
            inputSummary = "m=3.0, z1=20, z2=45, beta=15°",
            resultSummary = "d1=62.1 mm, d2=139.8 mm, i=2.25",
            formulaUsed = "d = m * z / cos(beta)",
            calculationSteps = "Hatve çapları hesaplandı"
        )
        val keywayCalc = CalculationEntity(
            title = "DIN 6885 Kama Hesabı (d=50 mm)",
            category = "Mil & Şaft / Kama",
            inputSummary = "d=50 mm, l_hub=65 mm, T=300 Nm",
            resultSummary = "Kama: 14×9×50 mm • EMNİYETLİ",
            formulaUsed = "τ = Ft / (b * L_etkin)",
            calculationSteps = "Kesme ve ezilme kontrol edildi"
        )

        val gearAdded = favoriteRepo.toggleCalculationFavorite(
            calculation = gearCalc,
            explicitModuleKey = "gear"
        ).getOrThrow()
        val keywayAdded = favoriteRepo.toggleCalculationFavorite(
            calculation = keywayCalc,
            explicitModuleKey = "keyway"
        ).getOrThrow()

        assertTrue(gearAdded)
        assertTrue(keywayAdded)

        val favorites = favoriteRepo.allFavorites.first()
        assertEquals(2, favorites.size)
        assertTrue(favorites.any { it.moduleKey == "gear" && it.itemType == "Dişli Hesaplama" })
        assertTrue(favorites.any { it.moduleKey == "keyway" && it.itemType == "Kama Hesaplama" })
    }

    // Test 3: Bir keçeyi favorilere ekle → Favoriler ekranında görünmeli
    @Test
    fun `test3 seal added to favorites appears and syncs seal database`() = runBlocking {
        sealRepo.syncVerifiedCatalog()
        val seal = sealRepo.getByCode("35x52x7 HMSA10 RG")
        assertNotNull(seal)

        val nowFav = favoriteRepo.toggleSealFavorite(seal!!).getOrThrow()
        assertTrue(nowFav)

        val favorites = favoriteRepo.allFavorites.first()
        assertEquals(1, favorites.size)
        val fav = favorites.first()
        assertEquals("seal_catalog", fav.moduleKey)
        assertEquals("Keçe Kataloğu", fav.itemType)
        assertEquals("35x52x7 HMSA10 RG", fav.targetCode)
        assertEquals(seal.manufacturer, fav.targetManufacturer)

        val updatedSeal = sealDb.sealCatalogDao().getByCode("35x52x7 HMSA10 RG")!!
        assertTrue("SealCatalogEntity.isFavorite must sync to true", updatedSeal.isFavorite)
    }

    // Test 4: Bir kasnak hesaplamasını favorilere ekle → Favoriler ekranında görünmeli
    @Test
    fun `test4 pulley belt calculation added to favorites appears in favorites list`() = runBlocking {
        val pulleyCalc = CalculationEntity(
            title = "Kasnak Devir & Çap Hesabı (D1=120, D2=240)",
            category = "Kasnak & Kayış",
            inputSummary = "D1=120 mm, D2=240 mm, n1=1450 rpm",
            resultSummary = "n2=725 rpm, i=2.00",
            formulaUsed = "n2 = n1 * (D1 / D2)",
            calculationSteps = "Oran i=2.00"
        )

        val favAdded = favoriteRepo.toggleCalculationFavorite(
            calculation = pulleyCalc,
            explicitModuleKey = "pulley_belt"
        ).getOrThrow()
        assertTrue(favAdded)

        val favorites = favoriteRepo.allFavorites.first()
        assertEquals(1, favorites.size)
        assertEquals("pulley_belt", favorites.first().moduleKey)
        assertEquals("Kasnak ve Kayış Hesaplama", favorites.first().itemType)
        assertEquals(pulleyCalc.title, favorites.first().title)
    }

    // Test 5: Uygulamayı kapatıp aç → Favoriler korunmalı + v3->v4 migration veri kaybetmemeli
    @Test
    fun `test5 favorites persist across database close and reopen plus v3 migration`() = runBlocking {
        val appDbFile = File(context.cacheDir, "test_favorites_persist_${System.nanoTime()}.db")
        val sealDbFile = File(context.cacheDir, "test_seals_persist_${System.nanoTime()}.db")
        try {
            // 1) Simulate existing v3 AppDatabase containing a starred calculation before upgrade
            val v3Helper = FrameworkSQLiteOpenHelperFactory().create(
                SupportSQLiteOpenHelper.Configuration.builder(context)
                    .name(appDbFile.absolutePath)
                    .callback(object : SupportSQLiteOpenHelper.Callback(3) {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            db.execSQL(
                                """
                                CREATE TABLE IF NOT EXISTS `calculations` (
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
                                    `widthToleranceB` TEXT NOT NULL,
                                    `heightToleranceH` TEXT NOT NULL,
                                    `depthToleranceT1` TEXT NOT NULL,
                                    `depthToleranceT2` TEXT NOT NULL,
                                    `chamferMinMm` REAL NOT NULL,
                                    `chamferMaxMm` REAL NOT NULL,
                                    `standardName` TEXT NOT NULL
                                )
                                """.trimIndent()
                            )
                        }

                        override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                    })
                    .build()
            )
            v3Helper.writableDatabase.use { db ->
                db.execSQL(
                    """
                    INSERT INTO `calculations` (
                        `title`, `category`, `inputSummary`, `resultSummary`, `formulaUsed`, `calculationSteps`, `timestamp`, `isFavorite`
                    ) VALUES (
                        'Redüktör Kademe Analizi', 'Redüktör', 'P=5.5 kW, n=1450', 'i=12.5, fs=1.65', 'T = 9550*P/n', 'Adım 1', 1710000000000, 1
                    )
                    """.trimIndent()
                )
            }
            v3Helper.close()

            // 2) First app launch on v4 (runs MIGRATION_3_4) and adds bearing + seal + pulley favorites
            val firstAppDb = Room.databaseBuilder(context, AppDatabase::class.java, appDbFile.absolutePath)
                .addMigrations(AppDatabase.MIGRATION_3_4, AppDatabase.MIGRATION_4_5, AppDatabase.MIGRATION_5_6, AppDatabase.MIGRATION_6_7)
                .allowMainThreadQueries()
                .build()
            val firstSealDb = Room.databaseBuilder(context, SealDatabase::class.java, sealDbFile.absolutePath)
                .allowMainThreadQueries()
                .build()
            val firstSealRepo = SealCatalogRepository(firstSealDb.sealCatalogDao(), autoSync = false)
            firstSealRepo.syncVerifiedCatalog()

            val firstFavRepo = FavoriteRepository(
                favoriteDao = firstAppDb.favoriteDao(),
                calculationDao = firstAppDb.calculationDao(),
                sealCatalogDao = firstSealDb.sealCatalogDao(),
                autoSync = false
            )
            firstFavRepo.syncLegacyFavoritesSafe()
            firstFavRepo.addBearingFavorite(sampleBearing).getOrThrow()
            val targetSeal = firstSealRepo.getByCode("35x52x7 HMSA10 RG")!!
            firstFavRepo.addSealFavorite(targetSeal).getOrThrow()
            firstFavRepo.addCalculationFavorite(
                CalculationEntity(
                    title = "Kasnak Güç & Tork Hesabı",
                    category = "Kasnak & Kayış",
                    inputSummary = "P=7.5 kW, n=1450 rpm",
                    resultSummary = "T=49.4 Nm",
                    formulaUsed = "T=9550*P/n",
                    calculationSteps = "Tork hesaplandı"
                ),
                explicitModuleKey = "pulley_belt"
            ).getOrThrow()

            assertEquals(4, firstFavRepo.allFavorites.first().size)

            // Close databases to simulate full app termination
            firstAppDb.close()
            firstSealDb.close()

            // 3) Reopen databases on next app launch
            val reopenedAppDb = Room.databaseBuilder(context, AppDatabase::class.java, appDbFile.absolutePath)
                .addMigrations(AppDatabase.MIGRATION_3_4, AppDatabase.MIGRATION_4_5, AppDatabase.MIGRATION_5_6, AppDatabase.MIGRATION_6_7)
                .allowMainThreadQueries()
                .build()
            val reopenedSealDb = Room.databaseBuilder(context, SealDatabase::class.java, sealDbFile.absolutePath)
                .allowMainThreadQueries()
                .build()
            val reopenedFavRepo = FavoriteRepository(
                favoriteDao = reopenedAppDb.favoriteDao(),
                calculationDao = reopenedAppDb.calculationDao(),
                sealCatalogDao = reopenedSealDb.sealCatalogDao(),
                autoSync = false
            )

            val persisted = reopenedFavRepo.allFavorites.first()
            assertEquals("All 4 favorites must survive app close and reopen", 4, persisted.size)
            assertTrue(persisted.any { it.title == "Redüktör Kademe Analizi" && it.moduleKey == "reducer" })
            assertTrue(persisted.any { it.title == "SKF 6205-2RS1" && it.moduleKey == "bearing_catalog" })
            assertTrue(persisted.any { it.targetCode == "35x52x7 HMSA10 RG" && it.moduleKey == "seal_catalog" })
            assertTrue(persisted.any { it.title == "Kasnak Güç & Tork Hesabı" && it.moduleKey == "pulley_belt" })

            reopenedAppDb.close()
            reopenedSealDb.close()
        } finally {
            appDbFile.delete()
            sealDbFile.delete()
        }
    }

    // Test 6: Favoriyi kaldır → Liste anında güncellenmeli
    @Test
    fun `test6 removing favorite updates flow list immediately and syncs source entities`() = runBlocking {
        sealRepo.syncVerifiedCatalog()
        val seal = sealRepo.getByCode("35x52x7 HMSA10 RG")!!
        favoriteRepo.addSealFavorite(seal).getOrThrow()
        favoriteRepo.addBearingFavorite(sampleBearing).getOrThrow()

        val initialList = favoriteRepo.allFavorites.first()
        assertEquals(2, initialList.size)

        val sealFav = initialList.first { it.moduleKey == "seal_catalog" }
        favoriteRepo.removeFavorite(sealFav).getOrThrow()

        val updatedList = favoriteRepo.allFavorites.first()
        assertEquals(1, updatedList.size)
        assertFalse(updatedList.any { it.id == sealFav.id })
        assertEquals("SKF 6205-2RS1", updatedList.first().title)

        val refreshedSeal = sealDb.sealCatalogDao().getByCode("35x52x7 HMSA10 RG")!!
        assertFalse("Removed seal favorite must update seal_catalog.isFavorite=false", refreshedSeal.isFavorite)
    }

    // Test 7: Aynı ürünü iki kez favoriye eklemeye çalış → Mükerrer kayıt oluşmamalı
    @Test
    fun `test7 adding same item twice prevents duplicates`() = runBlocking {
        sealRepo.syncVerifiedCatalog()
        val seal = sealRepo.getByCode("35x52x7 HMSA10 RG")!!

        val calc = CalculationEntity(
            title = "Rulman Ömür Hesabı (6205)",
            category = "Rulman",
            inputSummary = "C=14.8 kN, P=2.4 kN, n=1450 rpm",
            resultSummary = "L10h = 2690 saat",
            formulaUsed = "L10 = (C/P)^3",
            calculationSteps = "Ömür hesaplandı"
        )

        val firstBearing = favoriteRepo.addBearingFavorite(sampleBearing).getOrThrow()
        val secondBearing = favoriteRepo.addBearingFavorite(sampleBearing).getOrThrow()

        val firstSeal = favoriteRepo.addSealFavorite(seal).getOrThrow()
        val secondSeal = favoriteRepo.addSealFavorite(seal).getOrThrow()

        val firstCalc = favoriteRepo.addCalculationFavorite(calc, explicitModuleKey = "bearing").getOrThrow()
        val secondCalc = favoriteRepo.addCalculationFavorite(calc, explicitModuleKey = "bearing").getOrThrow()

        assertTrue(firstBearing)
        assertFalse("Second identical bearing favorite insert must be ignored", secondBearing)
        assertTrue(firstSeal)
        assertFalse("Second identical seal favorite insert must be ignored", secondSeal)
        assertTrue(firstCalc)
        assertFalse("Second identical calculation favorite insert must be ignored", secondCalc)

        val allFavs = favoriteRepo.allFavorites.first()
        assertEquals("Only 3 unique favorites should exist despite 6 add attempts", 3, allFavs.size)

        // Verify unique key alignment matches FavoriteKeyBuilder
        assertTrue(favoriteRepo.isFavorite(FavoriteKeyBuilder.forBearing("SKF", "6205-2RS1")))
        assertTrue(favoriteRepo.isFavorite(FavoriteKeyBuilder.forSeal(seal.manufacturer, seal.code)))
        assertTrue(favoriteRepo.isFavorite(FavoriteKeyBuilder.forCalculation("bearing", calc.title, calc.inputSummary)))
    }

    // Compose UI check: FavoritesTab renders empty state without fake items, then displays real records & remove triggers callback
    @Test
    fun `favoritesTab displays real records with type and date and no fake items when empty`() {
        val favoritesState = androidx.compose.runtime.mutableStateOf<List<FavoriteEntity>>(emptyList())
        var openedItem: FavoriteEntity? = null
        var removedItem: FavoriteEntity? = null

        val testItem = FavoriteEntity(
            id = 42L,
            uniqueKey = "BEARING|SKF|6205-2RS1",
            itemType = "Rulman Kataloğu",
            moduleKey = "bearing_catalog",
            title = "SKF 6205-2RS1",
            subtitle = "25×52×15 mm • Derin Oluklu Bilyalı • C=14.8 kN",
            targetCode = "6205-2RS1",
            targetManufacturer = "SKF",
            createdAt = 1715000000000L
        )

        composeRule.setContent {
            KaplanMekanikTheme {
                FavoritesTab(
                    favorites = favoritesState.value,
                    onOpenFavorite = { openedItem = it },
                    onRemoveFavorite = { removedItem = it }
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("favorites_empty_state").assertIsDisplayed()
        composeRule.onNodeWithText("Favoriler (0)").assertIsDisplayed()

        composeRule.runOnUiThread {
            favoritesState.value = listOf(testItem)
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("Favoriler (1)").assertIsDisplayed()
        composeRule.onNodeWithText("Rulman Kataloğu").assertIsDisplayed()
        composeRule.onNodeWithText("SKF 6205-2RS1").assertIsDisplayed()

        composeRule.onNodeWithTag("btn_open_favorite_42").performClick()
        assertEquals(42L, openedItem?.id)

        composeRule.onNodeWithTag("btn_remove_favorite_42").performClick()
        assertEquals(42L, removedItem?.id)
    }
}
