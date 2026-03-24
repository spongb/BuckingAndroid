package com.example.wvbucking.logic

import com.example.wvbucking.model.Defect
import com.example.wvbucking.model.DefectType
import com.example.wvbucking.model.GameLog
import com.example.wvbucking.model.Species
import kotlin.math.max
import kotlin.random.Random

private data class DefectTemplate(
    val type: DefectType,
    val minLen: Double,
    val maxLen: Double,
    val weight: Int
)

private val POPLAR_POOL = listOf(
    DefectTemplate(DefectType.SWEEP,         4.0, 10.0, weight = 4),
    DefectTemplate(DefectType.KNOT_CLUSTER,  2.0,  5.0, weight = 2),
    DefectTemplate(DefectType.SEAM,          3.0,  8.0, weight = 2),
    DefectTemplate(DefectType.ROT,           2.0,  4.0, weight = 1),
)

private val OAK_POOL = listOf(
    DefectTemplate(DefectType.KNOT_CLUSTER,  2.0,  5.0, weight = 3),
    DefectTemplate(DefectType.SEAM,          3.0,  8.0, weight = 3),
    DefectTemplate(DefectType.ROT,           2.0,  4.0, weight = 2),
    DefectTemplate(DefectType.SWEEP,         4.0, 10.0, weight = 1),
)

class LogGenerator(private val rng: Random = Random.Default) {

    fun generate(): GameLog {
        val isPoplar = rng.nextDouble() < 0.5
        val isPeeler = rng.nextDouble() < (if (isPoplar) 0.25 else 0.15)
        val species = if (isPoplar) Species.YELLOW_POPLAR else Species.RED_OAK

        val lengths: List<Int>
        val buttDias: List<Int>
        val tapers: List<Int>

        when {
            isPoplar && isPeeler -> {
                lengths  = listOf(40, 44, 48, 52, 56)
                buttDias = listOf(22, 24, 26, 28, 30, 32)
                tapers   = listOf(2, 3, 3, 4)
            }
            isPoplar -> {
                lengths  = listOf(32, 36, 40, 44, 48)
                buttDias = listOf(14, 16, 18, 20, 22, 24)
                tapers   = listOf(3, 4, 4, 5, 5, 6)
            }
            isPeeler -> { // Red Oak peeler
                lengths  = listOf(32, 36, 40, 44, 48)
                buttDias = listOf(20, 22, 24, 26, 28)
                tapers   = listOf(4, 5, 6, 7, 8)
            }
            else -> { // Red Oak standard
                lengths  = listOf(24, 28, 32, 36, 40, 44, 48)
                buttDias = listOf(14, 16, 18, 20, 22, 24, 26)
                tapers   = listOf(5, 6, 7, 8, 9, 10)
            }
        }

        val lengthFt  = lengths.random(rng).toDouble()
        val buttDiam  = buttDias.random(rng).toDouble()
        val taper     = tapers.random(rng).toDouble()
        val topDiam   = max(6.0, buttDiam - taper)

        val pool = if (isPoplar) POPLAR_POOL else OAK_POOL
        val defects = generateDefects(lengthFt, pool)

        return GameLog(species, lengthFt, buttDiam, topDiam, defects)
    }

    private fun generateDefects(logLengthFt: Double, pool: List<DefectTemplate>): List<Defect> {
        val count = rng.nextInt(0, 4) // 0–3 defects
        val defects = mutableListOf<Defect>()
        val totalWeight = pool.sumOf { it.weight }

        repeat(count) {
            val template = weightedPick(pool, totalWeight)
            val defectLen = rng.nextDouble(template.minLen, template.maxLen)
            val maxStart = logLengthFt - defectLen
            if (maxStart <= 0) return@repeat
            val startFt = rng.nextDouble(0.0, maxStart)
            val endFt = startFt + defectLen
            val face = rng.nextInt(0, 4) // one random face affected
            defects.add(Defect(template.type, startFt, endFt, listOf(face)))
        }
        return defects
    }

    private fun weightedPick(pool: List<DefectTemplate>, totalWeight: Int): DefectTemplate {
        var r = rng.nextInt(0, totalWeight)
        for (t in pool) {
            r -= t.weight
            if (r < 0) return t
        }
        return pool.last()
    }
}
