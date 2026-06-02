package com.example.data

import kotlinx.coroutines.flow.Flow

class SavedPhraseRepository(private val dao: SavedPhraseDao) {
    val allPhrases: Flow<List<SavedPhrase>> = dao.getAllPhrases()

    suspend fun insert(phrase: SavedPhrase) {
        dao.insertPhrase(phrase)
    }

    suspend fun deleteById(id: Int) {
        dao.deletePhraseById(id)
    }

    suspend fun clearAll() {
        dao.deleteAll()
    }
}
