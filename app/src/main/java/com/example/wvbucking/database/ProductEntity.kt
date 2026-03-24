package com.example.wvbucking.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.wvbucking.model.Product

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val length: Double,
    val minDiameter: Double,
    val price: Double
)

fun ProductEntity.toDomain(): Product {
    return Product(
        id = id,
        name = name,
        length = length,
        minDiameter = minDiameter,
        price = price
    )
}

fun Product.toEntity(): ProductEntity {
    return ProductEntity(
        id = id,
        name = name,
        length = length,
        minDiameter = minDiameter,
        price = price
    )
}
