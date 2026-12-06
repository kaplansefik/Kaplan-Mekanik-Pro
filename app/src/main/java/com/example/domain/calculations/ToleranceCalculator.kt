package com.example.domain.calculations

import com.example.data.model.FitType
import com.example.data.model.ToleranceResult
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

data class ParsedToleranceClass(
    val raw: String,
    val letter: String,
    val gradeCode: String,
    val gradeOrder: Int // -1 = IT01, 0 = IT0, 1..18 = IT1..IT18
)

object ToleranceCalculator {

    const val MIN_DIAMETER_EXCLUSIVE_MM = 0.0
    const val MAX_DIAMETER_INCLUSIVE_MM = 500.0

    val supportedHoleLetters = setOf("A", "B", "C", "D", "E", "F", "G", "H", "JS", "K", "M", "N", "P", "R", "S", "U")
    val supportedShaftLetters = setOf("a", "b", "c", "d", "e", "f", "g", "h", "js", "k", "m", "n", "p", "r", "s", "u")
    val supportedGradeCodes = listOf("01", "0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11", "12", "13", "14", "15", "16", "17", "18")

    // Standard ISO 286-1:2010 13 primary nominal size intervals up to 500 mm: (low, high]
    private val primarySteps = listOf(
        0.0 to 3.0,
        3.0 to 6.0,
        6.0 to 10.0,
        10.0 to 18.0,
        18.0 to 30.0,
        30.0 to 50.0,
        50.0 to 80.0,
        80.0 to 120.0,
        120.0 to 180.0,
        180.0 to 250.0,
        250.0 to 315.0,
        315.0 to 400.0,
        400.0 to 500.0
    )

    // ISO 286-1:2010 sub-intervals (24 entries) for a, b, c, r, s, u
    private val subSteps = listOf(
        0.0 to 3.0,
        3.0 to 6.0,
        6.0 to 10.0,
        10.0 to 18.0,
        18.0 to 24.0,
        24.0 to 30.0,
        30.0 to 40.0,
        40.0 to 50.0,
        50.0 to 65.0,
        65.0 to 80.0,
        80.0 to 100.0,
        100.0 to 120.0,
        120.0 to 140.0,
        140.0 to 160.0,
        160.0 to 180.0,
        180.0 to 200.0,
        200.0 to 225.0,
        225.0 to 250.0,
        250.0 to 280.0,
        280.0 to 315.0,
        315.0 to 355.0,
        355.0 to 400.0,
        400.0 to 450.0,
        450.0 to 500.0
    )

