package com.mmbazaar.user.reviews.ui
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.user.reviews.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
data class ReviewsUiState(val loading:Boolean=false,val reviews:List<ProductReview> = emptyList(),val error:String?=null)
class ReviewsViewModel(private val getReviews:GetProductReviewsUseCase,private val submitReview:SubmitProductReviewUseCase):ViewModel(){
 private val mutable=MutableStateFlow(ReviewsUiState());val state=mutable.asStateFlow()
 fun load(productId:String){viewModelScope.launch{mutable.value=ReviewsUiState(loading=true);runCatching{getReviews(productId)}.onSuccess{mutable.value=ReviewsUiState(reviews=it)}.onFailure{mutable.value=ReviewsUiState(error=it.message?: "রিভিউ লোড হয়নি")}}}
 fun submit(productId:String,rating:Int,text:String,onComplete:(Boolean)->Unit={}){viewModelScope.launch{runCatching{submitReview(productId,rating,text)}.onSuccess{load(productId);onComplete(true)}.onFailure{mutable.value=mutable.value.copy(error=it.message?: "রিভিউ জমা হয়নি");onComplete(false)}}}
}
