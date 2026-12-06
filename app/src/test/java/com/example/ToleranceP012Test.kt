package com.example

import com.example.data.model.FitType
import com.example.domain.calculations.ToleranceCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ToleranceP012Test {

    @Test
    fun `iso 286-1 table 1 IT01 IT0 and all IT1 to IT18 grades at D50 and across nominal ranges`() {
        // Exact ISO 286-1:2010 Table 1 row for (30, 50] at D = 50 mm across all 20 grades
        val expectedD50 = listOf(
            "01" to 0.6, "0" to 1.0,
            "1" to 1.5, "2" to 2.5, "3" to 4.0, "4" to 7.0, "5" to 11.0, "6" to 16.0,
            "7" to 25.0, "8" to 39.0, "9" to 62.0, "10" to 100.0, "11" to 160.0, "12" to 250.0,
            "13" to 390.0, "14" to 620.0, "15" to 1000.0, "16" to 1600.0, "17" to 2500.0, "18" to 3900.0
        )
        expectedD50.forEach { (grade, expectedUm) ->
            assertEquals("IT$grade at D=50", expectedUm, ToleranceCalculator.getITGradeMicrons(grade, 50.0)!!, 1e-6)
        }

        // Exact (0, 3] boundary checks
        assertEquals(0.3, ToleranceCalculator.getITGradeMicrons("01", 2.0)!!, 1e-6)
        assertEquals(0.5, ToleranceCalculator.getITGradeMicrons("0", 3.0)!!, 1e-6)
        assertEquals(0.8, ToleranceCalculator.getITGradeMicrons("1", 1.5)!!, 1e-6)
        assertEquals(6.0, ToleranceCalculator.getITGradeMicrons("6", 3.0)!!, 1e-6)
        assertEquals(1400.0, ToleranceCalculator.getITGradeMicrons("18", 2.5)!!, 1e-6)

        // Step transitions: (0,3] -> (3,6], (30,50] -> (50,80], (315,400] -> (400,500]
        assertEquals(10.0, ToleranceCalculator.getITGradeMicrons("7", 3.0)!!, 1e-6)
        assertEquals(12.0, ToleranceCalculator.getITGradeMicrons("7", 3.01)!!, 1e-6)
        assertEquals(25.0, ToleranceCalculator.getITGradeMicrons("7", 50.0)!!, 1e-6)
        assertEquals(30.0, ToleranceCalculator.getITGradeMicrons("7", 50.01)!!, 1e-6)
        assertEquals(57.0, ToleranceCalculator.getITGradeMicrons("7", 400.0)!!, 1e-6)
        assertEquals(63.0, ToleranceCalculator.getITGradeMicrons("7", 400.01)!!, 1e-6)

        // All major nominal ranges across (6,10].. (400,500]
        assertEquals(15.0, ToleranceCalculator.getITGradeMicrons("7", 10.0)!!, 1e-6)
        assertEquals(18.0, ToleranceCalculator.getITGradeMicrons("7", 18.0)!!, 1e-6)
        assertEquals(21.0, ToleranceCalculator.getITGradeMicrons("7", 25.0)!!, 1e-6)
        assertEquals(19.0, ToleranceCalculator.getITGradeMicrons("6", 80.0)!!, 1e-6)
        assertEquals(35.0, ToleranceCalculator.getITGradeMicrons("7", 100.0)!!, 1e-6)
        assertEquals(40.0, ToleranceCalculator.getITGradeMicrons("7", 150.0)!!, 1e-6)
        assertEquals(46.0, ToleranceCalculator.getITGradeMicrons("7", 220.0)!!, 1e-6)
        assertEquals(32.0, ToleranceCalculator.getITGradeMicrons("6", 300.0)!!, 1e-6)
        assertEquals(40.0, ToleranceCalculator.getITGradeMicrons("6", 500.0)!!, 1e-6)
        assertEquals(9700.0, ToleranceCalculator.getITGradeMicrons("18", 500.0)!!, 1e-6)

        // Out of range or unsupported IT grade returns null without fallback
        assertNull(ToleranceCalculator.getITGradeMicrons("7", 0.0))
        assertNull(ToleranceCalculator.getITGradeMicrons("7", 500.01))
        assertNull(ToleranceCalculator.getITGradeMicrons("19", 50.0))
        assertNull(ToleranceCalculator.getITGradeMicrons("02", 50.0))
    }

    @Test
    fun `verified ISO 286 fits H7_h6 H7_g6 H7_p6 and H7_js6 across diameter steps`() {
        // H7/h6 at D=50: H7 (+25 / 0), h6 (0 / -16) -> Clearance 0..41 um
        val h7h6 = ToleranceCalculator.calculateFit(50.0, "H7", "h6")
        assertTrue(h7h6.isValid)
        assertEquals(FitType.CLEARANCE, h7h6.fitType)
        assertEquals(25.0, h7h6.holeEsMicrons, 1e-6)
        assertEquals(0.0, h7h6.holeEiMicrons, 1e-6)
        assertEquals(0.0, h7h6.shaftEsMicrons, 1e-6)
        assertEquals(-16.0, h7h6.shaftEiMicrons, 1e-6)
        assertEquals(25.0, h7h6.holeToleranceMicrons, 1e-6)
        assertEquals(16.0, h7h6.shaftToleranceMicrons, 1e-6)
        assertEquals(50.025, h7h6.holeMaxMm, 1e-6)
        assertEquals(50.000, h7h6.holeMinMm, 1e-6)
        assertEquals(50.000, h7h6.shaftMaxMm, 1e-6)
        assertEquals(49.984, h7h6.shaftMinMm, 1e-6)
        assertEquals(0.0, h7h6.minClearanceMicrons!!, 1e-6)
        assertEquals(41.0, h7h6.maxClearanceMicrons!!, 1e-6)
        assertNull(h7h6.minInterferenceMicrons)
        assertNull(h7h6.maxInterferenceMicrons)

        // H7/g6 at D=50: H7 (+25 / 0), g6 (-9 / -25) -> Clearance 9..50 um
        val h7g6 = ToleranceCalculator.calculateFit(50.0, "H7", "g6")
        assertTrue(h7g6.isValid)
        assertEquals(FitType.CLEARANCE, h7g6.fitType)
        assertEquals(-9.0, h7g6.shaftEsMicrons, 1e-6)
        assertEquals(-25.0, h7g6.shaftEiMicrons, 1e-6)
        assertEquals(9.0, h7g6.minClearanceMicrons!!, 1e-6)
        assertEquals(50.0, h7g6.maxClearanceMicrons!!, 1e-6)

        // H7/g6 at D=250 in (180, 250]: H7 (+46 / 0), g6 (-15 / -44) -> Clearance 15..75 um
        val h7g6D250 = ToleranceCalculator.calculateFit(250.0, "H7", "g6")
        assertTrue(h7g6D250.isValid)
        assertEquals(FitType.CLEARANCE, h7g6D250.fitType)
        assertEquals(46.0, h7g6D250.holeEsMicrons, 1e-6)
        assertEquals(-15.0, h7g6D250.shaftEsMicrons, 1e-6)
        assertEquals(-44.0, h7g6D250.shaftEiMicrons, 1e-6)
        assertEquals(15.0, h7g6D250.minClearanceMicrons!!, 1e-6)
        assertEquals(90.0, h7g6D250.maxClearanceMicrons!!, 1e-6)

        // H7/p6 at D=50: H7 (+25 / 0), p6 (+42 / +26) -> Interference 1..42 um
        val h7p6 = ToleranceCalculator.calculateFit(50.0, "H7", "p6")
        assertTrue(h7p6.isValid)
        assertEquals(FitType.INTERFERENCE, h7p6.fitType)
        assertEquals(42.0, h7p6.shaftEsMicrons, 1e-6)
        assertEquals(26.0, h7p6.shaftEiMicrons, 1e-6)
        assertEquals(50.042, h7p6.shaftMaxMm, 1e-6)
        assertEquals(50.026, h7p6.shaftMinMm, 1e-6)
        assertEquals(1.0, h7p6.minInterferenceMicrons!!, 1e-6)
        assertEquals(42.0, h7p6.maxInterferenceMicrons!!, 1e-6)
        assertNull(h7p6.minClearanceMicrons)
        assertNull(h7p6.maxClearanceMicrons)

        // H7/js6 at D=50: H7 (+25 / 0), js6 (+8 / -8) -> Transition: maxClr=33, maxInt=8
        val h7js6 = ToleranceCalculator.calculateFit(50.0, "H7", "js6")
        assertTrue(h7js6.isValid)
        assertEquals(FitType.TRANSITION, h7js6.fitType)
        assertEquals(8.0, h7js6.shaftEsMicrons, 1e-6)
        assertEquals(-8.0, h7js6.shaftEiMicrons, 1e-6)
        assertEquals(33.0, h7js6.maxClearanceMicrons!!, 1e-6)
        assertEquals(8.0, h7js6.maxInterferenceMicrons!!, 1e-6)
        assertNull(h7js6.minClearanceMicrons)
        assertNull(h7js6.minInterferenceMicrons)
    }

    @Test
    fun `verified ISO 286 fundamental deviations for all supported hole A-U and shaft a-u classes`() {
        val d = 50.0 // (30, 50], sub-step (40, 50] for d=50

        // Verify all 16 hole positions at D=50 produce valid ISO 286-1/2 ES/EI with ES - EI == IT
        val holeExpectationsD50 = mapOf(
            "A11" to (480.0 to 320.0), // -es_a(40..50)=+320, IT11=160
            "B11" to (340.0 to 180.0), // -es_b(40..50)=+180, IT11=160
            "C11" to (290.0 to 130.0), // -es_c(40..50)=+130, IT11=160
            "D9" to (142.0 to 80.0),   // -es_d(30..50)=+80, IT9=62
            "E8" to (89.0 to 50.0),    // -es_e(30..50)=+50, IT8=39
            "F7" to (50.0 to 25.0),    // -es_f(30..50)=+25, IT7=25
            "G7" to (34.0 to 9.0),     // -es_g(30..50)=+9, IT7=25
            "H7" to (25.0 to 0.0),     // EI=0, IT7=25
            "JS7" to (12.5 to -12.5),  // +/- IT7/2
            "K7" to (7.0 to -18.0),    // -2 + (25-16) = +7
            "M7" to (0.0 to -25.0),    // -9 + (25-16) = 0
            "N7" to (-8.0 to -33.0),   // -17 + (25-16) = -8
            "P7" to (-17.0 to -42.0),  // -26 + (25-16) = -17
            "R7" to (-25.0 to -50.0),  // -34 + (25-16) = -25
            "S7" to (-34.0 to -59.0),  // -43 + (25-16) = -34
            "U7" to (-61.0 to -86.0)   // -70 + (25-16) = -61
        )
        holeExpectationsD50.forEach { (holeClass, expected) ->
            val actual = ToleranceCalculator.getHoleDeviations(holeClass, d)
            assertEquals("Hole $holeClass ES at D=50", expected.first, actual.first, 1e-6)
            assertEquals("Hole $holeClass EI at D=50", expected.second, actual.second, 1e-6)
        }

        // Verify all 16 shaft positions at D=50
        val shaftExpectationsD50 = mapOf(
            "a11" to (-320.0 to -480.0),
            "b11" to (-180.0 to -340.0),
            "c11" to (-130.0 to -290.0),
            "d9" to (-80.0 to -142.0),
            "e8" to (-50.0 to -89.0),
            "f7" to (-25.0 to -50.0),
            "g6" to (-9.0 to -25.0),
            "h6" to (0.0 to -16.0),
            "js6" to (8.0 to -8.0),
            "k6" to (18.0 to 2.0),
            "m6" to (25.0 to 9.0),
            "n6" to (33.0 to 17.0),
            "p6" to (42.0 to 26.0),
            "r6" to (50.0 to 34.0),
            "s6" to (59.0 to 43.0),
            "u7" to (95.0 to 70.0)
        )
        shaftExpectationsD50.forEach { (shaftClass, expected) ->
            val actual = ToleranceCalculator.getShaftDeviations(shaftClass, d)
            assertEquals("Shaft $shaftClass es at D=50", expected.first, actual.first, 1e-6)
            assertEquals("Shaft $shaftClass ei at D=50", expected.second, actual.second, 1e-6)
        }

        // Sub-steps inside (50, 80]: 55 mm in (50,65] (ei=+53), 70 mm in (65,80] (ei=+59)
        assertEquals(72.0 to 53.0, ToleranceCalculator.getShaftDeviations("s6", 55.0))
        assertEquals(78.0 to 59.0, ToleranceCalculator.getShaftDeviations("s6", 70.0))
        // Sub-steps inside (18, 30] for u7: 20 mm in (18,24] (ei=+41), 28 mm in (24,30] (ei=+48)
        assertEquals(62.0 to 41.0, ToleranceCalculator.getShaftDeviations("u7", 20.0))
        assertEquals(69.0 to 48.0, ToleranceCalculator.getShaftDeviations("u7", 28.0))

        // Shaft-based clearance fit G7/h6 at D=100 in (80, 120]
        val g7h6 = ToleranceCalculator.calculateFit(100.0, "G7", "h6")
        assertTrue(g7h6.isValid)
        assertEquals(FitType.CLEARANCE, g7h6.fitType)
        assertEquals(47.0, g7h6.holeEsMicrons, 1e-6)
        assertEquals(12.0, g7h6.holeEiMicrons, 1e-6)
        assertEquals(12.0, g7h6.minClearanceMicrons!!, 1e-6)
        assertEquals(69.0, g7h6.maxClearanceMicrons!!, 1e-6)
        assertEquals("(80 – 120 mm]", g7h6.diameterRangeLabel)
    }

    @Test
    fun `invalid diameters and unsupported or mismatched tolerance classes are strictly rejected`() {
        val zero = ToleranceCalculator.calculateFit(0.0, "H7", "g6")
        assertFalse(zero.isValid)
        assertTrue(zero.validationErrors.isNotEmpty())

        val neg = ToleranceCalculator.calculateFit(-25.0, "H7", "g6")
        assertFalse(neg.isValid)

        val nan = ToleranceCalculator.calculateFit(Double.NaN, "H7", "g6")
        assertFalse(nan.isValid)

        val inf = ToleranceCalculator.calculateFit(Double.POSITIVE_INFINITY, "H7", "g6")
        assertFalse(inf.isValid)

        val negInf = ToleranceCalculator.calculateFit(Double.NEGATIVE_INFINITY, "H7", "g6")
        assertFalse(negInf.isValid)

        val over500 = ToleranceCalculator.calculateFit(500.1, "H7", "g6")
        assertFalse(over500.isValid)
        assertTrue(over500.validationErrors.any { it.contains("500") })

        // A and B / a and b undefined for d <= 1 mm
        assertFalse(ToleranceCalculator.calculateFit(0.8, "A11", "h11").isValid)
        assertFalse(ToleranceCalculator.calculateFit(1.0, "H11", "b11").isValid)

        // Unsupported letter, missing digits, out-of-range IT grade, or wrong case
        assertFalse(ToleranceCalculator.calculateFit(50.0, "Q7", "g6").isValid)
        assertFalse(ToleranceCalculator.calculateFit(50.0, "CD7", "g6").isValid)
        assertFalse(ToleranceCalculator.calculateFit(50.0, "h7", "g6").isValid)
        assertFalse(ToleranceCalculator.calculateFit(50.0, "H7", "G6").isValid)
        assertFalse(ToleranceCalculator.calculateFit(50.0, "H19", "g6").isValid)
        assertFalse(ToleranceCalculator.calculateFit(50.0, "H", "g6").isValid)
        assertFalse(ToleranceCalculator.calculateFit(50.0, "H7", "7g").isValid)
        assertFalse(ToleranceCalculator.calculateFit(50.0, "", "g6").isValid)

        // IT01..IT2 undefined for K..U holes in ISO 286-2
        assertFalse(ToleranceCalculator.calculateFit(50.0, "P2", "h6").isValid)
        assertFalse(ToleranceCalculator.calculateFit(50.0, "K0", "h6").isValid)
    }
}
