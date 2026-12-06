package com.example

import com.example.data.repository.MaterialRepository
import com.example.domain.calculations.GearCalculator
import com.example.domain.calculations.KeywayCalculator
import com.example.domain.calculations.MechanicsCalculator
import com.example.data.model.MaterialP8Group
import org.junit.Assert.*
import org.junit.Test

class MaterialLibraryP014Test {

    @Test
    fun test1_materialSearchByName() {
        val results = MaterialRepository.searchByGroup("C45")
        assertTrue("C45 search must return matching materials", results.isNotEmpty())
        assertTrue(results.any { it.id == "c45" })
    }

    @Test
    fun test2_standardCodeSearch() {
        val resultsDIN = MaterialRepository.searchByGroup("1.1191")
        assertTrue("DIN norm code search must return C45 (1.1191)", resultsDIN.any { it.id == "c45" })

        val resultsAISI = MaterialRepository.searchByGroup("AISI 304")
        assertTrue("AISI code search must return stainless steel 304", resultsAISI.any { it.id == "aisi304" })
    }

    @Test
    fun test3_categoryFiltering() {
        val structural = MaterialRepository.searchByGroup("", group = MaterialP8Group.STRUCTURAL_STEELS)
        assertTrue("Structural steels group must not be empty", structural.isNotEmpty())
        assertTrue(structural.all { MaterialRepository.groupOf(it) == MaterialP8Group.STRUCTURAL_STEELS })

        val aluminum = MaterialRepository.searchByGroup("", group = MaterialP8Group.ALUMINUM_ALLOYS)
        assertTrue("Aluminum alloys group must not be empty", aluminum.isNotEmpty())
    }

    @Test
    fun test4_technicalPropertiesWithUnits() {
        val mat = MaterialRepository.getById("c45")
        assertNotNull(mat)
        if (mat != null) {
            assertTrue("Density must be positive (kg/m³)", mat.density > 0.0)
            assertTrue("Elastic modulus must be positive (GPa)", mat.elasticModulus > 0.0)
            assertTrue("Yield strength must be positive (MPa)", mat.yieldStrength > 0.0)
            assertTrue("Tensile strength must be positive (MPa)", mat.tensileStrength > 0.0)
            assertFalse("Operating temperature range must be specified", mat.operatingTempRangeC.isBlank())
        }
    }

    @Test
    fun test5_missingTechnicalDataCheck() {
        val mat = MaterialRepository.getById("gg20")
        if (mat != null) {
            val verifiedRe = mat.verifiedYieldStrengthOrNull()
            if (mat.yieldStrength <= 0.0 || "yieldStrength" in mat.unverifiedPropertyKeys) {
                assertNull(verifiedRe)
            }
        }
    }

    @Test
    fun test6_materialSelectionTransferToCalculation() {
        val matC45 = MaterialRepository.getById("c45")
        assertNotNull(matC45)
        val shaftRes = MechanicsCalculator.calculateShaftDesign(
            powerKw = 15.0,
            rpm = 1450.0,
            torqueNm = 98.0,
            bendingMomentNm = 300.0,
            axialForceN = 0.0,
            targetSafetyFactor = 2.0,
            yieldStrengthMpa = matC45!!.yieldStrength,
            elasticModulusGpa = matC45.elasticModulus,
            shearModulusGpa = matC45.shearModulus,
            densityKgM3 = matC45.density,
            materialName = matC45.name,
            materialNorm = matC45.standardNorm
        )
        assertEquals("C45 İmalat & Islah Çeliği", shaftRes.materialName)
        assertTrue(shaftRes.allowableNormalStressMpa > 0.0)
    }

    @Test
    fun test7_updatingCalculationOutputOnMaterialChange() {
        val matS235 = MaterialRepository.getById("s235jr")
        val mat4140 = MaterialRepository.getById("4140")
        assertNotNull(matS235)
        assertNotNull(mat4140)

        val resS235 = MechanicsCalculator.calculateShaftDesign(
            powerKw = 15.0, rpm = 1450.0, torqueNm = 98.0, bendingMomentNm = 300.0, axialForceN = 0.0,
            targetSafetyFactor = 2.0, yieldStrengthMpa = matS235!!.yieldStrength,
            elasticModulusGpa = matS235.elasticModulus, shearModulusGpa = matS235.shearModulus,
            densityKgM3 = matS235.density, materialName = matS235.name, materialNorm = matS235.standardNorm
        )

        val res4140 = MechanicsCalculator.calculateShaftDesign(
            powerKw = 15.0, rpm = 1450.0, torqueNm = 98.0, bendingMomentNm = 300.0, axialForceN = 0.0,
            targetSafetyFactor = 2.0, yieldStrengthMpa = mat4140!!.yieldStrength,
            elasticModulusGpa = mat4140.elasticModulus, shearModulusGpa = mat4140.shearModulus,
            densityKgM3 = mat4140.density, materialName = mat4140.name, materialNorm = mat4140.standardNorm
        )

        assertTrue("4140 allowable stress must exceed S235JR due to higher yield strength", res4140.allowableNormalStressMpa > resS235.allowableNormalStressMpa)
    }

    @Test
    fun test8_unknownMaterialCodeHandling() {
        val unknownStress = KeywayCalculator.resolveAllowableStresses("non_existent_material_id")
        assertNull(unknownStress)

        val unknownMat = MaterialRepository.getById("non_existent_material_id")
        assertNull(unknownMat)
    }

    @Test
    fun test9_duplicateMaterialRecordDetection() {
        val allIds = MaterialRepository.materials.map { it.id }
        val uniqueIds = allIds.toSet()
        assertEquals("Material IDs must be completely unique with zero duplicates", allIds.size, uniqueIds.size)
        assertTrue("Material library must contain at least 70 records", MaterialRepository.materials.size >= 70)
    }

    @Test
    fun test10_gearCalculationIntegration() {
        val spur = GearCalculator.calculateSpurGear(
            module = 2.5,
            z1 = 20,
            z2 = 60,
            inputRpm = 1450.0,
            inputPowerKw = 7.5,
            materialName = "42CrMo4"
        )
        assertNotNull(spur)
        assertEquals("42CrMo4", spur.materialName)
        assertTrue(spur.allowableBendingStressMpa > 0.0)
        assertTrue(spur.bendingSafetyFactorNf > 0.0)
    }
}
