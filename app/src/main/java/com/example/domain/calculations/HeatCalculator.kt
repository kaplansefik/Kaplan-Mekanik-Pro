package com.example.domain.calculations

data class HeatEnergyResult(
    val massKg: Double,
    val specificHeatJPerKgK: Double,
    val deltaTCelsius: Double,
    val heatEnergyJoules: Double,
    val heatEnergyKiloJoules: Double,
    val heatEnergyKcal: Double,
    val heatingPowerKw: Double, // Verilen sürede ısıtmak için gereken güç
    val formulaSteps: String
)

data class ThermalExpansionResult(
    val originalLengthMeters: Double,
    val expansionCoefficientPerK: Double, // α (1/K)
    val deltaTCelsius: Double,
    val deltaLengthMm: Double,
    val finalLengthMeters: Double,
    val volumetricExpansionPercent: Double,
    val formulaSteps: String
)

data class HeatTransferResult(
    val transferType: String,
    val heatRateWatts: Double,
    val heatRateKiloWatts: Double,
    val heatRateKcalPerHour: Double,
    val formulaSteps: String
)

object HeatCalculator {

    // 1. Isı Enerjisi: Q = m × c × ΔT
    fun calculateHeatEnergy(
        massKg: Double,
        specificHeatJPerKgK: Double = 4186.0, // Su için 4186 J/(kg·K)
        deltaTCelsius: Double,
        durationSeconds: Double = 3600.0 // 1 saat
    ): HeatEnergyResult {
        val m = massKg.coerceAtLeast(0.0)
        val c = specificHeatJPerKgK.coerceAtLeast(1.0)
        val dt = deltaTCelsius
        val t = durationSeconds.coerceAtLeast(1.0)

        val qJoules = m * c * dt
        val qKj = qJoules / 1000.0
        val qKcal = qJoules / 4186.8
        val powerKw = (qJoules / t) / 1000.0

        val steps = buildString {
            appendLine("1. Isı Enerjisi Formülü: Q = m × c × ΔT")
            appendLine("   Q = $m kg × $c J/(kg·K) × $dt °C = ${String.format("%.1f", qKj)} kJ")
            appendLine("   Kilokalori Karşılığı: Q = ${String.format("%.1f", qKcal)} kcal")
            appendLine("2. $t saniyede bu ısıyı vermek için gereken güç:")
            appendLine("   P = Q / t = ${String.format("%.2f", powerKw)} kW")
        }

        return HeatEnergyResult(
            massKg = m,
            specificHeatJPerKgK = c,
            deltaTCelsius = dt,
            heatEnergyJoules = qJoules,
            heatEnergyKiloJoules = qKj,
            heatEnergyKcal = qKcal,
            heatingPowerKw = powerKw,
            formulaSteps = steps
        )
    }

    // 2. Isıl Genleşme: ΔL = α × L₀ × ΔT, ΔV ≈ 3α × V₀ × ΔT
    fun calculateThermalExpansion(
        originalLengthMeters: Double,
        alphaExpansion10PowerMinus6: Double = 12.0, // Çelik için 12 x 10⁻⁶ / K
        deltaTCelsius: Double
    ): ThermalExpansionResult {
        val l0 = originalLengthMeters.coerceAtLeast(0.001)
        val alpha = alphaExpansion10PowerMinus6 * 1e-6
        val dt = deltaTCelsius

        val deltaLMeters = alpha * l0 * dt
        val deltaLMm = deltaLMeters * 1000.0
        val finalLength = l0 + deltaLMeters
        val volExpansionPct = 3.0 * alpha * dt * 100.0

        val steps = buildString {
            appendLine("1. Doğrusal Isıl Genleşme: ΔL = α × L₀ × ΔT")
            appendLine("   α = ${alphaExpansion10PowerMinus6} × 10⁻⁶ 1/K, L₀ = $l0 m, ΔT = $dt °C")
            appendLine("   ΔL = ${String.format("%.3f", deltaLMm)} mm")
            appendLine("   Yeni Toplam Boy: L = ${String.format("%.5f", finalLength)} m")
            appendLine("2. Hacimsel Isıl Genleşme (γ ≈ 3α):")
            appendLine("   ΔV/V₀ ≈ 3 × α × ΔT = %${String.format("%.3f", volExpansionPct)}")
        }

        return ThermalExpansionResult(
            originalLengthMeters = l0,
            expansionCoefficientPerK = alpha,
            deltaTCelsius = dt,
            deltaLengthMm = deltaLMm,
            finalLengthMeters = finalLength,
            volumetricExpansionPercent = volExpansionPct,
            formulaSteps = steps
        )
    }

    // 3. İletimle Isı Geçişi (Fourier): q = k × A × ΔT / L
    fun calculateConduction(
        thermalConductivityWPerMK: Double,
        areaM2: Double,
        thicknessMeters: Double,
        deltaTCelsius: Double
    ): HeatTransferResult {
        val k = thermalConductivityWPerMK.coerceAtLeast(0.001)
        val a = areaM2.coerceAtLeast(0.001)
        val l = thicknessMeters.coerceAtLeast(0.0001)
        val dt = deltaTCelsius

        val qWatts = (k * a * dt) / l
        val qKw = qWatts / 1000.0
        val qKcalH = qWatts * 0.859845

        val steps = buildString {
            appendLine("1. Fourier Isı İletim Kanunu: q = k × A × ΔT / L")
            appendLine("   q = ($k W/m·K × $a m² × $dt °C) / $l m")
            appendLine("   Isı İletim Hızı: q = ${String.format("%.1f", qWatts)} W (${String.format("%.2f", qKw)} kW)")
            appendLine("   Saatlik Isı Kaybı: ${String.format("%.1f", qKcalH)} kcal/h")
        }

        return HeatTransferResult(
            transferType = "Fourier İletim (Conduction)",
            heatRateWatts = qWatts,
            heatRateKiloWatts = qKw,
            heatRateKcalPerHour = qKcalH,
            formulaSteps = steps
        )
    }

    // 4. Taşınımla Isı Geçişi (Newton): q = h × A × ΔT
    fun calculateConvection(
        convectionCoefficientWPerM2K: Double,
        areaM2: Double,
        deltaTCelsius: Double
    ): HeatTransferResult {
        val h = convectionCoefficientWPerM2K.coerceAtLeast(0.1)
        val a = areaM2.coerceAtLeast(0.001)
        val dt = deltaTCelsius

        val qWatts = h * a * dt
        val qKw = qWatts / 1000.0
        val qKcalH = qWatts * 0.859845

        val steps = buildString {
            appendLine("1. Newton Soğuma / Taşınım Kanunu: q = h × A × ΔT")
            appendLine("   q = $h W/m²·K × $a m² × $dt °C")
            appendLine("   Isı Taşınım Hızı: q = ${String.format("%.1f", qWatts)} W (${String.format("%.2f", qKw)} kW)")
            appendLine("   Saatlik Isı Transferi: ${String.format("%.1f", qKcalH)} kcal/h")
        }

        return HeatTransferResult(
            transferType = "Newton Taşınım (Convection)",
            heatRateWatts = qWatts,
            heatRateKiloWatts = qKw,
            heatRateKcalPerHour = qKcalH,
            formulaSteps = steps
        )
    }
}
