package com.example.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "favorites",
    indices = [Index(value = ["uniqueKey"], unique = true)]
)
data class FavoriteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val uniqueKey: String,
    val itemType: String,
    val moduleKey: String,
    val title: String,
    val subtitle: String,
    val targetCode: String? = null,
    val targetManufacturer: String? = null,
    val sourceCalculationId: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)
