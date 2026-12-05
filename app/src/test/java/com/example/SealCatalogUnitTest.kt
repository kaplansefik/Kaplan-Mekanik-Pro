package com.example

import com.example.data.repository.SealCatalogSeedData
import com.example.domain.calculations.SealEnvironment
import com.example.domain.calculations.SealFluidType
import com.example.domain.calculations.SealMatchTier
import com.example.domain.calculations.SealMaterialFilter
import com.example.domain.calculations.SealOperatingConditionInput
import com.example.domain.calculations.SealSearchEngine
import com.example.domain.calculations.SealShaftSurface
import com.example.domain.calculations.SealSuitabilityLevel
import com.example.domain.calculations.SealTypeFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

class SealCatalogUnitTest {

    private val catalog = SealCatalogSeedData.verifiedSeals

    @Test
    fun testSealCatalog_AllSixBrandsMaterialsAndTypesPresent() {
        val brands = catalog.map { it.manufacturer }.toSet()
        assertTrue(brands.contains("SKF"))
        assertTrue(brands.contains("Freudenberg / Simrit"))
        assertTrue(brands.contains("NOK"))
        assertTrue(brands.contains("Trelleborg"))
        assertTrue(brands.contains("Corteco"))
        assertTrue(brands.contains("Dichtomatik"))

        val materials = catalog.map { it.material }.toSet()
        assertEquals(
            setOf("NBR", "FKM / Viton", "ACM", "VMQ / Silikon", "EPDM", "PTFE"),
            materials
        )

        // All 6 SealTypeFilters return at least one verified seal
        SealTypeFilter.values().forEach { filter ->
            val matched = catalog.filter { SealSearchEngine.matchesSealType(it, filter) }
            assertTrue("Filter ${filter.label} must match catalog entries", matched.isNotEmpty())
        }

        // Every entry has source, document, and update date metadata
        assertTrue(catalog.all {
            it.technicalDocumentName.isNotBlank() &&
                it.catalogSource.isNotBlank() &&
                it.catalogUpdateDate.isNotBlank()
        })
    }

    @Test
    fun testSealSearch_35x52x7_ExactAcrossAllSixBrands() {
        val result = SealSearchEngine.searchByDimensions(
            catalog = catalog,
            innerDiameterMm = 35.0,
            outerDiameterMm = 52.0,
            widthMm = 7.0,
            toleranceMm = 0.0
        )

        assertTrue(result.hasValidSearchRequest)
        assertTrue(result.exactMatches.isNotEmpty())
        assertTrue(
            result.exactMatches.all {
                it.tier == SealMatchTier.EXACT_3D && it.matchScorePercent == 100.0
            }
        )

        val matchedBrands = result.exactMatches.map { it.seal.manufacturer }.toSet()
        assertEquals(
            setOf("SKF", "Freudenberg / Simrit", "NOK", "Trelleborg", "Corteco", "Dichtomatik"),
            matchedBrands
        )
    }

    @Test
    fun testSealSearch_OmittedWidthListsAll35x52Widths() {
        val result = SealSearchEngine.searchByDimensions(
            catalog = catalog,
            innerDiameterMm = 35.0,
            outerDiameterMm = 52.0,
            widthMm = null,
            toleranceMm = 0.0
        )

        assertFalse(result.widthProvided)
        val widths = result.exactMatches.map { it.seal.widthMm }.toSet()
        assertTrue("Includes 7 mm width", widths.contains(7.0))
        assertTrue("Includes 8 mm width", widths.contains(8.0))
        assertTrue("Includes 10 mm width", widths.contains(10.0))
        assertTrue(
            result.exactMatches.all { it.tier == SealMatchTier.EXACT_2D_NO_WIDTH }
        )
    }

    @Test
    fun testSealSearch_ExactVsNearSeparationAndNoFabrication() {
        // 35 x 52 x 7.5 has no exact match -> exactMatches MUST be empty, nearMatches populated
        val nearResult = SealSearchEngine.searchByDimensions(
            catalog = catalog,
            innerDiameterMm = 35.0,
            outerDiameterMm = 52.0,
            widthMm = 7.5,
            toleranceMm = 1.0
        )

        assertTrue("Exact matches must be empty when width differs", nearResult.exactMatches.isEmpty())
        assertTrue(
            "Near matches should list 35x52x7 within tolerance",
            nearResult.nearMatches.any { it.seal.widthMm == 7.0 && it.tier == SealMatchTier.WITHIN_TOLERANCE }
        )
        assertTrue(
            "Near matches should list 35x52x8 within tolerance",
            nearResult.nearMatches.any { it.seal.widthMm == 8.0 && it.tier == SealMatchTier.WITHIN_TOLERANCE }
        )
        assertTrue(
            nearResult.nearMatches.all {
                it.tier in setOf(SealMatchTier.WITHIN_TOLERANCE, SealMatchTier.NEAR_DIMENSION) &&
                    it.matchScorePercent < 100.0
            }
        )

        // Impossible size must never fabricate results
        val emptyResult = SealSearchEngine.searchByDimensions(
            catalog = catalog,
            innerDiameterMm = 999.0,
            outerDiameterMm = 1400.0,
            widthMm = 20.0,
            toleranceMm = 2.0
        )
        assertTrue(emptyResult.exactMatches.isEmpty())
        assertTrue(emptyResult.nearMatches.isEmpty())
    }

