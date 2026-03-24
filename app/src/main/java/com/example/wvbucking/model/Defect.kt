package com.example.wvbucking.model

data class Defect(
    val type: DefectType,
    val startFt: Double,
    val endFt: Double,
    val facesAffected: List<Int>, // face indices 0–3
    val facePenalty: Int = 1
)
