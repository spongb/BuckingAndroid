package com.example.wvbucking.model

data class LogSegmentResult(
    val startFt: Double,
    val endFt: Double,
    val nominalLengthFt: Int,  // 0 = waste/pulp
    val scalingDiamIn: Double,
    val clearFaces: Int,
    val boardFeet: Int,
    val grade: String,
    val pricePerBF: Double,
    val value: Int
)

data class LogScoringResult(
    val playerCuts: List<Double>,
    val optimalCuts: List<Double>,
    val playerSegments: List<LogSegmentResult>,
    val optimalSegments: List<LogSegmentResult>,
    val playerValue: Int,
    val optimalValue: Int,
    val scorePercent: Double
)