    // ISO 286-1:2010 Table 1 — Standard tolerance grades IT01, IT0, IT1..IT18 in µm (13 primary steps x 20 grades)
    private val itTableMicrons: Array<DoubleArray> = arrayOf(
        // (0, 3]
        doubleArrayOf(0.3, 0.5, 0.8, 1.2, 2.0, 3.0, 4.0, 6.0, 10.0, 14.0, 25.0, 40.0, 60.0, 100.0, 140.0, 250.0, 400.0, 600.0, 1000.0, 1400.0),
        // (3, 6]
        doubleArrayOf(0.4, 0.6, 1.0, 1.5, 2.5, 4.0, 5.0, 8.0, 12.0, 18.0, 30.0, 48.0, 75.0, 120.0, 180.0, 300.0, 480.0, 750.0, 1200.0, 1800.0),
        // (6, 10]
        doubleArrayOf(0.4, 0.6, 1.0, 1.5, 2.5, 4.0, 6.0, 9.0, 15.0, 22.0, 36.0, 58.0, 90.0, 150.0, 220.0, 360.0, 580.0, 900.0, 1500.0, 2200.0),
        // (10, 18]
        doubleArrayOf(0.5, 0.8, 1.2, 2.0, 3.0, 5.0, 8.0, 11.0, 18.0, 27.0, 43.0, 70.0, 110.0, 180.0, 270.0, 430.0, 700.0, 1100.0, 1800.0, 2700.0),
        // (18, 30]
        doubleArrayOf(0.6, 1.0, 1.5, 2.5, 4.0, 6.0, 9.0, 13.0, 21.0, 33.0, 52.0, 84.0, 130.0, 210.0, 330.0, 520.0, 840.0, 1300.0, 2100.0, 3300.0),
        // (30, 50]
        doubleArrayOf(0.6, 1.0, 1.5, 2.5, 4.0, 7.0, 11.0, 16.0, 25.0, 39.0, 62.0, 100.0, 160.0, 250.0, 390.0, 620.0, 1000.0, 1600.0, 2500.0, 3900.0),
        // (50, 80]
        doubleArrayOf(0.8, 1.2, 2.0, 3.0, 5.0, 8.0, 13.0, 19.0, 30.0, 46.0, 74.0, 120.0, 190.0, 300.0, 460.0, 740.0, 1200.0, 1900.0, 3000.0, 4600.0),
        // (80, 120]
        doubleArrayOf(1.0, 1.5, 2.5, 4.0, 6.0, 10.0, 15.0, 22.0, 35.0, 54.0, 87.0, 140.0, 220.0, 350.0, 540.0, 870.0, 1400.0, 2200.0, 3500.0, 5400.0),
        // (120, 180]
        doubleArrayOf(1.2, 2.0, 3.5, 5.0, 8.0, 12.0, 18.0, 25.0, 40.0, 63.0, 100.0, 160.0, 250.0, 400.0, 630.0, 1000.0, 1600.0, 2500.0, 4000.0, 6300.0),
        // (180, 250]
        doubleArrayOf(2.0, 3.0, 4.5, 7.0, 10.0, 14.0, 20.0, 29.0, 46.0, 72.0, 115.0, 185.0, 290.0, 460.0, 720.0, 1150.0, 1850.0, 2900.0, 4600.0, 7200.0),
        // (250, 315]
        doubleArrayOf(2.5, 4.0, 6.0, 8.0, 12.0, 16.0, 23.0, 32.0, 52.0, 81.0, 130.0, 210.0, 320.0, 520.0, 810.0, 1300.0, 2100.0, 3200.0, 5200.0, 8100.0),
        // (315, 400]
        doubleArrayOf(3.0, 5.0, 7.0, 9.0, 13.0, 18.0, 25.0, 36.0, 57.0, 89.0, 140.0, 230.0, 360.0, 570.0, 890.0, 1400.0, 2300.0, 3600.0, 5700.0, 8900.0),
        // (400, 500]
        doubleArrayOf(4.0, 6.0, 8.0, 10.0, 15.0, 20.0, 27.0, 40.0, 63.0, 97.0, 155.0, 250.0, 400.0, 630.0, 970.0, 1550.0, 2500.0, 4000.0, 6300.0, 9700.0)
    )

    // ISO 286-1:2010 Table 2 — Shaft fundamental deviations (µm), 13 primary steps
    private val shaftEsG = doubleArrayOf(-2.0, -4.0, -5.0, -6.0, -7.0, -9.0, -10.0, -12.0, -14.0, -15.0, -17.0, -18.0, -20.0)
    private val shaftEsF = doubleArrayOf(-6.0, -10.0, -13.0, -16.0, -20.0, -25.0, -30.0, -36.0, -43.0, -50.0, -56.0, -62.0, -68.0)
    private val shaftEsE = doubleArrayOf(-14.0, -20.0, -25.0, -32.0, -40.0, -50.0, -60.0, -72.0, -85.0, -100.0, -110.0, -125.0, -135.0)
    private val shaftEsD = doubleArrayOf(-20.0, -30.0, -40.0, -50.0, -65.0, -80.0, -100.0, -120.0, -145.0, -170.0, -190.0, -210.0, -230.0)

    private val shaftEiK4To7 = doubleArrayOf(0.0, 1.0, 1.0, 1.0, 2.0, 2.0, 2.0, 3.0, 3.0, 4.0, 4.0, 4.0, 5.0)
    private val shaftEiM = doubleArrayOf(2.0, 4.0, 6.0, 7.0, 8.0, 9.0, 11.0, 13.0, 15.0, 17.0, 20.0, 21.0, 23.0)
    private val shaftEiN = doubleArrayOf(4.0, 8.0, 10.0, 12.0, 15.0, 17.0, 20.0, 23.0, 27.0, 31.0, 34.0, 37.0, 40.0)
    private val shaftEiP = doubleArrayOf(6.0, 12.0, 15.0, 18.0, 22.0, 26.0, 32.0, 37.0, 43.0, 50.0, 56.0, 62.0, 68.0)

