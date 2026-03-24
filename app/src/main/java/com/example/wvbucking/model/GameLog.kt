package com.example.wvbucking.model

data class GameLog(
    val species: Species,
    val lengthFt: Double,
    val buttDiamIn: Double,
    val topDiamIn: Double,
    val defects: List<Defect>
) {
    /** Linear interpolation of diameter (inches) at distance [ft] from the butt. */
    fun diameterAt(ft: Double): Double {
        if (ft <= 0) return buttDiamIn
        if (ft >= lengthFt) return topDiamIn
        return buttDiamIn - (buttDiamIn - topDiamIn) * (ft / lengthFt)
    }
}
