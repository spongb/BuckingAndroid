package com.example.wvbucking.model

data class LogSegment(
    val product: Product,
    val startPosition: Double, // Distance from butt in meters
    val endPosition: Double, // Distance from butt in meters
    val buttDiameter: Double, // Diameter at startPosition in cm
    val topDiameter: Double, // Diameter at endPosition in cm
    val value: Double
)

data class BuckingResult(
    val segments: List<LogSegment>,
    val totalValue: Double,
    val totalVolume: Double // Optional: helpful for analytics
)
