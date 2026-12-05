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
    val explanation: String
)

enum class FitType(val titleTr: String) {
    CLEARANCE("Boşluklu Geçme"),
    TRANSITION("Ara Geçme"),
    INTERFERENCE("Sıkı Geçme")
}
