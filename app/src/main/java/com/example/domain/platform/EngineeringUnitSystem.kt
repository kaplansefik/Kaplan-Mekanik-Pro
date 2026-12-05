package com.example.domain.platform

import com.example.domain.calculations.UnitCategoryItem
import com.example.domain.calculations.UnitConverterEngine
import com.example.domain.calculations.UnitDefinition

/**
 * P1 Merkezi Birim Dönüştürme Sistemi.
 * Mevcut UnitConverterEngine verisini bozmadan sarmalar ve platform çapında
 * zorunlu semboller (mm, cm, m, km, m², m³, kg, g, ton, N, kN, Nm, Pa, kPa, MPa,
 * bar, W, kW, HP, V, A, Ω, °C, K, L/min, m³/h, rpm) için alias normalizasyonu ve
 * tutarlı çift yönlü dönüşüm sağlar.
 */
object EngineeringUnitSystem {

    val mandatoryP1Symbols: List<String> = listOf(
        "mm", "cm", "m", "km",
        "m²", "m³",
        "kg", "g", "ton",
        "N", "kN", "Nm",
        "Pa", "kPa", "MPa", "bar",
        "W", "kW", "HP",
        "V", "A", "Ω",
        "°C", "K",
        "L/min", "m³/h", "rpm"
    )

    private val symbolAliases: Map<String, String> = mapOf(
        "inch" to "in",
        "inç" to "in",
        "feet" to "ft",
        "fit" to "ft",
        "mm2" to "mm²",
        "mm²" to "mm²",
        "cm2" to "cm²",
        "cm²" to "cm²",
        "mm3" to "mm³",
        "mm³" to "mm³",
        "cm3" to "cm³",
        "cm³" to "cm³",
        "ml" to "mL",
        "litre" to "L",
        "lt" to "L",
        "l" to "L",
        "t" to "t",
        "ton" to "t",
        "mt" to "t",
        "nm" to "N·m",
        "n·m" to "N·m",
        "n.m" to "N·m",
        "knm" to "kN·m",
        "kn·m" to "kN·m",
        "nmm" to "N·mm",
        "n·mm" to "N·mm",
        "n.mm" to "N·mm",
        "gpa" to "GPa",
        "wh" to "Wh",
        "kwh" to "kWh",
        "hp" to "hp",
        "bg" to "PS / CV",
        "ps" to "PS / CV",
        "ohm" to "Ω",
        "ω" to "Ω",
        "c" to "°C",
        "°c" to "°C",
        "celsius" to "°C",
        "f" to "°F",
        "°f" to "°F",
        "fahrenheit" to "°F",
        "kelvin" to "K",
        "l/dk" to "L/min",
        "l/min" to "L/min",
        "lt/dk" to "L/min",
        "m3/h" to "m³/h",
        "m³/h" to "m³/h",
        "m3/s" to "m³/s",
        "m³/s" to "m³/s",
        "m2" to "m²",
        "m²" to "m²",
        "m3" to "m³",
        "m³" to "m³",
        "d/dk" to "rpm",
        "dev/dk" to "rpm",
        "rpm" to "rpm",
        "rad/s" to "rad/s",
        "rad/sn" to "rad/s",
        "km/h" to "km/h",
        "km/sa" to "km/h",
        "m/s" to "m/s",
        "m/sn" to "m/s",
        "mpa" to "MPa",
        "kpa" to "kPa",
        "pa" to "Pa",
        "kw" to "kW",
        "mw" to "MW",
        "w" to "W",
        "v" to "V",
        "mv" to "mV",
        "kv" to "kV",
        "a" to "A",
        "ma" to "mA",
        "ka" to "kA",
        "kω" to "kΩ",
        "kohm" to "kΩ",
        "mω" to "MΩ",
        "mohm" to "MΩ",
        "m/min" to "m/dak",
        "m/dak" to "m/dak",
        "sfm" to "SFM",
        "ft/min" to "SFM",
        "ipm" to "IPM",
        "in/min" to "IPM",
        "mm/min" to "mm/dak",
        "cm3/min" to "cm³/dak",
        "cm³/min" to "cm³/dak",
        "in3/min" to "in³/dak",
        "in³/min" to "in³/dak",
        "tonf" to "tonf",
        "mm/s" to "mm/s",
        "mm/sn" to "mm/s",
        "in/s" to "in/s",
        "ips" to "in/s",
        "saat" to "h",
        "hr" to "h",
        "dak" to "min",
        "cst" to "cSt",
        "kn/m²" to "kPa",
        "kn/m2" to "kPa",
        "cm4" to "cm⁴",
        "cm⁴" to "cm⁴",
        "mm4" to "mm⁴",
        "mm⁴" to "mm⁴",
        "kgf/cm2" to "kgf/cm²",
        "kgf/cm²" to "kgf/cm²",
        "kgf/mm2" to "kgf/mm²",
        "kgf/mm²" to "kgf/mm²",
        "t/m3" to "t/m³",
        "t/m³" to "t/m³",
        "m3/dak" to "m³/dak",
        "m³/dak" to "m³/dak",
        "m3/min" to "m³/dak",
        "m³/min" to "m³/dak",
        "cfm" to "CFM",
        "ft3/min" to "CFM",
        "ft³/min" to "CFM",
        "mpa·s" to "cP",
        "mpa.s" to "cP",
        "mpas" to "cP"
    )

    sealed class ConversionResult {
        data class Success(
            val value: Double,
            val categoryId: String,
            val fromSymbol: String,
            val toSymbol: String
        ) : ConversionResult()

