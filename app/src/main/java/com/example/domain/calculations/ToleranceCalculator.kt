package com.example.domain.calculations

import com.example.data.model.FitType
import com.example.data.model.ToleranceResult
import kotlin.math.ceil
import kotlin.math.pow
import kotlin.math.roundToLong

object ToleranceCalculator {

    // Standard ISO 286 diameter steps (D_min to D_max) and their geometric mean D_geo
    private val diameterSteps = listOf(
        Pair(0.0, 3.0),
        Pair(3.0, 6.0),
        Pair(6.0, 10.0),
        Pair(10.0, 18.0),
        Pair(18.0, 30.0),
        Pair(30.0, 50.0),
        Pair(50.0, 80.0),
        Pair(80.0, 120.0),
        Pair(120.0, 180.0),
        Pair(180.0, 250.0),
        Pair(250.0, 315.0),
        Pair(315.0, 400.0),
        Pair(400.0, 500.0)
    )

    fun getGeometricMean(d: Double): Double {
        for (step in diameterSteps) {
            if (d > step.first && d <= step.second) {
                val low = if (step.first == 0.0) 1.0 else step.first
                return kotlin.math.sqrt(low * step.second)
            }
        }
        return if (d <= 0.0) 1.0 else 450.0
    }

    // Standard tolerance unit i in µm: i = 0.45 * D^(1/3) + 0.001 * D
    fun standardToleranceUnit(d: Double): Double {
        val D = getGeometricMean(d)
        return 0.45 * D.pow(1.0 / 3.0) + 0.001 * D
    }

    // IT values in µm
    fun getITGradeMicrons(grade: Int, d: Double): Double {
        val i = standardToleranceUnit(d)
        val value = when (grade) {
            1 -> 0.8 + 0.02 * d
            2 -> 1.2 + 0.04 * d
            3 -> 2.0 + 0.06 * d
            4 -> 3.0 + 0.08 * d
            5 -> 7.0 * i
            6 -> 10.0 * i
            7 -> 16.0 * i
            8 -> 25.0 * i
            9 -> 40.0 * i
            10 -> 64.0 * i
            11 -> 100.0 * i
            12 -> 160.0 * i
            13 -> 250.0 * i
            14 -> 400.0 * i
            15 -> 640.0 * i
            16 -> 1000.0 * i
            else -> 16.0 * i
        }
        return (value * 10.0).roundToLong() / 10.0
    }

    // Parse class string like "H7" or "g6" into letter and grade number
    fun parseClass(classStr: String): Pair<String, Int> {
        val trimmed = classStr.trim()
        val letter = trimmed.filter { it.isLetter() }
        val grade = trimmed.filter { it.isDigit() }.toIntOrNull() ?: 7
        return Pair(letter, grade)
    }

    // Hole deviations in µm: returns Pair(ES, EI)
    fun getHoleDeviations(holeClass: String, d: Double): Pair<Double, Double> {
        val (letter, grade) = parseClass(holeClass)
        val it = getITGradeMicrons(grade, d)
        val D = getGeometricMean(d)

        return when (letter.uppercase()) {
            "H" -> Pair(it, 0.0)
            "JS" -> Pair(it / 2.0, -it / 2.0)
            "G" -> {
                val delta = (2.5 * D.pow(0.34)).roundToLong().toDouble()
                Pair(delta + it, delta)
            }
            "F" -> {
                val delta = (5.5 * D.pow(0.41)).roundToLong().toDouble()
                Pair(delta + it, delta)
            }
            "E" -> {
                val delta = (11.0 * D.pow(0.41)).roundToLong().toDouble()
                Pair(delta + it, delta)
            }
            "D" -> {
                val delta = (16.0 * D.pow(0.44)).roundToLong().toDouble()
                Pair(delta + it, delta)
            }
            "C" -> {
                val delta = (52.0 * D.pow(0.2)).roundToLong().toDouble()
                Pair(delta + it, delta)
            }
            "K" -> {
                val ei = if (grade in 4..7) -(getITGradeMicrons(grade, d) - getITGradeMicrons(grade - 1, d)) else 0.0
                Pair(ei + it, ei)
            }
            "M" -> {
                val es = -(it * 0.3).roundToLong().toDouble()
                Pair(es, es - it)
            }
            "N" -> {
                val es = -(5.0 * D.pow(0.34)).roundToLong().toDouble()
                Pair(es, es - it)
            }
            "P" -> {
                val (esShaft, _) = getShaftDeviations("p$grade", d)
                Pair(-esShaft, -esShaft - it)
            }
            "R" -> {
                val (esShaft, _) = getShaftDeviations("r$grade", d)
                Pair(-esShaft, -esShaft - it)
            }
            "S" -> {
                val (esShaft, _) = getShaftDeviations("s$grade", d)
                Pair(-esShaft, -esShaft - it)
            }
            else -> Pair(it, 0.0)
        }
    }

