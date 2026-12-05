package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bearing_catalog")
data class BearingCatalogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val manufacturer: String,      // SKF, FAG, NSK, NTN, TIMKEN
    val code: String,              // e.g. "6205", "7208 B", "NU 208 ECP"
    val series: String,            // "6200", "7200", "NU 200", "22200", "30200"
    val category: String,          // Derin Oluklu, Açısal Temaslı, Silindirik Makaralı, Konik Makaralı, Oynak Makaralı, Eksenel
    val innerDiameterMm: Double,   // d
    val outerDiameterMm: Double,   // D
    val widthMm: Double,           // B
    val dynamicRatingC_kN: Double, // C
    val staticRatingC0_kN: Double, // C0
    val speedLimitRpm: Double,     // Limit Devir (Gres/Yağ)
    val referenceSpeedRpm: Double, // Referans Devir
    val isRoller: Boolean,         // Bilyalı: p=3, Makaralı: p=10/3
    val defaultX: Double = 1.0,
    val defaultY: Double = 0.0,
    val catalogSource: String,     // e.g. "SKF Rolling Bearings Catalogue / ISO 15"
    val catalogVersionDate: String // e.g. "2024 Rev.3"
)
