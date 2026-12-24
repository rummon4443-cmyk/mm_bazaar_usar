package com.mmbazaar.user.reviews

data class ProductReview(
    val id: String,
    val productId: String,
    val userName: String,
    val rating: Int,
    val text: String,
    val createdAt: String,
    val reply: String = ""
)
interface ReviewsRepository {
    suspend fun getForProduct(productId: String): List<ProductReview>
    suspend fun submit(productId: String, rating: Int, text: String)
}
class GetProductReviewsUseCase(private val repository: ReviewsRepository) {
    suspend operator fun invoke(productId: String) = repository.getForProduct(productId)
}
class SubmitProductReviewUseCase(private val repository: ReviewsRepository) {
    suspend operator fun invoke(productId: String, rating: Int, text: String) {
        require(rating in 1..5)
        require(text.isNotBlank())
        repository.submit(productId, rating, text.trim())
    }
}