    // Shaft deviations in µm: returns Pair(es, ei)
    fun getShaftDeviations(shaftClass: String, d: Double): Pair<Double, Double> {
        val (letter, grade) = parseClass(shaftClass)
        val it = getITGradeMicrons(grade, d)
        val D = getGeometricMean(d)

        return when (letter.lowercase()) {
            "h" -> Pair(0.0, -it)
            "js" -> Pair(it / 2.0, -it / 2.0)
            "g" -> {
                val es = -(2.5 * D.pow(0.34)).roundToLong().toDouble()
                Pair(es, es - it)
            }
            "f" -> {
                val es = -(5.5 * D.pow(0.41)).roundToLong().toDouble()
                Pair(es, es - it)
            }
            "e" -> {
                val es = -(11.0 * D.pow(0.41)).roundToLong().toDouble()
                Pair(es, es - it)
            }
            "d" -> {
                val es = -(16.0 * D.pow(0.44)).roundToLong().toDouble()
                Pair(es, es - it)
            }
            "c" -> {
                val es = -(52.0 * D.pow(0.2)).roundToLong().toDouble()
                Pair(es, es - it)
            }
            "k" -> {
                val ei = if (grade in 4..7) (0.6 * D.pow(1.0 / 3.0)).roundToLong().toDouble() else 0.0
                Pair(ei + it, ei)
            }
            "m" -> {
                val ei = (getITGradeMicrons(7, d) - getITGradeMicrons(6, d)).coerceAtLeast(4.0)
                Pair(ei + it, ei)
            }
            "n" -> {
                val ei = (5.0 * D.pow(0.34)).roundToLong().toDouble()
                Pair(ei + it, ei)
            }
            "p" -> {
                val ei = (it + 5.0).roundToLong().toDouble()
                Pair(ei + it, ei)
            }
            "r" -> {
                val ei = (it + 15.0).roundToLong().toDouble()
                Pair(ei + it, ei)
            }
            "s" -> {
                val ei = (it + 25.0).roundToLong().toDouble()
                Pair(ei + it, ei)
            }
            "u" -> {
                val ei = (it * 2.0).roundToLong().toDouble()
                Pair(ei + it, ei)
            }
            else -> Pair(0.0, -it)
        }
    }

    fun calculateFit(diameter: Double, holeClass: String, shaftClass: String): ToleranceResult {
        val safeDiameter = if (diameter <= 0.0) 1.0 else diameter
        val (holeEs, holeEi) = getHoleDeviations(holeClass, safeDiameter)
        val (shaftEs, shaftEi) = getShaftDeviations(shaftClass, safeDiameter)

        val holeMax = safeDiameter + (holeEs / 1000.0)
        val holeMin = safeDiameter + (holeEi / 1000.0)
        val shaftMax = safeDiameter + (shaftEs / 1000.0)
        val shaftMin = safeDiameter + (shaftEi / 1000.0)

        // Clearance = Hole - Shaft
        // Max clearance occurs when Hole is Max and Shaft is Min
        val maxClearance = holeEs - shaftEi
        // Min clearance occurs when Hole is Min and Shaft is Max
        val minClearance = holeEi - shaftEs

        val fitType = when {
            minClearance >= 0 -> FitType.CLEARANCE
            maxClearance <= 0 -> FitType.INTERFERENCE
            else -> FitType.TRANSITION
        }

        val maxInterference = if (fitType != FitType.CLEARANCE) -minClearance else null
        val minInterference = if (fitType == FitType.INTERFERENCE) -maxClearance else null

        val explanation = when (fitType) {
            FitType.CLEARANCE -> "ISO 286 standardına göre boşluklu geçmedir. Mil daima deliğin içinde serbestçe dönebilir veya eksenel olarak kayabilir. Maksimum boşluk ${maxClearance.toInt()} µm, minimum boşluk ${minClearance.toInt()} µm'dir."
            FitType.INTERFERENCE -> "ISO 286 standardına göre sıkı (pres) geçmedir. Mil ölçüsü delik ölçüsünden daima büyüktür. Montaj için pres kuvveti, ısıtarak geçirme veya soğutarak geçirme gereklidir. Maksimum sıkılık ${maxInterference?.toInt()} µm, minimum sıkılık ${minInterference?.toInt()} µm'dir."
            FitType.TRANSITION -> "ISO 286 standardına göre ara geçmedir. İmalat sapmalarına bağlı olarak parça hem hafif boşluklu hem de hafif sıkı geçebilir. Hassas merkezleme ve takozla sökülüp takılabilen montajlarda (ör. kasnak kaması, rulman kovanı) kullanılır."
        }

        return ToleranceResult(
            nominalDiameter = safeDiameter,
            holeClass = holeClass,
            shaftClass = shaftClass,
            holeEsMicrons = holeEs,
            holeEiMicrons = holeEi,
            shaftEsMicrons = shaftEs,
            shaftEiMicrons = shaftEi,
            holeMaxMm = holeMax,
            holeMinMm = holeMin,
            shaftMaxMm = shaftMax,
            shaftMinMm = shaftMin,
            fitType = fitType,
            maxClearanceMicrons = if (maxClearance >= 0) maxClearance else null,
            minClearanceMicrons = if (minClearance >= 0) minClearance else null,
            maxInterferenceMicrons = maxInterference,
            minInterferenceMicrons = minInterference,
            explanation = explanation
        )
    }
}
