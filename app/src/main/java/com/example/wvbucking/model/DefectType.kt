package com.example.wvbucking.model

enum class DefectType(val label: String, val colorArgb: Long) {
    SWEEP("Sweep", 0xFFDAA520),
    KNOT_CLUSTER("Knots", 0xFF8B4513),
    SEAM("Seam", 0xFF666666),
    ROT("Rot", 0xFF8B0000)
}
