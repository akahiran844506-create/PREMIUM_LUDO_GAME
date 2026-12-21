package com.premiumludo.ui

import android.app.Application
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.premiumludo.data.Settings
import com.premiumludo.data.SettingsStore
import com.premiumludo.game.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.random.Random

data class UiState(val page: String = "splash", val game: GameState? = null, val settings: Settings = Settings(), val notice: String? = null)
class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val store = SettingsStore(application)
    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()
    private var aiJob = false
    private val tone = runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 45) }.getOrNull()
    private val vibrator = application.getSystemService(Application.VIBRATOR_SERVICE) as? Vibrator
    init {
        viewModelScope.launch {
            launch { store.settings.collect { _state.value = _state.value.copy(settings = it) } }
            store.savedGameFlow.first()?.let { encoded -> runCatching { LudoEngine.decode(encoded) }.getOrNull()?.let { _state.value = _state.value.copy(game = it) } }
        }
    }
    fun page(value: String) { _state.value = _state.value.copy(page = value, notice = null) }
    fun startLocal(count: Int, ai: Boolean = false, difficulty: Difficulty = Difficulty.EASY) {
        val colors = listOf(ColorId.RED, ColorId.GREEN, ColorId.YELLOW, ColorId.BLUE)
        val players = (0 until count).map { i ->
            val computer = ai && i > 0
            Player(if (computer) listOf("Nova", "Sage", "Orion")[i - 1] else listOf("You", "Player 2", "Player 3", "Player 4")[i], colors[i], computer, difficulty)
        }
        updateGame(LudoEngine.newGame(players)); page("game"); maybePlayAi()
    }
    fun roll() {
        val g = _state.value.game ?: return
        if (g.current.isComputer || g.dice != null || g.winner != null) return
        runCatching { updateGame(LudoEngine.roll(g, Random.Default)) }.onFailure { _state.value = _state.value.copy(notice = it.message) }
        cue(ToneGenerator.TONE_PROP_BEEP, 45)
        maybePlayAi()
    }
    fun move(index: Int) {
        val g = _state.value.game ?: return
        if (g.current.isComputer) return
        runCatching {
            val result = LudoEngine.move(g, index)
            updateGame(result.state)
            cue(if (result.won) ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD else if (result.captured) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_BEEP2,
                if (result.won) 280 else 70, if (result.captured || result.won) 70 else 25)
        }.onFailure { _state.value = _state.value.copy(notice = it.message) }
        maybePlayAi()
    }
    fun resume() { _state.value.game?.let { page("game"); maybePlayAi() } ?: (_state.value.copy(notice = "No saved match" ).also { _state.value = it }) }
    fun newMatch() { _state.value = _state.value.copy(game = null); viewModelScope.launch { store.saveGame(null) }; page("home") }
    fun setting(action: String, value: Boolean) { viewModelScope.launch { when (action) { "dark" -> store.setDark(value); "sound" -> store.setSound(value); "vibration" -> store.setVibration(value) } } }
    fun language(value: String) { viewModelScope.launch { store.setLanguage(value) } }
    private fun updateGame(game: GameState) { _state.value = _state.value.copy(game = game, notice = null); viewModelScope.launch { store.saveGame(LudoEngine.encode(game)) } }
    private fun cue(toneType: Int, duration: Int, vibrationMs: Long = 0) {
        if (_state.value.settings.sound) tone?.startTone(toneType, duration)
        if (_state.value.settings.vibration && vibrationMs > 0 && vibrator?.hasVibrator() == true) {
            if (Build.VERSION.SDK_INT >= 26) vibrator.vibrate(VibrationEffect.createOneShot(vibrationMs, VibrationEffect.DEFAULT_AMPLITUDE))
            else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(vibrationMs)
            }
        }
    }
    private fun maybePlayAi() {
        val initial = _state.value.game ?: return
        if (!initial.current.isComputer || aiJob || initial.winner != null) return
        aiJob = true
        viewModelScope.launch {
            try {
                delay(500)
                var g = _state.value.game ?: return@launch
                if (!g.current.isComputer || g.winner != null) return@launch
                if (g.dice == null) {
                    g = LudoEngine.roll(g, Random.Default)
                    updateGame(g)
                    delay(450)
                }
                g = _state.value.game ?: return@launch
                if (g.current.isComputer && g.dice != null) {
                    val moves = LudoEngine.legalMoves(g)
                    if (moves.isNotEmpty()) g = LudoEngine.move(g, LudoAi.chooseMove(g, g.current.difficulty, Random.Default)).state
                    updateGame(g)
                }
            } finally { aiJob = false; maybePlayAi() }
        }
    }
    override fun onCleared() { tone?.release(); super.onCleared() }
}
