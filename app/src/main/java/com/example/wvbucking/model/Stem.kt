package com.example.wvbucking.model

data class Stem(
    val length: Double, // in meters
    val buttDiameter: Double, // in centimeters
    val topDiameter: Double // in centimeters
) {
    /**
     * Calculates the diameter at a given distance from the butt.
     * @param distance Distance from the butt in meters.
     * @return Diameter in centimeters at that distance.
     */
    fun getDiameterAt(distance: Double): Double {
        if (distance <= 0) return buttDiameter
        if (distance >= length) return topDiameter
        val taper = (buttDiameter - topDiameter) / length
        return buttDiameter - (taper * distance)
    }
}