    // ISO 286-1:2010 Table 2 — Shaft fundamental deviations (µm), 24 sub-steps
    // Note: a and b are not defined for d <= 1.0 mm in ISO 286-1
    private val shaftEsA = doubleArrayOf(
        -270.0, -270.0, -280.0, -290.0, -300.0, -300.0, -310.0, -320.0,
        -340.0, -360.0, -380.0, -410.0, -460.0, -520.0, -580.0, -660.0,
        -740.0, -820.0, -920.0, -1050.0, -1200.0, -1350.0, -1500.0, -1650.0
    )
    private val shaftEsB = doubleArrayOf(
        -140.0, -140.0, -150.0, -150.0, -160.0, -160.0, -170.0, -180.0,
        -190.0, -200.0, -220.0, -240.0, -260.0, -280.0, -310.0, -340.0,
        -380.0, -420.0, -480.0, -540.0, -600.0, -680.0, -760.0, -840.0
    )
    private val shaftEsC = doubleArrayOf(
        -60.0, -70.0, -80.0, -95.0, -110.0, -110.0, -120.0, -130.0,
        -140.0, -150.0, -170.0, -180.0, -200.0, -210.0, -230.0, -240.0,
        -260.0, -280.0, -300.0, -330.0, -360.0, -400.0, -440.0, -480.0
    )
    private val shaftEiR = doubleArrayOf(
        10.0, 15.0, 19.0, 23.0, 28.0, 28.0, 34.0, 34.0,
        41.0, 43.0, 51.0, 54.0, 63.0, 65.0, 68.0, 77.0,
        80.0, 84.0, 94.0, 98.0, 108.0, 114.0, 126.0, 132.0
    )
    private val shaftEiS = doubleArrayOf(
        14.0, 19.0, 23.0, 28.0, 35.0, 35.0, 43.0, 43.0,
        53.0, 59.0, 71.0, 79.0, 92.0, 100.0, 108.0, 122.0,
        130.0, 140.0, 158.0, 170.0, 190.0, 208.0, 232.0, 252.0
    )
    private val shaftEiU = doubleArrayOf(
        18.0, 23.0, 28.0, 33.0, 41.0, 48.0, 60.0, 70.0,
        87.0, 102.0, 124.0, 144.0, 170.0, 190.0, 210.0, 236.0,
        258.0, 284.0, 315.0, 350.0, 390.0, 435.0, 490.0, 540.0
    )

    private fun isDiameterValid(d: Double): Boolean =
        !d.isNaN() && !d.isInfinite() && d > MIN_DIAMETER_EXCLUSIVE_MM && d <= MAX_DIAMETER_INCLUSIVE_MM

    private fun primaryStepIndex(d: Double): Int? {
        if (!isDiameterValid(d)) return null
        return primarySteps.indexOfFirst { (low, high) -> d > low && d <= high }.takeIf { it >= 0 }
    }

    private fun subStepIndex(d: Double): Int? {
        if (!isDiameterValid(d)) return null
        return subSteps.indexOfFirst { (low, high) -> d > low && d <= high }.takeIf { it >= 0 }
    }

    fun getDiameterStepLabel(d: Double): String? {
        val idx = primaryStepIndex(d) ?: return null
        val (low, high) = primarySteps[idx]
        val lowStr = if (low == 0.0) "0" else low.toInt().toString()
        return "($lowStr – ${high.toInt()} mm]"
    }

    fun getGeometricMean(d: Double): Double {
        val idx = primaryStepIndex(d) ?: return if (d <= 0.0) 1.0 else 450.0
        val (low, high) = primarySteps[idx]
        val effectiveLow = if (low == 0.0) 1.0 else low
        return sqrt(effectiveLow * high)
    }

    // Standard tolerance unit i in µm: i = 0.45 * D^(1/3) + 0.001 * D
    fun standardToleranceUnit(d: Double): Double {
        val bigD = getGeometricMean(d)
        return 0.45 * bigD.pow(1.0 / 3.0) + 0.001 * bigD
    }

