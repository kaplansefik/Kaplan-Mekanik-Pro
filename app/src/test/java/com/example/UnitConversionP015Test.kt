package com.example

import com.example.domain.calculations.UnitConverterEngine
import com.example.domain.calculations.UnitDefinition
import org.junit.Assert.*
import org.junit.Test

class UnitConversionP015Test {

    private fun findUnit(categoryId: String, symbol: String): UnitDefinition {
        val cat = UnitConverterEngine.categories.first { it.id == categoryId }
        return cat.units.first { it.symbol.equals(symbol, ignoreCase = true) }
    }

    @Test
    fun test1_mmToInchConversion() {
        val mm = findUnit("length", "mm")
        val inch = findUnit("length", "in")
        val converted = UnitConverterEngine.convert(25.4, mm, inch)
        assertEquals(1.0, converted, 1e-5)
    }

    @Test
    fun test2_nToKnConversion() {
        val n = findUnit("force", "N")
        val kn = findUnit("force", "kN")
        val converted = UnitConverterEngine.convert(1500.0, n, kn)
        assertEquals(1.5, converted, 1e-5)
    }

    @Test
    fun test3_nmToNmmConversion() {
        val nm = findUnit("torque", "N·m")
        val nmm = findUnit("torque", "N·mm")
        val converted = UnitConverterEngine.convert(5.0, nm, nmm)
        assertEquals(5000.0, converted, 1e-5)
    }

    @Test
    fun test4_barToMpaConversion() {
        val bar = findUnit("pressure", "bar")
        val mpa = findUnit("pressure", "MPa")
        val converted = UnitConverterEngine.convert(10.0, bar, mpa)
        assertEquals(1.0, converted, 1e-5)
    }

    @Test
    fun test5_wToKwConversion() {
        val w = findUnit("power", "W")
        val kw = findUnit("power", "kW")
        val converted = UnitConverterEngine.convert(7500.0, w, kw)
        assertEquals(7.5, converted, 1e-5)
    }

    @Test
    fun test6_celsiusToKelvinConversion() {
        val c = findUnit("temperature", "°C")
        val k = findUnit("temperature", "K")
        val converted = UnitConverterEngine.convert(25.0, c, k)
        assertEquals(298.15, converted, 1e-5)
    }

    @Test
    fun test7_celsiusToFahrenheitConversion() {
        val c = findUnit("temperature", "°C")
        val f = findUnit("temperature", "°F")
        val converted = UnitConverterEngine.convert(100.0, c, f)
        assertEquals(212.0, converted, 1e-5)
    }

    @Test
    fun test8_densityConversion() {
        val kgm3 = findUnit("density", "kg/m³")
        val gcm3 = findUnit("density", "g/cm³")
        val converted = UnitConverterEngine.convert(7850.0, kgm3, gcm3)
        assertEquals(7.85, converted, 1e-5)
    }

    @Test
    fun test9_sameUnitConversionPreservesValue() {
        val m = findUnit("length", "m")
        val converted = UnitConverterEngine.convert(123.456, m, m)
        assertEquals(123.456, converted, 1e-9)
    }

    @Test
    fun test10_extremeAndZeroValues() {
        val mm = findUnit("length", "mm")
        val inch = findUnit("length", "in")
        assertEquals(0.0, UnitConverterEngine.convert(0.0, mm, inch), 1e-9)
        assertEquals(0.0, UnitConverterEngine.convert(0.0, mm, mm), 1e-9)
    }
}
