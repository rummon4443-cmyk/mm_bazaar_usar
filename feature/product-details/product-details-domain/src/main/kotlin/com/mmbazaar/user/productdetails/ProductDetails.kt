package com.mmbazaar.user.productdetails

data class ProductDetails(
    val id: String,
    val title: String,
    val brand: String,
    val description: String,
    val price: Double,
    val oldPrice: Double,
    val imageUrl: String,
    val gallery: List<String>,
    val sizes: List<String>,
    val colors: List<String>,
    val stock: Int,
    val variantStock: Map<String, Int>,
    val categoryId: String = "",
    val categoryReviewStatus: String = "",
    val isFlashSale: Boolean = false,
    val flashEndsAt: String = "",
    val averageRating: Double = 0.0,
    val reviewCount: Int = 0,
    val isActive: Boolean = true,
    val createdAt: String = ""
) {
    fun availableStock(size: String = "", color: String = ""): Int {
        if (variantStock.isEmpty()) return stock.coerceAtLeast(0)
        if (size.isBlank() && color.isBlank()) return variantStock.values.sumOf { it.coerceAtLeast(0) }
        listOf("$size|$color", "$size|", "|$color", "|").forEach { key ->
            if (variantStock.containsKey(key)) return variantStock.getValue(key).coerceAtLeast(0)
        }
        return 0
    }
}
