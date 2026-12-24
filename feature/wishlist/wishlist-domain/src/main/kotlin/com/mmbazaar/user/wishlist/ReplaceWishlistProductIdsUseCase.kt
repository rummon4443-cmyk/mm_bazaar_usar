package com.mmbazaar.user.wishlist

/** Persists a complete wishlist snapshot for legacy and feature UI entry points. */
class ReplaceWishlistProductIdsUseCase(private val repository: WishlistRepository) {
    suspend operator fun invoke(productIds: Set<String>) {
        require(productIds.none(String::isBlank)) { "Wishlist product IDs must not be blank" }
        repository.replaceProductIds(productIds)
    }
}
