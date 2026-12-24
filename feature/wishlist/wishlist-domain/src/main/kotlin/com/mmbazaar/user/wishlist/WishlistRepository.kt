package com.mmbazaar.user.wishlist

interface WishlistRepository {
    suspend fun getProductIds(): Set<String>
    suspend fun add(productId: String)
    suspend fun remove(productId: String)
    suspend fun replaceProductIds(productIds: Set<String>)
}
