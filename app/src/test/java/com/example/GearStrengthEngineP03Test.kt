package com.example

import com.example.domain.calculations.GearCalculator
import com.example.domain.calculations.HelicalGearResult
import com.example.domain.calculations.SpurGearResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sqrt

class GearStrengthEngineP03Test {

    @Test
    fun testP03_SpurGear_AnalyticalFormulasAndNumericalProof() {
        // Girdiler: m = 2.5 mm, Z1 = 24, Z2 = 72, n1 = 1450 d/dk, P = 7.5 kW, b = 30 mm, α = 20°
        val m = 2.5
        val z1 = 24
        val z2 = 72
        val n1 = 1450.0
        val power = 7.5
        val b = 30.0
        val alphaDeg = 20.0
        val alphaRad = Math.toRadians(alphaDeg)

        val res = GearCalculator.calculateSpurGear(
            module = m,
            z1 = z1,
            z2 = z2,
            inputRpm = n1,
            inputPowerKw = power,
            pressureAngleDeg = alphaDeg,
            faceWidthMm = b,
            materialName = "C45 (1.0503)"
        )

        // 1. Bölüm dairesi çapları: d = m · Z
        val expectedD1 = m * z1 // 60.0 mm
        val expectedD2 = m * z2 // 180.0 mm
        assertEquals(expectedD1, res.pitchDiameter1Mm, 0.001)
        assertEquals(expectedD2, res.pitchDiameter2Mm, 0.001)

        // 2. Diş üstü ve taban çapları: da = m · (Z + 2), db = d · cos(α)
        val expectedDa1 = m * (z1 + 2) // 65.0 mm
        val expectedDb1 = expectedD1 * cos(alphaRad) // 56.38155 mm
        assertEquals(expectedDa1, res.tipDiameter1Mm, 0.001)
        assertEquals(expectedDb1, res.baseDiameter1Mm, 0.001)

        // 3. Eksen mesafesi ve dişli oranı: a = (d1 + d2) / 2, i = Z2 / Z1
        val expectedA = (expectedD1 + expectedD2) / 2.0 // 120.0 mm
        val expectedI = z2.toDouble() / z1.toDouble() // 3.0
        assertEquals(expectedA, res.centerDistanceMm, 0.001)
        assertEquals(expectedI, res.gearRatio, 0.001)

        // 4. Kinematik ve Tork: T1 = (9550 · P) / n1
        val expectedT1 = (9550.0 * power) / n1 // 49.39655 N·m
        assertEquals(expectedT1, res.inputTorqueNm, 0.01)

        // 5. Çevresel kuvvet: Ft = (2000 · T1) / d1
        val expectedFt = (2000.0 * expectedT1) / expectedD1 // 1646.55 N
        assertEquals(expectedFt, res.tangentialForceN, 0.05)

        // 6. Lewis Diş Dibi Eğilme Gerilmesi: σF = Ft / (b · m · YF)
        val yF = 0.154 - 0.912 / z1.toDouble() // 0.116
        val expectedSigmaF = expectedFt / (b * m * yF) // ~189.26 MPa
        assertEquals(expectedSigmaF, res.estimatedBendingStressMpa, 0.2)

        // 7. Malzeme Dayanımı ve Emniyet Faktörleri (C45: σFP = 220 MPa, σHP = 550 MPa)
        assertEquals("C45 (1.0503)", res.materialName)
        assertEquals(220.0, res.allowableBendingStressMpa, 0.001)
        assertEquals(550.0, res.allowableContactStressMpa, 0.001)
        assertNull(res.materialWarning)

        val expectedNf = 220.0 / res.estimatedBendingStressMpa
        val expectedNh = 550.0 / res.estimatedContactStressMpa
        assertEquals(expectedNf, res.bendingSafetyFactorNf, 0.01)
        assertEquals(expectedNh, res.contactSafetyFactorNh, 0.01)

        // 8. Yöntem Etiketi: Ön Değerlendirme
        assertTrue(res.evaluationMethod.contains("Ön Değerlendirme", ignoreCase = true))
    }

