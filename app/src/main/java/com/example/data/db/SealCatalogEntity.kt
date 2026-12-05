package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "seal_catalog")
data class SealCatalogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val manufacturer: String,             // SKF, Freudenberg / Simrit, NOK, Trelleborg, Corteco, Dichtomatik
    val code: String,                     // e.g. "35x52x7 HMS5 RG", "BASL 35x52x7 NBR", "TC 35 52 7"
    val series: String,                   // e.g. "HMS5", "HMSA10", "BA", "BASL", "TC", "SC", "WAS", "Varilip PDR"
    val innerDiameterMm: Double,          // d (mm)
    val outerDiameterMm: Double,          // D (mm)
    val widthMm: Double,                  // b (mm)
    val sealType: String,                 // e.g. "Toz dudaklı çift dudaklı keçe", "Tek dudaklı radyal mil keçesi"
    val lipType: String,                  // e.g. "Yaylı ana sızdırmazlık dudağı + toz dudağı"
    val hasDustLip: Boolean,
    val housingType: String,              // e.g. "Kauçuk kaplı dış gövde", "Metal dış gövde", "Takviyeli metal gövde"
    val material: String,                 // NBR, FKM / Viton, ACM, VMQ / Silikon, EPDM, PTFE
    val materialCompoundCode: String,     // e.g. "RG (72 NBR)", "V (FKM)", "72 NBR 902", "75 FKM 585", "Turcon® M12"
    val standards: String,                // e.g. "DIN 3760 Form AS, ISO 6194-1 Tip 4"
    val standardComplianceScope: String,  // Scope verification note for DIN 3760 / DIN 3761 / ISO 6194
    val minTempC: Double?,                // Verified manufacturer min temp (°C), null if unpublished
    val maxTempC: Double?,                // Verified manufacturer max temp (°C), null if unpublished
    val maxPressureBar: Double?,          // Verified max differential pressure (bar), null if unpublished/speed-dependent
    val maxSpeedMps: Double?,             // Verified max peripheral speed (m/s), null if unpublished
    val fluidCompatibilitySummary: String,// Verified compatible/incompatible media summary
    val shaftSurfaceRequirement: String,  // e.g. "Ra 0.2–0.8 µm, Sertlik ≥ 45 HRC (DIN 3760)"
    val operatingNotes: String,           // Engineering & mounting notes from datasheet
    val technicalDocumentName: String,    // Manufacturer datasheet / manual citation
    val catalogSource: String,            // Source institution / catalog edition
    val catalogUpdateDate: String,        // Controlled catalog revision date
    val catalogRevision: Int = 1,
    val isFavorite: Boolean = false
)
