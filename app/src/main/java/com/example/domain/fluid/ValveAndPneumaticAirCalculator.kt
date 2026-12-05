package com.example.domain.fluid

import com.example.domain.platform.EngineeringDiscipline
import com.example.domain.platform.EngineeringFormulaInfo
import com.example.domain.platform.EngineeringParameterValue
import com.example.domain.platform.EngineeringResultOrigin
import com.example.domain.platform.TechnicalStandardsRegistry
import com.example.domain.platform.UnifiedEngineeringReport
import java.util.Locale
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

// ======================================================================================
// P4: ORANSAL VALF (Kv / Cv) VE PNÖMATİK HAVA TÜKETİMİ HESAPLAMA MOTORU
// ======================================================================================

enum class ValveServiceType(val labelTr: String) {
    LIQUID("Sıvı Akışkanı (Sıkıştırılamaz)"),
    GAS("Gaz / Basınçlı Hava (Sıkıştırılabilir)")
}

enum class ValveSolveMode(val labelTr: String) {
    SOLVE_KV_CV("Gerekli Kv / Cv Bul"),
    SOLVE_FLOW("Geçen Debiyi (Q) Bul"),
    SOLVE_DELTA_P("Basınç Düşümü (ΔP) Bul"),
    CONVERT_KV_CV("Kv ↔ Cv Dönüştür")
}

enum class FluidPressureUnit(val symbol: String, val isGauge: Boolean) {
    BAR_G("bar(g)", true),
    BAR_A("bar(a)", false),
    KPA_G("kPa(g)", true),
    MPA_G("MPa(g)", true),
    PSI_G("psi(g)", true)
}

enum class FluidFlowUnit(
    val symbol: String,
    val supportsLiquid: Boolean,
    val supportsGas: Boolean
) {
    M3_H("m³/h", supportsLiquid = true, supportsGas = false),
    L_MIN("L/min", supportsLiquid = true, supportsGas = false),
    GPM("US gpm", supportsLiquid = true, supportsGas = false),
    NM3_H("Nm³/h", supportsLiquid = false, supportsGas = true),
    NL_MIN("Nl/min", supportsLiquid = false, supportsGas = true),
    SCFM("SCFM", supportsLiquid = false, supportsGas = true)
}

enum class FluidTemperatureUnit(val symbol: String) {
    CELSIUS("°C"),
    KELVIN("K"),
    FAHRENHEIT("°F")
}

enum class ValveCoefficientUnit(val symbol: String) {
    KV("Kv (m³/h)"),
    CV("Cv (US gpm)")
}

data class ValveFluidPreset(
    val id: String,
    val nameTr: String,
    val serviceType: ValveServiceType,
    val defaultTempCelsius: Double,
    val defaultDensityKgM3: Double, // Liquid: kg/m³; Gas: kg/Nm³ (at 0 °C, 1.01325 bar(a))
    val specificHeatRatioGamma: Double = 1.40,
    val sourceNoteTr: String
)

enum class GasFlowRegime(val labelTr: String) {
    SUBCRITICAL("Kritik Altı Akış (Subkritik)"),
    CHOKED_CRITICAL("Kritik / Boğulmuş Akış (Choked Sonic)")
}

data class ProportionalValveInput(
    val serviceType: ValveServiceType,
    val solveMode: ValveSolveMode,
    val presetId: String,
    val customFluidName: String = "",
    val flowValue: Double? = null,
    val flowUnit: FluidFlowUnit = FluidFlowUnit.M3_H,
    val valveCoefficientValue: Double? = null,
    val valveCoefficientUnit: ValveCoefficientUnit = ValveCoefficientUnit.KV,
    val inletPressure: Double? = null,
    val outletPressure: Double? = null,
    val pressureUnit: FluidPressureUnit = FluidPressureUnit.BAR_G,
    val temperature: Double? = 20.0,
    val temperatureUnit: FluidTemperatureUnit = FluidTemperatureUnit.CELSIUS,
    val densityKgM3: Double? = 998.2,
    val gammaRatio: Double = 1.40,
    val manufacturerXt: Double? = null // Optional IEC 60534 pressure drop ratio factor x_T in (0, 1]
)

data class ProportionalValveResult(
    val isValid: Boolean,
    val serviceType: ValveServiceType,
    val solveMode: ValveSolveMode,
    val fluidDisplayName: String,
    val primaryLabel: String,
    val primaryValue: String,
    val primaryUnit: String,
    val kv: Double? = null,
    val cv: Double? = null,
    val volumetricOrNormalFlowBase: Double? = null, // Liquid: m³/h, Gas: Nm³/h
    val flowAlt1: Double? = null, // Liquid: L/min, Gas: Nl/min
    val flowAlt2: Double? = null, // Liquid: US gpm, Gas: SCFM
    val p1AbsBar: Double? = null,
    val p2AbsBar: Double? = null,
    val deltaPBar: Double? = null,
    val temperatureKelvin: Double? = null,
    val specificGravity: Double? = null,
    val gasRegime: GasFlowRegime? = null,
    val expansionFactorY: Double? = null,
    val statusBadgeTr: String = "ÖN BOYUTLANDIRMA",
    val honestyNoticeTr: String,
    val inputs: List<EngineeringParameterValue> = emptyList(),
    val results: List<EngineeringParameterValue> = emptyList(),
    val formulas: List<EngineeringFormulaInfo> = emptyList(),
    val steps: List<String> = emptyList(),
    val assumptionsAndWarnings: List<String> = emptyList(),
    val validationErrors: List<String> = emptyList(),
    val standardReferences: List<String> = listOf("IEC_60534", "ISO_4413", "ISO_4414")
) {
    fun toUnifiedReport(): UnifiedEngineeringReport {
        return UnifiedEngineeringReport(
            title = "Oransal Valf (Kv / Cv) Boyutlandırma Raporu",
            discipline = EngineeringDiscipline.HYDRAULIC_PNEUMATIC,
            moduleKey = "hyd_valve_orifice_sizing",
            inputs = inputs,
            formulas = formulas,
            steps = steps,
            resultsWithUnits = listOf(
                EngineeringParameterValue(
                    key = "primary",
                    labelTr = primaryLabel,
                    displayValue = primaryValue,
                    unitSymbol = primaryUnit
                )
            ) + results,
            standardReferences = standardReferences.mapNotNull { TechnicalStandardsRegistry.findById(it) },
            userNotes = buildString {
                appendLine(honestyNoticeTr)
                assumptionsAndWarnings.forEach { appendLine("• $it") }
            }.trim(),
            origin = EngineeringResultOrigin.ENGINE_VERIFIED
        )
    }
}

data class PneumaticCylinderSpec(
    val id: String,
    val label: String,
    val isDoubleActing: Boolean,
    val pistonDiameterMm: Double,
    val rodDiameterMm: Double,
    val strokeMm: Double,
    val cyclesPerMinute: Double,
    val workingPressure: Double,
    val pressureUnit: FluidPressureUnit = FluidPressureUnit.BAR_G,
    val quantity: Int = 1,
    val deadVolumeAllowancePct: Double = 0.0
)

data class PneumaticCylinderBreakdown(
    val id: String,
    val label: String,
    val isDoubleActing: Boolean,
    val quantity: Int,
    val pistonDiameterMm: Double,
    val rodDiameterMm: Double,
    val strokeMm: Double,
    val cyclesPerMinute: Double,
    val workingPressureBarG: Double,
    val compressionFactorKp: Double,
    val pushAreaCm2: Double,
    val pullAreaCm2: Double,
    val geometricVolumePerCycleLiters: Double,
    val airPerCycleNl: Double,
    val singleCylinderNlPerMin: Double,
    val totalNlPerMin: Double,
    val totalNm3PerHour: Double,
    val totalNlPerHour: Double,
    val totalScfm: Double
)

