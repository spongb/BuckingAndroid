package com.example.wvbucking.model

data class Product(
    val id: Long = 0,
    val name: String,
    val length: Double, // in meters
    val minDiameter: Double, // in centimeters
    val price: Double // price per unit (e.g., per log or per cubic meter, let's assume per log for simplicity or specify)
)
