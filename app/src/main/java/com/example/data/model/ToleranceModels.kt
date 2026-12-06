package com.example.data.model

data class ToleranceResult(
    val nominalDiameter: Double,
    val holeClass: String,
    val shaftClass: String,
    val holeEsMicrons: Double, // Upper deviation (µm)
    val holeEiMicrons: Double, // Lower deviation (µm)
    val shaftEsMicrons: Double,
    val shaftEiMicrons: Double,
    val holeMaxMm: Double,
    val holeMinMm: Double,
    val shaftMaxMm: Double,
    val shaftMinMm: Double,
    val fitType: FitType,
    val maxClearanceMicrons: Double?,
    val minClearanceMicrons: Double?,
    val maxInterferenceMicrons: Double?,
    val minInterferenceMicrons: Double?,
    val explanation: String,
    val holeToleranceMicrons: Double = 0.0,
    val shaftToleranceMicrons: Double = 0.0,
    val holeGradeLabel: String = "",
    val shaftGradeLabel: String = "",
    val diameterRangeLabel: String = "",
    val standardReference: String = "ISO 286-1:2010 / ISO 286-2:2010",
    val isValid: Boolean = true,
    val validationErrors: List<String> = emptyList(),
    val warnings: List<String> = emptyList()
)

enum class FitType(val titleTr: String) {
    CLEARANCE("Boşluklu Geçme"),
    TRANSITION("Ara Geçme"),
    INTERFERENCE("Sıkı Geçme")
}