data class PneumaticAirSystemResult(
    val isValid: Boolean,
    val primaryLabel: String,
    val primaryValue: String,
    val primaryUnit: String,
    val totalNetNlPerMin: Double = 0.0,
    val totalNetNlPerSec: Double = 0.0,
    val totalNetNlPerHour: Double = 0.0,
    val totalNetNm3PerHour: Double = 0.0,
    val totalNetM3PerMin: Double = 0.0,
    val totalNetScfm: Double = 0.0,
    val simultaneityFactor: Double = 1.0,
    val leakageAllowancePct: Double = 15.0,
    val safetyMarginPct: Double = 20.0,
    val compressorRequiredNlPerMin: Double = 0.0,
    val compressorRequiredNm3PerHour: Double = 0.0,
    val compressorRequiredM3PerMin: Double = 0.0,
    val compressorRequiredScfm: Double = 0.0,
    val estimatedPowerLowKw: Double = 0.0,
    val estimatedPowerHighKw: Double = 0.0,
    val breakdowns: List<PneumaticCylinderBreakdown> = emptyList(),
    val statusBadgeTr: String = "ÖN BOYUTLANDIRMA",
    val honestyNoticeTr: String = "",
    val inputs: List<EngineeringParameterValue> = emptyList(),
    val results: List<EngineeringParameterValue> = emptyList(),
    val formulas: List<EngineeringFormulaInfo> = emptyList(),
    val steps: List<String> = emptyList(),
    val assumptionsAndWarnings: List<String> = emptyList(),
    val validationErrors: List<String> = emptyList(),
    val standardReferences: List<String> = listOf("ISO_4414", "ISO_8778")
) {
    fun toUnifiedReport(): UnifiedEngineeringReport {
        return UnifiedEngineeringReport(
            title = "Pnömatik Silindir ve Kompresör Hava Tüketimi Raporu",
            discipline = EngineeringDiscipline.HYDRAULIC_PNEUMATIC,
            moduleKey = "hyd_valve_orifice_sizing",
            inputs = inputs,
            formulas = formulas,
            steps = steps,
            resultsWithUnits = listOf(
                EngineeringParameterValue(
                    key = "primary",
                    labelTr = primaryLabel,
                    displayValue = primaryValue,
                    unitSymbol = primaryUnit
                )
            ) + results,
            standardReferences = standardReferences.mapNotNull { TechnicalStandardsRegistry.findById(it) },
            userNotes = buildString {
                appendLine(honestyNoticeTr)
                assumptionsAndWarnings.forEach { appendLine("• $it") }
            }.trim(),
            origin = EngineeringResultOrigin.ENGINE_VERIFIED
        )
    }
}

object ValveAndPneumaticAirCalculator {

    const val P_ATM_BAR = 1.01325
    const val T_NORMAL_K = 273.15
    const val KV_FROM_CV = 0.865
    const val CV_FROM_KV = 1.0 / KV_FROM_CV // 1.156069364...
    const val AIR_NORMAL_DENSITY_KG_NM3 = 1.293
    const val WATER_REF_DENSITY_KG_M3 = 1000.0
    const val LITER_PER_M3 = 1000.0
    const val M3H_PER_US_GPM = 0.22712470704
    const val NM3H_PER_SCFM_NORMAL = 1.607405 // 1 SCFM (60°F, 14.696 psia) normalized to 0 °C, 1.01325 bar(a)

    val fluidPresets: List<ValveFluidPreset> = listOf(
        ValveFluidPreset(
            id = "water",
            nameTr = "Su (H₂O)",
            serviceType = ValveServiceType.LIQUID,
            defaultTempCelsius = 20.0,
            defaultDensityKgM3 = 998.2,
            sourceNoteTr = "Referans yoğunluk: 20 °C'de 998.2 kg/m³ (NIST/IAPWS)"
        ),
        ValveFluidPreset(
            id = "hyd_oil_vg46",
            nameTr = "Hidrolik Yağ (ISO VG 46)",
            serviceType = ValveServiceType.LIQUID,
            defaultTempCelsius = 40.0,
            defaultDensityKgM3 = 870.0,
            sourceNoteTr = "Tipik mineral hidrolik yağ yoğunluğu: 40 °C'de ~870 kg/m³"
        ),
        ValveFluidPreset(
            id = "glycol_30",
            nameTr = "Etilen Glikol - Su (%30)",
            serviceType = ValveServiceType.LIQUID,
            defaultTempCelsius = 20.0,
            defaultDensityKgM3 = 1045.0,
            sourceNoteTr = "20 °C için tipik %30 glikol-su karışımı yoğunluğu: ~1045 kg/m³"
        ),
        ValveFluidPreset(
            id = "custom_liquid",
            nameTr = "Özel Sıvı",
            serviceType = ValveServiceType.LIQUID,
            defaultTempCelsius = 20.0,
            defaultDensityKgM3 = 1000.0,
            sourceNoteTr = "Kullanıcı tarafından girilen yoğunluk değerine dayanır"
        ),
        ValveFluidPreset(
            id = "air",
            nameTr = "Basınçlı Hava (Kuru)",
            serviceType = ValveServiceType.GAS,
            defaultTempCelsius = 20.0,
            defaultDensityKgM3 = 1.293,
            specificHeatRatioGamma = 1.40,
            sourceNoteTr = "Normal şartlar (0 °C, 1.01325 bar(a)) ρₙ = 1.293 kg/Nm³, γ = 1.40"
        ),
        ValveFluidPreset(
            id = "nitrogen",
            nameTr = "Azot (N₂)",
            serviceType = ValveServiceType.GAS,
            defaultTempCelsius = 20.0,
            defaultDensityKgM3 = 1.250,
            specificHeatRatioGamma = 1.40,
            sourceNoteTr = "Normal şartlar ρₙ = 1.250 kg/Nm³, γ = 1.40"
        ),
        ValveFluidPreset(
            id = "oxygen",
            nameTr = "Oksijen (O₂)",
            serviceType = ValveServiceType.GAS,
            defaultTempCelsius = 20.0,
            defaultDensityKgM3 = 1.429,
            specificHeatRatioGamma = 1.40,
            sourceNoteTr = "Normal şartlar ρₙ = 1.429 kg/Nm³, γ = 1.40"
        ),
        ValveFluidPreset(
            id = "co2",
            nameTr = "Karbondioksit (CO₂)",
            serviceType = ValveServiceType.GAS,
            defaultTempCelsius = 20.0,
            defaultDensityKgM3 = 1.977,
            specificHeatRatioGamma = 1.29,
            sourceNoteTr = "Normal şartlar ρₙ = 1.977 kg/Nm³, γ = 1.29"
        ),
        ValveFluidPreset(
            id = "methane",
            nameTr = "Metan / Doğalgaz (CH₄)",
            serviceType = ValveServiceType.GAS,
            defaultTempCelsius = 20.0,
            defaultDensityKgM3 = 0.717,
            specificHeatRatioGamma = 1.31,
            sourceNoteTr = "Normal şartlar ρₙ = 0.717 kg/Nm³, γ = 1.31"
        ),
        ValveFluidPreset(
            id = "custom_gas",
            nameTr = "Özel Gaz",
            serviceType = ValveServiceType.GAS,
            defaultTempCelsius = 20.0,
            defaultDensityKgM3 = 1.293,
            specificHeatRatioGamma = 1.40,
            sourceNoteTr = "Kullanıcı tarafından girilen normal yoğunluk ρₙ değerine dayanır"
        )
    )

    fun presetById(id: String): ValveFluidPreset? = fluidPresets.firstOrNull { it.id == id }

    fun kvToCv(kv: Double): Double = kv * CV_FROM_KV

    fun cvToKv(cv: Double): Double = cv * KV_FROM_CV

    fun toAbsoluteBar(value: Double, unit: FluidPressureUnit): Double = when (unit) {
        FluidPressureUnit.BAR_G -> value + P_ATM_BAR
        FluidPressureUnit.BAR_A -> value
        FluidPressureUnit.KPA_G -> (value / 100.0) + P_ATM_BAR
        FluidPressureUnit.MPA_G -> (value * 10.0) + P_ATM_BAR
        FluidPressureUnit.PSI_G -> (value * 0.0689475729) + P_ATM_BAR
    }

    fun toGaugeBar(value: Double, unit: FluidPressureUnit): Double =
        toAbsoluteBar(value, unit) - P_ATM_BAR

    fun toKelvin(temp: Double, unit: FluidTemperatureUnit): Double = when (unit) {
        FluidTemperatureUnit.CELSIUS -> temp + 273.15
        FluidTemperatureUnit.KELVIN -> temp
        FluidTemperatureUnit.FAHRENHEIT -> (temp - 32.0) * (5.0 / 9.0) + 273.15
    }

    fun liquidFlowToM3PerHour(value: Double, unit: FluidFlowUnit): Double? = when (unit) {
        FluidFlowUnit.M3_H -> value
        FluidFlowUnit.L_MIN -> value * 60.0 / 1000.0
        FluidFlowUnit.GPM -> value * M3H_PER_US_GPM
        else -> null
    }

    fun m3PerHourToLPerMin(m3h: Double): Double = m3h * 1000.0 / 60.0
    fun m3PerHourToUsGpm(m3h: Double): Double = m3h / M3H_PER_US_GPM

    fun gasFlowToNm3PerHour(value: Double, unit: FluidFlowUnit): Double? = when (unit) {
        FluidFlowUnit.NM3_H -> value
        FluidFlowUnit.NL_MIN -> value * 60.0 / 1000.0
        FluidFlowUnit.SCFM -> value * NM3H_PER_SCFM_NORMAL
        else -> null
    }

    fun nm3PerHourToNlPerMin(nm3h: Double): Double = nm3h * 1000.0 / 60.0
    fun nm3PerHourToScfm(nm3h: Double): Double = nm3h / NM3H_PER_SCFM_NORMAL

