package com.example.nestra.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.nestra.data.entities.ItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ItemDao {
    @Query("SELECT * FROM items ORDER BY updatedAt DESC")
    fun observeAllItems(): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items ORDER BY updatedAt DESC")
    suspend fun getAllItemsOnce(): List<ItemEntity>

    @Query("SELECT * FROM items WHERE id = :id")
    fun observeItemById(id: Long): Flow<ItemEntity?>

    @Query("SELECT * FROM items WHERE id = :id")
    suspend fun getItemById(id: Long): ItemEntity?

    @Query("SELECT * FROM items WHERE isFavorite = 1 ORDER BY updatedAt DESC")
    fun observeFavoriteItems(): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items ORDER BY createdAt DESC LIMIT :limit")
    fun observeRecentlyAdded(limit: Int = 10): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items WHERE accessCount > 0 ORDER BY accessCount DESC, lastAccessedAt DESC LIMIT :limit")
    fun observeFrequentlyAccessed(limit: Int = 10): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items ORDER BY lastAccessedAt DESC LIMIT :limit")
    fun observeRecentlyViewed(limit: Int = 10): Flow<List<ItemEntity>>

    @Query("SELECT COUNT(*) FROM items")
    fun observeTotalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM items WHERE createdAt >= :sinceMillis")
    fun observeRecentCount(sinceMillis: Long): Flow<Int>

    @Query(
        """
        SELECT * FROM items
        WHERE name LIKE '%' || :query || '%'
           OR description LIKE '%' || :query || '%'
           OR tags LIKE '%' || :query || '%'
           OR roomName LIKE '%' || :query || '%'
           OR storageLocationName LIKE '%' || :query || '%'
           OR containerName LIKE '%' || :query || '%'
           OR notes LIKE '%' || :query || '%'
        ORDER BY updatedAt DESC
        """
    )
    suspend fun searchItemsRaw(query: String): List<ItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ItemEntity>)

    @Update
    suspend fun update(item: ItemEntity)

    @Query("UPDATE items SET isFavorite = :isFavorite, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateFavorite(id: Long, isFavorite: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE items SET accessCount = accessCount + 1, lastAccessedAt = :accessedAt WHERE id = :id")
    suspend fun recordAccess(id: Long, accessedAt: Long = System.currentTimeMillis())

    @Query("UPDATE items SET locationId = :newLocationId, roomName = :roomName, storageLocationName = :storageName, containerName = :containerName, updatedAt = :updatedAt WHERE id = :itemId")
    suspend fun moveItem(
        itemId: Long,
        newLocationId: Long?,
        roomName: String,
        storageName: String,
        containerName: String,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("UPDATE items SET locationId = :targetLocationId, updatedAt = :updatedAt WHERE locationId = :sourceLocationId")
    suspend fun reassignLocation(
        sourceLocationId: Long,
        targetLocationId: Long?,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("DELETE FROM items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM items WHERE locationId = :locationId")
    suspend fun deleteByLocationId(locationId: Long)

    @Query("DELETE FROM items")
    suspend fun deleteAll()
}
