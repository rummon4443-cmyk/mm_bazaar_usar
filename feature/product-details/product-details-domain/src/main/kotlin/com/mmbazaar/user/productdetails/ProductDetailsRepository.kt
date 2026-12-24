package com.mmbazaar.user.productdetails

interface ProductDetailsRepository {
    suspend fun getProduct(productId: String): ProductDetails?
}
