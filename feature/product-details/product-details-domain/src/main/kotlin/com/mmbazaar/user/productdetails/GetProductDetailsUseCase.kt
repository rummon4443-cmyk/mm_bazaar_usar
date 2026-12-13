package com.mmbazaar.user.productdetails

class GetProductDetailsUseCase(
    private val repository: ProductDetailsRepository
) {
    suspend operator fun invoke(productId: String): ProductDetails? {
        require(productId.isNotBlank()) { "Product ID is required" }
        return repository.getProduct(productId)
    }
}
