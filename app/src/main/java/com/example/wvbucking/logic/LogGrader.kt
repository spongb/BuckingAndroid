package com.example.wvbucking.logic

import com.example.wvbucking.model.Defect
import com.example.wvbucking.model.DefectType
import com.example.wvbucking.model.GameLog
import com.example.wvbucking.model.LogScoringResult
import com.example.wvbucking.model.LogSegmentResult
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class LogGrader {

    companion object {
        const val TRIM_FT = 0.3          // standard scaling trim allowance
        val STANDARD_LENGTHS = listOf(16, 14, 12, 10, 8)

        private val GRADE_MATRIX = mapOf(
            // faceIdx = min(4, 4 - clearFaces)  →  index into this array
            // [0 defects, 1 defect, 2 defects, 3 defects, 4 defects]
            17 to arrayOf("Prime",   "Select+", "Select",  "No. 2+", "No. 2"),
            16 to arrayOf("Select+", "No. 1+",  "No. 1",   "No. 2+", "No. 2"),
            15 to arrayOf("Select+", "No. 1+",  "No. 2+",  "No. 2",  "No. 3"),
            14 to arrayOf("Select",  "No. 1",   "No. 2+",  "No. 2",  "No. 3"),
            13 to arrayOf("No. 1+",  "No. 2+",  "No. 2",   "No. 3",  "No. 3"),
            12 to arrayOf("No. 2+",  "No. 2",   "No. 3",   "No. 3",  "No. 3"),
            11 to arrayOf("No. 2",   "No. 3",   "No. 3",   "No. 3",  "No. 3"),
        )

        private val PRICES = mapOf(
            "Prime"   to 2.50,
            "Select+" to 2.10,
            "Select"  to 1.80,
            "No. 1+"  to 1.50,
            "No. 1"   to 1.20,
            "No. 2+"  to 1.00,
            "No. 2"   to 0.80,
            "No. 3"   to 0.30,
        )
    }

    /** Doyle Rule: board feet = ((D-4)^2 * L) / 16, rounded */
    fun doyleVolume(diamIn: Double, lengthFt: Int): Int {
        val d = max(0.0, diamIn - 4.0)
        return (d * d * (lengthFt / 16.0)).roundToInt()
    }

    fun getGradeAndPrice(diamIn: Double, clearFaces: Int): Pair<String, Double> {
        val d = diamIn.toInt()
        val faceIdx = min(4, 4 - clearFaces)
        val minKey = GRADE_MATRIX.keys.filter { it <= d }.maxOrNull()
        val grade = if (minKey != null && minKey >= 11) {
            GRADE_MATRIX[minKey]!![faceIdx]
        } else {
            "No. 3"
        }
        return Pair(grade, PRICES[grade] ?: 0.30)
    }

    /** Count clear faces in [startFt, endFt) after applying non-sweep defects. */
    fun clearFaces(startFt: Double, endFt: Double, defects: List<Defect>): Int {
        var faces = 4
        for (d in defects) {
            if (d.type == DefectType.SWEEP) continue
            if (d.startFt < endFt && d.endFt > startFt) {
                faces -= d.facesAffected.size * d.facePenalty
            }
        }
        return max(0, faces)
    }

    /** Score a set of player cuts against the log. Returns (totalValue, segments). */
    fun scoreSegments(log: GameLog, cuts: List<Double>): Pair<Int, List<LogSegmentResult>> {
        val allEndPoints = (cuts + log.lengthFt).sorted()
        var totalValue = 0
        val segments = mutableListOf<LogSegmentResult>()
        var prevFt = 0.0

        for (endFt in allEndPoints) {
            val physLen = endFt - prevFt
            val maxNomLen = physLen - TRIM_FT
            val nomLen = STANDARD_LENGTHS.firstOrNull { it <= maxNomLen + 0.01 } ?: 0

            if (nomLen > 0) {
                val scalingFt = prevFt + nomLen
                var dia = log.diameterAt(scalingFt)

                // Sweep reduces effective diameter (0.5" per sweep face overlapping)
                for (d in log.defects) {
                    if (d.type == DefectType.SWEEP && d.startFt < prevFt + nomLen && d.endFt > prevFt) {
                        dia -= d.facesAffected.size * 0.5
                    }
                }
                dia = max(6.0, dia)

                val cf = clearFaces(prevFt, prevFt + nomLen, log.defects)
                val bf = doyleVolume(dia, nomLen)
                val (grade, price) = getGradeAndPrice(dia, cf)
                val value = (bf * price).roundToInt()
                totalValue += value

                segments.add(
                    LogSegmentResult(prevFt, endFt, nomLen, dia, cf, bf, grade, price, value)
                )
            } else {
                segments.add(
                    LogSegmentResult(prevFt, endFt, 0, 0.0, 0, 0, "Pulp/Waste", 0.0, 0)
                )
            }
            prevFt = endFt
        }

        return Pair(totalValue, segments)
    }

    /** Dynamic-programming optimal solver (0.5 ft step, matches web app algorithm). */
    fun computeOptimal(log: GameLog): Pair<Int, List<Double>> {
        val step = 0.5
        val steps = (log.lengthFt / step).roundToInt()
        val dp = IntArray(steps + 1) { 0 }
        val choice = IntArray(steps + 1) { -1 }

        for (i in steps - 1 downTo 0) {
            val startFt = i * step
            for (nomLen in STANDARD_LENGTHS) {
                val cutFt = startFt + nomLen + TRIM_FT
                if (cutFt > log.lengthFt + 0.01) continue
                val endStep = min((cutFt / step).roundToInt(), steps)

                var dia = log.diameterAt(startFt + nomLen)
                for (d in log.defects) {
                    if (d.type == DefectType.SWEEP && d.startFt < startFt + nomLen && d.endFt > startFt) {
                        dia -= d.facesAffected.size * 0.5
                    }
                }
                dia = max(6.0, dia)

                val cf = clearFaces(startFt, startFt + nomLen, log.defects)
                val bf = doyleVolume(dia, nomLen)
                val (_, price) = getGradeAndPrice(dia, cf)
                val value = (bf * price).roundToInt() + dp[endStep]

                if (value > dp[i]) {
                    dp[i] = value
                    choice[i] = endStep
                }
            }
        }

        // Backtrack
        val optCuts = mutableListOf<Double>()
        var pos = 0
        var guard = steps + 10
        while (pos < steps && guard-- > 0) {
            val next = choice[pos]
            if (next == -1) { pos++; continue } // waste this half-foot, advance
            pos = next
            if (pos < steps) optCuts.add(pos * step)
        }

        return Pair(dp[0], optCuts)
    }

    /** Full scoring: player cuts vs optimal. */
    fun score(log: GameLog, playerCuts: List<Double>): LogScoringResult {
        val (playerValue, playerSegs) = scoreSegments(log, playerCuts)
        val (optValue, optCuts) = computeOptimal(log)
        val (_, optSegs) = scoreSegments(log, optCuts)
        val pct = if (optValue > 0) min(100.0, playerValue.toDouble() / optValue * 100.0) else 100.0
        return LogScoringResult(playerCuts, optCuts, playerSegs, optSegs, playerValue, optValue, pct)
    }
}