    fun calculateProportionalValve(input: ProportionalValveInput): ProportionalValveResult {
        val preset = presetById(input.presetId)
        val fluidName = when {
            input.customFluidName.isNotBlank() -> input.customFluidName.trim()
            preset != null -> preset.nameTr
            else -> if (input.serviceType == ValveServiceType.LIQUID) "Özel Sıvı" else "Özel Gaz"
        }

        // Mode: Direct Kv <-> Cv Conversion
        if (input.solveMode == ValveSolveMode.CONVERT_KV_CV) {
            val coeff = input.valveCoefficientValue
            if (coeff == null || !coeff.isFinite() || coeff <= 0.0) {
                return invalidValveResult(
                    input = input,
                    fluidName = fluidName,
                    errors = listOf("Dönüşüm için 0'dan büyük bir Kv veya Cv akış katsayısı giriniz.")
                )
            }
            val kvVal = if (input.valveCoefficientUnit == ValveCoefficientUnit.KV) coeff else cvToKv(coeff)
            val cvVal = if (input.valveCoefficientUnit == ValveCoefficientUnit.CV) coeff else kvToCv(coeff)

            val inputParams = listOf(
                EngineeringParameterValue(
                    key = "coeff_in",
                    labelTr = if (input.valveCoefficientUnit == ValveCoefficientUnit.KV) "Girilen Kv" else "Girilen Cv",
                    numericValue = coeff,
                    displayValue = fmt(coeff, 3),
                    unitSymbol = if (input.valveCoefficientUnit == ValveCoefficientUnit.KV) "m³/h" else "US gpm"
                )
            )
            val resultParams = listOf(
                EngineeringParameterValue("kv", "Metrik Akış Katsayısı (Kv)", kvVal, fmt(kvVal, 4), "m³/h"),
                EngineeringParameterValue("cv", "Amerikan Akış Katsayısı (Cv)", cvVal, fmt(cvVal, 4), "US gpm"),
                EngineeringParameterValue("ratio_kv_cv", "Standart Oran (Kv / Cv)", KV_FROM_CV, fmt(KV_FROM_CV, 3), "-")
            )
            val formulas = listOf(
                EngineeringFormulaInfo(
                    nameTr = "Kv ↔ Cv Standart Dönüşümü",
                    equation = "Kv = 0.865 · Cv  |  Cv = Kv / 0.865 ≈ 1.1561 · Kv",
                    descriptionTr = "1 bar ΔP altında m³/h su (Kv) ile 1 psi ΔP altında US gpm su (Cv) eşdeğerliğidir.",
                    standardReferenceId = "IEC_60534"
                )
            )
            val steps = listOf(
                if (input.valveCoefficientUnit == ValveCoefficientUnit.KV) {
                    "Cv = Kv / 0.865 = ${fmt(kvVal, 4)} / 0.865 = ${fmt(cvVal, 4)} US gpm"
                } else {
                    "Kv = 0.865 · Cv = 0.865 × ${fmt(cvVal, 4)} = ${fmt(kvVal, 4)} m³/h"
                }
            )
            return ProportionalValveResult(
                isValid = true,
                serviceType = input.serviceType,
                solveMode = input.solveMode,
                fluidDisplayName = fluidName,
                primaryLabel = if (input.valveCoefficientUnit == ValveCoefficientUnit.KV) "Eşdeğer Cv Değeri" else "Eşdeğer Kv Değeri",
                primaryValue = fmt(if (input.valveCoefficientUnit == ValveCoefficientUnit.KV) cvVal else kvVal, 3),
                primaryUnit = if (input.valveCoefficientUnit == ValveCoefficientUnit.KV) "US gpm" else "m³/h",
                kv = kvVal,
                cv = cvVal,
                statusBadgeTr = "DOĞRULANMIŞ DÖNÜŞÜM",
                honestyNoticeTr = "Yalnızca katsayı birim dönüşümüdür. Valf seçimi için gerçek basınç farkı, akışkan ve üretici karakteristiği gereklidir.",
                inputs = inputParams,
                results = resultParams,
                formulas = formulas,
                steps = steps,
                assumptionsAndWarnings = listOf(
                    "Referans şartlar: Su (1000 kg/m³), Kv için ΔP = 1 bar, Cv için ΔP = 1 psi.",
                    "Üretici katalog verisi (F_L, x_T, akış eğrisi) olmadan valf gövde çapı kesinleşmez."
                )
            )
        }

        // Common pressure / temperature / density validations
        val errors = mutableListOf<String>()
        val p1Raw = input.inletPressure
        val p2Raw = input.outletPressure
        val tempRaw = input.temperature
        val rhoRaw = input.densityKgM3

        if (p1Raw == null || !p1Raw.isFinite()) errors.add("Giriş basıncı (P₁) sayısal bir değer olmalıdır.")
        if (input.solveMode != ValveSolveMode.SOLVE_DELTA_P && (p2Raw == null || !p2Raw.isFinite())) {
            errors.add("Çıkış basıncı (P₂) sayısal bir değer olmalıdır.")
        }
        if (tempRaw == null || !tempRaw.isFinite()) errors.add("Akışkan sıcaklığı (T) sayısal bir değer olmalıdır.")
        if (rhoRaw == null || !rhoRaw.isFinite() || rhoRaw <= 0.0) {
            errors.add(
                if (input.serviceType == ValveServiceType.LIQUID)
                    "Sıvı yoğunluğu (ρ) 0'dan büyük olmalıdır (kg/m³)."
                else
                    "Gaz normal yoğunluğu (ρₙ) 0'dan büyük olmalıdır (kg/Nm³)."
            )
        }

        val p1Abs = p1Raw?.let { toAbsoluteBar(it, input.pressureUnit) }
        val p2Abs = p2Raw?.let { toAbsoluteBar(it, input.pressureUnit) }
        val tempK = tempRaw?.let { toKelvin(it, input.temperatureUnit) }

        if (p1Abs != null && p1Abs <= 0.0) {
            errors.add("Giriş mutlak basıncı (P₁,abs) 0 bar(a)'dan büyük olmalıdır.")
        }
        if (input.solveMode != ValveSolveMode.SOLVE_DELTA_P) {
            if (p2Abs != null && p2Abs <= 0.0) {
                errors.add("Çıkış mutlak basıncı (P₂,abs) 0 bar(a)'dan büyük olmalıdır.")
            }
            if (p1Abs != null && p2Abs != null && p1Abs <= p2Abs) {
                errors.add("Akış yönü için giriş basıncı (P₁), çıkış basıncından (P₂) büyük olmalıdır (ΔP = P₁ - P₂ > 0).")
            }
        }
        if (tempK != null && tempK <= 0.0) {
            errors.add("Akışkan mutlak sıcaklığı 0 K (-273.15 °C) üzerinde olmalıdır.")
        }

        if (input.serviceType == ValveServiceType.GAS && input.manufacturerXt != null) {
            if (!input.manufacturerXt.isFinite() || input.manufacturerXt <= 0.0 || input.manufacturerXt > 1.0) {
                errors.add("Üretici kritik basınç düşüm oranı faktörü (x_T) 0 < x_T ≤ 1.0 aralığında olmalıdır.")
            }
        }
        if (input.serviceType == ValveServiceType.GAS && (!input.gammaRatio.isFinite() || input.gammaRatio <= 1.0 || input.gammaRatio > 1.7)) {
            errors.add("İzentropik üs (γ = cp/cv) 1.0 < γ ≤ 1.7 aralığında olmalıdır.")
        }

        // Mode-specific input checks
        var parsedFlowBase: Double? = null
        var parsedKv: Double? = null
        if (input.solveMode == ValveSolveMode.SOLVE_KV_CV || input.solveMode == ValveSolveMode.SOLVE_DELTA_P) {
            val fRaw = input.flowValue
            if (fRaw == null || !fRaw.isFinite() || fRaw <= 0.0) {
                errors.add("Debi (Q) değeri 0'dan büyük olmalıdır.")
            } else {
                parsedFlowBase = if (input.serviceType == ValveServiceType.LIQUID) {
                    liquidFlowToM3PerHour(fRaw, input.flowUnit)
                } else {
                    gasFlowToNm3PerHour(fRaw, input.flowUnit)
                }
                if (parsedFlowBase == null) {
                    errors.add("Seçilen debi birimi (${input.flowUnit.symbol}) aktif akışkan tipiyle uyumlu değildir.")
                }
            }
        }

        if (input.solveMode == ValveSolveMode.SOLVE_FLOW || input.solveMode == ValveSolveMode.SOLVE_DELTA_P) {
            val cRaw = input.valveCoefficientValue
            if (cRaw == null || !cRaw.isFinite() || cRaw <= 0.0) {
                errors.add("Valf katsayısı (Kv veya Cv) 0'dan büyük olmalıdır.")
            } else {
                parsedKv = if (input.valveCoefficientUnit == ValveCoefficientUnit.KV) cRaw else cvToKv(cRaw)
            }
        }

        if (errors.isNotEmpty()) {
            return invalidValveResult(input, fluidName, errors)
        }

        val safeP1Abs = p1Abs!!
        val safeTempK = tempK!!
        val safeRho = rhoRaw!!

        return if (input.serviceType == ValveServiceType.LIQUID) {
            calculateLiquidValve(
                input = input,
                fluidName = fluidName,
                p1Abs = safeP1Abs,
                p2Abs = p2Abs,
                tempK = safeTempK,
                rhoKgM3 = safeRho,
                flowM3hIn = parsedFlowBase,
                kvIn = parsedKv
            )
        } else {
            calculateGasValve(
                input = input,
                fluidName = fluidName,
                p1Abs = safeP1Abs,
                p2Abs = p2Abs,
                tempK = safeTempK,
                rhoNormalKgNm3 = safeRho,
                flowNm3hIn = parsedFlowBase,
                kvIn = parsedKv
            )
        }
    }