    @Test
    fun testSealSearch_MissingAndInvalidDimensionInputs() {
        val allMissing = SealSearchEngine.searchByDimensions(catalog, null, null, null)
        assertFalse(allMissing.hasValidSearchRequest)
        assertTrue(allMissing.missingInputs.isNotEmpty())

        val widthOnly = SealSearchEngine.searchByDimensions(catalog, null, null, 7.0)
        assertFalse(widthOnly.hasValidSearchRequest)
        assertTrue(widthOnly.statusMessage.contains("İç çap"))

        val invalidGeometry = SealSearchEngine.searchByDimensions(catalog, 60.0, 50.0, 7.0)
        assertFalse(invalidGeometry.hasValidSearchRequest)
        assertTrue(invalidGeometry.validationErrors.isNotEmpty())

        val partialDOnly = SealSearchEngine.searchByDimensions(catalog, 35.0, null, 7.0)
        assertTrue(partialDOnly.hasValidSearchRequest)
        assertTrue("Missing outer diameter flagged", partialDOnly.missingInputs.isNotEmpty())
        assertTrue("Partial matches still returned", partialDOnly.exactMatches.isNotEmpty())
    }

    @Test
    fun testSealStandards_ScopeVerificationAccuracy() {
        // Standard elastomer double lip -> DIN 3760 Form AS / ISO 6194-1 Tip 4
        val hmsa10 = catalog.first { it.code == "35x52x7 HMSA10 RG" }
        assertTrue(hmsa10.standards.contains("DIN 3760 Form AS"))
        assertTrue(hmsa10.standards.contains("ISO 6194-1"))

        // Automotive ACM seal -> includes DIN 3761
        val cortecoAcm = catalog.first { it.code == "BASLRDX7 35x52x7 ACM" }
        assertTrue(cortecoAcm.standards.contains("DIN 3761"))

        // High pressure / PTFE / Cassette seals must NOT falsely claim standard DIN 3760 lip approval
        val ptfeSeal = catalog.first { it.code == "Turcon Varilip PDR 35x52x7" }
        assertTrue(ptfeSeal.standardComplianceScope.contains("kapsamında değildir"))

        val combiSeal = catalog.first { it.code == "Combi SF 45x65x14.5" }
        assertTrue(combiSeal.standards.contains("DIN 3760 dışıdır"))
    }

    @Test
    fun testSealOperatingSuitability_DecoupledAndPhysicalRules() {
        // Check peripheral velocity formula v = pi * 35 * 3000 / 60000 = 5.4978 m/s
        val expectedV = (PI * 35.0 * 3000.0) / 60_000.0
        assertEquals(expectedV, SealSearchEngine.computePeripheralSpeedMps(35.0, 3000.0), 1e-4)

        // EPDM + Mineral Oil: dimension match 100% for 35x52x7, operating suitability NOT_SUITABLE
        val dimAndOp = SealSearchEngine.searchByDimensions(
            catalog = catalog,
            innerDiameterMm = 35.0,
            outerDiameterMm = 52.0,
            widthMm = 7.0,
            toleranceMm = 0.0,
            evaluateConditions = true,
            conditions = SealOperatingConditionInput(
                rpm = 1500.0,
                temperatureC = 135.0,
                pressureBar = 0.4,
                fluid = SealFluidType.MINERAL_OIL,
                shaftSurface = SealShaftSurface.GROUND_HARDENED_45,
                environment = SealEnvironment.CLEAN_INDOOR
            )
        )

        val epdmMatch = dimAndOp.exactMatches.first { it.seal.code == "WA 35x52x7 EPDM" }
        assertEquals(100.0, epdmMatch.matchScorePercent, 0.01)
        assertEquals(SealSuitabilityLevel.NOT_SUITABLE, epdmMatch.operatingSuitability.level)
        assertFalse(epdmMatch.operatingSuitability.isFluidOk)

        // NBR fails at 135°C (max 100°C), while FKM (max 200°C) is SUITABLE
        val nbrMatch = dimAndOp.exactMatches.first { it.seal.code == "35x52x7 HMSA10 RG" }
        assertEquals(SealSuitabilityLevel.NOT_SUITABLE, nbrMatch.operatingSuitability.level)
        assertEquals(false, nbrMatch.operatingSuitability.isTempOk)

        val fkmMatch = dimAndOp.exactMatches.first { it.seal.code == "35x52x7 HMSA10 V" }
        assertEquals(SealSuitabilityLevel.SUITABLE, fkmMatch.operatingSuitability.level)
        assertEquals(true, fkmMatch.operatingSuitability.isTempOk)

        // BABSL has speed-dependent unpublished scalar pressure/speed -> flagged as UNVERIFIED_DATA
        val babsl = catalog.first { it.code == "BABSL 35x52x7 75FKM595" }
        val babslCheck = SealSearchEngine.evaluateOperatingSuitability(
            babsl,
            SealOperatingConditionInput(
                rpm = 1500.0,
                temperatureC = 90.0,
                pressureBar = 2.0,
                fluid = SealFluidType.MINERAL_OIL
            )
        )
        assertTrue(babslCheck.hasUnverifiedLimits)
        assertEquals(SealSuitabilityLevel.UNVERIFIED_DATA, babslCheck.level)

        // Material filter test
        val ptfeFiltered = catalog.filter {
            SealSearchEngine.matchesAllFilters(it, null, SealTypeFilter.ALL, SealMaterialFilter.PTFE)
        }
        assertTrue(ptfeFiltered.all { it.material == "PTFE" })
    }
}
