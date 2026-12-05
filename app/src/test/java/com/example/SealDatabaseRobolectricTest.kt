package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.SealDatabase
import com.example.data.repository.SealCatalogRepository
import com.example.data.repository.SealCatalogSeedData
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SealDatabaseRobolectricTest {

    private lateinit var sealDb: SealDatabase
    private lateinit var repository: SealCatalogRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        sealDb = Room.inMemoryDatabaseBuilder(context, SealDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = SealCatalogRepository(sealDb.sealCatalogDao(), autoSync = false)
    }

    @After
    fun teardown() {
        sealDb.close()
    }

    @Test
    fun `offline seal room database seeds and queries dimensions accurately`() = runBlocking {
        repository.syncVerifiedCatalog()

        val allSeals = repository.getAllSnapshot()
        assertEquals(SealCatalogSeedData.verifiedSeals.size, allSeals.size)

        // Query offline SQLite for 35 x 52 across all brands (width omitted)
        val candidates = repository.queryDimensionCandidates(
            d = 35.0,
            outerD = 52.0,
            b = null,
            searchWindowMm = 0.5
        )
        val manufacturers = candidates.map { it.manufacturer }.toSet()
        assertEquals(6, manufacturers.size)
        assertTrue(candidates.any { it.widthMm == 7.0 })
        assertTrue(candidates.any { it.widthMm == 10.0 })
    }

    @Test
    fun `offline room filter by manufacturer material and query works`() = runBlocking {
        repository.syncVerifiedCatalog()

        val skfViton = repository.filter(
            manufacturer = "SKF",
            material = "FKM / Viton",
            query = "35x52"
        ).first()

        assertTrue(skfViton.isNotEmpty())
        assertTrue(skfViton.all { it.manufacturer == "SKF" && it.material == "FKM / Viton" })
    }

    @Test
    fun `persistent favorites survive controlled catalog sync`() = runBlocking {
        repository.syncVerifiedCatalog()

        val target = repository.getByCode("35x52x7 HMSA10 RG")!!
        repository.setFavorite(target.id, true)

        val favsBeforeSync = repository.favoriteSeals.first()
        assertEquals(1, favsBeforeSync.size)
        assertEquals("35x52x7 HMSA10 RG", favsBeforeSync.first().code)

        // Re-running syncVerifiedCatalog must preserve user's favorite flag
        repository.syncVerifiedCatalog()
        val favsAfterSync = repository.favoriteSeals.first()
        assertEquals(1, favsAfterSync.size)
        assertTrue(favsAfterSync.first().isFavorite)
    }

    @Test
    fun `seal database is strictly separate from bearing app database`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sealDbFile = SealDatabase.getDatabase(context).openHelper.databaseName
        val appDbFile = com.example.data.db.AppDatabase.getDatabase(context).openHelper.databaseName
        assertEquals("kaplan_seal_catalog_db", sealDbFile)
        assertEquals("kaplan_mekanik_db", appDbFile)
        assertNotEquals(sealDbFile, appDbFile)
    }
}
