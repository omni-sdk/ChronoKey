package com.chronokey.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HwKeyDao {
    @Query("SELECT * FROM hw_key_items ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<HwKeyItem>>

    @Query("SELECT * FROM hw_key_items")
    suspend fun getAll(): List<HwKeyItem>

    @Insert
    suspend fun insert(item: HwKeyItem): Long

    @Update
    suspend fun update(item: HwKeyItem)

    @Delete
    suspend fun delete(item: HwKeyItem)
}