package com.example.domain.calculations

import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

enum class TemperatureUnit(val symbol: String, val labelTr: String) {
    CELSIUS("°C", "Santigrat (°C)"),
    KELVIN("K", "Kelvin (K)"),
    FAHRENHEIT("°F", "Fahrenhayt (°F)")
}

enum class HeatEnergyUnit(val symbol: String, val factorToJoules: Double) {
    J("J", 1.0),
    KJ("kJ", 1_000.0),
    MJ("MJ", 1_000_000.0),
    KCAL("kcal", 4186.8),
    WH("Wh", 3_600.0),
    KWH("kWh", 3_600_000.0)
}

enum class HeatPowerUnit(val symbol: String, val factorToWatts: Double) {
    W("W", 1.0),
    KW("kW", 1_000.0),
    MW("MW", 1_000_000.0),
    KCAL_PER_H("kcal/h", 4186.8 / 3600.0)
}

enum class HeatMassUnit(val symbol: String, val factorToKg: Double) {
    KG("kg", 1.0),
    G("g", 0.001)
}

enum class HeatTimeUnit(val symbol: String, val factorToSeconds: Double) {
    SECONDS("s", 1.0),
    MINUTES("dk", 60.0),
    HOURS("saat", 3600.0)
}

enum class HeatAreaUnit(val symbol: String, val factorToM2: Double) {
    M2("m²", 1.0),
    CM2("cm²", 1e-4),
    MM2("mm²", 1e-6)
}

enum class HeatLengthUnit(val symbol: String, val factorToMeters: Double) {
    M("m", 1.0),
    CM("cm", 0.01),
    MM("mm", 0.001)
}

enum class ConvectionRegime(val titleTr: String, val typicalRangeTr: String) {
    NATURAL("Doğal Taşınım", "Tipik referans aralığı — Hava: ~5–25 W/(m²·K), Sıvı: ~100–900 W/(m²·K)"),
    FORCED("Zorlanmış Taşınım", "Tipik referans aralığı — Hava: ~25–250 W/(m²·K), Sıvı: ~500–10000 W/(m²·K)"),
    CUSTOM("Özel / Korelasyon Verisi", "Ölçüm veya Nusselt korelasyonundan alınan h değeri")
}

enum class HeatPhaseChangeType(val titleTr: String, val isEndothermic: Boolean) {
    NONE("Yalnızca Duyulur Isı (Faz Değişimi Yok)", true),
    MELTING("Erime Gizli Isısı (+Q_f)", true),
    VAPORIZATION("Buharlaşma Gizli Isısı (+Q_v)", true),
    FREEZING("Donma Gizli Isısı (-Q_f)", false),
    CONDENSATION("Yoğuşma Gizli Isısı (-Q_v)", false)
}

data class HeatMaterialPreset(
    val id: String,
    val nameTr: String,
    val categoryTr: String,
    val thermalConductivityWPerMK: Double,
    val specificHeatJPerKgK: Double,
    val densityKgPerM3: Double,
    val thermalExpansion10Minus6PerK: Double?,
    val typicalEmissivity: Double,
    val latentFusionKjPerKg: Double = 0.0,
    val latentVaporizationKjPerKg: Double = 0.0,
    val sourceNote: String
)

data class TemperatureConversionResult(
    val celsius: Double = 0.0,
    val kelvin: Double = 0.0,
    val fahrenheit: Double = 0.0,
    val isValid: Boolean = true,
    val validationErrors: List<String> = emptyList()
)

data class UnitConversionOutcome(
    val inputValue: Double = 0.0,
    val outputValue: Double = 0.0,
    val formulaSteps: String = "",
    val isValid: Boolean = true,
    val validationErrors: List<String> = emptyList()
)

data class HeatEnergyResult(
    val massKg: Double,
    val specificHeatJPerKgK: Double,
    val deltaTCelsius: Double,
    val heatEnergyJoules: Double,
    val heatEnergyKiloJoules: Double,
    val heatEnergyKcal: Double,
    val heatingPowerKw: Double, // Verilen sürede gereken ideal ısıl güç (kW)
    val formulaSteps: String,
    val durationSeconds: Double = 3600.0,
    val sensibleHeatJoules: Double = heatEnergyJoules,
    val latentHeatJoules: Double = 0.0,
    val heatEnergyKwh: Double = heatEnergyJoules / 3_600_000.0,
    val heatEnergyMegaJoules: Double = heatEnergyJoules / 1_000_000.0,
    val heatingPowerWatts: Double = heatingPowerKw * 1000.0,
    val requiredPowerWithLossKw: Double = heatingPowerKw,
    val ambientLossPercent: Double = 0.0,
    val isCooling: Boolean = false,
    val materialSummary: String = "Kullanıcı tanımlı parametreler",
    val isValid: Boolean = true,
    val validationErrors: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
    val assumptions: List<String> = emptyList()
)

data class ThermalEquilibriumResult(
    val equilibriumTempCelsius: Double = 0.0,
    val equilibriumTempKelvin: Double = 0.0,
    val heatTransferredJoules: Double = 0.0,
    val heatTransferredKiloJoules: Double = 0.0,
    val heatLossToAmbientJoules: Double = 0.0,
    val formulaSteps: String = "",
    val isValid: Boolean = true,
    val validationErrors: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
    val assumptions: List<String> = emptyList()
)

data class ThermalExpansionResult(
    val originalLengthMeters: Double,
    val expansionCoefficientPerK: Double, // α (1/K)
    val deltaTCelsius: Double,
    val deltaLengthMm: Double,
    val finalLengthMeters: Double,
    val volumetricExpansionPercent: Double,
    val formulaSteps: String,
    val materialSummary: String = "Kullanıcı tanımlı katı malzeme",
    val isValid: Boolean = true,
    val validationErrors: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
    val assumptions: List<String> = emptyList()
)

data class HeatTransferResult(
    val transferType: String,
    val heatRateWatts: Double,
    val heatRateKiloWatts: Double,
    val heatRateKcalPerHour: Double,
    val formulaSteps: String,
    val heatFluxWPerM2: Double = 0.0,
    val thermalResistanceKPerW: Double = 0.0,
    val unitThermalResistanceM2KPerW: Double = 0.0,
    val overallUValueWPerM2K: Double = 0.0,
    val regime: ConvectionRegime = ConvectionRegime.CUSTOM,
    val materialSummary: String = "",
    val isValid: Boolean = true,
    val validationErrors: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
    val assumptions: List<String> = emptyList()
)

data class WallLayerInput(
    val name: String,
    val thermalConductivityWPerMK: Double,
    val thicknessMeters: Double
)

data class WallLayerBreakdown(
    val name: String,
    val thicknessMeters: Double,
    val thermalConductivityWPerMK: Double,
    val resistanceKPerW: Double,
    val unitResistanceM2KPerW: Double,
    val resistanceSharePercent: Double,
    val tempDropCelsius: Double,
    val hotSideTempCelsius: Double,
    val coldSideTempCelsius: Double
)

data class MultiLayerWallResult(
    val areaM2: Double = 0.0,
    val deltaTCelsius: Double = 0.0,
    val totalConductionResistanceKPerW: Double = 0.0,
    val totalThermalResistanceKPerW: Double = 0.0,
    val unitThermalResistanceM2KPerW: Double = 0.0,
    val overallUValueWPerM2K: Double = 0.0,
    val heatRateWatts: Double = 0.0,
    val heatRateKiloWatts: Double = 0.0,
    val heatRateKcalPerHour: Double = 0.0,
    val heatFluxWPerM2: Double = 0.0,
    val layerBreakdowns: List<WallLayerBreakdown> = emptyList(),
    val formulaSteps: String = "",
    val isValid: Boolean = true,
    val validationErrors: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
    val assumptions: List<String> = emptyList()
)

data class ParallelPathInput(
    val name: String,
    val thermalConductivityWPerMK: Double,
    val thicknessMeters: Double,
    val areaM2: Double
)

data class ParallelWallResult(
    val totalAreaM2: Double = 0.0,
    val deltaTCelsius: Double = 0.0,
    val equivalentResistanceKPerW: Double = 0.0,
    val equivalentUValueWPerM2K: Double = 0.0,
    val totalHeatRateWatts: Double = 0.0,
    val totalHeatRateKiloWatts: Double = 0.0,
    val pathHeatRatesWatts: List<Pair<String, Double>> = emptyList(),
    val formulaSteps: String = "",
    val isValid: Boolean = true,
    val validationErrors: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
    val assumptions: List<String> = emptyList()
)

data class RadiationResult(
    val emissivity: Double = 0.0,
    val areaM2: Double = 0.0,
    val surfaceTempKelvin: Double = 0.0,
    val surroundingsTempKelvin: Double = 0.0,
    val surfaceTempCelsius: Double = 0.0,
    val surroundingsTempCelsius: Double = 0.0,
    val deltaTKelvin: Double = 0.0,
    val heatRateWatts: Double = 0.0,
    val heatRateKiloWatts: Double = 0.0,
    val heatRateKcalPerHour: Double = 0.0,
    val heatFluxWPerM2: Double = 0.0,
    val linearizedCoeffWPerM2K: Double = 0.0,
    val radiationResistanceKPerW: Double? = null,
    val formulaSteps: String = "",
    val isValid: Boolean = true,
    val validationErrors: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
    val assumptions: List<String> = emptyList()
)

data class InsulationThicknessComparison(
    val thicknessMm: Double,
    val heatLossWatts: Double,
    val heatLossKiloWatts: Double,
    val reductionPercent: Double
)

