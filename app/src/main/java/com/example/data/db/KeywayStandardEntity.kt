package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "keyway_standards")
data class KeywayStandardEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val minDiameterMm: Double,     // Alt sınır (> minDiameterMm, en küçük aralıkta >= 6)
    val maxDiameterMm: Double,     // Üst sınır (<= maxDiameterMm)
    val keyWidthB_Mm: Double,      // Kama genişliği b (mm)
    val keyHeightH_Mm: Double,     // Kama yüksekliği h (mm)
    val shaftDepthT1_Mm: Double,   // Mil kanal derinliği t1 (mm)
    val hubDepthT2_Mm: Double,     // Göbek kanal derinliği t2 (mm)
    val chamferMinMm: Double,      // Pah / köşe yarıçapı r min (mm)
    val chamferMaxMm: Double,      // Pah / köşe yarıçapı r max (mm)
    val widthToleranceB: String,   // b toleransı (ör. h9 / N9 / JS9)
    val heightToleranceH: String,  // h toleransı (ör. h11)
    val depthToleranceT1: String,  // t1 toleransı (ör. +0.2 / 0)
    val depthToleranceT2: String,  // t2 toleransı (ör. +0.2 / 0)
    val standardName: String = "DIN 6885-1 / ISO 773"
)
