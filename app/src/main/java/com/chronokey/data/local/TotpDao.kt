package com.chronokey.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TotpDao {
    @Query("SELECT * FROM totp_items ORDER BY sortOrder ASC, createdAt ASC")
    fun observeAll(): Flow<List<TotpItem>>

    @Query("SELECT * FROM totp_items WHERE id = :id")
    suspend fun getById(id: Long): TotpItem?

    @Query("SELECT * FROM totp_items")
    suspend fun getAll(): List<TotpItem>

    @Insert
    suspend fun insert(item: TotpItem): Long

    @Update
    suspend fun update(item: TotpItem)

    @Delete
    suspend fun delete(item: TotpItem)

    @Query("DELETE FROM totp_items")
    suspend fun clearAll()
}