data class TotalHeatLossResult(
    val innerTempCelsius: Double = 0.0,
    val outerAmbientTempCelsius: Double = 0.0,
    val outerSurfaceTempCelsius: Double = 0.0,
    val outerSurfaceTempKelvin: Double = 0.0,
    val areaM2: Double = 0.0,
    val conductionResistanceKPerW: Double = 0.0,
    val innerConvectionResistanceKPerW: Double = 0.0,
    val outerConvectionResistanceKPerW: Double = 0.0,
    val radiationResistanceKPerW: Double? = null,
    val totalThermalResistanceKPerW: Double = 0.0,
    val unitThermalResistanceM2KPerW: Double = 0.0,
    val overallUValueWPerM2K: Double = 0.0,
    val conductionHeatRateWatts: Double = 0.0,
    val innerConvectionHeatRateWatts: Double = 0.0,
    val outerConvectionHeatRateWatts: Double = 0.0,
    val outerRadiationHeatRateWatts: Double = 0.0,
    val totalHeatLossWatts: Double = 0.0,
    val totalHeatLossKiloWatts: Double = 0.0,
    val totalHeatLossKcalPerHour: Double = 0.0,
    val heatFluxWPerM2: Double = 0.0,
    val requiredHeatingOrCoolingPowerKw: Double = 0.0,
    val isCoolingLoad: Boolean = false,
    val requiredInsulationThicknessMeters: Double? = null,
    val requiredInsulationThicknessMm: Double? = null,
    val heatLossWithRequiredInsulationWatts: Double? = null,
    val heatLossReductionPercent: Double? = null,
    val insulationComparisons: List<InsulationThicknessComparison> = emptyList(),
    val layerBreakdowns: List<WallLayerBreakdown> = emptyList(),
    val materialSummary: String = "",
    val formulaSteps: String = "",
    val isValid: Boolean = true,
    val validationErrors: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
    val assumptions: List<String> = emptyList()
)

object HeatCalculator {

    const val ABSOLUTE_ZERO_CELSIUS = -273.15
    const val ABSOLUTE_ZERO_FAHRENHEIT = -459.67
    const val STEFAN_BOLTZMANN_SIGMA = 5.670374419e-8 // CODATA 2018 W/(m²·K⁴)
    const val KCAL_TO_JOULES_IT = 4186.8 // International Table (IT) kilocalorie
    const val WATTS_TO_KCAL_PER_HOUR = 3600.0 / KCAL_TO_JOULES_IT // ≈ 0.85984523

    val materialPresets: List<HeatMaterialPreset> = listOf(
        HeatMaterialPreset(
            id = "water",
            nameTr = "Su (Sıvı, 20 °C / 1 atm)",
            categoryTr = "Akışkan",
            thermalConductivityWPerMK = 0.598,
            specificHeatJPerKgK = 4186.0,
            densityKgPerM3 = 998.2,
            thermalExpansion10Minus6PerK = null,
            typicalEmissivity = 0.95,
            latentFusionKjPerKg = 333.5,
            latentVaporizationKjPerKg = 2257.0,
            sourceNote = "NIST / Çengel Heat & Mass Transfer (1 atm referans: c≈4186 J/kg·K, L_f=333.5 kJ/kg, L_v=2257 kJ/kg)"
        ),
        HeatMaterialPreset(
            id = "carbon_steel",
            nameTr = "Karbon Çeliği (S235 / C45, 20 °C)",
            categoryTr = "Metal",
            thermalConductivityWPerMK = 50.0,
            specificHeatJPerKgK = 460.0,
            densityKgPerM3 = 7850.0,
            thermalExpansion10Minus6PerK = 12.0,
            typicalEmissivity = 0.79,
            sourceNote = "DIN EN 10025 / MaterialRepository (~20 °C sabit referans; oksitli yüzey ε≈0.79, parlak çelik ~0.07–0.25)"
        ),
        HeatMaterialPreset(
            id = "stainless_304",
            nameTr = "Paslanmaz Çelik (AISI 304, 20 °C)",
            categoryTr = "Metal",
            thermalConductivityWPerMK = 15.0,
            specificHeatJPerKgK = 500.0,
            densityKgPerM3 = 7900.0,
            thermalExpansion10Minus6PerK = 17.3,
            typicalEmissivity = 0.45,
            sourceNote = "EN 10088-1 / Incropera & DeWitt (20 °C referans; yüzey oksidasyonuna bağlı ε≈0.2–0.6)"
        ),
        HeatMaterialPreset(
            id = "aluminum_6061",
            nameTr = "Alüminyum Alaşımı (6061, 20 °C)",
            categoryTr = "Metal",
            thermalConductivityWPerMK = 167.0,
            specificHeatJPerKgK = 896.0,
            densityKgPerM3 = 2700.0,
            thermalExpansion10Minus6PerK = 23.6,
            typicalEmissivity = 0.09,
            sourceNote = "ASM Handbook / MaterialRepository (parlak ticari yüzey ε≈0.05–0.12, eloksallı ~0.77)"
        ),
        HeatMaterialPreset(
            id = "copper",
            nameTr = "Bakır (Cu-ETP, 20 °C)",
            categoryTr = "Metal",
            thermalConductivityWPerMK = 398.0,
            specificHeatJPerKgK = 385.0,
            densityKgPerM3 = 8940.0,
            thermalExpansion10Minus6PerK = 16.5,
            typicalEmissivity = 0.05,
            sourceNote = "Incropera & DeWitt / MaterialRepository (parlak bakır ε≈0.03–0.07, oksitli ~0.6–0.78)"
        ),
        HeatMaterialPreset(
            id = "mineral_wool",
            nameTr = "Taş Yünü Yalıtım (Referans)",
            categoryTr = "Yalıtım",
            thermalConductivityWPerMK = 0.040,
            specificHeatJPerKgK = 840.0,
            densityKgPerM3 = 100.0,
            thermalExpansion10Minus6PerK = null,
            typicalEmissivity = 0.90,
            sourceNote = "TS 825 / EN 13162 tipik kuru referans değeri (k≈0.035–0.044 W/m·K; sıcaklık ve neme bağlıdır)"
        ),
        HeatMaterialPreset(
            id = "polyurethane_foam",
            nameTr = "Poliüretan Köpük (PUR, Referans)",
            categoryTr = "Yalıtım",
            thermalConductivityWPerMK = 0.026,
            specificHeatJPerKgK = 1400.0,
            densityKgPerM3 = 40.0,
            thermalExpansion10Minus6PerK = null,
            typicalEmissivity = 0.90,
            sourceNote = "EN 13165 tipik referans değeri (k≈0.022–0.030 W/m·K; yaşlanma ve sıcaklık ile değişir)"
        ),
        HeatMaterialPreset(
            id = "brick_wall",
            nameTr = "Tuğla / Yapı Duvarı (Referans)",
            categoryTr = "Yapı",
            thermalConductivityWPerMK = 0.72,
            specificHeatJPerKgK = 840.0,
            densityKgPerM3 = 1800.0,
            thermalExpansion10Minus6PerK = 5.5,
            typicalEmissivity = 0.93,
            sourceNote = "TS 825 / Çengel (yoğunluk ve nem oranına bağlı olarak k≈0.45–0.90 W/m·K değişebilir)"
        )
    )

    private fun isFinitePositive(v: Double): Boolean = !v.isNaN() && !v.isInfinite() && v > 0.0
    private fun isFiniteNonNegative(v: Double): Boolean = !v.isNaN() && !v.isInfinite() && v >= 0.0
    private fun isFiniteValue(v: Double): Boolean = !v.isNaN() && !v.isInfinite()

    private fun fmt(v: Double, decimals: Int = 2): String =
        String.format(Locale.US, "%.${decimals}f", v)

    fun toKelvin(value: Double, unit: TemperatureUnit): Double? {
        if (!isFiniteValue(value)) return null
        val rawK = when (unit) {
            TemperatureUnit.CELSIUS -> value + 273.15
            TemperatureUnit.KELVIN -> value
            TemperatureUnit.FAHRENHEIT -> (value - 32.0) * (5.0 / 9.0) + 273.15
        }
        if (rawK < -1e-9) return null
        return if (rawK < 0.0) 0.0 else rawK
    }

    fun convertTemperature(
        value: Double,
        from: TemperatureUnit = TemperatureUnit.CELSIUS
    ): TemperatureConversionResult {
        if (!isFiniteValue(value)) {
            return TemperatureConversionResult(
                isValid = false,
                validationErrors = listOf("Sıcaklık değeri geçerli bir sonlu sayı olmalıdır.")
            )
        }
        val k = toKelvin(value, from)
            ?: return TemperatureConversionResult(
                isValid = false,
                validationErrors = listOf(
                    "Sıcaklık mutlak sıfırın altında olamaz (≥ 0 K / -273.15 °C / -459.67 °F)."
                )
            )
        val c = k - 273.15
        val f = c * (9.0 / 5.0) + 32.0
        return TemperatureConversionResult(
            celsius = c,
            kelvin = k,
            fahrenheit = f,
            isValid = true
        )
    }

    fun convertEnergy(
        value: Double,
        from: HeatEnergyUnit,
        to: HeatEnergyUnit
    ): UnitConversionOutcome {
        if (!isFiniteValue(value)) {
            return UnitConversionOutcome(
                isValid = false,
                validationErrors = listOf("Enerji değeri geçerli bir sonlu sayı olmalıdır.")
            )
        }
        val joules = value * from.factorToJoules
        val out = joules / to.factorToJoules
        return UnitConversionOutcome(
            inputValue = value,
            outputValue = out,
            formulaSteps = "${fmt(value, 4)} ${from.symbol} = ${fmt(joules, 2)} J = ${fmt(out, 6)} ${to.symbol} (1 kcal_IT = 4186.8 J, 1 kWh = 3600 kJ)",
            isValid = true
        )
    }

    fun convertPower(
        value: Double,
        from: HeatPowerUnit,
        to: HeatPowerUnit
    ): UnitConversionOutcome {
        if (!isFiniteValue(value)) {
            return UnitConversionOutcome(
                isValid = false,
                validationErrors = listOf("Isıl güç değeri geçerli bir sonlu sayı olmalıdır.")
            )
        }
        val watts = value * from.factorToWatts
        val out = watts / to.factorToWatts
        return UnitConversionOutcome(
            inputValue = value,
            outputValue = out,
            formulaSteps = "${fmt(value, 4)} ${from.symbol} = ${fmt(watts, 2)} W = ${fmt(out, 6)} ${to.symbol} (1 kW = 1000 W ≈ 859.845 kcal/h)",
            isValid = true
        )
    }

