package com.example

import com.example.data.db.SealCatalogEntity
import com.example.data.repository.SealCatalogSeedData
import com.example.domain.calculations.SealApplicationType
import com.example.domain.calculations.SealDimensionUnit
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

class SealP013Test {

    private val catalog = SealCatalogSeedData.verifiedSeals

    @Test
    fun `1_exact dimension match and ascending diameter sorting`() {
        val result = SealSearchEngine.searchByDimensions(
            catalog = catalog,
            innerDiameterMm = 35.0,
            outerDiameterMm = 52.0,
            widthMm = 7.0,
            toleranceMm = 0.0
        )
        assertTrue(result.hasValidSearchRequest)
        assertTrue(result.exactMatches.isNotEmpty())
        assertTrue(result.exactMatches.all { it.tier == SealMatchTier.EXACT_3D && it.totalErrorMm == 0.0 })
        assertTrue(result.exactMatches.all { it.seal.innerDiameterMm == 35.0 && it.seal.outerDiameterMm == 52.0 && it.seal.widthMm == 7.0 })

        // Verify partial d-only search sorts results in ascending order of size
        val partial = SealSearchEngine.searchByDimensions(
            catalog = catalog,
            innerDiameterMm = 35.0,
            outerDiameterMm = null,
            widthMm = null,
            toleranceMm = 0.0
        )
        assertTrue(partial.exactMatches.size >= 3)
        for (i in 1 until partial.exactMatches.size) {
            val prev = partial.exactMatches[i - 1].seal
            val curr = partial.exactMatches[i].seal
            assertTrue(prev.outerDiameterMm <= curr.outerDiameterMm)
        }
    }

    @Test
    fun `2_near dimension match separates from exact and does not fabricate missing codes`() {
        val near = SealSearchEngine.searchByDimensions(
            catalog = catalog,
            innerDiameterMm = 35.0,
            outerDiameterMm = 52.0,
            widthMm = 7.5,
            toleranceMm = 1.0
        )
        assertTrue(near.hasValidSearchRequest)
        assertTrue(near.exactMatches.isEmpty())
        assertTrue(near.nearMatches.any { it.seal.widthMm == 7.0 && it.tier == SealMatchTier.WITHIN_TOLERANCE })
        assertTrue(near.nearMatches.all { it.matchScorePercent < 100.0 })

        val missingCatalogSize = SealSearchEngine.searchByDimensions(
            catalog = catalog,
            innerDiameterMm = 777.0,
            outerDiameterMm = 888.0,
            widthMm = 15.0,
            toleranceMm = 2.0
        )
        assertTrue(missingCatalogSize.hasValidSearchRequest)
        assertTrue(missingCatalogSize.exactMatches.isEmpty())
        assertTrue(missingCatalogSize.nearMatches.isEmpty())
    }

    @Test
    fun `3_invalid diameters and NaN Infinity rejection`() {
        val dGreaterThanOuter = SealSearchEngine.searchByDimensions(catalog, 60.0, 50.0, 7.0)
        assertFalse(dGreaterThanOuter.hasValidSearchRequest)
        assertTrue(dGreaterThanOuter.validationErrors.any { it.contains("küçük olmalıdır") })

        val dEqualOuter = SealSearchEngine.searchByDimensions(catalog, 50.0, 50.0, 7.0)
        assertFalse(dEqualOuter.hasValidSearchRequest)
        assertTrue(dEqualOuter.validationErrors.isNotEmpty())

        val nanInput = SealSearchEngine.searchByDimensions(catalog, Double.NaN, 52.0, 7.0)
        assertFalse(nanInput.hasValidSearchRequest)
        assertTrue(nanInput.validationErrors.isNotEmpty())

        val infTol = SealSearchEngine.searchByDimensions(catalog, 35.0, 52.0, 7.0, toleranceMm = Double.POSITIVE_INFINITY)
        assertFalse(infTol.hasValidSearchRequest)
        assertTrue(infTol.validationErrors.isNotEmpty())
    }

    @Test
    fun `4_negative and zero dimensions are rejected`() {
        val negD = SealSearchEngine.searchByDimensions(catalog, -35.0, 52.0, 7.0)
        assertFalse(negD.hasValidSearchRequest)
        assertTrue(negD.validationErrors.any { it.contains("İç çap") })

        val zeroOuterD = SealSearchEngine.searchByDimensions(catalog, 35.0, 0.0, 7.0)
        assertFalse(zeroOuterD.hasValidSearchRequest)
        assertTrue(zeroOuterD.validationErrors.any { it.contains("Dış çap") })

        val negWidth = SealSearchEngine.searchByDimensions(catalog, 35.0, 52.0, -2.0)
        assertFalse(negWidth.hasValidSearchRequest)
        assertTrue(negWidth.validationErrors.any { it.contains("Genişlik") })

        val parsedZero = SealSearchEngine.parseDimensionField("0", "İç çap (d)", SealDimensionUnit.MM)
        assertTrue(parsedZero.isInvalid)
        assertNull(parsedZero.valueMm)

        val parsedNeg = SealSearchEngine.parseDimensionField("-12,5", "Dış çap (D)", SealDimensionUnit.MM)
        assertTrue(parsedNeg.isInvalid)
        assertNull(parsedNeg.valueMm)
    }