    fun getITGradeMicrons(gradeCode: String, d: Double): Double? {
        val stepIdx = primaryStepIndex(d) ?: return null
        val colIdx = when (gradeCode) {
            "01" -> 0
            "0" -> 1
            else -> {
                val n = gradeCode.toIntOrNull() ?: return null
                if (n !in 1..18 || gradeCode != n.toString()) return null
                n + 1
            }
        }
        return itTableMicrons[stepIdx][colIdx]
    }

    // Backward-compatible Int overload (supports 0..18; throws on unsupported grades)
    fun getITGradeMicrons(grade: Int, d: Double): Double {
        require(grade in 0..18) { "Desteklenmeyen IT derecesi: IT$grade (Geçerli aralık: IT01, IT0, IT1–IT18)" }
        return getITGradeMicrons(grade.toString(), d)
            ?: throw IllegalArgumentException("Nominal çap (Ø$d mm) ISO 286 tablo aralığı (0 < d ≤ 500 mm) dışındadır.")
    }

    fun parseHoleClassStrict(classStr: String): ParsedToleranceClass? {
        val trimmed = classStr.trim()
        val match = Regex("""^([A-Z]{1,2})(01|0|[1-9]|1[0-8])$""").matchEntire(trimmed) ?: return null
        val letter = match.groupValues[1]
        val gradeCode = match.groupValues[2]
        if (letter !in supportedHoleLetters) return null
        val gradeOrder = when (gradeCode) {
            "01" -> -1
            "0" -> 0
            else -> gradeCode.toInt()
        }
        return ParsedToleranceClass(trimmed, letter, gradeCode, gradeOrder)
    }

    fun parseShaftClassStrict(classStr: String): ParsedToleranceClass? {
        val trimmed = classStr.trim()
        val match = Regex("""^([a-z]{1,2})(01|0|[1-9]|1[0-8])$""").matchEntire(trimmed) ?: return null
        val letter = match.groupValues[1]
        val gradeCode = match.groupValues[2]
        if (letter !in supportedShaftLetters) return null
        val gradeOrder = when (gradeCode) {
            "01" -> -1
            "0" -> 0
            else -> gradeCode.toInt()
        }
        return ParsedToleranceClass(trimmed, letter, gradeCode, gradeOrder)
    }

    // Legacy helper preserved for compatibility; prefers strict validation in calculateFit
    fun parseClass(classStr: String): Pair<String, Int> {
        val trimmed = classStr.trim()
        val holeParsed = parseHoleClassStrict(trimmed)
        if (holeParsed != null) return holeParsed.letter to holeParsed.gradeOrder
        val shaftParsed = parseShaftClassStrict(trimmed)
        if (shaftParsed != null) return shaftParsed.letter to shaftParsed.gradeOrder
        val letter = trimmed.filter { it.isLetter() }
        val digits = trimmed.filter { it.isDigit() }
        val grade = digits.toIntOrNull() ?: -99
        return Pair(letter, grade)
    }

    private fun deltaMicronsForGrade(gradeOrder: Int, d: Double): Double? {
        if (gradeOrder !in 3..8) return null
        val itCurr = getITGradeMicrons(gradeOrder.toString(), d) ?: return null
        val itPrev = getITGradeMicrons((gradeOrder - 1).toString(), d) ?: return null
        return itCurr - itPrev
    }