    // 1. Isı Enerjisi, Duyulur + Gizli Isı ve Isıl Güç
    fun calculateHeatEnergy(
        massKg: Double,
        specificHeatJPerKgK: Double = 4186.0, // Su için 4186 J/(kg·K)
        deltaTCelsius: Double,
        durationSeconds: Double = 3600.0, // 1 saat
        latentHeatKjPerKg: Double = 0.0,
        phaseChangeType: HeatPhaseChangeType = HeatPhaseChangeType.NONE,
        phaseChangeFraction: Double = 1.0,
        ambientLossPercent: Double = 0.0,
        initialTempCelsius: Double? = null,
        finalTempCelsius: Double? = null,
        materialSummary: String = "Kullanıcı tanımlı (sabit c varsayımı)"
    ): HeatEnergyResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        val assumptions = mutableListOf<String>()

        if (!isFinitePositive(massKg)) {
            errors.add("Kütle (m) sıfırdan büyük geçerli bir sayı olmalıdır.")
        }
        if (!isFinitePositive(specificHeatJPerKgK)) {
            errors.add("Özgül ısı kapasitesi (c) sıfırdan büyük geçerli bir sayı olmalıdır.")
        }
        if (!isFinitePositive(durationSeconds)) {
            errors.add("Isıtma/soğutma süresi (t) sıfırdan büyük geçerli bir sayı olmalıdır.")
        }
        if (!isFiniteNonNegative(latentHeatKjPerKg)) {
            errors.add("Gizli ısı (L) negatif olamaz ve geçerli bir sayı olmalıdır.")
        }
        if (!isFiniteValue(phaseChangeFraction) || phaseChangeFraction < 0.0 || phaseChangeFraction > 1.0) {
            errors.add("Faz değişim oranı 0 ile 1 arasında olmalıdır.")
        }
        if (!isFiniteNonNegative(ambientLossPercent) || ambientLossPercent >= 100.0) {
            errors.add("Çevre ısı kaybı oranı %0 ile %99.9 arasında olmalıdır.")
        }

        val effectiveDt: Double = if (initialTempCelsius != null && finalTempCelsius != null) {
            if (!isFiniteValue(initialTempCelsius) || initialTempCelsius < ABSOLUTE_ZERO_CELSIUS - 1e-9) {
                errors.add("Başlangıç sıcaklığı (T₁) mutlak sıfırın (-273.15 °C) altında olamaz.")
            }
            if (!isFiniteValue(finalTempCelsius) || finalTempCelsius < ABSOLUTE_ZERO_CELSIUS - 1e-9) {
                errors.add("Hedef sıcaklık (T₂) mutlak sıfırın (-273.15 °C) altında olamaz.")
            }
            if (isFiniteValue(initialTempCelsius) && isFiniteValue(finalTempCelsius)) {
                finalTempCelsius - initialTempCelsius
            } else {
                0.0
            }
        } else {
            if (!isFiniteValue(deltaTCelsius)) {
                errors.add("Sıcaklık farkı (ΔT) geçerli bir sonlu sayı olmalıdır.")
                0.0
            } else {
                deltaTCelsius
            }
        }

        if (errors.isNotEmpty()) {
            return HeatEnergyResult(
                massKg = 0.0,
                specificHeatJPerKgK = 0.0,
                deltaTCelsius = 0.0,
                heatEnergyJoules = 0.0,
                heatEnergyKiloJoules = 0.0,
                heatEnergyKcal = 0.0,
                heatingPowerKw = 0.0,
                formulaSteps = errors.joinToString("\n") { "• $it" },
                isValid = false,
                validationErrors = errors
            )
        }

        val qSensibleJoules = massKg * specificHeatJPerKgK * effectiveDt
        val qLatentMagJoules = if (phaseChangeType == HeatPhaseChangeType.NONE || latentHeatKjPerKg == 0.0) {
            0.0
        } else {
            massKg * (latentHeatKjPerKg * 1000.0) * phaseChangeFraction
        }
        val qLatentSignedJoules = when (phaseChangeType) {
            HeatPhaseChangeType.NONE -> 0.0
            HeatPhaseChangeType.MELTING, HeatPhaseChangeType.VAPORIZATION -> qLatentMagJoules
            HeatPhaseChangeType.FREEZING, HeatPhaseChangeType.CONDENSATION -> -qLatentMagJoules
        }

        val qTotalJoules = qSensibleJoules + qLatentSignedJoules
        val qKj = qTotalJoules / 1000.0
        val qMj = qTotalJoules / 1_000_000.0
        val qKcal = qTotalJoules / KCAL_TO_JOULES_IT
        val qKwh = qTotalJoules / 3_600_000.0
        val powerWatts = qTotalJoules / durationSeconds
        val powerKw = powerWatts / 1000.0
        val sysEfficiency = 1.0 - (ambientLossPercent / 100.0)
        val requiredPowerWithLossKw = abs(powerKw) / sysEfficiency
        val isCooling = qTotalJoules < 0.0

        if (abs(effectiveDt) == 0.0 && qLatentSignedJoules == 0.0) {
            warnings.add("ΔT = 0 °C ve faz değişimi seçilmediği için net ısı enerjisi 0 J çıkmıştır.")
        }
        if (abs(effectiveDt) > 500.0) {
            warnings.add("Yüksek sıcaklık aralığında (|ΔT| > 500 K) özgül ısı kapasitesi c(T) sıcaklıkla belirgin biçimde değişir; sabit c kabulü ön tahmin niteliğindedir.")
        }
        if (qSensibleJoules > 0.0 && qLatentSignedJoules < 0.0 || qSensibleJoules < 0.0 && qLatentSignedJoules > 0.0) {
            warnings.add("Duyulur ısı ile faz değişimi zıt yönlüdür (biri ısıtma, diğeri soğutma); enerji yönlerini kontrol ediniz.")
        }
        if (ambientLossPercent == 0.0) {
            warnings.add("Çevre ısı kaybı %0 alındı (adyabatik sınır). Gerçek ısıtma/soğutma ekipmanı seçiminde ısı kaybı payı ayrıca değerlendirilmelidir.")
        }

        assumptions.add("Özgül ısı kapasitesi c = ${fmt(specificHeatJPerKgK, 1)} J/(kg·K) sıcaklık aralığı boyunca sabit kabul edilmiştir.")
        assumptions.add("Birim dönüşümü: 1 kcal_IT = 4186.8 J, 1 kWh = 3600 kJ = 3.6×10⁶ J, ΔT(°C) = ΔT(K).")
        assumptions.add("Sistem sınırı: Kontrol kütlesi (m = ${fmt(massKg, 3)} kg) ve %${fmt(ambientLossPercent, 1)} çevre ısı kaybı kabulü; mekanik iş ve basınç-hacim değişimi ihmal edilmiştir.")
        if (phaseChangeType != HeatPhaseChangeType.NONE && latentHeatKjPerKg > 0.0) {
            assumptions.add("Gizli ısı (${phaseChangeType.titleTr}): Sabit basınçta izotermal faz değişimi L = ${fmt(latentHeatKjPerKg, 2)} kJ/kg, oran = %${fmt(phaseChangeFraction * 100.0, 1)}.")
        }

        val steps = buildString {
            appendLine("1. Duyulur Isı Enerjisi: Q_duyulur = m × c × ΔT")
            appendLine("   Q_duyulur = ${fmt(massKg, 3)} kg × ${fmt(specificHeatJPerKgK, 1)} J/(kg·K) × ${fmt(effectiveDt, 2)} K = ${fmt(qSensibleJoules / 1000.0, 3)} kJ")
            if (qLatentSignedJoules != 0.0) {
                appendLine("2. Gizli Isı (${phaseChangeType.titleTr}): Q_gizli = m × L × x")
                appendLine("   Q_gizli = ${fmt(qLatentSignedJoules / 1000.0, 3)} kJ (L = ${fmt(latentHeatKjPerKg, 2)} kJ/kg, x = ${fmt(phaseChangeFraction, 2)})")
            }
            appendLine("3. Toplam Enerji: Q_top = ${fmt(qTotalJoules, 1)} J = ${fmt(qKj, 3)} kJ = ${fmt(qKcal, 2)} kcal = ${fmt(qKwh, 4)} kWh")
            appendLine("4. İdeal Isıl Güç (t = ${fmt(durationSeconds, 1)} s): P = Q_top / t = ${fmt(powerWatts, 2)} W (${fmt(powerKw, 4)} kW)")
            if (ambientLossPercent > 0.0) {
                appendLine("5. Sistem Kayıplı Ekipman Gücü (%${fmt(ambientLossPercent, 1)} kayıp): P_gerekli = |P| / (1 - kayıp) = ${fmt(requiredPowerWithLossKw, 4)} kW")
            }
        }

