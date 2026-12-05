package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.db.SealDatabase
import com.example.data.membership.FreeAccessRegistry
import com.example.data.repository.CalculationRepository
import com.example.data.repository.FavoriteKeyBuilder
import com.example.data.repository.FavoriteRepository
import com.example.data.repository.LocalFavoriteRepository
import com.example.data.repository.NoteRepository
import com.example.domain.civil.CivilBeamSupportType
import com.example.domain.civil.CivilBoltDiameter
import com.example.domain.civil.CivilBoltGrade
import com.example.domain.civil.CivilConcreteCalculator
import com.example.domain.civil.CivilConcreteClass
import com.example.domain.civil.CivilFoundationSoilCalculator
import com.example.domain.civil.CivilFoundationType
import com.example.domain.civil.CivilLoadType
import com.example.domain.civil.CivilMaterialsQuantityCalculator
import com.example.domain.civil.CivilRebarGrade
import com.example.domain.civil.CivilSectionShape
import com.example.domain.civil.CivilSlabContinuity
import com.example.domain.civil.CivilSoilClass
import com.example.domain.civil.CivilStaticsCalculator
import com.example.domain.civil.CivilSteelCalculator
import com.example.domain.civil.CivilSteelFamily
import com.example.domain.civil.CivilSteelGrade
import com.example.domain.civil.CivilSteelSectionsCatalog
import com.example.domain.platform.EngineeringDiscipline
import com.example.domain.platform.EngineeringUnitSystem
import com.example.domain.platform.ModuleAvailabilityStatus
import com.example.domain.platform.PlatformModuleRegistry
import com.example.domain.platform.StandardVerificationStatus
import com.example.domain.platform.TechnicalStandardsRegistry
import com.example.ui.components.ProvideKaplanLayoutInfo
import com.example.ui.screens.DisciplineHubScreen
import com.example.ui.screens.civil.CivilToolScreen
import com.example.ui.theme.KaplanMekanikTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w1400dp-h1400dp-xxhdpi")
class CivilStructuralP7Test {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var appDb: AppDatabase
    private lateinit var sealDb: SealDatabase
    private lateinit var calcRepo: CalculationRepository
    private lateinit var noteRepo: NoteRepository
    private lateinit var favoriteRepo: FavoriteRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        appDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        sealDb = Room.inMemoryDatabaseBuilder(context, SealDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        calcRepo = CalculationRepository(appDb.calculationDao())
        noteRepo = NoteRepository(appDb.noteDao())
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

    // =========================================================================
    // 1. Statik ve Mukavemet Hesaplamaları
    // =========================================================================
    @Test
    fun statics_simplySupportedUdl_matchesExactHandFormulasAndDiagrams() {
        // q = 20 kN/m, L = 6 m, rect b = 300 mm, h = 500 mm, E = 30 GPa
        val res = CivilStaticsCalculator.calculateBeamAndStrength(
            supportType = CivilBeamSupportType.SIMPLY_SUPPORTED,
            loadType = CivilLoadType.UNIFORM_UDL,
            spanMeters = 6.0,
            udlKnPerM = 20.0,
            pointLoadKn = 0.0,
            pointLoadDistanceMeters = 0.0,
            axialForceKn = 0.0,
            sectionShape = CivilSectionShape.RECTANGULAR,
            dim1Mm = 300.0,
            dim2Mm = 500.0,
            elasticModulusGpa = 30.0
        )
        assertTrue(res.isValid)
        // R_A = R_B = qL/2 = 60 kN; M_max = qL^2/8 = 20*36/8 = 90 kN*m
        val ra = res.results.first { it.key == "ra" }.numericValue!!
        val rb = res.results.first { it.key == "rb" }.numericValue!!
        val mmax = res.results.first { it.key == "mmax" }.numericValue!!
        val iyCm4 = res.results.first { it.key == "iy" }.numericValue!!
        val wyCm3 = res.results.first { it.key == "wy" }.numericValue!!
        val deltaMm = res.results.first { it.key == "delta" }.numericValue!!

        assertEquals(60.0, ra, 0.01)
        assertEquals(60.0, rb, 0.01)
        assertEquals(90.0, mmax, 0.01)
        assertEquals(120.0, res.results.first { it.key == "total_v" }.numericValue!!, 0.01)
        assertEquals(250.0, res.results.first { it.key == "yc" }.numericValue!!, 0.01)
        // I = 300 * 500^3 / 12 = 3.125e9 mm4 = 312500 cm4; W = 300 * 500^2 / 6 = 12500 cm3
        assertEquals(312500.0, iyCm4, 0.1)
        assertEquals(12500.0, wyCm3, 0.1)
        // EI = 30e3 * 3.125e9 / 1e9 = 93750 kN·m²; delta = 5*20*6^4 / (384*93750) * 1000 = 3.6 mm
        assertEquals(3.6, deltaMm, 0.05)
        assertEquals(41, res.diagramPoints.size)
    }

    @Test
    fun statics_cantileverPointLoadAndTSection_computesCentroidSafetyFactorAndCombinedStress() {
        // bf=400, tf=100 -> A_f=40000, y_f=450; bw=200, hw=400 -> A_w=80000, y_w=200
        // y_c = (40000*450 + 80000*200)/120000 = 34000000/120000 = 283.333 mm
        val res = CivilStaticsCalculator.calculateBeamAndStrength(
            supportType = CivilBeamSupportType.CANTILEVER,
            loadType = CivilLoadType.POINT_LOAD,
            spanMeters = 3.0,
            udlKnPerM = 0.0,
            pointLoadKn = 15.0,
            pointLoadDistanceMeters = 3.0,
            axialForceKn = 100.0,
            sectionShape = CivilSectionShape.T_SECTION,
            dim1Mm = 400.0,
            dim2Mm = 100.0,
            dim3Mm = 200.0,
            dim4Mm = 500.0,
            elasticModulusGpa = 30.0,
            allowableStressMpa = 20.0
        )
        assertTrue(res.isValid)
        // R_A = 15 kN, M_A = -45 kN*m
        assertEquals(15.0, res.results.first { it.key == "ra" }.numericValue!!, 0.01)
        assertEquals(45.0, res.results.first { it.key == "mmax" }.numericValue!!, 0.01)
        assertEquals(283.33, res.results.first { it.key == "yc" }.numericValue!!, 0.1)
        val sigmaTot = res.results.first { it.key == "sigma_tot" }.numericValue!!
        assertTrue(sigmaTot > 0.0)
        val sf = res.results.first { it.key == "safety_factor" }.numericValue!!
        assertEquals(20.0 / sigmaTot, sf, 0.05)
        assertTrue(res.statusBadgeTr!!.contains("SF="))

        // Unsafe allowable stress should yield SF < 1.0 and warning
        val unsafe = CivilStaticsCalculator.calculateBeamAndStrength(
            supportType = CivilBeamSupportType.CANTILEVER,
            loadType = CivilLoadType.POINT_LOAD,
            spanMeters = 3.0,
            udlKnPerM = 0.0,
            pointLoadKn = 15.0,
            pointLoadDistanceMeters = 3.0,
            axialForceKn = 100.0,
            sectionShape = CivilSectionShape.T_SECTION,
            dim1Mm = 400.0,
            dim2Mm = 100.0,
            dim3Mm = 200.0,
            dim4Mm = 500.0,
            elasticModulusGpa = 30.0,
            allowableStressMpa = 2.0
        )
        assertTrue(unsafe.isValid)
        assertTrue(unsafe.results.first { it.key == "safety_factor" }.numericValue!! < 1.0)
        assertTrue(unsafe.statusBadgeTr!!.contains("Aşıldı", ignoreCase = true))

        // Negative allowable stress rejected cleanly
        val invalidAllow = CivilStaticsCalculator.calculateBeamAndStrength(
            supportType = CivilBeamSupportType.SIMPLY_SUPPORTED,
            loadType = CivilLoadType.UNIFORM_UDL,
            spanMeters = 5.0,
            udlKnPerM = 10.0,
            pointLoadKn = 0.0,
            pointLoadDistanceMeters = 0.0,
            axialForceKn = 0.0,
            sectionShape = CivilSectionShape.RECTANGULAR,
            dim1Mm = 250.0,
            dim2Mm = 500.0,
            allowableStressMpa = -5.0
        )
        assertFalse(invalidAllow.isValid)
    }

    // =========================================================================
    // 2. Betonarme Hesaplamaları (TS 500 & TBDY 2018)
    // =========================================================================
    @Test
    fun concrete_beamColumnSlabAndRebarMetraj_produceValidStructuralOutputs() {
        val beam = CivilConcreteCalculator.calculateBeamSizingAndRebar(
            spanMeters = 5.5,
            designMomentKnM = 120.0,
            beamWidthMm = 300.0,
            beamHeightMm = null,
            concreteClass = CivilConcreteClass.C30,
            rebarGrade = CivilRebarGrade.B420C,
            preferredBarDiameterMm = 16
        )
        assertTrue(beam.isValid)
        assertTrue(beam.results.first { it.key == "as_req" }.numericValue!! > 0.0)
        assertTrue(beam.results.first { it.key == "conc_vol" }.numericValue!! > 0.0)

        val colOverloaded = CivilConcreteCalculator.calculateColumnSection(
            axialLoadNdKn = 2200.0,
            columnWidthMm = 300.0,
            columnDepthMm = 300.0,
            columnHeightMeters = 3.0,
            concreteClass = CivilConcreteClass.C25
        )
        assertTrue(colOverloaded.isValid)
        // 2200e3 / (90000 * 25) = 0.978 > 0.40 -> warns clearly!
        assertTrue(colOverloaded.statusBadgeTr!!.contains("Aşıldı", ignoreCase = true))

        val slab = CivilConcreteCalculator.calculateSlabThicknessAndRebar(
            shortSpanMeters = 4.0,
            longSpanMeters = 5.0,
            continuity = CivilSlabContinuity.TWO_WAY_SLAB,
            momentPerMeterKnM = 12.0
        )
        assertTrue(slab.isValid)
        assertTrue(slab.results.first { it.key == "hf_prac" }.numericValue!! >= 120.0)

        // 10 x Ø16 x 12 m over 2.0 m distribution width -> s = 20 cm, unit weight = 1.578 kg/m -> ~189.4 kg
        val metraj = CivilConcreteCalculator.calculateRebarAndConcreteQuantity(
            barDiameterMm = 16,
            barCount = 10,
            barLengthMeters = 12.0,
            concreteVolumeM3 = 2.0,
            distributionWidthMeters = 2.0
        )
        assertTrue(metraj.isValid)
        assertEquals(189.40, metraj.results.first { it.key == "total_kg" }.numericValue!!, 0.5)
        assertEquals(20.0, metraj.results.first { it.key == "spacing_cm" }.numericValue!!, 0.05)
        assertTrue(metraj.results.first { it.key == "as_per_m" }.numericValue!! > 9.9)

        val invalidDist = CivilConcreteCalculator.calculateRebarAndConcreteQuantity(
            barDiameterMm = 16,
            barCount = 10,
            barLengthMeters = 12.0,
            concreteVolumeM3 = 2.0,
            distributionWidthMeters = 0.0
        )
        assertFalse(invalidDist.isValid)
    }

    // =========================================================================
    // 3. Çelik Konstrüksiyon, Doğrulanmış Katalog & Profil Karşılaştırması
    // =========================================================================
    @Test
    fun steel_verifiedCatalogLookupComparisonAndOutOfTableRejection() {
        val ipe240 = CivilSteelSectionsCatalog.findByDesignation("IPE 240")
        assertNotNull(ipe240)
        assertEquals(30.7, ipe240!!.massKgPerM, 0.01)
        assertEquals(39.1, ipe240.areaCm2, 0.01)
        assertEquals(3892.0, ipe240.iyCm4, 0.1)

        assertTrue(CivilSteelSectionsCatalog.profilesForFamily(CivilSteelFamily.HEA).size >= 15)
        assertTrue(CivilSteelSectionsCatalog.profilesForFamily(CivilSteelFamily.HEB).size >= 15)
        assertTrue(CivilSteelSectionsCatalog.profilesForFamily(CivilSteelFamily.UPN).size >= 15)
        assertNull(CivilSteelSectionsCatalog.findByDesignation("CUSTOM-BOX-999"))

        // Out-of-table profile must NOT fabricate values
        val missingRes = CivilSteelCalculator.calculateProfileStrengthAndBuckling(
            designation = "CUSTOM-999",
            steelGrade = CivilSteelGrade.S275,
            axialForceKn = 100.0,
            isCompression = true,
            bendingMomentYKnM = 20.0,
            bucklingLengthMeters = 4.0,
            elementLengthMeters = 5.0
        )
        assertFalse(missingRes.isValid)
        assertTrue(missingRes.validationErrors.first().contains("CUSTOM-999"))

        val validProfileRes = CivilSteelCalculator.calculateProfileStrengthAndBuckling(
            designation = "HEB 200",
            steelGrade = CivilSteelGrade.S275,
            axialForceKn = 250.0,
            isCompression = true,
            bendingMomentYKnM = 35.0,
            bucklingLengthMeters = 3.5,
            elementLengthMeters = 3.5
        )
        assertTrue(validProfileRes.isValid)

        // Side-by-side profile comparison
        val cmpRes = CivilSteelCalculator.compareProfiles(
            designationA = "IPE 240",
            designationB = "HEA 200",
            steelGrade = CivilSteelGrade.S275,
            axialForceKn = 120.0,
            isCompression = true,
            bendingMomentYKnM = 30.0,
            bucklingLengthMeters = 4.0,
            elementLengthMeters = 6.0
        )
        assertTrue(cmpRes.isValid)
        assertEquals(9, cmpRes.comparisonMetrics.size)
        val hea200 = CivilSteelSectionsCatalog.findByDesignation("HEA 200")!!
        val expectedMassDiff = (hea200.massKgPerM - ipe240.massKgPerM) * 6.0
        assertEquals(expectedMassDiff, cmpRes.results.first { it.key == "mass_diff" }.numericValue!!, 0.2)

        val missingCmp = CivilSteelCalculator.compareProfiles(
            designationA = "IPE 240",
            designationB = "CUSTOM-B-777",
            steelGrade = CivilSteelGrade.S275,
            axialForceKn = 100.0,
            isCompression = true,
            bendingMomentYKnM = 20.0,
            bucklingLengthMeters = 4.0,
            elementLengthMeters = 6.0
        )
        assertFalse(missingCmp.isValid)

        val connRes = CivilSteelCalculator.calculateSimpleBoltAndWeldConnection(
            shearForceVEdKn = 120.0,
            boltDiameter = CivilBoltDiameter.M20,
            boltGrade = CivilBoltGrade.B8_8,
            boltCount = 4,
            shearPlanes = 1,
            plateThicknessMm = 12.0,
            plateSteelGrade = CivilSteelGrade.S275,
            weldThroatAMm = 5.0,
            weldTotalLengthMm = 200.0
        )
        assertTrue(connRes.isValid)
        assertTrue(connRes.results.first { it.key == "fv_group" }.numericValue!! > 120.0)
    }

    // =========================================================================
    // 4. Temel ve Zemin (Zemin Etüdü Dürüstlük Kilidi & Temel Metrajı)
    // =========================================================================
    @Test
    fun foundation_blocksConfirmationWithoutSoilStudyAndComputesMetrajAndGeotechWarnings() {
        val missingQem = CivilFoundationSoilCalculator.calculateFoundationAndExcavation(
            foundationType = CivilFoundationType.ISOLATED_PAD,
            axialLoadNKn = 600.0,
            momentMKnm = 40.0,
            soilReportVerified = false,
            allowableBearingKpa = null,
            footingLengthLM = null,
            footingWidthBM = null,
            footingHeightHM = 0.50,
            excavationDepthMeters = 1.50
        )
        assertFalse(missingQem.isValid)
        assertTrue(missingQem.validationErrors.any { it.contains("q_em") })

        val unverifiedTrial = CivilFoundationSoilCalculator.calculateFoundationAndExcavation(
            foundationType = CivilFoundationType.ISOLATED_PAD,
            axialLoadNKn = 600.0,
            momentMKnm = 20.0,
            soilReportVerified = false,
            allowableBearingKpa = 200.0,
            footingLengthLM = 2.0,
            footingWidthBM = 2.0,
            footingHeightHM = 0.50,
            excavationDepthMeters = 1.50,
            workingMarginMeters = 0.50,
            leanConcreteThicknessMeters = 0.10
        )
        assertTrue(unverifiedTrial.isValid)
        assertNotNull(unverifiedTrial.safetyOrHonestyNoticeTr)
        assertTrue(unverifiedTrial.statusBadgeTr!!.contains("DOĞRULANMADI"))

        val verified = CivilFoundationSoilCalculator.calculateFoundationAndExcavation(
            foundationType = CivilFoundationType.ISOLATED_PAD,
            axialLoadNKn = 600.0,
            momentMKnm = 20.0,
            soilReportVerified = true,
            allowableBearingKpa = 200.0,
            footingLengthLM = 2.0,
            footingWidthBM = 2.0,
            footingHeightHM = 0.50,
            excavationDepthMeters = 1.50,
            workingMarginMeters = 0.50,
            leanConcreteThicknessMeters = 0.10,
            concreteClass = CivilConcreteClass.C30,
            rebarGrade = CivilRebarGrade.B420C,
            rebarDiameterMm = 14,
            soilClass = CivilSoilClass.ZE,
            frictionAngleDeg = 28.0,
            cohesionKpa = 10.0,
            groundwaterDepthMeters = 1.20,
            soilUnitWeightKnM3 = 18.5
        )
        assertTrue(verified.isValid)
        assertNull(verified.safetyOrHonestyNoticeTr)
        // V_conc = 2*2*0.5 = 2.0 m3; V_lean = 2.2*2.2*0.1 = 0.484 m3; V_exc = 3*3*1.5 = 13.5 m3; backfill = 11.016 m3
        // Formwork = 2*(2+2)*0.5 = 4.0 m2
        assertEquals(2.0, verified.results.first { it.key == "conc_vol" }.numericValue!!, 0.01)
        assertEquals(4.0, verified.results.first { it.key == "form_area" }.numericValue!!, 0.01)
        assertEquals(13.5, verified.results.first { it.key == "exc_vol" }.numericValue!!, 0.01)
        assertEquals(11.02, verified.results.first { it.key == "backfill_vol" }.numericValue!!, 0.05)
        assertTrue(verified.results.first { it.key == "bearing_sf" }.numericValue!! > 1.0)
        assertTrue(verified.results.first { it.key == "rebar_kg" }.numericValue!! > 0.0)
        assertTrue(verified.results.any { it.key == "rebar_layout" && it.displayValue.contains("Ø14") })
        assertTrue(verified.assumptionsAndWarnings.any { it.contains("Yeraltı suyu") })
        assertTrue(verified.assumptionsAndWarnings.any { it.contains("ZE") })

        // Strip footing metraj (10m length, 1.2m width, 0.5m height -> formwork = 2 * 10 * 0.5 = 10 m2)
        val strip = CivilFoundationSoilCalculator.calculateFoundationAndExcavation(
            foundationType = CivilFoundationType.STRIP_FOOTING,
            axialLoadNKn = 1500.0,
            momentMKnm = 10.0,
            soilReportVerified = true,
            allowableBearingKpa = 200.0,
            footingLengthLM = 10.0,
            footingWidthBM = 1.2,
            footingHeightHM = 0.50,
            excavationDepthMeters = 1.20
        )
        assertTrue(strip.isValid)
        assertEquals(10.0, strip.results.first { it.key == "form_area" }.numericValue!!, 0.01)

        // Invalid phi / gamma rejected cleanly
        val badGeotech = CivilFoundationSoilCalculator.calculateFoundationAndExcavation(
            foundationType = CivilFoundationType.ISOLATED_PAD,
            axialLoadNKn = 600.0,
            momentMKnm = 0.0,
            soilReportVerified = true,
            allowableBearingKpa = 200.0,
            footingLengthLM = 2.0,
            footingWidthBM = 2.0,
            footingHeightHM = 0.50,
            excavationDepthMeters = 1.50,
            frictionAngleDeg = 70.0,
            soilUnitWeightKnM3 = 5.0
        )
        assertFalse(badGeotech.isValid)
        assertEquals(2, badGeotech.validationErrors.size)
    }

    // =========================================================================
    // 5. Yapı Malzemesi ve Metraj (Seramik/Kaplama & Keşif Özeti Dahil)
    // =========================================================================
    @Test
    fun materialsQuantity_appliesOpeningsDeductionWasteAndTotalCost() {
        val res = CivilMaterialsQuantityCalculator.calculateProjectQuantityAndCost(
            concreteNetM3 = 10.0,
            formworkNetM2 = 50.0,
            rebarNetKg = 1000.0,
            wallGrossM2 = 100.0,
            openingsM2 = 20.0,
            plasterCoatsAreaM2 = 160.0,
            paintAreaM2 = 160.0,
            screedFloorAreaM2 = 100.0,
            screedThicknessCm = 5.0,
            wastePercent = 10.0,
            concreteUnitPrice = 3000.0,
            formworkUnitPrice = 400.0,
            rebarUnitPricePerKg = 25.0,
            wallUnitPricePerM2 = 500.0,
            plasterPaintUnitPricePerM2 = 200.0,
            screedUnitPricePerM3 = 2000.0
        )
        assertTrue(res.isValid)
        // Concrete with 10% waste = 11 m3 -> 33000; Formwork = 55 m2 -> 22000; Rebar = 1100 kg -> 27500
        // Net wall = 80 -> +10% = 88 -> 44000; Plaster+paint = 320 -> +10% = 352 -> 70400; Screed = 5 m3 -> +10% = 5.5 -> 11000
        // Rough = 82500, Finishing = 125400, Total = 207900 TL
        assertEquals(82500.0, res.results.first { it.key == "rough_cost" }.numericValue!!, 0.5)
        assertEquals(125400.0, res.results.first { it.key == "finish_cost" }.numericValue!!, 0.5)
        assertEquals(207900.0, res.results.first { it.key == "total_cost" }.numericValue!!, 0.5)

        // With ceramic/cladding: 50 m2 * 1.10 = 55 m2 @ 600 TL/m2 = +33,000 TL -> Total = 240,900 TL
        val withCeramic = CivilMaterialsQuantityCalculator.calculateProjectQuantityAndCost(
            concreteNetM3 = 10.0,
            formworkNetM2 = 50.0,
            rebarNetKg = 1000.0,
            wallGrossM2 = 100.0,
            openingsM2 = 20.0,
            plasterCoatsAreaM2 = 160.0,
            paintAreaM2 = 160.0,
            screedFloorAreaM2 = 100.0,
            screedThicknessCm = 5.0,
            wastePercent = 10.0,
            concreteUnitPrice = 3000.0,
            formworkUnitPrice = 400.0,
            rebarUnitPricePerKg = 25.0,
            wallUnitPricePerM2 = 500.0,
            plasterPaintUnitPricePerM2 = 200.0,
            screedUnitPricePerM3 = 2000.0,
            ceramicCladdingAreaM2 = 50.0,
            ceramicUnitPricePerM2 = 600.0
        )
        assertTrue(withCeramic.isValid)
        assertEquals(55.0, withCeramic.results.first { it.key == "ceramic_w" }.numericValue!!, 0.05)
        assertEquals(158400.0, withCeramic.results.first { it.key == "finish_cost" }.numericValue!!, 0.5)
        assertEquals(240900.0, withCeramic.results.first { it.key == "total_cost" }.numericValue!!, 0.5)

        // Negative ceramic area rejected
        val badCeramic = CivilMaterialsQuantityCalculator.calculateProjectQuantityAndCost(
            concreteNetM3 = 10.0,
            formworkNetM2 = 50.0,
            rebarNetKg = 1000.0,
            wallGrossM2 = 100.0,
            openingsM2 = 20.0,
            plasterCoatsAreaM2 = 160.0,
            paintAreaM2 = 160.0,
            screedFloorAreaM2 = 100.0,
            screedThicknessCm = 5.0,
            wastePercent = 10.0,
            concreteUnitPrice = 3000.0,
            formworkUnitPrice = 400.0,
            rebarUnitPricePerKg = 25.0,
            wallUnitPricePerM2 = 500.0,
            plasterPaintUnitPricePerM2 = 200.0,
            screedUnitPricePerM3 = 2000.0,
            ceramicCladdingAreaM2 = -10.0,
            ceramicUnitPricePerM2 = 600.0
        )
        assertFalse(badCeramic.isValid)
    }

    // =========================================================================
    // 6. Platform Registry, Standards, Units, Favorites & PDF Report
    // =========================================================================
    @Test
    fun platformRegistry_standardsAndUnitsAreWiredForCivil() {
        val activeCivil = PlatformModuleRegistry.activeModulesForDiscipline(EngineeringDiscipline.CIVIL_STRUCTURAL)
        assertEquals(5, activeCivil.size)
        val expectedKeys = setOf(
            "civil_beam_column_statics",
            "civil_concrete_rebar",
            "civil_steel_profile",
            "civil_foundation_soil",
            "civil_materials_quantity"
        )
        assertEquals(expectedKeys, activeCivil.map { it.moduleKey }.toSet())
        assertTrue(activeCivil.all { it.status == ModuleAvailabilityStatus.ACTIVE_READY })
        val freeKeys = FreeAccessRegistry.allModules.map { it.key }.toSet()
        assertTrue(expectedKeys.all { it in freeKeys })

        assertEquals(StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE, TechnicalStandardsRegistry.findById("TS_500")?.verificationStatus)
        val tbdy = TechnicalStandardsRegistry.findById("TBDY_2018")
        assertEquals(StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE, tbdy?.verificationStatus)
        assertTrue(tbdy!!.versionOrRevision.contains("18.03.2018"))
        assertEquals(StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE, TechnicalStandardsRegistry.findById("EN_1992")?.verificationStatus)
        assertEquals(StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE, TechnicalStandardsRegistry.findById("EN_1993")?.verificationStatus)
        assertEquals(StandardVerificationStatus.VERIFIED_STANDARD_REFERENCE, TechnicalStandardsRegistry.findById("EN_1997")?.verificationStatus)
        assertNotNull(TechnicalStandardsRegistry.findById("CIVIL_GEOTECH_DATA_GAP"))

        assertEquals("civil_steel_profile", FavoriteKeyBuilder.inferModuleKey("Çelik Konstrüksiyon – IPE 240", "İnşaat - Çelik Konstrüksiyon"))
        assertEquals("civil_foundation_soil", FavoriteKeyBuilder.inferModuleKey("Temel ve Zemin Hesaplamaları", "İnşaat - Temel ve Zemin"))
        val kpaConv = EngineeringUnitSystem.convert(1.0, "kN/m²", "kPa") as com.example.domain.platform.EngineeringUnitSystem.ConversionResult.Success
        assertEquals(1.0, kpaConv.value, 1e-6)
        val mm4Conv = EngineeringUnitSystem.convert(1.0, "cm⁴", "mm⁴") as com.example.domain.platform.EngineeringUnitSystem.ConversionResult.Success
        assertEquals(10_000.0, mm4Conv.value, 1e-6)

        val report = CivilStaticsCalculator.calculateBeamAndStrength(
            supportType = CivilBeamSupportType.SIMPLY_SUPPORTED,
            loadType = CivilLoadType.UNIFORM_UDL,
            spanMeters = 5.0,
            udlKnPerM = 15.0,
            pointLoadKn = 0.0,
            pointLoadDistanceMeters = 0.0,
            axialForceKn = 0.0,
            sectionShape = CivilSectionShape.RECTANGULAR,
            dim1Mm = 250.0,
            dim2Mm = 500.0
        ).toUnifiedReport()
        assertEquals("Statik ve Mukavemet Hesaplamaları", report.title)
        assertTrue(report.standardReferences.any { it.id == "TS_EN_1991" })
    }

    // =========================================================================
    // 7. Compose UI Integration (Phone & Tablet + All 5 P7 Tabs & New Features)
    // =========================================================================
    @Test
    fun civilHub_rendersAndOpensStaticsModuleOnPhone() {
        val opened = mutableListOf<String>()
        composeRule.setContent {
            val d = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(d.density, 1.0f),
                LocalFavoriteRepository provides favoriteRepo
            ) {
                KaplanMekanikTheme {
                    Box(modifier = Modifier.size(width = 412.dp, height = 915.dp)) {
                        ProvideKaplanLayoutInfo {
                            DisciplineHubScreen(
                                discipline = EngineeringDiscipline.CIVIL_STRUCTURAL,
                                onNavigateBack = {},
                                onOpenRoute = { opened.add(it) }
                            )
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("platform_active_module_civil_beam_column_statics").assertIsDisplayed().performClick()
        assertEquals(listOf("civil_beam_column_statics"), opened)
    }

    @Test
    fun civilTools_all5TabsRenderAndOperateOnTablet() {
        // Render CivilToolScreen on tablet width 840dp and cycle through all 5 tabs + new sub-modes
        composeRule.setContent {
            val d = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(d.density, 1.0f),
                LocalFavoriteRepository provides favoriteRepo
            ) {
                KaplanMekanikTheme {
                    Box(modifier = Modifier.size(width = 840.dp, height = 1000.dp)) {
                        ProvideKaplanLayoutInfo {
                            CivilToolScreen(
                                initialToolKey = "civil_beam_column_statics",
                                repository = calcRepo,
                                noteRepository = noteRepo,
                                onNavigateBack = {}
                            )
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("civil_sfd_bmd_diagram_card").assertIsDisplayed()

        // Concrete tab + REBAR_METRAJ distribution width
        composeRule.onNodeWithTag("civil_tab_civil_concrete_rebar").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("input_rc_beam_span").assertIsDisplayed()
        composeRule.onNodeWithTag("civil_rc_mode_REBAR_METRAJ").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("input_rc_metraj_dist_width").performScrollTo().assertIsDisplayed()

        // Steel tab + Profile Comparison mode
        composeRule.onNodeWithTag("civil_tab_civil_steel_profile").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("civil_steel_catalog_table").assertIsDisplayed()
        composeRule.onNodeWithTag("civil_steel_mode_COMPARISON").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dropdown_civil_steel_profile_b").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("btn_civil_calculate").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("civil_steel_comparison_table").performScrollTo().assertIsDisplayed()

        // Foundation tab + Geotech inputs & Honesty guard
        composeRule.onNodeWithTag("civil_tab_civil_foundation_soil").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("civil_foundation_honesty_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("civil_validation_error_card").assertIsDisplayed()
        composeRule.onNodeWithTag("input_found_phi").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("input_found_yas").performScrollTo().assertIsDisplayed()

        // Enter q_em without verifying soil report -> calculates preliminary estimate WITH honesty banner
        composeRule.onNodeWithTag("input_found_qem").performScrollTo().performTextReplacement("220")
        composeRule.onNodeWithTag("btn_civil_calculate").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("civil_result_honesty_banner").performScrollTo().assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("ÖN TAHMİN", substring = true).fetchSemanticsNodes().isNotEmpty())

        // Materials & Cost tab + Ceramic/Cladding inputs
        composeRule.onNodeWithTag("civil_tab_civil_materials_quantity").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("input_metraj_conc").assertIsDisplayed()
        composeRule.onNodeWithTag("input_metraj_ceramic_area").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("input_metraj_p_ceramic").performScrollTo().assertIsDisplayed()
    }
}