    fun tryGetHoleDeviations(holeClass: String, d: Double): Result<Pair<Double, Double>> {
        if (!isDiameterValid(d)) {
            return Result.failure(IllegalArgumentException("Nominal çap (Ø) 0 mm'den büyük ve en fazla 500 mm olmalıdır."))
        }
        val parsed = parseHoleClassStrict(holeClass)
            ?: return Result.failure(
                IllegalArgumentException(
                    "Geçersiz veya desteklenmeyen delik tolerans sınıfı: '${holeClass.trim()}'. Büyük harf delik konumu (${supportedHoleLetters.sorted().joinToString()}) ve IT01, IT0, IT1–IT18 kullanın."
                )
            )
        val pIdx = primaryStepIndex(d)!!
        val sIdx = subStepIndex(d)!!
        val it = getITGradeMicrons(parsed.gradeCode, d)
            ?: return Result.failure(IllegalArgumentException("IT${parsed.gradeCode} tablo değeri bulunamadı."))

        if ((parsed.letter == "A" || parsed.letter == "B") && d <= 1.0) {
            return Result.failure(IllegalArgumentException("ISO 286-1 standardına göre ${parsed.letter} delik tolerans konumu d ≤ 1 mm için tanımlı değildir."))
        }

        val (es, ei) = when (parsed.letter) {
            "H" -> it to 0.0
            "JS" -> (it / 2.0) to (-it / 2.0)
            "A" -> {
                val eiVal = -shaftEsA[sIdx]
                (eiVal + it) to eiVal
            }
            "B" -> {
                val eiVal = -shaftEsB[sIdx]
                (eiVal + it) to eiVal
            }
            "C" -> {
                val eiVal = -shaftEsC[sIdx]
                (eiVal + it) to eiVal
            }
            "D" -> {
                val eiVal = -shaftEsD[pIdx]
                (eiVal + it) to eiVal
            }
            "E" -> {
                val eiVal = -shaftEsE[pIdx]
                (eiVal + it) to eiVal
            }
            "F" -> {
                val eiVal = -shaftEsF[pIdx]
                (eiVal + it) to eiVal
            }
            "G" -> {
                val eiVal = -shaftEsG[pIdx]
                (eiVal + it) to eiVal
            }
            "K" -> {
                if (parsed.gradeOrder < 3) {
                    return Result.failure(IllegalArgumentException("K konumu için IT01–IT2 dereceleri ISO 286-2 kapsamında standartlaştırılmamıştır."))
                }
                val esVal = if (parsed.gradeOrder <= 8) {
                    if (pIdx == 0) 0.0 else -shaftEiK4To7[pIdx] + (deltaMicronsForGrade(parsed.gradeOrder, d) ?: 0.0)
                } else {
                    0.0
                }
                esVal to (esVal - it)
            }
            "M" -> {
                if (parsed.gradeOrder < 3) {
                    return Result.failure(IllegalArgumentException("M konumu için IT01–IT2 dereceleri ISO 286-2 kapsamında standartlaştırılmamıştır."))
                }
                val esVal = if (parsed.gradeOrder <= 8) {
                    -shaftEiM[pIdx] + (deltaMicronsForGrade(parsed.gradeOrder, d) ?: 0.0)
                } else {
                    -shaftEiM[pIdx]
                }
                esVal to (esVal - it)
            }
            "N" -> {
                if (parsed.gradeOrder < 3) {
                    return Result.failure(IllegalArgumentException("N konumu için IT01–IT2 dereceleri ISO 286-2 kapsamında standartlaştırılmamıştır."))
                }
                val esVal = if (parsed.gradeOrder <= 8) {
                    -shaftEiN[pIdx] + (deltaMicronsForGrade(parsed.gradeOrder, d) ?: 0.0)
                } else {
                    if (pIdx == 0) -shaftEiN[0] else 0.0
                }
                esVal to (esVal - it)
            }
            "P" -> {
                if (parsed.gradeOrder < 3) {
                    return Result.failure(IllegalArgumentException("P konumu için IT01–IT2 dereceleri ISO 286-2 kapsamında standartlaştırılmamıştır."))
                }
                val esVal = if (parsed.gradeOrder <= 7) {
                    -shaftEiP[pIdx] + (deltaMicronsForGrade(parsed.gradeOrder, d) ?: 0.0)
                } else {
                    -shaftEiP[pIdx]
                }
                esVal to (esVal - it)
            }
            "R" -> {
                if (parsed.gradeOrder < 3) {
                    return Result.failure(IllegalArgumentException("R konumu için IT01–IT2 dereceleri ISO 286-2 kapsamında standartlaştırılmamıştır."))
                }
                val esVal = if (parsed.gradeOrder <= 7) {
                    -shaftEiR[sIdx] + (deltaMicronsForGrade(parsed.gradeOrder, d) ?: 0.0)
                } else {
                    -shaftEiR[sIdx]
                }
                esVal to (esVal - it)
            }
            "S" -> {
                if (parsed.gradeOrder < 3) {
                    return Result.failure(IllegalArgumentException("S konumu için IT01–IT2 dereceleri ISO 286-2 kapsamında standartlaştırılmamıştır."))
                }
                val esVal = if (parsed.gradeOrder <= 7) {
                    -shaftEiS[sIdx] + (deltaMicronsForGrade(parsed.gradeOrder, d) ?: 0.0)
                } else {
                    -shaftEiS[sIdx]
                }
                esVal to (esVal - it)
            }
            "U" -> {
                if (parsed.gradeOrder < 3) {
                    return Result.failure(IllegalArgumentException("U konumu için IT01–IT2 dereceleri ISO 286-2 kapsamında standartlaştırılmamıştır."))
                }
                val esVal = if (parsed.gradeOrder <= 7) {
                    -shaftEiU[sIdx] + (deltaMicronsForGrade(parsed.gradeOrder, d) ?: 0.0)
                } else {
                    -shaftEiU[sIdx]
                }
                esVal to (esVal - it)
            }
            else -> return Result.failure(IllegalArgumentException("Desteklenmeyen delik tolerans konumu: ${parsed.letter}"))
        }

        return Result.success(es to ei)
    }

