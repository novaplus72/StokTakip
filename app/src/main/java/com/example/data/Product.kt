package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "products")
data class Product(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val barcode: String = "",
    val name: String,
    val expirationDate: Long,
    val quantity: Int,
    val imageUri: String? = null,
    val addedDate: Long = System.currentTimeMillis(),
    val category: String = "Diğer"
)
