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
    fun availableStock(size: String, color: String): Int =
        com.mmbazaar.user.core.model.VariantStockPolicy.availableStock(stock, variantStock, size, color)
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
