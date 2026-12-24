package com.mmbazaar.user.cart

class AddCartItemUseCase(private val repository: CartRepository) {
    suspend operator fun invoke(item: CartItem): List<CartItem> {
        require(item.quantity > 0) { "Quantity must be positive" }
        val available = item.product.availableStock(item.size, item.color)
        val current = repository.getItems().toMutableList()
        val index = current.indexOfFirst { it.key == item.key }
        val oldQuantity = current.getOrNull(index)?.quantity ?: 0
        require(available > oldQuantity) { "এই ভ্যারিয়েন্টের পর্যাপ্ত স্টক নেই" }
        val nextQuantity = (oldQuantity + item.quantity).coerceAtMost(available)
        if (index >= 0) current[index] = item.copy(quantity = nextQuantity)
        else current.add(item.copy(quantity = nextQuantity))
        repository.saveItems(current)
        return current
    }
}
