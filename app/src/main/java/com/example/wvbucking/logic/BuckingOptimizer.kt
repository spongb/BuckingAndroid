package com.example.wvbucking.logic

import com.example.wvbucking.model.BuckingResult
import com.example.wvbucking.model.LogSegment
import com.example.wvbucking.model.Product
import com.example.wvbucking.model.Stem
import kotlin.math.PI
import kotlin.math.roundToInt

class BuckingOptimizer {

    /**
     * Optimizes the bucking of a stem to maximize total value.
     * Uses dynamic programming (Butt-to-Top).
     */
    fun optimize(stem: Stem, products: List<Product>): BuckingResult {
        if (products.isEmpty() || stem.length <= 0) {
            return BuckingResult(emptyList(), 0.0, 0.0)
        }

        // Use 1cm steps for high precision
        val step = 0.01
        val numSteps = (stem.length / step).roundToInt()
        
        // dpValue[i] is the maximum value that can be obtained from position (i * step) to the top of the stem.
        val dpValue = DoubleArray(numSteps + 1) { 0.0 }
        // bestProduct[i] is the product chosen to start at index i in the optimal solution for [i, numSteps].
        val bestProduct = arrayOfNulls<Product>(numSteps + 1)
        // nextIndex[i] is the index where the next log or waste step starts.
        val nextIndex = IntArray(numSteps + 1) { -1 }

        // Process from top to butt
        for (i in numSteps - 1 downTo 0) {
            // Option 1: Waste at this 1cm step (no log starts here)
            dpValue[i] = dpValue[i + 1]
            nextIndex[i] = i + 1
            bestProduct[i] = null

            val currentPos = i * step
            
            for (product in products) {
                val productSteps = (product.length / step).roundToInt()
                val endSteps = i + productSteps
                if (endSteps <= numSteps) {
                    val endPos = endSteps * step
                    // Check diameter constraint at the THIN end of the potential log
                    val diameterAtEnd = stem.getDiameterAt(endPos)
                    if (diameterAtEnd >= product.minDiameter - 1e-9) {
                        val value = product.price + dpValue[endSteps]
                        // Using >= prefers taking a log over waste at the same starting position.
                        if (value >= dpValue[i] - 1e-9) {
                            dpValue[i] = value
                            bestProduct[i] = product
                            nextIndex[i] = endSteps
                        }
                    }
                }
            }
        }

        // Backtrack from the butt (index 0) to build the result
        val segments = mutableListOf<LogSegment>()
        var curr = 0
        while (curr < numSteps) {
            val next = nextIndex[curr]
            if (next == -1) break
            
            val product = bestProduct[curr]
            if (product != null) {
                val startPos = curr * step
                val endPos = next * step
                segments.add(
                    LogSegment(
                        product = product,
                        startPosition = startPos,
                        endPosition = endPos,
                        buttDiameter = stem.getDiameterAt(startPos),
                        topDiameter = stem.getDiameterAt(endPos),
                        value = product.price
                    )
                )
            }
            curr = next
        }

        val totalValue = dpValue[0]
        val totalVolume = calculateTotalVolume(segments)

        return BuckingResult(segments, totalValue, totalVolume)
    }

    private fun calculateTotalVolume(segments: List<LogSegment>): Double {
        var volume = 0.0
        for (seg in segments) {
            val length = seg.endPosition - seg.startPosition
            // Smalian's formula: V = L * (Ab + At) / 2
            val radiusButtM = seg.buttDiameter / 200.0 // cm diameter to m radius
            val radiusTopM = seg.topDiameter / 200.0
            val areaButt = PI * radiusButtM * radiusButtM
            val areaTop = PI * radiusTopM * radiusTopM
            volume += length * (areaButt + areaTop) / 2.0
        }
        return volume
    }
}
