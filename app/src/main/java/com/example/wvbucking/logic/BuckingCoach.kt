package com.example.wvbucking.logic

import com.example.wvbucking.model.DefectType
import com.example.wvbucking.model.GameLog
import com.example.wvbucking.model.LogScoringResult
import kotlin.math.abs

data class CoachingTip(
    val headline: String,
    val detail: String
)

object BuckingCoach {

    fun generateTips(log: GameLog, result: LogScoringResult): List<CoachingTip> {
        val tips = mutableListOf<CoachingTip>()

        // ── 1. Overall efficiency ────────────────────────────────────────────
        val left = result.optimalValue - result.playerValue
        if (left > 0) {
            tips.add(
                CoachingTip(
                    headline = "You left \$$left on the table",
                    detail = "Your score was ${result.scorePercent.toInt()}% of the optimal. " +
                             "The best possible value for this log was \$${result.optimalValue}."
                )
            )
        } else {
            tips.add(
                CoachingTip(
                    headline = "Perfect score!",
                    detail = "Your cuts matched the optimal solution — you captured 100% of available value."
                )
            )
            return tips  // nothing more to add
        }

        // ── 2. Waste segment analysis ─────────────────────────────────────────
        val wasteSegs = result.playerSegments.filter { it.nominalLengthFt == 0 }
        if (wasteSegs.isNotEmpty()) {
            for (seg in wasteSegs) {
                val physLen = seg.endFt - seg.startFt
                val needed  = physLen + LogGrader.TRIM_FT
                val shortest = LogGrader.STANDARD_LENGTHS.last()   // 8 ft
                tips.add(
                    CoachingTip(
                        headline = "Waste segment at ${seg.startFt.toInt()}'–${seg.endFt.toInt()}'",
                        detail = "This %.1f' section is too short for any standard log length " +
                                 "after trim (%.1f' needed for an 8' log). " +
                                 "Try moving the adjacent cut so this section is at least ${"%.1f".format(shortest + LogGrader.TRIM_FT)}' long."
                                     .format(physLen, (shortest + LogGrader.TRIM_FT))
                    )
                )
            }
        }

        // ── 3. Compare cut positions ──────────────────────────────────────────
        val optCuts = result.optimalCuts
        if (optCuts.isEmpty()) {
            if (result.playerCuts.isNotEmpty()) {
                tips.add(
                    CoachingTip(
                        headline = "No cuts needed",
                        detail = "The entire log yields more value as a single uncut piece. " +
                                 "Extra cuts create segments that may be too short or lower-graded."
                    )
                )
            }
        } else {
            // Find player cuts that have no matching optimal cut nearby
            val extraCuts = result.playerCuts.filter { pc ->
                optCuts.none { oc -> abs(pc - oc) <= 1.5 }
            }
            if (extraCuts.isNotEmpty()) {
                tips.add(
                    CoachingTip(
                        headline = "Extra cut(s) at ${extraCuts.map { "${it.toInt()}'" }.joinToString(", ")}",
                        detail = "The optimal solution doesn't use these cut positions. " +
                                 "Extra cuts can split a log into segments too short for a standard length, " +
                                 "reducing total value."
                    )
                )
            }

            // Find optimal cuts that the player missed
            val missedCuts = optCuts.filter { oc ->
                result.playerCuts.none { pc -> abs(pc - oc) <= 1.5 }
            }
            if (missedCuts.isNotEmpty()) {
                tips.add(
                    CoachingTip(
                        headline = "Missing cut(s) near ${missedCuts.map { "${it.toInt()}'" }.joinToString(", ")}",
                        detail = "Cutting here would have separated segments with different defect profiles, " +
                                 "allowing each piece to achieve its best possible grade."
                    )
                )
            }
        }

        // ── 4. Defect-specific advice ─────────────────────────────────────────
        for (defect in log.defects) {
            val startFt = defect.startFt.toInt()
            val endFt   = defect.endFt.toInt()
            when (defect.type) {
                DefectType.SWEEP -> tips.add(
                    CoachingTip(
                        headline = "Sweep ${startFt}'–${endFt}'",
                        detail = "Sweep reduces effective scaling diameter by 0.5\" per affected face " +
                                 "for every log that overlaps it. Isolating the sweep in its own short " +
                                 "segment (even if waste) can preserve diameter in adjacent logs."
                    )
                )
                DefectType.KNOT_CLUSTER -> tips.add(
                    CoachingTip(
                        headline = "Knot cluster ${startFt}'–${endFt}' (Face ${defect.facesAffected.map { it + 1 }})",
                        detail = "Knots reduce clear faces — every log containing this knot cluster " +
                                 "loses at least one grade tier. A cut at $startFt' and/or $endFt' " +
                                 "can keep knots out of adjacent logs."
                    )
                )
                DefectType.SEAM -> tips.add(
                    CoachingTip(
                        headline = "Seam ${startFt}'–${endFt}' (Face ${defect.facesAffected.map { it + 1 }})",
                        detail = "A seam costs one clear face for every log it overlaps. " +
                                 "Cutting at the seam boundaries (${startFt}' and ${endFt}') " +
                                 "limits its impact to one segment."
                    )
                )
                DefectType.ROT -> tips.add(
                    CoachingTip(
                        headline = "Rot ${startFt}'–${endFt}' (Face ${defect.facesAffected.map { it + 1 }})",
                        detail = "Rot is the most severe defect — it drops clear faces and can push " +
                                 "a log down to No. 3 grade. Cutting at $startFt' and $endFt' " +
                                 "to isolate the rot is almost always worth it."
                    )
                )
            }
        }

        // ── 5. Best optimal segment as a learning example ─────────────────────
        val bestOptSeg = result.optimalSegments
            .filter { it.nominalLengthFt > 0 }
            .maxByOrNull { it.value }
        val bestPlayerSeg = result.playerSegments
            .filter { it.nominalLengthFt > 0 }
            .maxByOrNull { it.value }

        if (bestOptSeg != null && (bestPlayerSeg == null || bestOptSeg.value > bestPlayerSeg.value)) {
            tips.add(
                CoachingTip(
                    headline = "Best possible segment: \$${bestOptSeg.value}",
                    detail = "A ${bestOptSeg.nominalLengthFt}' log from ${bestOptSeg.startFt.toInt()}' " +
                             "to ${bestOptSeg.endFt.toInt()}' with ${bestOptSeg.clearFaces} clear faces " +
                             "and Ø${bestOptSeg.scalingDiamIn.toInt()}\" scaling diameter " +
                             "grades as ${bestOptSeg.grade} (${"%,.2f".format(bestOptSeg.pricePerBF)}/BF × " +
                             "${bestOptSeg.boardFeet} BF = \$${bestOptSeg.value})."
                )
            )
        }

        return tips
    }
}
