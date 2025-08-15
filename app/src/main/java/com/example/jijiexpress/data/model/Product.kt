package com.example.jijiexpress.data.model

data class Product(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val price: Double = 0.0,
    val imageUrl: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val category: String = "",
    val isSold: Boolean = false,
    val size: String = "",
    val timestamp: Long = System.currentTimeMillis()
) {
    // No-argument constructor for Firebase
    constructor() : this(
        id = "",
        name = "",
        description = "",
        price = 0.0,
        imageUrl = "",
        sellerId = "",
        sellerName = "",
        category = "",
        isSold = false,
        size = "",
        timestamp = System.currentTimeMillis()
    )
}