    @Test
    fun `5_missing inputs produce clean warnings without false results`() {
        val allEmpty = SealSearchEngine.searchByDimensions(catalog, null, null, null)
        assertFalse(allEmpty.hasValidSearchRequest)
        assertTrue(allEmpty.missingInputs.isNotEmpty())
        assertTrue(allEmpty.exactMatches.isEmpty())

        val widthOnly = SealSearchEngine.searchByDimensions(catalog, null, null, 7.0)
        assertFalse(widthOnly.hasValidSearchRequest)
        assertTrue(widthOnly.statusMessage.contains("İç çap"))

        val textGarbage = SealSearchEngine.parseDimensionField("abc", "İç çap (d)", SealDimensionUnit.MM)
        assertTrue(textGarbage.isInvalid)
        assertNotNull(textGarbage.errorMessage)
    }

    @Test
    fun `6_seal type filtering matches DIN 3760 and special rotary families accurately`() {
        SealTypeFilter.values().forEach { filter ->
            val matched = catalog.filter { SealSearchEngine.matchesSealType(it, filter) }
            assertTrue("Filter $filter should have catalog items", matched.isNotEmpty())
        }

        val doubleLip = catalog.filter { SealSearchEngine.matchesSealType(it, SealTypeFilter.DOUBLE_LIP_DUST) }
        assertTrue(doubleLip.all { it.hasDustLip || it.sealType.contains("çift", ignoreCase = true) || it.sealType.contains("Toz", ignoreCase = true) })

        val special = catalog.filter { SealSearchEngine.matchesSealType(it, SealTypeFilter.SPECIAL_INDUSTRIAL) }
        assertTrue(special.all { it.sealType.contains("Özel tip", ignoreCase = true) })
    }

    @Test
    fun `7_material filtering and unverified PU disclosure`() {
        SealMaterialFilter.values().forEach { matFilter ->
            val matched = catalog.filter {
                SealSearchEngine.matchesAllFilters(it, null, SealTypeFilter.ALL, matFilter)
            }
            assertTrue("Material $matFilter should return verified items", matched.isNotEmpty())
            if (matFilter.dbValue != null) {
                assertTrue(matched.all { it.material == matFilter.dbValue })
            }
        }

        // Verify PU is NOT fabricated into the catalog as a verified seal material
        assertFalse(catalog.any { it.material.equals("PU", ignoreCase = true) || it.material.contains("Poliüretan", ignoreCase = true) })
    }

    @Test
    fun `8_unit conversion cm inch micron and comma decimals work cleanly`() {
        val cmOutcome = SealSearchEngine.parseDimensionField("3,5", "İç çap (d)", SealDimensionUnit.CM)
        assertFalse(cmOutcome.isInvalid)
        assertEquals(35.0, cmOutcome.valueMm!!, 1e-6)

        val inchOutcome = SealSearchEngine.parseDimensionField("1.0", "İç çap (d)", SealDimensionUnit.INCH)
        assertFalse(inchOutcome.isInvalid)
        assertEquals(25.4, inchOutcome.valueMm!!, 1e-6)

        val micronOutcome = SealSearchEngine.parseDimensionField("35000", "İç çap (d)", SealDimensionUnit.MICRON)
        assertFalse(micronOutcome.isInvalid)
        assertEquals(35.0, micronOutcome.valueMm!!, 1e-6)

        val backToCm = SealSearchEngine.convertMmToUnit(52.0, SealDimensionUnit.CM)
        assertEquals(5.2, backToCm!!, 1e-6)

        // End-to-end dimension search using parsed cm inputs finds exact 35x52x7 seal
        val dCm = SealSearchEngine.parseDimensionField("3,5", "İç çap (d)", SealDimensionUnit.CM).valueMm
        val outerCm = SealSearchEngine.parseDimensionField("5,2", "Dış çap (D)", SealDimensionUnit.CM).valueMm
        val bCm = SealSearchEngine.parseDimensionField("0,7", "Genişlik (b)", SealDimensionUnit.CM).valueMm
        val res = SealSearchEngine.searchByDimensions(catalog, dCm, outerCm, bCm, toleranceMm = 0.0)
        assertTrue(res.exactMatches.isNotEmpty())
        assertTrue(res.exactMatches.all { it.seal.code.contains("35x52x7") || it.seal.innerDiameterMm == 35.0 })
    }

