package com.mmbazaar.user.cart

data class CartProductSnapshot(
    val id: String,
    val title: String,
    val price: Double,
    val imageUrl: String,
    val stock: Int,
    val variantStock: Map<String, Int> = emptyMap(),
    val dataSnapshot: String = ""
) {
    fun availableStock(size: String, color: String): Int {
        if (variantStock.isEmpty()) return stock.coerceAtLeast(0)
        if (size.isBlank() && color.isBlank()) return variantStock.values.sumOf { it.coerceAtLeast(0) }
        listOf("$size|$color", "$size|", "|$color", "|").forEach { key ->
            if (variantStock.containsKey(key)) return variantStock.getValue(key).coerceAtLeast(0)
        }
        return 0
    }
}

data class CartItem(
    val product: CartProductSnapshot,
    val quantity: Int,
    val size: String = "",
    val color: String = ""
) {
    val key: String get() = "${product.id}|$size|$color"
    val lineTotal: Double get() = product.price * quantity
}
