package com.chronokey.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PasskeyDao {
    @Query("SELECT * FROM passkey_items ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<PasskeyItem>>

    @Query("SELECT * FROM passkey_items ORDER BY createdAt ASC")
    suspend fun getAll(): List<PasskeyItem>

    @Query("SELECT * FROM passkey_items WHERE credentialId = :credentialId LIMIT 1")
    suspend fun findByCredentialId(credentialId: String): PasskeyItem?

    @Insert
    suspend fun insert(item: PasskeyItem): Long

    @Update
    suspend fun update(item: PasskeyItem)

    @Delete
    suspend fun delete(item: PasskeyItem)
}