    private fun calculateLiquidValve(
        input: ProportionalValveInput,
        fluidName: String,
        p1Abs: Double,
        p2Abs: Double?,
        tempK: Double,
        rhoKgM3: Double,
        flowM3hIn: Double?,
        kvIn: Double?
    ): ProportionalValveResult {
        val gf = rhoKgM3 / WATER_REF_DENSITY_KG_M3
        val deltaPBar: Double
        val resolvedP2Abs: Double
        val kvVal: Double
        val flowM3h: Double

        when (input.solveMode) {
            ValveSolveMode.SOLVE_KV_CV -> {
                resolvedP2Abs = p2Abs!!
                deltaPBar = p1Abs - resolvedP2Abs
                flowM3h = flowM3hIn!!
                kvVal = flowM3h * sqrt(gf / deltaPBar)
            }
            ValveSolveMode.SOLVE_FLOW -> {
                resolvedP2Abs = p2Abs!!
                deltaPBar = p1Abs - resolvedP2Abs
                kvVal = kvIn!!
                flowM3h = kvVal * sqrt(deltaPBar / gf)
            }
            ValveSolveMode.SOLVE_DELTA_P -> {
                kvVal = kvIn!!
                flowM3h = flowM3hIn!!
                deltaPBar = gf * (flowM3h / kvVal).pow(2)
                resolvedP2Abs = p1Abs - deltaPBar
            }
            ValveSolveMode.CONVERT_KV_CV -> error("Handled earlier")
        }

        if (input.solveMode == ValveSolveMode.SOLVE_DELTA_P && resolvedP2Abs <= 0.0) {
            return invalidValveResult(
                input = input,
                fluidName = fluidName,
                errors = listOf(
                    "Hesaplanan basınç düşümü ΔP = ${fmt(deltaPBar, 3)} bar, giriş mutlak basıncını (${fmt(p1Abs, 3)} bar(a)) aşıyor. Bu debi için daha büyük Kv seçilmeli veya P₁ artırılmalıdır."
                )
            )
        }

        val cvVal = kvToCv(kvVal)
        val flowLMin = m3PerHourToLPerMin(flowM3h)
        val flowGpm = m3PerHourToUsGpm(flowM3h)
        val tempC = tempK - 273.15
        val suggestedNominalKvs = kvVal * 1.25

        val inputParams = buildList {
            add(EngineeringParameterValue("fluid", "Akışkan", displayValue = fluidName))
            add(EngineeringParameterValue("rho", "Yoğunluk (ρ)", rhoKgM3, fmt(rhoKgM3, 1), "kg/m³"))
            add(EngineeringParameterValue("temp", "Akışkan Sıcaklığı", tempC, fmt(tempC, 1), "°C"))
            add(EngineeringParameterValue("p1", "Giriş Basıncı (P₁)", p1Abs, "${fmt(input.inletPressure!!, 3)} ${input.pressureUnit.symbol} (${fmt(p1Abs, 3)} bar-a)", ""))
            if (input.solveMode != ValveSolveMode.SOLVE_DELTA_P) {
                add(EngineeringParameterValue("p2", "Çıkış Basıncı (P₂)", resolvedP2Abs, "${fmt(input.outletPressure!!, 3)} ${input.pressureUnit.symbol} (${fmt(resolvedP2Abs, 3)} bar-a)", ""))
            }
            if (flowM3hIn != null) {
                add(EngineeringParameterValue("q_in", "Girilen Debi (Q)", input.flowValue, fmt(input.flowValue!!, 3), input.flowUnit.symbol))
            }
            if (kvIn != null) {
                add(EngineeringParameterValue("kv_in", "Girilen Katsayı", input.valveCoefficientValue, fmt(input.valveCoefficientValue!!, 3), input.valveCoefficientUnit.symbol))
            }
        }

        val resultParams = listOf(
            EngineeringParameterValue("kv", "Akış Katsayısı (Kv)", kvVal, fmt(kvVal, 4), "m³/h"),
            EngineeringParameterValue("cv", "Akış Katsayısı (Cv)", cvVal, fmt(cvVal, 4), "US gpm"),
            EngineeringParameterValue("flow_m3h", "Hacimsel Debi (Q)", flowM3h, fmt(flowM3h, 4), "m³/h"),
            EngineeringParameterValue("flow_lmin", "Hacimsel Debi (L/min)", flowLMin, fmt(flowLMin, 2), "L/min"),
            EngineeringParameterValue("flow_gpm", "Hacimsel Debi (US gpm)", flowGpm, fmt(flowGpm, 2), "US gpm"),
            EngineeringParameterValue("dp", "Basınç Farkı (ΔP = P₁ - P₂)", deltaPBar, fmt(deltaPBar, 3), "bar"),
            EngineeringParameterValue("p2_abs", "Çıkış Mutlak Basıncı (P₂,abs)", resolvedP2Abs, fmt(resolvedP2Abs, 3), "bar(a)"),
            EngineeringParameterValue("gf", "Bağıl Yoğunluk (Gf = ρ / 1000)", gf, fmt(gf, 4), "-"),
            EngineeringParameterValue("kvs_adv", "Kontrol Aralığı İçin Tipik Kvs (~%80 açık)", suggestedNominalKvs, fmt(suggestedNominalKvs, 3), "m³/h")
        )

        val formulas = listOf(
            EngineeringFormulaInfo(
                nameTr = "Sıvı Valf Akış Katsayısı (IEC 60534-2-1)",
                equation = "Kv = Q(m³/h) · √(Gf / ΔP(bar))   |   Gf = ρ / 1000",
                descriptionTr = "Türbülanslı, kavitasyonsuz ve tek fazlı sıvı akışı için ön boyutlandırma bağıntısı.",
                standardReferenceId = "IEC_60534"
            ),
            EngineeringFormulaInfo(
                nameTr = "Kv ↔ Cv Eşdeğerliği",
                equation = "Cv = Kv / 0.865 ≈ 1.1561 · Kv",
                descriptionTr = "Metrik Kv ve ABD Cv akış katsayıları arası standart çevrim.",
                standardReferenceId = "IEC_60534"
            )
        )

        val steps = listOf(
            "1. Bağıl Yoğunluk: Gf = ρ / 1000 = ${fmt(rhoKgM3, 1)} / 1000 = ${fmt(gf, 4)}",
            "2. Basınç Farkı: ΔP = P₁,abs - P₂,abs = ${fmt(p1Abs, 3)} - ${fmt(resolvedP2Abs, 3)} = ${fmt(deltaPBar, 3)} bar",
            when (input.solveMode) {
                ValveSolveMode.SOLVE_KV_CV ->
                    "3. Gerekli Kv: Kv = ${fmt(flowM3h, 4)} · √(${fmt(gf, 4)} / ${fmt(deltaPBar, 3)}) = ${fmt(kvVal, 4)} m³/h (Cv = ${fmt(cvVal, 4)})"
                ValveSolveMode.SOLVE_FLOW ->
                    "3. Geçen Debi: Q = ${fmt(kvVal, 4)} · √(${fmt(deltaPBar, 3)} / ${fmt(gf, 4)}) = ${fmt(flowM3h, 4)} m³/h (${fmt(flowLMin, 2)} L/min)"
                ValveSolveMode.SOLVE_DELTA_P ->
                    "3. Basınç Düşümü: ΔP = ${fmt(gf, 4)} · (${fmt(flowM3h, 4)} / ${fmt(kvVal, 4)})² = ${fmt(deltaPBar, 3)} bar"
                ValveSolveMode.CONVERT_KV_CV -> ""
            },
            "4. Oransal Valf Açıklık Tavsiyesi: Nominal Kvs ≈ 1.25 × Kv_çalışma = ${fmt(suggestedNominalKvs, 3)} m³/h (tam açık %100 yerine %65–%85 kontrol bandı için)."
        )

        val warnings = mutableListOf(
            "Bu sonuç türbülanslı, kavitasyonsuz ve Newton tipi sıvı varsayımıyla elde edilen ÖN BOYUTLANDIRMA değeridir; kesin valf seçimi değildir.",
            "Kavitasyon (FL ve akışkan buhar basıncı Pv), flashing, boru redüksiyon faktörü (Fp) ve viskozite (FR) düzeltmeleri yalnızca valf üreticisi katalog verileriyle doğrulanabilir."
        )
        if (tempC >= 70.0 && input.presetId == "water") {
            warnings.add("Su sıcaklığı ${fmt(tempC, 1)} °C üzerindedir: yüksek sıcaklıkta buhar basıncı (Pv) yükseldiği için üretici katalog verisiyle kavitasyon / flashing kontrolü zorunludur.")
        }
        if (resolvedP2Abs < P_ATM_BAR) {
            warnings.add("Çıkış basıncı atmosferik basıncın altındadır (P₂,abs < 1.013 bar); kavitasyon riski yüksek olabilir.")
        }

        val (pLabel, pVal, pUnit) = when (input.solveMode) {
            ValveSolveMode.SOLVE_KV_CV -> Triple("Gerekli Kv (Cv = ${fmt(cvVal, 3)})", fmt(kvVal, 4), "m³/h")
            ValveSolveMode.SOLVE_FLOW -> Triple("Hesaplanan Sıvı Debisi", fmt(flowLMin, 2), "L/min (${fmt(flowM3h, 3)} m³/h)")
            ValveSolveMode.SOLVE_DELTA_P -> Triple("Hesaplanan Basınç Düşümü (ΔP)", fmt(deltaPBar, 3), "bar")
            ValveSolveMode.CONVERT_KV_CV -> Triple("Kv", fmt(kvVal, 4), "m³/h")
        }

        return ProportionalValveResult(
            isValid = true,
            serviceType = ValveServiceType.LIQUID,
            solveMode = input.solveMode,
            fluidDisplayName = fluidName,
            primaryLabel = pLabel,
            primaryValue = pVal,
            primaryUnit = pUnit,
            kv = kvVal,
            cv = cvVal,
            volumetricOrNormalFlowBase = flowM3h,
            flowAlt1 = flowLMin,
            flowAlt2 = flowGpm,
            p1AbsBar = p1Abs,
            p2AbsBar = resolvedP2Abs,
            deltaPBar = deltaPBar,
            temperatureKelvin = tempK,
            specificGravity = gf,
            statusBadgeTr = "ÖN BOYUTLANDIRMA (Üretici FL/Pv Gerekli)",
            honestyNoticeTr = "Kesin valf seçimi için seçilecek marka/modelin FL (basınç geri kazanım), Fp ve akış karakteristiği (lineer / eşit yüzdelik) katalog verileri gereklidir.",
            inputs = inputParams,
            results = resultParams,
            formulas = formulas,
            steps = steps,
            assumptionsAndWarnings = warnings
        )
    }

