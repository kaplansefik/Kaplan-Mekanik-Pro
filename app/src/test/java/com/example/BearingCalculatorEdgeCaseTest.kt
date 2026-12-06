package com.example

import com.example.domain.calculations.BearingCalculator
import com.example.domain.calculations.BearingCategory
import org.junit.Assert.assertEquals
import org.junit.Test

class BearingCalculatorEdgeCaseTest {

    @Test
    fun pureAxialLoadMustNotBeIgnoredForRadialBearingTypes() {
        val cases = listOf(
            Triple(BearingCategory.DEEP_GROOVE_BALL, 0.56, 1.40),
            Triple(BearingCategory.ANGULAR_CONTACT_BALL, 0.41, 0.87),
            Triple(BearingCategory.TAPERED_ROLLER, 0.40, 1.50)
        )
        cases.forEach { (category, expectedX, expectedY) ->
            val result = BearingCalculator.calculateBearingLife(
                radialLoadFr_kN = 0.0,
                axialLoadFa_kN = 5.0,
                dynamicRatingC_kN = 30.0,
                staticRatingC0_kN = 20.0,
                operatingRpm = 1000.0,
                category = category
            )
            assertEquals("$category axial X factor", expectedX, result.xFactor, 1e-9)
            assertEquals("$category axial Y factor", expectedY, result.yFactor, 1e-9)
            assertEquals("$category equivalent dynamic load", expectedY * 5.0, result.equivalentDynamicLoadP_kN, 1e-9)
        }
    }

    @Test
    fun zeroLoadRemainsNumericallyGuarded() {
        val result = BearingCalculator.calculateBearingLife(
            radialLoadFr_kN = 0.0,
            axialLoadFa_kN = 0.0,
            dynamicRatingC_kN = 30.0,
            staticRatingC0_kN = 20.0,
            operatingRpm = 1000.0,
            category = BearingCategory.DEEP_GROOVE_BALL
        )
        assertEquals(0.001, result.equivalentDynamicLoadP_kN, 1e-9)
    }
}
