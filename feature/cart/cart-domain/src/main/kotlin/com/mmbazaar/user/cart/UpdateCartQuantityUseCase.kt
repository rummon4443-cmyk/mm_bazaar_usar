package com.mmbazaar.user.cart

class UpdateCartQuantityUseCase(private val repository: CartRepository) {
    suspend operator fun invoke(key: String, quantity: Int): List<CartItem> {
        val items = repository.getItems().toMutableList()
        val index = items.indexOfFirst { it.key == key }
        if (index < 0) return items
        if (quantity <= 0) {
            items.removeAt(index)
        } else {
            val item = items[index]
            require(quantity <= item.product.availableStock(item.size, item.color)) {
                "স্টক সীমা অতিক্রম করা যাবে না"
            }
            items[index] = item.copy(quantity = quantity)
        }
        repository.saveItems(items)
        return items
    }
}