    private fun calculateGasValve(
        input: ProportionalValveInput,
        fluidName: String,
        p1Abs: Double,
        p2Abs: Double?,
        tempK: Double,
        rhoNormalKgNm3: Double,
        flowNm3hIn: Double?,
        kvIn: Double?
    ): ProportionalValveResult {
        val gg = rhoNormalKgNm3 / AIR_NORMAL_DENSITY_KG_NM3
        val manufacturerXt = input.manufacturerXt

        val resolvedP2Abs: Double
        val deltaPBar: Double
        val kvVal: Double
        val flowNm3h: Double
        val regime: GasFlowRegime
        var usedExpansionY: Double? = null

        when (input.solveMode) {
            ValveSolveMode.SOLVE_KV_CV, ValveSolveMode.SOLVE_FLOW -> {
                resolvedP2Abs = p2Abs!!
                deltaPBar = p1Abs - resolvedP2Abs
                val xRatio = deltaPBar / p1Abs

                if (manufacturerXt != null) {
                    val fGamma = input.gammaRatio / 1.40
                    val xChokedLimit = fGamma * manufacturerXt
                    val isChoked = xRatio >= xChokedLimit
                    regime = if (isChoked) GasFlowRegime.CHOKED_CRITICAL else GasFlowRegime.SUBCRITICAL
                    val xEff = min(xRatio, xChokedLimit)
                    val yFactor = 1.0 - xEff / (3.0 * fGamma * manufacturerXt)
                    usedExpansionY = yFactor
                    // IEC 60534-2-1 N9(Gg) = 457 for Q in Nm³/h (0 °C, 1.01325 bar), p1 in bar(a), T in K
                    val factorPerKv = 457.0 * p1Abs * yFactor * sqrt(xEff / (gg * tempK))
                    if (input.solveMode == ValveSolveMode.SOLVE_KV_CV) {
                        flowNm3h = flowNm3hIn!!
                        kvVal = flowNm3h / factorPerKv
                    } else {
                        kvVal = kvIn!!
                        flowNm3h = kvVal * factorPerKv
                    }
                } else {
                    // Classical VDI 2173 Compressible Gas Equations (0 °C, 1.01325 bar(a))
                    val isChoked = resolvedP2Abs <= 0.5 * p1Abs
                    regime = if (isChoked) GasFlowRegime.CHOKED_CRITICAL else GasFlowRegime.SUBCRITICAL
                    val denomSqrt = sqrt(rhoNormalKgNm3 * tempK)
                    if (input.solveMode == ValveSolveMode.SOLVE_KV_CV) {
                        flowNm3h = flowNm3hIn!!
                        kvVal = if (isChoked) {
                            (flowNm3h * denomSqrt) / (257.0 * p1Abs)
                        } else {
                            (flowNm3h * denomSqrt) / (514.0 * sqrt(deltaPBar * resolvedP2Abs))
                        }
                    } else {
                        kvVal = kvIn!!
                        flowNm3h = if (isChoked) {
                            257.0 * kvVal * p1Abs / denomSqrt
                        } else {
                            514.0 * kvVal * sqrt((deltaPBar * resolvedP2Abs) / (rhoNormalKgNm3 * tempK))
                        }
                    }
                }
            }
            ValveSolveMode.SOLVE_DELTA_P -> {
                kvVal = kvIn!!
                flowNm3h = flowNm3hIn!!
                val denomSqrt = sqrt(rhoNormalKgNm3 * tempK)
                val maxChokedFlow = 257.0 * kvVal * p1Abs / denomSqrt
                if (flowNm3h > maxChokedFlow * 1.0001) {
                    return invalidValveResult(
                        input = input,
                        fluidName = fluidName,
                        errors = listOf(
                            "İstenen normal debi (${fmt(flowNm3h, 2)} Nm³/h), bu Kv (${fmt(kvVal, 3)}) ve giriş basıncında (${fmt(p1Abs, 3)} bar(a)) ulaşılabilen maksimum boğulmuş (sonic choked) debi sınırını (${fmt(maxChokedFlow, 2)} Nm³/h) aşıyor."
                        )
                    )
                }
                // Solve quadratic from subcritical VDI 2173: (p1 - p2)*p2 = C  -> p2^2 - p1*p2 + C = 0
                val cTerm = ((flowNm3h / (514.0 * kvVal)).pow(2)) * (rhoNormalKgNm3 * tempK)
                val disc = (p1Abs * p1Abs - 4.0 * cTerm).coerceAtLeast(0.0)
                resolvedP2Abs = 0.5 * (p1Abs + sqrt(disc))
                deltaPBar = p1Abs - resolvedP2Abs
                regime = if (resolvedP2Abs <= 0.5 * p1Abs) GasFlowRegime.CHOKED_CRITICAL else GasFlowRegime.SUBCRITICAL
            }
            ValveSolveMode.CONVERT_KV_CV -> error("Handled earlier")
        }

        val cvVal = kvToCv(kvVal)
        val flowNlMin = nm3PerHourToNlPerMin(flowNm3h)
        val flowScfm = nm3PerHourToScfm(flowNm3h)
        val xRatio = deltaPBar / p1Abs
        val tempC = tempK - 273.15
        val suggestedNominalKvs = kvVal * 1.25

        val inputParams = buildList {
            add(EngineeringParameterValue("fluid", "Gaz Akışkanı", displayValue = fluidName))
            add(EngineeringParameterValue("rho_n", "Normal Yoğunluk (ρₙ)", rhoNormalKgNm3, fmt(rhoNormalKgNm3, 3), "kg/Nm³"))
            add(EngineeringParameterValue("temp", "Gaz Sıcaklığı (T₁)", tempC, "${fmt(tempC, 1)} °C (${fmt(tempK, 2)} K)", ""))
            add(EngineeringParameterValue("p1", "Giriş Basıncı (P₁)", p1Abs, "${fmt(input.inletPressure!!, 3)} ${input.pressureUnit.symbol} (${fmt(p1Abs, 3)} bar-a)", ""))
            if (input.solveMode != ValveSolveMode.SOLVE_DELTA_P) {
                add(EngineeringParameterValue("p2", "Çıkış Basıncı (P₂)", resolvedP2Abs, "${fmt(input.outletPressure!!, 3)} ${input.pressureUnit.symbol} (${fmt(resolvedP2Abs, 3)} bar-a)", ""))
            }
            if (flowNm3hIn != null) {
                add(EngineeringParameterValue("q_in", "Girilen Normal Debi (Qn)", input.flowValue, fmt(input.flowValue!!, 2), input.flowUnit.symbol))
            }
            if (kvIn != null) {
                add(EngineeringParameterValue("kv_in", "Girilen Katsayı", input.valveCoefficientValue, fmt(input.valveCoefficientValue!!, 3), input.valveCoefficientUnit.symbol))
            }
            if (manufacturerXt != null) {
                add(EngineeringParameterValue("xt_in", "Üretici x_T Faktörü", manufacturerXt, fmt(manufacturerXt, 3), "-"))
            }
        }

        val resultParams = buildList {
            add(EngineeringParameterValue("kv", "Akış Katsayısı (Kv)", kvVal, fmt(kvVal, 4), "m³/h"))
            add(EngineeringParameterValue("cv", "Akış Katsayısı (Cv)", cvVal, fmt(cvVal, 4), "US gpm"))
            add(EngineeringParameterValue("q_nm3h", "Normal Gaz Debisi (Qn)", flowNm3h, fmt(flowNm3h, 3), "Nm³/h"))
            add(EngineeringParameterValue("q_nlmin", "Normal Gaz Debisi (Nl/min)", flowNlMin, fmt(flowNlMin, 1), "Nl/min"))
            add(EngineeringParameterValue("q_scfm", "Normal Gaz Debisi (SCFM)", flowScfm, fmt(flowScfm, 2), "SCFM"))
            add(EngineeringParameterValue("regime", "Sıkıştırılabilir Akış Rejimi", displayValue = regime.labelTr))
            add(EngineeringParameterValue("x_ratio", "Basınç Düşüm Oranı (x = ΔP/P₁,abs)", xRatio, fmt(xRatio, 4), "-"))
            add(EngineeringParameterValue("dp", "Basınç Farkı (ΔP)", deltaPBar, fmt(deltaPBar, 3), "bar"))
            add(EngineeringParameterValue("gg", "Gaz Bağıl Yoğunluğu (Gg = ρₙ/1.293)", gg, fmt(gg, 4), "-"))
            if (usedExpansionY != null) {
                add(EngineeringParameterValue("y_exp", "Genleşme Faktörü (Y)", usedExpansionY, fmt(usedExpansionY, 4), "-"))
            }
            add(EngineeringParameterValue("kvs_adv", "Kontrol Aralığı İçin Tipik Kvs (~%80 açık)", suggestedNominalKvs, fmt(suggestedNominalKvs, 3), "m³/h"))
        }

        val formulas = if (manufacturerXt != null) {
            listOf(
                EngineeringFormulaInfo(
                    nameTr = "Gaz Akışı – IEC 60534-2-1 Genleşme Faktörlü Yöntem",
                    equation = "Qn = 457 · Kv · P₁,abs · Y · √(x_etkin / (Gg · T₁))  |  Y = 1 - x_etkin / (3 · Fγ · x_T)",
                    descriptionTr = "Kritik limit x_krit = Fγ · x_T (Fγ = γ / 1.40). x ≥ x_krit olduğunda akış ses hızında boğulur (Y = 2/3).",
                    standardReferenceId = "IEC_60534"
                ),
                EngineeringFormulaInfo(
                    nameTr = "Kv ↔ Cv Eşdeğerliği",
                    equation = "Cv = Kv / 0.865 ≈ 1.1561 · Kv",
                    descriptionTr = "Metrik Kv ve ABD Cv katsayıları arası standart dönüşüm.",
                    standardReferenceId = "IEC_60534"
                )
            )
        } else {
            listOf(
                EngineeringFormulaInfo(
                    nameTr = "Sıkıştırılabilir Gaz Akışı – Kritik Altı (VDI 2173: P₂,abs > 0.5·P₁,abs)",
                    equation = "Qn = 514 · Kv · √((ΔP · P₂,abs) / (ρₙ · T₁))",
                    descriptionTr = "Normal şartlar (0 °C, 1.01325 bar(a)) bazlı subkritik gaz formülü.",
                    standardReferenceId = "IEC_60534"
                ),
                EngineeringFormulaInfo(
                    nameTr = "Sıkıştırılabilir Gaz Akışı – Kritik / Boğulmuş (P₂,abs ≤ 0.5·P₁,abs)",
                    equation = "Qn = 257 · Kv · P₁,abs / √(ρₙ · T₁)",
                    descriptionTr = "P₂,abs ≤ 0.5·P₁,abs bölgesinde debi P₂ düşüşüyle artık artmaz (sonic choking).",
                    standardReferenceId = "IEC_60534"
                )
            )
        }

        val steps = buildList {
            add("1. Mutlak Basınç & Sıcaklık: P₁,abs = ${fmt(p1Abs, 3)} bar(a), P₂,abs = ${fmt(resolvedP2Abs, 3)} bar(a), ΔP = ${fmt(deltaPBar, 3)} bar, T₁ = ${fmt(tempK, 2)} K")
            add("2. Basınç Oranı & Rejim: x = ΔP / P₁,abs = ${fmt(xRatio, 4)} (P₂/P₁ = ${fmt(resolvedP2Abs / p1Abs, 4)}) → ${regime.labelTr}")
            if (manufacturerXt != null && usedExpansionY != null) {
                add("3. IEC Genleşme Faktörü: Fγ = ${fmt(input.gammaRatio / 1.40, 3)}, Y = ${fmt(usedExpansionY, 4)} (x_T = ${fmt(manufacturerXt, 3)})")
                add("4. Sonuç: Kv = ${fmt(kvVal, 4)} m³/h (Cv = ${fmt(cvVal, 4)}), Qn = ${fmt(flowNm3h, 3)} Nm³/h (${fmt(flowNlMin, 1)} Nl/min)")
            } else {
                add("3. Yöntem: VDI 2173 sıkıştırılabilir gaz akışı (ρₙ = ${fmt(rhoNormalKgNm3, 3)} kg/Nm³)")
                add("4. Sonuç: Kv = ${fmt(kvVal, 4)} m³/h (Cv = ${fmt(cvVal, 4)}), Qn = ${fmt(flowNm3h, 3)} Nm³/h (${fmt(flowNlMin, 1)} Nl/min, ${fmt(flowScfm, 2)} SCFM)")
            }
        }

        val warnings = mutableListOf(
            "Sıkıştırılabilir gaz akışı hesabıdır; gerçek vana içi basınç düşümü/gürültü/donma ve redüksiyon (Fp) kayıpları üretici katalog verisiyle doğrulanmalıdır.",
            if (manufacturerXt == null) {
                "Valf üreticisi x_T (kritik basınç oranı faktörü), Fp ve debi eğrisi girilmediği için sonuç VDI 2173 tabanlı ÖN BOYUTLANDIRMA niteliğindedir; kesin valf seçimi olarak kullanılmamalıdır."
            } else {
                "x_T = ${fmt(manufacturerXt, 3)} girilmiştir; yine de boru bağlantı faktörü Fp, sıkıştırılabilirlik faktörü Z ≈ 1.0 varsayımı ve valf üretici eğrisi olmadan kesin seçim yerine ön boyutlandırma olarak değerlendirilmelidir."
            }
        )
        if (regime == GasFlowRegime.CHOKED_CRITICAL) {
            warnings.add("KRİTİK (BOĞULMUŞ) AKIŞ BÖLGESİ: Çıkış basıncını daha fazla düşürmek debiyi artırmaz; akustik gürültü ve titreşim riski kontrol edilmelidir.")
        }

        val (pLabel, pVal, pUnit) = when (input.solveMode) {
            ValveSolveMode.SOLVE_KV_CV -> Triple("Gerekli Gaz Kv (Cv = ${fmt(cvVal, 3)})", fmt(kvVal, 4), "m³/h")
            ValveSolveMode.SOLVE_FLOW -> Triple("Hesaplanan Normal Hava/Gaz Debisi", fmt(flowNlMin, 1), "Nl/min (${fmt(flowNm3h, 2)} Nm³/h)")
            ValveSolveMode.SOLVE_DELTA_P -> Triple("Hesaplanan Basınç Düşümü (ΔP)", fmt(deltaPBar, 3), "bar")
            ValveSolveMode.CONVERT_KV_CV -> Triple("Kv", fmt(kvVal, 4), "m³/h")
        }

        return ProportionalValveResult(
            isValid = true,
            serviceType = ValveServiceType.GAS,
            solveMode = input.solveMode,
            fluidDisplayName = fluidName,
            primaryLabel = pLabel,
            primaryValue = pVal,
            primaryUnit = pUnit,
            kv = kvVal,
            cv = cvVal,
            volumetricOrNormalFlowBase = flowNm3h,
            flowAlt1 = flowNlMin,
            flowAlt2 = flowScfm,
            p1AbsBar = p1Abs,
            p2AbsBar = resolvedP2Abs,
            deltaPBar = deltaPBar,
            temperatureKelvin = tempK,
            specificGravity = gg,
            gasRegime = regime,
            expansionFactorY = usedExpansionY,
            statusBadgeTr = if (regime == GasFlowRegime.CHOKED_CRITICAL) {
                "ÖN BOYUTLANDIRMA • KRİTİK (BOĞULMUŞ) AKIŞ"
            } else {
                "ÖN BOYUTLANDIRMA • SUBKRİTİK GAZ AKIŞI"
            },
            honestyNoticeTr = if (manufacturerXt == null) {
                "Üretici x_T / Fp / debi karakteristiği olmadan kesin valf seçimi yapılamaz; bu çıktı VDI 2173 ön boyutlandırmasıdır."
            } else {
                "IEC 60534-2-1 genleşme faktörü Y uygulanmıştır; yine de Fp, Z ve üretici katalog doğrulaması olmadan kesin seçim değildir."
            },
            inputs = inputParams,
            results = resultParams,
            formulas = formulas,
            steps = steps,
            assumptionsAndWarnings = warnings
        )
    }

