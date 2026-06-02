package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.SavedPhrase
import com.example.data.SavedPhraseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LedViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: SavedPhraseRepository

    init {
        val database = AppDatabase.getDatabase(application)
        val dao = database.savedPhraseDao()
        repository = SavedPhraseRepository(dao)
    }

    // List of saved phrases ordered by timestamp recency
    val savedPhrases: StateFlow<List<SavedPhrase>> = repository.allPhrases
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // UI state controllers
    private val _text = MutableStateFlow("¡CONCIERTO EN VIVO!")
    val text: StateFlow<String> = _text.asStateFlow()

    private val _textColorHex = MutableStateFlow("#FF007F") // Neon Pink
    val textColorHex: StateFlow<String> = _textColorHex.asStateFlow()

    private val _backgroundColorHex = MutableStateFlow("#000000") // Deep Black
    val backgroundColorHex: StateFlow<String> = _backgroundColorHex.asStateFlow()

    private val _speed = MutableStateFlow(3.0f) // 1.0f (lento) to 5.0f (rápido)
    val speed: StateFlow<Float> = _speed.asStateFlow()

    private val _isBlinking = MutableStateFlow(false)
    val isBlinking: StateFlow<Boolean> = _isBlinking.asStateFlow()

    private val _showLedFilter = MutableStateFlow(true)
    val showLedFilter: StateFlow<Boolean> = _showLedFilter.asStateFlow()

    private val _fontStyle = MutableStateFlow("Mono") // Mono, Sans, Serif, Bold
    val fontStyle: StateFlow<String> = _fontStyle.asStateFlow()

    private val _isFullscreenMode = MutableStateFlow(false)
    val isFullscreenMode: StateFlow<Boolean> = _isFullscreenMode.asStateFlow()

    private val _isFullscreenManual = MutableStateFlow(false)
    val isFullscreenManual: StateFlow<Boolean> = _isFullscreenManual.asStateFlow()

    fun setFullscreenModeManual(active: Boolean) {
        _isFullscreenManual.value = active
        _isFullscreenMode.value = active
    }

    fun setText(newText: String) {
        _text.value = newText
    }

    fun setTextColorHex(newColorHex: String) {
        _textColorHex.value = newColorHex
    }

    fun setBackgroundColorHex(newColorHex: String) {
        _backgroundColorHex.value = newColorHex
    }

    fun setSpeed(newSpeed: Float) {
        _speed.value = newSpeed
    }

    fun setBlinking(blinking: Boolean) {
        _isBlinking.value = blinking
    }

    fun setShowLedFilter(show: Boolean) {
        _showLedFilter.value = show
    }

    fun setFontStyle(style: String) {
        _fontStyle.value = style
    }

    fun setFullscreenMode(active: Boolean) {
        _isFullscreenMode.value = active
        if (!active) {
            _isFullscreenManual.value = false
        }
    }

    fun saveCurrentAsPreset() {
        val textVal = _text.value.trim()
        if (textVal.isNotEmpty()) {
            viewModelScope.launch {
                repository.insert(
                    SavedPhrase(
                        text = textVal,
                        textColorHex = _textColorHex.value,
                        backgroundColorHex = _backgroundColorHex.value,
                        speed = _speed.value,
                        isBlinking = _isBlinking.value,
                        showLedFilter = _showLedFilter.value,
                        fontStyle = _fontStyle.value,
                        timestamp = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun loadPreset(phrase: SavedPhrase) {
        _text.value = phrase.text
        _textColorHex.value = phrase.textColorHex
        _backgroundColorHex.value = phrase.backgroundColorHex
        _speed.value = phrase.speed
        _isBlinking.value = phrase.isBlinking
        _showLedFilter.value = phrase.showLedFilter
        _fontStyle.value = phrase.fontStyle
    }

    fun deletePreset(id: Int) {
        viewModelScope.launch {
            repository.deleteById(id)
        }
    }

    fun clearPresets() {
        viewModelScope.launch {
            repository.clearAll()
        }
    }
}
