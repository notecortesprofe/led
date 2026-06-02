package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedPhraseDao {
    @Query("SELECT * FROM saved_phrases ORDER BY timestamp DESC")
    fun getAllPhrases(): Flow<List<SavedPhrase>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhrase(phrase: SavedPhrase)

    @Query("DELETE FROM saved_phrases WHERE id = :id")
    suspend fun deletePhraseById(id: Int)

    @Query("DELETE FROM saved_phrases")
    suspend fun deleteAll()
}