    @Test
    fun testP03_HelicalGear_NormalTransverseGeometryAndForces() {
        val mn = 2.5
        val z1 = 24
        val z2 = 72
        val betaDeg = 15.0
        val alphaNDeg = 20.0
        val b = 40.0
        val rpm = 1450.0
        val power = 7.5

        val res = GearCalculator.calculateHelicalGear(
            normalModule = mn,
            z1 = z1,
            z2 = z2,
            helixAngleDeg = betaDeg,
            normalPressureAngleDeg = alphaNDeg,
            faceWidthMm = b,
            inputRpm = rpm,
            inputPowerKw = power,
            materialName = "16MnCr5 (1.7131)"
        )

        val betaRad = Math.toRadians(betaDeg)
        val cosBeta = cos(betaRad)
        val expectedMt = mn / cosBeta
        assertEquals(expectedMt, res.transverseModuleMm, 0.001)

        val expectedD1 = expectedMt * z1
        assertEquals(expectedD1, res.pitchDiameter1Mm, 0.01)

        // Eksenel kuvvet kontrolü: Fa = Ft · tan(β)
        val expectedFa = res.tangentialForceFtN * Math.tan(betaRad)
        assertEquals(expectedFa, res.axialForceFaN, 0.05)

        // 16MnCr5 Malzeme kontrolü
        assertEquals(350.0, res.allowableBendingStressMpa, 0.001)
        assertEquals(1100.0, res.allowableContactStressMpa, 0.001)
        assertNull(res.materialWarning)

        val expectedNf = 350.0 / res.estimatedBendingStressMpa
        val expectedNh = 1100.0 / res.estimatedContactStressMpa
        assertEquals(expectedNf, res.bendingSafetyFactorNf, 0.01)
        assertEquals(expectedNh, res.contactSafetyFactorNh, 0.01)

        assertTrue(res.evaluationMethod.contains("Ön Değerlendirme", ignoreCase = true))
    }

    @Test
    fun testP03_MaterialResolution_AllSupportedMaterialsAndFallbacks() {
        // C45
        val c45Res = GearCalculator.calculateSpurGear(2.0, 20, 40, 1000.0, 5.0, materialName = "C45 (1.0503)")
        assertEquals(220.0, c45Res.allowableBendingStressMpa, 0.001)
        assertEquals(550.0, c45Res.allowableContactStressMpa, 0.001)
        assertNull(c45Res.materialWarning)

        // 16MnCr5
        val mnCrRes = GearCalculator.calculateSpurGear(2.0, 20, 40, 1000.0, 5.0, materialName = "16MnCr5 (1.7131)")
        assertEquals(350.0, mnCrRes.allowableBendingStressMpa, 0.001)
        assertEquals(1100.0, mnCrRes.allowableContactStressMpa, 0.001)
        assertNull(mnCrRes.materialWarning)

        // 42CrMo4
        val crMoRes = GearCalculator.calculateSpurGear(2.0, 20, 40, 1000.0, 5.0, materialName = "42CrMo4 (1.7225)")
        assertEquals(380.0, crMoRes.allowableBendingStressMpa, 0.001)
        assertEquals(950.0, crMoRes.allowableContactStressMpa, 0.001)
        assertNull(crMoRes.materialWarning)

        // 8620
        val res8620 = GearCalculator.calculateSpurGear(2.0, 20, 40, 1000.0, 5.0, materialName = "8620 (1.6523)")
        assertEquals(320.0, res8620.allowableBendingStressMpa, 0.001)
        assertEquals(1050.0, res8620.allowableContactStressMpa, 0.001)
        assertNull(res8620.materialWarning)

        // Poliamid (PA66) - Plastik malzeme uyarısı olmalı
        val pa66Res = GearCalculator.calculateSpurGear(2.0, 20, 40, 1000.0, 5.0, materialName = "Poliamid (PA66)")
        assertEquals(45.0, pa66Res.allowableBendingStressMpa, 0.001)
        assertEquals(90.0, pa66Res.allowableContactStressMpa, 0.001)
        assertNotNull(pa66Res.materialWarning)
        assertTrue(pa66Res.materialWarning!!.contains("Poliamid"))

        // Bilinmeyen / Doğrulanmamış Özel Malzeme - Uyarı üretmeli
        val unknownRes = GearCalculator.calculateSpurGear(2.0, 20, 40, 1000.0, 5.0, materialName = "CustomTitaniumTi6Al4V")
        assertEquals(200.0, unknownRes.allowableBendingStressMpa, 0.001)
        assertEquals(500.0, unknownRes.allowableContactStressMpa, 0.001)
        assertNotNull(unknownRes.materialWarning)
        assertTrue(unknownRes.materialWarning!!.contains("KRİTİK TASARIM UYARISI"))
        assertTrue(unknownRes.materialWarning!!.contains("tasarım/onay amacıyla KULLANILMAMALIDIR"))
    }
}
