package com.example.nestra.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.nestra.data.entities.LocationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LocationDao {
    @Query("SELECT * FROM locations ORDER BY name COLLATE NOCASE ASC")
    fun observeAllLocations(): Flow<List<LocationEntity>>

    @Query("SELECT * FROM locations ORDER BY id ASC")
    suspend fun getAllLocationsOnce(): List<LocationEntity>

    @Query("SELECT * FROM locations WHERE id = :id")
    suspend fun getLocationById(id: Long): LocationEntity?

    @Query("SELECT * FROM locations WHERE qrCodeValue = :qrCodeValue LIMIT 1")
    suspend fun getLocationByQr(qrCodeValue: String): LocationEntity?

    @Query("SELECT * FROM locations WHERE parentLocationId IS :parentId ORDER BY name COLLATE NOCASE ASC")
    suspend fun getChildren(parentId: Long?): List<LocationEntity>

    @Query("SELECT * FROM locations WHERE LOWER(name) = LOWER(:name) AND ((parentLocationId IS NULL AND :parentId IS NULL) OR parentLocationId = :parentId) LIMIT 1")
    suspend fun findSiblingByName(name: String, parentId: Long?): LocationEntity?

    @Query("SELECT COUNT(*) FROM locations")
    fun observeLocationCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(location: LocationEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(locations: List<LocationEntity>)

    @Update
    suspend fun update(location: LocationEntity)

    @Query("UPDATE locations SET name = :newName WHERE id = :id")
    suspend fun rename(id: Long, newName: String)

    @Query("DELETE FROM locations WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM locations")
    suspend fun deleteAll()
}