        return HeatEnergyResult(
            massKg = massKg,
            specificHeatJPerKgK = specificHeatJPerKgK,
            deltaTCelsius = effectiveDt,
            heatEnergyJoules = qTotalJoules,
            heatEnergyKiloJoules = qKj,
            heatEnergyKcal = qKcal,
            heatingPowerKw = powerKw,
            formulaSteps = steps,
            durationSeconds = durationSeconds,
            sensibleHeatJoules = qSensibleJoules,
            latentHeatJoules = qLatentSignedJoules,
            heatEnergyKwh = qKwh,
            heatEnergyMegaJoules = qMj,
            heatingPowerWatts = powerWatts,
            requiredPowerWithLossKw = requiredPowerWithLossKw,
            ambientLossPercent = ambientLossPercent,
            isCooling = isCooling,
            materialSummary = materialSummary,
            isValid = true,
            warnings = warnings,
            assumptions = assumptions
        )
    }

    // 1b. İki Kütle / Akışkan İçin Isıl Denge (Karışım Enerji Dengesi)
    fun calculateThermalEquilibrium(
        mass1Kg: Double,
        specificHeat1JPerKgK: Double,
        temp1Celsius: Double,
        mass2Kg: Double,
        specificHeat2JPerKgK: Double,
        temp2Celsius: Double,
        ambientHeatLossJoules: Double = 0.0
    ): ThermalEquilibriumResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        val assumptions = mutableListOf<String>()

        if (!isFinitePositive(mass1Kg) || !isFinitePositive(mass2Kg)) {
            errors.add("Her iki kütlenin değeri (m₁, m₂) sıfırdan büyük olmalıdır.")
        }
        if (!isFinitePositive(specificHeat1JPerKgK) || !isFinitePositive(specificHeat2JPerKgK)) {
            errors.add("Her iki özgül ısı değeri (c₁, c₂) sıfırdan büyük olmalıdır.")
        }
        if (!isFiniteValue(temp1Celsius) || temp1Celsius < ABSOLUTE_ZERO_CELSIUS - 1e-9) {
            errors.add("1. kütle sıcaklığı (T₁) mutlak sıfırın (-273.15 °C) altında olamaz.")
        }
        if (!isFiniteValue(temp2Celsius) || temp2Celsius < ABSOLUTE_ZERO_CELSIUS - 1e-9) {
            errors.add("2. kütle sıcaklığı (T₂) mutlak sıfırın (-273.15 °C) altında olamaz.")
        }
        if (!isFiniteNonNegative(ambientHeatLossJoules)) {
            errors.add("Ortam ısı kaybı (Q_kayıp) negatif olamaz ve sonlu bir sayı olmalıdır.")
        }

        if (errors.isNotEmpty()) {
            return ThermalEquilibriumResult(
                isValid = false,
                validationErrors = errors,
                formulaSteps = errors.joinToString("\n") { "• $it" }
            )
        }

        val cap1 = mass1Kg * specificHeat1JPerKgK
        val cap2 = mass2Kg * specificHeat2JPerKgK
        val capTotal = cap1 + cap2
        val tEqCelsius = (cap1 * temp1Celsius + cap2 * temp2Celsius - ambientHeatLossJoules) / capTotal
        val tEqKelvin = tEqCelsius + 273.15

        if (tEqKelvin < -1e-9) {
            return ThermalEquilibriumResult(
                isValid = false,
                validationErrors = listOf("Girilen çevre ısı kaybı sistemin toplam duyulur ısısını aşıyor (mutlak sıfır altı fiziksel değildir).")
            )
        }

        val qExchange1J = abs(cap1 * (tEqCelsius - temp1Celsius))
        val qExchange2J = abs(cap2 * (tEqCelsius - temp2Celsius))
        val qTransferJ = max(qExchange1J, qExchange2J)

        if (ambientHeatLossJoules == 0.0) {
            warnings.add("Ortam ısı kaybı 0 J alındı (adyabatik kapalı kap kabulü). Gerçek karışımda kap ısı kapasitesi ve dış kayıplar dengeyi düşürür.")
        }
        warnings.add("Bu denge formülü yalnızca duyulur ısıyı kapsar; karışım sırasında faz değişimi veya kimyasal tepkime olmamalıdır.")

        assumptions.add("Sistem sınırı: m₁ + m₂ toplam kütlesi; faz değişimi yok, c₁ ve c₂ sabit.")
        assumptions.add("Enerji dengesi: m₁·c₁·(T_denge - T₁) + m₂·c₂·(T_denge - T₂) + Q_kayıp = 0.")

        val steps = buildString {
            appendLine("1. Isıl Sığalar: C₁ = m₁·c₁ = ${fmt(cap1, 1)} J/K, C₂ = m₂·c₂ = ${fmt(cap2, 1)} J/K")
            appendLine("2. Denge Sıcaklığı: T_denge = (C₁·T₁ + C₂·T₂ - Q_kayıp) / (C₁ + C₂)")
            appendLine("   T_denge = ${fmt(tEqCelsius, 2)} °C (${fmt(tEqKelvin, 2)} K)")
            appendLine("3. Aktarılan Isı (|ΔQ₁|): ${fmt(qExchange1J / 1000.0, 3)} kJ, (|ΔQ₂|): ${fmt(qExchange2J / 1000.0, 3)} kJ")
        }

        return ThermalEquilibriumResult(
            equilibriumTempCelsius = tEqCelsius,
            equilibriumTempKelvin = max(0.0, tEqKelvin),
            heatTransferredJoules = qTransferJ,
            heatTransferredKiloJoules = qTransferJ / 1000.0,
            heatLossToAmbientJoules = ambientHeatLossJoules,
            formulaSteps = steps,
            isValid = true,
            warnings = warnings,
            assumptions = assumptions
        )
    }

    // 2. Isıl Genleşme: ΔL = α × L₀ × ΔT, ΔV ≈ 3α × V₀ × ΔT
    fun calculateThermalExpansion(
        originalLengthMeters: Double,
        alphaExpansion10PowerMinus6: Double = 12.0, // Çelik için 12 x 10⁻⁶ / K
        deltaTCelsius: Double,
        materialSummary: String = "Kullanıcı tanımlı izotropik katı"
    ): ThermalExpansionResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        val assumptions = mutableListOf<String>()

        if (!isFinitePositive(originalLengthMeters)) {
            errors.add("İlk parça boyu (L₀) sıfırdan büyük geçerli bir sayı olmalıdır.")
        }
        if (!isFinitePositive(alphaExpansion10PowerMinus6)) {
            errors.add("Doğrusal genleşme katsayısı (α) sıfırdan büyük geçerli bir sayı olmalıdır.")
        }
        if (!isFiniteValue(deltaTCelsius)) {
            errors.add("Sıcaklık değişimi (ΔT) geçerli bir sonlu sayı olmalıdır.")
        }

        if (errors.isNotEmpty()) {
            return ThermalExpansionResult(
                originalLengthMeters = 0.0,
                expansionCoefficientPerK = 0.0,
                deltaTCelsius = 0.0,
                deltaLengthMm = 0.0,
                finalLengthMeters = 0.0,
                volumetricExpansionPercent = 0.0,
                formulaSteps = errors.joinToString("\n") { "• $it" },
                isValid = false,
                validationErrors = errors
            )
        }

        val alpha = alphaExpansion10PowerMinus6 * 1e-6
        val deltaLMeters = alpha * originalLengthMeters * deltaTCelsius
        val deltaLMm = deltaLMeters * 1000.0
        val finalLength = originalLengthMeters + deltaLMeters
        val volExpansionPct = 3.0 * alpha * deltaTCelsius * 100.0

        if (finalLength <= 0.0) {
            return ThermalExpansionResult(
                originalLengthMeters = 0.0,
                expansionCoefficientPerK = 0.0,
                deltaTCelsius = 0.0,
                deltaLengthMm = 0.0,
                finalLengthMeters = 0.0,
                volumetricExpansionPercent = 0.0,
                formulaSteps = "• Hesaplanan son boy fiziksel sınır dışına (≤ 0 m) düşüyor.",
                isValid = false,
                validationErrors = listOf("Hesaplanan son boy sıfır veya negatif olamaz; ΔT ve α değerlerini kontrol ediniz.")
            )
        }

        if (abs(deltaTCelsius) > 400.0) {
            warnings.add("Yüksek sıcaklık farkında (|ΔT| > 400 K) genleşme katsayısı α(T) sabit olmayabilir; ortalama α değeri kullanılmalıdır.")
        }
        if (abs(alpha * deltaTCelsius) > 0.02) {
            warnings.add("Birim uzama %2'yi aştığından hacimsel genleşme için γ ≈ 3α küçük deformasyon yaklaşımı yaklaşık kalır.")
        }

        assumptions.add("Serbest genleşme (eksenel tutulma yok), homojen ve izotropik katı, sabit α = ${fmt(alphaExpansion10PowerMinus6, 2)}×10⁻⁶ 1/K.")
        assumptions.add("Hacimsel genleşme γ ≈ 3α yaklaşımı yalnızca küçük genleşmeler (α·ΔT ≪ 1) için geçerlidir.")

        val steps = buildString {
            appendLine("1. Doğrusal Isıl Genleşme: ΔL = α × L₀ × ΔT")
            appendLine("   α = ${fmt(alphaExpansion10PowerMinus6, 2)} × 10⁻⁶ 1/K, L₀ = ${fmt(originalLengthMeters, 4)} m, ΔT = ${fmt(deltaTCelsius, 2)} °C")
            appendLine("   ΔL = ${fmt(deltaLMm, 4)} mm")
            appendLine("   Yeni Toplam Boy: L = ${fmt(finalLength, 6)} m")
            appendLine("2. Hacimsel Isıl Genleşme (γ ≈ 3α): ΔV/V₀ ≈ %${fmt(volExpansionPct, 4)}")
        }

        return ThermalExpansionResult(
            originalLengthMeters = originalLengthMeters,
            expansionCoefficientPerK = alpha,
            deltaTCelsius = deltaTCelsius,
            deltaLengthMm = deltaLMm,
            finalLengthMeters = finalLength,
            volumetricExpansionPercent = volExpansionPct,
            formulaSteps = steps,
            materialSummary = materialSummary,
            isValid = true,
            warnings = warnings,
            assumptions = assumptions
        )
    }

    // 3a. İletimle Isı Geçişi (Fourier Tek Katman): q = k × A × ΔT / L
    fun calculateConduction(
        thermalConductivityWPerMK: Double,
        areaM2: Double,
        thicknessMeters: Double,
        deltaTCelsius: Double,
        materialSummary: String = "Kullanıcı tanımlı katman"
    ): HeatTransferResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        val assumptions = mutableListOf<String>()

        if (!isFinitePositive(thermalConductivityWPerMK)) {
            errors.add("Isıl iletkenlik katsayısı (k) sıfırdan büyük geçerli bir sayı olmalıdır.")
        }
        if (!isFinitePositive(areaM2)) {
            errors.add("Isı transfer yüzey alanı (A) sıfırdan büyük geçerli bir sayı olmalıdır.")
        }
        if (!isFinitePositive(thicknessMeters)) {
            errors.add("Duvar kalınlığı (L) sıfırdan büyük geçerli bir sayı olmalıdır.")
        }
        if (!isFiniteValue(deltaTCelsius)) {
            errors.add("Sıcaklık farkı (ΔT) geçerli bir sonlu sayı olmalıdır.")
        }

        if (errors.isNotEmpty()) {
            return HeatTransferResult(
                transferType = "Fourier İletim (Conduction)",
                heatRateWatts = 0.0,
                heatRateKiloWatts = 0.0,
                heatRateKcalPerHour = 0.0,
                formulaSteps = errors.joinToString("\n") { "• $it" },
                isValid = false,
                validationErrors = errors
            )
        }

        val rCond = thicknessMeters / (thermalConductivityWPerMK * areaM2)
        val rUnit = thicknessMeters / thermalConductivityWPerMK
        val uValue = thermalConductivityWPerMK / thicknessMeters
        val qWatts = (thermalConductivityWPerMK * areaM2 * deltaTCelsius) / thicknessMeters
        val qKw = qWatts / 1000.0
        val qKcalH = qWatts * WATTS_TO_KCAL_PER_HOUR
        val qFlux = qWatts / areaM2

        if (abs(deltaTCelsius) > 300.0) {
            warnings.add("Büyük sıcaklık farkında (|ΔT| > 300 K) malzeme ısıl iletkenliği k(T) sabit kalmayabilir.")
        }
        warnings.add("Yüzey taşınım ve ışınım dirençleri dahil değildir; bu sonuç yalnızca katı duvar içi iletimi temsil eder.")

        assumptions.add("Tek boyutlu (1D) kararlı rejim düzlem duvar iletimi, sabit k = ${fmt(thermalConductivityWPerMK, 4)} W/(m·K), homojen kesit.")
        assumptions.add("İletim ısıl direnci R_iletim = L / (k·A) = ${fmt(rCond, 5)} K/W (R'' = ${fmt(rUnit, 4)} m²·K/W).")

        val steps = buildString {
            appendLine("1. Fourier Isı İletim Kanunu: q = k × A × ΔT / L = ΔT / R_iletim")
            appendLine("   R_iletim = L / (k × A) = ${fmt(thicknessMeters, 4)} / (${fmt(thermalConductivityWPerMK, 4)} × ${fmt(areaM2, 4)}) = ${fmt(rCond, 5)} K/W")
            appendLine("   q = (${fmt(thermalConductivityWPerMK, 4)} × ${fmt(areaM2, 4)} × ${fmt(deltaTCelsius, 2)}) / ${fmt(thicknessMeters, 4)}")
            appendLine("   Isı İletim Hızı: q = ${fmt(qWatts, 2)} W (${fmt(qKw, 4)} kW) | q'' = ${fmt(qFlux, 2)} W/m²")
            appendLine("   Saatlik Isı Akışı: ${fmt(qKcalH, 2)} kcal/h")
        }

        return HeatTransferResult(
            transferType = "Fourier İletim (Conduction)",
            heatRateWatts = qWatts,
            heatRateKiloWatts = qKw,
            heatRateKcalPerHour = qKcalH,
            formulaSteps = steps,
            heatFluxWPerM2 = qFlux,
            thermalResistanceKPerW = rCond,
            unitThermalResistanceM2KPerW = rUnit,
            overallUValueWPerM2K = uValue,
            materialSummary = materialSummary,
            isValid = true,
            warnings = warnings,
            assumptions = assumptions
        )
    }

    // 3b. Çok Katmanlı Seri Duvar İletimi (Opsiyonel İç/Dış Taşınım Direnci ile)
    fun calculateMultiLayerWall(
        layers: List<WallLayerInput>,
        areaM2: Double,
        innerTempCelsius: Double,
        outerTempCelsius: Double,
        innerConvectionH: Double? = null,
        outerConvectionH: Double? = null
    ): MultiLayerWallResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        val assumptions = mutableListOf<String>()

        if (layers.isEmpty()) {
            errors.add("En az bir duvar katmanı tanımlanmalıdır.")
        }
        if (!isFinitePositive(areaM2)) {
            errors.add("Duvar yüzey alanı (A) sıfırdan büyük geçerli bir sayı olmalıdır.")
        }
        if (!isFiniteValue(innerTempCelsius) || innerTempCelsius < ABSOLUTE_ZERO_CELSIUS - 1e-9) {
            errors.add("İç sıcaklık (T_iç) mutlak sıfırın (-273.15 °C) altında olamaz.")
        }
        if (!isFiniteValue(outerTempCelsius) || outerTempCelsius < ABSOLUTE_ZERO_CELSIUS - 1e-9) {
            errors.add("Dış sıcaklık (T_dış) mutlak sıfırın (-273.15 °C) altında olamaz.")
        }
        if (innerConvectionH != null && !isFinitePositive(innerConvectionH)) {
            errors.add("İç taşınım katsayısı (h_iç) sıfırdan büyük olmalıdır.")
        }
        if (outerConvectionH != null && !isFinitePositive(outerConvectionH)) {
            errors.add("Dış taşınım katsayısı (h_dış) sıfırdan büyük olmalıdır.")
        }

        layers.forEachIndexed { idx, layer ->
            if (!isFinitePositive(layer.thermalConductivityWPerMK)) {
                errors.add("${idx + 1}. katman (${layer.name}) ısıl iletkenliği (k) sıfırdan büyük olmalıdır.")
            }
            if (!isFinitePositive(layer.thicknessMeters)) {
                errors.add("${idx + 1}. katman (${layer.name}) kalınlığı (L) sıfırdan büyük olmalıdır.")
            }
        }

        if (errors.isNotEmpty()) {
            return MultiLayerWallResult(
                isValid = false,
                validationErrors = errors,
                formulaSteps = errors.joinToString("\n") { "• $it" }
            )
        }

        val rInConv = if (innerConvectionH != null) 1.0 / (innerConvectionH * areaM2) else 0.0
        val rOutConv = if (outerConvectionH != null) 1.0 / (outerConvectionH * areaM2) else 0.0
        val layerResistances = layers.map { it.thicknessMeters / (it.thermalConductivityWPerMK * areaM2) }
        val rCondTotal = layerResistances.sum()
        val rTotal = rInConv + rCondTotal + rOutConv
        val rUnitTotal = rTotal * areaM2
        val uValue = 1.0 / rUnitTotal
        val deltaT = innerTempCelsius - outerTempCelsius
        val qWatts = deltaT / rTotal
        val qKw = qWatts / 1000.0
        val qKcalH = qWatts * WATTS_TO_KCAL_PER_HOUR
        val qFlux = qWatts / areaM2

        var runningTemp = innerTempCelsius - qWatts * rInConv
        val breakdowns = layers.mapIndexed { index, layer ->
            val rLayer = layerResistances[index]
            val dtLayer = qWatts * rLayer
            val tHot = runningTemp
            val tCold = runningTemp - dtLayer
            runningTemp = tCold
            WallLayerBreakdown(
                name = layer.name,
                thicknessMeters = layer.thicknessMeters,
                thermalConductivityWPerMK = layer.thermalConductivityWPerMK,
                resistanceKPerW = rLayer,
                unitResistanceM2KPerW = rLayer * areaM2,
                resistanceSharePercent = if (rTotal > 0.0) (rLayer / rTotal) * 100.0 else 0.0,
                tempDropCelsius = dtLayer,
                hotSideTempCelsius = tHot,
                coldSideTempCelsius = tCold
            )
        }

        if (innerConvectionH == null && outerConvectionH == null) {
            warnings.add("Yüzey taşınım dirençleri girilmediğinden yalnızca katmanlar arası toplam iletim direnci hesaplandı.")
        }
        assumptions.add("Tek boyutlu (1D) kararlı rejim, mükemmel katman teması (temas direnci R_c = 0), sabit katman k değerleri.")
        assumptions.add("Seri ısıl dirençler toplamı: R_top = R_iç + Σ(L_i / (k_i · A)) + R_dış.")

        val steps = buildString {
            appendLine("1. Katman Isıl Dirençleri (A = ${fmt(areaM2, 3)} m²):")
            if (innerConvectionH != null) {
                appendLine("   R_iç = 1/(h_iç·A) = ${fmt(rInConv, 5)} K/W")
            }
            breakdowns.forEachIndexed { idx, b ->
                appendLine("   Katman ${idx + 1} (${b.name}): R = ${fmt(b.resistanceKPerW, 5)} K/W (%${fmt(b.resistanceSharePercent, 1)}) | T: ${fmt(b.hotSideTempCelsius, 1)} → ${fmt(b.coldSideTempCelsius, 1)} °C")
            }
            if (outerConvectionH != null) {
                appendLine("   R_dış = 1/(h_dış·A) = ${fmt(rOutConv, 5)} K/W")
            }
            appendLine("2. Toplam Direnç: R_top = ${fmt(rTotal, 5)} K/W | U = ${fmt(uValue, 4)} W/(m²·K)")
            appendLine("3. Isı Akışı: q = ΔT / R_top = ${fmt(qWatts, 2)} W (${fmt(qKw, 4)} kW, ${fmt(qFlux, 2)} W/m²)")
        }

        return MultiLayerWallResult(
            areaM2 = areaM2,
            deltaTCelsius = deltaT,
            totalConductionResistanceKPerW = rCondTotal,
            totalThermalResistanceKPerW = rTotal,
            unitThermalResistanceM2KPerW = rUnitTotal,
            overallUValueWPerM2K = uValue,
            heatRateWatts = qWatts,
            heatRateKiloWatts = qKw,
            heatRateKcalPerHour = qKcalH,
            heatFluxWPerM2 = qFlux,
            layerBreakdowns = breakdowns,
            formulaSteps = steps,
            isValid = true,
            warnings = warnings,
            assumptions = assumptions
        )
    }

    // 3c. Paralel Isıl Direnç Ağı (Örn: Isı Köprülü Kompozit Duvar)
    fun calculateParallelThermalResistance(
        paths: List<ParallelPathInput>,
        deltaTCelsius: Double
    ): ParallelWallResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        val assumptions = mutableListOf<String>()

        if (paths.isEmpty()) {
            errors.add("En az bir paralel ısıl iletim kolu tanımlanmalıdır.")
        }
        if (!isFiniteValue(deltaTCelsius)) {
            errors.add("Sıcaklık farkı (ΔT) geçerli bir sonlu sayı olmalıdır.")
        }
        paths.forEachIndexed { idx, p ->
            if (!isFinitePositive(p.thermalConductivityWPerMK)) {
                errors.add("${idx + 1}. kol (${p.name}) k değeri sıfırdan büyük olmalıdır.")
            }
            if (!isFinitePositive(p.thicknessMeters)) {
                errors.add("${idx + 1}. kol (${p.name}) kalınlığı sıfırdan büyük olmalıdır.")
            }
            if (!isFinitePositive(p.areaM2)) {
                errors.add("${idx + 1}. kol (${p.name}) kesit alanı sıfırdan büyük olmalıdır.")
            }
        }

        if (errors.isNotEmpty()) {
            return ParallelWallResult(
                isValid = false,
                validationErrors = errors,
                formulaSteps = errors.joinToString("\n") { "• $it" }
            )
        }

        val totalArea = paths.sumOf { it.areaM2 }
        val conductances = paths.map { (it.thermalConductivityWPerMK * it.areaM2) / it.thicknessMeters }
        val totalConductance = conductances.sum()
        val rEq = 1.0 / totalConductance
        val uEq = totalConductance / totalArea
        val qTotal = deltaTCelsius * totalConductance
        val pathHeats = paths.mapIndexed { idx, p -> p.name to (deltaTCelsius * conductances[idx]) }

        warnings.add("Paralel izotermal yüzey modeli (yanal ısı yayılımı ihmal edilir) seri-paralel gerçek 2D iletim için üst/alt sınır yaklaşımı sunar.")
        assumptions.add("Paralel direnç eşdeğeri: 1/R_eş = Σ(1/R_j) = Σ(k_j · A_j / L_j), her kol aynı ΔT altında çalışır kabulü.")

        val steps = buildString {
            appendLine("1. Paralel Kol İletkenlikleri (1/R_j = k_j·A_j/L_j):")
            paths.forEachIndexed { idx, p ->
                val rj = 1.0 / conductances[idx]
                appendLine("   ${p.name}: R = ${fmt(rj, 5)} K/W, q = ${fmt(pathHeats[idx].second, 2)} W")
            }
            appendLine("2. Eşdeğer Direnç: R_eş = ${fmt(rEq, 5)} K/W | U_eş = ${fmt(uEq, 4)} W/(m²·K)")
            appendLine("3. Toplam Isı Geçişi: q_top = ΔT / R_eş = ${fmt(qTotal, 2)} W (${fmt(qTotal / 1000.0, 4)} kW)")
        }

        return ParallelWallResult(
            totalAreaM2 = totalArea,
            deltaTCelsius = deltaTCelsius,
            equivalentResistanceKPerW = rEq,
            equivalentUValueWPerM2K = uEq,
            totalHeatRateWatts = qTotal,
            totalHeatRateKiloWatts = qTotal / 1000.0,
            pathHeatRatesWatts = pathHeats,
            formulaSteps = steps,
            isValid = true,
            warnings = warnings,
            assumptions = assumptions
        )
    }

    // 4. Taşınımla Isı Geçişi (Newton): q = h × A × ΔT
    fun calculateConvection(
        convectionCoefficientWPerM2K: Double,
        areaM2: Double,
        deltaTCelsius: Double,
        regime: ConvectionRegime = ConvectionRegime.CUSTOM
    ): HeatTransferResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        val assumptions = mutableListOf<String>()

        if (!isFinitePositive(convectionCoefficientWPerM2K)) {
            errors.add("Taşınım ısı transfer katsayısı (h) sıfırdan büyük geçerli bir sayı olmalıdır.")
        }
        if (!isFinitePositive(areaM2)) {
            errors.add("Yüzey alanı (A) sıfırdan büyük geçerli bir sayı olmalıdır.")
        }
        if (!isFiniteValue(deltaTCelsius)) {
            errors.add("Sıcaklık farkı (ΔT) geçerli bir sonlu sayı olmalıdır.")
        }

        if (errors.isNotEmpty()) {
            return HeatTransferResult(
                transferType = "Newton Taşınım (Convection)",
                heatRateWatts = 0.0,
                heatRateKiloWatts = 0.0,
                heatRateKcalPerHour = 0.0,
                formulaSteps = errors.joinToString("\n") { "• $it" },
                regime = regime,
                isValid = false,
                validationErrors = errors
            )
        }

        val qWatts = convectionCoefficientWPerM2K * areaM2 * deltaTCelsius
        val qKw = qWatts / 1000.0
        val qKcalH = qWatts * WATTS_TO_KCAL_PER_HOUR
        val qFlux = qWatts / areaM2
        val rConv = 1.0 / (convectionCoefficientWPerM2K * areaM2)
        val rUnit = 1.0 / convectionCoefficientWPerM2K

        when (regime) {
            ConvectionRegime.NATURAL -> {
                if (convectionCoefficientWPerM2K > 25.0 && convectionCoefficientWPerM2K < 100.0) {
                    warnings.add("Doğal taşınım için h = ${fmt(convectionCoefficientWPerM2K, 1)} W/(m²·K) hava için yüksek, sıvılar için alt sınırdadır; akışkanı doğrulayınız.")
                } else if (convectionCoefficientWPerM2K > 1000.0) {
                    warnings.add("Doğal taşınım için h > 1000 W/(m²·K) olağan dışı yüksektir (kaynama/yoğuşma hariç); h değerini kontrol ediniz.")
                }
            }
            ConvectionRegime.FORCED -> {
                if (convectionCoefficientWPerM2K < 10.0) {
                    warnings.add("Zorlanmış taşınım seçili iken h < 10 W/(m²·K) çok düşüktür (genellikle doğal taşınıma yakındır).")
                }
            }
            ConvectionRegime.CUSTOM -> Unit
        }
        warnings.add("Taşınım katsayısı h geometriye, akış hızına ve Pr/Re/Gr boyutsuz sayılarına bağlıdır; kaynak belirtilmemiş tipik aralıklar kesin tasarım değeri yerine geçmez.")

        assumptions.add("Seçilen rejim: ${regime.titleTr}. ${regime.typicalRangeTr}.")
        assumptions.add("Newton soğuma yasası: Yüzey boyunca üniform sıcaklık ve sabit h = ${fmt(convectionCoefficientWPerM2K, 2)} W/(m²·K) kabulü (ışınım ayrı hesaplanmalıdır).")

        val steps = buildString {
            appendLine("1. Newton Taşınım Kanunu (${regime.titleTr}): q = h × A × ΔT")
            appendLine("   R_taşınım = 1 / (h × A) = ${fmt(rConv, 5)} K/W (R'' = ${fmt(rUnit, 4)} m²·K/W)")
            appendLine("   q = ${fmt(convectionCoefficientWPerM2K, 2)} W/(m²·K) × ${fmt(areaM2, 4)} m² × ${fmt(deltaTCelsius, 2)} °C")
            appendLine("   Isı Taşınım Hızı: q = ${fmt(qWatts, 2)} W (${fmt(qKw, 4)} kW) | q'' = ${fmt(qFlux, 2)} W/m²")
            appendLine("   Saatlik Isı Transferi: ${fmt(qKcalH, 2)} kcal/h")
        }

        return HeatTransferResult(
            transferType = "Newton Taşınım (${regime.titleTr})",
            heatRateWatts = qWatts,
            heatRateKiloWatts = qKw,
            heatRateKcalPerHour = qKcalH,
            formulaSteps = steps,
            heatFluxWPerM2 = qFlux,
            thermalResistanceKPerW = rConv,
            unitThermalResistanceM2KPerW = rUnit,
            overallUValueWPerM2K = convectionCoefficientWPerM2K,
            regime = regime,
            isValid = true,
            warnings = warnings,
            assumptions = assumptions
        )
    }

    // 5. Işınım ile Isı Transferi (Stefan-Boltzmann): q = ε × σ × A × (T_s⁴ - T_ortam⁴)
    fun calculateRadiation(
        emissivity: Double,
        areaM2: Double,
        surfaceTempValue: Double,
        surroundingsTempValue: Double,
        tempUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
        surfaceSummary: String = "Kullanıcı tanımlı yayıcı yüzey"
    ): RadiationResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        val assumptions = mutableListOf<String>()

        if (!isFiniteValue(emissivity) || emissivity <= 0.0 || emissivity > 1.0) {
            errors.add("Emisivite (ε) 0'dan büyük ve en fazla 1.0 olmalıdır (0 < ε ≤ 1).")
        }
        if (!isFinitePositive(areaM2)) {
            errors.add("Yüzey alanı (A) sıfırdan büyük geçerli bir sayı olmalıdır.")
        }
        val tsK = toKelvin(surfaceTempValue, tempUnit)
        if (tsK == null) {
            errors.add("Yüzey sıcaklığı (T_s) mutlak sıfırın (0 K / -273.15 °C) altında olamaz ve geçerli sayı olmalıdır.")
        }
        val tSurrK = toKelvin(surroundingsTempValue, tempUnit)
        if (tSurrK == null) {
            errors.add("Ortam sıcaklığı (T_ortam) mutlak sıfırın (0 K / -273.15 °C) altında olamaz ve geçerli sayı olmalıdır.")
        }

        if (errors.isNotEmpty() || tsK == null || tSurrK == null) {
            return RadiationResult(
                isValid = false,
                validationErrors = errors,
                formulaSteps = errors.joinToString("\n") { "• $it" }
            )
        }

        val ts4 = tsK.pow(4)
        val tSurr4 = tSurrK.pow(4)
        val qWatts = emissivity * STEFAN_BOLTZMANN_SIGMA * areaM2 * (ts4 - tSurr4)
        val qKw = qWatts / 1000.0
        val qKcalH = qWatts * WATTS_TO_KCAL_PER_HOUR
        val qFlux = qWatts / areaM2
        val hRad = emissivity * STEFAN_BOLTZMANN_SIGMA * (tsK + tSurrK) * (tsK * tsK + tSurrK * tSurrK)
        val rRad = if (hRad > 0.0) 1.0 / (hRad * areaM2) else null

        if (tsK == 0.0 && tSurrK == 0.0) {
            warnings.add("Her iki sıcaklık 0 K olduğu için ışınım ısı transferi 0 W ve doğrusallaştırılmış ışınım direnci tanımsızdır.")
        }
        if (emissivity == 1.0) {
            warnings.add("ε = 1.0 ideal kara cisim (blackbody) kabulüdür; gerçek mühendislik yüzeylerinde ε < 1'dir.")
        }
        if (max(tsK, tSurrK) > 1500.0) {
            warnings.add("Çok yüksek sıcaklıklarda (> 1500 K) yüzey oksidasyonu ve dalga boyu dağılımı nedeniyle emisivite ε(T) değişebilir.")
        }

        assumptions.add("Stefan-Boltzmann sabiti σ = 5.670374419×10⁻⁸ W/(m²·K⁴) ve mutlak Kelvin sıcaklıkları kullanılmıştır.")
        assumptions.add("Gri-yayıcı küçük yüzeyin büyük bir çevre içinde ışınım yaptığı varsayılmıştır (görüş faktörü F₁₂ = 1.0, sabit ε = ${fmt(emissivity, 3)}; $surfaceSummary).")

        val steps = buildString {
            appendLine("1. Mutlak Sıcaklık Dönüşümü:")
            appendLine("   T_yüzey = ${fmt(tsK, 2)} K (${fmt(tsK - 273.15, 2)} °C)")
            appendLine("   T_ortam = ${fmt(tSurrK, 2)} K (${fmt(tSurrK - 273.15, 2)} °C)")
            appendLine("2. Stefan-Boltzmann Denklemi: q_ışınım = ε × σ × A × (T_s⁴ - T_ortam⁴)")
            appendLine("   q_ışınım = ${fmt(emissivity, 3)} × 5.6704×10⁻⁸ × ${fmt(areaM2, 4)} × (${fmt(tsK, 2)}⁴ - ${fmt(tSurrK, 2)}⁴)")
            appendLine("   q_ışınım = ${fmt(qWatts, 2)} W (${fmt(qKw, 4)} kW, ${fmt(qFlux, 2)} W/m²)")
            appendLine("3. Doğrusallaştırılmış Işınım Katsayısı: h_rad = ${fmt(hRad, 3)} W/(m²·K)" +
                if (rRad != null) ", R_rad = ${fmt(rRad, 5)} K/W" else "")
        }

        return RadiationResult(
            emissivity = emissivity,
            areaM2 = areaM2,
            surfaceTempKelvin = tsK,
            surroundingsTempKelvin = tSurrK,
            surfaceTempCelsius = tsK - 273.15,
            surroundingsTempCelsius = tSurrK - 273.15,
            deltaTKelvin = tsK - tSurrK,
            heatRateWatts = qWatts,
            heatRateKiloWatts = qKw,
            heatRateKcalPerHour = qKcalH,
            heatFluxWPerM2 = qFlux,
            linearizedCoeffWPerM2K = hRad,
            radiationResistanceKPerW = rRad,
            formulaSteps = steps,
            isValid = true,
            warnings = warnings,
            assumptions = assumptions
        )
    }

    // 6. Birleşik Isıl Direnç, Toplam Isı Kaybı (İletim + Taşınım + Işınım) ve Gerekli Yalıtım Kalınlığı
    fun calculateTotalHeatLossAndInsulation(
        innerTempValue: Double,
        outerAmbientTempValue: Double,
        tempUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
        areaM2: Double,
        wallLayers: List<WallLayerInput>,
        innerConvectionH: Double = 10.0,
        outerConvectionH: Double = 25.0,
        includeRadiation: Boolean = true,
        outerEmissivity: Double = 0.85,
        insulationConductivityWPerMK: Double = 0.04,
        targetMaxHeatLossWatts: Double? = null,
        systemEfficiencyPercent: Double = 100.0
    ): TotalHeatLossResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        val assumptions = mutableListOf<String>()

        val tInK = toKelvin(innerTempValue, tempUnit)
        if (tInK == null) {
            errors.add("İç ortam sıcaklığı mutlak sıfırın (0 K / -273.15 °C) altında olamaz.")
        }
        val tOutK = toKelvin(outerAmbientTempValue, tempUnit)
        if (tOutK == null) {
            errors.add("Dış ortam sıcaklığı mutlak sıfırın (0 K / -273.15 °C) altında olamaz.")
        }
        if (!isFinitePositive(areaM2)) {
            errors.add("Yüzey alanı (A) sıfırdan büyük geçerli bir sayı olmalıdır.")
        }
        if (wallLayers.isEmpty()) {
            errors.add("En az bir duvar katmanı girilmelidir.")
        }
        wallLayers.forEachIndexed { idx, layer ->
            if (!isFinitePositive(layer.thermalConductivityWPerMK)) {
                errors.add("${idx + 1}. duvar katmanı (${layer.name}) k değeri sıfırdan büyük olmalıdır.")
            }
            if (!isFinitePositive(layer.thicknessMeters)) {
                errors.add("${idx + 1}. duvar katmanı (${layer.name}) kalınlığı sıfırdan büyük olmalıdır.")
            }
        }
        if (!isFinitePositive(innerConvectionH)) {
            errors.add("İç taşınım katsayısı (h_iç) sıfırdan büyük olmalıdır.")
        }
        if (!isFinitePositive(outerConvectionH)) {
            errors.add("Dış taşınım katsayısı (h_dış) sıfırdan büyük olmalıdır.")
        }
        if (includeRadiation && (!isFiniteValue(outerEmissivity) || outerEmissivity <= 0.0 || outerEmissivity > 1.0)) {
            errors.add("Dış yüzey emisivitesi (ε) 0'dan büyük ve en fazla 1.0 olmalıdır.")
        }
        if (!isFinitePositive(insulationConductivityWPerMK)) {
            errors.add("Yalıtım malzemesi ısıl iletkenliği (k_yalıtım) sıfırdan büyük olmalıdır.")
        }
        if (targetMaxHeatLossWatts != null && !isFinitePositive(targetMaxHeatLossWatts)) {
            errors.add("Hedef maksimum ısı kaybı sıfırdan büyük olmalıdır.")
        }
        if (!isFinitePositive(systemEfficiencyPercent) || systemEfficiencyPercent > 100.0) {
            errors.add("Isıtma/soğutma ekipman verimi %0'dan büyük ve en fazla %100 olmalıdır.")
        }

        if (errors.isNotEmpty() || tInK == null || tOutK == null) {
            return TotalHeatLossResult(
                isValid = false,
                validationErrors = errors,
                formulaSteps = errors.joinToString("\n") { "• $it" }
            )
        }

        val rIn = 1.0 / (innerConvectionH * areaM2)
        val rLayers = wallLayers.map { it.thicknessMeters / (it.thermalConductivityWPerMK * areaM2) }
        val rCond = rLayers.sum()
        val rInternal = rIn + rCond
        val rOutConv = 1.0 / (outerConvectionH * areaM2)

        fun solveOuterSurfaceKelvin(rInternalCurrent: Double): Double {
            if (!includeRadiation) {
                val qNoRad = (tInK - tOutK) / (rInternalCurrent + rOutConv)
                return tOutK + qNoRad * rOutConv
            }
            if (abs(tInK - tOutK) < 1e-12) return tOutK
            var low = min(tInK, tOutK)
            var high = max(tInK, tOutK)
            repeat(80) {
                val mid = 0.5 * (low + high)
                val qIn = (tInK - mid) / rInternalCurrent
                val qOut = outerConvectionH * areaM2 * (mid - tOutK) +
                    outerEmissivity * STEFAN_BOLTZMANN_SIGMA * areaM2 * (mid.pow(4) - tOutK.pow(4))
                val residual = qIn - qOut
                // residual is strictly decreasing with mid
                if (residual > 0.0) low = mid else high = mid
            }
            return 0.5 * (low + high)
        }

        val tsOutK = solveOuterSurfaceKelvin(rInternal)
        val qTotalWatts = (tInK - tsOutK) / rInternal
        val qOuterConvWatts = outerConvectionH * areaM2 * (tsOutK - tOutK)
        val qOuterRadWatts = if (includeRadiation) {
            outerEmissivity * STEFAN_BOLTZMANN_SIGMA * areaM2 * (tsOutK.pow(4) - tOutK.pow(4))
        } else {
            0.0
        }
        val hRad = if (includeRadiation) {
            outerEmissivity * STEFAN_BOLTZMANN_SIGMA * (tsOutK + tOutK) * (tsOutK * tsOutK + tOutK * tOutK)
        } else {
            0.0
        }
        val rRad: Double? = if (includeRadiation && hRad > 0.0) 1.0 / (hRad * areaM2) else null
        val rExt = if (rRad != null) 1.0 / ((1.0 / rOutConv) + (1.0 / rRad)) else rOutConv
        val rTotal = rInternal + rExt
        val rUnit = rTotal * areaM2
        val uValue = 1.0 / rUnit

        val qKw = qTotalWatts / 1000.0
        val qKcalH = qTotalWatts * WATTS_TO_KCAL_PER_HOUR
        val qFlux = qTotalWatts / areaM2
        val reqPowerKw = abs(qKw) / (systemEfficiencyPercent / 100.0)
        val isCooling = qTotalWatts < 0.0

        var runningTempC = (tInK - 273.15) - qTotalWatts * rIn
        val breakdowns = wallLayers.mapIndexed { idx, layer ->
            val rLayer = rLayers[idx]
            val dtLayer = qTotalWatts * rLayer
            val hotC = runningTempC
            val coldC = runningTempC - dtLayer
            runningTempC = coldC
            WallLayerBreakdown(
                name = layer.name,
                thicknessMeters = layer.thicknessMeters,
                thermalConductivityWPerMK = layer.thermalConductivityWPerMK,
                resistanceKPerW = rLayer,
                unitResistanceM2KPerW = rLayer * areaM2,
                resistanceSharePercent = if (rTotal > 0.0) (rLayer / rTotal) * 100.0 else 0.0,
                tempDropCelsius = dtLayer,
                hotSideTempCelsius = hotC,
                coldSideTempCelsius = coldC
            )
        }

        // Gerekli yalıtım kalınlığı hesabı (eğer hedef maksimum ısı kaybı tanımlıysa)
        var reqInsM: Double? = null
        var reqInsMm: Double? = null
        var qWithReqInsW: Double? = null
        var reductionPct: Double? = null

        if (targetMaxHeatLossWatts != null) {
            val absLoss = abs(qTotalWatts)
            if (absLoss <= targetMaxHeatLossWatts || abs(tInK - tOutK) < 1e-12) {
                reqInsM = 0.0
                reqInsMm = 0.0
                qWithReqInsW = qTotalWatts
                reductionPct = 0.0
            } else {
                val sign = if (tInK >= tOutK) 1.0 else -1.0
                val signedTargetQ = sign * targetMaxHeatLossWatts
                // Dış yüzeyde signedTargetQ aktaracak hedef yüzey sıcaklığı T_s_hedef bulunur
                val tsTargetK = if (!includeRadiation) {
                    tOutK + signedTargetQ * rOutConv
                } else {
                    var low = min(tInK, tOutK)
                    var high = max(tInK, tOutK)
                    repeat(80) {
                        val mid = 0.5 * (low + high)
                        val qOut = outerConvectionH * areaM2 * (mid - tOutK) +
                            outerEmissivity * STEFAN_BOLTZMANN_SIGMA * areaM2 * (mid.pow(4) - tOutK.pow(4))
                        if (sign > 0.0) {
                            if (qOut < signedTargetQ) low = mid else high = mid
                        } else {
                            if (qOut < signedTargetQ) low = mid else high = mid
                        }
                    }
                    0.5 * (low + high)
                }
                val rInternalReq = (tInK - tsTargetK) / signedTargetQ
                val rInsNeeded = max(0.0, rInternalReq - rInternal)
                val thicknessM = insulationConductivityWPerMK * areaM2 * rInsNeeded
                reqInsM = thicknessM
                reqInsMm = thicknessM * 1000.0
                val tsVerifyK = solveOuterSurfaceKelvin(rInternal + rInsNeeded)
                val qVerifyW = (tInK - tsVerifyK) / (rInternal + rInsNeeded)
                qWithReqInsW = qVerifyW
                reductionPct = if (absLoss > 0.0) ((absLoss - abs(qVerifyW)) / absLoss) * 100.0 else 0.0
            }
        }

        // Yalıtım kalınlığının etkisini göstermek için standart kalınlık karşılaştırmaları (25 mm, 50 mm, 100 mm)
        val comparisonThicknessesMm = listOf(25.0, 50.0, 100.0)
        val comparisons = comparisonThicknessesMm.map { thickMm ->
            val rInsAdd = (thickMm / 1000.0) / (insulationConductivityWPerMK * areaM2)
            val tsCompK = solveOuterSurfaceKelvin(rInternal + rInsAdd)
            val qCompW = (tInK - tsCompK) / (rInternal + rInsAdd)
            val redPct = if (abs(qTotalWatts) > 1e-12) ((abs(qTotalWatts) - abs(qCompW)) / abs(qTotalWatts)) * 100.0 else 0.0
            InsulationThicknessComparison(
                thicknessMm = thickMm,
                heatLossWatts = qCompW,
                heatLossKiloWatts = qCompW / 1000.0,
                reductionPercent = redPct
            )
        }

        if (reqInsMm != null && reqInsMm > 500.0) {
            warnings.add("Hesaplanan yalıtım kalınlığı (${fmt(reqInsMm, 1)} mm) 500 mm'yi aşıyor; hedef ısı kaybını veya daha düşük k'lı yalıtımı değerlendiriniz.")
        }
        if (systemEfficiencyPercent == 100.0) {
            warnings.add("Ekipman verimi %100 alındı; gerçek ısıtıcı/soğutucu seçiminde yanma/eşanjör verimi ve emniyet payı uygulanmalıdır.")
        }
        warnings.add("Ön tasarım analizidir; ısıl köprüler, nem difüzyonu, geçici rejim ve sızdırmazlık kayıpları ayrı kontrol edilmelidir.")

        assumptions.add("Seri-paralel ısıl direnç ağı: İç taşınım (h_iç = ${fmt(innerConvectionH, 1)}) + ${wallLayers.size} katmanlı seri iletim + paralel dış taşınım (h_dış = ${fmt(outerConvectionH, 1)})" +
            if (includeRadiation) " ve dış ışınım (ε = ${fmt(outerEmissivity, 2)}, σ = 5.6704×10⁻⁸)." else " (dış ışınım hariç).")
        assumptions.add("Sabit malzeme özellikleri (k, h, ε) ve çevre sıcaklığına eşit ortalama dış ışınım ortam sıcaklığı kabul edilmiştir.")

        val steps = buildString {
            appendLine("1. İç ve Katman Dirençleri (A = ${fmt(areaM2, 3)} m²):")
            appendLine("   R_iç = ${fmt(rIn, 5)} K/W, R_iletim = ${fmt(rCond, 5)} K/W")
            appendLine("2. Dış Yüzey Dengesi: T_yüzey,dış = ${fmt(tsOutK - 273.15, 2)} °C (${fmt(tsOutK, 2)} K)")
            appendLine("   R_dış,taşınım = ${fmt(rOutConv, 5)} K/W" +
                if (rRad != null) ", R_ışınım = ${fmt(rRad, 5)} K/W (paralel R_dış = ${fmt(rExt, 5)} K/W)" else "")
            appendLine("3. Toplam Direnç ve Isı Kaybı: R_top = ${fmt(rTotal, 5)} K/W, U = ${fmt(uValue, 4)} W/(m²·K)")
            appendLine("   q_toplam = ${fmt(qTotalWatts, 2)} W (${fmt(qKw, 4)} kW) [Dış Taşınım: ${fmt(qOuterConvWatts, 1)} W, Dış Işınım: ${fmt(qOuterRadWatts, 1)} W]")
            appendLine("4. Gerekli ${if (isCooling) "Soğutma" else "Isıtma"} Gücü (%${fmt(systemEfficiencyPercent, 1)} verim): ${fmt(reqPowerKw, 4)} kW")
            if (reqInsMm != null && qWithReqInsW != null) {
                appendLine("5. Hedef (${fmt(targetMaxHeatLossWatts ?: 0.0, 1)} W) İçin Gerekli Yalıtım (k=${fmt(insulationConductivityWPerMK, 3)}): ${fmt(reqInsMm, 2)} mm → Kalan Kayıp: ${fmt(qWithReqInsW, 2)} W")
            }
        }

        val matSummary = wallLayers.joinToString(" + ") { "${it.name} (${fmt(it.thicknessMeters * 1000.0, 1)} mm, k=${fmt(it.thermalConductivityWPerMK, 3)})" }

        return TotalHeatLossResult(
            innerTempCelsius = tInK - 273.15,
            outerAmbientTempCelsius = tOutK - 273.15,
            outerSurfaceTempCelsius = tsOutK - 273.15,
            outerSurfaceTempKelvin = tsOutK,
            areaM2 = areaM2,
            conductionResistanceKPerW = rCond,
            innerConvectionResistanceKPerW = rIn,
            outerConvectionResistanceKPerW = rOutConv,
            radiationResistanceKPerW = rRad,
            totalThermalResistanceKPerW = rTotal,
            unitThermalResistanceM2KPerW = rUnit,
            overallUValueWPerM2K = uValue,
            conductionHeatRateWatts = qTotalWatts,
            innerConvectionHeatRateWatts = qTotalWatts,
            outerConvectionHeatRateWatts = qOuterConvWatts,
            outerRadiationHeatRateWatts = qOuterRadWatts,
            totalHeatLossWatts = qTotalWatts,
            totalHeatLossKiloWatts = qKw,
            totalHeatLossKcalPerHour = qKcalH,
            heatFluxWPerM2 = qFlux,
            requiredHeatingOrCoolingPowerKw = reqPowerKw,
            isCoolingLoad = isCooling,
            requiredInsulationThicknessMeters = reqInsM,
            requiredInsulationThicknessMm = reqInsMm,
            heatLossWithRequiredInsulationWatts = qWithReqInsW,
            heatLossReductionPercent = reductionPct,
            insulationComparisons = comparisons,
            layerBreakdowns = breakdowns,
            materialSummary = matSummary,
            formulaSteps = steps,
            isValid = true,
            warnings = warnings,
            assumptions = assumptions
        )
    }
}