    fun tryGetShaftDeviations(shaftClass: String, d: Double): Result<Pair<Double, Double>> {
        if (!isDiameterValid(d)) {
            return Result.failure(IllegalArgumentException("Nominal çap (Ø) 0 mm'den büyük ve en fazla 500 mm olmalıdır."))
        }
        val parsed = parseShaftClassStrict(shaftClass)
            ?: return Result.failure(
                IllegalArgumentException(
                    "Geçersiz veya desteklenmeyen mil tolerans sınıfı: '${shaftClass.trim()}'. Küçük harf mil konumu (${supportedShaftLetters.sorted().joinToString()}) ve IT01, IT0, IT1–IT18 kullanın."
                )
            )
        val pIdx = primaryStepIndex(d)!!
        val sIdx = subStepIndex(d)!!
        val it = getITGradeMicrons(parsed.gradeCode, d)
            ?: return Result.failure(IllegalArgumentException("IT${parsed.gradeCode} tablo değeri bulunamadı."))

        if ((parsed.letter == "a" || parsed.letter == "b") && d <= 1.0) {
            return Result.failure(IllegalArgumentException("ISO 286-1 standardına göre ${parsed.letter} mil tolerans konumu d ≤ 1 mm için tanımlı değildir."))
        }

        val (es, ei) = when (parsed.letter) {
            "h" -> 0.0 to -it
            "js" -> (it / 2.0) to (-it / 2.0)
            "a" -> shaftEsA[sIdx] to (shaftEsA[sIdx] - it)
            "b" -> shaftEsB[sIdx] to (shaftEsB[sIdx] - it)
            "c" -> shaftEsC[sIdx] to (shaftEsC[sIdx] - it)
            "d" -> shaftEsD[pIdx] to (shaftEsD[pIdx] - it)
            "e" -> shaftEsE[pIdx] to (shaftEsE[pIdx] - it)
            "f" -> shaftEsF[pIdx] to (shaftEsF[pIdx] - it)
            "g" -> shaftEsG[pIdx] to (shaftEsG[pIdx] - it)
            "k" -> {
                val eiVal = if (parsed.gradeOrder in 4..7) shaftEiK4To7[pIdx] else 0.0
                (eiVal + it) to eiVal
            }
            "m" -> {
                val eiVal = shaftEiM[pIdx]
                (eiVal + it) to eiVal
            }
            "n" -> {
                val eiVal = shaftEiN[pIdx]
                (eiVal + it) to eiVal
            }
            "p" -> {
                val eiVal = shaftEiP[pIdx]
                (eiVal + it) to eiVal
            }
            "r" -> {
                val eiVal = shaftEiR[sIdx]
                (eiVal + it) to eiVal
            }
            "s" -> {
                val eiVal = shaftEiS[sIdx]
                (eiVal + it) to eiVal
            }
            "u" -> {
                val eiVal = shaftEiU[sIdx]
                (eiVal + it) to eiVal
            }
            else -> return Result.failure(IllegalArgumentException("Desteklenmeyen mil tolerans konumu: ${parsed.letter}"))
        }

        return Result.success(es to ei)
    }

