package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.SealCatalogEntity
import com.example.data.db.SealDatabase
import com.example.data.repository.SealCatalogRepository
import com.example.data.repository.SealCatalogSeedData
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SealP013DbTest {

    private lateinit var sealDb: SealDatabase
    private lateinit var sealRepo: SealCatalogRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        sealDb = Room.inMemoryDatabaseBuilder(context, SealDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        sealRepo = SealCatalogRepository(sealDb.sealCatalogDao(), autoSync = false)
    }

    @After
    fun teardown() {
        sealDb.close()
    }

    @Test
    fun `room sync deduplicates corrupted rows and preserves favorite flag`(): Unit = runBlocking {
        sealRepo.syncVerifiedCatalog()
        val existing = sealRepo.getByCode("35x52x7 HMSA10 RG")!!
        sealRepo.setFavorite(existing.id, true)

        val duplicateRow = existing.copy(id = 0, isFavorite = false, catalogRevision = 0)
        val brokenRow = SealCatalogEntity(
            id = 0,
            manufacturer = "",
            code = "INVALID-0",
            series = "",
            innerDiameterMm = 0.0,
            outerDiameterMm = 0.0,
            widthMm = 0.0,
            sealType = "",
            lipType = "",
            hasDustLip = false,
            housingType = "",
            material = "",
            materialCompoundCode = "",
            standards = "",
            standardComplianceScope = "",
            minTempC = null,
            maxTempC = null,
            maxPressureBar = null,
            maxSpeedMps = null,
            fluidCompatibilitySummary = "",
            shaftSurfaceRequirement = "",
            operatingNotes = "",
            technicalDocumentName = "",
            catalogSource = "",
            catalogUpdateDate = ""
        )
        sealDb.sealCatalogDao().insertAll(listOf(duplicateRow, brokenRow))
        assertEquals(SealCatalogSeedData.verifiedSeals.size + 2, sealDb.sealCatalogDao().getAllSealsSnapshot().size)
        val auditBefore = sealRepo.auditCatalogIntegrity()
        assertEquals(1, auditBefore.duplicateRecords.size)
        assertEquals(1, auditBefore.invalidRecords.size)

        sealRepo.syncVerifiedCatalog()
        val auditAfter = sealRepo.auditCatalogIntegrity()
        assertTrue(auditAfter.isClean)
        assertEquals(SealCatalogSeedData.verifiedSeals.size, sealRepo.getAllSnapshot().size)

        val favs = sealRepo.favoriteSeals.first()
        assertEquals(1, favs.size)
        assertEquals("35x52x7 HMSA10 RG", favs.first().code)

        // Check production singleton name and verify data persists across SQLite close/reopen
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prodDb = SealDatabase.getDatabase(context)
        assertEquals("kaplan_seal_catalog_db", prodDb.openHelper.databaseName)
        val prodRepo = SealCatalogRepository(prodDb.sealCatalogDao(), autoSync = false)
        prodRepo.syncVerifiedCatalog()
        val prodTarget = prodRepo.getByCode("35x52x7 HMSA10 RG")!!
        prodRepo.setFavorite(prodTarget.id, true)
        assertEquals(1, prodDb.openHelper.readableDatabase.version)
        prodDb.close()

        val reopenedDb = Room.databaseBuilder(context, SealDatabase::class.java, "kaplan_seal_catalog_db")
            .allowMainThreadQueries()
            .build()
        val reopenedRepo = SealCatalogRepository(reopenedDb.sealCatalogDao(), autoSync = false)
        reopenedRepo.syncVerifiedCatalog()
        assertTrue(reopenedRepo.getByCode("35x52x7 HMSA10 RG")!!.isFavorite)
        reopenedDb.close()
    }
}