        data class IncompatibleOrUnknown(val messageTr: String) : ConversionResult()
    }

    data class ResolvedUnit(
        val category: UnitCategoryItem,
        val unit: UnitDefinition,
        val requestedSymbol: String
    )

    /**
     * Ham sembolü merkezi kanonik UnitConverterEngine sembolüne normalize eder.
     * Örneğin: "ton" -> "t", "Nm" -> "N·m", "HP" -> "hp", "m2" -> "m²", "ohm" -> "Ω".
     */
    fun normalizeSymbol(rawSymbol: String): String {
        val trimmed = rawSymbol.trim()
        if (trimmed.isEmpty()) return ""
        // Exact match on case-sensitive unit symbols first (e.g. m vs M, kW vs kw, mΩ vs MΩ)
        val exactMatch = UnitConverterEngine.categories
            .asSequence()
            .flatMap { it.units.asSequence() }
            .firstOrNull { it.symbol == trimmed }
        if (exactMatch != null) return exactMatch.symbol

        return symbolAliases[trimmed.lowercase()] ?: trimmed
    }

    /**
     * Bir sembolü (ve opsiyonel kategori ipucunu) UnitConverterEngine içinde arar.
     * Aynı sembol hem pressure hem stress içinde bulunabilir (bar, Pa, kPa, MPa) — aynı
     * birim ailesinde çakışmaları önlemek için preferredCategoryId desteklenir.
     */
    fun resolveUnit(
        rawSymbol: String,
        preferredCategoryId: String? = null
    ): ResolvedUnit? {
        val canonical = normalizeSymbol(rawSymbol)
        if (canonical.isBlank()) return null

        if (!preferredCategoryId.isNullOrBlank()) {
            val preferredCat = UnitConverterEngine.categories.firstOrNull { it.id == preferredCategoryId }
            val match = preferredCat?.units?.firstOrNull { it.symbol.equals(canonical, ignoreCase = false) }
                ?: preferredCat?.units?.firstOrNull { it.symbol.equals(canonical, ignoreCase = true) }
            if (preferredCat != null && match != null) {
                return ResolvedUnit(preferredCat, match, rawSymbol.trim())
            }
        }

        // Default priority: "pressure" over "stress", "angular_velocity" over "frequency" for rpm
        val orderedCategories = UnitConverterEngine.categories.sortedBy {
            when (it.id) {
                "pressure" -> 0
                "angular_velocity" -> 1
                "stress" -> 50
                else -> 10
            }
        }

        for (cat in orderedCategories) {
            val exact = cat.units.firstOrNull { it.symbol == canonical }
            if (exact != null) return ResolvedUnit(cat, exact, rawSymbol.trim())
        }
        for (cat in orderedCategories) {
            val ci = cat.units.firstOrNull { it.symbol.equals(canonical, ignoreCase = true) }
            if (ci != null) return ResolvedUnit(cat, ci, rawSymbol.trim())
        }
        return null
    }

    fun areCompatible(symbolA: String, symbolB: String): Boolean {
        val normA = normalizeSymbol(symbolA)
        val normB = normalizeSymbol(symbolB)
        return UnitConverterEngine.categories.any { cat ->
            cat.units.any { it.symbol == normA } && cat.units.any { it.symbol == normB }
        }
    }

    fun convert(
        value: Double,
        fromSymbol: String,
        toSymbol: String,
        preferredCategoryId: String? = null
    ): ConversionResult {
        if (!value.isFinite()) {
            return ConversionResult.IncompatibleOrUnknown("Geçersiz sayısal değer ($value).")
        }
        val normFrom = normalizeSymbol(fromSymbol)
        val normTo = normalizeSymbol(toSymbol)

        val sharedCategory = if (!preferredCategoryId.isNullOrBlank()) {
            UnitConverterEngine.categories.firstOrNull { cat ->
                cat.id == preferredCategoryId &&
                    cat.units.any { it.symbol == normFrom } &&
                    cat.units.any { it.symbol == normTo }
            }
        } else {
            UnitConverterEngine.categories.firstOrNull { cat ->
                cat.units.any { it.symbol == normFrom } &&
                    cat.units.any { it.symbol == normTo }
            }
        }

        if (sharedCategory == null) {
            return ConversionResult.IncompatibleOrUnknown(
                "'$fromSymbol' ile '$toSymbol' aynı fiziksel büyüklük ailesinde değil veya tanımlı değil."
            )
        }

        val fromUnit = sharedCategory.units.first { it.symbol == normFrom }
        val toUnit = sharedCategory.units.first { it.symbol == normTo }
        val converted = UnitConverterEngine.convert(value, fromUnit, toUnit)
        return ConversionResult.Success(
            value = converted,
            categoryId = sharedCategory.id,
            fromSymbol = normFrom,
            toSymbol = normTo
        )
    }

    /**
     * Kolaylık metodu: Başarısız olursa null döner, başarılı olursa Double değer verir.
     */
    fun convertOrNull(
        value: Double,
        fromSymbol: String,
        toSymbol: String,
        preferredCategoryId: String? = null
    ): Double? {
        return when (val res = convert(value, fromSymbol, toSymbol, preferredCategoryId)) {
            is ConversionResult.Success -> res.value
            is ConversionResult.IncompatibleOrUnknown -> null
        }
    }

    fun verifyAllMandatoryUnitsSupported(): Map<String, Boolean> {
        return mandatoryP1Symbols.associateWith { sym ->
            resolveUnit(sym) != null
        }
    }
}
