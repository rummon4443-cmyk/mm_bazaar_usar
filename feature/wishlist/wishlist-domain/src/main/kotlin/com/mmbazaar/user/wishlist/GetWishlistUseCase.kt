package com.mmbazaar.user.wishlist

class GetWishlistUseCase(private val repository: WishlistRepository) {
    suspend operator fun invoke(): Set<String> = repository.getProductIds()
}