    // Hole deviations in µm: returns Pair(ES, EI)
    fun getHoleDeviations(holeClass: String, d: Double): Pair<Double, Double> =
        tryGetHoleDeviations(holeClass, d).getOrElse { throw it }

    // Shaft deviations in µm: returns Pair(es, ei)
    fun getShaftDeviations(shaftClass: String, d: Double): Pair<Double, Double> =
        tryGetShaftDeviations(shaftClass, d).getOrElse { throw it }

    fun calculateFit(diameter: Double, holeClass: String, shaftClass: String): ToleranceResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        if (diameter.isNaN() || diameter.isInfinite() || diameter <= MIN_DIAMETER_EXCLUSIVE_MM) {
            errors.add("Nominal çap (Ø) sıfırdan büyük sonlu bir sayı olmalıdır (0 < Ø ≤ 500 mm).")
        } else if (diameter > MAX_DIAMETER_INCLUSIVE_MM) {
            errors.add("Nominal çap (Ø${fmt(diameter, 2)} mm) doğrulanan ISO 286-1/2 tablo aralığının (0 < Ø ≤ 500 mm) dışındadır.")
        }

        val parsedHole = parseHoleClassStrict(holeClass)
        if (parsedHole == null) {
            errors.add("Geçersiz veya desteklenmeyen delik tolerans sınıfı: '${holeClass.trim()}'.")
        }
        val parsedShaft = parseShaftClassStrict(shaftClass)
        if (parsedShaft == null) {
            errors.add("Geçersiz veya desteklenmeyen mil tolerans sınıfı: '${shaftClass.trim()}'.")
        }

        val holeRes = if (errors.isEmpty()) tryGetHoleDeviations(holeClass, diameter) else null
        val shaftRes = if (errors.isEmpty()) tryGetShaftDeviations(shaftClass, diameter) else null
        holeRes?.exceptionOrNull()?.message?.let { errors.add(it) }
        shaftRes?.exceptionOrNull()?.message?.let { errors.add(it) }

        if (errors.isNotEmpty() || holeRes == null || shaftRes == null || parsedHole == null || parsedShaft == null) {
            return ToleranceResult(
                nominalDiameter = 0.0,
                holeClass = holeClass.trim(),
                shaftClass = shaftClass.trim(),
                holeEsMicrons = 0.0,
                holeEiMicrons = 0.0,
                shaftEsMicrons = 0.0,
                shaftEiMicrons = 0.0,
                holeMaxMm = 0.0,
                holeMinMm = 0.0,
                shaftMaxMm = 0.0,
                shaftMinMm = 0.0,
                fitType = FitType.CLEARANCE,
                maxClearanceMicrons = null,
                minClearanceMicrons = null,
                maxInterferenceMicrons = null,
                minInterferenceMicrons = null,
                explanation = errors.joinToString("\n") { "• $it" },
                isValid = false,
                validationErrors = errors.distinct()
            )
        }

        val (holeEs, holeEi) = holeRes.getOrThrow()
        val (shaftEs, shaftEi) = shaftRes.getOrThrow()

        val holeMax = diameter + (holeEs / 1000.0)
        val holeMin = diameter + (holeEi / 1000.0)
        val shaftMax = diameter + (shaftEs / 1000.0)
        val shaftMin = diameter + (shaftEi / 1000.0)

        val holeTol = holeEs - holeEi
        val shaftTol = shaftEs - shaftEi

        // Clearance = Hole - Shaft (µm)
        val maxClearance = holeEs - shaftEi
        val minClearance = holeEi - shaftEs

        // Fit classification strictly from limit dimensions
        val fitType = when {
            minClearance >= -1e-9 -> FitType.CLEARANCE
            maxClearance <= 1e-9 -> FitType.INTERFERENCE
            else -> FitType.TRANSITION
        }

