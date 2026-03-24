package com.example.wvbucking.viewmodel

import androidx.lifecycle.ViewModel
import com.example.wvbucking.logic.LogGenerator
import com.example.wvbucking.logic.LogGrader
import com.example.wvbucking.model.GameLog
import com.example.wvbucking.model.LogScoringResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

class GameViewModel : ViewModel() {

    companion object {
        const val TOTAL_LOGS = 5
    }

    private val generator = LogGenerator()
    private val grader = LogGrader()

    private val sessionLogs = mutableListOf<GameLog>()

    private val _logIndex = MutableStateFlow(0)
    val logIndex = _logIndex.asStateFlow()

    private val _currentLog = MutableStateFlow<GameLog?>(null)
    val currentLog = _currentLog.asStateFlow()

    private val _playerCuts = MutableStateFlow<List<Double>>(emptyList())
    val playerCuts = _playerCuts.asStateFlow()

    private val _currentResult = MutableStateFlow<LogScoringResult?>(null)
    val currentResult = _currentResult.asStateFlow()

    private val _allResults = MutableStateFlow<List<LogScoringResult>>(emptyList())
    val allResults = _allResults.asStateFlow()

    /** True when all 5 logs have been scored. */
    val isGameOver get() = _allResults.value.size >= TOTAL_LOGS

    init {
        startNewGame()
    }

    fun startNewGame() {
        sessionLogs.clear()
        repeat(TOTAL_LOGS) { sessionLogs.add(generator.generate()) }
        _logIndex.value = 0
        _playerCuts.value = emptyList()
        _allResults.value = emptyList()
        _currentResult.value = null
        _currentLog.value = sessionLogs[0]
    }

    /** Add a cut at [positionFt], snapped to the nearest 0.5 ft. Ignores positions too close to existing cuts or ends. */
    fun addCut(positionFt: Double) {
        val log = _currentLog.value ?: return
        val snapped = (positionFt * 2).toLong() / 2.0  // round down to nearest 0.5
        if (snapped <= 0 || snapped >= log.lengthFt) return
        if (_playerCuts.value.any { abs(it - snapped) < 0.3 }) return  // too close
        _playerCuts.value = (_playerCuts.value + snapped).sorted()
    }

    /** Remove the cut nearest to [positionFt]. */
    fun removeCut(positionFt: Double) {
        _playerCuts.value = _playerCuts.value.filter { abs(it - positionFt) > 0.1 }
    }

    /** Move the cut at [oldFt] to [newFt], snapped to 0.5 ft. */
    fun moveCut(oldFt: Double, newFt: Double) {
        val log = _currentLog.value ?: return
        val snapped = (newFt * 2).toLong() / 2.0
        if (snapped <= 0 || snapped >= log.lengthFt) return
        val updated = _playerCuts.value.toMutableList()
        val idx = updated.indexOfFirst { abs(it - oldFt) < 0.4 }
        if (idx == -1) return
        // Ignore if the snapped position is occupied by a different cut
        if (updated.filterIndexed { i, _ -> i != idx }.any { abs(it - snapped) < 0.3 }) return
        updated[idx] = snapped
        _playerCuts.value = updated.sorted()
    }

    /** Score the current log and expose the result. Call this before navigating to result screen. */
    fun scoreCurrentLog() {
        val log = _currentLog.value ?: return
        _currentResult.value = grader.score(log, _playerCuts.value)
    }

    /** Commit the current result and advance to the next log. */
    fun nextLog() {
        val result = _currentResult.value ?: return
        _allResults.value = _allResults.value + result
        val next = _logIndex.value + 1
        _logIndex.value = next
        _playerCuts.value = emptyList()
        _currentResult.value = null
        _currentLog.value = if (next < sessionLogs.size) sessionLogs[next] else null
    }
}