    private fun invalidValveResult(
        input: ProportionalValveInput,
        fluidName: String,
        errors: List<String>
    ): ProportionalValveResult = ProportionalValveResult(
        isValid = false,
        serviceType = input.serviceType,
        solveMode = input.solveMode,
        fluidDisplayName = fluidName,
        primaryLabel = "Girdi Hatası",
        primaryValue = "Geçersiz veya Eksik Girdi",
        primaryUnit = "",
        statusBadgeTr = "GEÇERSİZ GİRDİ",
        honestyNoticeTr = "Geçersiz veya eksik fiziksel parametrelerle hesaplama yapılamaz.",
        validationErrors = errors
    )

    // ==================================================================================
    // 2. PNÖMATİK SİLİNDİR & ÇOKLU HAT HAVA TÜKETİMİ / KOMPRESÖR ÖN BOYUTLANDIRMA
    // ==================================================================================

    fun calculatePneumaticAirSystem(
        cylinders: List<PneumaticCylinderSpec>,
        simultaneityFactor: Double = 1.0,
        leakageAllowancePct: Double = 15.0,
        safetyMarginPct: Double = 20.0
    ): PneumaticAirSystemResult {
        val errors = mutableListOf<String>()

        if (cylinders.isEmpty()) {
            errors.add("En az bir pnömatik silindir tanımlanmalıdır.")
        }
        if (!simultaneityFactor.isFinite() || simultaneityFactor <= 0.0 || simultaneityFactor > 1.0) {
            errors.add("Eşzamanlılık faktörü 0 < fs ≤ 1.0 aralığında olmalıdır.")
        }
        if (!leakageAllowancePct.isFinite() || leakageAllowancePct < 0.0 || leakageAllowancePct > 100.0) {
            errors.add("Hat kaçağı / kayıp payı %0 ile %100 arasında olmalıdır.")
        }
        if (!safetyMarginPct.isFinite() || safetyMarginPct < 0.0 || safetyMarginPct > 100.0) {
            errors.add("Kompresör emniyet payı %0 ile %100 arasında olmalıdır.")
        }

        val breakdowns = mutableListOf<PneumaticCylinderBreakdown>()
        cylinders.forEachIndexed { idx, cyl ->
            val tag = cyl.label.ifBlank { "Silindir #${idx + 1}" }
            if (!cyl.pistonDiameterMm.isFinite() || cyl.pistonDiameterMm <= 0.0) {
                errors.add("$tag: Piston çapı (D) 0'dan büyük olmalıdır (mm).")
            }
            if (!cyl.rodDiameterMm.isFinite() || cyl.rodDiameterMm < 0.0) {
                errors.add("$tag: Mil çapı (d) negatif olamaz (mm).")
            }
            if (cyl.isDoubleActing && cyl.pistonDiameterMm.isFinite() && cyl.rodDiameterMm.isFinite() && cyl.rodDiameterMm >= cyl.pistonDiameterMm) {
                errors.add("$tag: Çift etkili silindirde mil çapı (d), piston çapından (D) küçük olmalıdır (d < D).")
            }
            if (!cyl.strokeMm.isFinite() || cyl.strokeMm <= 0.0) {
                errors.add("$tag: Strok uzunluğu (s) 0'dan büyük olmalıdır (mm).")
            }
            if (!cyl.cyclesPerMinute.isFinite() || cyl.cyclesPerMinute <= 0.0) {
                errors.add("$tag: Çevrim sayısı (n) 0'dan büyük olmalıdır (çevrim/dk).")
            }
            if (cyl.quantity <= 0) {
                errors.add("$tag: Silindir adedi en az 1 olmalıdır.")
            }
            if (!cyl.deadVolumeAllowancePct.isFinite() || cyl.deadVolumeAllowancePct < 0.0 || cyl.deadVolumeAllowancePct > 100.0) {
                errors.add("$tag: Ölü hacim / hortum payı %0 ile %100 arasında olmalıdır.")
            }
            val pGaugeBar = toGaugeBar(cyl.workingPressure, cyl.pressureUnit)
            if (!pGaugeBar.isFinite() || pGaugeBar <= 0.0) {
                errors.add("$tag: Çalışma efektif basıncı (P) 0 bar(g)'dan büyük olmalıdır.")
            }

            if (errors.isEmpty()) {
                val D = cyl.pistonDiameterMm
                val d = cyl.rodDiameterMm
                val s = cyl.strokeMm
                val n = cyl.cyclesPerMinute
                val qty = cyl.quantity

                val pushAreaMm2 = PI * D.pow(2) / 4.0
                val pullAreaMm2 = if (cyl.isDoubleActing) PI * (D.pow(2) - d.pow(2)) / 4.0 else 0.0

                val pushAreaCm2 = pushAreaMm2 / 100.0
                val pullAreaCm2 = pullAreaMm2 / 100.0

                // 1 Liter = 1,000,000 mm³
                val pushVolL = (pushAreaMm2 * s) / 1_000_000.0
                val pullVolL = if (cyl.isDoubleActing) (pullAreaMm2 * s) / 1_000_000.0 else 0.0
                val geoVolPerCycleL = pushVolL + pullVolL

                val kp = (pGaugeBar + P_ATM_BAR) / P_ATM_BAR
                val airPerCycleNl = geoVolPerCycleL * kp * (1.0 + cyl.deadVolumeAllowancePct / 100.0)
                val singleNlMin = airPerCycleNl * n
                val totalNlMin = singleNlMin * qty
                val totalNlHour = totalNlMin * 60.0
                val totalNm3Hour = totalNlHour / 1000.0
                val totalScfm = nm3PerHourToScfm(totalNm3Hour)

                breakdowns.add(
                    PneumaticCylinderBreakdown(
                        id = cyl.id,
                        label = tag,
                        isDoubleActing = cyl.isDoubleActing,
                        quantity = qty,
                        pistonDiameterMm = D,
                        rodDiameterMm = d,
                        strokeMm = s,
                        cyclesPerMinute = n,
                        workingPressureBarG = pGaugeBar,
                        compressionFactorKp = kp,
                        pushAreaCm2 = pushAreaCm2,
                        pullAreaCm2 = pullAreaCm2,
                        geometricVolumePerCycleLiters = geoVolPerCycleL,
                        airPerCycleNl = airPerCycleNl,
                        singleCylinderNlPerMin = singleNlMin,
                        totalNlPerMin = totalNlMin,
                        totalNm3PerHour = totalNm3Hour,
                        totalNlPerHour = totalNlHour,
                        totalScfm = totalScfm
                    )
                )
            }
        }

        if (errors.isNotEmpty()) {
            return PneumaticAirSystemResult(
                isValid = false,
                primaryLabel = "Girdi Hatası",
                primaryValue = "Geçersiz veya Eksik Girdi",
                primaryUnit = "",
                statusBadgeTr = "GEÇERSİZ GİRDİ",
                honestyNoticeTr = "Lütfen tüm silindir ölçü, basınç ve çevrim değerlerini geçerli pozitif değerler olarak giriniz.",
                validationErrors = errors
            )
        }

        val totalNetNlMin = breakdowns.sumOf { it.totalNlPerMin }
        val totalNetNlSec = totalNetNlMin / 60.0
        val totalNetNlHour = totalNetNlMin * 60.0
        val totalNetNm3Hour = totalNetNlHour / 1000.0
        val totalNetM3Min = totalNetNlMin / 1000.0
        val totalNetScfm = nm3PerHourToScfm(totalNetNm3Hour)

        val compressorNlMin = totalNetNlMin *
            simultaneityFactor *
            (1.0 + leakageAllowancePct / 100.0) *
            (1.0 + safetyMarginPct / 100.0)
        val compressorNm3Hour = compressorNlMin * 0.06
        val compressorM3Min = compressorNlMin / 1000.0
        val compressorScfm = nm3PerHourToScfm(compressorNm3Hour)

        // Approximate industrial FAD power band at 7–8 bar(g): ~6.0 to 7.5 kW per m³/min
        val powerLowKw = compressorM3Min * 6.0
        val powerHighKw = compressorM3Min * 7.5

        val inputParams = buildList {
            add(EngineeringParameterValue("cyl_count", "Tanımlı Silindir Grubu", breakdowns.size.toDouble(), "${breakdowns.size} grup (${breakdowns.sumOf { it.quantity }} adet)", ""))
            breakdowns.forEach { b ->
                val typeStr = if (b.isDoubleActing) "Çift Etkili" else "Tek Etkili"
                val dimStr = if (b.isDoubleActing) "Ø${fmt(b.pistonDiameterMm, 0)}/d${fmt(b.rodDiameterMm, 0)}×${fmt(b.strokeMm, 0)} mm" else "Ø${fmt(b.pistonDiameterMm, 0)}×${fmt(b.strokeMm, 0)} mm"
                add(
                    EngineeringParameterValue(
                        key = "cyl_${b.id}",
                        labelTr = "${b.label} (${b.quantity}× $typeStr)",
                        displayValue = "$dimStr @ ${fmt(b.workingPressureBarG, 2)} bar(g), ${fmt(b.cyclesPerMinute, 1)} çev/dk",
                        unitSymbol = ""
                    )
                )
            }
            add(EngineeringParameterValue("fs", "Eşzamanlılık Faktörü", simultaneityFactor, fmt(simultaneityFactor, 2), "-"))
            add(EngineeringParameterValue("leak", "Hat Kaçağı Payı", leakageAllowancePct, fmt(leakageAllowancePct, 1), "%"))
            add(EngineeringParameterValue("safety", "Kompresör Emniyet Payı", safetyMarginPct, fmt(safetyMarginPct, 1), "%"))
        }

        val resultParams = buildList {
            add(EngineeringParameterValue("net_nl_min", "Net Hava Tüketimi (Nl/min)", totalNetNlMin, fmt(totalNetNlMin, 2), "Nl/min"))
            add(EngineeringParameterValue("net_nl_h", "Net Saatlik Tüketim (Nl/h)", totalNetNlHour, fmt(totalNetNlHour, 0), "Nl/h"))
            add(EngineeringParameterValue("net_nm3_h", "Net Saatlik Tüketim (Nm³/h)", totalNetNm3Hour, fmt(totalNetNm3Hour, 3), "Nm³/h"))
            add(EngineeringParameterValue("net_nl_s", "Net Anlık Debi (Nl/s)", totalNetNlSec, fmt(totalNetNlSec, 2), "Nl/s"))
            add(EngineeringParameterValue("net_m3_min", "Net Debi (Nm³/dk)", totalNetM3Min, fmt(totalNetM3Min, 4), "Nm³/dk"))
            add(EngineeringParameterValue("net_scfm", "Net Debi (SCFM)", totalNetScfm, fmt(totalNetScfm, 2), "SCFM"))
            add(EngineeringParameterValue("comp_nl_min", "Önerilen Kompresör Kapasitesi", compressorNlMin, fmt(compressorNlMin, 1), "Nl/min"))
            add(EngineeringParameterValue("comp_nm3_h", "Önerilen Kompresör (Nm³/h)", compressorNm3Hour, fmt(compressorNm3Hour, 2), "Nm³/h"))
            add(EngineeringParameterValue("comp_scfm", "Önerilen Kompresör (SCFM)", compressorScfm, fmt(compressorScfm, 2), "SCFM"))
            add(EngineeringParameterValue("comp_kw_band", "Tahmini Kompresör Güç Bandı (7-8 bar)", displayValue = "${fmt(powerLowKw, 2)} – ${fmt(powerHighKw, 2)}", unitSymbol = "kW"))
        }

        val formulas = listOf(
            EngineeringFormulaInfo(
                nameTr = "Silindir Geometrik Hacmi (Tek & Çift Etkili)",
                equation = "Tek Etkili: V = (π·D²/4)·s·10⁻⁶  |  Çift Etkili: V = [π·(2D²-d²)/4]·s·10⁻⁶ [L/çevrim]",
                descriptionTr = "Çift etkili silindirde 1 tam çevrim (ileri + geri strok) toplam hacmi hesaplanır.",
                standardReferenceId = "ISO_4414"
            ),
            EngineeringFormulaInfo(
                nameTr = "Serbest Hava Tüketimi (Boyle–Mariotte / ISO 8778)",
                equation = "Q_dk = V_geo · ((P_bar(g) + 1.01325) / 1.01325) · n · Adet [Nl/min]",
                descriptionTr = "1.01325 bar(a) atmosferik basınç altında Normal Litre/dakika (Nl/min) tüketim bağıntısı.",
                standardReferenceId = "ISO_8778"
            ),
            EngineeringFormulaInfo(
                nameTr = "Kompresör Ön Boyutlandırma",
                equation = "Q_komp = Q_net · fs · (1 + %kaçak/100) · (1 + %emniyet/100)",
                descriptionTr = "Eşzamanlılık, hat kaçakları ve gelecek genişleme payını içeren ön FAD debisi.",
                standardReferenceId = "ISO_4414"
            )
        )

        val steps = buildList {
            breakdowns.forEach { b ->
                val modeStr = if (b.isDoubleActing) "Çift Etkili" else "Tek Etkili"
                add("${b.label} ($modeStr, ${b.quantity} adet): V_geo = ${fmt(b.geometricVolumePerCycleLiters, 4)} L/çevrim, kp = ${fmt(b.compressionFactorKp, 3)} → ${fmt(b.totalNlPerMin, 2)} Nl/min (${fmt(b.totalNm3PerHour, 3)} Nm³/h)")
            }
            add("Toplam Net Tüketim: Q_net = ${fmt(totalNetNlMin, 2)} Nl/min = ${fmt(totalNetNm3Hour, 3)} Nm³/h = ${fmt(totalNetNlHour, 0)} Nl/h (${fmt(totalNetScfm, 2)} SCFM)")
            add("Kompresör Ön Kapasitesi: Q_komp = ${fmt(totalNetNlMin, 2)} × ${fmt(simultaneityFactor, 2)} × ${fmt(1 + leakageAllowancePct / 100.0, 2)} × ${fmt(1 + safetyMarginPct / 100.0, 2)} = ${fmt(compressorNlMin, 1)} Nl/min (${fmt(compressorNm3Hour, 2)} Nm³/h)")
        }

        val warnings = listOf(
            "Kompresör güç bandı (${fmt(powerLowKw, 2)} – ${fmt(powerHighKw, 2)} kW) yalnızca 7–8 bar(g) için tipik 6.0–7.5 kW/(m³/dk) özgül enerji katsayısıyla yapılmış ÖN TAHMİNDİR; kesin kompresör seçimi için üretici FAD eğrisi, kurutucu/filtre ΔP ve hava tankı hacmi kontrol edilmelidir.",
            "Ölü hacimler (hortum/valf bağlantı iç hacmi) istenirse silindir ölü hacim payı (%) alanından dahil edilebilir; varsayılan %0 saf silindir hacmidir.",
            "Farklı çalışma basınçlarına sahip hatlarda her basınç regülatörü sonrası basınç değeri ayrı ayrı girilmelidir."
        )

        return PneumaticAirSystemResult(
            isValid = true,
            primaryLabel = "Toplam Net Hava Tüketimi (${breakdowns.sumOf { it.quantity }} Silindir)",
            primaryValue = fmt(totalNetNlMin, 2),
            primaryUnit = "Nl/min (${fmt(totalNetNm3Hour, 3)} Nm³/h)",
            totalNetNlPerMin = totalNetNlMin,
            totalNetNlPerSec = totalNetNlSec,
            totalNetNlPerHour = totalNetNlHour,
            totalNetNm3PerHour = totalNetNm3Hour,
            totalNetM3PerMin = totalNetM3Min,
            totalNetScfm = totalNetScfm,
            simultaneityFactor = simultaneityFactor,
            leakageAllowancePct = leakageAllowancePct,
            safetyMarginPct = safetyMarginPct,
            compressorRequiredNlPerMin = compressorNlMin,
            compressorRequiredNm3PerHour = compressorNm3Hour,
            compressorRequiredM3PerMin = compressorM3Min,
            compressorRequiredScfm = compressorScfm,
            estimatedPowerLowKw = powerLowKw,
            estimatedPowerHighKw = powerHighKw,
            breakdowns = breakdowns,
            statusBadgeTr = "ÖN BOYUTLANDIRMA • ${breakdowns.sumOf { it.quantity }} SİLİNDİR",
            honestyNoticeTr = "Net silindir hava tüketimi ISO 8778 / Boyle-Mariotte yasasıyla hesaplanmıştır. Kompresör seçimi üretici FAD kataloğu ve hava tankı hesabı ile doğrulanmalıdır.",
            inputs = inputParams,
            results = resultParams,
            formulas = formulas,
            steps = steps,
            assumptionsAndWarnings = warnings
        )
    }

    private fun fmt(value: Double, decimals: Int = 2): String =
        String.format(Locale.US, "%.${decimals}f", value)
}