        val outMaxClearance = if (fitType != FitType.INTERFERENCE) maxOf(0.0, maxClearance) else null
        val outMinClearance = if (fitType == FitType.CLEARANCE) maxOf(0.0, minClearance) else null
        val outMaxInterference = if (fitType != FitType.CLEARANCE) maxOf(0.0, -minClearance) else null
        val outMinInterference = if (fitType == FitType.INTERFERENCE) maxOf(0.0, -maxClearance) else null

        val rangeLabel = getDiameterStepLabel(diameter).orEmpty()

        if (diameter <= 1.0 && (parsedHole.gradeOrder >= 14 || parsedShaft.gradeOrder >= 14)) {
            warnings.add("ISO 286-1 standardı IT14–IT18 derecelerini temel olarak 1 mm üzeri nominal ölçüler için tanımlar; d ≤ 1 mm için uygunluğu ayrıca doğrulayın.")
        }
        if (parsedHole.gradeOrder in 1..4 || parsedShaft.gradeOrder in 1..4 || parsedHole.gradeOrder <= 0 || parsedShaft.gradeOrder <= 0) {
            warnings.add("Çok dar kalite derecesi (IT01–IT4) seçildi; genellikle mastar, ölçme referansı veya ultra hassas taşlama içindir.")
        }
        if (parsedHole.letter != "H" && parsedShaft.letter != "h") {
            warnings.add("Ne delik 'H' ne mil 'h' konumundadır; standart Delik Esaslı (H) veya Mil Esaslı (h) geçme sistemlerinden farklı özel bir eşleştirme kullanılıyor.")
        }

        val explanation = when (fitType) {
            FitType.CLEARANCE -> "ISO 286-1/2 hesaplanan sınır ölçülerine göre boşluklu geçmedir (D_min ≥ d_max). Maksimum boşluk ${fmtMicron(outMaxClearance ?: 0.0)} µm, minimum boşluk ${fmtMicron(outMinClearance ?: 0.0)} µm'dir."
            FitType.INTERFERENCE -> "ISO 286-1/2 hesaplanan sınır ölçülerine göre sıkı (pres) geçmedir (D_max ≤ d_min). Montaj için pres veya termal geçme gerekir. Maksimum sıkılık ${fmtMicron(outMaxInterference ?: 0.0)} µm, minimum sıkılık ${fmtMicron(outMinInterference ?: 0.0)} µm'dir."
            FitType.TRANSITION -> "ISO 286-1/2 hesaplanan sınır ölçülerine göre ara geçmedir (D_min < d_max ve D_max > d_min). Parça toleranslarına bağlı olarak maksimum ${fmtMicron(outMaxClearance ?: 0.0)} µm boşluk veya maksimum ${fmtMicron(outMaxInterference ?: 0.0)} µm sıkılık oluşabilir."
        }

        return ToleranceResult(
            nominalDiameter = diameter,
            holeClass = parsedHole.raw,
            shaftClass = parsedShaft.raw,
            holeEsMicrons = holeEs,
            holeEiMicrons = holeEi,
            shaftEsMicrons = shaftEs,
            shaftEiMicrons = shaftEi,
            holeMaxMm = holeMax,
            holeMinMm = holeMin,
            shaftMaxMm = shaftMax,
            shaftMinMm = shaftMin,
            fitType = fitType,
            maxClearanceMicrons = outMaxClearance,
            minClearanceMicrons = outMinClearance,
            maxInterferenceMicrons = outMaxInterference,
            minInterferenceMicrons = outMinInterference,
            explanation = explanation,
            holeToleranceMicrons = holeTol,
            shaftToleranceMicrons = shaftTol,
            holeGradeLabel = "IT${parsedHole.gradeCode}",
            shaftGradeLabel = "IT${parsedShaft.gradeCode}",
            diameterRangeLabel = rangeLabel,
            standardReference = "ISO 286-1:2010 / ISO 286-2:2010 ($rangeLabel)",
            isValid = true,
            warnings = warnings
        )
    }

    private fun fmt(v: Double, decimals: Int = 2): String =
        String.format(Locale.US, "%.${decimals}f", v)

    private fun fmtMicron(v: Double): String {
        val rounded = kotlin.math.round(v * 10.0) / 10.0
        return if (abs(rounded % 1.0) < 1e-6) rounded.toLong().toString() else String.format(Locale.US, "%.1f", rounded)
    }
}
