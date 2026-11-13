package com.chronokey.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SshFidoDao {
    @Query("SELECT * FROM ssh_fido_items ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<SshFidoItem>>

    @Query("SELECT * FROM ssh_fido_items")
    suspend fun getAll(): List<SshFidoItem>

    @Insert
    suspend fun insert(item: SshFidoItem): Long

    @Update
    suspend fun update(item: SshFidoItem)

    @Delete
    suspend fun delete(item: SshFidoItem)
}