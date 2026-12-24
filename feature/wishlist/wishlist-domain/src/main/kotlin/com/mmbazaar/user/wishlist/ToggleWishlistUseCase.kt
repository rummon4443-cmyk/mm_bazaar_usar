package com.mmbazaar.user.wishlist

class ToggleWishlistUseCase(private val repository: WishlistRepository) {
    suspend operator fun invoke(productId: String): Set<String> {
        require(productId.isNotBlank()) { "Product ID is required" }
        val current = repository.getProductIds()
        if (productId in current) repository.remove(productId) else repository.add(productId)
        return repository.getProductIds()
    }
}
