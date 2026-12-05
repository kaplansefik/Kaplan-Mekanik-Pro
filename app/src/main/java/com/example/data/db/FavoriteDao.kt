package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites ORDER BY createdAt DESC, id DESC")
    fun getAllFavorites(): Flow<List<FavoriteEntity>>

    @Query("SELECT * FROM favorites ORDER BY createdAt DESC, id DESC")
    suspend fun getAllFavoritesSnapshot(): List<FavoriteEntity>

    @Query("SELECT uniqueKey FROM favorites")
    fun getAllUniqueKeys(): Flow<List<String>>

    @Query("SELECT * FROM favorites WHERE moduleKey = :moduleKey ORDER BY createdAt DESC, id DESC")
    fun getFavoritesByModule(moduleKey: String): Flow<List<FavoriteEntity>>

    @Query("SELECT * FROM favorites WHERE uniqueKey = :uniqueKey LIMIT 1")
    suspend fun getByUniqueKey(uniqueKey: String): FavoriteEntity?

    @Query("SELECT * FROM favorites WHERE sourceCalculationId = :calcId LIMIT 1")
    suspend fun getByCalculationId(calcId: Long): FavoriteEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE uniqueKey = :uniqueKey)")
    suspend fun existsByUniqueKey(uniqueKey: String): Boolean

    @Query("SELECT COUNT(*) FROM favorites")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(favorite: FavoriteEntity): Long

    @Update
    suspend fun updateFavorite(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM favorites WHERE uniqueKey = :uniqueKey")
    suspend fun deleteByUniqueKey(uniqueKey: String)

    @Query("DELETE FROM favorites WHERE sourceCalculationId = :calcId")
    suspend fun deleteByCalculationId(calcId: Long)
}