    @Test
    fun `9_operating suitability evaluates speed temp pressure fluid and unsupported app types`() {
        val hmsaViton = catalog.first { it.code == "35x52x7 HMSA10 V" }
        val expectedSpeed = (PI * 35.0 * 1500.0) / 60_000.0
        assertEquals(expectedSpeed, SealSearchEngine.computePeripheralSpeedMps(35.0, 1500.0), 1e-6)

        // Suitable case
        val suitable = SealSearchEngine.evaluateOperatingSuitability(
            hmsaViton,
            SealOperatingConditionInput(
                rpm = 1500.0,
                temperatureC = 110.0,
                pressureBar = 0.3,
                fluid = SealFluidType.MINERAL_OIL,
                shaftSurface = SealShaftSurface.GROUND_HARDENED_45,
                environment = SealEnvironment.CLEAN_INDOOR,
                applicationType = SealApplicationType.ROTARY_SHAFT
            )
        )
        assertEquals(SealSuitabilityLevel.SUITABLE, suitable.level)
        assertEquals(true, suitable.isTempOk)
        assertEquals(true, suitable.isPressureOk)
        assertEquals(true, suitable.isSpeedOk)
        assertTrue(suitable.isFluidOk)

        // Conditional suitability (soft turned shaft)
        val conditional = SealSearchEngine.evaluateOperatingSuitability(
            hmsaViton,
            SealOperatingConditionInput(
                rpm = 1500.0,
                temperatureC = 90.0,
                pressureBar = 0.3,
                shaftSurface = SealShaftSurface.SOFT_TURNED
            )
        )
        assertEquals(SealSuitabilityLevel.SUITABLE_WITH_NOTES, conditional.level)
        assertTrue(conditional.notes.isNotEmpty())

        // Unsupported linear hydraulic application must be flagged NOT_SUITABLE
        val linearReject = SealSearchEngine.evaluateOperatingSuitability(
            hmsaViton,
            SealOperatingConditionInput(
                rpm = 0.0,
                temperatureC = 60.0,
                pressureBar = 0.3,
                applicationType = SealApplicationType.LINEAR_HYDRAULIC
            )
        )
        assertEquals(SealSuitabilityLevel.NOT_SUITABLE, linearReject.level)
        assertTrue(linearReject.issues.any { it.contains("doğrusal hidrolik", ignoreCase = true) })

        // Negative pressure / RPM flagged as NOT_SUITABLE
        val negPressure = SealSearchEngine.evaluateOperatingSuitability(
            hmsaViton,
            SealOperatingConditionInput(rpm = -100.0, pressureBar = -1.0, temperatureC = 50.0)
        )
        assertEquals(SealSuitabilityLevel.NOT_SUITABLE, negPressure.level)
        assertTrue(negPressure.issues.size >= 2)

        // Unverified unpublished p*v limit (BABSL)
        val babsl = catalog.first { it.code == "BABSL 35x52x7 75FKM595" }
        val unverified = SealSearchEngine.evaluateOperatingSuitability(
            babsl,
            SealOperatingConditionInput(rpm = 1500.0, temperatureC = 90.0, pressureBar = 1.5)
        )
        assertEquals(SealSuitabilityLevel.UNVERIFIED_DATA, unverified.level)
        assertTrue(unverified.hasUnverifiedLimits)
        assertTrue(unverified.notes.any { it.contains("Üretici verisi doğrulanmadı") })
    }

    @Test
    fun `10_empty catalog and duplicate or invalid row detection`() {
        val emptyRes = SealSearchEngine.searchByDimensions(emptyList(), 35.0, 52.0, 7.0)
        assertTrue(emptyRes.hasValidSearchRequest)
        assertTrue(emptyRes.exactMatches.isEmpty())
        assertTrue(emptyRes.nearMatches.isEmpty())

        // Verified seed catalog must have 0 invalid and 0 duplicate records
        val seedReport = SealSearchEngine.validateAndDeduplicateCatalog(catalog)
        assertTrue("Verified catalog must be clean", seedReport.isClean)
        assertEquals(catalog.size, seedReport.validUniqueSeals.size)

        // Inject duplicate & malformed rows and verify deduplication preserves favorite flag
        val sample = catalog.first().copy(id = 1, isFavorite = true, catalogRevision = 1)
        val newerDup = sample.copy(id = 2, isFavorite = false, catalogRevision = 2)
        val malformed = SealCatalogEntity(
            id = 3,
            manufacturer = "",
            code = "BAD-ROW",
            series = "",
            innerDiameterMm = -5.0,
            outerDiameterMm = 2.0,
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

        val audit = SealSearchEngine.validateAndDeduplicateCatalog(listOf(sample, newerDup, malformed))
        assertEquals(1, audit.validUniqueSeals.size)
        assertEquals(1, audit.duplicateRecords.size)
        assertEquals(1, audit.invalidRecords.size)
        assertTrue("Favorite flag must survive deduplication", audit.validUniqueSeals.first().isFavorite)
        assertEquals(2, audit.validUniqueSeals.first().catalogRevision)
    }
}
